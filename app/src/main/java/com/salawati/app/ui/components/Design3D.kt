package com.salawati.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.ui.theme.LocalZadCardPalette
import com.salawati.app.ui.theme.SalawatiColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class DrawnKind {
    MOSQUE, BOOK, BEADS, SUN, MOON, CLOCK, TROPHY, COMPASS, BELL, HEART, CHART, GEAR, HOME, CLOUD, SEARCH, CHAT
}


/**
 * Soft entrance (v4.17): every card fades in while rising a little and
 * settling from a slight scale, once when it first appears. Light and
 * short so scrolling and tapping never feel delayed.
 */
@Composable
fun Modifier.zadEntrance(): Modifier {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        anim.animateTo(1f, tween(durationMillis = 380))
    }
    return this.graphicsLayer {
        alpha = anim.value
        translationY = (1f - anim.value) * 36f
        val scale = 0.97f + 0.03f * anim.value
        scaleX = scale
        scaleY = scale
    }
}

/** Raised 3D card: navy gradient, top sheen, glowing gold/blue edge, deep shadow. */
@Composable
fun Card3D(
    modifier: Modifier = Modifier,
    glow: Color = SalawatiColors.GoldDeep,
    corner: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    fillHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(corner)
    val palette = LocalZadCardPalette.current
    var m = modifier
        .zadEntrance()
        .shadow(
            elevation = 12.dp,
            shape = shape,
            ambientColor = glow.copy(alpha = 0.38f),
            spotColor = glow.copy(alpha = 0.45f)
        )
        .clip(shape)
        .background(
            // Slightly translucent so the decorated background stays
            // visible behind/through the cards instead of being hidden.
            Brush.linearGradient(
                listOf(
                    palette.top.copy(alpha = 0.88f),
                    palette.mid.copy(alpha = 0.92f),
                    palette.bottom.copy(alpha = 0.96f)
                )
            )
        )
        .border(
            1.2.dp,
            Brush.verticalGradient(
                listOf(
                    glow.copy(alpha = 0.95f),
                    glow.copy(alpha = 0.35f),
                    SalawatiColors.GlowBlue.copy(alpha = 0.45f)
                )
            ),
            shape
        )
    if (onClick != null) m = m.clickable { onClick() }
    Box(modifier = m) {
        // top sheen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
        )
        Column(
            modifier = (if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GoldButton3D(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(17.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                13.dp, shape,
                ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.7f),
                spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.8f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFFFEEB0),
                        SalawatiColors.Gold,
                        SalawatiColors.GoldDeep,
                        SalawatiColors.GoldDark
                    )
                )
            )
            .border(1.dp, Color(0xFFFFE9A8), shape)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color(0xFF2A1E03),
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun MedallionIcon(
    kind: DrawnKind,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    iconSize: Dp = 42.dp
) {
    val shape = RoundedCornerShape(18.dp)
    val palette = LocalZadCardPalette.current
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                11.dp, shape,
                ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.6f),
                spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.7f)
            )
            .clip(shape)
            .background(
                Brush.radialGradient(
                    listOf(palette.top, palette.mid, palette.bottom)
                )
            )
            .border(1.1.dp, SalawatiColors.Gold.copy(alpha = 0.85f), shape),
        contentAlignment = Alignment.Center
    ) {
        DrawnIcon(kind = kind, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun RoundMedallion(
    kind: DrawnKind,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                10.dp, CircleShape,
                ambientColor = SalawatiColors.GoldDeep.copy(alpha = 0.55f),
                spotColor = SalawatiColors.GoldDeep.copy(alpha = 0.65f)
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF3D66B5), Color(0xFF152C5C), Color(0xFF081630))
                )
            )
            .border(1.1.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        DrawnIcon(kind = kind, modifier = Modifier.size(size * 0.66f))
    }
}

@Composable
fun CheckCircle3D(
    checked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                8.dp, CircleShape,
                ambientColor = if (checked) SalawatiColors.GoldDeep.copy(alpha = 0.8f)
                else Color.Black.copy(alpha = 0.5f),
                spotColor = if (checked) SalawatiColors.GoldDeep.copy(alpha = 0.9f)
                else Color.Black.copy(alpha = 0.5f)
            )
            .clip(CircleShape)
            .background(
                if (checked) Brush.radialGradient(
                    listOf(Color(0xFFFFF3BD), SalawatiColors.Gold, Color(0xFFC99322))
                ) else Brush.radialGradient(
                    listOf(Color(0xFF33599F), Color(0xFF0D1E42))
                )
            )
            .border(
                2.dp,
                if (checked) Color(0xFFFFE9A8) else Color(0xFF7D97C9),
                CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Text("✓", color = Color(0xFF2A1E03), fontSize = 19.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun ToggleRow3D(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = SalawatiColors.TextPrimary,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SalawatiColors.GoldDeep,
                uncheckedThumbColor = Color(0xFFC9D4EA),
                uncheckedTrackColor = Color(0xFF1A2C52),
                uncheckedBorderColor = Color(0xFF3D5A94)
            )
        )
    }
}

@Composable
fun Chip3D(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .shadow(
                if (selected) 9.dp else 5.dp, shape,
                ambientColor = if (selected) SalawatiColors.GoldDeep.copy(alpha = 0.7f)
                else Color.Black.copy(alpha = 0.45f),
                spotColor = if (selected) SalawatiColors.GoldDeep.copy(alpha = 0.8f)
                else Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(
                    listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)
                ) else Brush.verticalGradient(
                    listOf(Color(0xFF1E3870), Color(0xFF0D1E42))
                )
            )
            .border(
                1.dp,
                if (selected) Color(0xFFFFE9A8) else Color(0xFF3D5A94),
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text,
            color = if (selected) Color(0xFF2A1E03) else SalawatiColors.TextPrimary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun SectionTitle3D(text: String) {
    Spacer(modifier = Modifier.height(11.dp))
    Text(
        text,
        color = SalawatiColors.Gold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Black
    )
    Spacer(modifier = Modifier.height(6.dp))
}

/**
 * Drawn chevron, optically centred in its box (text glyphs like ›/‹ sit on
 * the font baseline and look off-centre in the back button).
 * In RTL the back direction points right; forward points left.
 */
@Composable
fun ChevronIcon(
    pointsRight: Boolean,
    modifier: Modifier = Modifier,
    color: Color = SalawatiColors.Gold
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tipX = if (pointsRight) w * 0.68f else w * 0.32f
        val tailX = if (pointsRight) w * 0.34f else w * 0.66f
        val path = Path().apply {
            moveTo(tailX, h * 0.22f)
            lineTo(tipX, h * 0.50f)
            lineTo(tailX, h * 0.78f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = (w * 0.14f).coerceAtLeast(2.2f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/** Hand-drawn glowing icons (Canvas), gold/teal gradients. */
@Composable
fun DrawnIcon(kind: DrawnKind, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gold = Brush.verticalGradient(
            listOf(Color(0xFFFFF0B3), SalawatiColors.Gold, SalawatiColors.GoldDark)
        )
        val teal = Brush.verticalGradient(
            listOf(Color(0xFF9CC4FF), Color(0xFF2E63C8), Color(0xFF123A7E))
        )
        val cream = Brush.verticalGradient(
            listOf(Color(0xFFFFF8DF), Color(0xFFE8D9A8))
        )
        when (kind) {
            DrawnKind.MOSQUE -> {
                // crescent
                drawCircle(gold, radius = w * 0.09f, center = Offset(w * 0.52f, h * 0.12f))
                drawCircle(
                    SalawatiColors.NavyCardMid, radius = w * 0.075f,
                    center = Offset(w * 0.565f, h * 0.095f)
                )
                // dome
                val dome = Path().apply {
                    moveTo(w * 0.24f, h * 0.62f)
                    cubicTo(w * 0.24f, h * 0.42f, w * 0.38f, h * 0.36f, w * 0.5f, h * 0.24f)
                    cubicTo(w * 0.62f, h * 0.36f, w * 0.76f, h * 0.42f, w * 0.76f, h * 0.62f)
                    close()
                }
                drawPath(dome, teal)
                drawPath(dome, gold, style = Stroke(width = w * 0.025f))
                // body
                drawRoundRect(
                    Color(0xFF10295E),
                    topLeft = Offset(w * 0.19f, h * 0.62f),
                    size = Size(w * 0.62f, h * 0.3f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                drawRoundRect(
                    gold,
                    topLeft = Offset(w * 0.19f, h * 0.62f),
                    size = Size(w * 0.62f, h * 0.3f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                    style = Stroke(width = w * 0.022f)
                )
                // door
                val door = Path().apply {
                    moveTo(w * 0.43f, h * 0.92f)
                    lineTo(w * 0.43f, h * 0.76f)
                    quadraticTo(w * 0.5f, h * 0.67f, w * 0.57f, h * 0.76f)
                    lineTo(w * 0.57f, h * 0.92f)
                    close()
                }
                drawPath(door, gold)
                // minarets
                listOf(0.08f, 0.86f).forEach { x ->
                    drawRect(
                        Color(0xFF0B1F4A),
                        topLeft = Offset(w * x, h * 0.4f),
                        size = Size(w * 0.07f, h * 0.52f)
                    )
                    val cap = Path().apply {
                        moveTo(w * (x - 0.025f), h * 0.42f)
                        lineTo(w * (x + 0.035f), h * 0.26f)
                        lineTo(w * (x + 0.095f), h * 0.42f)
                        close()
                    }
                    drawPath(cap, gold)
                }
                drawCircle(Color(0xFFFFEEB0), w * 0.035f, Offset(w * 0.32f, h * 0.76f))
                drawCircle(Color(0xFFFFEEB0), w * 0.035f, Offset(w * 0.68f, h * 0.76f))
            }
            DrawnKind.BOOK -> {
                val left = Path().apply {
                    moveTo(w * 0.5f, h * 0.24f)
                    cubicTo(w * 0.38f, h * 0.14f, w * 0.22f, h * 0.13f, w * 0.1f, h * 0.17f)
                    lineTo(w * 0.1f, h * 0.8f)
                    cubicTo(w * 0.22f, h * 0.76f, w * 0.38f, h * 0.77f, w * 0.5f, h * 0.87f)
                    close()
                }
                val right = Path().apply {
                    moveTo(w * 0.5f, h * 0.24f)
                    cubicTo(w * 0.62f, h * 0.14f, w * 0.78f, h * 0.13f, w * 0.9f, h * 0.17f)
                    lineTo(w * 0.9f, h * 0.8f)
                    cubicTo(w * 0.78f, h * 0.76f, w * 0.62f, h * 0.77f, w * 0.5f, h * 0.87f)
                    close()
                }
                drawPath(left, cream)
                drawPath(right, cream)
                drawPath(left, gold, style = Stroke(width = w * 0.03f))
                drawPath(right, gold, style = Stroke(width = w * 0.03f))
                val line = Color(0xFF8A6D1F)
                listOf(0.34f, 0.47f, 0.6f).forEach { y ->
                    drawLine(line, Offset(w * 0.18f, h * y), Offset(w * 0.42f, h * (y + 0.03f)), w * 0.035f)
                    drawLine(line, Offset(w * 0.58f, h * (y + 0.03f)), Offset(w * 0.82f, h * y), w * 0.035f)
                }
            }
            DrawnKind.BEADS -> {
                val cx = w * 0.5f
                val cy = h * 0.44f
                val r = w * 0.33f
                for (i in 0 until 12) {
                    val a = i * 2 * PI / 12 - PI / 2
                    val bx = cx + (r * cos(a)).toFloat()
                    val by = cy + (r * sin(a)).toFloat()
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFFFFF0B3), SalawatiColors.GoldDeep, Color(0xFF7A5510)),
                            center = Offset(bx - w * 0.02f, by - h * 0.02f),
                            radius = w * 0.09f
                        ),
                        radius = w * 0.075f,
                        center = Offset(bx, by)
                    )
                }
                drawLine(gold, Offset(cx, cy + r + h * 0.05f), Offset(cx, h * 0.9f), w * 0.045f)
                drawLine(gold, Offset(cx, h * 0.9f), Offset(cx - w * 0.09f, h * 0.99f), w * 0.04f)
                drawLine(gold, Offset(cx, h * 0.9f), Offset(cx + w * 0.09f, h * 0.99f), w * 0.04f)
            }
            DrawnKind.SUN -> {
                drawCircle(gold, radius = w * 0.2f, center = Offset(w / 2, h / 2))
                for (i in 0 until 8) {
                    val a = i * PI / 4
                    drawLine(
                        gold,
                        Offset(
                            w / 2 + (w * 0.3f * cos(a)).toFloat(),
                            h / 2 + (h * 0.3f * sin(a)).toFloat()
                        ),
                        Offset(
                            w / 2 + (w * 0.44f * cos(a)).toFloat(),
                            h / 2 + (h * 0.44f * sin(a)).toFloat()
                        ),
                        strokeWidth = w * 0.07f
                    )
                }
            }
            DrawnKind.MOON -> {
                drawCircle(gold, radius = w * 0.36f, center = Offset(w * 0.44f, h * 0.54f))
                drawCircle(
                    Color(0xFF152C5C), radius = w * 0.31f,
                    center = Offset(w * 0.62f, h * 0.4f)
                )
                drawCircle(Color(0xFFFFF0B3), w * 0.05f, Offset(w * 0.78f, h * 0.2f))
                drawCircle(Color(0xFFFFF0B3), w * 0.035f, Offset(w * 0.88f, h * 0.38f))
            }
            DrawnKind.CLOCK -> {
                drawCircle(
                    Color(0xFF0D1E42), radius = w * 0.4f, center = Offset(w / 2, h / 2)
                )
                drawCircle(
                    gold, radius = w * 0.4f, center = Offset(w / 2, h / 2),
                    style = Stroke(width = w * 0.07f)
                )
                drawLine(
                    SalawatiColors.Gold,
                    Offset(w / 2, h / 2), Offset(w / 2, h * 0.28f), w * 0.07f
                )
                drawLine(
                    SalawatiColors.Gold,
                    Offset(w / 2, h / 2), Offset(w * 0.66f, h * 0.6f), w * 0.07f
                )
                drawCircle(SalawatiColors.Gold, w * 0.055f, Offset(w / 2, h / 2))
            }
            DrawnKind.TROPHY -> {
                val cup = Path().apply {
                    moveTo(w * 0.28f, h * 0.14f)
                    lineTo(w * 0.72f, h * 0.14f)
                    cubicTo(w * 0.72f, h * 0.42f, w * 0.62f, h * 0.54f, w * 0.5f, h * 0.54f)
                    cubicTo(w * 0.38f, h * 0.54f, w * 0.28f, h * 0.42f, w * 0.28f, h * 0.14f)
                    close()
                }
                drawPath(cup, gold)
                drawArc(
                    gold, startAngle = 90f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.08f, h * 0.16f),
                    size = Size(w * 0.24f, h * 0.3f),
                    style = Stroke(width = w * 0.06f)
                )
                drawArc(
                    gold, startAngle = -90f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.68f, h * 0.16f),
                    size = Size(w * 0.24f, h * 0.3f),
                    style = Stroke(width = w * 0.06f)
                )
                drawRect(gold, Offset(w * 0.45f, h * 0.54f), Size(w * 0.1f, h * 0.18f))
                drawRoundRect(
                    gold, Offset(w * 0.3f, h * 0.74f), Size(w * 0.4f, h * 0.12f),
                    CornerRadius(w * 0.04f, w * 0.04f)
                )
            }
            DrawnKind.COMPASS -> {
                drawCircle(Color(0xFF0D1E42), w * 0.42f, Offset(w / 2, h / 2))
                drawCircle(
                    gold, w * 0.42f, Offset(w / 2, h / 2),
                    style = Stroke(width = w * 0.06f)
                )
                val needle = Path().apply {
                    moveTo(w * 0.5f, h * 0.16f)
                    lineTo(w * 0.62f, h * 0.5f)
                    lineTo(w * 0.5f, h * 0.84f)
                    lineTo(w * 0.38f, h * 0.5f)
                    close()
                }
                drawPath(needle, gold)
                drawCircle(Color.White, w * 0.05f, Offset(w / 2, h / 2))
            }
            DrawnKind.BELL -> {
                val bell = Path().apply {
                    moveTo(w * 0.5f, h * 0.14f)
                    cubicTo(w * 0.66f, h * 0.14f, w * 0.74f, h * 0.3f, w * 0.74f, h * 0.52f)
                    cubicTo(w * 0.74f, h * 0.66f, w * 0.8f, h * 0.72f, w * 0.86f, h * 0.76f)
                    lineTo(w * 0.14f, h * 0.76f)
                    cubicTo(w * 0.2f, h * 0.72f, w * 0.26f, h * 0.66f, w * 0.26f, h * 0.52f)
                    cubicTo(w * 0.26f, h * 0.3f, w * 0.34f, h * 0.14f, w * 0.5f, h * 0.14f)
                    close()
                }
                drawPath(bell, gold)
                drawCircle(gold, w * 0.09f, Offset(w * 0.5f, h * 0.86f))
            }
            DrawnKind.HEART -> {
                val heart = Path().apply {
                    moveTo(w * 0.5f, h * 0.88f)
                    cubicTo(w * 0.1f, h * 0.58f, w * 0.08f, h * 0.3f, w * 0.26f, h * 0.18f)
                    cubicTo(w * 0.4f, h * 0.09f, w * 0.5f, h * 0.18f, w * 0.5f, h * 0.3f)
                    cubicTo(w * 0.5f, h * 0.18f, w * 0.6f, h * 0.09f, w * 0.74f, h * 0.18f)
                    cubicTo(w * 0.92f, h * 0.3f, w * 0.9f, h * 0.58f, w * 0.5f, h * 0.88f)
                    close()
                }
                drawPath(
                    heart,
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFB3C2), Color(0xFFE05575), Color(0xFF9E2A47))
                    )
                )
            }
            DrawnKind.CHART -> {
                val bars = listOf(0.35f, 0.55f, 0.45f, 0.78f)
                bars.forEachIndexed { i, frac ->
                    val x = w * (0.14f + i * 0.21f)
                    drawRoundRect(
                        if (i == 3) gold else teal,
                        topLeft = Offset(x, h * (0.9f - frac)),
                        size = Size(w * 0.14f, h * frac),
                        cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                    )
                }
                drawLine(gold, Offset(w * 0.08f, h * 0.92f), Offset(w * 0.94f, h * 0.92f), w * 0.045f)
            }
            DrawnKind.GEAR -> {
                for (i in 0 until 8) {
                    val a = i * PI / 4
                    drawLine(
                        gold,
                        Offset(w / 2 + (w * 0.26f * cos(a)).toFloat(), h / 2 + (h * 0.26f * sin(a)).toFloat()),
                        Offset(w / 2 + (w * 0.42f * cos(a)).toFloat(), h / 2 + (h * 0.42f * sin(a)).toFloat()),
                        strokeWidth = w * 0.13f
                    )
                }
                drawCircle(gold, w * 0.3f, Offset(w / 2, h / 2))
                drawCircle(SalawatiColors.NavyCardMid, w * 0.14f, Offset(w / 2, h / 2))
            }
            DrawnKind.HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.5f, h * 0.1f)
                    lineTo(w * 0.92f, h * 0.44f)
                    lineTo(w * 0.8f, h * 0.44f)
                    lineTo(w * 0.8f, h * 0.9f)
                    lineTo(w * 0.2f, h * 0.9f)
                    lineTo(w * 0.2f, h * 0.44f)
                    lineTo(w * 0.08f, h * 0.44f)
                    close()
                }
                drawPath(roof, gold)
                drawRect(Color(0xFF7A5510), Offset(w * 0.42f, h * 0.62f), Size(w * 0.16f, h * 0.28f))
            }
            DrawnKind.SEARCH -> {
                drawCircle(
                    gold, w * 0.3f, Offset(w * 0.42f, h * 0.42f),
                    style = Stroke(width = w * 0.11f)
                )
                drawLine(
                    gold,
                    Offset(w * 0.64f, h * 0.64f),
                    Offset(w * 0.9f, h * 0.9f),
                    strokeWidth = w * 0.13f,
                    cap = StrokeCap.Round
                )
            }
            DrawnKind.CHAT -> {
                // Speech bubble with a tail and three dots (assistant).
                val bubble = Path().apply {
                    moveTo(w * 0.16f, h * 0.14f)
                    lineTo(w * 0.84f, h * 0.14f)
                    quadraticBezierTo(w * 0.94f, h * 0.14f, w * 0.94f, h * 0.26f)
                    lineTo(w * 0.94f, h * 0.58f)
                    quadraticBezierTo(w * 0.94f, h * 0.7f, w * 0.82f, h * 0.7f)
                    lineTo(w * 0.42f, h * 0.7f)
                    lineTo(w * 0.24f, h * 0.92f)
                    lineTo(w * 0.24f, h * 0.7f)
                    lineTo(w * 0.18f, h * 0.7f)
                    quadraticBezierTo(w * 0.06f, h * 0.7f, w * 0.06f, h * 0.58f)
                    lineTo(w * 0.06f, h * 0.26f)
                    quadraticBezierTo(w * 0.06f, h * 0.14f, w * 0.16f, h * 0.14f)
                    close()
                }
                drawPath(bubble, teal)
                drawPath(bubble, gold, style = Stroke(width = w * 0.035f))
                listOf(0.32f, 0.5f, 0.68f).forEach { x ->
                    drawCircle(gold, radius = w * 0.055f, center = Offset(w * x, h * 0.42f))
                }
            }
            DrawnKind.CLOUD -> {
                drawCircle(cream, w * 0.24f, Offset(w * 0.36f, h * 0.58f))
                drawCircle(cream, w * 0.3f, Offset(w * 0.56f, h * 0.44f))
                drawCircle(cream, w * 0.22f, Offset(w * 0.74f, h * 0.6f))
                drawRect(cream, Offset(w * 0.2f, h * 0.56f), Size(w * 0.66f, h * 0.24f))
            }
        }
    }
}

@Composable
fun ProgressBar3D(progress: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(11.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.42f))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(11.dp)
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(SalawatiColors.GlowBlue, SalawatiColors.Gold)
                    )
                )
        )
    }
}

@Composable
fun ScreenHeader3D(title: String, subtitle: String = "") {
    // Wrapped in a Column so title and subtitle stack instead of
    // overlapping when the header sits inside a Box/Row weight.
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(SalawatiColors.GoldLight, SalawatiColors.GoldDeep)
                        )
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                title,
                color = SalawatiColors.TextPrimary,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Black
            )
        }
        if (subtitle.isNotBlank()) {
            Text(
                subtitle,
                color = SalawatiColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(13.dp))
    }
}

@Composable
fun RowSpacer(width: Dp = 10.dp) {
    Spacer(modifier = Modifier.width(width))
}

/** «زاد» wordmark: gold calligraphic name with a crescent medallion. */
@Composable
fun ZadLogo(modifier: Modifier = Modifier, showTagline: Boolean = false) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DrawnIcon(DrawnKind.MOON, modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "زاد",
                style = TextStyle(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFFFF3C4),
                            SalawatiColors.Gold,
                            SalawatiColors.GoldDeep
                        )
                    ),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black
                )
            )
        }
        if (showTagline) {
            Text(
                text = "زاد يومك بالطاعة والذكر",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Thin gold ornamental divider with a centre diamond. */
@Composable
fun GoldDivider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, SalawatiColors.Gold.copy(alpha = 0.7f))
                    )
                )
        )
        Text(
            text = "◆",
            color = SalawatiColors.Gold,
            fontSize = 9.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(SalawatiColors.Gold.copy(alpha = 0.7f), Color.Transparent)
                    )
                )
        )
    }
}
