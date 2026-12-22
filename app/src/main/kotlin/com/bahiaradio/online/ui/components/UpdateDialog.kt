package com.bahiaradio.online.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bahiaradio.online.ui.AppUpdateUiState
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaLiveRed
import com.bahiaradio.online.ui.theme.BahiaSurface
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop
import java.util.Locale

@Composable
fun UpdateAvailableDialog(
    updateState: AppUpdateUiState,
    liquidGlassEnabled: Boolean,
    backdrop: Backdrop,
    onDownloadAndInstall: () -> Unit,
    onInstallDownloaded: () -> Unit,
    onDismiss: () -> Unit,
) {
    val update = updateState.availableUpdate ?: return
    val sizeMb = if (update.apkSizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", update.apkSizeBytes / (1024f * 1024f))
    } else {
        null
    }

    Dialog(
        onDismissRequest = {
            if (!updateState.isDownloading) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(30.dp))
                .background(BahiaSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(30.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.NewReleases,
                    contentDescription = null,
                    tint = BahiaAccentBlue,
                    modifier = Modifier.size(30.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nueva actualización",
                        style = MaterialTheme.typography.titleLarge,
                        color = BahiaTextPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = buildString {
                            append("Versión ")
                            append(update.versionTag)
                            if (sizeMb != null) {
                                append(" • ")
                                append(sizeMb)
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaAccentBlue,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(BahiaSurfaceElevated)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                Text(
                    text = update.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BahiaTextSecondary,
                )
            }

            if (updateState.isDownloading) {
                val percent = (updateState.downloadProgress * 100f).toInt().coerceIn(0, 100)
                // C1: Announce only clean milestones (start, 50%, 100%) instead of every 1%
                val milestoneAnnouncement = when {
                    percent >= 100 -> "Descarga completada"
                    percent >= 50 -> "Descarga al 50 por ciento"
                    else -> "Descargando actualización"
                }

                Box(
                    modifier = Modifier
                        .size(1.dp)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = milestoneAnnouncement
                        },
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Descargando actualización… $percent%",
                        style = MaterialTheme.typography.labelLarge,
                        color = BahiaTextPrimary,
                    )
                    LinearProgressIndicator(
                        progress = { updateState.downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = BahiaAccentBlue,
                        trackColor = BahiaSurfaceElevated,
                    )
                }
            }

            if (updateState.needsInstallPermission) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BahiaAccentBlue.copy(alpha = 0.16f))
                        .border(1.dp, BahiaAccentBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Activa «Permitir desde esta fuente» para Bahía Radio Online y luego vuelve y toca Instalar ahora.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BahiaTextPrimary,
                    )
                }
            }

            if (!updateState.isDownloading && !updateState.dialogError.isNullOrBlank()) {
                Text(
                    text = updateState.dialogError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BahiaLiveRed,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (updateState.downloadedApkFile != null) {
                    LiquidGlassPillButton(
                        onClick = onInstallDownloaded,
                        backdrop = backdrop,
                        liquidGlassEnabled = liquidGlassEnabled,
                        tint = BahiaAccentBlue,
                        modifier = Modifier.fillMaxWidth(),
                        contentDescription = "Instalar actualización descargada ahora",
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "Instalar ahora",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                } else {
                    LiquidGlassPillButton(
                        onClick = {
                            if (!updateState.isDownloading) onDownloadAndInstall()
                        },
                        backdrop = backdrop,
                        liquidGlassEnabled = liquidGlassEnabled,
                        tint = BahiaAccentBlue,
                        modifier = Modifier.fillMaxWidth(),
                        contentDescription = "Descargar e instalar versión ${update.versionTag}",
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = if (updateState.isDownloading) {
                                "Descargando…"
                            } else {
                                "Descargar e instalar"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }

                if (!updateState.isDownloading) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Más tarde",
                            style = MaterialTheme.typography.labelLarge,
                            color = BahiaTextMuted,
                        )
                    }
                }
            }
        }
    }
}
