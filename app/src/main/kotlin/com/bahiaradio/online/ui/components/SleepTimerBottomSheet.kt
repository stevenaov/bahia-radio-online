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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bahiaradio.online.player.SleepTimerMode
import com.bahiaradio.online.player.SleepTimerStatus
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaLiveRed
import com.bahiaradio.online.ui.theme.BahiaSurface
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    status: SleepTimerStatus,
    liquidGlassEnabled: Boolean,
    backdrop: Backdrop,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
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
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = BahiaAccentBlue,
                        modifier = Modifier.size(24.dp),
                    )
                    Column {
                        Text(
                            text = "Temporizador de apagado",
                            style = MaterialTheme.typography.titleLarge,
                            color = BahiaTextPrimary,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = if (status.isActive) {
                                "Activo: ${status.formattedBadge()}"
                            } else {
                                "El volumen bajará suavemente antes de pausar"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status.isActive) BahiaAccentBlue else BahiaTextSecondary,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val presets = listOf(15, 30, 45, 60)
            presets.forEach { mins ->
                val isSelected = status.mode == SleepTimerMode.COUNTDOWN &&
                    status.remainingSeconds in ((mins - 1) * 60 + 1)..(mins * 60)
                SleepOptionRow(
                    title = "$mins minutos",
                    subtitle = "Pausa automáticamente en $mins minutos",
                    icon = Icons.Rounded.Timer,
                    isSelected = isSelected,
                    onClick = {
                        onSelectMinutes(mins)
                        onDismiss()
                    },
                )
            }

            SleepOptionRow(
                title = "Al terminar esta canción",
                subtitle = "Pausa suavemente cuando cambie la pista actual",
                icon = Icons.Rounded.MusicNote,
                isSelected = status.mode == SleepTimerMode.END_OF_TRACK,
                onClick = {
                    onSelectEndOfTrack()
                    onDismiss()
                },
            )

            if (status.isActive) {
                Spacer(modifier = Modifier.height(4.dp))
                LiquidGlassPillButton(
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                    },
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlassEnabled,
                    tint = BahiaLiveRed,
                    modifier = Modifier.fillMaxWidth(),
                    contentDescription = "Cancelar temporizador de apagado",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Desactivar temporizador",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SleepOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) BahiaSurfaceElevated else Color.Transparent)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                selected = isSelected
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Rounded.CheckCircle else icon,
            contentDescription = null,
            tint = if (isSelected) BahiaAccentBlue else BahiaTextMuted,
            modifier = Modifier.size(22.dp),
        )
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
    }
}
