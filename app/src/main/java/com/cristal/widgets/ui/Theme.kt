package com.cristal.widgets.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cristal.widgets.R

/** Colores del sistema de iOS, en claro y oscuro. */
@Immutable
data class IosColors(
    val background: Color,
    val group: Color,
    val elevated: Color,
    val label: Color,
    val secondary: Color,
    val tertiary: Color,
    val separator: Color,
    val fill: Color,
    val segment: Color,
    val accent: Color,
    val green: Color,
    val red: Color,
    val isDark: Boolean,
    /** Fondo sólido para hojas y ventanas flotantes. */
    val sheet: Color = Color(0xFF17171C),
)

/** Paleta oscura e inmersiva (estilo Mochy): todo flota sobre tu fondo difuminado. */
private val Mochy = IosColors(
    background = Color.Transparent,
    group = Color.White.copy(alpha = 0.075f),
    elevated = Color.White.copy(alpha = 0.12f),
    label = Color.White,
    secondary = Color.White.copy(alpha = 0.62f),
    tertiary = Color.White.copy(alpha = 0.36f),
    separator = Color.White.copy(alpha = 0.10f),
    fill = Color.White.copy(alpha = 0.10f),
    segment = Color.White.copy(alpha = 0.92f),
    accent = Color(0xFFC4B5FD),
    green = Color(0xFF30D158),
    red = Color(0xFFFF6B6B),
    isDark = true,
)

val LocalIos = staticCompositionLocalOf { Mochy }

/** Inter: la alternativa libre más parecida a San Francisco, la fuente de iOS. */
val Inter = FontFamily(
    Font(R.font.inter_300, FontWeight.Light),
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
    Font(R.font.inter_900, FontWeight.Black),
)

object IosType {
    val largeTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = 36.sp, letterSpacing = (-0.8).sp)
    val title2 = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 22.sp)
    val headline = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, letterSpacing = (-0.4).sp)
    val body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 17.sp, letterSpacing = (-0.4).sp)
    val callout = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, letterSpacing = (-0.3).sp)
    val subhead = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 15.sp, letterSpacing = (-0.2).sp)
    val footnote = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 13.sp, letterSpacing = (-0.1).sp)
    val caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp)
}

@Composable
fun CristalTheme(content: @Composable () -> Unit) {
    val ios = Mochy
    val scheme = darkColorScheme(
        primary = ios.accent,
        background = Color(0xFF0B0B10),
        surface = ios.sheet,
        surfaceContainerHigh = ios.sheet,
    )
    CompositionLocalProvider(LocalIos provides ios) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
