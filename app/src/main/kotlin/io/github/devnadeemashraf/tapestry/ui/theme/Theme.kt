package io.github.devnadeemashraf.tapestry.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.devnadeemashraf.tapestry.R

val Cobalt = Color(0xFF1C4FD8)
val Ink = Color(0xFF14204A)
val Paper = Color(0xFFEEF3FF)
val Magenta = Color(0xFFDB1F64)
val Marigold = Color(0xFFFFB01F)
val Leaf = Color(0xFF08784F)

/** Roles Material has no slot for. */
@Immutable
data class SkyColors(
    val sky: Color,
    val onSky: Color,
    val thread: Color,
    val threadFaint: Color,
    val saved: Color,
    val onSaved: Color,
)

internal val LightSky = SkyColors(Cobalt, Color.White, Color(0xFFD81E63), Color(0xFF7886B5), Leaf, Color.White)
private val DarkSky = SkyColors(Color(0xFF1A3FAE), Color.White, Color(0xFFF2598F), Color(0xFF6573A3), Color(0xFF0B5F42), Color(0xFFE2FFF1))
private val LocalSky = staticCompositionLocalOf { LightSky }

private val Light = lightColorScheme(
    primary = Cobalt, onPrimary = Color.White, primaryContainer = Color(0xFFD5E0FF), onPrimaryContainer = Ink,
    secondary = Cobalt, onSecondary = Color.White, secondaryContainer = Color(0xFFCFDCFF), onSecondaryContainer = Ink,
    tertiary = Leaf, onTertiary = Color.White, tertiaryContainer = Color(0xFFC9F0DF), onTertiaryContainer = Color(0xFF00301F),
    background = Paper, onBackground = Ink, surface = Paper, onSurface = Ink,
    surfaceVariant = Color(0xFFDDE6FD), onSurfaceVariant = Color(0xFF46537F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF7F9FF), surfaceContainer = Color(0xFFE2EAFF),
    surfaceContainerHigh = Color(0xFFDAE4FF), surfaceContainerHighest = Color(0xFFD1DDFD),
    outline = Color(0xFF6B78A5), outlineVariant = Color(0xFFBFCCF0),
    inverseSurface = Ink, inverseOnSurface = Paper, inversePrimary = Color(0xFFABC0FF),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFABC0FF), onPrimary = Color(0xFF0A2472), primaryContainer = Color(0xFF274BB4), onPrimaryContainer = Color(0xFFE4EAFF),
    secondary = Color(0xFFABC0FF), onSecondary = Color(0xFF0A2472), secondaryContainer = Color(0xFF2B3E7D), onSecondaryContainer = Color(0xFFE4EAFF),
    tertiary = Color(0xFF7ADBB0), onTertiary = Color(0xFF003824), tertiaryContainer = Color(0xFF0B5F42), onTertiaryContainer = Color(0xFFC9F0DF),
    background = Color(0xFF0B1230), onBackground = Color(0xFFE4EAFF), surface = Color(0xFF0B1230), onSurface = Color(0xFFE4EAFF),
    surfaceVariant = Color(0xFF26315C), onSurfaceVariant = Color(0xFFB3BEE4),
    surfaceContainerLowest = Color(0xFF070C22), surfaceContainerLow = Color(0xFF10193D), surfaceContainer = Color(0xFF151F48),
    surfaceContainerHigh = Color(0xFF1C2754), surfaceContainerHighest = Color(0xFF243062),
    outline = Color(0xFF7F8BB8), outlineVariant = Color(0xFF34406F),
    inverseSurface = Paper, inverseOnSurface = Ink, inversePrimary = Cobalt,
)

@OptIn(ExperimentalTextApi::class)
private fun anek(width: Float) = FontFamily(
    listOf(400, 500, 600, 700, 800).map {
        Font(
            R.font.anek_latin,
            FontWeight(it),
            variationSettings = FontVariation.Settings(FontVariation.weight(it), FontVariation.width(width)),
        )
    },
)

private val Anek = anek(100f)
private val AnekNarrow = anek(80f)
private const val TABULAR = "tnum"

private val Type = Typography().let { base ->
    fun TextStyle.set(weight: Int, family: FontFamily = Anek) =
        copy(fontFamily = family, fontWeight = FontWeight(weight), fontFeatureSettings = TABULAR, letterSpacing = 0.sp)
    Typography(
        displayLarge = base.displayLarge.set(700, AnekNarrow).copy(fontSize = 76.sp, lineHeight = 76.sp, letterSpacing = (-0.02).em),
        displayMedium = base.displayMedium.set(700, AnekNarrow).copy(letterSpacing = (-0.01).em),
        displaySmall = base.displaySmall.set(700, AnekNarrow),
        headlineLarge = base.headlineLarge.set(700),
        headlineMedium = base.headlineMedium.set(700),
        headlineSmall = base.headlineSmall.set(700),
        titleLarge = base.titleLarge.set(700).copy(lineHeight = 25.sp),
        titleMedium = base.titleMedium.set(600).copy(fontSize = 17.sp),
        titleSmall = base.titleSmall.set(600),
        bodyLarge = base.bodyLarge.set(400),
        bodyMedium = base.bodyMedium.set(400).copy(fontSize = 15.sp),
        bodySmall = base.bodySmall.set(400).copy(fontSize = 13.sp),
        labelLarge = base.labelLarge.set(600).copy(fontSize = 15.sp),
        labelMedium = base.labelMedium.set(600).copy(fontSize = 13.sp),
        labelSmall = base.labelSmall.set(600),
    )
}

val MaterialTheme.sky: SkyColors
    @Composable get() = LocalSky.current

@Composable
fun TapestryTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSky provides if (dark) DarkSky else LightSky) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, content = content)
    }
}
