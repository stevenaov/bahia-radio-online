package com.bahiaradio.online.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

private val SpecularGlassBorder = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.34f),
        Color.White.copy(alpha = 0.09f),
        Color.White.copy(alpha = 0.20f),
    ),
)

/**
 * Apple iOS-style circular Liquid Glass button powered by Kyant0 Backdrop.
 * Degrades cleanly to a high-contrast dark surface when [liquidGlassEnabled] is false.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    liquidGlassEnabled: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    tint: Color = Color.Unspecified,
    stateDescription: String? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassIconScale",
    )

    val lensHeight = (size.value * 0.19f).coerceIn(6f, 12f)
    val lensAmount = (size.value * 0.38f).coerceIn(12f, 24f)

    val surfaceModifier = if (liquidGlassEnabled) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(4f.dp.toPx())
                    lens(
                        refractionHeight = lensHeight.dp.toPx(),
                        refractionAmount = lensAmount.dp.toPx(),
                        depthEffect = true,
                    )
                },
                onDrawSurface = {
                    if (tint.isSpecified) {
                        drawRect(tint, blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = 0.28f))
                    }
                    drawRect(Color.White.copy(alpha = if (isPressed && enabled) 0.18f else 0.09f))
                },
            )
            .border(width = 1.dp, brush = SpecularGlassBorder, shape = CircleShape)
    } else {
        Modifier
            .clip(CircleShape)
            .background(
                if (tint.isSpecified) tint.copy(alpha = 0.9f) else BahiaSurfaceElevated,
            )
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.22f), shape = CircleShape)
    }

    Box(
        modifier = modifier
            .requiredSize(size)
            .aspectRatio(1f)
            .alpha(if (enabled) 1f else 0.45f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(surfaceModifier)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.role = Role.Button
                if (stateDescription != null) {
                    this.stateDescription = stateDescription
                }
                if (!enabled) {
                    this.disabled()
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Hero central Play/Pause circular Liquid Glass button with pronounced optical lens refraction.
 */
@Composable
fun LiquidGlassPlayButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    liquidGlassEnabled: Boolean,
    accentColor: Color,
    contentDescription: String,
    stateDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "heroPlayScale",
    )

    val surfaceModifier = if (liquidGlassEnabled) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    vibrancy()
                    blur(5f.dp.toPx())
                    lens(
                        refractionHeight = 14f.dp.toPx(),
                        refractionAmount = 28f.dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = true,
                    )
                },
                onDrawSurface = {
                    drawRect(accentColor.copy(alpha = if (isPressed) 0.42f else 0.30f))
                    drawRect(Color.White.copy(alpha = if (isPressed) 0.18f else 0.11f))
                },
            )
            .border(
                width = 1.25.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.14f),
                        accentColor.copy(alpha = 0.45f),
                    ),
                ),
                shape = CircleShape,
            )
    } else {
        Modifier
            .clip(CircleShape)
            .background(accentColor)
            .border(width = 1.5.dp, color = Color.White.copy(alpha = 0.35f), shape = CircleShape)
    }

    Box(
        modifier = modifier
            .requiredSize(size)
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(surfaceModifier)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.stateDescription = stateDescription
                this.role = Role.Button
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Capsule Liquid Glass button for secondary actions (Escuchar, Compartir, WhatsApp, Pedir canción).
 */
@Composable
fun LiquidGlassPillButton(
    onClick: () -> Unit,
    backdrop: Backdrop,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null,
    horizontalPadding: Dp = 18.dp,
    minHeight: Dp = 50.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillScale",
    )
    val pillShape = RoundedCornerShape(50)

    val surfaceModifier = if (liquidGlassEnabled) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { pillShape },
                effects = {
                    vibrancy()
                    blur(3.5f.dp.toPx())
                    lens(
                        refractionHeight = 9f.dp.toPx(),
                        refractionAmount = 18f.dp.toPx(),
                        depthEffect = true,
                    )
                },
                onDrawSurface = {
                    if (tint.isSpecified) {
                        drawRect(tint.copy(alpha = if (isPressed) 0.42f else 0.28f))
                    }
                    drawRect(Color.White.copy(alpha = if (isPressed) 0.16f else 0.08f))
                },
            )
            .border(width = 1.dp, brush = SpecularGlassBorder, shape = pillShape)
    } else {
        Modifier
            .clip(pillShape)
            .background(if (tint.isSpecified) tint else BahiaSurfaceElevated)
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.22f), shape = pillShape)
    }

    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(surfaceModifier)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Floating Liquid Glass capsule bar container (used exclusively for the floating navigation
 * bar and floating mini-player control bar, matching Apple iOS Liquid Glass conventions).
 */
@Composable
fun LiquidGlassBarContainer(
    backdrop: Backdrop,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    content: @Composable BoxScope.() -> Unit,
) {
    val surfaceModifier = if (liquidGlassEnabled) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(6f.dp.toPx())
                    lens(
                        refractionHeight = 11f.dp.toPx(),
                        refractionAmount = 22f.dp.toPx(),
                        depthEffect = true,
                    )
                },
                onDrawSurface = {
                    drawRect(Color(0xFF0A0E17).copy(alpha = 0.50f))
                    drawRect(Color.White.copy(alpha = 0.06f))
                },
            )
            .border(width = 1.dp, brush = SpecularGlassBorder, shape = shape)
    } else {
        Modifier
            .clip(shape)
            .background(BahiaSurfaceElevated)
            .border(width = 1.dp, color = Color.White.copy(alpha = 0.22f), shape = shape)
    }

    Box(
        modifier = modifier.then(surfaceModifier),
        content = content,
    )
}
