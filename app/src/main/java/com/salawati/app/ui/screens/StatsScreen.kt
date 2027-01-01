package com.salawati.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.BadgeInfo
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus
import com.salawati.app.model.RewardsInfo
import com.salawati.app.model.StatsPeriod
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.GlowingCard3D
import com.salawati.app.ui.components.PageTitle
import com.salawati.app.ui.components.SectionHeading
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.icons.AppIcons
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    state: UiState,
    accentColor: Color,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onQadaTap: (Prayer) -> Unit,
    onQadaUndo: () -> Unit
) {
    val stats = remember(state.data, state.todayKey, state.statsPeriod) {
        PrayerViewModel.computeStats(state.data, state.todayKey, state.statsPeriod)
    }
    val streaks = remember(state.data, state.todayKey) {
        PrayerViewModel.computeStreaks(state.data, state.todayKey)
    }
    val qada = remember(state.data, state.settings.qadaDone) {
        PrayerViewModel.computeQada(state.data, state.settings)
    }
    val rewards = remember(state.data, state.sunnah, state.todayKey, state.settings.bonusXp) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, state.todayKey, state.settings.bonusXp)
    }
    val scrollState = rememberSessionScrollState("stats-detail")

    Column(modifier = Modifier.fillMaxSize()) {
        PageTitle(title = "الإحصائيات والحوافز", accentColor = accentColor)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            // Rewards / Level Hero Card
            RewardsHeroCard(rewards = rewards, accentColor = accentColor)
            Spacer(modifier = Modifier.height(10.dp))

            // Daily Motivational Quote
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.Gold.copy(alpha = 0.08f),
                glowColor = SalawatiColors.Gold,
                borderAlpha = 0.25f,
                elevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Star,
                        contentDescription = null,
                        tint = SalawatiColors.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = rewards.dailyQuote,
                        fontSize = 13.sp,
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 45-Day Heatmap
            HeatmapCard(data = state.data, todayKey = state.todayKey)

            // Period Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                StatsPeriod.entries.forEach { period ->
                    val selected = state.statsPeriod == period
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accentColor else Color.Transparent)
                            .clickable { onSelectPeriod(period) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = period.label,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) Color.White else SalawatiColors.TextSecondary
                        )
                    }
                }
            }

            // Summary Stat Cards (2x2 Grid)
            SectionHeading("ملخص الحالة")
            val pairs = listOf(
                PrayerStatus.JAMAA to PrayerStatus.ALONE,
                PrayerStatus.MISSED to PrayerStatus.NONE
            )
            pairs.forEachIndexed { idx, (s1, s2) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatCard(status = s1, stats = stats, modifier = Modifier.weight(1f))
                    SummaryStatCard(status = s2, stats = stats, modifier = Modifier.weight(1f))
                }
                if (idx == 0) Spacer(modifier = Modifier.height(10.dp))
            }

            // Streaks
            SectionHeading("الأيام المتتالية")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = SalawatiColors.Gold
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = streaks.current.toString(),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.Gold
                            )
                            Text(
                                text = "أيام متتالية الآن",
                                fontSize = 12.sp,
                                color = SalawatiColors.TextSecondary
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = streaks.best.toString(),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.TextPrimary
                            )
                            Text(
                                text = "أطول سلسلة",
                                fontSize = 12.sp,
                                color = SalawatiColors.TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "اليوم يُحسب عند صلاة الخمس صلوات كلها في جماعة.",
                        fontSize = 12.sp,
                        color = SalawatiColors.TextSecondary,
                        lineHeight = 19.sp
                    )
                }
            }

            // Badges / Achievements
            SectionHeading("الأوسمة والإنجازات (${rewards.unlockedCount}/${rewards.badges.size})")
            BadgesGrid(badges = rewards.badges)

            // Most Missed Prayer
            SectionHeading("أكثر صلاة تفوتك")
            val mostMissed = remember(stats) {
                Prayer.entries
                    .map { it to (stats.perPrayer[it.id]?.missed ?: 0) }
                    .filter { it.second > 0 }
                    .maxByOrNull { it.second }
            }
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = if (mostMissed != null) SalawatiColors.Missed else Color.White.copy(alpha = 0.2f)
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    if (mostMissed == null) {
                        Text(
                            text = "لا توجد صلوات فائتة في هذه الفترة.",
                            fontSize = 12.sp,
                            color = SalawatiColors.TextSecondary
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = mostMissed.first.arabicName,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.MissedText
                                )
                                Text(
                                    text = "أكثر صلاة فائتة",
                                    fontSize = 12.sp,
                                    color = SalawatiColors.TextSecondary
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = mostMissed.second.toString(),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.TextPrimary
                                )
                                Text(
                                    text = "عدد مرات الفوات",
                                    fontSize = 12.sp,
                                    color = SalawatiColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Qada Counter
            SectionHeading("الفوائت المطلوب قضاؤها")
            GlowingCard3D(
                modifier = Modifier.fillMaxWidth(),
                tintColor = SalawatiColors.CardBg,
                glowColor = SalawatiColors.Missed
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "إجمالي ما عليك قضاؤه",
                        fontSize = 12.sp,
                        color = SalawatiColors.TextSecondary
                    )
                    Text(
                        text = qada.total.toString(),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Prayer.entries.forEach { p ->
                            val count = qada.remainingByPrayer[p.id] ?: 0
                            Row(
                                modifier = Modifier
                                    .alpha(if (count == 0) 0.4f else 1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SalawatiColors.Missed.copy(alpha = 0.16f))
                                    .border(
                                        1.dp,
                                        SalawatiColors.Missed.copy(alpha = 0.4f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onQadaTap(p) }
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.arabicName,
                                    fontSize = 14.sp,
                                    color = SalawatiColors.TextPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = count.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.MissedText
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "اضغط على الصلاة بعد ما تقضيها لينقص العداد.",
                        fontSize = 12.sp,
                        color = SalawatiColors.TextSecondary
                    )
                    if (state.settings.qadaLog.isNotEmpty()) {
                        Text(
                            text = "تراجع عن آخر قضاء",
                            fontSize = 13.sp,
                            color = SalawatiColors.Gold,
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .clickable(onClick = onQadaUndo)
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }

            // Per-Prayer Summary Breakdown
            SectionHeading("ملخص الصلاة")
            Prayer.entries.forEach { prayer ->
                val counts = stats.perPrayer[prayer.id]
                    ?: com.salawati.app.model.PrayerCounts()
                PerPrayerCard(
                    prayer = prayer,
                    counts = counts,
                    totalDays = stats.daysCount
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RewardsHeroCard(
    rewards: RewardsInfo,
    accentColor: Color
) {
    GlowingCard3D(
        modifier = Modifier.fillMaxWidth(),
        tintColor = accentColor.copy(alpha = 0.14f),
        glowColor = accentColor,
        borderAlpha = 0.35f,
        elevation = 10.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(12.dp, CircleShape, ambientColor = SalawatiColors.Gold, spotColor = SalawatiColors.Gold)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFF0D484), Color(0xFFC99B3D))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Trophy,
                        contentDescription = null,
                        tint = SalawatiColors.AloneDarkText,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "المستوى ${rewards.level} — ${rewards.rankTitle}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.Gold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${rewards.xp} نقطة  •  ${rewards.totalSunnah} سنة مؤداة",
                        fontSize = 12.sp,
                        color = SalawatiColors.TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                if (rewards.progressToNext > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(rewards.progressToNext)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accentColor, SalawatiColors.Gold)
                                )
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "التقدم للمستوى التالي",
                    fontSize = 11.sp,
                    color = SalawatiColors.TextSecondary
                )
                Text(
                    text = "${rewards.xp} / ${rewards.nextLevelXp}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun BadgesGrid(badges: List<BadgeInfo>) {
    val rows = remember(badges) { badges.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { badge ->
                    val tint = if (badge.unlocked) {
                        SalawatiColors.Gold.copy(alpha = 0.12f)
                    } else {
                        Color.White.copy(alpha = 0.04f)
                    }
                    val glow = if (badge.unlocked) SalawatiColors.Gold else Color.White.copy(alpha = 0.12f)
                    GlowingCard3D(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (badge.unlocked) 1f else 0.55f),
                        cornerRadius = 18.dp,
                        tintColor = tint,
                        glowColor = glow,
                        borderAlpha = if (badge.unlocked) 0.35f else 0.1f,
                        elevation = if (badge.unlocked) 6.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (badge.unlocked) SalawatiColors.Gold.copy(alpha = 0.24f)
                                        else Color.White.copy(alpha = 0.08f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (badge.unlocked) AppIcons.Trophy else AppIcons.Star,
                                    contentDescription = badge.title,
                                    tint = if (badge.unlocked) SalawatiColors.Gold else SalawatiColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = badge.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (badge.unlocked) SalawatiColors.Gold else SalawatiColors.TextMuted,
                                    maxLines = 1
                                )
                                Text(
                                    text = badge.description,
                                    fontSize = 10.sp,
                                    color = SalawatiColors.TextSecondary,
                                    lineHeight = 14.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeatmapCard(
    data: Map<String, Map<String, String>>,
    todayKey: String
) {
    val days = remember(todayKey) {
        (44 downTo 0).map { DateUtils.addDaysToKey(todayKey, -it) }
    }
    val hScroll = rememberScrollState()

    LaunchedEffect(days) {
        hScroll.scrollTo(hScroll.maxValue)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        GlowingCard3D(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            tintColor = SalawatiColors.CardBgSubtle,
            glowColor = Color.White.copy(alpha = 0.16f)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    days.forEach { key ->
                        val isToday = key == todayKey
                        val dayMap = data[key]
                        Column(
                            modifier = Modifier.width(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.height(26.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = DateUtils.dayNumber(key).toString(),
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) SalawatiColors.Gold else SalawatiColors.HeatDay
                                )
                            }
                            Prayer.entries.forEach { p ->
                                val status = PrayerStatus.fromId(dayMap?.get(p.id))
                                val cellColor = if (status == PrayerStatus.NONE) {
                                    SalawatiColors.HeatEmpty
                                } else {
                                    SalawatiColors.statusColor(status)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cellColor)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                }

                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .background(SalawatiColors.HeatLabelBg)
                        .padding(top = 32.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Prayer.entries.forEach { p ->
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.forPrayer(p),
                                contentDescription = p.arabicName,
                                tint = SalawatiColors.Gold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    status: PrayerStatus,
    stats: com.salawati.app.model.ComputedStats,
    modifier: Modifier = Modifier
) {
    val cnt = stats.totals.get(status)
    val pct = if (stats.totalPrayers > 0) {
        (cnt.toFloat() / stats.totalPrayers * 100f).roundToInt()
    } else 0
    val color = SalawatiColors.statusColor(status)

    GlowingCard3D(
        modifier = modifier.height(132.dp),
        tintColor = SalawatiColors.CardBg,
        glowColor = color,
        borderAlpha = 0.22f
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 34.dp)
                        .width(44.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Prayer.entries.forEach { p ->
                        val pCount = stats.perPrayer[p.id]?.get(status) ?: 0
                        val wFrac = if (stats.daysCount > 0) {
                            (pCount.toFloat() / stats.daysCount).coerceIn(0f, 1f)
                        } else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(wFrac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.forStatus(status),
                        contentDescription = status.cardLabel,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = status.cardLabel,
                        fontSize = 14.sp,
                        color = SalawatiColors.TextMuted
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "$pct%",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$cnt صلاة",
                    fontSize = 12.sp,
                    color = SalawatiColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun PerPrayerCard(
    prayer: Prayer,
    counts: com.salawati.app.model.PrayerCounts,
    totalDays: Int
) {
    val order = listOf(
        PrayerStatus.JAMAA,
        PrayerStatus.ALONE,
        PrayerStatus.MISSED,
        PrayerStatus.NONE
    )

    GlowingCard3D(
        modifier = Modifier.fillMaxWidth(),
        tintColor = SalawatiColors.CardBg,
        glowColor = Color.White.copy(alpha = 0.16f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.forPrayer(prayer),
                    contentDescription = prayer.arabicName,
                    tint = SalawatiColors.Gold,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = prayer.arabicName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                order.forEach { st ->
                    val c = counts.get(st)
                    if (c > 0) {
                        Box(
                            modifier = Modifier
                                .weight(c.toFloat())
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SalawatiColors.statusColor(st))
                        )
                    } else if (st == PrayerStatus.NONE) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SalawatiColors.statusColor(st))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                order.forEach { st ->
                    val c = counts.get(st)
                    val pct = if (totalDays > 0) (c.toFloat() / totalDays * 100f).roundToInt() else 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.forStatus(st),
                            contentDescription = st.cardLabel,
                            tint = SalawatiColors.statusColor(st),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$pct%",
                            fontSize = 14.sp,
                            color = SalawatiColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
