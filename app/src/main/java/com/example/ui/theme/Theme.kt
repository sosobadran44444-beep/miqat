package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AppBackgroundStyle
import com.example.domain.model.AppThemePalette

@Immutable
data class MiqatVisualTokens(
    val palette: AppThemePalette,
    val backgroundStyle: AppBackgroundStyle,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val accentGold: Color,
    val activeCardStart: Color,
    val activeCardEnd: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val isLight: Boolean
)

val LocalMiqatTokens = staticCompositionLocalOf {
    MiqatVisualTokens(
        palette = AppThemePalette.MASJID_EMERALD,
        backgroundStyle = AppBackgroundStyle.EMERALD_SANCTUARY,
        background = Color(AppThemePalette.MASJID_EMERALD.backgroundHex),
        surface = Color(AppThemePalette.MASJID_EMERALD.surfaceHex),
        surfaceVariant = Color(AppThemePalette.MASJID_EMERALD.surfaceVariantHex),
        accentGold = Color(AppThemePalette.MASJID_EMERALD.primaryHex),
        activeCardStart = Color(AppThemePalette.MASJID_EMERALD.activeCardStartHex),
        activeCardEnd = Color(AppThemePalette.MASJID_EMERALD.activeCardEndHex),
        onBackground = Color(0xFFF6F2EA),
        onSurfaceVariant = Color(0xFFC5DCD2),
        isLight = false
    )
}

val MiqatShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MiqatTheme(
    palette: AppThemePalette = AppThemePalette.MASJID_EMERALD,
    accentOverride: AccentColorOption = AccentColorOption.PALETTE_DEFAULT,
    backgroundStyle: AppBackgroundStyle = AppBackgroundStyle.EMERALD_SANCTUARY,
    content: @Composable () -> Unit
) {
    val animSpec = tween<Color>(durationMillis = 360)
    val resolvedAccent by animateColorAsState(
        targetValue = accentOverride.colorHex?.let { Color(it) } ?: Color(palette.primaryHex),
        animationSpec = animSpec,
        label = "theme_accent"
    )
    val resolvedSecondary by animateColorAsState(
        targetValue = Color(palette.accentHex),
        animationSpec = animSpec,
        label = "theme_secondary"
    )
    val bg by animateColorAsState(Color(palette.backgroundHex), animSpec, label = "theme_bg")
    val surf by animateColorAsState(Color(palette.surfaceHex), animSpec, label = "theme_surf")
    val surfVar by animateColorAsState(Color(palette.surfaceVariantHex), animSpec, label = "theme_surf_var")
    val activeStart by animateColorAsState(Color(palette.activeCardStartHex), animSpec, label = "theme_act_start")
    val activeEnd by animateColorAsState(Color(palette.activeCardEndHex), animSpec, label = "theme_act_end")
    val lightAccent by animateColorAsState(
        targetValue = accentOverride.colorHex?.let { Color(it) } ?: Color(palette.accentHex),
        animationSpec = animSpec,
        label = "theme_light_accent"
    )

    val tokens = if (palette.isLight) {
        MiqatVisualTokens(
            palette = palette,
            backgroundStyle = backgroundStyle,
            background = bg,
            surface = surf,
            surfaceVariant = surfVar,
            accentGold = lightAccent,
            activeCardStart = activeStart,
            activeCardEnd = activeEnd,
            onBackground = Color(0xFF171626),
            onSurfaceVariant = Color(0xFF565468),
            isLight = true
        )
    } else {
        MiqatVisualTokens(
            palette = palette,
            backgroundStyle = backgroundStyle,
            background = bg,
            surface = surf,
            surfaceVariant = surfVar,
            accentGold = resolvedAccent,
            activeCardStart = activeStart,
            activeCardEnd = activeEnd,
            onBackground = Color(0xFFF6F2EA),
            onSurfaceVariant = Color(0xFFC2BDD8),
            isLight = false
        )
    }

    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = resolvedAccent,
            onPrimary = Color.White,
            primaryContainer = surfVar,
            onPrimaryContainer = Color(0xFF171626),
            secondary = tokens.accentGold,
            onSecondary = Color(0xFF1E1402),
            secondaryContainer = Color(0xFFF6E7C6),
            onSecondaryContainer = Color(0xFF2D1E03),
            background = bg,
            onBackground = tokens.onBackground,
            surface = surf,
            onSurface = tokens.onBackground,
            surfaceVariant = surfVar,
            onSurfaceVariant = tokens.onSurfaceVariant,
            outline = tokens.accentGold.copy(alpha = 0.45f),
            outlineVariant = Color(0xFFDCD5C7)
        )
    } else {
        darkColorScheme(
            primary = resolvedAccent,
            onPrimary = Color(0xFF1A1305),
            primaryContainer = surfVar,
            onPrimaryContainer = Color(0xFFF6F2EA),
            secondary = resolvedSecondary,
            onSecondary = Color(0xFF1A1305),
            secondaryContainer = surfVar,
            onSecondaryContainer = Color(0xFFFBE7B8),
            background = bg,
            onBackground = tokens.onBackground,
            surface = surf,
            onSurface = tokens.onBackground,
            surfaceVariant = surfVar,
            onSurfaceVariant = tokens.onSurfaceVariant,
            outline = resolvedAccent.copy(alpha = 0.45f),
            outlineVariant = Color.White.copy(alpha = 0.14f)
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalMiqatTokens provides tokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MiqatTypography,
            shapes = MiqatShapes,
            content = content
        )
    }
}
