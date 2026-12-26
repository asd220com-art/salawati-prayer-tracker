package com.salawati.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus
import com.salawati.app.model.SunnahPrayer
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.SheetGrabHandle
import com.salawati.app.ui.components.SheetOverlay
import com.salawati.app.ui.icons.AppIcons
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils

@Composable
fun PrayersScreen(
    state: UiState,
    accentColor: Color,
    onSelectDate: (String) -> Unit,
    onGoToToday: () -> Unit,
    onPrayerTap: (Prayer) -> Unit,
    onToggleSunnah: (SunnahPrayer) -> Unit
) {
    val dayKeys = remember(state.todayKey) {
        (-30..7).map { DateUtils.addDaysToKey(state.todayKey, it) }
    }
    val selectedIndex = remember(dayKeys, state.selectedDateKey) {
        dayKeys.indexOf(state.selectedDateKey).coerceAtLeast(0)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex) {
        val target = (selectedIndex - 3).coerceAtLeast(0)
        listState.animateScrollToItem(target)
    }

    val dayMap = state.data[state.selectedDateKey]
    val daySunnah = state.sunnah[state.selectedDateKey] ?: emptySet()
    val doneCount = PrayerViewModel.countDone(dayMap)
    val showTodayBtn = state.selectedDateKey != state.todayKey

    Column(modifier = Modifier.fillMaxSize()) {
        // Header with glowing Hijri date + Circular X/5 Progress Ring
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quick "Today" button or balanced spacer
            Box(
                modifier = Modifier.width(56.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (showTodayBtn) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(accentColor.copy(alpha = 0.22f))
                            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .clickable(onClick = onGoToToday)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "اليوم",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextPrimary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = DateUtils.hijriText(state.selectedDateKey),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.Gold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DateUtils.gregText(state.selectedDateKey),
                    fontSize = 13.sp,
                    color = SalawatiColors.TextSecondary
                )
            }

            // Glowing Circular Progress Ring (X/5)
            ProgressRingBadge(
                doneCount = doneCount,
                total = 5,
                accentColor = accentColor
            )
        }

        // Horizontal Day Strip (-30 to +7)
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(dayKeys, key = { _, k -> k }) { _, key ->
                val isSelected = key == state.selectedDateKey
                val hasData = PrayerViewModel.countDone(state.data[key]) > 0
                DayChip3D(
                    dayName = DateUtils.dayNameShort(key),
                    dayNumber = DateUtils.dayNumber(key),
                    isSelected = isSelected,
                    hasData = hasData,
                    accentColor = accentColor,
                    onClick = { onSelectDate(key) }
                )
            }
        }

        // 5 3D Glowing Prayer Cards with Sunnah Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Prayer.entries.forEach { prayer ->
                val status = PrayerStatus.fromId(dayMap?.get(prayer.id))
                val isLastUpdated = state.lastUpdatedPrayerId == prayer.id
                val sunnahList = remember(prayer) { SunnahPrayer.forPrayer(prayer) }
                PrayerCard3D(
                    prayer = prayer,
                    status = status,
                    sunnahList = sunnahList,
                    checkedSunnahIds = daySunnah,
                    popTrigger = if (isLastUpdated) state.updateNonce else 0,
                    onClick = { onPrayerTap(prayer) },
                    onToggleSunnah = onToggleSunnah,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 64.dp, max = 104.dp)
                )
            }
        }
    }
}

@Composable
private fun ProgressRingBadge(
    doneCount: Int,
    total: Int,
    accentColor: Color
) {
    val progress by animateFloatAsState(
        targetValue = (doneCount.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "ringProgress"
    )
    Box(
        modifier = Modifier
            .size(54.dp)
            .shadow(
                elevation = if (doneCount > 0) 10.dp else 0.dp,
                shape = CircleShape,
                ambientColor = accentColor.copy(alpha = 0.5f),
                spotColor = accentColor.copy(alpha = 0.6f)
            )
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            if (progress > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(accentColor, SalawatiColors.JamaaText, accentColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$doneCount/$total",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextPrimary
        )
    }
}

@Composable
private fun DayChip3D(
    dayName: String,
    dayNumber: Int,
    isSelected: Boolean,
    hasData: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (isSelected) {
        Brush.verticalGradient(
            listOf(
                accentColor.copy(alpha = 0.95f),
                accentColor.copy(alpha = 0.68f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.09f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    }
    val borderColor = if (isSelected) {
        Color.White.copy(alpha = 0.45f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val nameColor = if (isSelected) Color(0xFFE9FBF7) else SalawatiColors.TextSecondary
    val dotColor = when {
        isSelected && hasData -> Color.White
        hasData -> SalawatiColors.Gold
        else -> Color.Transparent
    }

    Column(
        modifier = Modifier
            .width(50.dp)
            .shadow(
                elevation = if (isSelected) 12.dp else 2.dp,
                shape = shape,
                ambientColor = if (isSelected) accentColor else Color.Black,
                spotColor = if (isSelected) accentColor else Color.Black
            )
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dayName,
            fontSize = 10.sp,
            color = nameColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = dayNumber.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(4.5.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun PrayerCard3D(
    prayer: Prayer,
    status: PrayerStatus,
    sunnahList: List<SunnahPrayer>,
    checkedSunnahIds: Set<String>,
    popTrigger: Int,
    onClick: () -> Unit,
    onToggleSunnah: (SunnahPrayer) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgTint by animateColorAsState(
        targetValue = SalawatiColors.statusCardBg(status),
        animationSpec = tween(260),
        label = "cardBg"
    )
    val glowColor = when (status) {
        PrayerStatus.JAMAA -> SalawatiColors.Jamaa
        PrayerStatus.ALONE -> SalawatiColors.Alone
        PrayerStatus.MISSED -> SalawatiColors.Missed
        PrayerStatus.NONE -> Color.White.copy(alpha = 0.25f)
    }

    val scale = remember { Animatable(1f) }
    val badgeScale = remember { Animatable(1f) }

    LaunchedEffect(popTrigger) {
        if (popTrigger > 0) {
            scale.snapTo(1f)
            scale.animateTo(1.035f, tween(130))
            scale.animateTo(1f, tween(210))
        }
    }
    LaunchedEffect(popTrigger) {
        if (popTrigger > 0) {
            badgeScale.snapTo(1f)
            badgeScale.animateTo(1.2f, tween(170))
            badgeScale.animateTo(1f, tween(240))
        }
    }

    val shape = RoundedCornerShape(22.dp)
    val cardBrush = Brush.verticalGradient(
        listOf(
            bgTint.copy(alpha = (bgTint.alpha + 0.08f).coerceAtMost(0.42f)),
            bgTint.copy(alpha = (bgTint.alpha + 0.01f).coerceAtMost(0.28f))
        )
    )
    val borderBrush = Brush.verticalGradient(
        listOf(
            glowColor.copy(alpha = if (status == PrayerStatus.NONE) 0.22f else 0.55f),
            glowColor.copy(alpha = if (status == PrayerStatus.NONE) 0.08f else 0.16f)
        )
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .shadow(
                elevation = if (status == PrayerStatus.NONE) 4.dp else 10.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.35f),
                spotColor = glowColor.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(cardBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(onClick = onClick)
    ) {
        // Right-side (start in RTL) glowing accent stripe for logged prayers
        if (status != PrayerStatus.NONE) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(4.dp)
                    .fillMaxHeight(0.66f)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(glowColor.copy(alpha = 0.6f), glowColor, glowColor.copy(alpha = 0.6f))
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Prayer Icon Circle with soft inner sheen
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.05f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.forPrayer(prayer),
                    contentDescription = prayer.arabicName,
                    tint = SalawatiColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Name & Status
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prayer.arabicName,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = status.label,
                    fontSize = 12.sp,
                    color = SalawatiColors.statusTextColor(status)
                )
            }

            // Sunnah Chips (matching screenshot!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 10.dp)
            ) {
                sunnahList.forEach { sunnah ->
                    val checked = checkedSunnahIds.contains(sunnah.id)
                    SunnahChip(
                        label = sunnah.label,
                        checked = checked,
                        onClick = { onToggleSunnah(sunnah) }
                    )
                }
            }

            // Glowing Status Badge
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .graphicsLayer {
                        scaleX = badgeScale.value
                        scaleY = badgeScale.value
                    },
                contentAlignment = Alignment.Center
            ) {
                if (status == PrayerStatus.NONE) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.28f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                } else {
                    val badgeBg = SalawatiColors.statusColor(status)
                    val iconTint = if (status == PrayerStatus.ALONE) {
                        SalawatiColors.AloneDarkText
                    } else Color.White
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(
                                elevation = 12.dp,
                                shape = CircleShape,
                                ambientColor = badgeBg,
                                spotColor = badgeBg
                            )
                            .clip(CircleShape)
                            .background(badgeBg)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.forStatus(status),
                            contentDescription = status.label,
                            tint = iconTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SunnahChip(
    label: String,
    checked: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (checked) {
        Brush.horizontalGradient(
            listOf(Color(0xFFF0D484), Color(0xFFD6AC4C))
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    }
    val borderColor = if (checked) {
        Color(0xFFFFEAB0)
    } else {
        Color.White.copy(alpha = 0.20f)
    }
    val textColor = if (checked) SalawatiColors.AloneDarkText else SalawatiColors.TextMuted

    Row(
        modifier = Modifier
            .shadow(
                elevation = if (checked) 8.dp else 0.dp,
                shape = shape,
                ambientColor = SalawatiColors.Gold,
                spotColor = SalawatiColors.Gold
            )
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (checked) {
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun PrayerStatusSheet(
    prayer: Prayer?,
    onSelect: (PrayerStatus) -> Unit,
    onDismiss: () -> Unit
) {
    SheetOverlay(visible = prayer != null, onDismiss = onDismiss) {
        SheetGrabHandle()
        Text(
            text = prayer?.let { "صلاة ${it.arabicName}" } ?: "",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.Gold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "كيف أديت هذه الصلاة؟",
            fontSize = 13.sp,
            color = SalawatiColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        StatusOptionButton(
            text = "صليت في جماعة",
            subtext = "+20 نقطة",
            bgColor = SalawatiColors.Jamaa,
            textColor = Color.White,
            iconBg = Color.White.copy(alpha = 0.20f),
            icon = AppIcons.Group,
            onClick = { onSelect(PrayerStatus.JAMAA) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        StatusOptionButton(
            text = "صليت بمفردك",
            subtext = "في وقتها  •  +10 نقاط",
            bgColor = SalawatiColors.Alone,
            textColor = SalawatiColors.AloneDarkText,
            iconBg = Color.Black.copy(alpha = 0.12f),
            icon = AppIcons.One,
            onClick = { onSelect(PrayerStatus.ALONE) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        StatusOptionButton(
            text = "فائتة",
            subtext = "بعد وقتها",
            bgColor = SalawatiColors.Missed,
            textColor = Color.White,
            iconBg = Color.White.copy(alpha = 0.20f),
            icon = AppIcons.Miss,
            onClick = { onSelect(PrayerStatus.MISSED) }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = { onSelect(PrayerStatus.NONE) }),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "إلغاء التحديد",
                fontSize = 15.sp,
                color = SalawatiColors.TextSecondary
            )
        }
    }
}

@Composable
private fun StatusOptionButton(
    text: String,
    subtext: String?,
    bgColor: Color,
    textColor: Color,
    iconBg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = bgColor, spotColor = bgColor)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = textColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                lineHeight = 20.sp
            )
            if (subtext != null) {
                Text(
                    text = subtext,
                    fontSize = 12.sp,
                    color = textColor.copy(alpha = 0.85f),
                    lineHeight = 14.sp
                )
            }
        }
    }
}
