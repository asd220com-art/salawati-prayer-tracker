package com.salawati.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.salawati.app.model.BackgroundTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SalawatiBackground(
    theme: BackgroundTheme,
    accentColor: Color,
    modifier: Modifier = Modifier,
    /** Ornament visibility 0..100 from settings; 50 keeps the old look. */
    patternPercent: Int = 50,
    content: @Composable BoxScope.() -> Unit
) {
    val bgBrush = remember(theme) {
        Brush.verticalGradient(
            listOf(Color(theme.topColorHex), Color(theme.bottomColorHex))
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        // Soft ambient top glow matching accent color
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.14f * (patternPercent.coerceIn(0, 100) / 50f).coerceAtMost(1.6f)),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.08f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.5f, size.height * 0.08f)
            )
        }

        // Ornament color follows the theme, tinted toward the accent the
        // user picked, so decorated backgrounds match the app color.
        val ornament = Color(theme.patternColorHex)
        val ornamentColor = Color(
            red = ornament.red * 0.55f + accentColor.red * 0.45f,
            green = ornament.green * 0.55f + accentColor.green * 0.45f,
            blue = ornament.blue * 0.55f + accentColor.blue * 0.45f
        )
        if (theme.hasIslamicPattern && patternPercent > 0) {
            IslamicPatternOverlay(
                modifier = Modifier.fillMaxSize(),
                color = ornamentColor,
                alphaScale = patternPercent.coerceIn(0, 100) / 50f
            )
        }

        if (theme.hasStars && patternPercent > 0) {
            StarfieldOverlay(
                modifier = Modifier.fillMaxSize(),
                color = ornamentColor,
                alphaScale = patternPercent.coerceIn(0, 100) / 50f
            )
        }

        content()
    }
}

@Composable
fun IslamicPatternOverlay(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFF5D67B),
    alphaScale: Float = 1f
) {
    Canvas(modifier = modifier) {
        val spacing = 110f
        val outerR = 38f
        val innerR = 24f
        val strokeColor = color.copy(alpha = (0.055f * alphaScale).coerceIn(0f, 0.30f))
        val cols = (size.width / spacing).toInt() + 2
        val rows = (size.height / spacing).toInt() + 2

        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = c * spacing + if (r % 2 == 1) spacing / 2f else 0f
                val cy = r * spacing
                val path = Path()
                for (i in 0 until 16) {
                    val angle = (i * 22.5) * PI / 180.0
                    val rad = if (i % 2 == 0) outerR else innerR
                    val x = cx + (cos(angle) * rad).toFloat()
                    val y = cy + (sin(angle) * rad).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color = strokeColor, style = Stroke(width = 1.6f))
                drawCircle(
                    color = strokeColor,
                    radius = 9f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.2f)
                )
            }
        }
    }
}

@Composable
fun StarfieldOverlay(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFE6D3A3),
    alphaScale: Float = 1f
) {
    val stars = remember {
        List(55) { i ->
            val fx = ((i * 73 + 19) % 100) / 100f
            val fy = ((i * 41 + 11) % 100) / 100f
            val rad = if (i % 5 == 0) 2.6f else if (i % 3 == 0) 1.8f else 1.2f
            val alpha = if (i % 4 == 0) 0.45f else 0.22f
            Triple(fx, fy, rad to alpha)
        }
    }
    Canvas(modifier = modifier) {
        stars.forEach { (fx, fy, meta) ->
            drawCircle(
                color = color.copy(alpha = (meta.second * alphaScale).coerceIn(0f, 0.9f)),
                radius = meta.first,
                center = Offset(size.width * fx, size.height * fy)
            )
        }
    }
}
