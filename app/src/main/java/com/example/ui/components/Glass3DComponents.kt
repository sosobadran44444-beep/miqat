package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.theme.MiqatVisualTokens

/**
 * Reusable 3D Transparent Glassmorphism ("3D شفاف") surface card with:
 * - Translucent frosted gradient background letting AnimatedAppBackdrop shine through
 * - Soft 3D elevation drop shadow + subtle lower 3D extrusion rim
 * - Diagonal specular glass reflection sheen
 * - 3D beveled dual-tone rim (bright specular top-left -> shaded bottom-right)
 */
@Composable
fun Glass3DCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    isHighlighted: Boolean = false,
    elevation: Dp = if (isHighlighted) 14.dp else 8.dp,
    glassOpacityBoost: Float = 0f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val density = LocalDensity.current.density

    val glassBrush = remember(tokens, isHighlighted, glassOpacityBoost) {
        buildGlassBackgroundBrush(
            tokens = tokens,
            isHighlighted = isHighlighted,
            opacityBoost = glassOpacityBoost
        )
    }

    val specularBorderBrush = remember(tokens, isHighlighted) {
        buildGlassBevelBrush(tokens = tokens, isHighlighted = isHighlighted)
    }

    val sheenBrush = remember(tokens, isHighlighted) {
        val topGlare = if (tokens.isLight) {
            Color.White.copy(alpha = if (isHighlighted) 0.34f else 0.48f)
        } else {
            Color.White.copy(alpha = if (isHighlighted) 0.22f else 0.14f)
        }
        val midTint = tokens.accentGold.copy(alpha = if (isHighlighted) 0.12f else 0.04f)
        val bottomShade = if (tokens.isLight) {
            tokens.accentGold.copy(alpha = 0.06f)
        } else {
            Color.Black.copy(alpha = 0.14f)
        }
        Brush.linearGradient(
            colors = listOf(topGlare, midTint, Color.Transparent, bottomShade)
        )
    }

    val depthRimColor = if (tokens.isLight) {
        tokens.accentGold.copy(alpha = if (isHighlighted) 0.42f else 0.26f)
    } else {
        Color.Black.copy(alpha = if (isHighlighted) 0.65f else 0.48f)
    }

    val ambientShadowColor = if (isHighlighted) {
        tokens.accentGold.copy(alpha = 0.50f)
    } else if (tokens.isLight) {
        Color(0xFF1A1636).copy(alpha = 0.28f)
    } else {
        Color.Black.copy(alpha = 0.72f)
    }

    val interactiveModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
    } else {
        Modifier
    }

    val shadowMod = if (isHighlighted && elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation.coerceAtMost(10.dp),
            shape = shape,
            ambientColor = ambientShadowColor,
            spotColor = ambientShadowColor
        )
    } else {
        Modifier
    }

    val glintHighlightColor = Color.White.copy(alpha = if (tokens.isLight) 0.72f else 0.34f)

    Box(
        modifier = modifier
            .then(
                if (onClick != null && isPressed) {
                    Modifier.graphicsLayer {
                        cameraDistance = 14f * density
                        scaleX = 0.985f
                        scaleY = 0.985f
                        rotationX = 2.0f
                    }
                } else {
                    Modifier
                }
            )
            .then(shadowMod)
            .clip(shape)
            .background(glassBrush)
            .then(interactiveModifier)
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val borderStroke = Stroke(width = if (isHighlighted) 1.5.dp.toPx() else 1.1.dp.toPx())
                val glintBrush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, glintHighlightColor, Color.Transparent)
                )
                val glintStart = Offset(size.width * 0.12f, 1.4.dp.toPx())
                val glintEnd = Offset(size.width * 0.88f, 1.4.dp.toPx())
                val glintStrokeWidth = 1.dp.toPx()
                val rimHeight = 2.2.dp.toPx()

                onDrawWithContent {
                    drawContent()
                    // Subtle lower inner depth shading without expensive extra outline pass
                    drawRect(
                        color = depthRimColor.copy(alpha = 0.25f),
                        topLeft = Offset(0f, size.height - rimHeight),
                        size = Size(size.width, rimHeight)
                    )
                    drawOutline(outline = outline, brush = sheenBrush)
                    drawOutline(outline = outline, brush = specularBorderBrush, style = borderStroke)
                    drawLine(
                        brush = glintBrush,
                        start = glintStart,
                        end = glintEnd,
                        strokeWidth = glintStrokeWidth
                    )
                }
            },
        content = content
    )
}

/**
 * 3D Translucent Glass Orb / Crystal Jewel Icon Container with specular highlight bubble.
 */
@Composable
fun Glass3DIconOrb(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    shape: Shape = RoundedCornerShape(14.dp),
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val fillBrush = if (isHighlighted) {
        Brush.linearGradient(
            colors = listOf(
                tokens.accentGold.copy(alpha = 0.92f),
                tokens.accentGold.copy(alpha = 0.68f)
            )
        )
    } else if (tokens.isLight) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.78f),
                tokens.surfaceVariant.copy(alpha = 0.56f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f),
                tokens.surfaceVariant.copy(alpha = 0.44f),
                tokens.background.copy(alpha = 0.36f)
            )
        )
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (tokens.isLight) 0.92f else 0.52f),
            tokens.accentGold.copy(alpha = if (isHighlighted) 0.90f else 0.55f),
            Color.Black.copy(alpha = 0.25f)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (isHighlighted) 8.dp else 4.dp,
                shape = shape,
                ambientColor = tokens.accentGold.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.5f)
            )
            .clip(shape)
            .background(fillBrush)
            .then(clickMod)
            .drawWithContent {
                drawContent()
                val outline = shape.createOutline(this.size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    brush = borderBrush,
                    style = Stroke(width = 1.15.dp.toPx())
                )
                // Glossy 3D crystal top-left bubble highlight
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isLight) 0.65f else 0.34f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(this.size.width * 0.14f, this.size.height * 0.08f),
                    size = Size(this.size.width * 0.72f, this.size.height * 0.36f)
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * 3D Translucent Glass Capsule Pill for badges, city selector, status tags, and active tabs.
 */
@Composable
fun Glass3DPill(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Glass3DCard(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        isHighlighted = isHighlighted,
        elevation = if (isHighlighted) 8.dp else 4.dp,
        onClick = onClick,
        content = content
    )
}

/**
 * Reusable 3D Crystal Glare + Bevel overlay that can be applied to custom shapes (like Mihrab arches).
 */
@Composable
fun Glass3DCustomShapeBevelCanvas(
    shapeOutlineProvider: (Size) -> androidx.compose.ui.graphics.Path,
    accentColor: Color,
    isLight: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val path = shapeOutlineProvider(size)
        val bevelBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isLight) 0.90f else 0.62f),
                accentColor.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.32f),
                Color.Black.copy(alpha = 0.35f)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        // Diagonal interior glass sheen
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isLight) 0.30f else 0.18f),
                    accentColor.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.85f, size.height * 0.85f)
            )
        )
        // Outer 3D beveled crystal rim
        drawPath(
            path = path,
            brush = bevelBrush,
            style = Stroke(width = 2.2.dp.toPx())
        )
        // Inner soft specular rim
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.24f),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
}

private fun buildGlassBackgroundBrush(
    tokens: MiqatVisualTokens,
    isHighlighted: Boolean,
    opacityBoost: Float
): Brush {
    return if (isHighlighted) {
        val startAlpha = (0.68f + opacityBoost).coerceIn(0.45f, 0.92f)
        val endAlpha = (0.48f + opacityBoost).coerceIn(0.32f, 0.85f)
        Brush.linearGradient(
            colors = listOf(
                tokens.activeCardStart.copy(alpha = startAlpha),
                tokens.activeCardEnd.copy(alpha = endAlpha)
            )
        )
    } else if (tokens.isLight) {
        val topAlpha = (0.64f + opacityBoost).coerceIn(0.42f, 0.94f)
        val bottomAlpha = (0.44f + opacityBoost).coerceIn(0.28f, 0.88f)
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                tokens.surface.copy(alpha = (topAlpha + bottomAlpha) / 2f),
                tokens.surfaceVariant.copy(alpha = bottomAlpha)
            )
        )
    } else {
        val topAlpha = (0.48f + opacityBoost).coerceIn(0.28f, 0.90f)
        val bottomAlpha = (0.28f + opacityBoost).coerceIn(0.18f, 0.82f)
        Brush.linearGradient(
            colors = listOf(
                tokens.surfaceVariant.copy(alpha = topAlpha),
                tokens.surface.copy(alpha = (topAlpha + bottomAlpha) / 2f),
                tokens.background.copy(alpha = bottomAlpha)
            )
        )
    }
}

private fun buildGlassBevelBrush(
    tokens: MiqatVisualTokens,
    isHighlighted: Boolean
): Brush {
    return if (isHighlighted) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f),
                tokens.accentGold.copy(alpha = 0.95f),
                tokens.accentGold.copy(alpha = 0.45f)
            )
        )
    } else if (tokens.isLight) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                tokens.accentGold.copy(alpha = 0.44f),
                tokens.accentGold.copy(alpha = 0.20f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.40f),
                tokens.accentGold.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }
}
