package pt.weightwatcher.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import pt.weightwatcher.app.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Uma paleta de cor da app. Cores lisas e saturadas (nada de gradientes "genéricos"):
 * [hero] é o bloco grande do Início, [pop] e [pop2] são as cores dos autocolantes e rabiscos.
 */
data class Palette(
    val id: String,
    val name: String,
    val primaryLight: Color,
    val primaryDark: Color,
    val containerLight: Color,
    val containerDark: Color,
    val onContainerLight: Color,
    val onContainerDark: Color,
    val hero: Color,
    val pop: Color,
    val pop2: Color,
) {
    /** Amostra usada nas definições. */
    val gradient get() = listOf(hero, hero, pop)
}

object Palettes {
    val all = listOf(
        Palette("astra", "Astra", Color(0xFF2F5BFF), Color(0xFF9DB2FF), Color(0xFFDDE5FF), Color(0xFF1E3AA8), Color(0xFF0A1A5C), Color(0xFFDDE5FF),
            hero = Color(0xFF2F5BFF), pop = Color(0xFFFFD23F), pop2 = Color(0xFFFF7AB6)),
        Palette("oceano", "Oceano", Color(0xFF00897B), Color(0xFF5FE3D0), Color(0xFFCCF5EE), Color(0xFF00574E), Color(0xFF00201C), Color(0xFFCCF5EE),
            hero = Color(0xFF00A99D), pop = Color(0xFFFF8A5B), pop2 = Color(0xFFFFE066)),
        Palette("floresta", "Floresta", Color(0xFF1E9E4A), Color(0xFF7EE29C), Color(0xFFD3F7DD), Color(0xFF0B5E2A), Color(0xFF00210C), Color(0xFFD3F7DD),
            hero = Color(0xFF22B35A), pop = Color(0xFFFFE14D), pop2 = Color(0xFF8E7CFF)),
        Palette("sol", "Pôr do sol", Color(0xFFE5531A), Color(0xFFFFB08F), Color(0xFFFFE2D4), Color(0xFF8A2C08), Color(0xFF3A0B00), Color(0xFFFFE2D4),
            hero = Color(0xFFFF6B2C), pop = Color(0xFF7B5CFF), pop2 = Color(0xFFFFD23F)),
        Palette("framboesa", "Framboesa", Color(0xFFD81B60), Color(0xFFFF9EC2), Color(0xFFFFDCE8), Color(0xFF8A0E3C), Color(0xFF3E001A), Color(0xFFFFDCE8),
            hero = Color(0xFFE8356D), pop = Color(0xFFFFD23F), pop2 = Color(0xFF39D0C3)),
    )
    fun byId(id: String?) = all.firstOrNull { it.id == id } ?: all.first()
}

/** "Tinta" dos contornos e sombras (estilo autocolante). */
object Ink {
    val light = Color(0xFF1D1A2B)
    val dark = Color(0xFF060510)
    val borderDark = Color(0xFF3E3858)
}

/** Cores fixas por área, para distinguir à primeira vista. */
enum class Area(val light: Color, val dark: Color, val containerLight: Color, val containerDark: Color) {
    PESO(Color(0xFF6A4CFF), Color(0xFFB9A8FF), Color(0xFFE8E1FF), Color(0xFF30246E)),
    MEDIDAS(Color(0xFF0AA5B5), Color(0xFF62E6F0), Color(0xFFCFF6F9), Color(0xFF0A4248)),
    COMIDA(Color(0xFFF27A12), Color(0xFFFFB066), Color(0xFFFFE6CC), Color(0xFF5E2F05)),
    TREINO(Color(0xFFF0405E), Color(0xFFFF8DA2), Color(0xFFFFDDE3), Color(0xFF611526)),
    SUGESTOES(Color(0xFFD69A00), Color(0xFFFFCE45), Color(0xFFFFF1C2), Color(0xFF4F3800)),
    PROTEINA(Color(0xFF14A86F), Color(0xFF55E3AE), Color(0xFFCFF6E4), Color(0xFF0A4430)),
    PLANO(Color(0xFF2F5BFF), Color(0xFF9DB2FF), Color(0xFFDDE5FF), Color(0xFF1E2F78)),
}

/** Cores dos níveis de treino. */
object LevelColors {
    val beginner = Color(0xFF14A86F)
    val intermediate = Color(0xFFF08A00)
    val advanced = Color(0xFFF0405E)
}

val LocalDark = staticCompositionLocalOf { false }
val LocalPalette = staticCompositionLocalOf { Palettes.all.first() }

@Composable @ReadOnlyComposable fun Area.color(): Color = if (LocalDark.current) dark else light
@Composable @ReadOnlyComposable fun Area.container(): Color = if (LocalDark.current) containerDark else containerLight

/** Compatibilidade com o código existente. */
object AstraColors {
    val Indigo = Color(0xFF6A4CFF)
    val Gold = Color(0xFFFFD23F)
    val Mint = Color(0xFF14A86F)
    /** Fundo do cartão de destaque: cor lisa da paleta. */
    val heroGradient: Brush @Composable @ReadOnlyComposable get() = androidx.compose.ui.graphics.SolidColor(LocalPalette.current.hero)
    val ink: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Ink.dark else Ink.light
    val border: Color @Composable @ReadOnlyComposable get() = if (LocalDark.current) Ink.borderDark else Ink.light
}

private fun lightScheme(p: Palette): ColorScheme = lightColorScheme(
    primary = p.primaryLight, onPrimary = Color.White,
    primaryContainer = p.containerLight, onPrimaryContainer = p.onContainerLight,
    secondary = Color(0xFF14A86F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6ECDD), onSecondaryContainer = Color(0xFF2B2231),
    tertiary = Color(0xFFD69A00), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF1C2), onTertiaryContainer = Color(0xFF3F2A00),
    error = Color(0xFFE5303F),
    background = Color(0xFFFFF6E9), onBackground = Ink.light,
    surface = Color(0xFFFFF6E9), onSurface = Ink.light,
    surfaceVariant = Color(0xFFF3E6D3), onSurfaceVariant = Color(0xFF6A5F70),
    outline = Color(0xFF8E8496), outlineVariant = Color(0xFFEADCC8),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFFCF6), surfaceContainer = Color(0xFFFFFDF8),
    surfaceContainerHigh = Color(0xFFFBEFDD), surfaceContainerHighest = Color(0xFFFFFDF8),
)

private fun darkScheme(p: Palette): ColorScheme = darkColorScheme(
    primary = p.primaryDark, onPrimary = Color(0xFF14122B),
    primaryContainer = p.containerDark, onPrimaryContainer = p.onContainerDark,
    secondary = Color(0xFF55E3AE), onSecondary = Color(0xFF003828),
    secondaryContainer = Color(0xFF2C2540), onSecondaryContainer = Color(0xFFEAE4F6),
    tertiary = Color(0xFFFFCE45), onTertiary = Color(0xFF3F2A00),
    tertiaryContainer = Color(0xFF4F3800), onTertiaryContainer = Color(0xFFFFF1C2),
    error = Color(0xFFFF7A85),
    background = Color(0xFF15121F), onBackground = Color(0xFFF4EFFA),
    surface = Color(0xFF15121F), onSurface = Color(0xFFF4EFFA),
    surfaceVariant = Color(0xFF2E2842), onSurfaceVariant = Color(0xFFB9B0CC),
    outline = Color(0xFF5A5275), outlineVariant = Color(0xFF2E2842),
    surfaceContainerLowest = Color(0xFF0F0D17), surfaceContainerLow = Color(0xFF1C1829),
    surfaceContainer = Color(0xFF221D33), surfaceContainerHigh = Color(0xFF2A243D),
    surfaceContainerHighest = Color(0xFF262038),
)

private val AstraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Títulos e números: Bricolage Grotesque (tem personalidade, sem ser infantil). */
val Display = FontFamily(
    Font(R.font.bricolage_600, FontWeight.SemiBold),
    Font(R.font.bricolage_800, FontWeight.Bold),
    Font(R.font.bricolage_800, FontWeight.ExtraBold),
)
/** Texto corrido: Nunito, arredondada e simpática. */
val Body = FontFamily(
    Font(R.font.nunito_400, FontWeight.Normal),
    Font(R.font.nunito_600, FontWeight.Medium),
    Font(R.font.nunito_700, FontWeight.SemiBold),
    Font(R.font.nunito_800, FontWeight.Bold),
    Font(R.font.nunito_800, FontWeight.ExtraBold),
)

private val base = Typography()
private fun TextStyle.d(w: FontWeight, ls: Double = 0.0) = copy(fontFamily = Display, fontWeight = w, letterSpacing = ls.sp)
private fun TextStyle.b(w: FontWeight) = copy(fontFamily = Body, fontWeight = w)
private val AstraType = Typography(
    displayLarge = base.displayLarge.d(FontWeight.ExtraBold, -1.5),
    displayMedium = base.displayMedium.d(FontWeight.ExtraBold, -1.2),
    displaySmall = base.displaySmall.d(FontWeight.ExtraBold, -1.0),
    headlineLarge = base.headlineLarge.d(FontWeight.ExtraBold, -0.8),
    headlineMedium = base.headlineMedium.d(FontWeight.ExtraBold, -0.6),
    headlineSmall = base.headlineSmall.d(FontWeight.Bold, -0.4),
    titleLarge = base.titleLarge.d(FontWeight.Bold, -0.3),
    titleMedium = base.titleMedium.d(FontWeight.SemiBold, -0.1),
    titleSmall = base.titleSmall.b(FontWeight.Bold),
    bodyLarge = base.bodyLarge.b(FontWeight.Normal),
    bodyMedium = base.bodyMedium.b(FontWeight.Normal),
    bodySmall = base.bodySmall.b(FontWeight.Medium),
    labelLarge = base.labelLarge.b(FontWeight.Bold),
    labelMedium = base.labelMedium.b(FontWeight.Bold).copy(letterSpacing = 0.3.sp),
    labelSmall = base.labelSmall.b(FontWeight.SemiBold),
)

/** Estilo das etiquetas pequenas por cima dos números (ex.: "PESO ATUAL"). */
val OverlineStyle = TextStyle(fontFamily = Body, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)

@Composable
fun AstraTheme(mode: String = "system", palette: String = "astra", content: @Composable () -> Unit) {
    val dark = when (mode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val p = Palettes.byId(palette)
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(LocalDark provides dark, LocalPalette provides p) {
        MaterialTheme(
            colorScheme = if (dark) darkScheme(p) else lightScheme(p),
            shapes = AstraShapes,
            typography = AstraType,
            content = content,
        )
    }
}
