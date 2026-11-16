package org.kenjinx.android.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class GlassColors(
    val fillTop: Color,
    val fillBottom: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val shadow: Color,
)

object GlassDefaults {
    val Shape: Shape = RoundedCornerShape(16.dp)
    val BorderWidth: Dp = 1.dp
}

fun glassColorsOf(scheme: ColorScheme, isDark: Boolean): GlassColors =
    if (isDark) {
        GlassColors(
            fillTop = Color.White.copy(alpha = 0.08f),
            fillBottom = Color.White.copy(alpha = 0.02f),
            borderTop = Color.White.copy(alpha = 0.35f),
            borderBottom = Color.White.copy(alpha = 0.05f),
            shadow = Color.Black.copy(alpha = 0.60f),
        )
    } else {
        GlassColors(
            fillTop = Color.White.copy(alpha = 0.60f),
            fillBottom = Color.White.copy(alpha = 0.30f),
            borderTop = Color.White.copy(alpha = 0.90f),
            borderBottom = scheme.onSurface.copy(alpha = 0.10f),
            shadow = Color.Black.copy(alpha = 0.15f),
        )
    }

val LocalGlassColors = staticCompositionLocalOf { glassColorsOf(darkColorScheme(), isDark = true) }

@Composable
fun Modifier.glassPanel(
    shape: Shape = GlassDefaults.Shape,
    elevation: Dp = 0.dp,
): Modifier {
    val glass = LocalGlassColors.current
    return this
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(elevation, shape, clip = false, ambientColor = glass.shadow, spotColor = glass.shadow)
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(Brush.verticalGradient(listOf(glass.fillTop, glass.fillBottom)))
        .border(
            GlassDefaults.BorderWidth,
            Brush.verticalGradient(listOf(glass.borderTop, glass.borderBottom)),
            shape
        )
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = GlassDefaults.Shape,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(modifier = modifier.glassPanel(shape, elevation), content = content)
    }
}