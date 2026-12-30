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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.DhikrFormula
import com.salawati.app.model.Prayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.Chip3D
import com.salawati.app.ui.components.DrawnIcon
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.components.GoldButton3D
import com.salawati.app.ui.components.MedallionIcon
import com.salawati.app.ui.components.ProgressBar3D
import com.salawati.app.ui.components.ScreenHeader3D
import com.salawati.app.ui.components.SectionTitle3D
import com.salawati.app.ui.components.ToggleRow3D
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils
import java.util.Calendar
import kotlin.math.roundToInt

private data class PeriodData(
    val prayed: Int,
    val total: Int,
    val sabahDays: Int,
    val masaaDays: Int,
    val dhikrByFormula: Map<String, Int>,
    val dhikrTotal: Int
)

private fun periodData(state: UiState, keys: List<String>): PeriodData {
    var prayed = 0
    var sabah = 0
    var masaa = 0
    val byFormula = mutableMapOf<String, Int>()
    keys.forEach { key ->
        prayed += PrayerViewModel.countPrayed(state.data[key])
        if (state.adhkarDone[key]?.contains("morning") == true) sabah++
        if (state.adhkarDone[key]?.contains("evening") == true) masaa++
        state.dhikrCounts[key]?.forEach { (fid, count) ->
            byFormula[fid] = (byFormula[fid] ?: 0) + count
        }
    }
    return PeriodData(
        prayed = prayed,
        total = keys.size * 5,
        sabahDays = sabah,
        masaaDays = masaa,
        dhikrByFormula = byFormula,
        dhikrTotal = byFormula.values.sum()
    )
}

@Composable
fun StatsV3Screen(
    state: UiState,
    onEditDay: (String) -> Unit,
    onQadaTap: (Prayer) -> Unit,
    onQadaUndo: () -> Unit,
    onSetWeeklySummary: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var monthly by remember { mutableStateOf(false) }
    val today = state.todayKey

    val weekKeys = remember(today) {
        (6 downTo 0).map { DateUtils.addDaysToKey(today, -it) }
    }
    val prevWeekKeys = remember(today) {
        (13 downTo 7).map { DateUtils.addDaysToKey(today, -it) }
    }
    val monthKeys = remember(today) {
        val cal = DateUtils.parseKey(today)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        (0 until day).map { DateUtils.addDaysToKey(today, -it) }.reversed()
    }
    val keys = if (monthly) monthKeys else weekKeys
    val data = remember(state.data, state.dhikrCounts, state.adhkarDone, keys) {
        periodData(state, keys)
    }
    val week = remember(state.data, state.dhikrCounts, state.adhkarDone, weekKeys) {
        periodData(state, weekKeys)
    }
    val prevWeek = remember(state.data, prevWeekKeys) { periodData(state, prevWeekKeys) }
    val streak = remember(state.data, today) { PrayerViewModel.prayedStreak(state.data, today) }
    val rewards = remember(state.data, state.sunnah, today) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, today)
    }
    val qada = remember(state.data, state.settings.qadaDone) {
        PrayerViewModel.computeQada(state.data, state.settings)
    }
    val percent = if (data.total > 0) (data.prayed * 100 / data.total) else 0
    val weekPercent = if (week.total > 0) (week.prayed * 100 / week.total) else 0
    val prevPercent = if (prevWeek.total > 0) (prevWeek.prayed * 100 / prevWeek.total) else 0
    val diff = weekPercent - prevPercent
    val name = state.settings.userProfile.displayName.trim()
        .substringBefore(" ").ifBlank { "علاء" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        ScreenHeader3D("إحصائياتي", "سجل الصلاة والأذكار")

        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Chip3D(text = "هذا الأسبوع", selected = !monthly) { monthly = false }
            Chip3D(text = "هذا الشهر", selected = monthly) { monthly = true }
        }
        Spacer(modifier = Modifier.height(13.dp))

        // Weekly summary gold card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF7E3A1), Color(0xFFE8C766), Color(0xFFD9A93F))
                    )
                )
                .border(1.dp, Color(0xFFFFE9A8), RoundedCornerShape(24.dp))
                .padding(16.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF123524))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        "ملخص الأسبوع",
                        color = Color(0xFFF7E3A1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "أسبوعك يا $name",
                    color = Color(0xFF231A04),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
                SummaryLine("الصلوات", "${week.prayed} من ٣٥ · $weekPercent٪")
                SummaryLine("أذكار الصباح", "${week.sabahDays} من ٧ أيام")
                SummaryLine("أذكار المساء", "${week.masaaDays} من ٧ أيام")
                SummaryLine("مجموع الأذكار", "${week.dhikrTotal} ذكرًا")
                SummaryLine(
                    "مقارنة بالأسبوع اللي فات",
                    when {
                        diff > 0 -> "▲ $diff٪ تحسّن"
                        diff < 0 -> "▼ ${-diff}٪، الأسبوع الجاي أحسن بإذن الله"
                        else -> "نفس المستوى، واصل"
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                GoldButton3D(text = "مشاركة الملخص") {
                    val text = buildString {
                        appendLine("ملخص أسبوعي في تطبيق صلواتي")
                        appendLine("الصلوات: ${week.prayed} من 35 ($weekPercent٪)")
                        appendLine("أذكار الصباح: ${week.sabahDays} من 7 أيام")
                        appendLine("أذكار المساء: ${week.masaaDays} من 7 أيام")
                        appendLine("مجموع الأذكار والتسبيح: ${week.dhikrTotal} ذكراً")
                        append("سلسلة الأيام: $streak")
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
        Spacer(modifier = Modifier.height(13.dp))

        Card3D {
            Row(modifier = Modifier.fillMaxWidth()) {
                StatCell("$percent٪", "التزام الصلاة", Modifier.weight(1f))
                StatCell("$streak", "سلسلة الأيام", Modifier.weight(1f))
                StatCell("${qada.total}", "صلوات قضاء", Modifier.weight(1f))
            }
        }

        SectionTitle3D("سجل الصلاة")
        Card3D {
            if (!monthly) {
                weekKeys.forEach { key ->
                    val prayedCount = PrayerViewModel.countPrayed(state.data[key])
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditDay(key) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            DateUtils.dayNameShort(key),
                            modifier = Modifier.width(72.dp),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SalawatiColors.TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Prayer.entries.forEach { prayer ->
                                val st = state.data[key]?.get(prayer.id)
                                val on = st == "jamaa" || st == "alone"
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (on) Brush.radialGradient(
                                                listOf(Color(0xFFFFF0B3), SalawatiColors.GoldDeep)
                                            ) else Brush.radialGradient(
                                                listOf(Color(0xFF26365C), Color(0xFF16264A))
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            if (on) Color(0xFFFFE9A8) else Color(0xFF41598C),
                                            CircleShape
                                        )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            "$prayedCount/٥",
                            color = SalawatiColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    "كل نقطة دهبية صلاة اتعلّم عليها. دوس على أي يوم عشان تعدّل سجله.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                val cal = DateUtils.parseKey(today)
                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val firstKey = DateUtils.addDaysToKey(today, -(cal.get(Calendar.DAY_OF_MONTH) - 1))
                val allKeys = (0 until daysInMonth).map { DateUtils.addDaysToKey(firstKey, it) }
                allKeys.chunked(7).forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowKeys.forEach { key ->
                            val isFuture = key > today
                            val count = PrayerViewModel.countPrayed(state.data[key])
                            val bg = when {
                                isFuture -> Color(0xFF101E3C)
                                count == 5 -> Color(0xFF8A6D1F)
                                count >= 3 -> Color(0xFF223A6E)
                                count > 0 -> Color(0xFF1A2C52)
                                else -> Color(0xFF16264A)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(bg)
                                    .clickable(enabled = !isFuture) { onEditDay(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${DateUtils.dayNumber(key)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isFuture) {
                                            SalawatiColors.TextDim
                                        } else SalawatiColors.TextPrimary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    count == 5 -> Color(0xFFF6DD8F)
                                                    count > 0 -> SalawatiColors.GlowBlueLight
                                                    else -> Color(0xFF41598C)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                        repeat(7 - rowKeys.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Text(
                    "اليوم الدهبي صلواته كاملة، والأزرق ناقصه صلاة أو اتنين. دوس على أي يوم لعرضه وتعديله.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        SectionTitle3D("إحصائيات الأذكار والتسبيح")
        Card3D {
            val maxCount = (data.dhikrByFormula.values.maxOrNull() ?: 1).coerceAtLeast(1)
            DhikrFormula.entries.forEach { formula ->
                val count = data.dhikrByFormula[formula.id] ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        formula.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        "$count مرة",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                ProgressBar3D(progress = count.toFloat() / maxCount)
                Spacer(modifier = Modifier.height(11.dp))
            }
            Text(
                "المجموع: ${data.dhikrTotal} ذكرًا ${if (monthly) "هذا الشهر" else "هذا الأسبوع"}",
                color = SalawatiColors.Gold,
                fontWeight = FontWeight.Black
            )
        }

        SectionTitle3D("النقاط والشارات والقضاء")
        Card3D {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "${rewards.xp} نقطة · المستوى ${rewards.level}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        rewards.rankTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
                MedallionIcon(DrawnKind.TROPHY, size = 52.dp, iconSize = 36.dp)
            }
            Spacer(modifier = Modifier.height(9.dp))
            ProgressBar3D(progress = rewards.progressToNext)
            Spacer(modifier = Modifier.height(12.dp))
            rewards.badges.chunked(2).forEach { rowBadges ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    rowBadges.forEach { badge ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    if (badge.unlocked) {
                                        SalawatiColors.Gold.copy(alpha = 0.16f)
                                    } else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    1.dp,
                                    if (badge.unlocked) SalawatiColors.Gold.copy(alpha = 0.7f)
                                    else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(15.dp)
                                )
                                .padding(10.dp)
                        ) {
                            Column {
                                Text(
                                    (if (badge.unlocked) "♛ " else "🔒 ") + badge.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (badge.unlocked) {
                                        SalawatiColors.Gold
                                    } else SalawatiColors.TextSecondary
                                )
                                Text(
                                    badge.description,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.TextSecondary
                                )
                            }
                        }
                    }
                    if (rowBadges.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(9.dp))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "عدّاد القضاء — دوس على الصلاة بعد قضائها",
                fontWeight = FontWeight.ExtraBold,
                color = SalawatiColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Prayer.entries.forEach { prayer ->
                    val remaining = qada.remainingByPrayer[prayer.id] ?: 0
                    Chip3D(
                        text = "${prayer.arabicName} $remaining",
                        selected = remaining > 0
                    ) { onQadaTap(prayer) }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "تراجع عن آخر قضاء",
                color = SalawatiColors.Gold,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clickable { onQadaUndo() }
            )
        }

        Spacer(modifier = Modifier.height(13.dp))
        Card3D {
            ToggleRow3D(
                title = "الملخص الأسبوعي",
                subtitle = "يوصلك إشعار كل جمعة بعد العشاء بملخص صلاتك وأذكارك",
                checked = state.settings.weeklySummaryEnabled,
                onCheckedChange = onSetWeeklySummary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color(0xFF4A3A08), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color(0xFF231A04), fontSize = 14.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 21.sp, fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SalawatiColors.TextSecondary)
    }
}

/* --------------------------------- More --------------------------------- */

@Composable
fun MoreScreen(
    state: UiState,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenQibla: () -> Unit,
    onSetAdhan: (Prayer, Boolean) -> Unit,
    onSetSalawat: (Boolean, Int?) -> Unit,
    onSetAdhkarReminder: (Boolean) -> Unit,
    onSetWeeklySummary: (Boolean) -> Unit,
    onBackupToDrive: () -> Unit,
    onRestoreFromDrive: () -> Unit
) {
    val name = state.settings.userProfile.displayName.trim().ifBlank { "علاء" }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, fontSize = 24.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                Text(
                    if (state.settings.userProfile.signedIn) {
                        state.settings.userProfile.email
                    } else "حسابك ونسختك الاحتياطية",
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
                            listOf(Color(0xFF4FD1C5), Color(0xFF14666B), Color(0xFF0A2E4D))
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
            kind = DrawnKind.TROPHY,
            title = "إحصائياتي",
            subtitle = "سلسلة الأيام · النقاط · الشارات · عدّاد القضاء",
            onClick = onOpenStats
        )
        MenuRow3D(
            kind = DrawnKind.COMPASS,
            title = "اتجاه القبلة",
            subtitle = "بوصلة القبلة من موقعك",
            onClick = onOpenQibla
        )

        SectionTitle3D("إعدادات الصلاة والمؤذن")
        Card3D {
            val moreContext = LocalContext.current
            Text(
                "صوت المؤذن: صوت منبه الجهاز الافتراضي، وتقدر تغيّره من إعدادات أصوات الموبايل. ولو الأذان اتأخر، فعّل «المنبهات والتذكيرات» للتطبيق من إعدادات الموبايل.",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(9.dp))
            GoldButton3D(text = "فتح إعدادات المنبهات الدقيقة") {
                try {
                    val intent = if (android.os.Build.VERSION.SDK_INT >= 31) {
                        android.content.Intent(
                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            android.net.Uri.parse("package:" + moreContext.packageName)
                        )
                    } else {
                        android.content.Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:" + moreContext.packageName)
                        )
                    }
                    moreContext.startActivity(intent)
                } catch (_: Throwable) {
                }
            }
            Prayer.entries.forEach { prayer ->
                ToggleRow3D(
                    title = "أذان ${prayer.arabicName}",
                    checked = state.settings.adhanOn(prayer.id),
                    onCheckedChange = { onSetAdhan(prayer, it) }
                )
            }
        }

        SectionTitle3D("التذكيرات")
        Card3D {
            ToggleRow3D(
                title = "أذكار الصباح والمساء",
                subtitle = "الصباح ٦:٠٠ ص · المساء ٥:٣٠ م",
                checked = state.settings.adhkarReminderEnabled,
                onCheckedChange = onSetAdhkarReminder
            )
            ToggleRow3D(
                title = "الصلاة على النبي ﷺ",
                subtitle = "تذكير صوتي — وساعات هدوء من ١١ م إلى ٦ ص",
                checked = state.settings.salawatEnabled,
                onCheckedChange = { onSetSalawat(it, null) }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "كل",
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.TextPrimary
                )
                listOf(15, 30, 60).forEach { minutes ->
                    Chip3D(
                        text = "$minutes دقيقة",
                        selected = state.settings.salawatIntervalMin == minutes
                    ) { onSetSalawat(state.settings.salawatEnabled, minutes) }
                }
            }
            ToggleRow3D(
                title = "الملخص الأسبوعي",
                subtitle = "إشعار كل جمعة بعد العشاء",
                checked = state.settings.weeklySummaryEnabled,
                onCheckedChange = onSetWeeklySummary
            )
        }

        Spacer(modifier = Modifier.height(13.dp))
        MenuRow3D(
            kind = DrawnKind.CLOUD,
            title = "النسخة الاحتياطية على جوجل",
            subtitle = if (state.driveBusy) "جارٍ التنفيذ..." else "احفظ نسخة من بياناتك على حسابك",
            onClick = onBackupToDrive
        )
        MenuRow3D(
            kind = DrawnKind.CLOUD,
            title = "استرجاع النسخة من جوجل",
            subtitle = "استبدال بيانات الجهاز بالنسخة المحفوظة",
            onClick = onRestoreFromDrive
        )
        MenuRow3D(
            kind = DrawnKind.GEAR,
            title = "الإعدادات العامة",
            subtitle = "الحساب · التحديثات · المظهر · مسح البيانات",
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
            Text("‹", fontSize = 25.sp, fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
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
            .verticalScroll(rememberScrollState())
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
