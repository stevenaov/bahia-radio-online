package com.bahiaradio.online

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.annotation.ExperimentalCoilApi
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.bahiaradio.online.data.AppUpdateManager
import com.bahiaradio.online.data.RadioRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BahiaRadioApplication : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        RadioRepository.init(this)
        appScope.launch {
            AppUpdateManager.cleanupStaleApks(applicationContext, BuildConfig.VERSION_NAME)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { RadioRepository.sharedHttpClient }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, IMAGE_CACHE_DIR))
                    .maxSizeBytes(IMAGE_DISK_CACHE_BYTES)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }

    companion object {
        const val IMAGE_CACHE_DIR = "image_cache"
        private const val IMAGE_DISK_CACHE_BYTES = 50L * 1024L * 1024L // 50 MB persistent cover art cache

        suspend fun computeCacheSizeBytes(context: Context): Long = withContext(Dispatchers.IO) {
            val dirs = listOf(
                File(context.cacheDir, IMAGE_CACHE_DIR),
                File(context.cacheDir, RadioRepository.HTTP_CACHE_DIR),
                File(context.cacheDir, RadioRepository.STATION_CACHE_DIR),
                File(context.cacheDir, "updates"),
            )
            dirs.sumOf { directorySize(it) }
        }

        @OptIn(ExperimentalCoilApi::class)
        suspend fun clearAppCaches(context: Context): Unit = withContext(Dispatchers.IO) {
            runCatching {
                val loader = context.imageLoader
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
            RadioRepository.clearCaches()
            AppUpdateManager.cleanupStaleApks(context, BuildConfig.VERSION_NAME)
        }

        private fun directorySize(file: File): Long {
            if (!file.exists()) return 0L
            if (file.isFile) return file.length()
            return file.listFiles()?.sumOf { directorySize(it) } ?: 0L
        }
    }
}
