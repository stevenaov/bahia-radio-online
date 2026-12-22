package com.bahiaradio.online.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahiaradio.online.data.RadioAlarmConfig
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaDivider
import com.bahiaradio.online.ui.theme.BahiaSurface
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop
import java.util.Locale

private val AlarmDays = listOf(
    1 to ("L" to "Lunes"),
    2 to ("M" to "Martes"),
    3 to ("X" to "Miércoles"),
    4 to ("J" to "Jueves"),
    5 to ("V" to "Viernes"),
    6 to ("S" to "Sábado"),
    7 to ("D" to "Domingo"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioAlarmBottomSheet(
    config: RadioAlarmConfig,
    liquidGlassEnabled: Boolean,
    backdrop: Backdrop,
    onSave: (RadioAlarmConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var enabled by remember(config) { mutableStateOf(config.enabled) }
    var hour by remember(config) { mutableIntStateOf(config.hour) }
    var minute by remember(config) { mutableIntStateOf(config.minute) }
    var repeatDays by remember(config) { mutableStateOf(config.repeatDays) }
    var fadeInSeconds by remember(config) { mutableIntStateOf(config.fadeInSeconds) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = BahiaAccentBlue,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Despertador con la radio",
                        style = MaterialTheme.typography.titleLarge,
                        color = BahiaTextPrimary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Inicia Bahía Radio Online con subida gradual de volumen",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BahiaTextSecondary,
                    )
                }
            }

            // Master enable toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BahiaSurfaceElevated)
                    .semantics(mergeDescendants = true) {
                        role = Role.Switch
                        stateDescription = if (enabled) "Activado" else "Desactivado"
                    }
                    .clickable { enabled = !enabled }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Activar despertador",
                        style = MaterialTheme.typography.titleMedium,
                        color = BahiaTextPrimary,
                    )
                    Text(
                        text = if (enabled) {
                            "Programado a las %02d:%02d".format(Locale.US, hour, minute)
                        } else {
                            "Desactivado"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (enabled) BahiaAccentBlue else BahiaTextSecondary,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BahiaAccentBlue,
                        uncheckedThumbColor = BahiaTextSecondary,
                        uncheckedTrackColor = BahiaSurface,
                    ),
                )
            }

            // Accessible Hour & Minute Stepper (friendly for touch and screen readers)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(BahiaSurfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimeStepperColumn(
                    label = "Hora",
                    valueText = "%02d".format(Locale.US, hour),
                    onIncrement = { hour = (hour + 1) % 24 },
                    onDecrement = { hour = (hour + 23) % 24 },
                )

                Text(
                    text = ":",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = BahiaTextMuted,
                )

                TimeStepperColumn(
                    label = "Minutos",
                    valueText = "%02d".format(Locale.US, minute),
                    onIncrement = { minute = (minute + 5) % 60 },
                    onDecrement = { minute = (minute + 55) % 60 },
                )
            }

            // Days of the week selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (repeatDays.isEmpty()) "Repetir: Una sola vez" else "Días de repetición",
                    style = MaterialTheme.typography.labelLarge,
                    color = BahiaTextSecondary,
                    modifier = Modifier.semantics { heading() },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AlarmDays.forEach { (isoDay, labels) ->
                        val (shortLabel, fullName) = labels
                        val isSelected = isoDay in repeatDays
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) BahiaAccentBlue else BahiaSurfaceElevated,
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.10f),
                                    shape = CircleShape,
                                )
                                .semantics {
                                    role = Role.Checkbox
                                    selected = isSelected
                                    contentDescription = fullName
                                    stateDescription = if (isSelected) "Seleccionado" else "No seleccionado"
                                }
                                .clickable {
                                    repeatDays = if (isSelected) {
                                        repeatDays - isoDay
                                    } else {
                                        repeatDays + isoDay
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else BahiaTextSecondary,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BahiaDivider)

            // Fade-in duration chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Subida gradual de volumen (fade-in)",
                    style = MaterialTheme.typography.labelLarge,
                    color = BahiaTextSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(5, 10, 15).forEach { sec ->
                        val chosen = fadeInSeconds == sec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (chosen) BahiaAccentBlue else BahiaSurfaceElevated)
                                .semantics {
                                    role = Role.RadioButton
                                    selected = chosen
                                    contentDescription = "Subida gradual de $sec segundos"
                                }
                                .clickable { fadeInSeconds = sec },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${sec} s",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (chosen) Color.White else BahiaTextSecondary,
                            )
                        }
                    }
                }
            }

            LiquidGlassPillButton(
                onClick = {
                    onSave(
                        RadioAlarmConfig(
                            enabled = enabled,
                            hour = hour,
                            minute = minute,
                            repeatDays = repeatDays,
                            fadeInSeconds = fadeInSeconds,
                        ),
                    )
                    onDismiss()
                },
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlassEnabled,
                tint = BahiaAccentBlue,
                modifier = Modifier.fillMaxWidth(),
                contentDescription = "Guardar configuración del despertador",
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = "Guardar despertador",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun TimeStepperColumn(
    label: String,
    valueText: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BahiaTextMuted,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .semantics {
                        role = Role.Button
                        contentDescription = "Disminuir $label"
                    }
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = null,
                    tint = BahiaTextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Text(
                text = valueText,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = BahiaTextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    contentDescription = "$label $valueText"
                },
            )

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .semantics {
                        role = Role.Button
                        contentDescription = "Aumentar $label"
                    }
                    .clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = BahiaTextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
