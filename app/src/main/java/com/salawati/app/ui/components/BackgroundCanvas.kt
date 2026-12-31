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
        // Every background has its OWN ornament shape (patternKind),
        // not just a different color; the slider scales its visibility.
        if (patternPercent > 0) {
            BackgroundPatternOverlay(
                kind = theme.patternKind,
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
    BackgroundPatternOverlay("eight_star", modifier, color, alphaScale)
}

/**
 * One distinct ornament shape per background theme, so switching the
 * background changes the drawing itself, not only its color:
 * eight-point stars, waves, crescents+stars, diamond lattice,
 * arabesque overlapping circles, petals, grid crosses, moons,
 * concentric rose circles, hexagons, sun rays, or a fine dot grid.
 */
@Composable
fun BackgroundPatternOverlay(
    kind: String,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFF5D67B),
    alphaScale: Float = 1f
) {
    Canvas(modifier = modifier) {
        val strokeColor = color.copy(alpha = (0.10f * alphaScale).coerceIn(0f, 0.38f))
        val fillColor = color.copy(alpha = (0.16f * alphaScale).coerceIn(0f, 0.55f))
        val spacing = (size.minDimension / 9f).coerceIn(38f, 115f)
        val r = spacing * 0.34f
        val cols = (size.width / spacing).toInt() + 2
        val rows = (size.height / spacing).toInt() + 2
        val stroke = Stroke(width = 1.6f)

        fun polygon(cx: Float, cy: Float, radius: Float, points: Int, rot: Double = -PI / 2) {
            val path = Path()
            for (i in 0 until points) {
                val a = rot + i * 2 * PI / points
                val x = cx + (cos(a) * radius).toFloat()
                val y = cy + (sin(a) * radius).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = strokeColor, style = stroke)
        }
        fun star(cx: Float, cy: Float, outer: Float, inner: Float, points: Int) {
            val path = Path()
            for (i in 0 until points * 2) {
                val a = -PI / 2 + i * PI / points
                val rad = if (i % 2 == 0) outer else inner
                val x = cx + (cos(a) * rad).toFloat()
                val y = cy + (sin(a) * rad).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = strokeColor, style = stroke)
        }

        when (kind) {
            "waves" -> {
                var y = spacing * 0.5f
                var row = 0
                while (y < size.height + spacing) {
                    val path = Path()
                    var x = -spacing
                    path.moveTo(x, y)
                    while (x < size.width + spacing) {
                        val dir = if (row % 2 == 0) 1f else -1f
                        path.quadraticBezierTo(
                            x + spacing / 2f, y - dir * spacing * 0.32f,
                            x + spacing, y
                        )
                        x += spacing
                    }
                    drawPath(path, color = strokeColor, style = Stroke(width = 2f))
                    y += spacing * 0.72f
                    row++
                }
            }
            "dot_grid" -> {
                for (row in 0..rows) for (col in 0..cols) {
                    drawCircle(
                        color = fillColor,
                        radius = spacing * 0.045f,
                        center = Offset(col * spacing * 0.62f, row * spacing * 0.62f)
                    )
                }
            }
            "sun_rays" -> {
                // Radiating rays from the top-center, like dawn light.
                val cx = size.width / 2f
                val cy = -size.height * 0.12f
                for (i in 0..24) {
                    val a = PI * (0.08 + 0.84 * i / 24.0)
                    drawLine(
                        color = strokeColor,
                        start = Offset(
                            cx + (cos(a) * spacing * 1.2f).toFloat(),
                            cy + (sin(a) * spacing * 1.2f).toFloat()
                        ),
                        end = Offset(
                            cx + (cos(a) * size.height * 1.15f).toFloat(),
                            cy + (sin(a) * size.height * 1.15f).toFloat()
                        ),
                        strokeWidth = 2f
                    )
                }
                for (ring in 1..5) {
                    drawCircle(
                        color = strokeColor,
                        radius = spacing * ring * 1.35f,
                        center = Offset(cx, cy),
                        style = stroke
                    )
                }
            }
            else -> {
                for (row in 0..rows) {
                    for (col in 0..cols) {
                        val cx = col * spacing + if (row % 2 == 1) spacing / 2f else 0f
                        val cy = row * spacing
                        when (kind) {
                            "crescent_stars" -> {
                                drawCircle(strokeColor, r * 0.8f, Offset(cx, cy), style = stroke)
                                drawCircle(
                                    strokeColor, r * 0.66f,
                                    Offset(cx + r * 0.38f, cy - r * 0.22f), style = stroke
                                )
                                star(cx + spacing * 0.34f, cy + spacing * 0.3f, r * 0.3f, r * 0.13f, 5)
                            }
                            "moons" -> {
                                drawCircle(fillColor, r * 0.85f, Offset(cx, cy))
                                drawCircle(
                                    color.copy(alpha = 0f), r * 0.72f,
                                    Offset(cx + r * 0.42f, cy - r * 0.25f)
                                )
                                drawCircle(strokeColor, r * 0.85f, Offset(cx, cy), style = stroke)
                                drawCircle(
                                    strokeColor, r * 0.72f,
                                    Offset(cx + r * 0.42f, cy - r * 0.25f), style = stroke
                                )
                            }
                            "diamond_lattice" -> {
                                polygon(cx, cy, r, 4)
                                polygon(cx, cy, r * 0.55f, 4)
                                drawCircle(fillColor, r * 0.1f, Offset(cx, cy))
                            }
                            "arabesque" -> {
                                // Overlapping circles: classic girih feel.
                                drawCircle(strokeColor, r, Offset(cx, cy), style = stroke)
                                drawCircle(strokeColor, r, Offset(cx + spacing / 2f, cy), style = stroke)
                                drawCircle(strokeColor, r * 0.45f, Offset(cx, cy), style = stroke)
                            }
                            "petals" -> {
                                for (i in 0 until 6) {
                                    val a = i * PI / 3
                                    val px = cx + (cos(a) * r * 0.62f).toFloat()
                                    val py = cy + (sin(a) * r * 0.62f).toFloat()
                                    drawCircle(strokeColor, r * 0.5f, Offset(px, py), style = stroke)
                                }
                                drawCircle(fillColor, r * 0.16f, Offset(cx, cy))
                            }
                            "grid_cross" -> {
                                drawLine(
                                    strokeColor,
                                    Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 1.6f
                                )
                                drawLine(
                                    strokeColor,
                                    Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 1.6f
                                )
                                polygon(cx, cy, r * 0.42f, 4, rot = 0.0)
                            }
                            "rose_circles" -> {
                                drawCircle(strokeColor, r, Offset(cx, cy), style = stroke)
                                drawCircle(strokeColor, r * 0.68f, Offset(cx, cy), style = stroke)
                                drawCircle(strokeColor, r * 0.36f, Offset(cx, cy), style = stroke)
                                drawCircle(fillColor, r * 0.1f, Offset(cx, cy))
                            }
                            "hexagons" -> {
                                polygon(cx, cy, r, 6, rot = 0.0)
                                polygon(cx, cy, r * 0.55f, 6, rot = PI / 6)
                            }
                            else -> { // eight_star
                                star(cx, cy, r, r * 0.63f, 8)
                                drawCircle(
                                    strokeColor, r * 0.24f, Offset(cx, cy),
                                    style = Stroke(width = 1.2f)
                                )
                            }
                        }
                    }
                }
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
