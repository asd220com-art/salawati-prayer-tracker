package com.salawati.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.salawati.app.data.AdhkarCategory
import com.salawati.app.data.AdhkarData
import com.salawati.app.model.DhikrFormula
import com.salawati.app.model.TasbihChallengeDef
import com.salawati.app.model.TasbihChallenges
import com.salawati.app.model.TasbihDailyChallenge
import com.salawati.app.model.Prayer
import com.salawati.app.model.PrayerStatus
import com.salawati.app.model.SunnahPrayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.CheckCircle3D
import com.salawati.app.ui.components.ChevronIcon
import com.salawati.app.ui.components.Chip3D
import com.salawati.app.ui.components.DrawnIcon
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.components.GoldButton3D
import com.salawati.app.ui.components.MedallionIcon
import com.salawati.app.ui.components.ProgressBar3D
import com.salawati.app.ui.components.RoundMedallion
import com.salawati.app.ui.components.ScreenHeader3D
import com.salawati.app.ui.components.SectionTitle3D
import com.salawati.app.ui.components.ToggleRow3D
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("الرئيسية"),
    PRAYER("الصلاة"),
    ADHKAR("الأذكار"),
    TASBEEH("المسبحة"),
    STATS("السجل")
}

private fun prayerKind(prayer: Prayer): DrawnKind = when (prayer) {
    Prayer.FAJR -> DrawnKind.MOON
    Prayer.DHUHR -> DrawnKind.SUN
    Prayer.ASR -> DrawnKind.CLOCK
    Prayer.MAGHRIB -> DrawnKind.MOON
    Prayer.ISHA -> DrawnKind.MOON
}

private fun vibrate(context: Context, millis: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
    try {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator?.vibrate(VibrationEffect.createOneShot(millis, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(millis)
        }
    } catch (_: Throwable) {
    }
}

/** Finish-a-dhikr vibration per the user's chosen strength (v4.13). */
private fun vibrateDhikrDone(context: Context, strength: String, categoryDone: Boolean = false) {
    val (millis, amplitude) = when (strength) {
        "light" -> 45L to 70
        "medium" -> 90L to 150
        else -> 150L to 255
    }
    vibrate(context, if (categoryDone) millis * 2 else millis, amplitude)
}

/* ------------------------------- Home ------------------------------- */

/**
 * Which adhkar the home card offers right now:
 * morning 04:00–11:59, evening 12:00–20:59, sleep 21:00–03:59.
 */
private fun adhkarForHour(hour: Int): Pair<String, String> = when (hour) {
    in 4..11 -> "morning" to "ابدأ أذكار الصباح ‹"
    in 12..20 -> "evening" to "ابدأ أذكار المساء ‹"
    else -> "sleep" to "ابدأ أذكار النوم ‹"
}

@Composable
fun HomeScreen(
    state: UiState,
    onNavigate: (AppTab) -> Unit,
    onOpenAdhkar: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePrayer: (Prayer) -> Unit,
    onOpenPoints: () -> Unit = {},
    onOpenMushaf: () -> Unit = {}
) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val isMorning = hour in 4..11
    val name = resolvedProfileName(state)
    val (adhkarId, adhkarButton) = adhkarForHour(hour)
    val adhkarDoneToday = state.adhkarDone[state.todayKey]?.contains(adhkarId) == true
    val todayDone = PrayerViewModel.countPrayed(state.data[state.todayKey])
    val todayDhikr = state.dhikrCounts[state.todayKey]?.values?.sum() ?: 0
    val streak = remember(state.data, state.todayKey) {
        PrayerViewModel.prayedStreak(state.data, state.todayKey)
    }
    val rewards = remember(state.data, state.sunnah, state.todayKey, state.settings.bonusXp) {
        PrayerViewModel.computeRewards(state.data, state.sunnah, state.todayKey, state.settings.bonusXp)
    }
    val times = remember(state.todayKey, state.settings) {
        PrayerTimes.forDate(state.todayKey, state.settings)
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val next = remember(times, now / 1000) {
        PrayerTimes.next(
            times,
            PrayerTimes.forDate(DateUtils.addDaysToKey(state.todayKey, 1), state.settings),
            PrayerTimes.forDate(DateUtils.addDaysToKey(state.todayKey, -1), state.settings),
            now
        )
    }

    // Compact single-screen home at 100%. When the user enlarges the app
    // font, the page scrolls and cards keep their natural height instead
    // of squeezing rows or clipping text.
    // Always scrollable with natural card heights: rows never share a
    // leftover height by weight, so nothing squeezes at any font scale.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("home"))
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top bar in one box: profile (right in RTL), points (center), settings (left)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1C3468), Color(0xFF0D1D40))))
                .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarCircle(
                avatarId = state.settings.avatarId,
                name = name,
                size = 48.dp
            ) { onOpenProfile() }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.34f))
                        .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
                        .clickable { onOpenPoints() }
                        .padding(horizontal = 18.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        "نقاطي",
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.ExtraBold,
                        color = SalawatiColors.TextSecondary
                    )
                    Text(
                        "♛ ${rewards.xp}",
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))))
                    .border(1.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape)
                    .clickable { onOpenSettings() },
                contentAlignment = Alignment.Center
            ) {
                DrawnIcon(DrawnKind.GEAR, modifier = Modifier.size(28.dp))
            }
        }

        // Greeting + time-based adhkar + quick stats
        Card3D(corner = 20.dp, contentPadding = 9.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isMorning) "صباح الخير يا $name" else "مساء الخير يا $name",
                        color = SalawatiColors.Gold,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "${DateUtils.gregText(state.todayKey)} · ${DateUtils.hijriText(state.todayKey)}",
                        color = SalawatiColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                DrawnIcon(DrawnKind.MOSQUE, modifier = Modifier.size(42.dp))
            }
            if (!adhkarDoneToday) {
                Spacer(modifier = Modifier.height(7.dp))
                GoldButton3D(text = adhkarButton) { onOpenAdhkar(adhkarId) }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.Black.copy(alpha = 0.34f))
                    .padding(vertical = 5.dp)
            ) {
                QuickStat("$todayDone/٥", "صلوات اليوم", Modifier.weight(1f))
                QuickStat("$todayDhikr", "تسبيحاتك", Modifier.weight(1f))
                QuickStat("$streak", "سلسلة الأيام", Modifier.weight(1f))
            }
        }

        // Next prayer hero (v4.23 cleanup): the home page is the day at
        // a glance — next prayer + countdown, today's prayers, the
        // time-based adhkar above, and the points in the top bar. The
        // adhkar/tasbeeh tiles duplicated the bottom nav, and the
        // salawat card lives in its own settings page now.
        Card3D(corner = 20.dp, contentPadding = 12.dp, onClick = { onNavigate(AppTab.PRAYER) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "الصلاة القادمة" + if (next.isTomorrow) " (غداً)" else "",
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    )
                    Text(
                        "${next.prayer.arabicName}  ${PrayerTimes.formatTime(next.atMillis)}",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 27.sp,
                        lineHeight = 33.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "⌛ ${PrayerTimes.formatCountdown(next.atMillis - now)}",
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    val span = (next.atMillis - next.previousMillis).coerceAtLeast(1)
                    ProgressBar3D(
                        progress = ((now - next.previousMillis).toFloat() / span).coerceIn(0f, 1f),
                        modifier = Modifier.width(104.dp)
                    )
                }
            }
        }

        // Mushaf card (v4.37): continue reading + khatma progress.
        Card3D(corner = 20.dp, contentPadding = 12.dp, onClick = onOpenMushaf) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrawnIcon(DrawnKind.BOOK, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "المصحف",
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        lineHeight = 20.sp
                    )
                    Text(
                        mushafHomeSummary(state),
                        color = SalawatiColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
                Text(
                    "‹",
                    color = SalawatiColors.Gold,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Prayer tracking (compact rows)
        Card3D(
            corner = 20.dp,
            contentPadding = 10.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("متابعة الصلاة", fontSize = 16.sp, lineHeight = 20.sp, maxLines = 1, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                Text(
                    "$todayDone من ٥",
                    color = SalawatiColors.Gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            ProgressBar3D(progress = todayDone / 5f)
            Spacer(modifier = Modifier.height(6.dp))
            Prayer.entries.forEach { prayer ->
                val status = PrayerStatus.fromId(state.data[state.todayKey]?.get(prayer.id))
                val prayed = status == PrayerStatus.JAMAA || status == PrayerStatus.ALONE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundMedallion(prayerKind(prayer), size = 30.dp)
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        prayer.arabicName,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.ExtraBold,
                        color = SalawatiColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (status != PrayerStatus.NONE) {
                        Text(
                            status.cardLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.Gold
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                    }
                    Text(
                        PrayerTimes.formatTime(times.timeOf(prayer)),
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = if (prayer == next.prayer && !next.isTomorrow) {
                            SalawatiColors.Gold
                        } else SalawatiColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    CheckCircle3D(checked = prayed, size = 30.dp) { onTogglePrayer(prayer) }
                }
            }
        }

    }
}

@Composable
private fun QuickStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, lineHeight = 20.sp, maxLines = 1, fontWeight = FontWeight.Black, color = Color.White)
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SalawatiColors.TextSecondary)
    }
}

/* ------------------------------ Prayer tab ------------------------------ */

@Composable
fun PrayerTabScreen(
    state: UiState,
    onTogglePrayer: (Prayer) -> Unit,
    onPrayerTap: (Prayer) -> Unit,
    onToggleSunnah: (SunnahPrayer) -> Unit,
    onSetLocation: (Double, Double, String) -> Unit,
    onOpenTracker: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val times = remember(state.todayKey, state.settings) {
        PrayerTimes.forDate(state.todayKey, state.settings)
    }
    val next = remember(times, now / 1000) {
        PrayerTimes.next(
            times,
            PrayerTimes.forDate(DateUtils.addDaysToKey(state.todayKey, 1), state.settings),
            PrayerTimes.forDate(DateUtils.addDaysToKey(state.todayKey, -1), state.settings),
            now
        )
    }
    val progress = remember(next, now) {
        val span = (next.atMillis - next.previousMillis).coerceAtLeast(1)
        ((now - next.previousMillis).toFloat() / span).coerceIn(0f, 1f)
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            updateLocationFromDevice(context, onSetLocation, onShowToast)
        } else {
            onShowToast("بدون إذن الموقع هنستخدم موقع مصر — العين السخنة")
        }
    }

    // One screen at 100%: compact header, next-prayer strip, the five
    // prayers + sunrise sharing the remaining height by weight, then a
    // compact tracker row. With enlarged font the page scrolls and the
    // prayer rows keep a comfortable fixed height instead of narrowing.
    // Fixed header (v4.30): «الصلاة» + date + settings gear stay at
    // the top while the prayers scroll under them.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "الصلاة",
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
                Text(
                    "${DateUtils.gregText(state.todayKey)} · ${DateUtils.hijriText(state.todayKey)}",
                    color = Color(0xFFD8C58A),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                    .clickable {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            updateLocationFromDevice(context, onSetLocation, onShowToast)
                        } else {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    "⌖ ${state.settings.locationName}",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.TextPrimary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))))
                    .border(1.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape)
                    .clickable { onOpenPrayerSettings() },
                contentAlignment = Alignment.Center
            ) {
                DrawnIcon(DrawnKind.GEAR, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberSessionScrollState("prayer-tab"))
        ) {
        Card3D(corner = 20.dp, contentPadding = 10.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "• الصلاة القادمة •",
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Text(
                        "${next.prayer.arabicName}  ${PrayerTimes.formatTimeWithSeconds(next.atMillis)}",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 23.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "⌛ ${PrayerTimes.formatCountdown(next.atMillis - now)}",
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    ProgressBar3D(progress = progress, modifier = Modifier.width(104.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))
        val daySunnah = state.sunnah[state.todayKey] ?: emptySet()
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Prayer.entries.forEach { prayer ->
                PrayerRow3D(
                    name = prayer.arabicName,
                    time = times.timeOf(prayer),
                    kind = prayerKind(prayer),
                    isNext = next.prayer == prayer && !next.isTomorrow,
                    status = PrayerStatus.fromId(state.data[state.todayKey]?.get(prayer.id)),
                    onCheck = { onTogglePrayer(prayer) },
                    onTap = { onPrayerTap(prayer) },
                    sunnahList = SunnahPrayer.forPrayer(prayer),
                    checkedSunnahIds = daySunnah,
                    onToggleSunnah = onToggleSunnah,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 78.dp)
                )
                if (prayer == Prayer.FAJR) {
                    PrayerRow3D(
                        name = "الشروق",
                        time = times.sunrise,
                        kind = DrawnKind.SUN,
                        isNext = false,
                        status = null,
                        onCheck = null,
                        onTap = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Card3D(onClick = onOpenTracker, corner = 18.dp, contentPadding = 9.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.CHART, size = 38.dp, iconSize = 27.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "سجل الأيام",
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary
                    )
                    Text(
                        "علّم على أيام سابقة، ودوس على اسم الصلاة لاختيار حالتها",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary,
                        maxLines = 1
                    )
                }
                ChevronIcon(pointsRight = false, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            "المواقيت بالهيئة المصرية العامة للمساحة، أو يدوياً من إعدادات الصلاة.",
            color = SalawatiColors.TextSecondary,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth()
        )
        }
    }
}

@Composable
private fun PrayerRow3D(
    name: String,
    time: Long,
    kind: DrawnKind,
    isNext: Boolean,
    status: PrayerStatus?,
    onCheck: (() -> Unit)?,
    onTap: () -> Unit,
    sunnahList: List<SunnahPrayer> = emptyList(),
    checkedSunnahIds: Set<String> = emptySet(),
    onToggleSunnah: ((SunnahPrayer) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card3D(
        modifier = modifier,
        glow = if (isNext) SalawatiColors.GoldDeep else SalawatiColors.GlowBlue,
        corner = 18.dp,
        contentPadding = 8.dp,
        // Tapping anywhere on the prayer card opens the status chooser;
        // the sunnah chips and check circle inside keep their own taps.
        onClick = if (status != null) onTap else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundMedallion(kind, size = 38.dp)
            Spacer(modifier = Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary,
                        maxLines = 1
                    )
                    if (isNext) {
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            "القادمة",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SalawatiColors.Gold,
                            maxLines = 1
                        )
                    } else if (status != null && status != PrayerStatus.NONE) {
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            status.cardLabel,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SalawatiColors.Gold,
                            maxLines = 1
                        )
                    }
                }
                if (sunnahList.isNotEmpty() && onToggleSunnah != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "السنّة:",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SalawatiColors.Gold,
                            maxLines = 1
                        )
                        sunnahList.forEach { sunnah ->
                            val label = when (sunnah) {
                                SunnahPrayer.DUHA -> "الضحى"
                                SunnahPrayer.WITR -> "الوتر"
                                SunnahPrayer.FAJR_SUNNAH -> "سنة الفجر"
                                else -> sunnah.label
                            }
                            CompactSunnahChip(
                                text = (if (checkedSunnahIds.contains(sunnah.id)) "✓ " else "") + label,
                                selected = checkedSunnahIds.contains(sunnah.id)
                            ) { onToggleSunnah(sunnah) }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.Black.copy(alpha = 0.36f))
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    PrayerTimes.formatTimeWithSeconds(time),
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = if (isNext) SalawatiColors.Gold else SalawatiColors.TextPrimary,
                    maxLines = 1
                )
            }
            if (onCheck != null && status != null) {
                Spacer(modifier = Modifier.width(8.dp))
                CheckCircle3D(
                    checked = status == PrayerStatus.JAMAA || status == PrayerStatus.ALONE,
                    size = 32.dp
                ) { onCheck() }
            } else {
                Spacer(modifier = Modifier.width(40.dp))
            }
        }
    }
}

@Composable
private fun CompactSunnahChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E3870), Color(0xFF0D1E42))
                    )
                }
            )
            .border(
                1.dp,
                if (selected) Color(0xFFFFE9A8) else Color(0xFF3D5A94),
                shape
            )
            .clickable { onClick() }
            .heightIn(min = 30.dp)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) Color(0xFF2A1E03) else SalawatiColors.TextPrimary,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun updateLocationFromDevice(
    context: Context,
    onSetLocation: (Double, Double, String) -> Unit,
    onShowToast: (String) -> Unit
) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: android.location.Location? = null
        for (provider in providers) {
            try {
                @Suppress("MissingPermission")
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null && (best == null || loc.time > best.time)) best = loc
            } catch (_: Throwable) {
            }
        }
        if (best != null) {
            onSetLocation(
                best.latitude,
                best.longitude,
                String.format(java.util.Locale.US, "موقعي الحالي (%.3f, %.3f)", best.latitude, best.longitude)
            )
            onShowToast("تم تحديث الموقع وحساب المواقيت عليه")
        } else {
            onShowToast("لسه مفيش موقع معروف للجهاز، جرّب تفتح خرائط جوجل لحظة وبعدين ارجع")
        }
    } catch (_: Throwable) {
        onShowToast("تعذّر قراءة موقع الجهاز")
    }
}

/* ------------------------------- Adhkar ------------------------------- */

private fun formatAdhkarTime(hhMm: String): String {
    val parts = hhMm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 6
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val suffix = if (h < 12) "ص" else "م"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return "%d:%02d %s".format(h12, m, suffix)
}

@Composable
fun AdhkarScreen(
    state: UiState,
    initialCategoryId: String?,
    onCompleteCategory: (String) -> Unit,
    onToggleFavoriteCategory: (String) -> Unit = {},
    onIncrementDhikr: (String) -> Unit,
    onDhikrCompleted: (String, String) -> Unit = { _, _ -> },
    onAdhkarProgress: (String, String, Int) -> Unit = { _, _, _ -> },
    onResetAdhkar: (String) -> Unit = {},
    onSetReminder: (Boolean) -> Unit,
    onSetReminderTimes: (String, String) -> Unit = { _, _ -> },
    onSetVibration: (Boolean, String) -> Unit = { _, _ -> },
    onBackFromReader: (() -> Unit)? = null
) {
    var selectedId by remember(initialCategoryId) { mutableStateOf(initialCategoryId) }
    var directReader by remember(initialCategoryId) { mutableStateOf(initialCategoryId != null) }
    var showAdhkarSettings by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    fun readerBack() {
        if (directReader && onBackFromReader != null) {
            onBackFromReader()
        } else {
            directReader = false
            selectedId = null
        }
    }
    BackHandler(enabled = selectedId != null) { readerBack() }
    BackHandler(enabled = selectedId == null && showAdhkarSettings) { showAdhkarSettings = false }
    BackHandler(enabled = selectedId == null && !showAdhkarSettings && showSearch) {
        showSearch = false
        searchQuery = ""
    }
    val favorites = state.settings.favoriteAdhkar
    val favCategory = remember(favorites) {
        AdhkarCategory(
            "favorites", "المفضلة", "أذكارك المحفوظة",
            AdhkarData.allItems().filter { favorites.contains(it.id) }
        )
    }
    val selected: AdhkarCategory? = when (selectedId) {
        null -> null
        "favorites" -> favCategory
        else -> AdhkarData.category(selectedId!!)
    }

    // Header stays pinned at the top; only the content below scrolls.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        if (selected == null && showAdhkarSettings) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1C3468), Color(0xFF0D1D40))))
                        .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .clickable { showAdhkarSettings = false },
                    contentAlignment = Alignment.Center
                ) {
                    ChevronIcon(pointsRight = true, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(11.dp))
                Column {
                    Text("إعدادات الأذكار", fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                    Text("التذكيرات الخاصة بصفحة الأذكار", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = SalawatiColors.TextSecondary)
                }
            }
            Spacer(modifier = Modifier.height(13.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberSessionScrollState("adhkar-settings"))
            ) {
                AdhkarReminderSettingsCard(
                    enabled = state.settings.adhkarReminderEnabled,
                    morningTime = state.settings.adhkarMorningTime,
                    eveningTime = state.settings.adhkarEveningTime,
                    onSetReminder = onSetReminder,
                    onSetReminderTimes = onSetReminderTimes
                )
                Spacer(modifier = Modifier.height(11.dp))
                AdhkarVibrationSettingsCard(
                    enabled = state.settings.adhkarVibrationEnabled,
                    strength = state.settings.adhkarVibrationStrength,
                    onSetVibration = onSetVibration
                )
            }
        } else if (selected == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ScreenHeader3D("الأذكار", "حصن المسلم — اختر تصنيفاً")
                }
                // Favorites heart beside the search icon (v4.17): the
                // favorites card left the grid and lives up here now.
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))))
                        .border(1.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape)
                        .clickable { directReader = false; selectedId = "favorites" },
                    contentAlignment = Alignment.Center
                ) {
                    DrawnIcon(DrawnKind.HEART, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(9.dp))
                // Search icon beside the settings gear (v4.13).
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))))
                        .border(1.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape)
                        .clickable { showSearch = !showSearch; if (!showSearch) searchQuery = "" },
                    contentAlignment = Alignment.Center
                ) {
                    DrawnIcon(DrawnKind.SEARCH, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(9.dp))
                // Far left in RTL (end of the row): adhkar page settings.
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))))
                        .border(1.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape)
                        .clickable { showAdhkarSettings = true },
                    contentAlignment = Alignment.Center
                ) {
                    DrawnIcon(DrawnKind.GEAR, modifier = Modifier.size(24.dp))
                }
            }
            if (showSearch) {
                AdhkarSearchResults(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    categories = AdhkarData.categories + favCategory,
                    onPick = { catId ->
                        showSearch = false
                        searchQuery = ""
                        directReader = false
                        selectedId = catId
                    },
                    modifier = Modifier.weight(1f)
                )
            } else Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberSessionScrollState("adhkar-categories"))
            ) {
                // v4.17: favoriting a category never moves its card;
                // the grid keeps its fixed order and the favorites
                // card is gone from the grid (heart icon up top).
                val pinnedCats = state.settings.favoriteCategories
                val cats = AdhkarData.categories
                cats.chunked(2).forEach { rowCats ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        rowCats.forEach { cat ->
                            val doneToday = state.adhkarDone[state.todayKey]?.contains(cat.id) == true
                            // Heart badge rides OUTSIDE the category card,
                            // on its physical bottom-left edge (where
                            // ALaa marked); tapping it favorites the
                            // category in place, without moving the card.
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 13.dp, bottom = 15.dp)
                            ) {
                            Card3D(
                                modifier = Modifier.fillMaxWidth(),
                                glow = if (pinnedCats.contains(cat.id)) {
                                    SalawatiColors.GoldDeep
                                } else {
                                    SalawatiColors.GlowBlue
                                },
                                corner = 18.dp,
                                contentPadding = 10.dp,
                                onClick = { directReader = false; selectedId = cat.id }
                            ) {
                              Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                              ) {
                                MedallionIcon(
                                    when (cat.id) {
                                        "morning" -> DrawnKind.SUN
                                        "evening", "sleep" -> DrawnKind.MOON
                                        "favorites" -> DrawnKind.HEART
                                        "after_prayer" -> DrawnKind.MOSQUE
                                        else -> DrawnKind.BOOK
                                    },
                                    size = 38.dp, iconSize = 26.dp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(cat.title, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary, textAlign = TextAlign.Center)
                                Text(cat.subtitle, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = SalawatiColors.TextSecondary, textAlign = TextAlign.Center)
                                Text(
                                    if (doneToday) "✓ أتممتها اليوم" else "${cat.items.size} ذكرًا",
                                    color = SalawatiColors.Gold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    textAlign = TextAlign.Center
                                )
                              }
                            }
                            Box(
                                modifier = Modifier
                                    .align(AbsoluteAlignment.BottomLeft)
                                    .offset(x = (-13).dp, y = 15.dp)
                                    .size(38.dp)
                                    .shadow(
                                        10.dp, CircleShape,
                                        ambientColor = SalawatiColors.GoldDeep,
                                        spotColor = SalawatiColors.GoldDeep
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color(0xFF2A4A8A),
                                                Color(0xFF12295C),
                                                Color(0xFF081A3E)
                                            )
                                        )
                                    )
                                    .border(
                                        1.5.dp,
                                        SalawatiColors.Gold.copy(alpha = 0.85f),
                                        CircleShape
                                    )
                                    .clickable { onToggleFavoriteCategory(cat.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (pinnedCats.contains(cat.id)) {
                                    DrawnIcon(DrawnKind.HEART, modifier = Modifier.size(23.dp))
                                } else {
                                    Text("♡", fontSize = 20.sp, color = SalawatiColors.Gold)
                                }
                            }
                            }
                        }
                        if (rowCats.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(9.dp))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1C3468), Color(0xFF0D1D40))))
                        .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(13.dp))
                        .clickable { readerBack() },
                    contentAlignment = Alignment.Center
                ) {
                    ChevronIcon(pointsRight = true, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(selected.title, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                    Text(
                        "دوس على الذكر للعدّ، وهيتنقل للي بعده لما يخلص",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (selected.id == "favorites") {
                val pinned = AdhkarData.categories.filter {
                    state.settings.favoriteCategories.contains(it.id)
                }
                if (pinned.isNotEmpty()) {
                    Text(
                        "تصنيفاتي المفضلة",
                        fontSize = 15.sp, lineHeight = 20.sp,
                        fontWeight = FontWeight.Black, color = SalawatiColors.Gold
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinned.forEach { cat ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF16336E).copy(alpha = 0.9f))
                                    .border(
                                        1.dp,
                                        SalawatiColors.Gold.copy(alpha = 0.7f),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { directReader = false; selectedId = cat.id }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    "❤ ${cat.title}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SalawatiColors.TextPrimary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            if (selected.items.isEmpty()) {
                Card3D {
                    Text(
                        if (selected.id == "favorites") {
                            "لسه مفيش أذكار مفضلة محفوظة هنا. القلب اللي على مربع كل تصنيف بره بيضيف التصنيف لمفضلتك من غير ما يتحرك من مكانه، وهتلاقيه هنا فوق."
                        } else {
                            "لسه مفيش أذكار في التصنيف ده."
                        },
                        color = SalawatiColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                }
            } else {
                AdhkarReader(
                    category = selected,
                    alreadyDone = state.adhkarDone[state.todayKey]?.contains(selected.id) == true,
                    savedProgress = state.adhkarProgress["${state.todayKey}|${selected.id}"]
                        ?: emptyMap(),
                    onProgress = { itemId, done -> onAdhkarProgress(selected.id, itemId, done) },
                    onReset = { onResetAdhkar(selected.id) },
                    onIncrementDhikr = onIncrementDhikr,
                    onDhikrCompleted = { itemId -> onDhikrCompleted(selected.id, itemId) },
                    onComplete = { onCompleteCategory(selected.id) },
                    vibrationEnabled = state.settings.adhkarVibrationEnabled,
                    vibrationStrength = state.settings.adhkarVibrationStrength,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AdhkarReminderSettingsCard(
    enabled: Boolean,
    morningTime: String,
    eveningTime: String,
    onSetReminder: (Boolean) -> Unit,
    onSetReminderTimes: (String, String) -> Unit
) {
    val context = LocalContext.current
    var showTimesDialog by remember { mutableStateOf(false) }
    var draftMorning by remember(morningTime) { mutableStateOf(morningTime) }
    var draftEvening by remember(eveningTime) { mutableStateOf(eveningTime) }

    Card3D {
        Box(modifier = Modifier.clickable {
            draftMorning = morningTime
            draftEvening = eveningTime
            showTimesDialog = true
        }) {
            ToggleRow3D(
                title = "تذكير أذكار الصباح والمساء",
                subtitle = "الصباح ${formatAdhkarTime(morningTime)} · المساء ${formatAdhkarTime(eveningTime)} — دوس لاختيار الوقت",
                checked = enabled,
                onCheckedChange = onSetReminder
            )
        }
    }

    if (showTimesDialog) {
        AlertDialog(
            onDismissRequest = { showTimesDialog = false },
            containerColor = Color(0xFF10244D),
            title = {
                Text(
                    "أوقات تذكير الأذكار",
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "وقت أذكار الصباح" to draftMorning,
                        "وقت أذكار المساء" to draftEvening
                    ).forEach { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable {
                                    val parts = value.split(":")
                                    val h = parts.getOrNull(0)?.toIntOrNull() ?: 6
                                    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(
                                        context,
                                        { _, pickedHour, pickedMinute ->
                                            val picked = "%02d:%02d".format(pickedHour, pickedMinute)
                                            if (label.contains("الصباح")) {
                                                draftMorning = picked
                                            } else {
                                                draftEvening = picked
                                            }
                                        },
                                        h, m, false
                                    ).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontWeight = FontWeight.ExtraBold, color = SalawatiColors.TextPrimary)
                            Text(
                                formatAdhkarTime(value),
                                fontWeight = FontWeight.Black,
                                color = SalawatiColors.Gold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetReminderTimes(draftMorning, draftEvening)
                    showTimesDialog = false
                }) {
                    Text("حفظ", fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimesDialog = false }) {
                    Text("إلغاء", fontWeight = FontWeight.Bold, color = SalawatiColors.TextSecondary)
                }
            }
        )
    }
}


@Composable
private fun AdhkarVibrationSettingsCard(
    enabled: Boolean,
    strength: String,
    onSetVibration: (Boolean, String) -> Unit
) {
    val context = LocalContext.current
    Card3D {
        ToggleRow3D(
            title = "اهتزاز عند إتمام الذكر",
            subtitle = "يهتز الهاتف لما تخلّص ذكر، واهتزاز أطول عند إتمام التصنيف كله",
            checked = enabled,
            onCheckedChange = { onSetVibration(it, strength) }
        )
        Spacer(modifier = Modifier.height(9.dp))
        Text(
            "قوة الاهتزاز",
            fontSize = 13.sp, lineHeight = 17.sp,
            fontWeight = FontWeight.ExtraBold, color = SalawatiColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("light" to "خفيف", "medium" to "متوسط", "normal" to "عادي")
                .forEach { (id, label) ->
                    Chip3D(text = label, selected = strength == id) {
                        onSetVibration(enabled, id)
                        // Preview the chosen strength right away.
                        vibrateDhikrDone(context, id)
                    }
                }
        }
    }
}

/** Arabic-insensitive matching: strips diacritics and unifies letter forms. */
private fun normalizeArabic(s: String): String =
    s.replace(Regex("[\u064B-\u0652\u0670\u0640]"), "")
        .replace('إ', 'ا').replace('أ', 'ا').replace('آ', 'ا')
        .replace('ة', 'ه').replace('ى', 'ي')
        .replace('ؤ', 'و').replace('ئ', 'ي')
        .trim()

@Composable
private fun AdhkarSearchResults(
    query: String,
    onQueryChange: (String) -> Unit,
    categories: List<AdhkarCategory>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    val q = normalizeArabic(query)
    // v4.14: search by the dhikr/category NAME only (e.g. «أذكار الصباح»),
    // never by the texts or notes inside a category, per ALaa's request.
    val results = remember(q, categories) {
        if (q.isBlank()) emptyList()
        else categories.filter { cat -> normalizeArabic(cat.title).contains(q) }
    }
    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = {
                Text("ابحث باسم الذكر…", color = SalawatiColors.TextSecondary, fontWeight = FontWeight.Bold)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = SalawatiColors.TextPrimary,
                unfocusedTextColor = SalawatiColors.TextPrimary,
                focusedBorderColor = SalawatiColors.Gold,
                unfocusedBorderColor = SalawatiColors.Gold.copy(alpha = 0.45f),
                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                cursorColor = SalawatiColors.Gold
            )
        )
        Spacer(modifier = Modifier.height(11.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberSessionScrollState("adhkar-search"))
        ) {
            when {
                q.isBlank() -> Text(
                    "اكتب اسم الذكر اللي بتدور عليه، زي «أذكار الصباح» أو «النوم» أو «الاستخارة».",
                    color = SalawatiColors.TextSecondary,
                    fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 21.sp
                )
                results.isEmpty() -> Text(
                    "مفيش اسم ذكر مطابق لـ«$query». جرّب اسم تاني.",
                    color = SalawatiColors.TextSecondary,
                    fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 21.sp
                )
                else -> {
                    Text(
                        "لقينا ${results.size} نتيجة",
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.Black, fontSize = 13.sp, lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(9.dp))
                    results.forEach { cat ->
                        Card3D(
                            modifier = Modifier.fillMaxWidth(),
                            corner = 18.dp,
                            contentPadding = 13.dp,
                            onClick = { onPick(cat.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    cat.title,
                                    color = SalawatiColors.TextPrimary,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp, lineHeight = 25.sp
                                )
                                Text(
                                    "${cat.items.size} ذكرًا",
                                    fontSize = 11.sp, lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.Gold
                                )
                            }
                            if (cat.subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    cat.subtitle,
                                    color = SalawatiColors.TextSecondary.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp, lineHeight = 19.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(9.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AdhkarReader(
    category: AdhkarCategory,
    alreadyDone: Boolean,
    savedProgress: Map<String, Int> = emptyMap(),
    onProgress: (String, Int) -> Unit = { _, _ -> },
    onReset: () -> Unit = {},
    onIncrementDhikr: (String) -> Unit,
    onDhikrCompleted: (String) -> Unit = {},
    onComplete: () -> Unit,
    vibrationEnabled: Boolean = true,
    vibrationStrength: String = "normal",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Counters restore from today's saved progress: leaving the reader
    // or the app and coming back keeps every count where it stopped.
    // A category finished before this persistence existed (alreadyDone
    // with no saved progress) still opens fully completed.
    val remaining = remember(category.id) {
        mutableStateMapOf<String, Int>().apply {
            category.items.forEach { item ->
                val savedDone = savedProgress[item.id]
                put(
                    item.id,
                    when {
                        savedDone != null -> (item.repeat - savedDone).coerceIn(0, item.repeat)
                        alreadyDone -> 0
                        else -> item.repeat
                    }
                )
            }
        }
    }
    var completed by remember(category.id) { mutableStateOf(alreadyDone) }
    var showCompletionDialog by remember(category.id) { mutableStateOf(false) }
    var showResetConfirm by remember(category.id) { mutableStateOf(false) }
    val readerScroll = rememberSessionScrollState("adhkar-reader-${category.id}")
    val readerScope = rememberCoroutineScope()
    // Progress counts each dhikr card as ONE, however many repetitions it
    // has: a 100x dhikr finished adds 1, so progress is items done / items.
    val total = category.items.size.coerceAtLeast(1)
    val doneCount = category.items.count { (remaining[it.id] ?: it.repeat) <= 0 }

    // Same reset as the completion dialog's «تصفير الأذكار»: clears
    // today's saved progress for this category (adhkarProgress +
    // adhkarDone, so the home card reopens) without touching XP.
    fun resetAll() {
        onReset()
        category.items.forEach { remaining[it.id] = it.repeat }
        completed = false
        showCompletionDialog = false
        showResetConfirm = false
        readerScope.launch { readerScroll.animateScrollTo(0) }
    }
    val anyProgress = completed ||
        category.items.any { (remaining[it.id] ?: it.repeat) < it.repeat }

    Column(modifier = modifier) {
        // Pinned, compact progress card; the dhikr cards scroll under it.
        Card3D(contentPadding = 11.dp, corner = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("تقدمك", fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Black, color = SalawatiColors.TextPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "$doneCount من $total",
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = SalawatiColors.Gold,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.weight(1f))
                // «تصفير الذكر» pinned at the physical top-left of every
                // adhkar reader (end of the RTL row, never mirrors).
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (anyProgress) SalawatiColors.Gold.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.05f)
                        )
                        .border(
                            1.dp,
                            if (anyProgress) SalawatiColors.Gold.copy(alpha = 0.8f)
                            else SalawatiColors.Gold.copy(alpha = 0.3f),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable(enabled = anyProgress) { showResetConfirm = true }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "↺ تصفير الذكر",
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.Black,
                        color = if (anyProgress) SalawatiColors.Gold
                        else SalawatiColors.TextSecondary.copy(alpha = 0.6f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            ProgressBar3D(progress = doneCount.toFloat() / total)
            if (completed) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "✓ أتممت ${category.title} اليوم، بارك الله فيك",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = SalawatiColors.Gold,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(readerScroll)
                .padding(horizontal = 5.dp)
        ) {
            category.items.forEach { item ->
                val left = remaining[item.id] ?: item.repeat
                val doneReps = (item.repeat - left).coerceAtLeast(0)
                val finished = left <= 0
                // Wide card in the spirit of the reference: category chip,
                // dhikr text filling the card width, virtue note, then a
                // big count circle beside a progress bar with done/left.
                // No heart inside the reader: the heart lives outside,
                // on the category card in the adhkar page.
                Box(modifier = Modifier.padding(bottom = 14.dp)) {
                    Card3D(
                        glow = if (finished) Color(0xFF0E7A4D) else SalawatiColors.GlowBlue,
                        corner = 22.dp,
                        contentPadding = 15.dp,
                        onClick = {
                            if (left > 0) {
                                remaining[item.id] = left - 1
                                onProgress(item.id, item.repeat - (left - 1))
                                item.formulaId?.let { onIncrementDhikr(it) }
                                val itemDone = left - 1 == 0
                                val categoryDone = category.items.all {
                                    (remaining[it.id] ?: it.repeat) <= 0
                                }
                                if (itemDone) {
                                    if (vibrationEnabled) {
                                        vibrateDhikrDone(
                                            context, vibrationStrength,
                                            categoryDone = categoryDone
                                        )
                                    }
                                    onDhikrCompleted(item.id)
                                } else {
                                    vibrate(context, 18)
                                }
                                if (categoryDone) {
                                    completed = true
                                    showCompletionDialog = true
                                    onComplete()
                                }
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                category.title,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SalawatiColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            item.text,
                            modifier = Modifier.fillMaxWidth(),
                            color = if (finished) SalawatiColors.TextSecondary else SalawatiColors.TextPrimary,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        if (item.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                item.note,
                                modifier = Modifier.fillMaxWidth(),
                                color = SalawatiColors.TextSecondary.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(13.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Big count circle: repetitions done + «عدّ»,
                            // turning into a glowing green check at the end.
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .shadow(
                                        if (finished) 18.dp else 8.dp,
                                        CircleShape,
                                        ambientColor = if (finished) Color(0xFF19D98A) else SalawatiColors.GoldDeep,
                                        spotColor = if (finished) Color(0xFF19D98A) else SalawatiColors.GoldDeep
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        if (finished) {
                                            Brush.radialGradient(
                                                listOf(Color(0xFF2BE8A0), Color(0xFF0E9E66), Color(0xFF067A4B))
                                            )
                                        } else {
                                            Brush.radialGradient(
                                                listOf(Color(0xFF8A7A4A), Color(0xFF5E5232), Color(0xFF3A331F))
                                            )
                                        }
                                    )
                                    .border(
                                        1.5.dp,
                                        if (finished) Color(0xFF8FF5C6) else SalawatiColors.Gold.copy(alpha = 0.65f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (finished) {
                                    Text(
                                        "✓",
                                        fontSize = 36.sp,
                                        lineHeight = 40.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "$doneReps",
                                            fontSize = 24.sp,
                                            lineHeight = 27.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFFFFE9A8)
                                        )
                                        Text(
                                            "عدّ",
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFFFE9A8).copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                // Per-dhikr progress bar: green when complete.
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(11.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(
                                                if (item.repeat > 0) {
                                                    doneReps.toFloat() / item.repeat
                                                } else 1f
                                            )
                                            .height(11.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (finished) {
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFF0E9E66), Color(0xFF2BE8A0))
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(SalawatiColors.GlowBlue, SalawatiColors.Gold)
                                                    )
                                                }
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "من ${item.repeat}",
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SalawatiColors.TextSecondary
                                    )
                                    Text(
                                        if (finished) "✨ اكتمل ✓" else "تم $doneReps · المتبقي $left",
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (finished) Color(0xFF2BE8A0) else SalawatiColors.TextSecondary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = Color(0xFF0B1E47),
            title = {
                Text(
                    "تصفير ${category.title}؟",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
            },
            text = {
                Text(
                    "هيتصفّر تقدّمك في التصنيف ده النهاردة وتبدأ من الأول. " +
                        "نقاط XP اللي خدتها مش هتتمسح.",
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)
                            )
                        )
                        .clickable { resetAll() }
                        .padding(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text(
                        "تصفير",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF2A1E03)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(
                        "إلغاء",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
            }
        )
    }

    if (showCompletionDialog) {
        AlertDialog(
            onDismissRequest = { showCompletionDialog = false },
            containerColor = Color(0xFF0B1E47),
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .shadow(16.dp, CircleShape, ambientColor = SalawatiColors.GoldDeep, spotColor = SalawatiColors.GoldDeep)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF3A331F), Color(0xFF1A2440))
                                )
                            )
                            .border(1.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🌿", fontSize = 34.sp)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "ما شاء الله!",
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "أتممتَ ${category.title}",
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold,
                        textAlign = TextAlign.Center
                    )
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        "تقبّل الله منك وجعلك من الذاكرين الذاكرات",
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFFEEB0), SalawatiColors.Gold, SalawatiColors.GoldDeep)
                            )
                        )
                        .clickable { resetAll() }
                        .padding(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text(
                        "تصفير الأذكار",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF2A1E03)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompletionDialog = false }) {
                    Text(
                        "إغلاق",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
            }
        )
    }
}

/* ------------------------------- Tasbeeh ------------------------------- */

/** Tasbih shapes (v4.34): the six from the user's picture, old ones removed. */
private enum class TasbihStyle(val id: String, val label: String) {
    HILAL("hilal", "هلال المسبحة"),
    WOOD_FRAME("wood_frame", "مسبحة خشبية"),
    CLASSIC("classic", "مسبحة كلاسيكية"),
    COUNTER("counter", "عداد دائري"),
    LUXURY("luxury", "تصميم فاخر"),
    GLASS("glass", "مسبحة زجاجية");

    companion object {
        fun fromId(id: String): TasbihStyle = when (id) {
            // Old saved choices land on the nearest new shape.
            "golden" -> LUXURY
            "beads" -> HILAL
            "crescent" -> HILAL
            "octagon" -> LUXURY
            "wave" -> GLASS
            "calm" -> COUNTER
            else -> entries.firstOrNull { it.id == id } ?: HILAL
        }
    }
}

private fun tasbihBg(style: TasbihStyle): List<Color> = when (style) {
    TasbihStyle.HILAL -> listOf(Color(0xFF123A7A), Color(0xFF061A3E))
    TasbihStyle.WOOD_FRAME -> listOf(Color(0xFF2E1C0E), Color(0xFF140B04))
    TasbihStyle.CLASSIC -> listOf(Color(0xFF33241A), Color(0xFF180F08))
    TasbihStyle.COUNTER -> listOf(Color(0xFF1A3A75), Color(0xFF0A1836))
    TasbihStyle.LUXURY -> listOf(Color(0xFF0E3D2E), Color(0xFF04231A))
    TasbihStyle.GLASS -> listOf(Color(0xFF1B2A6E), Color(0xFF080E33))
}

private fun tasbihAccent(style: TasbihStyle, done: Boolean): Color = when {
    done -> Color(0xFF3ED598)
    style == TasbihStyle.HILAL -> Color(0xFF7FD0FF)
    style == TasbihStyle.WOOD_FRAME -> Color(0xFFE8B86B)
    style == TasbihStyle.CLASSIC -> Color(0xFFD9C7A8)
    style == TasbihStyle.COUNTER -> SalawatiColors.Gold
    style == TasbihStyle.LUXURY -> Color(0xFFF0D080)
    else -> Color(0xFFBFE9FF)
}

/**
 * One of the six picture shapes drawn on a square canvas (v4.34):
 * bead rings with tassels, an Islamic frame, a counter ring with
 * +/-, a golden octagon with a dome, and a glass ball on a stand.
 * [accentOverride] recolours the shape in challenge mode; green
 * always wins when done.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTasbihStyle(
    style: TasbihStyle,
    fraction: Float,
    done: Boolean,
    accentOverride: Color? = null
) {
    val accent = when {
        done -> Color(0xFF3ED598)
        accentOverride != null -> accentOverride
        else -> tasbihAccent(style, false)
    }
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val gold = Color(0xFFD9A93F)
    val goldLight = Color(0xFFFFEEB0)

    fun ring(radius: Float, color: Color, width: Float) {
        drawCircle(color = color, radius = radius, center = c, style = Stroke(width = width))
    }
    fun progressArc(radius: Float, width: Float) {
        drawArc(
            color = Color.White.copy(alpha = 0.10f),
            startAngle = -90f, sweepAngle = 360f, useCenter = false,
            topLeft = Offset(c.x - radius, c.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = width, cap = StrokeCap.Round)
        )
        if (fraction > 0f) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(accent.copy(alpha = 0.55f), accent, accent.copy(alpha = 0.55f))
                ),
                startAngle = -90f, sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(c.x - radius, c.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = width, cap = StrokeCap.Round)
            )
        }
    }
    // A ring of round 3D beads; lit beads follow the progress.
    fun beadRing(
        radiusF: Float, beadF: Float, count: Int,
        litColor: Color, dimColor: Color, wood: Boolean = false
    ) {
        val lit = (fraction.coerceIn(0f, 1f) * count).toInt().coerceIn(0, count)
        for (i in 0 until count) {
            val a = -PI / 2 + 2 * PI * i / count
            val p = Offset(
                c.x + (r * radiusF * cos(a)).toFloat(),
                c.y + (r * radiusF * sin(a)).toFloat()
            )
            val base = if (done || i < lit) litColor else dimColor
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f), base,
                        base.copy(alpha = 0.55f)
                    ),
                    center = Offset(p.x - r * beadF * 0.35f, p.y - r * beadF * 0.35f),
                    radius = r * beadF * 1.6f
                ),
                radius = r * beadF, center = p
            )
            if (wood) {
                drawArc(
                    color = Color(0xFF5C3B1E).copy(alpha = 0.55f),
                    startAngle = 20f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(p.x - r * beadF * 0.7f, p.y - r * beadF * 0.7f),
                    size = Size(r * beadF * 1.4f, r * beadF * 1.4f),
                    style = Stroke(width = r * 0.008f)
                )
            }
        }
    }
    // Hanging tassel under the ring, like the picture's misbahas.
    fun tassel(color: Color, capColor: Color) {
        val topY = c.y + r * 0.90f
        drawCircle(color = capColor, radius = r * 0.045f, center = Offset(c.x, topY))
        for (i in -3..3) {
            val x = c.x + i * r * 0.022f
            drawLine(
                color = color.copy(alpha = 0.9f),
                start = Offset(x, topY + r * 0.03f),
                end = Offset(c.x + i * r * 0.040f, topY + r * 0.16f),
                strokeWidth = r * 0.014f, cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = capColor, radius = r * 0.028f,
            center = Offset(c.x, topY + r * 0.175f)
        )
    }
    fun octagon(radius: Float, color: Color, width: Float) {
        val path = Path()
        for (i in 0 until 8) {
            val a = PI / 8 + 2 * PI * i / 8
            val x = c.x + (radius * cos(a)).toFloat()
            val y = c.y + (radius * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color, style = Stroke(width = width))
    }

    when (style) {
        TasbihStyle.HILAL -> {
            // Blue beads, golden crescent on top, golden tassel.
            beadRing(0.86f, 0.058f, 33, accent, Color(0xFF2E6BD8))
            ring(r * 0.72f, gold.copy(alpha = 0.55f), r * 0.014f)
            val moonC = Offset(c.x, c.y - r * 0.86f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(goldLight, gold, Color(0xFF8A6414)),
                    center = Offset(moonC.x - r * 0.05f, moonC.y - r * 0.05f),
                    radius = r * 0.24f
                ),
                radius = r * 0.145f, center = moonC
            )
            drawCircle(
                color = tasbihBg(style)[0], radius = r * 0.125f,
                center = Offset(moonC.x + r * 0.075f, moonC.y - r * 0.035f)
            )
            drawCircle(
                color = goldLight, radius = r * 0.030f,
                center = Offset(moonC.x + r * 0.13f, moonC.y - r * 0.10f)
            )
            tassel(gold, goldLight)
        }
        TasbihStyle.WOOD_FRAME -> {
            // Golden Islamic frame around wooden beads.
            octagon(r * 0.99f, gold, r * 0.035f)
            octagon(r * 0.925f, gold.copy(alpha = 0.55f), r * 0.016f)
            for (i in 0 until 8) {
                val a = PI / 8 + 2 * PI * i / 8
                drawCircle(
                    color = goldLight, radius = r * 0.026f,
                    center = Offset(
                        c.x + (r * 0.99f * cos(a)).toFloat(),
                        c.y + (r * 0.99f * sin(a)).toFloat()
                    )
                )
            }
            beadRing(0.80f, 0.060f, 30, accent, Color(0xFF8A5A30), wood = true)
            ring(r * 0.66f, gold.copy(alpha = 0.45f), r * 0.013f)
            tassel(Color(0xFFC98A4B), gold)
        }
        TasbihStyle.CLASSIC -> {
            // Wooden beads with a silver tassel, no frame.
            ring(r * 0.97f, Color(0xFFC9D2E4).copy(alpha = 0.35f), r * 0.012f)
            beadRing(0.86f, 0.062f, 33, accent, Color(0xFF9A6B3F), wood = true)
            ring(r * 0.71f, Color(0xFFC9D2E4).copy(alpha = 0.45f), r * 0.013f)
            tassel(Color(0xFFD8DEEA), Color(0xFFF4F6FB))
        }
        TasbihStyle.COUNTER -> {
            // Golden counter ring with + and - like the picture.
            ring(r * 0.98f, gold.copy(alpha = 0.5f), r * 0.02f)
            progressArc(r * 0.88f, r * 0.055f)
            ring(r * 0.74f, accent.copy(alpha = 0.4f), r * 0.014f)
            val plus = Offset(c.x + r * 0.88f, c.y)
            val minus = Offset(c.x - r * 0.88f, c.y)
            for (p in listOf(plus, minus)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(goldLight, gold, Color(0xFF8A6414)),
                        center = Offset(p.x - r * 0.03f, p.y - r * 0.03f),
                        radius = r * 0.16f
                    ),
                    radius = r * 0.105f, center = p
                )
            }
            drawLine(
                Color(0xFF2A1E03),
                Offset(plus.x - r * 0.05f, plus.y), Offset(plus.x + r * 0.05f, plus.y),
                strokeWidth = r * 0.028f, cap = StrokeCap.Round
            )
            drawLine(
                Color(0xFF2A1E03),
                Offset(plus.x, plus.y - r * 0.05f), Offset(plus.x, plus.y + r * 0.05f),
                strokeWidth = r * 0.028f, cap = StrokeCap.Round
            )
            drawLine(
                Color(0xFF2A1E03),
                Offset(minus.x - r * 0.05f, minus.y), Offset(minus.x + r * 0.05f, minus.y),
                strokeWidth = r * 0.028f, cap = StrokeCap.Round
            )
        }
        TasbihStyle.LUXURY -> {
            // Golden octagon, dome on top, bead ring inside.
            octagon(r * 0.99f, gold, r * 0.04f)
            octagon(r * 0.90f, gold.copy(alpha = 0.5f), r * 0.016f)
            for (i in 0 until 8) {
                val a = PI / 8 + 2 * PI * i / 8
                drawCircle(
                    color = accent, radius = r * 0.030f,
                    center = Offset(
                        c.x + (r * 0.945f * cos(a)).toFloat(),
                        c.y + (r * 0.945f * sin(a)).toFloat()
                    )
                )
            }
            // Dome with finial at the top of the frame.
            val domeC = Offset(c.x, c.y - r * 0.90f)
            drawArc(
                brush = Brush.verticalGradient(
                    listOf(goldLight, gold, Color(0xFF8A6414)),
                    startY = domeC.y - r * 0.16f, endY = domeC.y + r * 0.08f
                ),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(domeC.x - r * 0.17f, domeC.y - r * 0.13f),
                size = Size(r * 0.34f, r * 0.26f)
            )
            drawLine(
                gold, Offset(c.x, domeC.y - r * 0.13f),
                Offset(c.x, domeC.y - r * 0.20f),
                strokeWidth = r * 0.018f, cap = StrokeCap.Round
            )
            drawCircle(color = goldLight, radius = r * 0.032f,
                center = Offset(c.x, domeC.y - r * 0.225f))
            beadRing(0.76f, 0.050f, 30, accent, Color(0xFF2E8A6B))
            ring(r * 0.63f, gold.copy(alpha = 0.45f), r * 0.013f)
        }
        TasbihStyle.GLASS -> {
            // Glass ball with golden beads inside, on a golden stand.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f),
                        Color(0xFF7FD0FF).copy(alpha = 0.14f),
                        Color(0xFF2E6BD8).copy(alpha = 0.28f)
                    ),
                    center = Offset(c.x - r * 0.35f, c.y - r * 0.40f),
                    radius = r * 1.25f
                ),
                radius = r * 0.92f, center = c
            )
            beadRing(0.80f, 0.048f, 30, accent, gold.copy(alpha = 0.75f))
            ring(r * 0.92f, Color.White.copy(alpha = 0.55f), r * 0.018f)
            ring(r * 0.66f, accent.copy(alpha = 0.4f), r * 0.013f)
            // Glass shine.
            drawArc(
                color = Color.White.copy(alpha = 0.75f),
                startAngle = 195f, sweepAngle = 75f, useCenter = false,
                topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.78f),
                size = Size(r * 1.56f, r * 1.56f),
                style = Stroke(width = r * 0.045f, cap = StrokeCap.Round)
            )
            // Golden stand under the ball.
            val standY = c.y + r * 0.88f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(goldLight, gold, Color(0xFF8A6414)),
                    startY = standY, endY = standY + r * 0.16f
                ),
                topLeft = Offset(c.x - r * 0.34f, standY),
                size = Size(r * 0.68f, r * 0.10f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                    r * 0.05f, r * 0.05f
                )
            )
            drawRoundRect(
                color = Color(0xFF8A6414),
                topLeft = Offset(c.x - r * 0.44f, standY + r * 0.10f),
                size = Size(r * 0.88f, r * 0.07f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                    r * 0.035f, r * 0.035f
                )
            )
        }
    }
}


// Challenge colours (v4.28 first challenge violet; v4.29 one palette
// per challenge in the series): the challenge tile and, while it is
// selected, the counting circle share the current challenge's colour.
private data class ChallengePalette(
    val accent: Color,
    val tile: List<Color>,
    val shadow: Color,
    val badgeText: Color,
    val softText: Color
)

private fun paletteForChallenge(challengeId: String): ChallengePalette =
    when (challengeId) {
        // تحدي الصلاة على النبي ﷺ — وردي/عنابي
        "salawat_4000" -> ChallengePalette(
            accent = Color(0xFFFDA4AF),
            tile = listOf(Color(0xFF9F1239), Color(0xFF4C0519)),
            shadow = Color(0xFFE11D48),
            badgeText = Color(0xFF4C0519),
            softText = Color(0xFFFFE4E6)
        )
        // تحدي التوحيد — زمردي
        "tawhid_4000" -> ChallengePalette(
            accent = Color(0xFF6EE7B7),
            tile = listOf(Color(0xFF047857), Color(0xFF022C22)),
            shadow = Color(0xFF059669),
            badgeText = Color(0xFF022C22),
            softText = Color(0xFFD1FAE5)
        )
        // تحدي الحمد والشكر — ذهبي برتقالي
        "hamd_4000" -> ChallengePalette(
            accent = Color(0xFFFCD34D),
            tile = listOf(Color(0xFFD97706), Color(0xFF451A03)),
            shadow = Color(0xFFF59E0B),
            badgeText = Color(0xFF451A03),
            softText = Color(0xFFFEF3C7)
        )
        // تحدي الاستغفار — سماوي
        "istighfar_4000" -> ChallengePalette(
            accent = Color(0xFF7DD3FC),
            tile = listOf(Color(0xFF0369A1), Color(0xFF082F49)),
            shadow = Color(0xFF0284C7),
            badgeText = Color(0xFF082F49),
            softText = Color(0xFFE0F2FE)
        )
        // تحدي الباقيات الصالحات — فيروزي
        "baqiyat_4000" -> ChallengePalette(
            accent = Color(0xFF5EEAD4),
            tile = listOf(Color(0xFF0F766E), Color(0xFF042F2E)),
            shadow = Color(0xFF14B8A6),
            badgeText = Color(0xFF042F2E),
            softText = Color(0xFFCCFBF1)
        )
        // التحدي اليومي (v4.30) — أزرق ملكي، مختلف عن ألوان
        // تحديات الثلاثة أيام
        "daily" -> ChallengePalette(
            accent = Color(0xFF93C5FD),
            tile = listOf(Color(0xFF1D4ED8), Color(0xFF172554)),
            shadow = Color(0xFF2563EB),
            badgeText = Color(0xFF172554),
            softText = Color(0xFFDBEAFE)
        )
        // تحدي الأذكار الأربعة — بنفسجي (الأول، كما في v4.28)
        else -> ChallengePalette(
            accent = Color(0xFFF0ABFC),
            tile = listOf(Color(0xFF6D28D9), Color(0xFF3B0764)),
            shadow = Color(0xFF7C3AED),
            badgeText = Color(0xFF3B0764),
            softText = Color(0xFFE9D5FF)
        )
    }

@Composable
private fun TasbihCircle(
    style: TasbihStyle,
    fraction: Float,
    done: Boolean,
    label: String,
    count: Int,
    goal: Int,
    onTap: () -> Unit,
    challengeMode: Boolean = false,
    subtitle: String? = null,
    challengeAccent: Color = Color(0xFFF0ABFC),
    challengeTileColors: List<Color> =
        listOf(Color(0xFF6D28D9), Color(0xFF3B0764))
) {
    val accent = when {
        done -> Color(0xFF3ED598)
        challengeMode -> challengeAccent
        else -> tasbihAccent(style, done)
    }
    Box(
        modifier = Modifier
            .size(228.dp)
            .shadow(
                20.dp, CircleShape,
                ambientColor = accent.copy(alpha = 0.55f),
                spotColor = accent.copy(alpha = 0.65f)
            )
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    if (challengeMode) challengeTileColors else tasbihBg(style)
                )
            )
            .border(2.5.dp, accent.copy(alpha = 0.8f), CircleShape)
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(216.dp)) {
            // The chosen shape stays visible in challenge mode too,
            // recoloured with the challenge colour (green when done).
            drawTasbihStyle(
                style, fraction, done,
                accentOverride = if (challengeMode) challengeAccent else null
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 34.dp)
        ) {
            Text(
                label,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SalawatiColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "$count",
                fontSize = 56.sp,
                lineHeight = 60.sp,
                fontWeight = FontWeight.Black,
                color = accent
            )
            Text(
                subtitle ?: if (done) "✓ تم ورد اليوم — اضغط للزيادة"
                else "هدف اليوم $goal — اضغط للعدّ",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = SalawatiColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Small live preview of a style for the settings picker. */
@Composable
private fun TasbihStylePreview(style: TasbihStyle, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = if (selected) 0.10f else 0.04f))
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) SalawatiColors.Gold else Color(0xFF3D5A94),
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(tasbihBg(style)))
                .border(1.5.dp, tasbihAccent(style, false).copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(70.dp)) {
                drawTasbihStyle(style, 0.65f, false)
            }
            Text(
                "33",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = tasbihAccent(style, false)
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            style.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) SalawatiColors.Gold else SalawatiColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        if (selected) {
            Text(
                "✓ المختار",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3ED598)
            )
        }
    }
}

@Composable
private fun TasbihSettingsDialog(
    style: TasbihStyle,
    vibrationEnabled: Boolean,
    dailyLevel: String,
    onSelectStyle: (TasbihStyle) -> Unit,
    onSetVibration: (Boolean) -> Unit,
    onSetDailyLevel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF10244D),
        title = {
            Text(
                "إعدادات المسبحة",
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "شكل المسبحة",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.Gold
                )
                TasbihStyle.entries.chunked(3).forEach { rowStyles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowStyles.forEach { s ->
                            Box(modifier = Modifier.weight(1f)) {
                                TasbihStylePreview(
                                    style = s,
                                    selected = s == style,
                                    onClick = { onSelectStyle(s) }
                                )
                            }
                        }
                        repeat(3 - rowStyles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Text(
                    "مستوى التحدي اليومي",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = SalawatiColors.Gold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip3D(
                        text = "سهل — ٣٠٠ نقطة",
                        selected = dailyLevel != TasbihDailyChallenge.LEVEL_MEDIUM
                    ) { onSetDailyLevel(TasbihDailyChallenge.LEVEL_EASY) }
                    Chip3D(
                        text = "متوسط — ١٠٠٠ نقطة",
                        selected = dailyLevel == TasbihDailyChallenge.LEVEL_MEDIUM
                    ) { onSetDailyLevel(TasbihDailyChallenge.LEVEL_MEDIUM) }
                }
                Text(
                    "التحدي اليومي يتجدد كل يوم الساعة ١٢ صباحاً، " +
                        "وتغيير المستوى في نفس اليوم لا يمنح النقاط مرتين.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SalawatiColors.TextSecondary
                )
                ToggleRow3D(
                    title = "اهتزاز العدّ",
                    subtitle = "اهتزاز خفيف مع كل عدّة، وأطول عند إتمام الورد",
                    checked = vibrationEnabled,
                    onCheckedChange = onSetVibration
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "تمام",
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.Gold
                )
            }
        }
    )
}



/** One tile on the tasbih grid: a built-in formula or a user-added dhikr. */
private data class TasbihItem(val id: String, val label: String, val custom: Boolean)

/** Accept Western and Arabic-Indic digits in the goal fields. */
private fun parseGoalText(text: String): Int? {
    val ascii = text.map { c ->
        when (c) {
            in '٠'..'٩' -> '0' + (c - '٠')
            in '۰'..'۹' -> '0' + (c - '۰')
            else -> c
        }
    }.joinToString("").filter { it.isDigit() }
    return ascii.toIntOrNull()?.takeIf { it > 0 }
}

@Composable
private fun TasbihGoalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(7)) },
        modifier = Modifier.fillMaxWidth(),
        label = {
            Text(label, color = SalawatiColors.TextSecondary, fontWeight = FontWeight.Bold)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done
        ),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = SalawatiColors.TextPrimary,
            unfocusedTextColor = SalawatiColors.TextPrimary,
            focusedBorderColor = SalawatiColors.Gold,
            unfocusedBorderColor = SalawatiColors.Gold.copy(alpha = 0.45f),
            focusedContainerColor = Color.White.copy(alpha = 0.05f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
            cursorColor = SalawatiColors.Gold
        )
    )
}

/**
 * One challenge tile under the adhkar grid (v4.28 3-day challenge,
 * v4.30 daily challenge reuses it): the challenge's own colour, its
 * adhkar with per-dhikr progress and «✓ تم», and a total bar. Tapping
 * the tile (or one of its adhkar) selects it and recolours the circle.
 */
@Composable
private fun ChallengeTile(
    challenge: TasbihChallengeDef,
    palette: ChallengePalette,
    counts: Map<String, Int>,
    completed: Boolean,
    selected: Boolean,
    currentFormula: DhikrFormula,
    subtitle: String,
    extraLine: String? = null,
    footer: String,
    onSelectTile: () -> Unit,
    onSelectFormula: (String) -> Unit
) {
    val totalDone = challenge.items.sumOf { (formula, target) ->
        (counts[formula.id] ?: 0).coerceAtMost(target)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                12.dp, RoundedCornerShape(22.dp),
                ambientColor = palette.shadow.copy(alpha = 0.55f),
                spotColor = palette.shadow.copy(alpha = 0.6f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(palette.tile))
            .border(
                if (selected || completed) 2.dp else 1.5.dp,
                if (completed) Color(0xFF3ED598) else palette.accent,
                RoundedCornerShape(22.dp)
            )
            .clickable { onSelectTile() }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                challenge.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = SalawatiColors.TextPrimary
            )
            if (completed) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF3ED598))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        "✓ تم",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF06301C)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        "+${challenge.points} نقطة",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.badgeText
                    )
                }
            }
        }
        Text(
            subtitle,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.softText
        )
        if (extraLine != null) {
            Text(
                extraLine,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent
            )
        }
        challenge.items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                rowItems.forEach { (formula, target) ->
                    val c = (counts[formula.id] ?: 0).coerceAtMost(target)
                    val itemDone = c >= target
                    val isCurrent = selected && !completed &&
                        formula.id == currentFormula.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Color.White.copy(
                                    alpha = if (isCurrent) 0.16f else 0.07f
                                )
                            )
                            .border(
                                if (isCurrent || itemDone) 1.5.dp else 1.dp,
                                when {
                                    itemDone -> Color(0xFF3ED598)
                                    isCurrent -> palette.accent
                                    else -> Color.White.copy(alpha = 0.25f)
                                },
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectFormula(formula.id) }
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                formula.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SalawatiColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (itemDone) {
                                Text(
                                    "✓ تم",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF3ED598)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "$c / $target",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = if (itemDone) Color(0xFF3ED598)
                            else palette.accent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(
                                        (c.toFloat() / target).coerceIn(0f, 1f)
                                    )
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (itemDone) Color(0xFF3ED598)
                                        else palette.accent
                                    )
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(
                        (totalDone.toFloat() / challenge.totalTarget)
                            .coerceIn(0f, 1f)
                    )
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (completed) Color(0xFF3ED598) else palette.accent
                    )
            )
        }
        Text(
            footer,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.softText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TasbeehScreen(
    state: UiState,
    onIncrementDhikr: (String) -> Unit,
    onSetTarget: (String, Int) -> Unit,
    onAddCustom: (String, Int) -> String,
    onDeleteCustom: (String) -> Unit,
    onResetToday: (String) -> Unit,
    onUpdateSettings: ((com.salawati.app.model.AppSettings) -> com.salawati.app.model.AppSettings) -> Unit,
    onEnsureChallenge: () -> Unit = {},
    onIncrementChallenge: (String) -> Unit = {},
    onEnsureDailyChallenge: () -> Unit = {},
    onIncrementDailyChallenge: (String) -> Unit = {},
    onSetDailyLevel: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val settings = state.settings
    val items = remember(settings.customTasbihDhikr) {
        DhikrFormula.entries.map { TasbihItem(it.id, it.label, custom = false) } +
            settings.customTasbihDhikr
                .filter { !it.archived }
                .map { TasbihItem(it.id, it.name, custom = true) }
    }
    var selectedId by remember { mutableStateOf(DhikrFormula.SUBHAN.id) }
    val selected = items.firstOrNull { it.id == selectedId } ?: items.first()
    val todayCounts = state.dhikrCounts[state.todayKey] ?: emptyMap()
    val todayTotal = todayCounts.values.sum()
    val selectedCount = todayCounts[selected.id] ?: 0
    val selectedGoal = settings.tasbihTargetFor(selected.id)
    val selectedDone = selectedCount >= selectedGoal

    var dialogItem by remember { mutableStateOf<TasbihItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showTasbihSettings by remember { mutableStateOf(false) }
    val tasbihStyle = TasbihStyle.fromId(settings.tasbihStyle)

    // Challenge (v4.28, rotating series v4.29): 3-day cycle under the
    // grid. Selecting its tile recolours the circle with the current
    // challenge's colour and taps count toward the challenge, separate
    // from today's wird.
    val challenge = TasbihChallenges.forIndex(settings.tasbihChallengeIndex)
    val nextChallenge = TasbihChallenges.forIndex(
        TasbihChallenges.nextIndex(settings.tasbihChallengeIndex)
    )
    val challengePalette = paletteForChallenge(challenge.id)
    // Counting mode: 0 = today's wird, 1 = daily challenge (v4.30),
    // 2 = 3-day challenge. Selecting a challenge tile recolours the
    // circle with that tile's colour.
    var tasbihMode by remember { mutableIntStateOf(0) }
    var challengeFormulaId by remember { mutableStateOf<String?>(null) }
    var dailyFormulaId by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        onEnsureChallenge()
        onEnsureDailyChallenge()
        while (true) {
            delay(30_000)
            nowMillis = System.currentTimeMillis()
            onEnsureChallenge()
            // Midnight while the page is open: the daily challenge and
            // today's wird (date-keyed counts) renew on their own.
            onEnsureDailyChallenge()
        }
    }
    // Daily challenge (v4.30): renews at midnight, level from settings.
    val dailyChallenge = TasbihDailyChallenge.forDay(
        settings.tasbihDailyChallengeLevel,
        Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    )
    val dailyPalette = paletteForChallenge("daily")
    val dailyCounts = settings.tasbihDailyChallengeCounts
    val dailyCompleted = dailyChallenge.isComplete(dailyCounts)
    val dailyFormula = run {
        val picked = dailyFormulaId?.let { DhikrFormula.fromId(it) }
        if (picked != null &&
            (dailyCounts[picked.id] ?: 0) < dailyChallenge.targetFor(picked.id)
        ) {
            picked
        } else {
            dailyChallenge.currentFormula(dailyCounts)
        }
    }
    val dailyCount = dailyCounts[dailyFormula.id] ?: 0
    val dailyGoal = dailyChallenge.targetFor(dailyFormula.id)
    val dailyTotalDone = dailyChallenge.items.sumOf { (formula, target) ->
        (dailyCounts[formula.id] ?: 0).coerceAtMost(target)
    }
    val challengeCounts = settings.tasbihChallengeCounts
    val challengeCompleted = settings.tasbihChallengeCompleted ||
        challenge.isComplete(challengeCounts)
    val challengeStart = settings.tasbihChallengeStartMillis
    val challengeRemaining = if (challengeStart > 0L) {
        (challengeStart + TasbihChallenges.DURATION_MILLIS - nowMillis)
            .coerceAtLeast(0L)
    } else {
        TasbihChallenges.DURATION_MILLIS
    }
    val challengeRemainingText = run {
        val totalMinutes = (challengeRemaining / 60_000L).toInt()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60
        when {
            days > 0 -> "باقي $days يوم و$hours ساعة"
            hours > 0 -> "باقي $hours ساعة و$minutes دقيقة"
            else -> "باقي $minutes دقيقة"
        }
    }
    val challengeFormula = run {
        val picked = challengeFormulaId?.let { DhikrFormula.fromId(it) }
        if (picked != null &&
            (challengeCounts[picked.id] ?: 0) < challenge.targetFor(picked.id)
        ) {
            picked
        } else {
            challenge.currentFormula(challengeCounts)
        }
    }
    val challengeCount = challengeCounts[challengeFormula.id] ?: 0
    val challengeGoal = challenge.targetFor(challengeFormula.id)
    val challengeTotalDone = challenge.items.sumOf { (formula, target) ->
        (challengeCounts[formula.id] ?: 0).coerceAtMost(target)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        // Fixed header (v4.27): «المسبحة» + today's total stay at the top
        // right while the tiles scroll under them; the settings gear sits
        // at the top left (end side in RTL).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(1f)) {
                ScreenHeader3D("المسبحة", "مجموع اليوم: $todayTotal ذكرًا")
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF3D66B5), Color(0xFF16336E), Color(0xFF081A3E))
                        )
                    )
                    .border(1.5.dp, SalawatiColors.Gold.copy(alpha = 0.8f), CircleShape)
                    .clickable { showTasbihSettings = true },
                contentAlignment = Alignment.Center
            ) {
                DrawnIcon(DrawnKind.GEAR, modifier = Modifier.size(28.dp))
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberSessionScrollState("tasbeeh")),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Counting circle in the middle of the page, in the chosen
        // style; in a challenge mode it takes that tile's colour.
        val activePalette = if (tasbihMode == 1) dailyPalette else challengePalette
        TasbihCircle(
            style = tasbihStyle,
            fraction = when (tasbihMode) {
                1 -> (dailyCount.toFloat() / dailyGoal).coerceIn(0f, 1f)
                2 -> (challengeCount.toFloat() / challengeGoal).coerceIn(0f, 1f)
                else -> (selectedCount.toFloat() / selectedGoal).coerceIn(0f, 1f)
            },
            done = when (tasbihMode) {
                1 -> dailyCompleted || dailyCount >= dailyGoal
                2 -> challengeCompleted || challengeCount >= challengeGoal
                else -> selectedDone
            },
            label = when (tasbihMode) {
                1 -> dailyFormula.label
                2 -> challengeFormula.label
                else -> selected.label
            },
            count = when (tasbihMode) {
                1 -> dailyCount
                2 -> challengeCount
                else -> selectedCount
            },
            goal = when (tasbihMode) {
                1 -> dailyGoal
                2 -> challengeGoal
                else -> selectedGoal
            },
            challengeMode = tasbihMode != 0,
            challengeAccent = activePalette.accent,
            challengeTileColors = activePalette.tile,
            subtitle = when (tasbihMode) {
                1 -> if (dailyCompleted) {
                    "✓ تم التحدي اليومي — +${dailyChallenge.points} نقطة"
                } else {
                    "التحدي اليومي: $dailyCount / $dailyGoal — يتجدد ١٢ صباحاً"
                }
                2 -> if (challengeCompleted) {
                    "✓ تم التحدي — +${challenge.points} نقطة"
                } else {
                    "التحدي: $challengeCount / $challengeGoal — $challengeRemainingText"
                }
                else -> null
            },
            onTap = {
                when (tasbihMode) {
                    1 -> {
                        onIncrementDailyChallenge(dailyFormula.id)
                        if (settings.tasbihVibrationEnabled) {
                            vibrate(context, if (dailyCount + 1 >= dailyGoal) 220 else 18)
                        }
                    }
                    2 -> {
                        onIncrementChallenge(challengeFormula.id)
                        if (settings.tasbihVibrationEnabled) {
                            vibrate(
                                context,
                                if (challengeCount + 1 >= challengeGoal) 220 else 18
                            )
                        }
                    }
                    else -> {
                        onIncrementDhikr(selected.id)
                        if (settings.tasbihVibrationEnabled) {
                            vibrate(
                                context,
                                if (selectedCount + 1 == selectedGoal) 220 else 18
                            )
                        }
                    }
                }
            }
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Adhkar grid under the circle, tiles side by side.
        val tiles: List<TasbihItem?> = items + listOf(null) // null = «+ إضافة ذكر»
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tiles.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        if (item == null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 98.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                                    .border(
                                        1.5.dp,
                                        SalawatiColors.Gold.copy(alpha = 0.55f),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable { showAddDialog = true }
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "+",
                                        fontSize = 30.sp,
                                        lineHeight = 32.sp,
                                        fontWeight = FontWeight.Black,
                                        color = SalawatiColors.Gold
                                    )
                                    Text(
                                        "إضافة ذكر",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SalawatiColors.Gold
                                    )
                                }
                            }
                        } else {
                            val count = todayCounts[item.id] ?: 0
                            val goal = settings.tasbihTargetFor(item.id)
                            val done = count >= goal
                            val isSelected = tasbihMode == 0 && item.id == selected.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 98.dp)
                                    .shadow(
                                        if (isSelected) 10.dp else 5.dp,
                                        RoundedCornerShape(20.dp),
                                        ambientColor = SalawatiColors.GoldDeep
                                            .copy(alpha = if (isSelected) 0.6f else 0.3f),
                                        spotColor = SalawatiColors.GoldDeep
                                            .copy(alpha = if (isSelected) 0.65f else 0.35f)
                                    )
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            if (done) {
                                                listOf(Color(0xFF14532D), Color(0xFF0B2E1F))
                                            } else if (isSelected) {
                                                listOf(Color(0xFF27498C), Color(0xFF12295C))
                                            } else {
                                                listOf(Color(0xFF1B3568), Color(0xFF0D1E42))
                                            }
                                        )
                                    )
                                    .border(
                                        if (isSelected || done) 2.dp else 1.dp,
                                        when {
                                            done -> Color(0xFF3ED598)
                                            isSelected -> SalawatiColors.Gold
                                            else -> Color(0xFF3D5A94)
                                        },
                                        RoundedCornerShape(20.dp)
                                    )
                                    // One tap activates the dhikr for
                                    // counting; a long press opens the
                                    // daily-goal box (ALaa, v4.35).
                                    .combinedClickable(
                                        onClick = {
                                            selectedId = item.id
                                            tasbihMode = 0
                                        },
                                        onLongClick = { dialogItem = item }
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    item.label,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SalawatiColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "$count / $goal",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (done) Color(0xFF3ED598)
                                        else SalawatiColors.Gold
                                    )
                                    if (done) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0xFF3ED598))
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                "✓ تم",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF06301C)
                                            )
                                        }
                                    } else if (isSelected) {
                                        Text(
                                            "بيتعدّ دلوقتي",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SalawatiColors.GoldLight
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(
                                                (count.toFloat() / goal).coerceIn(0f, 1f)
                                            )
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (done) Color(0xFF3ED598)
                                                else SalawatiColors.Gold
                                            )
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Daily challenge tile (v4.30): under the adhkar grid, in its
        // own royal-blue colour, above the 3-day challenge. It renews
        // every day at midnight; unfinished it restarts with no points.
        ChallengeTile(
            challenge = dailyChallenge,
            palette = dailyPalette,
            counts = dailyCounts,
            completed = dailyCompleted,
            selected = tasbihMode == 1,
            currentFormula = dailyFormula,
            subtitle = if (dailyCompleted) {
                "أتممت التحدي اليومي وخدت ${dailyChallenge.points} نقطة، " +
                    "ويتتجدد بكرة الساعة ١٢ صباحاً"
            } else {
                "مستوى ${TasbihDailyChallenge.levelLabel(settings.tasbihDailyChallengeLevel)} — " +
                    "يتجدد كل يوم الساعة ١٢ صباحاً، ولو خلصته النهاردة " +
                    "تاخد ${dailyChallenge.points} نقطة، ولو عدّى اليوم " +
                    "ولسه ما خلصش يعيد من الأول"
            },
            footer = when {
                dailyCompleted ->
                    "المجموع $dailyTotalDone / ${dailyChallenge.totalTarget} — ✓ تم"
                tasbihMode == 1 ->
                    "بيتعدّ دلوقتي: ${dailyFormula.label} — " +
                        "المجموع $dailyTotalDone / ${dailyChallenge.totalTarget}"
                else ->
                    "دوس على التحدي اليومي عشان تعدّه — " +
                        "المجموع $dailyTotalDone / ${dailyChallenge.totalTarget}"
            },
            onSelectTile = {
                tasbihMode = 1
                dailyFormulaId = null
            },
            onSelectFormula = { formulaId ->
                tasbihMode = 1
                dailyFormulaId = formulaId
            }
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Challenge tile (v4.28/v4.29): under the daily challenge, in
        // the current challenge's own colour so it stands apart.
        ChallengeTile(
            challenge = challenge,
            palette = challengePalette,
            counts = challengeCounts,
            completed = challengeCompleted,
            selected = tasbihMode == 2,
            currentFormula = challengeFormula,
            subtitle = if (challengeCompleted) {
                "أتممت التحدي وخدت ${challenge.points} نقطة، " +
                    "والتحدي الجديد يبدأ بعد $challengeRemainingText"
            } else {
                "$challengeRemainingText — لو خلصته قبل ما يعدّوا " +
                    "تاخد ${challenge.points} نقطة، ولو عدّوا " +
                    "ولسه ما خلصش يعيد من الأول"
            },
            extraLine = "التالي: ${nextChallenge.title} — +${nextChallenge.points} نقطة",
            footer = when {
                challengeCompleted ->
                    "المجموع $challengeTotalDone / ${challenge.totalTarget} — ✓ تم"
                tasbihMode == 2 ->
                    "بيتعدّ دلوقتي: ${challengeFormula.label} — " +
                        "المجموع $challengeTotalDone / ${challenge.totalTarget}"
                else ->
                    "دوس على التحدي عشان تعدّه، ودوس على أي ذكر جواه " +
                        "عشان تختاره — المجموع $challengeTotalDone / " +
                        "${challenge.totalTarget}"
            },
            onSelectTile = {
                tasbihMode = 2
                challengeFormulaId = null
            },
            onSelectFormula = { formulaId ->
                tasbihMode = 2
                challengeFormulaId = formulaId
            }
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            "دوسة واحدة على مربع الذكر تفعّله للعدّ، ودوسة مطولة " +
                "تفتح هدف اليوم، " +
                "وكل عدّة بتتسجل تلقائياً في إحصائياتك.",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = SalawatiColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showTasbihSettings) {
        TasbihSettingsDialog(
            style = tasbihStyle,
            vibrationEnabled = settings.tasbihVibrationEnabled,
            dailyLevel = settings.tasbihDailyChallengeLevel,
            onSetDailyLevel = onSetDailyLevel,
            onSelectStyle = { chosen ->
                onUpdateSettings { it.copy(tasbihStyle = chosen.id) }
            },
            onSetVibration = { enabled ->
                onUpdateSettings { it.copy(tasbihVibrationEnabled = enabled) }
            },
            onDismiss = { showTasbihSettings = false }
        )
    }

    // Long-pressing a tile: daily goal + start counting, neither is lost.
    dialogItem?.let { item ->
        var goalText by remember(item.id) {
            mutableStateOf(settings.tasbihTargetFor(item.id).toString())
        }
        var confirmDelete by remember(item.id) { mutableStateOf(false) }
        val goal = parseGoalText(goalText)
        val count = todayCounts[item.id] ?: 0
        AlertDialog(
            onDismissRequest = { dialogItem = null },
            containerColor = Color(0xFF10244D),
            title = {
                Text(
                    item.label,
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "عدّيت النهاردة $count" +
                            if (count >= settings.tasbihTargetFor(item.id)) " — ✓ تم ورد اليوم"
                            else "",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                    TasbihGoalField(
                        value = goalText,
                        onValueChange = { goalText = it },
                        label = "هدف اليوم"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip3D(text = "٣٣", selected = goal == 33) { goalText = "33" }
                        Chip3D(text = "١٠٠", selected = goal == 100) { goalText = "100" }
                        Chip3D(text = "٥٠٠", selected = goal == 500) { goalText = "500" }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                if (goal != null) onSetTarget(item.id, goal)
                                dialogItem = null
                            },
                            enabled = goal != null
                        ) {
                            Text(
                                "حفظ الهدف",
                                fontWeight = FontWeight.Black,
                                color = SalawatiColors.Gold
                            )
                        }
                        TextButton(onClick = { onResetToday(item.id) }) {
                            Text(
                                "تصفير عدّ اليوم",
                                fontWeight = FontWeight.Bold,
                                color = SalawatiColors.TextSecondary
                            )
                        }
                    }
                    if (item.custom) {
                        if (confirmDelete) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "متأكد؟",
                                    fontWeight = FontWeight.Bold,
                                    color = SalawatiColors.TextPrimary
                                )
                                TextButton(onClick = {
                                    onDeleteCustom(item.id)
                                    if (selectedId == item.id) {
                                        selectedId = DhikrFormula.SUBHAN.id
                                    }
                                    dialogItem = null
                                }) {
                                    Text(
                                        "أيوه، احذف",
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFFF8A8A)
                                    )
                                }
                                TextButton(onClick = { confirmDelete = false }) {
                                    Text(
                                        "لا",
                                        fontWeight = FontWeight.Bold,
                                        color = SalawatiColors.TextSecondary
                                    )
                                }
                            }
                        } else {
                            TextButton(onClick = { confirmDelete = true }) {
                                Text(
                                    "حذف الذكر",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF8A8A)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (goal != null) onSetTarget(item.id, goal)
                        selectedId = item.id
                        tasbihMode = 0
                        dialogItem = null
                    },
                    enabled = goal != null
                ) {
                    Text(
                        if (item.id == selected.id) "كمّل العدّ" else "ابدأ العدّ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogItem = null }) {
                    Text(
                        "إغلاق",
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
            }
        )
    }

    // «+ إضافة ذكر»: name + daily goal, then it joins the grid.
    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        var newGoalText by remember { mutableStateOf("33") }
        val newGoal = parseGoalText(newGoalText)
        val canAdd = newName.isNotBlank() && newGoal != null
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color(0xFF10244D),
            title = {
                Text(
                    "إضافة ذكر",
                    fontWeight = FontWeight.Black,
                    color = SalawatiColors.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(
                                "اسم الذكر",
                                color = SalawatiColors.TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        placeholder = {
                            Text(
                                "مثال: يا حي يا قيوم",
                                color = SalawatiColors.TextSecondary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SalawatiColors.TextPrimary,
                            unfocusedTextColor = SalawatiColors.TextPrimary,
                            focusedBorderColor = SalawatiColors.Gold,
                            unfocusedBorderColor = SalawatiColors.Gold.copy(alpha = 0.45f),
                            focusedContainerColor = Color.White.copy(alpha = 0.05f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                            cursorColor = SalawatiColors.Gold
                        )
                    )
                    TasbihGoalField(
                        value = newGoalText,
                        onValueChange = { newGoalText = it },
                        label = "هدف اليوم (العدد)"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip3D(text = "٣٣", selected = newGoal == 33) { newGoalText = "33" }
                        Chip3D(text = "١٠٠", selected = newGoal == 100) { newGoalText = "100" }
                        Chip3D(text = "٥٠٠", selected = newGoal == 500) { newGoalText = "500" }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (canAdd) {
                            selectedId = onAddCustom(newName, newGoal ?: 33)
                            tasbihMode = 0
                            showAddDialog = false
                        }
                    },
                    enabled = canAdd
                ) {
                    Text(
                        "إضافة وابدأ العدّ",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = SalawatiColors.Gold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(
                        "إلغاء",
                        fontWeight = FontWeight.Bold,
                        color = SalawatiColors.TextSecondary
                    )
                }
            }
        )
    }
}
