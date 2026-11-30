package com.gewol.tugasku.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Warna dasar emerald; dipakai palet Emerald. Palet lain mengisi surface sendiri. */
val SoftSurfaceLight = Color(0xFFF2FBF7)
val SoftSurfaceDark = Color(0xFF06231C)

/** Dipakai komponen soft untuk memilih gaya terang/gelap. */
val LocalGlassDark = staticCompositionLocalOf { false }

/** Warna permukaan kini mengikuti palet aktif (bukan konstanta emerald). */
@Composable
fun glassSurfaceColor(alpha: Float = 1f): Color =
    MaterialTheme.colorScheme.surface.copy(alpha = alpha)

/** Gradien kartu: aksen tema tipis di atas, permukaan gelap di bawah (seperti desain). */
@Composable
fun glassBrush(alpha: Float = 1f): Brush {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val dark = LocalGlassDark.current
    val base = scheme.surface
    val top = lerp(base, accent, if (dark) 0.20f else 0.10f)
    return Brush.verticalGradient(listOf(top.copy(alpha = alpha), base.copy(alpha = alpha)))
}

/** Warna teks/ikon yang terbaca di atas [color]. */
fun readableOn(color: Color): Color =
    if (color.luminance() > 0.45f) Color(0xFF02140F) else Color.White

/** Cahaya aksen tema untuk kedalaman; tidak pernah memakai hitam. */
@Composable
fun softShadowColors(): Pair<Color, Color> {
    val accent = LocalHeroGradient.current.lastOrNull()
        ?: MaterialTheme.colorScheme.primary
    return accent.copy(alpha = 0.18f) to accent.copy(alpha = 0.08f)
}

/** Tepi sangat tipis; kilau putih/aksen tema. */
@Composable
fun glassBorderColor(): Color {
    val accent = LocalHeroGradient.current.lastOrNull()
        ?: MaterialTheme.colorScheme.primary
    return if (LocalGlassDark.current) Color.White.copy(alpha = 0.10f)
    else accent.copy(alpha = 0.15f)
}

/** Tepi gradien: bagian atas lebih terang, bawah memudar. */
@Composable
fun glassBorder(): BorderStroke {
    val dark = LocalGlassDark.current
    val accent = LocalHeroGradient.current.lastOrNull() ?: Color.White
    val hi = if (dark) Color.White.copy(alpha = 0.16f) else accent.copy(alpha = 0.30f)
    val lo = if (dark) Color.White.copy(alpha = 0.04f) else accent.copy(alpha = 0.08f)
    return BorderStroke(1.dp, Brush.verticalGradient(listOf(hi, lo)))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassTopBarColors(): TopAppBarColors {
    val scheme = MaterialTheme.colorScheme
    return TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = glassSurfaceColor(0.94f),
        navigationIconContentColor = scheme.onSurface,
        titleContentColor = scheme.onSurface,
        actionIconContentColor = scheme.onSurfaceVariant
    )
}

/**
 * Latar premium: dasar gelap mengikuti palet, dengan tiga pendar radial lembut
 * di tengah atas dan dua sudut bawah.
 */
@Composable
fun GlassBackdrop(hero: List<Color>, dark: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val base = if (dark) lerp(scheme.surface, Color.Black, 0.5f) else scheme.surfaceContainerLow
    val fallback = scheme.primary
    val topGlow = hero.getOrElse(0) { fallback }
        .copy(alpha = if (dark) 0.16f else 0.22f)
    val lowerLeftGlow = hero.getOrElse(1) { fallback }
        .copy(alpha = if (dark) 0.12f else 0.18f)
    val lowerRightGlow = hero.getOrElse(1) { fallback }
        .copy(alpha = if (dark) 0.10f else 0.15f)
    val centerWash = hero.getOrElse(0) { fallback }
        .copy(alpha = if (dark) 0.05f else 0.10f)

    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .background(base)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(base, hero.getOrElse(0) { fallback }, if (dark) 0.06f else 0.08f),
                            base,
                            lerp(base, hero.getOrElse(1) { fallback }, if (dark) 0.04f else 0.06f)
                        )
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(topGlow, Color.Transparent),
                        center = Offset(size.width * 0.5f, -size.height * 0.05f),
                        radius = size.width * 0.95f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(centerWash, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = size.width * 0.80f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(lowerLeftGlow, Color.Transparent),
                        center = Offset(size.width * 0.05f, size.height * 1.02f),
                        radius = size.width * 0.85f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(lowerRightGlow, Color.Transparent),
                        center = Offset(size.width * 0.95f, size.height * 0.98f),
                        radius = size.width * 0.80f
                    )
                )
            }
    )
}

/** Kartu gradien dengan kilau teal lembut dan tepi atas yang berkilau. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    alpha: Float = 1f,
    elevation: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val (ambient, spot) = softShadowColors()
    Card(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = ambient,
                spotColor = spot
            )
            .clip(shape)
            .background(glassBrush(alpha)),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = glassBorder(),
        content = content
    )
}

/** Panel kecil / pill dengan kedalaman yang sama seperti kartu. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    alpha: Float = 1f,
    shadow: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    val (ambient, spot) = softShadowColors()
    Surface(
        modifier = modifier.shadow(
            elevation = shadow,
            shape = shape,
            ambientColor = ambient,
            spotColor = spot
        ),
        shape = shape,
        color = glassSurfaceColor(alpha),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = glassBorder(),
        shadowElevation = 0.dp,
        content = content
    )
}

/** Lingkaran cekung untuk ikon seksi (efek well pada soft UI). */
@Composable
fun SoftIconWell(
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val shape = CircleShape
    val (ambient, spot) = softShadowColors()
    Box(
        modifier = modifier
            .size(38.dp)
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = ambient,
                spotColor = spot
            )
            .background(scheme.primaryContainer, shape),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

/** Warna aksen untuk item terpilih (chip, tab): terang di mode gelap, pekat di mode terang. */
@Composable
fun selectedAccent(): Color {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    return if (LocalGlassDark.current) accent else scheme.primary
}

/** Efek memudar halus di bagian bawah daftar scrollable. */
fun Modifier.bottomEdgeFade(
    edgeColor: Color,
    height: Dp = 32.dp
): Modifier = drawWithContent {
    drawContent()
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, edgeColor),
            startY = size.height - height.toPx(),
            endY = size.height
        )
    )
}

