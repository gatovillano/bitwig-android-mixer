package com.bitwig.androidmixer.ui.theme

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.bitwig.androidmixer.BuildConfig

val BitwigOrange = Color(0xFFFF6B00)
val BitwigBg = Color(0xFF141518)
val BitwigSurface = Color(0xFF1E2025)
val BitwigSurfaceVariant = Color(0xFF2A2D34)
val BitwigText = Color(0xFFECEEF2)
val BitwigMutedText = Color(0xFF9AA0AA)
val BitwigGreen = Color(0xFF2ECC71)
val BitwigRed = Color(0xFFE74C3C)
val BitwigYellow = Color(0xFFF1C40F)
val BitwigCyan = Color(0xFF00BCD4)

@Immutable
data class BitwigPalette(
    val bg: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val text: Color,
    val mutedText: Color,
    val border: Color,
    val orange: Color,
    val green: Color,
    val red: Color,
    val yellow: Color,
    val cyan: Color,
    val onAccent: Color
)

val StandardPalette = BitwigPalette(
    bg = BitwigBg,
    surface = BitwigSurface,
    surfaceVariant = BitwigSurfaceVariant,
    text = BitwigText,
    mutedText = BitwigMutedText,
    border = BitwigSurfaceVariant,
    orange = BitwigOrange,
    green = BitwigGreen,
    red = BitwigRed,
    yellow = BitwigYellow,
    cyan = BitwigCyan,
    onAccent = Color.Black
)

val EInkPalette = BitwigPalette(
    bg = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFEEEEEE),
    text = Color.Black,
    mutedText = Color(0xFF333333),
    border = Color.Black,
    orange = Color.Black,
    green = Color.Black,
    red = Color.Black,
    yellow = Color.Black,
    cyan = Color.Black,
    onAccent = Color.White
)

val LocalEInkMode = compositionLocalOf { BuildConfig.IS_EINK }
val LocalBitwigColors = compositionLocalOf { if (BuildConfig.IS_EINK) EInkPalette else StandardPalette }

private val DarkColorScheme = darkColorScheme(
    primary = BitwigOrange,
    onPrimary = Color.Black,
    secondary = BitwigCyan,
    background = BitwigBg,
    surface = BitwigSurface,
    surfaceVariant = BitwigSurfaceVariant,
    onBackground = BitwigText,
    onSurface = BitwigText,
    onSurfaceVariant = BitwigMutedText
)

private val EInkColorScheme = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    secondary = Color.Black,
    onSecondary = Color.White,
    background = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFEEEEEE),
    onBackground = Color.Black,
    onSurface = Color.Black,
    onSurfaceVariant = Color(0xFF333333),
    outline = Color.Black
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BitwigMixerTheme(
    isEInk: Boolean = BuildConfig.IS_EINK,
    content: @Composable () -> Unit
) {
    val palette = if (isEInk) EInkPalette else StandardPalette
    val colorScheme = if (isEInk) EInkColorScheme else DarkColorScheme

    if (isEInk) {
        CompositionLocalProvider(
            LocalEInkMode provides true,
            LocalBitwigColors provides palette,
            LocalRippleConfiguration provides null
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                content = content
            )
        }
    } else {
        CompositionLocalProvider(
            LocalEInkMode provides false,
            LocalBitwigColors provides palette
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                content = content
            )
        }
    }
}

fun parseHexColor(hex: String, fallback: Color = BitwigOrange): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun trackAccentColor(hex: String, isEInk: Boolean, fallback: Color = BitwigOrange): Color {
    return if (isEInk) Color.Black else parseHexColor(hex, fallback)
}
