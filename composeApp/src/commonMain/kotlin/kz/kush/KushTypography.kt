package kz.kush

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kz.kush.resources.Res
import kz.kush.resources.bodoni_moda
import kz.kush.resources.inter
import kz.kush.resources.lora
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

private val LocalHeadingFont = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
private val LocalBrandFont = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
internal val KushHeadingFont: FontFamily @Composable get() = LocalHeadingFont.current
internal val KushBrandFont: FontFamily @Composable get() = LocalBrandFont.current

@OptIn(ExperimentalResourceApi::class, ExperimentalTextApi::class)
@Composable
private fun variableFamily(resource: FontResource): FontFamily = FontFamily(
    Font(resource, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(resource, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
)

@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun KushTheme(scheme: ColorScheme, lang: Language, content: @Composable () -> Unit) {
    // TamaqAI's published typography: Inter for UI/numeric figures, Lora for RU/KK
    // headings and Bodoni Moda for EN headings. No system Georgia file is bundled.
    val ui = variableFamily(Res.font.inter)
    val brand = FontFamily(Font(Res.font.bodoni_moda, FontWeight.Normal))
    val heading = when (lang) {
        Language.EN -> brand
        Language.RU, Language.KK -> variableFamily(Res.font.lora)
    }
    CompositionLocalProvider(LocalHeadingFont provides heading, LocalBrandFont provides brand) {
        MaterialTheme(colorScheme = scheme, typography = tamaqTypography(ui, heading), content = content)
    }
}

private fun tamaqTypography(ui: FontFamily, heading: FontFamily): Typography {
    fun style(size: Int, line: Int, semi: Boolean = false, title: Boolean = false, spacing: Float = 0f) = TextStyle(
        fontFamily = if (title) heading else ui,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = spacing.sp,
        fontWeight = if (semi && !title) FontWeight.SemiBold else FontWeight.Normal,
        fontFeatureSettings = if (title) null else "tnum",
    )
    return Typography(
        displayLarge = style(48, 58, true, spacing = -1f),
        displayMedium = style(44, 54, true, spacing = -.8f),
        displaySmall = style(40, 50, true, spacing = -.6f),
        headlineLarge = style(32, 42, title = true),
        headlineMedium = style(26, 35, title = true),
        headlineSmall = style(22, 30, title = true),
        titleLarge = style(19, 27, title = true),
        titleMedium = style(16, 23, true),
        titleSmall = style(14, 21, true),
        bodyLarge = style(16, 24),
        bodyMedium = style(14, 21),
        bodySmall = style(12, 18),
        labelLarge = style(14, 20, true),
        labelMedium = style(12, 18, true),
        labelSmall = style(11, 16, true),
    )
}
