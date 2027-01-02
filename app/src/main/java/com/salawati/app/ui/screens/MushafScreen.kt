package com.salawati.app.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.AppSettings
import com.salawati.app.quran.QuranKhatma
import com.salawati.app.quran.QuranMeta
import com.salawati.app.quran.QuranSearchHit
import com.salawati.app.quran.QuranText
import com.salawati.app.quran.rememberQuranFontFamily
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.GoldButton3D
import com.salawati.app.ui.components.ProgressBar3D
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private sealed interface MushafDest {
    data object Index : MushafDest
    data class Reader(
        val surah: Int,
        val ayah: Int,
        val highlightAyah: Int = -1,
        val wirdEndOrdinal: Int? = null
    ) : MushafDest
}

private enum class MushafTab(val label: String) {
    SURAHS("السور"),
    JUZ("الأجزاء"),
    SEARCH("بحث في الآيات")
}

/**
 * Mushaf home (v4.37): continue-where-you-left-off, khatma + daily
 * wird with points and reminder, surah/juz indexes and full-text
 * search — all offline. Reading itself lives in [MushafReader].
 */
@Composable
fun MushafScreen(
    state: UiState,
    onSetLastPosition: (Int, Int) -> Unit,
    onSetBookmark: (Int, Int) -> Unit,
    onStartKhatma: (Int, Boolean) -> Unit,
    onCancelKhatma: () -> Unit,
    onCompleteWird: () -> Unit,
    onAdvanceKhatma: (Int) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowToast: (String) -> Unit
) {
    var dest by remember { mutableStateOf<MushafDest>(MushafDest.Index) }
    BackHandler(enabled = dest !is MushafDest.Index) { dest = MushafDest.Index }

    when (val d = dest) {
        is MushafDest.Reader -> MushafReader(
            settings = state.settings,
            surah = d.surah,
            initialAyah = d.ayah,
            highlightAyah = d.highlightAyah,
            wirdEndOrdinal = d.wirdEndOrdinal,
            onBack = { dest = MushafDest.Index },
            onOpenSurah = { surah, ayah -> dest = MushafDest.Reader(surah, ayah) },
            onSetLastPosition = onSetLastPosition,
            onSetBookmark = onSetBookmark,
            onAdvanceKhatma = onAdvanceKhatma,
            onUpdateSettings = onUpdateSettings
        )
        MushafDest.Index -> MushafIndex(
            state = state,
            onOpenReader = { surah, ayah, highlight, wirdEnd ->
                dest = MushafDest.Reader(surah, ayah, highlight, wirdEnd)
            },
            onStartKhatma = onStartKhatma,
            onCancelKhatma = onCancelKhatma,
            onCompleteWird = onCompleteWird,
            onUpdateSettings = onUpdateSettings,
            onShowToast = onShowToast
        )
    }
}

@Composable
private fun MushafIndex(
    state: UiState,
    onOpenReader: (Int, Int, Int, Int?) -> Unit,
    onStartKhatma: (Int, Boolean) -> Unit,
    onCancelKhatma: () -> Unit,
    onCompleteWird: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings
    var tab by remember { mutableStateOf(MushafTab.SURAHS) }
    var surahQuery by remember { mutableStateOf("") }

    // Warm the offline text in the background so opening a surah or
    // searching is instant after the first moment.
    val loaded by produceState(false) {
        value = withContext(Dispatchers.IO) {
            QuranText.load(context).size == QuranMeta.TOTAL_AYAHS
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item(key = "continue") {
            Card3D(corner = 20.dp, contentPadding = 12.dp) {
                Text(
                    "📖 المصحف",
                    color = SalawatiColors.Gold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (settings.quranLastSurah in 1..114) {
                    Text(
                        "آخر موضع وقفت عنده: " +
                            QuranMeta.labelOf(settings.quranLastSurah, settings.quranLastAyah),
                        color = SalawatiColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GoldButton3D(text = "أكمل من حيث وقفت") {
                        onOpenReader(
                            settings.quranLastSurah, settings.quranLastAyah,
                            settings.quranLastAyah, null
                        )
                    }
                } else {
                    Text(
                        "ابدأ القراءة من الفاتحة، وآخر موضع هتقف عنده هيتحفظ لوحده.",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GoldButton3D(text = "ابدأ من الفاتحة") {
                        onOpenReader(1, 1, -1, null)
                    }
                }
                if (settings.quranBookmarkSurah in 1..114) {
                    Spacer(modifier = Modifier.height(8.dp))
                    MushafOutlineButton(
                        "🔖 العلامة: " + QuranMeta.labelOf(
                            settings.quranBookmarkSurah, settings.quranBookmarkAyah
                        )
                    ) {
                        onOpenReader(
                            settings.quranBookmarkSurah, settings.quranBookmarkAyah,
                            settings.quranBookmarkAyah, null
                        )
                    }
                }
                if (!loaded) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = SalawatiColors.Gold,
                            modifier = Modifier
                                .width(16.dp)
                                .height(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "بنجهّز نص المصحف…",
                            color = SalawatiColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item(key = "khatma") {
            KhatmaCard(
                state = state,
                onOpenReader = onOpenReader,
                onStartKhatma = onStartKhatma,
                onCancelKhatma = onCancelKhatma,
                onCompleteWird = onCompleteWird,
                onUpdateSettings = onUpdateSettings,
                onShowToast = onShowToast
            )
        }

        item(key = "tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                MushafTab.entries.forEach { t ->
                    val selected = tab == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) SalawatiColors.GoldDeep
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .border(
                                1.dp,
                                SalawatiColors.Gold.copy(alpha = if (selected) 0.9f else 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { tab = t }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            t.label,
                            color = if (selected) Color(0xFF2A1E03)
                            else SalawatiColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (tab) {
            MushafTab.SURAHS -> {
                item(key = "surah-search") {
                    MushafTextField(
                        value = surahQuery,
                        onValueChange = { surahQuery = it },
                        placeholder = "ابحث باسم السورة…"
                    )
                }
                val filtered = QuranMeta.surahs.filter { surah ->
                    surahQuery.isBlank() ||
                        QuranText.normalize(surah.name)
                            .contains(QuranText.normalize(surahQuery.trim())) ||
                        surah.index.toString() == surahQuery.trim()
                }
                items(filtered, key = { "surah-${it.index}" }) { surah ->
                    Card3D(
                        corner = 16.dp,
                        contentPadding = 10.dp,
                        onClick = { onOpenReader(surah.index, 1, -1, null) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(SalawatiColors.Gold.copy(alpha = 0.16f))
                                    .border(
                                        1.dp,
                                        SalawatiColors.Gold.copy(alpha = 0.55f),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    arabicDigits(surah.index),
                                    color = SalawatiColors.Gold,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "سورة ${surah.name}",
                                    color = SalawatiColors.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    "${if (surah.meccan) "مكية" else "مدنية"} · " +
                                        "آياتها ${arabicDigits(surah.ayahCount)} · " +
                                        "صفحة ${arabicDigits(QuranMeta.pageOfOrdinal(surah.startOrdinal))}",
                                    color = SalawatiColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                "‹",
                                color = SalawatiColors.Gold,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
            MushafTab.JUZ -> {
                items((1..30).toList(), key = { "juz-$it" }) { juz ->
                    val (surah, ayah) = QuranMeta.juzStarts[juz - 1]
                    Card3D(
                        corner = 16.dp,
                        contentPadding = 10.dp,
                        onClick = { onOpenReader(surah, ayah, ayah, null) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "الجزء ${arabicDigits(juz)}",
                                    color = SalawatiColors.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    "يبدأ من " + QuranMeta.labelOf(surah, ayah),
                                    color = SalawatiColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                "‹",
                                color = SalawatiColors.Gold,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
            MushafTab.SEARCH -> {
                item(key = "ayah-search") {
                    AyahSearch(
                        onOpenReader = onOpenReader
                    )
                }
            }
        }

        item(key = "attribution") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "نص المصحف بالرسم العثماني: مشروع تنزيل (CC BY 3.0)",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://tanzil.net"))
                            )
                        } catch (_: Throwable) {
                            onShowToast("tanzil.net")
                        }
                    }
                )
                Text(
                    "خط القراءة: Amiri Quran (رخصة OFL) · النص يعمل من غير نت",
                    color = SalawatiColors.TextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun KhatmaCard(
    state: UiState,
    onOpenReader: (Int, Int, Int, Int?) -> Unit,
    onStartKhatma: (Int, Boolean) -> Unit,
    onCancelKhatma: () -> Unit,
    onCompleteWird: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings
    val info = remember(settings, state.todayKey) {
        QuranKhatma.info(settings, state.todayKey)
    }
    var selectedDays by remember { mutableIntStateOf(30) }
    var customDays by remember { mutableStateOf("") }
    var fromLast by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var confirmRestart by remember { mutableStateOf(false) }

    fun chosenDays(): Int =
        customDays.toIntOrNull()?.coerceIn(1, 3650) ?: selectedDays

    Card3D(corner = 20.dp, contentPadding = 12.dp) {
        Text(
            "🌿 الختمة والورد اليومي",
            color = SalawatiColors.Gold,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (info == null || info.completed) {
            if (info?.completed == true) {
                Text(
                    "ما شاء الله، أتممت ختمتك 🎉 تقدر تبدأ ختمة جديدة:",
                    color = SalawatiColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Text(
                    "اختار مدة الختمة وهنقسم لك ورد كل يوم، " +
                        "وإتمام ورد اليوم بـ+${QuranKhatma.WIRD_POINTS} نقطة " +
                        "والختمة كاملة بـ+${QuranKhatma.KHATMA_POINTS} نقطة.",
                    color = SalawatiColors.TextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(7, 15, 30, 60).forEach { days ->
                    val selected = customDays.isBlank() && selectedDays == days
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) SalawatiColors.GoldDeep
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .border(
                                1.dp,
                                SalawatiColors.Gold.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedDays = days
                                customDays = ""
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$days يوم",
                            color = if (selected) Color(0xFF2A1E03)
                            else SalawatiColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            MushafTextField(
                value = customDays,
                onValueChange = { customDays = it.filter { c -> c.isDigit() }.take(4) },
                placeholder = "أو عدد أيام من عندك…",
                keyboardType = KeyboardType.Number
            )
            if (settings.quranLastSurah in 1..114) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "ابدأ من آخر موضع وقفت عنده",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = fromLast,
                        onCheckedChange = { fromLast = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF2A1E03),
                            checkedTrackColor = SalawatiColors.Gold
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoldButton3D(text = "ابدأ ختمة ${chosenDays()} يوم") {
                onStartKhatma(chosenDays(), fromLast)
            }
        } else {
            Text(
                "تقدمك ${info.percent}٪ · قرأت ${info.readAyahs} آية " +
                    "وباقي ${info.remainingAyahs} آية (${info.remainingPages} صفحة)",
                color = SalawatiColors.TextPrimary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(7.dp))
            ProgressBar3D(progress = info.percent / 100f)
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                "ختمة ${info.days} يوم · موعد الإتمام حسب الخطة " +
                    "${DateUtils.gregText(info.expectedFinishDateKey)} · " +
                    "باقي ${info.daysLeft} يوم",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (info.wirdDoneToday) {
                Text(
                    "✓ ورد النهاردة تم، بارك الله فيك",
                    color = SalawatiColors.JamaaText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            } else {
                Text(
                    "ورد النهاردة: " +
                        QuranKhatma.rangeLabel(info.wirdStartOrdinal, info.wirdEndOrdinal) +
                        " (حوالي ${info.wirdPages} صفحة)",
                    color = SalawatiColors.TextPrimary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                GoldButton3D(text = "اقرأ ورد النهاردة") {
                    val (surah, ayah) = QuranMeta.positionOf(info.wirdStartOrdinal)
                    onOpenReader(surah, ayah, ayah, info.wirdEndOrdinal)
                }
                Spacer(modifier = Modifier.height(8.dp))
                MushafOutlineButton(
                    "أتممت ورد النهاردة ✓ (+${QuranKhatma.WIRD_POINTS} نقطة)"
                ) { onCompleteWird() }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "تذكير الورد اليومي",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        if (settings.quranReminderEnabled) {
                            "شغال الساعة ${settings.quranReminderTime}"
                        } else {
                            "مقفول"
                        },
                        color = SalawatiColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (settings.quranReminderEnabled) {
                    MushafOutlineButton("غيّر الوقت") {
                        showQuranTimePicker(context, settings.quranReminderTime) { picked ->
                            onUpdateSettings { it.copy(quranReminderTime = picked) }
                            onShowToast("تذكير الورد بقى الساعة $picked")
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Switch(
                    checked = settings.quranReminderEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(quranReminderEnabled = enabled) }
                        if (enabled) {
                            showQuranTimePicker(context, settings.quranReminderTime) { picked ->
                                onUpdateSettings {
                                    it.copy(
                                        quranReminderEnabled = true,
                                        quranReminderTime = picked
                                    )
                                }
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF2A1E03),
                        checkedTrackColor = SalawatiColors.Gold
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    MushafOutlineButton("إعادة بدء الختمة") { confirmRestart = true }
                }
                Box(modifier = Modifier.weight(1f)) {
                    MushafOutlineButton("إلغاء الختمة") { confirmCancel = true }
                }
            }
        }
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("إلغاء الختمة؟", fontWeight = FontWeight.Black) },
            text = { Text("هيتلغي تقدم الختمة الحالية، ونقاطك اللي خدتها هتفضل زي ما هي.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    onCancelKhatma()
                }) { Text("إلغاء الختمة", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) { Text("رجوع") }
            }
        )
    }
    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text("إعادة بدء الختمة؟", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "هنبدأ ختمة جديدة بنفس المدة (${info?.days ?: 30} يوم) من الأول، " +
                        "وتقدم الختمة الحالية هيتصفّر."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestart = false
                    onStartKhatma(info?.days ?: 30, false)
                }) { Text("ابدأ من جديد", fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestart = false }) { Text("رجوع") }
            }
        )
    }
}

private fun showQuranTimePicker(
    context: android.content.Context,
    current: String,
    onPicked: (String) -> Unit
) {
    val parts = current.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    TimePickerDialog(
        context,
        { _, h, m -> onPicked(String.format("%02d:%02d", h, m)) },
        hour, minute, false
    ).show()
}

@Composable
private fun AyahSearch(
    onOpenReader: (Int, Int, Int, Int?) -> Unit
) {
    val context = LocalContext.current
    val quranFont = rememberQuranFontFamily()
    var query by remember { mutableStateOf("") }
    val hits by produceState<List<QuranSearchHit>>(emptyList(), query) {
        val q = query.trim()
        if (q.length < 2) {
            value = emptyList()
        } else {
            delay(250)
            value = withContext(Dispatchers.IO) { QuranText.search(context, q) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MushafTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = "ابحث في آيات القرآن من غير تشكيل…"
        )
        if (query.trim().length >= 2) {
            Text(
                if (hits.isEmpty()) {
                    "مفيش نتائج لـ«${query.trim()}»"
                } else {
                    "لقينا ${hits.size} نتيجة" +
                        if (hits.size >= 100) " (أول ١٠٠)" else ""
                },
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        hits.forEach { hit ->
            Card3D(
                corner = 16.dp,
                contentPadding = 10.dp,
                onClick = {
                    onOpenReader(hit.ayah.surah, hit.ayah.ayah, hit.ayah.ayah, null)
                }
            ) {
                Text(
                    QuranMeta.labelOf(hit.ayah.surah, hit.ayah.ayah),
                    color = SalawatiColors.Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                val snippetStart = (hit.matchStart - 60).coerceAtLeast(0)
                val snippetEnd = (hit.matchEnd + 60).coerceAtMost(hit.ayah.text.length)
                val snippet = buildAnnotatedString {
                    if (snippetStart > 0) append("…")
                    append(hit.ayah.text.substring(snippetStart, hit.matchStart))
                    withStyle(
                        SpanStyle(
                            background = SalawatiColors.Gold.copy(alpha = 0.45f),
                            color = Color(0xFF2A1E03),
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(
                            hit.ayah.text.substring(
                                hit.matchStart,
                                hit.matchEnd.coerceAtMost(hit.ayah.text.length)
                            )
                        )
                    }
                    if (snippetEnd > hit.matchEnd) {
                        append(hit.ayah.text.substring(hit.matchEnd, snippetEnd))
                    }
                    if (snippetEnd < hit.ayah.text.length) append("…")
                }
                Text(
                    text = snippet,
                    color = SalawatiColors.TextPrimary,
                    fontFamily = quranFont,
                    fontSize = 19.sp,
                    lineHeight = 32.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun MushafTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(placeholder, color = SalawatiColors.TextDim, fontWeight = FontWeight.Bold)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = SalawatiColors.TextPrimary,
            unfocusedTextColor = SalawatiColors.TextPrimary,
            focusedBorderColor = SalawatiColors.Gold,
            unfocusedBorderColor = SalawatiColors.Gold.copy(alpha = 0.4f),
            focusedContainerColor = Color.Black.copy(alpha = 0.25f),
            unfocusedContainerColor = Color.Black.copy(alpha = 0.25f),
            cursorColor = SalawatiColors.Gold
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun MushafOutlineButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = SalawatiColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
    }
}

/** Home-card summary line for the mushaf (continue + khatma progress). */
internal fun mushafHomeSummary(state: UiState): String {
    val settings = state.settings
    val info = QuranKhatma.info(settings, state.todayKey)
    return when {
        info != null && info.active -> {
            val wird = if (info.wirdDoneToday) "ورد النهاردة تم ✓"
            else "ورد النهاردة حوالي ${info.wirdPages} صفحة"
            "الختمة ${info.percent}٪ · $wird"
        }
        info != null && info.completed -> "أتممت ختمتك 🎉 ابدأ ختمة جديدة"
        settings.quranLastSurah in 1..114 ->
            "أكمل من " + QuranMeta.labelOf(settings.quranLastSurah, settings.quranLastAyah)
        else -> "اقرأ القرآن من غير نت، وابدأ ختمتك"
    }
}
