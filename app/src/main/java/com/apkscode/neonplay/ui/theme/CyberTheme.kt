package com.apkscode.neonplay.ui.theme

import android.app.Activity
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

object Neon {
    val Cyan = Color(0xFF00F0FF)
    val Magenta = Color(0xFFFF2BD6)
    val Lime = Color(0xFF39FF14)
    val Yellow = Color(0xFFF9F871)
    val Purple = Color(0xFF7A5CFF)
    val Orange = Color(0xFFFF8A00)
    val Verde = Color(0xFF22FFB3)
    val Plata = Color(0xFFD6E6FF)
    val Rosa = Color(0xFFFF5FA8)
    val Nocturno = Color(0xFF3D6BFF)
    val Danger = Color(0xFFFF3B5C)

    val Bg = Color(0xFF04060D)
    val BgDeep = Color(0xFF02030A)
    val Surface = Color(0xFF0A1020)
    val Surface2 = Color(0xFF111A30)
    val Surface3 = Color(0xFF17243F)
    val Text = Color(0xFFE6F7FF)
    val Dim = Color(0xFF7C93B4)
    val Dim2 = Color(0xFF43566F)
    val Grid = Color(0xFF0E2A3A)
}

@Immutable
data class CyberPalette(
    val accent: Color = Neon.Cyan,
    val accent2: Color = Neon.Magenta,
    val scanlines: Boolean = true,
    val grid: Boolean = true,
    val hud: Boolean = true,
    val glow: Boolean = true,
    val animation: UiAnimation = UiAnimation.FADE,
    val animDurationMs: Int = 200,
)

val LocalCyber = staticCompositionLocalOf { CyberPalette() }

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

@Composable
fun CyberTheme(
    palette: CyberPalette = CyberPalette(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
    }
    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = Neon.Bg,
        primaryContainer = palette.accent.copy(alpha = 0.15f),
        onPrimaryContainer = palette.accent,
        secondary = palette.accent2,
        onSecondary = Neon.Bg,
        tertiary = Neon.Lime,
        background = Neon.Bg,
        onBackground = Neon.Text,
        surface = Neon.Surface,
        onSurface = Neon.Text,
        surfaceVariant = Neon.Surface2,
        onSurfaceVariant = Neon.Dim,
        outline = Neon.Dim2,
        error = Neon.Danger,
    )
    MaterialTheme(colorScheme = scheme, typography = CyberTypography) {
        CompositionLocalProvider(
            LocalCyber provides palette,
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = palette.accent,
                backgroundColor = palette.accent.copy(alpha = 0.35f),
            ),
            content = content,
        )
    }
}
