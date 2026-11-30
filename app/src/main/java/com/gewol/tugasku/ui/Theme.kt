package com.gewol.tugasku.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.gewol.tugasku.R

// Biru mengikuti warna logo (ic_launcher_background #1C70F6).
const val DEFAULT_THEME_COLOR = 8

val Amber = Color(0xFFF59E0B)
val Teal = Color(0xFF14B8A6)

private val ErrorLight = Color(0xFFE5484D)
private val ErrorDark = Color(0xFFFF6B70)
private val InkLight = Color(0xFF14151A)

private fun lightPalette(
    primary: Long,
    container: Long,
    onContainer: Long,
    background: Long,
    variant: Long,
    onVariant: Long,
    outline: Long
): ColorScheme {
    val bg = Color(background)
    val v = Color(variant)
    val s = lerp(bg, Color.White, 0.6f)
    return lightColorScheme(
        primary = Color(primary),
        onPrimary = Color.White,
        primaryContainer = Color(container),
        onPrimaryContainer = Color(onContainer),
        secondary = Color(primary),
        secondaryContainer = Color(container),
        onSecondaryContainer = Color(onContainer),
        tertiaryContainer = Color(container),
        onTertiaryContainer = Color(onContainer),
        background = Color.Transparent,
        onBackground = InkLight,
        surface = s,
        onSurface = InkLight,
        surfaceVariant = v,
        onSurfaceVariant = Color(onVariant),
        outline = Color(outline),
        outlineVariant = Color(outline).copy(alpha = 0.5f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = bg,
        surfaceContainer = s,
        surfaceContainerHigh = v,
        surfaceContainerHighest = lerp(v, Color.Black, 0.04f),
        error = ErrorLight
    )
}

private fun darkPalette(
    primary: Long,
    onPrimary: Long,
    container: Long,
    onContainer: Long,
    background: Long,
    surface: Long,
    variant: Long,
    onVariant: Long,
    outline: Long,
    ink: Long
): ColorScheme {
    val s = Color(surface)
    val v = Color(variant)
    return darkColorScheme(
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        primaryContainer = Color(container),
        onPrimaryContainer = Color(onContainer),
        secondary = Color(primary),
        secondaryContainer = Color(container),
        onSecondaryContainer = Color(onContainer),
        tertiaryContainer = Color(container),
        onTertiaryContainer = Color(onContainer),
        background = Color.Transparent,
        onBackground = Color(ink),
        surface = s,
        onSurface = Color(ink),
        surfaceVariant = v,
        onSurfaceVariant = Color(onVariant),
        outline = Color(outline),
        outlineVariant = Color.White.copy(alpha = 0.10f),
        surfaceContainerLowest = lerp(s, Color.Black, 0.35f),
        surfaceContainerLow = lerp(s, v, 0.30f),
        surfaceContainer = s,
        surfaceContainerHigh = v,
        surfaceContainerHighest = lerp(v, Color.White, 0.06f),
        error = ErrorDark
    )
}

class AppPalette(
    val nameRes: Int,
    val swatch: Color,
    val light: ColorScheme,
    val dark: ColorScheme,
    val hero: List<Color>
)

val APP_PALETTES = listOf(

    AppPalette(
        nameRes = R.string.theme_color_purple,
        swatch = Color(0xFF5B5BD6),
        light = lightPalette(0xFF5B5BD6, 0xFFE7E7FF, 0xFF1B1B66, 0xFFF6F7FB, 0xFFECEEF5, 0xFF5E6272, 0xFFC4C7D4),
        dark = darkPalette(0xFF9494FF, 0xFF14143D, 0xFF2A2B5C, 0xFFE2E2FF, 0xFF0E0F14, 0xFF1A1B23, 0xFF262833, 0xFFA6A9B8, 0xFF4A4D5E, 0xFFEDEEF3),
        hero = listOf(Color(0xFF5B5BD6), Color(0xFF8B5CF6))
    ),

    AppPalette(
        nameRes = R.string.theme_color_emerald,
        swatch = Color(0xFF2EE6C5),
        light = lightColorScheme(
            primary = Color(0xFF0B3A33),
            onPrimary = Color(0xFFE8FFF8),
            primaryContainer = Color(0xFFC9F5E8),
            onPrimaryContainer = Color(0xFF06231C),
            secondary = Color(0xFF0F4A40),
            onSecondary = Color(0xFFE8FFF8),
            secondaryContainer = Color(0xFFD6F7EC),
            onSecondaryContainer = Color(0xFF06231C),
            tertiary = Color(0xFF0F4A40),
            onTertiary = Color(0xFFE8FFF8),
            tertiaryContainer = Color(0xFFD6F7EC),
            onTertiaryContainer = Color(0xFF06231C),
            background = Color.Transparent,
            onBackground = Color(0xFF06231C),
            surface = SoftSurfaceLight,
            onSurface = Color(0xFF06231C),
            surfaceVariant = Color(0xFFDCEEE7),
            onSurfaceVariant = Color(0xFF44645B),
            outline = Color(0xFF2EE6C5).copy(alpha = 0.35f),
            outlineVariant = Color(0xFF2EE6C5).copy(alpha = 0.15f),
            surfaceContainerLowest = Color(0xFFF7FCFA),
            surfaceContainerLow = Color(0xFFF0F9F5),
            surfaceContainer = SoftSurfaceLight,
            surfaceContainerHigh = Color(0xFFE9F5F0),
            surfaceContainerHighest = Color(0xFFDCEEE7),
            error = ErrorLight,
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410E0B),
            inverseSurface = Color(0xFF06231C),
            inverseOnSurface = Color(0xFFE8FFF8),
            inversePrimary = Color(0xFF2EE6C5),
            scrim = Color(0xFF02140F).copy(alpha = 0.32f),
            surfaceTint = Color(0xFF0F4A40)
        ),
        dark = darkColorScheme(
            primary = Color(0xFF2EE6C5),
            onPrimary = Color(0xFF02140F),
            primaryContainer = Color(0xFF0F4A40),
            onPrimaryContainer = Color(0xFFE8FFF8),
            secondary = Color(0xFF2EE6C5),
            onSecondary = Color(0xFF02140F),
            secondaryContainer = Color(0xFF0B3A33),
            onSecondaryContainer = Color(0xFF2EE6C5),
            tertiary = Color(0xFF2EE6C5),
            onTertiary = Color(0xFF02140F),
            tertiaryContainer = Color(0xFF0B3A33),
            onTertiaryContainer = Color(0xFF2EE6C5),
            background = Color.Transparent,
            onBackground = Color(0xFFE8FFF8),
            surface = Color(0xFF06231C),
            onSurface = Color(0xFFE8FFF8),
            surfaceVariant = Color(0xFF0A2E25),
            onSurfaceVariant = Color(0xFF9DBDB3),
            outline = Color(0xFF2EE6C5).copy(alpha = 0.15f),
            outlineVariant = Color.White.copy(alpha = 0.10f),
            surfaceContainerLowest = Color(0xFF02140F),
            surfaceContainerLow = Color(0xFF041A14),
            surfaceContainer = Color(0xFF06231C),
            surfaceContainerHigh = Color(0xFF0A2E25),
            surfaceContainerHighest = Color(0xFF0E3A30),
            error = Color(0xFFFF6B70),
            onError = Color(0xFF02140F),
            errorContainer = Color(0xFF5A1A1E),
            onErrorContainer = Color(0xFFFFB4B8),
            inverseSurface = Color(0xFFE8FFF8),
            inverseOnSurface = Color(0xFF02140F),
            inversePrimary = Color(0xFF2EE6C5),
            scrim = Color(0xFF02140F).copy(alpha = 0.72f),
            surfaceTint = Color(0xFF2EE6C5)
        ),
        hero = listOf(Color(0xFF0F4A40), Color(0xFF2EE6C5))
    ),

    AppPalette(
        nameRes = R.string.theme_color_teal,
        swatch = Color(0xFF0F8F86),
        light = lightPalette(0xFF0F8F86, 0xFFD5F5F1, 0xFF023B37, 0xFFF1F8F8, 0xFFE1EFEE, 0xFF566B69, 0xFFBCD3D1),
        dark = darkPalette(0xFF5EEAD4, 0xFF02332E, 0xFF0F4A44, 0xFFCCFBF1, 0xFF0A1211, 0xFF121D1C, 0xFF1E2C2B, 0xFFA0B8B5, 0xFF3A5350, 0xFFE3F0EE),
        hero = listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
    ),

    AppPalette(
        nameRes = R.string.theme_color_green,
        swatch = Color(0xFF1E8E4E),
        light = lightPalette(0xFF1E8E4E, 0xFFD9F5E3, 0xFF073B1D, 0xFFF2F8F4, 0xFFE3EFE7, 0xFF566A5D, 0xFFBFD3C6),
        dark = darkPalette(0xFF6EDC9A, 0xFF04301A, 0xFF14472B, 0xFFD3F7E1, 0xFF0B120E, 0xFF141D18, 0xFF202C25, 0xFFA2B5A9, 0xFF3D5246, 0xFFE6F0EA),
        hero = listOf(Color(0xFF15803D), Color(0xFF22A55A))
    ),

    AppPalette(
        nameRes = R.string.theme_color_orange,
        swatch = Color(0xFFEA580C),
        light = lightPalette(0xFFEA580C, 0xFFFFE8D6, 0xFF5C2200, 0xFFFBF7F4, 0xFFF3ECE6, 0xFF6B6058, 0xFFD8CCC3),
        dark = darkPalette(0xFFFFB27A, 0xFF3D1A00, 0xFF5A2A0A, 0xFFFFE0CC, 0xFF120E0B, 0xFF1E1814, 0xFF2D2520, 0xFFB8AAA0, 0xFF574A40, 0xFFF0E9E4),
        hero = listOf(Color(0xFFD9480F), Color(0xFFF2711C))
    ),

    AppPalette(
        nameRes = R.string.theme_color_pink,
        swatch = Color(0xFFD6336C),
        light = lightPalette(0xFFD6336C, 0xFFFFDDE9, 0xFF5C0A28, 0xFFFDF4F7, 0xFFF5E6EC, 0xFF6E5560, 0xFFDCC3CD),
        dark = darkPalette(0xFFFF8FB5, 0xFF4D0A25, 0xFF6B1F3F, 0xFFFFD9E6, 0xFF140B0F, 0xFF21151A, 0xFF31202A, 0xFFBBA3AE, 0xFF5C4450, 0xFFF3E8ED),
        hero = listOf(Color(0xFFBE2A5E), Color(0xFFE04C86))
    ),

    AppPalette(
        nameRes = R.string.theme_color_red,
        swatch = Color(0xFFDC2626),
        light = lightPalette(0xFFDC2626, 0xFFFEE2E2, 0xFF5C0A0A, 0xFFFDF5F5, 0xFFF5E8E8, 0xFF6E5858, 0xFFDCC4C4),
        dark = darkPalette(0xFFFF8A8A, 0xFF4D0606, 0xFF6B1A1A, 0xFFFFDAD6, 0xFF140B0B, 0xFF211515, 0xFF312020, 0xFFBBA3A3, 0xFF5C4444, 0xFFF3E8E8),
        hero = listOf(Color(0xFFB91C1C), Color(0xFFEF4444))
    ),

    AppPalette(
        nameRes = R.string.theme_color_amber,
        swatch = Color(0xFFD97706),
        light = lightPalette(0xFFB45309, 0xFFFEF3C7, 0xFF4A2A00, 0xFFFCF9F3, 0xFFF3EDE0, 0xFF6B6350, 0xFFD9CFB8),
        dark = darkPalette(0xFFFBBF24, 0xFF3D2A00, 0xFF5A3F0A, 0xFFFDE9B0, 0xFF120F0A, 0xFF1E1A12, 0xFF2D281C, 0xFFB8AF98, 0xFF574E3A, 0xFFF0ECE2),
        hero = listOf(Color(0xFFB45309), Color(0xFFD97706))
    ),

    AppPalette(
        nameRes = R.string.theme_color_sky,
        swatch = Color(0xFF1C70F6),
        light = lightPalette(0xFF1C70F6, 0xFFE3EEFF, 0xFF0A2A66, 0xFFF4F8FF, 0xFFE7EFFB, 0xFF56657A, 0xFFBFD0E8),
        dark = darkPalette(0xFF7FB0FF, 0xFF08224D, 0xFF14418C, 0xFFDCEBFF, 0xFF0A111A, 0xFF121D2A, 0xFF1D2A3B, 0xFFA0B4CC, 0xFF3A506B, 0xFFE6EFF8),
        hero = listOf(Color(0xFF1C70F6), Color(0xFF38BDF8))
    ),

    AppPalette(
        nameRes = R.string.theme_color_violet,
        swatch = Color(0xFF7C3AED),
        light = lightPalette(0xFF7C3AED, 0xFFEDE4FF, 0xFF2E1065, 0xFFF8F5FD, 0xFFEEE8F7, 0xFF645A78, 0xFFCFC4E0),
        dark = darkPalette(0xFFC4A5FF, 0xFF2A0F5C, 0xFF42278A, 0xFFEBDDFF, 0xFF100C16, 0xFF1B1624, 0xFF2A2338, 0xFFB3A8C6, 0xFF50446A, 0xFFF0EBF7),
        hero = listOf(Color(0xFF6D28D9), Color(0xFFA855F7))
    ),

    AppPalette(
        nameRes = R.string.theme_color_brown,
        swatch = Color(0xFF8D5A3B),
        light = lightPalette(0xFF8D5A3B, 0xFFF6E4D8, 0xFF3E1F0D, 0xFFFAF6F2, 0xFFF0E7DF, 0xFF6B5D53, 0xFFD6C6BA),
        dark = darkPalette(0xFFE0B596, 0xFF3A1E0C, 0xFF5A3A24, 0xFFF6E0D0, 0xFF120E0B, 0xFF1D1713, 0xFF2C241E, 0xFFB8ABA0, 0xFF55473C, 0xFFF0E9E3),
        hero = listOf(Color(0xFF7A4A2E), Color(0xFFA8714F))
    ),

    AppPalette(
        nameRes = R.string.theme_color_slate,
        swatch = Color(0xFF475569),
        light = lightPalette(0xFF475569, 0xFFE2E8F0, 0xFF0F172A, 0xFFF5F7FA, 0xFFE8ECF1, 0xFF5B6573, 0xFFC6CDD8),
        dark = darkPalette(0xFFB4C0D3, 0xFF1B2433, 0xFF334155, 0xFFE2E8F0, 0xFF0E1116, 0xFF171B22, 0xFF242A33, 0xFFA6AEBB, 0xFF444D5B, 0xFFEAEDF2),
        hero = listOf(Color(0xFF334155), Color(0xFF64748B))
    )
)

val PALETTE_DISPLAY_ORDER: List<Int> =
    listOf(DEFAULT_THEME_COLOR) + APP_PALETTES.indices.filter { it != DEFAULT_THEME_COLOR }

val LocalHeroGradient = staticCompositionLocalOf { APP_PALETTES[DEFAULT_THEME_COLOR].hero }

private val BaseTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp)
)

private fun appTypography(fontFamily: FontFamily): Typography {
    fun TextStyle.withFont() = copy(fontFamily = fontFamily)
    return Typography(
        displayLarge = BaseTypography.displayLarge.withFont(),
        displayMedium = BaseTypography.displayMedium.withFont(),
        displaySmall = BaseTypography.displaySmall.withFont(),
        headlineLarge = BaseTypography.headlineLarge.withFont(),
        headlineMedium = BaseTypography.headlineMedium.withFont(),
        headlineSmall = BaseTypography.headlineSmall.withFont(),
        titleLarge = BaseTypography.titleLarge.withFont(),
        titleMedium = BaseTypography.titleMedium.withFont(),
        titleSmall = BaseTypography.titleSmall.withFont(),
        bodyLarge = BaseTypography.bodyLarge.withFont(),
        bodyMedium = BaseTypography.bodyMedium.withFont(),
        bodySmall = BaseTypography.bodySmall.withFont(),
        labelLarge = BaseTypography.labelLarge.withFont(),
        labelMedium = BaseTypography.labelMedium.withFont(),
        labelSmall = BaseTypography.labelSmall.withFont()
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun TugasKuTheme(
    themeMode: Int,
    themeColor: Int = DEFAULT_THEME_COLOR,
    fontId: Int = DEFAULT_FONT_ID,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val palette = APP_PALETTES.getOrElse(themeColor) { APP_PALETTES[DEFAULT_THEME_COLOR] }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
    }
    CompositionLocalProvider(
        LocalHeroGradient provides palette.hero,
        LocalGlassDark provides dark
    ) {
        MaterialTheme(
            colorScheme = if (dark) palette.dark else palette.light,
            typography = appTypography(appFont(fontId).family),
            shapes = AppShapes
        ) {
            Box(Modifier.fillMaxSize()) {
                GlassBackdrop(palette.hero, dark)
                content()
            }
        }
    }
}
