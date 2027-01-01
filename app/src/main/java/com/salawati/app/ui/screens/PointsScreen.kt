package com.salawati.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.ProgressBar3D
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.theme.SalawatiColors

/**
 * «نقاطي» page (v4.34), opened by tapping the points pill on Home:
 * total points, level and rank, progress to the next level, a real
 * breakdown of where the points came from, today's points, and the
 * badges — all from the user's actual records.
 */
@Composable
fun PointsScreen(state: UiState) {
    val rewards = remember(
        state.data, state.sunnah, state.todayKey, state.settings.bonusXp
    ) {
        PrayerViewModel.computeRewards(
            state.data, state.sunnah, state.todayKey, state.settings.bonusXp
        )
    }
    val streak = remember(state.data, state.todayKey) {
        PrayerViewModel.prayedStreak(state.data, state.todayKey)
    }
    // Breakdown from the same records computeRewards derives XP from.
    var jamaa = 0
    var alone = 0
    var fullDays = 0
    state.data.values.forEach { day ->
        if (Prayer.entries.count {
                day[it.id] == PrayerStatus.JAMAA.id ||
                    day[it.id] == PrayerStatus.ALONE.id
            } == 5
        ) {
            fullDays++
        }
        Prayer.entries.forEach { p ->
            when (day[p.id]) {
                PrayerStatus.JAMAA.id -> jamaa++
                PrayerStatus.ALONE.id -> alone++
            }
        }
    }
    val todayDay = state.data[state.todayKey].orEmpty()
    var todayPoints = 0
    Prayer.entries.forEach { p ->
        when (todayDay[p.id]) {
            PrayerStatus.JAMAA.id -> todayPoints += 20
            PrayerStatus.ALONE.id -> todayPoints += 10
        }
    }
    if (Prayer.entries.count {
            todayDay[it.id] == PrayerStatus.JAMAA.id ||
                todayDay[it.id] == PrayerStatus.ALONE.id
        } == 5
    ) {
        todayPoints += 25
    }
    todayPoints += (state.sunnah[state.todayKey]?.size ?: 0) * 5
    val remaining = (rewards.nextLevelXp - rewards.xp).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("points"))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card3D(corner = 24.dp, contentPadding = 16.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF3D66B5), Color(0xFF16336E),
                                    Color(0xFF081A3E)
                                )
                            )
                        )
                        .border(2.5.dp, SalawatiColors.Gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "♛",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold
                    )
                }
                Spacer(modifier = Modifier.height(9.dp))
                Text(
                    "${rewards.xp} نقطة",
                    fontSize = 34.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.Gold
                )
                Text(
                    "المستوى ${rewards.level} — ${rewards.rankTitle}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(11.dp))
                ProgressBar3D(progress = rewards.progressToNext)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "باقي $remaining نقطة على المستوى الجاي " +
                        "(${rewards.nextLevelXp} نقطة)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PointsPill("نقاط النهاردة $todayPoints")
                    PointsPill("سلسلة الأيام $streak")
                    PointsPill("أوسمة ${rewards.unlockedCount}/${rewards.badges.size}")
                }
            }
        }

        Card3D(corner = 20.dp, contentPadding = 13.dp) {
            Text(
                "نقاطك جت منين؟",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            PointsRow("صلوات في جماعة", "$jamaa صلاة", jamaa * 20)
            PointsRow("صلوات بمفردك", "$alone صلاة", alone * 10)
            PointsRow("أيام كاملة (٥ صلوات)", "$fullDays يوم", fullDays * 25)
            PointsRow(
                "سنن ونوافل", "${rewards.totalSunnah} سنّة",
                rewards.totalSunnah * 5
            )
            PointsRow(
                "أذكار وتحديات المسبحة", "نقاط إضافية",
                state.settings.bonusXp.coerceAtLeast(0)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "جماعة +٢٠، بمفردك +١٠، سنّة +٥، يوم كامل +٢٥، " +
                    "وإتمام ذكر أو تحدي مسبحة بنقاطه.",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
        }

        Card3D(corner = 20.dp, contentPadding = 13.dp) {
            Text(
                "أوسمتك",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            rewards.badges.forEach { badge ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (badge.unlocked) {
                                    Brush.radialGradient(
                                        listOf(
                                            Color(0xFFFFEEB0),
                                            SalawatiColors.Gold,
                                            SalawatiColors.GoldDeep
                                        )
                                    )
                                } else {
                                    Brush.radialGradient(
                                        listOf(
                                            Color(0xFF2A3A5E),
                                            Color(0xFF101E3E)
                                        )
                                    )
                                }
                            )
                            .border(
                                1.5.dp,
                                if (badge.unlocked) SalawatiColors.Gold
                                else Color(0xFF3D5A94),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (badge.unlocked) "♛" else "🔒",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = if (badge.unlocked) {
                                Color(0xFF2A1E03)
                            } else {
                                SalawatiColors.TextSecondary
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            badge.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (badge.unlocked) {
                                SalawatiColors.Gold
                            } else {
                                SalawatiColors.TextPrimary
                            }
                        )
                        Text(
                            badge.description,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextSecondary
                        )
                    }
                    if (badge.unlocked) {
                        Text(
                            "✓",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3ED598)
                        )
                    }
                }
            }
        }

        Text(
            rewards.dailyQuote,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun PointsPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SalawatiColors.Gold.copy(alpha = 0.14f))
            .border(
                1.dp, SalawatiColors.Gold.copy(alpha = 0.45f),
                RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = SalawatiColors.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun PointsRow(label: String, detail: String, points: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SalawatiColors.TextPrimary
            )
            Text(
                detail,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
        }
        Text(
            "+$points",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = SalawatiColors.Gold
        )
    }
}
