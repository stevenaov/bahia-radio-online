package com.bahiaradio.online.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable
data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("prerelease") val prerelease: Boolean = false,
    @SerialName("assets") val assets: List<GitHubReleaseAsset> = emptyList(),
)

@Serializable
data class GitHubReleaseAsset(
    @SerialName("name") val name: String = "",
    @SerialName("size") val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

data class AppUpdateInfo(
    val versionTag: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String,
)

sealed interface UpdateCheckOutcome {
    data class Available(val info: AppUpdateInfo) : UpdateCheckOutcome
    data class UpToDate(val currentVersion: String) : UpdateCheckOutcome
    data class Error(val message: String) : UpdateCheckOutcome
}

sealed interface InstallLaunchResult {
    data object Launched : InstallLaunchResult
    data class NeedsInstallPermission(val settingsIntent: Intent) : InstallLaunchResult
    data class Failed(val message: String) : InstallLaunchResult
}

object VersionComparator {

    fun normalize(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseNumericParts(remoteVersion)
        val currentParts = parseNumericParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseNumericParts(raw: String): List<Int> {
        return normalize(raw)
            .split('.')
            .mapNotNull { segment -> segment.filter { it.isDigit() }.toIntOrNull() }
    }
}

object AppUpdateManager {

    private val client: OkHttpClient by lazy {
        RadioRepository.sharedHttpClient.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val json: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }

    fun sanitizeApkFileName(rawName: String): String {
        val base = File(rawName.trim()).name
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')
        val safe = if (base.isBlank()) "bahia-radio-update.apk" else base
        return if (safe.endsWith(".apk", ignoreCase = true)) safe else "$safe.apk"
    }

    fun cleanupStaleApks(context: Context, currentVersionName: String) {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) return
        updatesDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".part") || file.name.endsWith(".tmp")) {
                runCatching { file.delete() }
                return@forEach
            }
            val versionMatch = Regex("v?(\\d+(?:\\.\\d+)+)").find(file.name)?.groupValues?.getOrNull(1)
            val isStale = versionMatch == null || !VersionComparator.isNewer(versionMatch, currentVersionName)
            if (isStale) {
                runCatching { file.delete() }
            }
        }
    }

    suspend fun checkForUpdate(currentVersionName: String): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(StationConfig.GITHUB_LATEST_RELEASE_API)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "BahiaRadioOnline-Android/$currentVersionName")
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@use UpdateCheckOutcome.UpToDate(currentVersionName)
                }
                if (!response.isSuccessful) {
                    return@use UpdateCheckOutcome.Error(
                        "No se pudo comprobar actualizaciones (código ${response.code}).",
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@use UpdateCheckOutcome.Error("Respuesta vacía del servidor de actualizaciones.")
                }

                val release = json.decodeFromString<GitHubReleaseResponse>(body)
                if (release.draft || release.prerelease || release.tagName.isBlank()) {
                    return@use UpdateCheckOutcome.UpToDate(currentVersionName)
                }

                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
                } ?: return@use UpdateCheckOutcome.UpToDate(currentVersionName)

                if (!VersionComparator.isNewer(release.tagName, currentVersionName)) {
                    return@use UpdateCheckOutcome.UpToDate(currentVersionName)
                }

                val cleanVersion = VersionComparator.normalize(release.tagName)
                UpdateCheckOutcome.Available(
                    AppUpdateInfo(
                        versionTag = release.tagName,
                        versionName = cleanVersion,
                        releaseTitle = release.name.ifBlank { "Bahía Radio Online v$cleanVersion" },
                        releaseNotes = release.body.trim().ifBlank {
                            "Mejoras de estabilidad, audio y experiencia de uso."
                        },
                        apkDownloadUrl = apkAsset.browserDownloadUrl,
                        apkFileName = sanitizeApkFileName(apkAsset.name),
                        apkSizeBytes = apkAsset.size,
                        htmlUrl = release.htmlUrl.ifBlank { StationConfig.GITHUB_RELEASES_URL },
                    ),
                )
            }
        }.getOrElse {
            UpdateCheckOutcome.Error("Sin conexión para revisar actualizaciones.")
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeFileName = sanitizeApkFileName(info.apkFileName)
        val targetFile = File(updatesDir, safeFileName)
        val partFile = File(updatesDir, "$safeFileName.part")

        runCatching {
            updatesDir.listFiles()?.forEach { oldFile ->
                if (oldFile.name != safeFileName) {
                    runCatching { oldFile.delete() }
                }
            }

            // Reuse already downloaded verified APK if size matches
            if (targetFile.exists() && info.apkSizeBytes > 0L && targetFile.length() == info.apkSizeBytes) {
                onProgress(1f)
                return@runCatching targetFile
            }
            if (targetFile.exists()) {
                runCatching { targetFile.delete() }
            }
            if (partFile.exists()) {
                runCatching { partFile.delete() }
            }

            val request = Request.Builder()
                .url(info.apkDownloadUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "BahiaRadioOnline-Android")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Error al descargar el instalador (código ${response.code}).")
                }
                val responseBody = response.body ?: error("Archivo APK vacío.")
                val expectedBytes = responseBody.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes

                var downloaded = 0L
                responseBody.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var lastReportedPercent = -1

                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            if (expectedBytes > 0L) {
                                val fraction = (downloaded.toFloat() / expectedBytes.toFloat()).coerceIn(0f, 1f)
                                val percent = (fraction * 100f).toInt()
                                if (percent != lastReportedPercent) {
                                    lastReportedPercent = percent
                                    onProgress(fraction)
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) {
                    error("El archivo descargado está vacío.")
                }
                if (expectedBytes > 0L && downloaded != expectedBytes) {
                    error("Descarga incompleta. Intenta de nuevo.")
                }
            }

            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            onProgress(1f)
            targetFile
        }.onFailure {
            runCatching { partFile.delete() }
        }
    }

    fun launchApkInstall(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists()) {
            return InstallLaunchResult.Failed("No se encontró el archivo descargado.")
        }

        if (!context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return InstallLaunchResult.NeedsInstallPermission(settingsIntent)
        }

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.Launched
        }.getOrElse {
            InstallLaunchResult.Failed("No se pudo abrir el instalador de Android.")
        }
    }
}
