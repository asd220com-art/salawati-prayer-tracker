package com.salawati.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus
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
    onPrayerTap: (Prayer) -> Unit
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
    val doneCount = PrayerViewModel.countDone(dayMap)
    val showTodayBtn = state.selectedDateKey != state.todayKey

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = DateUtils.hijriText(state.selectedDateKey),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.Gold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = DateUtils.gregText(state.selectedDateKey),
                    fontSize = 13.sp,
                    color = SalawatiColors.TextSecondary
                )
            }

            if (showTodayBtn) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .clickable(onClick = onGoToToday)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "اليوم",
                        fontSize = 13.sp,
                        color = SalawatiColors.TextPrimary
                    )
                }
            }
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
                DayChip(
                    dayName = DateUtils.dayNameShort(key),
                    dayNumber = DateUtils.dayNumber(key),
                    isSelected = isSelected,
                    hasData = hasData,
                    accentColor = accentColor,
                    onClick = { onSelectDate(key) }
                )
            }
        }

        // Summary Progress Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إنجاز اليوم",
                    fontSize = 12.sp,
                    color = SalawatiColors.TextSecondary
                )
                Text(
                    text = "$doneCount من 5",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SalawatiColors.TrackBg)
            ) {
                val frac = doneCount / 5f
                if (frac > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentColor)
                    )
                }
            }
        }

        // 5 Prayer Cards
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Prayer.entries.forEach { prayer ->
                val status = PrayerStatus.fromId(dayMap?.get(prayer.id))
                val isLastUpdated = state.lastUpdatedPrayerId == prayer.id
                PrayerCard(
                    prayer = prayer,
                    status = status,
                    popTrigger = if (isLastUpdated) state.updateNonce else 0,
                    onClick = { onPrayerTap(prayer) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 56.dp, max = 90.dp)
                )
            }
        }
    }
}

@Composable
private fun DayChip(
    dayName: String,
    dayNumber: Int,
    isSelected: Boolean,
    hasData: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val bg = if (isSelected) accentColor else SalawatiColors.CardBg
    val borderColor = if (isSelected) accentColor else SalawatiColors.CardBorder
    val nameColor = if (isSelected) Color(0xFFE3F6F2) else SalawatiColors.TextSecondary
    val dotColor = when {
        isSelected && hasData -> Color.White
        hasData -> SalawatiColors.Gold
        else -> Color.Transparent
    }

    Column(
        modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dayName,
            fontSize = 10.sp,
            color = nameColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = dayNumber.toString(),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun PrayerCard(
    prayer: Prayer,
    status: PrayerStatus,
    popTrigger: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = SalawatiColors.statusCardBg(status),
        animationSpec = tween(260),
        label = "cardBg"
    )
    val scale = remember { Animatable(1f) }
    val badgeScale = remember { Animatable(1f) }

    LaunchedEffect(popTrigger) {
        if (popTrigger > 0) {
            scale.snapTo(1f)
            scale.animateTo(1.045f, tween(140))
            scale.animateTo(1f, tween(220))
        }
    }
    LaunchedEffect(popTrigger) {
        if (popTrigger > 0) {
            badgeScale.snapTo(1f)
            badgeScale.animateTo(1.18f, tween(180))
            badgeScale.animateTo(1f, tween(260))
        }
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.dp, SalawatiColors.CardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Prayer Icon Circle
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.forPrayer(prayer),
                contentDescription = prayer.arabicName,
                tint = SalawatiColors.Gold,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Name & Status
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = prayer.arabicName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = status.label,
                fontSize = 12.sp,
                color = SalawatiColors.statusTextColor(status)
            )
        }

        // State Circle Badge
        Box(
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer {
                    scaleX = badgeScale.value
                    scaleY = badgeScale.value
                },
            contentAlignment = Alignment.Center
        ) {
            if (status == PrayerStatus.NONE) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }
            } else {
                val badgeBg = SalawatiColors.statusColor(status)
                val iconTint = if (status == PrayerStatus.ALONE) SalawatiColors.AloneDarkText else Color.White
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.forStatus(status),
                        contentDescription = status.label,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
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
            subtext = null,
            bgColor = SalawatiColors.Jamaa,
            textColor = Color.White,
            iconBg = Color.White.copy(alpha = 0.20f),
            icon = AppIcons.Group,
            onClick = { onSelect(PrayerStatus.JAMAA) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        StatusOptionButton(
            text = "صليت بمفردك",
            subtext = "في وقتها",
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
