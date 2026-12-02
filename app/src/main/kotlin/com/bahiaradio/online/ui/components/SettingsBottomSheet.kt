package com.bahiaradio.online.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import com.bahiaradio.online.data.UserPreferences
import com.bahiaradio.online.player.SleepTimerStatus
import com.bahiaradio.online.ui.AppUpdateUiState
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaDivider
import com.bahiaradio.online.ui.theme.BahiaSurface
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    preferences: UserPreferences,
    activeStream: StreamSource,
    sleepTimer: SleepTimerStatus,
    appUpdate: AppUpdateUiState,
    backdrop: Backdrop,
    onLiquidGlassChanged: (Boolean) -> Unit,
    onAutoPlayChanged: (Boolean) -> Unit,
    onLiveDjAlertsChanged: (Boolean) -> Unit,
    onStreamPreferenceChanged: (StreamPreference) -> Unit,
    onReconnect: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenAbout: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenAvailableUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BahiaSurface,
        contentColor = BahiaTextPrimary,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Ajustes rápidos",
                style = MaterialTheme.typography.titleLarge,
                color = BahiaTextPrimary,
                modifier = Modifier.semantics { heading() },
            )

            AccessibleSwitchRow(
                title = "Efectos Liquid Glass y fondo dinámico",
                subtitle = "Desactívalo para alto contraste y ahorro de batería",
                checked = preferences.liquidGlassEnabled,
                onCheckedChange = onLiquidGlassChanged,
            )

            AccessibleSwitchRow(
                title = "Reproducir automáticamente al abrir",
                subtitle = "Inicia Bahía Radio Online al abrir la aplicación",
                checked = preferences.autoPlayOnStart,
                onCheckedChange = onAutoPlayChanged,
            )

            AccessibleSwitchRow(
                title = "Aviso de locutor en vivo",
                subtitle = "Recibe una notificación cuando un locutor entra a cabina",
                checked = preferences.liveDjAlertsEnabled,
                onCheckedChange = onLiveDjAlertsChanged,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LiquidGlassPillButton(
                    onClick = onOpenSleepTimer,
                    backdrop = backdrop,
                    liquidGlassEnabled = preferences.liquidGlassEnabled,
                    tint = if (sleepTimer.isActive) BahiaAccentBlue else Color.Unspecified,
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 12.dp,
                    contentDescription = if (sleepTimer.isActive) {
                        "Temporizador activo: ${sleepTimer.formattedBadge()}"
                    } else {
                        "Configurar temporizador de apagado"
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (sleepTimer.isActive) sleepTimer.formattedBadge() else "Temporizador",
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaTextPrimary,
                        maxLines = 1,
                    )
                }

                LiquidGlassPillButton(
                    onClick = onOpenPermissions,
                    backdrop = backdrop,
                    liquidGlassEnabled = preferences.liquidGlassEnabled,
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 12.dp,
                    contentDescription = "Revisar permisos de la aplicación",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Permisos",
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaTextPrimary,
                        maxLines = 1,
                    )
                }
            }

            HorizontalDivider(color = BahiaDivider)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Señal de audio (Activa: ${activeStream.label})",
                    style = MaterialTheme.typography.labelLarge,
                    color = BahiaTextSecondary,
                    modifier = Modifier.semantics { heading() },
                )

                StreamPreference.entries.forEach { option ->
                    val isSelected = preferences.streamPreference == option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isSelected) BahiaSurfaceElevated else Color.Transparent,
                            )
                            .semantics(mergeDescendants = true) {
                                role = Role.RadioButton
                                selected = isSelected
                            }
                            .clickable { onStreamPreferenceChanged(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) BahiaAccentBlue else BahiaTextMuted,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = BahiaTextPrimary,
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BahiaTextSecondary,
                            )
                        }
                    }
                }
            }

            LiquidGlassPillButton(
                onClick = {
                    onReconnect()
                    onDismiss()
                },
                backdrop = backdrop,
                liquidGlassEnabled = preferences.liquidGlassEnabled,
                tint = BahiaAccentBlue,
                modifier = Modifier.fillMaxWidth(),
                contentDescription = "Reconectar transmisión en vivo ahora",
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = BahiaTextPrimary,
                )
                Text(
                    text = "Reconectar señal en vivo",
                    style = MaterialTheme.typography.labelLarge,
                    color = BahiaTextPrimary,
                )
            }

            HorizontalDivider(color = BahiaDivider)

            // App updates section (GitHub Releases)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Actualizaciones",
                        style = MaterialTheme.typography.labelLarge,
                        color = BahiaTextSecondary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "v${appUpdate.currentVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaTextMuted,
                    )
                }

                appUpdate.settingsStatusMessage?.let { statusMsg ->
                    Text(
                        text = statusMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (appUpdate.availableUpdate != null) BahiaAccentBlue else BahiaTextSecondary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                val availableUpdate = appUpdate.availableUpdate
                val hasUpdate = availableUpdate != null
                LiquidGlassPillButton(
                    onClick = {
                        if (hasUpdate) {
                            onOpenAvailableUpdate()
                        } else {
                            onCheckUpdates()
                        }
                    },
                    backdrop = backdrop,
                    liquidGlassEnabled = preferences.liquidGlassEnabled,
                    tint = if (hasUpdate) BahiaAccentBlue else Color.Unspecified,
                    modifier = Modifier.fillMaxWidth(),
                    contentDescription = if (availableUpdate != null) {
                        "Descargar nueva versión ${availableUpdate.versionTag}"
                    } else {
                        "Buscar actualizaciones de Bahía Radio Online"
                    },
                ) {
                    if (appUpdate.isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = BahiaTextPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = BahiaTextPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = when {
                            appUpdate.isChecking -> "Buscando actualizaciones…"
                            availableUpdate != null -> "Instalar versión ${availableUpdate.versionTag}"
                            else -> "Buscar actualizaciones"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = BahiaTextPrimary,
                    )
                }

                LiquidGlassPillButton(
                    onClick = onOpenAbout,
                    backdrop = backdrop,
                    liquidGlassEnabled = preferences.liquidGlassEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    contentDescription = "Abrir Acerca de Bahía Radio Online, web oficial y repositorio",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "Acerca de y enlaces oficiales",
                        style = MaterialTheme.typography.labelLarge,
                        color = BahiaTextPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AccessibleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "Activado" else "Desactivado"
            }
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = BahiaTextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = BahiaTextSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BahiaAccentBlue,
                uncheckedThumbColor = BahiaTextSecondary,
                uncheckedTrackColor = BahiaSurfaceElevated,
            ),
        )
    }
}
