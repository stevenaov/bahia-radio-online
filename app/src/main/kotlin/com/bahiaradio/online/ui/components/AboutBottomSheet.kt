package com.bahiaradio.online.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bahiaradio.online.BuildConfig
import com.bahiaradio.online.R
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaDeepOcean
import com.bahiaradio.online.ui.theme.BahiaDivider
import com.bahiaradio.online.ui.theme.BahiaSurface
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutBottomSheet(
    liquidGlassEnabled: Boolean,
    backdrop: Backdrop,
    onOpenUrl: (String) -> Unit,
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
                text = "Acerca de",
                style = MaterialTheme.typography.titleLarge,
                color = BahiaTextPrimary,
                modifier = Modifier.semantics { heading() },
            )

            // Station & app identity header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription =
                            "${StationConfig.STATION_NAME}, ${StationConfig.STATION_SLOGAN}. Versión instalada ${BuildConfig.VERSION_NAME}."
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF152238), BahiaDeepOcean),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(22.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bahia_logo),
                        contentDescription = null,
                        modifier = Modifier.size(46.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = StationConfig.STATION_NAME,
                        style = MaterialTheme.typography.titleLarge,
                        color = BahiaTextPrimary,
                    )
                    Text(
                        text = StationConfig.STATION_SLOGAN,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BahiaTextSecondary,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BahiaSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "Versión ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BahiaAccentBlue,
                        )
                    }
                }
            }

            Text(
                text = StationConfig.STATION_BIO,
                style = MaterialTheme.typography.bodyMedium,
                color = BahiaTextSecondary,
            )

            HorizontalDivider(color = BahiaDivider)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enlaces oficiales",
                    style = MaterialTheme.typography.labelLarge,
                    color = BahiaTextSecondary,
                    modifier = Modifier.semantics { heading() },
                )

                AboutLinkButton(
                    icon = Icons.Rounded.Public,
                    label = "Reproductor web y enlace en vivo",
                    contentDescription = "Abrir reproductor web en vivo de Bahía Radio Online en GitHub Pages",
                    tint = BahiaAccentBlue,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlassEnabled,
                    onClick = { onOpenUrl(StationConfig.SMART_LINK_BASE_URL) },
                )

                AboutLinkButton(
                    icon = Icons.Rounded.Radio,
                    label = "Página oficial de la emisora",
                    contentDescription = "Abrir página pública de Bahía Radio Online en el navegador",
                    tint = Color.Unspecified,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlassEnabled,
                    onClick = { onOpenUrl(StationConfig.PUBLIC_PAGE_URL) },
                )

                AboutLinkButton(
                    icon = Icons.Rounded.NewReleases,
                    label = "Versiones y descargas (GitHub)",
                    contentDescription = "Ver las últimas versiones y notas de lanzamiento en GitHub",
                    tint = Color.Unspecified,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlassEnabled,
                    onClick = { onOpenUrl(StationConfig.GITHUB_RELEASES_URL) },
                )

                AboutLinkButton(
                    icon = Icons.Rounded.Code,
                    label = "Repositorio en GitHub",
                    contentDescription = "Abrir repositorio oficial de Bahía Radio Online en GitHub",
                    tint = Color.Unspecified,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlassEnabled,
                    onClick = { onOpenUrl(StationConfig.GITHUB_REPO_URL) },
                )
            }

            HorizontalDivider(color = BahiaDivider)

            Text(
                text = "App oficial nativa para Android • Audio en vivo 24/7 • Actualizaciones directas desde GitHub Releases",
                style = MaterialTheme.typography.labelMedium,
                color = BahiaTextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AboutLinkButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    tint: Color,
    backdrop: Backdrop,
    liquidGlassEnabled: Boolean,
    onClick: () -> Unit,
) {
    LiquidGlassPillButton(
        onClick = onClick,
        backdrop = backdrop,
        liquidGlassEnabled = liquidGlassEnabled,
        tint = tint,
        modifier = Modifier.fillMaxWidth(),
        contentDescription = contentDescription,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tint != Color.Unspecified) Color.White else BahiaTextPrimary,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (tint != Color.Unspecified) Color.White else BahiaTextPrimary,
        )
    }
}
