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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.salawati.app.ui.components.rememberSessionLazyListState
import com.salawati.app.ui.components.rememberSessionScrollState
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
    // Grid like the reference: day columns (scrollable sideways, today
    // highlighted), a fixed prayer-icon column on the right (start in RTL),
    // and one rounded coloured cell per prayer/day from the real status.
    // Tapping a cell selects that day and opens the status sheet for that
    // prayer, so marking/editing any day still works. Sunnah marking stays
    // in the Prayer tab cards.
    // Newest first: in RTL the first LazyRow item sits at the right,
    // right beside the fixed prayer-icon column, so today's column is
    // fully visible the moment the page opens (v4.23: it used to be
    // half-clipped at that edge). Scrolling sideways walks back
    // through the older days.
    val dayKeys = remember(state.todayKey) {
        (0 downTo -59).map { DateUtils.addDaysToKey(state.todayKey, it) }
    }
    val listState = rememberSessionLazyListState("prayers-tracker-days-${state.todayKey}")
    val cell = 34.dp
    val gap = 6.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("prayers-tracker"))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    DateUtils.hijriText(state.todayKey),
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.Gold
                )
                Text(
                    "دوس على أي مربع لتعديل حالة الصلاة في اليوم ده",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
            }
            if (state.selectedDateKey != state.todayKey) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor.copy(alpha = 0.22f))
                        .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onGoToToday)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text("اليوم", fontSize = 13.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // The grid card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(SalawatiColors.NavyCardTop, SalawatiColors.NavyCardBottom)
                    )
                )
                .border(1.2.dp, SalawatiColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(vertical = 12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Fixed prayer icon column (right side in RTL)
                Column(
                    modifier = Modifier
                        .width(52.dp)
                        .padding(top = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    Prayer.entries.forEach { prayer ->
                        Box(
                            modifier = Modifier.size(cell),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.forPrayer(prayer),
                                contentDescription = prayer.arabicName,
                                tint = SalawatiColors.Gold,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
                // Scrollable day columns
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(dayKeys, key = { _, k -> k }) { _, key ->
                        val isToday = key == state.todayKey
                        val isSelected = key == state.selectedDateKey
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(cell)
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isToday) SalawatiColors.Gold
                                        else if (isSelected) Color.White.copy(alpha = 0.16f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectDate(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    DateUtils.dayNumber(key).toString(),
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 1,
                                    fontWeight = FontWeight.Black,
                                    color = when {
                                        isToday -> Color(0xFF2A1E03)
                                        isSelected -> SalawatiColors.TextPrimary
                                        else -> SalawatiColors.TextSecondary
                                    }
                                )
                            }
                            Prayer.entries.forEach { prayer ->
                                val status = PrayerStatus.fromId(state.data[key]?.get(prayer.id))
                                val cellColor = when (status) {
                                    PrayerStatus.JAMAA -> SalawatiColors.Jamaa
                                    PrayerStatus.ALONE -> SalawatiColors.Alone
                                    PrayerStatus.MISSED -> SalawatiColors.Missed
                                    PrayerStatus.NONE -> Color.White.copy(alpha = 0.08f)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(cell)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cellColor)
                                        .border(
                                            if (isSelected) 1.4.dp else 0.8.dp,
                                            if (isSelected) SalawatiColors.Gold.copy(alpha = 0.85f)
                                            else Color.White.copy(alpha = 0.10f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onSelectDate(key)
                                            onPrayerTap(prayer)
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Colour legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(SalawatiColors.Jamaa, "جماعة")
            LegendDot(SalawatiColors.Alone, "بمفردك")
            LegendDot(SalawatiColors.Missed, "فائتة")
            LegendDot(Color.White.copy(alpha = 0.14f), "غير مسجلة")
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "السنن والوتر تعلّم عليهم من خانة الصلاة زي ما هم.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(15.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(color)
                .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(5.dp))
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 1,
            fontWeight = FontWeight.ExtraBold,
            color = SalawatiColors.TextPrimary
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
