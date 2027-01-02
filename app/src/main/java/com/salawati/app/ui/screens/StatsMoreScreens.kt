package com.salawati.app.ui.screens

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.DhikrFormula
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerCounts
import com.salawati.app.model.PrayerStatus
import com.salawati.app.model.StatsPeriod
import com.salawati.app.model.SunnahPrayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.quran.QuranKhatma
import com.salawati.app.quran.QuranMeta
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.ChevronIcon
import com.salawati.app.ui.components.Chip3D
import com.salawati.app.ui.components.DrawnIcon
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.components.GoldButton3D
import com.salawati.app.ui.components.MedallionIcon
import com.salawati.app.ui.components.ProgressBar3D
import com.salawati.app.ui.components.ScreenHeader3D
import com.salawati.app.ui.components.SectionTitle3D
import com.salawati.app.ui.components.ToggleRow3D
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils
import java.util.Calendar
import kotlin.math.roundToInt

private val SUNNAH_IDS: Set<String> = SunnahPrayer.entries.map { it.id }.toSet()

private data class PeriodData(
    val prayed: Int,
    val total: Int,
    val sabahDays: Int,
    val masaaDays: Int,
    val dhikrByFormula: Map<String, Int>,
    val dhikrTotal: Int,
    val sunnahCount: Int
)

private data class AllTimeAggregates(
    val totalLogged: Int,
    val totalJamaa: Int,
    val fullJamaaDays: Int,
    val fajrJamaa: Int
)

private fun periodData(state: UiState, keys: List<String>): PeriodData {
    var prayed = 0
    var sabah = 0
    var masaa = 0
    var sunnah = 0
    val byFormula = mutableMapOf<String, Int>()
    keys.forEach { key ->
        prayed += PrayerViewModel.countPrayed(state.data[key])
        if (state.adhkarDone[key]?.contains("morning") == true) sabah++
        if (state.adhkarDone[key]?.contains("evening") == true) masaa++
        sunnah += state.sunnah[key]?.count { it in SUNNAH_IDS } ?: 0
        state.dhikrCounts[key]?.forEach { (fid, count) ->
            // Challenge taps (v4.28) log under "challenge:<id>" so they
            // stay out of the daily wird; statistics fold them back into
            // their formula's row.
            val mergedId = fid.removePrefix("challenge:")
            byFormula[mergedId] = (byFormula[mergedId] ?: 0) + count
        }
    }
    return PeriodData(
        prayed = prayed,
        total = keys.size * 5,
        sabahDays = sabah,
        masaaDays = masaa,
        dhikrByFormula = byFormula,
        dhikrTotal = byFormula.values.sum(),
        sunnahCount = sunnah
    )
}

private fun percentOf(count: Int, total: Int): Int =
    if (total <= 0) 0 else (count * 100f / total).roundToInt()

private fun shortDate(key: String): String {
    val cal = DateUtils.parseKey(key)
    return "${cal.get(Calendar.DAY_OF_MONTH)} ${DateUtils.MONTHS_AR[cal.get(Calendar.MONTH)]}"
}

private fun dayWord(days: Int): String = when (days) {
    1 -> "يوم"
    2 -> "يومان"
    in 3..10 -> "أيام"
    else -> "يومًا"
}

private fun sunnahDisplayName(sunnah: SunnahPrayer): String = when (sunnah) {
    SunnahPrayer.FAJR_SUNNAH -> "سنة الفجر"
    SunnahPrayer.DUHA -> "الضحى"
    SunnahPrayer.DHUHR_BEFORE -> "قبلية الظهر"
    SunnahPrayer.DHUHR_AFTER -> "بعدية الظهر"
    SunnahPrayer.ASR_BEFORE -> "قبلية العصر"
    SunnahPrayer.MAGHRIB_AFTER -> "بعدية المغرب"
    SunnahPrayer.ISHA_AFTER -> "بعدية العشاء"
    SunnahPrayer.WITR -> "الوتر"
}

private fun badgeProgress(
    badgeId: String,
    aggregates: AllTimeAggregates,
    bestJamaaStreak: Int,
    totalSunnah: Int
): Pair<Int, Int> = when (badgeId) {
    "first" -> aggregates.totalLogged to 1
    "full_day" -> aggregates.fullJamaaDays to 1
    "streak_3" -> bestJamaaStreak to 3
    "streak_7" -> bestJamaaStreak to 7
    "sunnah_10" -> totalSunnah to 10
    "fajr_7" -> aggregates.fajrJamaa to 7
    "jamaa_50" -> aggregates.totalJamaa to 50
    "streak_30" -> bestJamaaStreak to 30
    else -> 0 to 1
}

private fun badgeIcon(badgeId: String): DrawnKind = when (badgeId) {
    "first" -> DrawnKind.SUN
    "full_day" -> DrawnKind.MOSQUE
    "streak_3" -> DrawnKind.HEART
    "streak_7" -> DrawnKind.TROPHY
    "sunnah_10" -> DrawnKind.BEADS
    "fajr_7" -> DrawnKind.SUN
    "jamaa_50" -> DrawnKind.MOSQUE
    "streak_30" -> DrawnKind.MOON
    else -> DrawnKind.TROPHY
}

@Composable
fun StatsV3Screen(
    state: UiState,
    onEditDay: (String) -> Unit,
    onQadaTap: (Prayer) -> Unit,
    onQadaUndo: () -> Unit,
    onSetWeeklySummary: (Boolean) -> Unit,
    onSaveNotes: (String) -> Unit
) {
    val context = LocalContext.current
    val today = state.todayKey
    var period by remember { mutableStateOf(state.statsPeriod) }
    var notesText by remember(state.settings.statsNotes) {
        mutableStateOf(state.settings.statsNotes)
    }
    var notesJustSaved by remember { mutableStateOf(false) }

    val stats = remember(state.data, today, period) {
        PrayerViewModel.computeStats(state.data, today, period)
    }
    val periodKeys = remember(today, stats.daysCount) {
        (stats.daysCount - 1 downTo 0).map { DateUtils.addDaysToKey(today, -it) }
    }
    val selectedPeriodData = remember(
        state.data, state.sunnah, state.dhikrCounts, state.adhkarDone, periodKeys
    ) { periodData(state, periodKeys) }

    val weekKeys = remember(today) {
        (6 downTo 0).map { DateUtils.addDaysToKey(today, -it) }
    }
    val prevWeekKeys = remember(today) {
        (13 downTo 7).map { DateUtils.addDaysToKey(today, -it) }
    }
    val weekData = remember(
        state.data, state.sunnah, state.dhikrCounts, state.adhkarDone, weekKeys
    ) { periodData(state, weekKeys) }
    val prevWeekData = remember(state.data, prevWeekKeys) {
        periodData(state, prevWeekKeys)
    }
    val weekStats = remember(state.data, today) {
        PrayerViewModel.computeStats(state.data, today, StatsPeriod.WEEK)
    }
    val streaks = remember(state.data, today) {
        PrayerViewModel.computeStreaks(state.data, today)
    }
    val completeStreak = remember(state.data, today) {
        PrayerViewModel.prayedStreak(state.data, today)
    }
    val rewards = remember(state.data, state.sunnah, today, state.settings.bonusXp) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, today, state.settings.bonusXp)
    }
    val qada = remember(state.data, state.settings.qadaDone) {
        PrayerViewModel.computeQada(state.data, state.settings)
    }
    val aggregates = remember(state.data) {
        var totalLogged = 0
        var totalJamaa = 0
        var fullJamaaDays = 0
        var fajrJamaa = 0
        state.data.values.forEach { day ->
            totalLogged += PrayerViewModel.countDone(day)
            if (Prayer.entries.all { day[it.id] == PrayerStatus.JAMAA.id }) fullJamaaDays++
            if (day[Prayer.FAJR.id] == PrayerStatus.JAMAA.id) fajrJamaa++
            totalJamaa += Prayer.entries.count { day[it.id] == PrayerStatus.JAMAA.id }
        }
        AllTimeAggregates(totalLogged, totalJamaa, fullJamaaDays, fajrJamaa)
    }
    val sunnahCounts = remember(state.sunnah, periodKeys) {
        SunnahPrayer.entries.associate { sunnah ->
            sunnah.id to periodKeys.count { key ->
                state.sunnah[key]?.contains(sunnah.id) == true
            }
        }
    }

    val weekPercent = percentOf(weekData.prayed, weekData.total)
    val prevWeekPercent = percentOf(prevWeekData.prayed, prevWeekData.total)
    val weekDiff = weekPercent - prevWeekPercent
    val weekCompleteDays = weekKeys.count {
        PrayerViewModel.countPrayed(state.data[it]) == 5
    }
    val bestWeekPrayer = Prayer.entries.maxByOrNull { prayer ->
        val counts = weekStats.perPrayer[prayer.id] ?: PrayerCounts()
        counts.jamaa + counts.alone
    }
    val bestWeekCount = bestWeekPrayer?.let { prayer ->
        val counts = weekStats.perPrayer[prayer.id] ?: PrayerCounts()
        counts.jamaa + counts.alone
    } ?: 0
    val mostMissedWeekPrayer = Prayer.entries.maxByOrNull { prayer ->
        weekStats.perPrayer[prayer.id]?.missed ?: 0
    }
    val mostMissedWeekCount = mostMissedWeekPrayer?.let {
        weekStats.perPrayer[it.id]?.missed ?: 0
    } ?: 0
    val mostMissedPeriodCount = Prayer.entries.maxOfOrNull { prayer ->
        stats.perPrayer[prayer.id]?.missed ?: 0
    } ?: 0
    val mostMissedPeriodNames = Prayer.entries
        .filter { (stats.perPrayer[it.id]?.missed ?: 0) == mostMissedPeriodCount }
        .joinToString("، ") { it.arabicName }

    val rawName = state.settings.profileName.trim()
        .ifBlank { state.settings.userProfile.displayName.trim() }
    val firstName = rawName.substringBefore(" ")

    val periodRangeText = when (period) {
        StatsPeriod.WEEK -> "آخر ٧ أيام · ${shortDate(periodKeys.first())} إلى ${shortDate(today)}"
        StatsPeriod.MONTH -> "آخر ٣٠ يومًا · ${shortDate(periodKeys.first())} إلى ${shortDate(today)}"
        StatsPeriod.YEAR -> "آخر ٣٦٥ يومًا · ${shortDate(periodKeys.first())} إلى ${shortDate(today)}"
        StatsPeriod.ALL ->
            "من أول يوم مسجل حتى اليوم · ${stats.daysCount} ${dayWord(stats.daysCount)}"
    }

    // Fixed header (v4.30): «سجل الصلاة والإحصائيات» stays at the
    // top while the record scrolls under it.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        ScreenHeader3D("سجل الصلاة والإحصائيات", "تقويمك وصلاتك وأذكارك في مكان واحد")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberSessionScrollState("stats"))
        ) {

        /* ------------------------- Khatma (v4.37) ------------------------- */
        run {
            val khatma = QuranKhatma.info(state.settings, today)
            if (khatma != null) {
                Card3D(corner = 20.dp, contentPadding = 12.dp) {
                    Text(
                        "🌿 الختمة والورد",
                        color = SalawatiColors.Gold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    if (khatma.completed) {
                        Text(
                            "أتممت ختمتك 🎉 · أيام ورد مكتملة: " +
                                "${state.settings.quranWirdDoneDates.size}",
                            color = SalawatiColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            "تقدم الختمة ${khatma.percent}٪ · باقي " +
                                "${khatma.remainingAyahs} آية (${khatma.remainingPages} صفحة)",
                            color = SalawatiColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ProgressBar3D(progress = khatma.percent / 100f)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            if (khatma.wirdDoneToday) {
                                "ورد النهاردة تم ✓ · أيام ورد مكتملة: " +
                                    "${state.settings.quranWirdDoneDates.size}"
                            } else {
                                "ورد النهاردة: " + QuranKhatma.rangeLabel(
                                    khatma.wirdStartOrdinal, khatma.wirdEndOrdinal
                                )
                            },
                            color = SalawatiColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else if (state.settings.quranLastSurah in 1..114) {
                Card3D(corner = 20.dp, contentPadding = 12.dp) {
                    Text(
                        "📖 المصحف",
                        color = SalawatiColors.Gold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "آخر موضع: " + QuranMeta.labelOf(
                            state.settings.quranLastSurah,
                            state.settings.quranLastAyah
                        ) + " · لسه مفيش ختمة شغالة",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        /* ------------------------- Monthly calendar ------------------------- */
        val todayCal = DateUtils.parseKey(today)
        val daysInMonth = todayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstOfMonthKey =
            DateUtils.addDaysToKey(today, -(todayCal.get(Calendar.DAY_OF_MONTH) - 1))
        val firstWeekdayOffset =
            DateUtils.parseKey(firstOfMonthKey).get(Calendar.DAY_OF_WEEK) - 1
        val calendarCells: List<String?> =
            List(firstWeekdayOffset) { null } +
                (0 until daysInMonth).map { DateUtils.addDaysToKey(firstOfMonthKey, it) }
        val paddedCalendarCells = calendarCells +
            List((7 - calendarCells.size % 7) % 7) { null }

        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${DateUtils.MONTHS_AR[todayCal.get(Calendar.MONTH)]} " +
                        "${todayCal.get(Calendar.YEAR)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Text(
                    "دوس على أي يوم لتعديله",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")
                    .forEach { dayName ->
                        Text(
                            dayName,
                            modifier = Modifier.weight(1f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SalawatiColors.TextDim,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
            }
            Spacer(modifier = Modifier.height(6.dp))
            paddedCalendarCells.chunked(7).forEach { rowCells ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    rowCells.forEach { key ->
                        if (key == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                            )
                        } else {
                            val dayMap = state.data[key]
                            val prayedCount = PrayerViewModel.countPrayed(dayMap)
                            val jamaaCount = Prayer.entries.count {
                                dayMap?.get(it.id) == PrayerStatus.JAMAA.id
                            }
                            val missedCount = Prayer.entries.count {
                                dayMap?.get(it.id) == PrayerStatus.MISSED.id
                            }
                            val isFuture = key > today
                            val isToday = key == today
                            val cellBg = when {
                                isFuture -> Color(0xFF0B1834)
                                prayedCount == 5 && jamaaCount == 5 ->
                                    SalawatiColors.Jamaa.copy(alpha = 0.38f)
                                prayedCount == 5 ->
                                    SalawatiColors.GoldDeep.copy(alpha = 0.42f)
                                missedCount > 0 && prayedCount == 0 ->
                                    SalawatiColors.Missed.copy(alpha = 0.34f)
                                missedCount > 0 ->
                                    SalawatiColors.Missed.copy(alpha = 0.22f)
                                prayedCount >= 3 ->
                                    SalawatiColors.GlowBlue.copy(alpha = 0.30f)
                                prayedCount > 0 ->
                                    SalawatiColors.GlowBlue.copy(alpha = 0.18f)
                                else -> Color(0xFF16264A)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(cellBg)
                                    .border(
                                        if (isToday) 1.6.dp else 0.8.dp,
                                        if (isToday) SalawatiColors.Gold
                                        else Color.White.copy(alpha = 0.09f),
                                        RoundedCornerShape(9.dp)
                                    )
                                    .clickable(enabled = !isFuture) { onEditDay(key) }
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${DateUtils.dayNumber(key)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when {
                                            isFuture -> SalawatiColors.TextDim
                                            prayedCount == 5 -> SalawatiColors.GoldLight
                                            else -> SalawatiColors.TextPrimary
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Prayer.entries.forEach { prayer ->
                                            val status = PrayerStatus.fromId(
                                                dayMap?.get(prayer.id)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (status == PrayerStatus.NONE) {
                                                            Color(0xFF3D5A94)
                                                        } else {
                                                            SalawatiColors.statusColor(status)
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendItem(PrayerStatus.JAMAA, "جماعة")
                LegendItem(PrayerStatus.ALONE, "منفرد")
                LegendItem(PrayerStatus.MISSED, "فائتة")
                LegendItem(PrayerStatus.NONE, "غير مسجلة")
            }
            Text(
                "النقط الخمس داخل كل يوم هي الصلوات الخمس بألوان حالاتها، " +
                    "وخلفية اليوم توضح اكتماله.",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        /* ------------------------- Period selector ------------------------- */
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.28f))
                .border(1.dp, Color(0xFF3D5A94), RoundedCornerShape(999.dp))
                .padding(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatsPeriod.entries.forEach { item ->
                    val selected = period == item
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFFFFEEB0),
                                            SalawatiColors.Gold,
                                            SalawatiColors.GoldDeep
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Transparent)
                                    )
                                }
                            )
                            .clickable { period = item }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            item.label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) Color(0xFF2A1E03)
                            else SalawatiColors.TextPrimary
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            periodRangeText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextSecondary
        )

        /* ------------------------- Status summary ------------------------- */
        CompactSectionTitle("ملخص الحالة")
        listOf(
            PrayerStatus.JAMAA to "في جماعة",
            PrayerStatus.ALONE to "بمفردك",
            PrayerStatus.MISSED to "فائتة",
            PrayerStatus.NONE to "غير مسجلة"
        ).chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { (status, label) ->
                    val count = stats.totals.get(status)
                    val color = SalawatiColors.statusColor(status)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(color.copy(alpha = 0.13f))
                            .border(
                                1.dp,
                                color.copy(alpha = 0.45f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SalawatiColors.TextPrimary
                                )
                            }
                            Text(
                                "${percentOf(count, stats.totalPrayers)}٪",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = SalawatiColors.statusTextColor(status)
                            )
                            Text(
                                "$count صلاة",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.TextSecondary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        /* ----------------------------- Streaks ----------------------------- */
        CompactSectionTitle("الأيام المتتالية")
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox(
                    value = "${streaks.current}",
                    label = "السلسلة الحالية",
                    modifier = Modifier.weight(1f)
                )
                StatBox(
                    value = "${streaks.best}",
                    label = "أطول سلسلة",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                "تُحسب السلسلة هنا بالأيام المتتالية التي صليت فيها الصلوات الخمس " +
                    "كلها في جماعة، وإذا لم يكتمل اليوم بعد تُحسب حتى أمس.",
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
            Text(
                "سلسلة اكتمال الصلوات الخمس الحالية (جماعة أو منفردًا): " +
                    "$completeStreak ${dayWord(completeStreak)}.",
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SalawatiColors.Gold
            )
        }

        /* --------------------------- Weekly report -------------------------- */
        CompactSectionTitle("تقرير الأسبوع")
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "آخر ٧ أيام",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Text(
                    "${shortDate(weekKeys.first())} إلى ${shortDate(today)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox(
                    value = "${weekData.prayed}/٣٥",
                    label = "صلوات مؤداة",
                    modifier = Modifier.weight(1f)
                )
                StatBox(
                    value = "$weekPercent٪",
                    label = "نسبة الالتزام",
                    modifier = Modifier.weight(1f)
                )
                StatBox(
                    value = "$weekCompleteDays/٧",
                    label = "أيام مكتملة",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                when {
                    weekDiff > 0 ->
                        "▲ تقدمت $weekDiff نقطة مئوية عن الأسبوع السابق " +
                            "(${prevWeekData.prayed}/٣٥ · $prevWeekPercent٪)."
                    weekDiff < 0 ->
                        "▼ أقل بـ${-weekDiff} نقطة مئوية من الأسبوع السابق " +
                            "(${prevWeekData.prayed}/٣٥ · $prevWeekPercent٪)، " +
                            "والأسبوع الجديد فرصة للتعويض."
                    else ->
                        "نفس نسبة الأسبوع السابق (${prevWeekData.prayed}/٣٥ · " +
                            "$prevWeekPercent٪)، واصل على الثبات."
                },
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = when {
                    weekDiff > 0 -> SalawatiColors.JamaaText
                    weekDiff < 0 -> SalawatiColors.MissedText
                    else -> SalawatiColors.TextSecondary
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            InfoRow(
                label = "أفضل صلاة هذا الأسبوع",
                value = if (bestWeekCount > 0 && bestWeekPrayer != null) {
                    "${bestWeekPrayer.arabicName} · $bestWeekCount/٧"
                } else {
                    "لم تُسجل صلاة بعد"
                }
            )
            InfoRow(
                label = "أكثر صلاة فائتة",
                value = if (mostMissedWeekCount > 0 && mostMissedWeekPrayer != null) {
                    "${mostMissedWeekPrayer.arabicName} · $mostMissedWeekCount مرات"
                } else {
                    "لا توجد فائتة مسجلة"
                }
            )
            InfoRow(
                label = "السنن والرواتب المؤداة",
                value = "${weekData.sunnahCount} من ${7 * SunnahPrayer.entries.size}"
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                when {
                    weekPercent >= 90 -> "أسبوع قوي ما شاء الله، حافظ على هذا الثبات."
                    weekPercent >= 60 -> "أنت قريب، وكل صلاة إضافية ترفع أسبوعك."
                    weekData.prayed > 0 ->
                        "كل أسبوع فرصة جديدة؛ ابدأ بصلاة واحدة ثابتة ثم زد عليها."
                    else -> "ابدأ بتسجيل أول صلاة، وستظهر هنا صورة أسبوعك."
                },
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.Gold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        /* --------------------- Golden weekly summary ---------------------- */
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF7E3A1), Color(0xFFE8C766), Color(0xFFD9A93F))
                    )
                )
                .border(1.dp, Color(0xFFFFE9A8), RoundedCornerShape(20.dp))
                .padding(13.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF10295E))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        "ملخص الأسبوع",
                        color = Color(0xFFF7E3A1),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    if (firstName.isBlank()) "أسبوعك في زاد" else "أسبوعك يا $firstName",
                    color = Color(0xFF231A04),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black
                )
                SummaryLine("الصلوات", "${weekData.prayed} من ٣٥ · $weekPercent٪")
                SummaryLine("أذكار الصباح", "${weekData.sabahDays} من ٧ أيام")
                SummaryLine("أذكار المساء", "${weekData.masaaDays} من ٧ أيام")
                SummaryLine("مجموع الأذكار", "${weekData.dhikrTotal} ذكرًا")
                SummaryLine(
                    "مقارنة بالأسبوع اللي فات",
                    when {
                        weekDiff > 0 -> "▲ $weekDiff نقطة تحسّن"
                        weekDiff < 0 -> "▼ ${-weekDiff} نقطة، الأسبوع الجاي أحسن بإذن الله"
                        else -> "نفس المستوى، واصل"
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                GoldButton3D(text = "مشاركة الملخص") {
                    val text = buildString {
                        appendLine("ملخص أسبوعي في تطبيق زاد")
                        appendLine("الصلوات: ${weekData.prayed} من 35 ($weekPercent٪)")
                        appendLine("أذكار الصباح: ${weekData.sabahDays} من 7 أيام")
                        appendLine("أذكار المساء: ${weekData.masaaDays} من 7 أيام")
                        appendLine("مجموع الأذكار والتسبيح: ${weekData.dhikrTotal} ذكراً")
                        append(
                            "سلسلة أيام الجماعة الكاملة الحالية: ${streaks.current}"
                        )
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    try {
                        context.startActivity(Intent.createChooser(intent, "مشاركة الملخص"))
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        /* ------------------------------ Badges ------------------------------ */
        CompactSectionTitle(
            "الأوسمة والإنجازات",
            "حصلت على ${rewards.unlockedCount} من ${rewards.badges.size} أوسمة"
        )
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${rewards.xp} نقطة · المستوى ${rewards.level}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        "${rewards.rankTitle} · المستوى التالي عند " +
                            "${rewards.nextLevelXp} نقطة",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
                MedallionIcon(DrawnKind.TROPHY, size = 44.dp, iconSize = 30.dp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            ProgressBar3D(progress = rewards.progressToNext)
        }
        Spacer(modifier = Modifier.height(8.dp))
        rewards.badges.chunked(3).forEach { rowBadges ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowBadges.forEach { badge ->
                    val (current, target) = badgeProgress(
                        badgeId = badge.id,
                        aggregates = aggregates,
                        bestJamaaStreak = streaks.best,
                        totalSunnah = rewards.totalSunnah
                    )
                    val shownCurrent = current.coerceAtMost(target)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(126.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (badge.unlocked) {
                                    SalawatiColors.Gold.copy(alpha = 0.15f)
                                } else {
                                    Color.White.copy(alpha = 0.045f)
                                }
                            )
                            .border(
                                1.dp,
                                if (badge.unlocked) {
                                    SalawatiColors.Gold.copy(alpha = 0.72f)
                                } else {
                                    Color.White.copy(alpha = 0.11f)
                                },
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 7.dp, vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MedallionIcon(
                                badgeIcon(badge.id),
                                size = 36.dp,
                                iconSize = 25.dp
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                badge.title,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (badge.unlocked) {
                                    SalawatiColors.Gold
                                } else {
                                    SalawatiColors.TextPrimary
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                badge.description,
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.TextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                "$shownCurrent/$target" +
                                    if (badge.unlocked) " · تم" else "",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (badge.unlocked) {
                                    SalawatiColors.Gold
                                } else {
                                    SalawatiColors.TextSecondary
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            MiniProgress(
                                progress = if (target > 0) {
                                    shownCurrent.toFloat() / target
                                } else {
                                    0f
                                },
                                color = if (badge.unlocked) {
                                    SalawatiColors.Gold
                                } else {
                                    SalawatiColors.GlowBlueLight
                                }
                            )
                        }
                    }
                }
                repeat(3 - rowBadges.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        /* ------------------------- Most missed prayer ------------------------ */
        CompactSectionTitle("أكثر صلاة تفوتك")
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            if (mostMissedPeriodCount == 0) {
                Text(
                    "لا توجد صلاة فائتة مسجلة في الفترة المختارة.",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.JamaaText
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            mostMissedPeriodNames,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            color = SalawatiColors.MissedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "أكثر صلاة فائتة في الفترة المختارة",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextSecondary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$mostMissedPeriodCount",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = SalawatiColors.Gold
                        )
                        Text(
                            "مرة فوات",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.TextSecondary
                        )
                    }
                }
            }
        }

        /* -------------------------------- Qada ------------------------------- */
        CompactSectionTitle("الفوائت المطلوب قضاؤها")
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "إجمالي ما تبقى للقضاء",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        "دوس على الصلاة بعد قضائها لتسجيلها",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
                Text(
                    "${qada.total}",
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.Gold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Prayer.entries.chunked(3).forEach { rowPrayers ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowPrayers.forEach { prayer ->
                        val remaining = qada.remainingByPrayer[prayer.id] ?: 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (remaining > 0) {
                                        SalawatiColors.Missed.copy(alpha = 0.16f)
                                    } else {
                                        Color.White.copy(alpha = 0.045f)
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (remaining > 0) {
                                        SalawatiColors.Missed.copy(alpha = 0.55f)
                                    } else {
                                        Color.White.copy(alpha = 0.11f)
                                    },
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onQadaTap(prayer) }
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    prayer.arabicName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SalawatiColors.TextPrimary
                                )
                                Text(
                                    "$remaining",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (remaining > 0) {
                                        SalawatiColors.MissedText
                                    } else {
                                        SalawatiColors.TextDim
                                    }
                                )
                            }
                        }
                    }
                    repeat(3 - rowPrayers.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(
                "تراجع عن آخر قضاء",
                color = if (state.settings.qadaLog.isEmpty()) {
                    SalawatiColors.TextDim
                } else {
                    SalawatiColors.Gold
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clickable { onQadaUndo() }
            )
        }

        /* --------------------------- Sunnah prayers -------------------------- */
        CompactSectionTitle(
            "السنن والرواتب",
            "نسبة كل سنة في الفترة المختارة"
        )
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            SunnahPrayer.entries.forEach { sunnah ->
                val count = sunnahCounts[sunnah.id] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        sunnahDisplayName(sunnah),
                        modifier = Modifier.width(92.dp),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SalawatiColors.TextPrimary,
                        maxLines = 1
                    )
                    MiniProgress(
                        progress = if (stats.daysCount > 0) {
                            count.toFloat() / stats.daysCount
                        } else {
                            0f
                        },
                        color = SalawatiColors.Gold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "$count/${stats.daysCount}",
                        modifier = Modifier.width(48.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "${percentOf(count, stats.daysCount)}٪",
                        modifier = Modifier.width(40.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "إجمالي السنن المؤداة في الفترة: ${selectedPeriodData.sunnahCount}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.Gold
            )
        }

        /* -------------------------- Per-prayer summary ----------------------- */
        CompactSectionTitle("ملخص كل صلاة")
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            Prayer.entries.forEachIndexed { index, prayer ->
                val counts = stats.perPrayer[prayer.id] ?: PrayerCounts()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DrawnIcon(
                            kind = when (prayer) {
                                Prayer.MAGHRIB, Prayer.ISHA -> DrawnKind.MOON
                                else -> DrawnKind.SUN
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            prayer.arabicName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = SalawatiColors.TextPrimary
                        )
                    }
                    Text(
                        "${counts.jamaa + counts.alone}/${stats.daysCount} مؤداة",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                SegmentedPrayerBar(counts = counts, total = stats.daysCount)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PrayerStatus.entries.forEach { status ->
                        val label = when (status) {
                            PrayerStatus.JAMAA -> "جماعة"
                            PrayerStatus.ALONE -> "منفرد"
                            PrayerStatus.MISSED -> "فائتة"
                            PrayerStatus.NONE -> "غير مسجلة"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(SalawatiColors.statusColor(status))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "$label ${percentOf(counts.get(status), stats.daysCount)}٪",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.statusTextColor(status),
                                maxLines = 1
                            )
                        }
                    }
                }
                if (index < Prayer.entries.lastIndex) {
                    Spacer(modifier = Modifier.height(13.dp))
                }
            }
        }

        /* ------------------------- Adhkar statistics ------------------------- */
        CompactSectionTitle(
            "إحصائيات الأذكار والتسبيح",
            "حسب الفترة المختارة"
        )
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox(
                    value = "${selectedPeriodData.sabahDays}/${stats.daysCount}",
                    label = "أيام أذكار الصباح",
                    modifier = Modifier.weight(1f)
                )
                StatBox(
                    value = "${selectedPeriodData.masaaDays}/${stats.daysCount}",
                    label = "أيام أذكار المساء",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(11.dp))
            val maxDhikrCount =
                (selectedPeriodData.dhikrByFormula.values.maxOrNull() ?: 1).coerceAtLeast(1)
            // Built-in formulas plus the user's own tasbih adhkar (v4.26);
            // archived ones still show while the period has counts for them.
            val dhikrRows: List<Pair<String, String>> =
                DhikrFormula.entries.map { it.id to it.label } +
                    state.settings.customTasbihDhikr
                        .filter {
                            !it.archived ||
                                (selectedPeriodData.dhikrByFormula[it.id] ?: 0) > 0
                        }
                        .map { it.id to it.name }
            dhikrRows.forEach { (formulaId, formulaLabel) ->
                val count = selectedPeriodData.dhikrByFormula[formulaId] ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        formulaLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        "$count مرة",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                MiniProgress(
                    progress = count.toFloat() / maxDhikrCount,
                    color = SalawatiColors.GlowBlueLight
                )
                Spacer(modifier = Modifier.height(9.dp))
            }
            Text(
                "المجموع في الفترة: ${selectedPeriodData.dhikrTotal} ذكرًا",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.Gold
            )
        }

        /* -------------------------------- Notes ------------------------------ */
        CompactSectionTitle("ملاحظاتي")
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            OutlinedTextField(
                value = notesText,
                onValueChange = {
                    notesText = it
                    notesJustSaved = false
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                placeholder = {
                    Text(
                        "اكتب ملاحظة عن صلاتك أو هدفك القادم...",
                        color = SalawatiColors.TextDim,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SalawatiColors.TextPrimary,
                    unfocusedTextColor = SalawatiColors.TextPrimary,
                    focusedBorderColor = SalawatiColors.Gold,
                    unfocusedBorderColor = Color(0xFF3D5A94),
                    cursorColor = SalawatiColors.Gold,
                    focusedContainerColor = Color.Black.copy(alpha = 0.25f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.25f)
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            GoldButton3D(
                text = if (notesJustSaved && notesText == state.settings.statsNotes) {
                    "تم حفظ الملاحظات ✓"
                } else {
                    "حفظ الملاحظات"
                }
            ) {
                onSaveNotes(notesText)
                notesJustSaved = true
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Card3D(corner = 20.dp, contentPadding = 12.dp) {
            ToggleRow3D(
                title = "الملخص الأسبوعي",
                subtitle = "إشعار ومربع ملخص كل جمعة الصبح 9 بملخص صلاتك وأذكارك",
                checked = state.settings.weeklySummaryEnabled,
                onCheckedChange = onSetWeeklySummary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CompactSectionTitle(title: String, subtitle: String = "") {
    Spacer(modifier = Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(SalawatiColors.GoldLight, SalawatiColors.GoldDeep)
                    )
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.Gold
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun LegendItem(status: PrayerStatus, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (status == PrayerStatus.NONE) {
                        Color(0xFF3D5A94)
                    } else {
                        SalawatiColors.statusColor(status)
                    }
                )
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextSecondary
        )
    }
}

@Composable
private fun MiniProgress(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.42f))
            .border(0.7.dp, Color.White.copy(alpha = 0.12f), shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(shape)
                .background(
                    Brush.horizontalGradient(listOf(color.copy(alpha = 0.75f), color))
                )
        )
    }
}

@Composable
private fun SegmentedPrayerBar(counts: PrayerCounts, total: Int) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.42f))
            .border(0.7.dp, Color.White.copy(alpha = 0.12f), shape)
    ) {
        PrayerStatus.entries.forEach { status ->
            val count = counts.get(status)
            if (count > 0 && total > 0) {
                Box(
                    modifier = Modifier
                        .weight(count.toFloat() / total)
                        .height(9.dp)
                        .background(SalawatiColors.statusColor(status))
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextSecondary
        )
        Text(
            value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black,
            color = SalawatiColors.TextPrimary
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color(0xFF4A3A08), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color(0xFF231A04), fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.Gold,
                maxLines = 1
            )
            Text(
                label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/* --------------------------------- More --------------------------------- */

@Composable
fun MoreScreen(
    state: UiState,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenPrayerSettings: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenSalawat: () -> Unit = {},
    onOpenMushaf: () -> Unit = {}
) {
    // v4.23 cleanup: «المزيد» is a clean hub for the non-daily sections.
    // The inline adhan/reminder toggles and direct backup buttons that
    // used to live here duplicated their own pages (prayer settings,
    // salawat settings, general settings) — each thing now lives in
    // exactly one place, one tap away from here.
    val name = state.settings.userProfile.displayName.trim().ifBlank { "علاء" }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("more"))
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenProfile)
                .padding(vertical = 4.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, fontSize = 24.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                Text(
                    if (state.settings.userProfile.signedIn) {
                        state.settings.userProfile.email
                    } else "بروفايلي · الاسم والصورة والنقاط",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))
                        )
                    )
                    .border(2.dp, SalawatiColors.Gold, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(name.take(1), color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(modifier = Modifier.height(15.dp))

        MenuRow3D(
            kind = DrawnKind.BOOK,
            title = "المصحف",
            subtitle = mushafHomeSummary(state),
            onClick = onOpenMushaf
        )
        MenuRow3D(
            kind = DrawnKind.TROPHY,
            title = "سجل الصلاة والإحصائيات",
            subtitle = "سلسلة الأيام · النقاط · الشارات · عدّاد القضاء",
            onClick = onOpenStats
        )
        MenuRow3D(
            kind = DrawnKind.COMPASS,
            title = "اتجاه القبلة",
            subtitle = "بوصلة القبلة من موقعك",
            onClick = onOpenQibla
        )
        MenuRow3D(
            kind = DrawnKind.BELL,
            title = "إعدادات الصلاة والمؤذن",
            subtitle = "صوت المؤذن والإقامة والتذكيرات والويدجت",
            onClick = onOpenPrayerSettings
        )
        MenuRow3D(
            kind = DrawnKind.HEART,
            title = "تذكير الصلاة على النبي ﷺ",
            subtitle = "الصوت ووقت التكرار، طول اليوم",
            onClick = onOpenSalawat
        )
        MenuRow3D(
            kind = DrawnKind.CLOUD,
            title = "الحساب والنسخة الاحتياطية",
            subtitle = if (state.driveBusy) {
                "جارٍ الاتصال بحساب جوجل…"
            } else if (state.settings.userProfile.signedIn) {
                "آخر حفظ: " + state.settings.userProfile.lastSyncTime.ifBlank { "لم يتم بعد" }
            } else {
                "حفظ على جوجل أو ملف على هاتفك"
            },
            onClick = onOpenSettings
        )
        MenuRow3D(
            kind = DrawnKind.GEAR,
            title = "الإعدادات العامة",
            subtitle = "المظهر · حجم الخط · التحديثات · البيانات",
            onClick = onOpenSettings
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun MenuRow3D(
    kind: DrawnKind,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card3D(
        modifier = Modifier.padding(bottom = 10.dp),
        glow = SalawatiColors.GlowBlue,
        corner = 20.dp,
        contentPadding = 12.dp,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MedallionIcon(kind, size = 52.dp, iconSize = 36.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                Text(subtitle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SalawatiColors.TextSecondary)
            }
            ChevronIcon(pointsRight = false, modifier = Modifier.size(22.dp))
        }
    }
}

/* --------------------------------- Qibla --------------------------------- */

@Composable
fun QiblaScreen(state: UiState) {
    val context = LocalContext.current
    val bearing = remember(state.settings.locationLat, state.settings.locationLon) {
        PrayerTimes.qiblaBearing(state.settings.locationLat, state.settings.locationLon)
    }
    var azimuth by remember { mutableFloatStateOf(Float.NaN) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        var gravity: FloatArray? = null
        var geomagnetic: FloatArray? = null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    gravity = event.values.clone()
                } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    geomagnetic = event.values.clone()
                }
                val g = gravity
                val m = geomagnetic
                if (g != null && m != null) {
                    val r = FloatArray(9)
                    val i = FloatArray(9)
                    if (SensorManager.getRotationMatrix(r, i, g, m)) {
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(r, orientation)
                        var deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        if (deg < 0) deg += 360f
                        azimuth = deg
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sm != null && accel != null && magnet != null) {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm?.unregisterListener(listener) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("qibla"))
            .padding(horizontal = 15.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenHeader3D("اتجاه القبلة", state.settings.locationName)
        Text(
            "زاوية القبلة من الشمال: ${bearing.roundToInt()}°",
            color = SalawatiColors.Gold,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(20.dp))
        val rotation = if (azimuth.isNaN()) bearing.toFloat() else (bearing - azimuth).toFloat()
        Box(
            modifier = Modifier
                .size(260.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF1A3A75), Color(0xFF0A1836))
                    )
                )
                .border(2.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            DrawnIcon(
                DrawnKind.COMPASS,
                modifier = Modifier
                    .size(210.dp)
                    .rotate(rotation)
            )
            Text(
                "🕋",
                fontSize = 30.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Card3D(modifier = Modifier.fillMaxWidth()) {
            Text(
                if (azimuth.isNaN()) {
                    "حساس البوصلة غير متاح على هذا الجهاز، فالسهم ثابت على زاوية القبلة من الشمال. وجّه أعلى الموبايل نحو الشمال ثم اتجه مع السهم."
                } else {
                    "لفّ الموبايل بهدوء لحد ما سهم البوصلة يشاور على الكعبة فوق، وكده أنت واقف باتجاه القبلة. ابعد عن أي معدن أو مغناطيس عشان القراءة تظبط."
                },
                color = SalawatiColors.TextPrimary,
                fontSize = 14.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
