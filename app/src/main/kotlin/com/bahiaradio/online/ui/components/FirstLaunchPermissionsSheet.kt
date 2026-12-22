package com.bahiaradio.online.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bahiaradio.online.R
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaSurface
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop

data class AppPermissionsStatus(
    val notificationsGranted: Boolean,
    val installUpdatesGranted: Boolean,
    val batteryUnrestricted: Boolean,
) {
    val allGranted: Boolean
        get() = notificationsGranted && installUpdatesGranted && batteryUnrestricted
}

fun readAppPermissionsStatus(context: Context): AppPermissionsStatus {
    val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    val installUpdates = context.packageManager.canRequestPackageInstalls()

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    return AppPermissionsStatus(
        notificationsGranted = notifications,
        installUpdatesGranted = installUpdates,
        batteryUnrestricted = batteryUnrestricted,
    )
}

@SuppressLint("BatteryLife")
@Composable
fun FirstLaunchPermissionsDialog(
    liquidGlassEnabled: Boolean,
    backdrop: Backdrop,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var status by remember { mutableStateOf(readAppPermissionsStatus(context)) }
    var notificationPromptTried by remember { mutableStateOf(false) }

    // Refresh permission checklist immediately whenever user returns from Android system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = readAppPermissionsStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openAppNotificationSettings: () -> Unit = {
        val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        runCatching {
            context.startActivity(settingsIntent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            }
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            status = readAppPermissionsStatus(context)
            if (!granted && notificationPromptTried) {
                openAppNotificationSettings()
            }
            notificationPromptTried = true
        },
    )

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (notificationPromptTried) {
                openAppNotificationSettings()
            } else {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val requestInstallPermission: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        }
    }

    val requestBatteryExemption: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
    }

    Dialog(
        onDismissRequest = onFinished,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(30.dp))
                .background(BahiaSurface)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(30.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_bahia_logo),
                contentDescription = null,
                modifier = Modifier.size(56.dp),
            )

            Text(
                text = "Configuración inicial",
                style = MaterialTheme.typography.titleLarge,
                color = BahiaTextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )

            Text(
                text = "Activa estos permisos una sola vez para disfrutar Bahía Radio Online sin cortes y con actualizaciones automáticas.",
                style = MaterialTheme.typography.bodyMedium,
                color = BahiaTextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionRow(
                    title = "Notificaciones y pantalla bloqueada",
                    subtitle = "Muestra controles de Play/Pausa, avisos de cabina y recordatorios",
                    icon = Icons.Rounded.Notifications,
                    granted = status.notificationsGranted,
                    onClick = requestNotifications,
                )
            }

            PermissionRow(
                title = "Actualizaciones automáticas",
                subtitle = "Instala nuevas versiones de la radio desde la app",
                icon = Icons.Rounded.SystemUpdate,
                granted = status.installUpdatesGranted,
                onClick = requestInstallPermission,
            )

            PermissionRow(
                title = "Reproducción sin cortes",
                subtitle = "Evita que Android apague la radio con la pantalla bloqueada",
                icon = Icons.Rounded.BatteryChargingFull,
                granted = status.batteryUnrestricted,
                onClick = requestBatteryExemption,
            )

            Spacer(modifier = Modifier.height(4.dp))

            val primaryLabel = when {
                status.allGranted -> "¡Todo listo! Empezar a escuchar"
                !status.notificationsGranted -> "Permitir notificaciones"
                !status.installUpdatesGranted -> "Permitir actualizaciones"
                else -> "Permitir segundo plano sin cortes"
            }

            LiquidGlassPillButton(
                onClick = {
                    when {
                        status.allGranted -> onFinished()
                        !status.notificationsGranted -> requestNotifications()
                        !status.installUpdatesGranted -> requestInstallPermission()
                        !status.batteryUnrestricted -> requestBatteryExemption()
                    }
                },
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlassEnabled,
                tint = if (status.allGranted) Color(0xFF1A7F4B) else BahiaAccentBlue,
                modifier = Modifier.fillMaxWidth(),
                contentDescription = primaryLabel,
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }

            if (!status.allGranted) {
                TextButton(
                    onClick = onFinished,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Continuar ahora",
                        style = MaterialTheme.typography.labelLarge,
                        color = BahiaTextMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    granted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BahiaSurfaceElevated)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = if (granted) "Activado" else "Pendiente, toca para activar"
            }
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
            contentDescription = null,
            tint = if (granted) Color(0xFF25D366) else BahiaAccentBlue,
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
        Text(
            text = if (granted) "Listo" else "Activar",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) Color(0xFF25D366) else BahiaAccentBlue,
        )
    }
}
