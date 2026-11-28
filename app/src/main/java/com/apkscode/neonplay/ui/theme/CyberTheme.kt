package com.apkscode.neonplay.ui.theme

import android.app.Activity
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class NeonColors(
    val Cyan: Color,
    val Magenta: Color,
    val Lime: Color,
    val Yellow: Color,
    val Purple: Color,
    val Orange: Color,
    val Verde: Color,
    val Plata: Color,
    val Rosa: Color,
    val Nocturno: Color,
    val Danger: Color,
    val Bg: Color,
    val BgDeep: Color,
    val Surface: Color,
    val Surface2: Color,
    val Surface3: Color,
    val Text: Color,
    val Dim: Color,
    val Dim2: Color,
    val Grid: Color,
)

val DarkNeon = NeonColors(
    Cyan = Color(0xFF00F0FF),
    Magenta = Color(0xFFFF2BD6),
    Lime = Color(0xFF39FF14),
    Yellow = Color(0xFFF9F871),
    Purple = Color(0xFF7A5CFF),
    Orange = Color(0xFFFF8A00),
    Verde = Color(0xFF22FFB3),
    Plata = Color(0xFFD6E6FF),
    Rosa = Color(0xFFFF5FA8),
    Nocturno = Color(0xFF3D6BFF),
    Danger = Color(0xFFFF3B5C),
    Bg = Color(0xFF04060D),
    BgDeep = Color(0xFF02030A),
    Surface = Color(0xFF0A1020),
    Surface2 = Color(0xFF111A30),
    Surface3 = Color(0xFF17243F),
    Text = Color(0xFFE6F7FF),
    Dim = Color(0xFF7C93B4),
    Dim2 = Color(0xFF43566F),
    Grid = Color(0xFF0E2A3A),
)

val LightNeon = NeonColors(
    Cyan = Color(0xFF007C8A),
    Magenta = Color(0xFFA3128D),
    Lime = Color(0xFF1F8A2B),
    Yellow = Color(0xFF8A6E00),
    Purple = Color(0xFF4B32B3),
    Orange = Color(0xFF9A4A00),
    Verde = Color(0xFF116B54),
    Plata = Color(0xFF4A5D75),
    Rosa = Color(0xFFA81263),
    Nocturno = Color(0xFF2A4FBF),
    Danger = Color(0xFFC2183B),
    Bg = Color(0xFFF2F6FC),
    BgDeep = Color(0xFFE5ECF7),
    Surface = Color(0xFFFFFFFF),
    Surface2 = Color(0xFFEFF4FB),
    Surface3 = Color(0xFFDAE4F1),
    Text = Color(0xFF101B2D),
    Dim = Color(0xFF53657F),
    Dim2 = Color(0xFF8FA0B7),
    Grid = Color(0xFFD5E2F0),
)

val LocalNeon = compositionLocalOf { DarkNeon }

val Neon: NeonColors
    @Composable get() = LocalNeon.current

@Immutable
data class CyberPalette(
    val accent: Color = DarkNeon.Cyan,
    val accent2: Color = DarkNeon.Magenta,
    val dark: Boolean = true,
    val scanlines: Boolean = true,
    val grid: Boolean = true,
    val hud: Boolean = true,
    val glow: Boolean = true,
    val animation: UiAnimation = UiAnimation.FADE,
    val animDurationMs: Int = 200,
)

val LocalCyber = compositionLocalOf { CyberPalette() }

val CyberMono = FontFamily.Monospace
val CyberSans = FontFamily.SansSerif

val CyberTypography = androidx.compose.material3.Typography(
    displayLarge = TextStyle(fontFamily = CyberSans, fontWeight = FontWeight.Black, fontSize = 44.sp, letterSpacing = (-1.5).sp),
    headlineLarge = TextStyle(fontFamily = CyberSans, fontWeight = FontWeight.Black, fontSize = 30.sp, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontFamily = CyberSans, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = CyberSans, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = CyberSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = CyberSans, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = CyberSans, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    labelLarge = TextStyle(fontFamily = CyberMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp),
    labelMedium = TextStyle(fontFamily = CyberMono, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp),
    labelSmall = TextStyle(fontFamily = CyberMono, fontWeight = FontWeight.Normal, fontSize = 9.sp, letterSpacing = 0.8.sp),
)

private fun readableOnLight(color: Color): Color = Color(
    red = color.red * 0.62f,
    green = color.green * 0.62f,
    blue = color.blue * 0.62f,
    alpha = color.alpha,
    colorSpace = color.colorSpace,
)

@Composable
fun CyberTheme(
    palette: CyberPalette = CyberPalette(),
    content: @Composable () -> Unit,
) {
    val colors = if (palette.dark) DarkNeon else LightNeon
    val accent = if (palette.dark) palette.accent else readableOnLight(palette.accent)
    val accent2 = if (palette.dark) palette.accent2 else readableOnLight(palette.accent2)
    val effective = palette.copy(accent = accent, accent2 = accent2)
    val onPrimary = if (palette.dark) colors.Bg else Color.White

    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = colors.Bg.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !palette.dark
            controller.isAppearanceLightNavigationBars = !palette.dark
        }
    }

    val scheme = if (palette.dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onPrimary,
            primaryContainer = accent.copy(alpha = 0.15f),
            onPrimaryContainer = accent,
            secondary = accent2,
            onSecondary = onPrimary,
            tertiary = colors.Lime,
            background = colors.Bg,
            onBackground = colors.Text,
            surface = colors.Surface,
            onSurface = colors.Text,
            surfaceVariant = colors.Surface2,
            onSurfaceVariant = colors.Dim,
            outline = colors.Dim2,
            error = colors.Danger,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onPrimary,
            primaryContainer = accent.copy(alpha = 0.12f),
            onPrimaryContainer = accent,
            secondary = accent2,
            onSecondary = onPrimary,
            tertiary = colors.Lime,
            background = colors.Bg,
            onBackground = colors.Text,
            surface = colors.Surface,
            onSurface = colors.Text,
            surfaceVariant = colors.Surface2,
            onSurfaceVariant = colors.Dim,
            outline = colors.Dim2,
            error = colors.Danger,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = CyberTypography) {
        CompositionLocalProvider(
            LocalNeon provides colors,
            LocalCyber provides effective,
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = accent,
                backgroundColor = accent.copy(alpha = 0.35f),
            ),
            content = content,
        )
    }
}
