package com.rafiq.islamic.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.rafiq.islamic.data.models.AppThemeId

@Immutable
data class RafiqPalette(
    val id: AppThemeId,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val headerStart: Color,
    val headerMid: Color,
    val headerEnd: Color,
    val headerText: Color,
    val headerMuted: Color,
    val primary: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val navBg: Color,
    val patternTint: Color,
    val success: Color,
    val danger: Color
) {
    val headerBrush: Brush
        get() = Brush.linearGradient(listOf(headerStart, headerMid, headerEnd))
}

object RafiqPalettes {
    val EmeraldGold = RafiqPalette(
        id = AppThemeId.EMERALD_GOLD,
        isDark = false,
        background = Color(0xFFFAF8F3),
        surface = Color(0xFFFFFFFF),
        surfaceAlt = Color(0xFFF1ECE1),
        border = Color(0xFFE5DCCB),
        headerStart = Color(0xFF093E33),
        headerMid = Color(0xFF0F5B4B),
        headerEnd = Color(0xFF166B58),
        headerText = Color(0xFFFAF8F3),
        headerMuted = Color(0xC9FAF8F3),
        primary = Color(0xFF0F5B4B),
        primarySoft = Color(0xFFE3F0EC),
        onPrimary = Color(0xFFFFFFFF),
        accent = Color(0xFFC7A049),
        accentSoft = Color(0xFFFBF3DF),
        onAccent = Color(0xFF1E1910),
        textPrimary = Color(0xFF1C2824),
        textMuted = Color(0xFF61706B),
        navBg = Color(0xFFFFFFFF),
        patternTint = Color(0xFFD6B668),
        success = Color(0xFF1A7F5A),
        danger = Color(0xFFB9433E)
    )

    val ParchmentSage = RafiqPalette(
        id = AppThemeId.PARCHMENT_SAGE,
        isDark = false,
        background = Color(0xFFF4EDE1),
        surface = Color(0xFFFCF9F3),
        surfaceAlt = Color(0xFFEAE0CE),
        border = Color(0xFFDDD1BC),
        headerStart = Color(0xFF455744),
        headerMid = Color(0xFF566B54),
        headerEnd = Color(0xFF677E65),
        headerText = Color(0xFFFCF9F3),
        headerMuted = Color(0xD1FCF9F3),
        primary = Color(0xFF526650),
        primarySoft = Color(0xFFE4EBE1),
        onPrimary = Color(0xFFFFFFFF),
        accent = Color(0xFFA97149),
        accentSoft = Color(0xFFF6EADF),
        onAccent = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF2B241C),
        textMuted = Color(0xFF6F6355),
        navBg = Color(0xFFFCF9F3),
        patternTint = Color(0xFFE5CFAF),
        success = Color(0xFF47724D),
        danger = Color(0xFFA64B3C)
    )

    val MidnightNoor = RafiqPalette(
        id = AppThemeId.MIDNIGHT_NOOR,
        isDark = true,
        background = Color(0xFF0C121C),
        surface = Color(0xFF141D2B),
        surfaceAlt = Color(0xFF1B2739),
        border = Color(0xFF243349),
        headerStart = Color(0xFF0F2033),
        headerMid = Color(0xFF163044),
        headerEnd = Color(0xFF12404A),
        headerText = Color(0xFFF1F5F9),
        headerMuted = Color(0xB8E2E8F0),
        primary = Color(0xFF2DD4BF),
        primarySoft = Color(0xFF16343A),
        onPrimary = Color(0xFF062023),
        accent = Color(0xFFDFBA6E),
        accentSoft = Color(0xFF2F2819),
        onAccent = Color(0xFF1B160C),
        textPrimary = Color(0xFFEEF2F7),
        textMuted = Color(0xFF94A3B8),
        navBg = Color(0xFF111926),
        patternTint = Color(0xFFDFBA6E),
        success = Color(0xFF34D399),
        danger = Color(0xFFF87171)
    )

    val AndalusianLight = RafiqPalette(
        id = AppThemeId.ANDALUSIAN_LIGHT,
        isDark = false,
        background = Color(0xFFF6F8F9),
        surface = Color(0xFFFFFFFF),
        surfaceAlt = Color(0xFFEBF1F4),
        border = Color(0xFFDCE5EA),
        headerStart = Color(0xFF122A42),
        headerMid = Color(0xFF194462),
        headerEnd = Color(0xFF1D6E75),
        headerText = Color(0xFFF8FAFC),
        headerMuted = Color(0xC9F8FAFC),
        primary = Color(0xFF194462),
        primarySoft = Color(0xFFE5EEF4),
        onPrimary = Color(0xFFFFFFFF),
        accent = Color(0xFFC97B5E),
        accentSoft = Color(0xFFF9ECE6),
        onAccent = Color(0xFFFFFFFF),
        textPrimary = Color(0xFF162432),
        textMuted = Color(0xFF5D7082),
        navBg = Color(0xFFFFFFFF),
        patternTint = Color(0xFF9ED6D8),
        success = Color(0xFF1D7D72),
        danger = Color(0xFFC0534A)
    )

    fun forId(id: AppThemeId): RafiqPalette = when (id) {
        AppThemeId.EMERALD_GOLD -> EmeraldGold
        AppThemeId.PARCHMENT_SAGE -> ParchmentSage
        AppThemeId.MIDNIGHT_NOOR -> MidnightNoor
        AppThemeId.ANDALUSIAN_LIGHT -> AndalusianLight
    }
}

private val LocalRafiqPalette = staticCompositionLocalOf { RafiqPalettes.EmeraldGold }

object RafiqThemeTokens {
    val palette: RafiqPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalRafiqPalette.current
}

private val RafiqShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RafiqTheme(
    themeId: AppThemeId = AppThemeId.EMERALD_GOLD,
    content: @Composable () -> Unit
) {
    val target = RafiqPalettes.forId(themeId)
    val animSpec = tween<Color>(durationMillis = 320)

    val animated = target.copy(
        background = animateColorAsState(target.background, animSpec, label = "bg").value,
        surface = animateColorAsState(target.surface, animSpec, label = "surface").value,
        surfaceAlt = animateColorAsState(target.surfaceAlt, animSpec, label = "surfaceAlt").value,
        border = animateColorAsState(target.border, animSpec, label = "border").value,
        headerStart = animateColorAsState(target.headerStart, animSpec, label = "hs").value,
        headerMid = animateColorAsState(target.headerMid, animSpec, label = "hm").value,
        headerEnd = animateColorAsState(target.headerEnd, animSpec, label = "he").value,
        primary = animateColorAsState(target.primary, animSpec, label = "primary").value,
        primarySoft = animateColorAsState(target.primarySoft, animSpec, label = "primarySoft").value,
        onPrimary = animateColorAsState(target.onPrimary, animSpec, label = "onPrimary").value,
        accent = animateColorAsState(target.accent, animSpec, label = "accent").value,
        accentSoft = animateColorAsState(target.accentSoft, animSpec, label = "accentSoft").value,
        textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "text").value,
        textMuted = animateColorAsState(target.textMuted, animSpec, label = "muted").value,
        navBg = animateColorAsState(target.navBg, animSpec, label = "navBg").value,
        patternTint = animateColorAsState(target.patternTint, animSpec, label = "pattern").value
    )

    val colorScheme: ColorScheme = if (target.isDark) {
        darkColorScheme(
            primary = animated.primary,
            onPrimary = animated.onPrimary,
            secondary = animated.accent,
            onSecondary = animated.onAccent,
            background = animated.background,
            onBackground = animated.textPrimary,
            surface = animated.surface,
            onSurface = animated.textPrimary,
            surfaceVariant = animated.surfaceAlt,
            onSurfaceVariant = animated.textMuted,
            outline = animated.border
        )
    } else {
        lightColorScheme(
            primary = animated.primary,
            onPrimary = animated.onPrimary,
            secondary = animated.accent,
            onSecondary = animated.onAccent,
            background = animated.background,
            onBackground = animated.textPrimary,
            surface = animated.surface,
            onSurface = animated.textPrimary,
            surfaceVariant = animated.surfaceAlt,
            onSurfaceVariant = animated.textMuted,
            outline = animated.border
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = !target.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalRafiqPalette provides animated
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RafiqTypography,
            shapes = RafiqShapes,
            content = content
        )
    }
}
