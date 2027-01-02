package com.salawati.app.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.AppSettings
import com.salawati.app.quran.QuranAyah
import com.salawati.app.quran.QuranKhatma
import com.salawati.app.quran.QuranMeta
import com.salawati.app.quran.QuranText
import com.salawati.app.quran.rememberQuranFontFamily
import com.salawati.app.ui.theme.SalawatiColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** Arabic-Indic digits for ayah numbers (١٢٣). */
internal fun arabicDigits(n: Int): String =
    n.toString().map { c -> if (c.isDigit()) '٠' + (c - '0') else c }.joinToString("")

private data class AyahChunk(val ayahs: List<QuranAyah>) {
    val firstOrdinal: Int get() = ayahs.first().ordinal
    val lastOrdinal: Int get() = ayahs.last().ordinal
}

/**
 * Mushaf reader (v4.37): one surah as connected, numbered ayahs in
 * Amiri Quran, chunked into small paragraphs so even Al-Baqara
 * scrolls smoothly. Day (paper) / night modes and an independent
 * reading font size are persisted in settings. The last visible ayah
 * is auto-saved as «آخر موضع», and reaching the end of today's wird
 * while actually scrolling advances the khatma.
 */
@Composable
internal fun MushafReader(
    settings: AppSettings,
    surah: Int,
    initialAyah: Int,
    highlightAyah: Int,
    wirdEndOrdinal: Int?,
    onBack: () -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onSetLastPosition: (Int, Int) -> Unit,
    onSetBookmark: (Int, Int) -> Unit,
    onAdvanceKhatma: (Int) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
    val quranFont = rememberQuranFontFamily()
    val night = settings.quranNightMode
    val fontSize = settings.quranFontSize.coerceIn(20, 44)
    val bg = if (night) Color(0xFF0A1428) else Color(0xFFF7EFD8)
    val ink = if (night) Color(0xFFF3E9CF) else Color(0xFF2B2110)
    val ornament = if (night) SalawatiColors.Gold else Color(0xFF9A7418)
    val meta = QuranMeta.surah(surah)

    val ayahs by produceState<List<QuranAyah>?>(null, surah) {
        value = withContext(Dispatchers.IO) { QuranText.ayahsOfSurah(context, surah) }
    }
    val basmala by produceState<String?>(null, surah) {
        value = withContext(Dispatchers.IO) { QuranText.basmala(context, surah) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        // Reader toolbar: back, surah + page/juz, night, font, bookmark.
        var currentOrdinal by remember(surah) {
            mutableIntStateOf(QuranMeta.ordinalOf(surah, initialAyah))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReaderToolButton("رجوع ›", ink, ornament) { onBack() }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "سورة ${meta.name}",
                    color = ink,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                Text(
                    "الجزء ${QuranMeta.juzOfOrdinal(currentOrdinal)} · " +
                        "صفحة ${QuranMeta.pageOfOrdinal(currentOrdinal)} من ٦٠٤",
                    color = ornament,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            ReaderToolButton(if (night) "☀" else "☾", ink, ornament) {
                onUpdateSettings { it.copy(quranNightMode = !it.quranNightMode) }
            }
            ReaderToolButton("A-", ink, ornament) {
                onUpdateSettings {
                    it.copy(quranFontSize = (it.quranFontSize - 2).coerceIn(20, 44))
                }
            }
            ReaderToolButton("A+", ink, ornament) {
                onUpdateSettings {
                    it.copy(quranFontSize = (it.quranFontSize + 2).coerceIn(20, 44))
                }
            }
            ReaderToolButton("🔖", ink, ornament) {
                val (s, a) = QuranMeta.positionOf(currentOrdinal)
                onSetBookmark(s, a)
            }
        }

        val list = ayahs
        if (list == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ornament)
            }
            return@Column
        }
        if (list.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "تعذّرت قراءة نص المصحف من داخل التطبيق. جرّب تقفل التطبيق وتفتحه تاني.",
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            return@Column
        }

        val chunks = remember(list) { chunkAyahs(list) }
        val initialChunk = remember(chunks, initialAyah) {
            chunks.indexOfFirst { chunk -> chunk.ayahs.any { it.ayah >= initialAyah } }
                .coerceAtLeast(0)
        }
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = initialChunk + 1 // + header item
        )
        var userScrolled by remember(surah) { mutableStateOf(false) }
        var pendingLastPosition by remember(surah) {
            mutableStateOf<Pair<Int, Int>?>(null)
        }
        // Debounced: persisting writes the whole payload, so it must
        // not run on every chunk that flies past while scrolling.
        LaunchedEffect(pendingLastPosition) {
            val pending = pendingLastPosition ?: return@LaunchedEffect
            delay(500L)
            onSetLastPosition(pending.first, pending.second)
        }
        var wirdReported by remember(surah, wirdEndOrdinal) { mutableStateOf(false) }

        // Opening a surah counts as reaching that exact ayah (never
        // the end of its first chunk); scrolling then moves the
        // saved position to the furthest ayah actually seen.
        LaunchedEffect(surah, initialAyah) {
            onSetLastPosition(surah, initialAyah)
        }
        LaunchedEffect(listState) {
            snapshotFlow { listState.isScrollInProgress }
                .collect { if (it) userScrolled = true }
        }
        LaunchedEffect(listState, chunks) {
            snapshotFlow {
                listState.layoutInfo.visibleItemsInfo
                    .map { it.index }
                    .filter { it in 1..chunks.size }
                    .maxOrNull()
            }.distinctUntilChanged().collect { maxIndex ->
                if (maxIndex != null) {
                    val chunk = chunks[maxIndex - 1]
                    currentOrdinal = chunk.lastOrdinal
                    if (userScrolled) {
                        val last = chunk.ayahs.last()
                        pendingLastPosition = last.surah to last.ayah
                    }
                    if (userScrolled && !wirdReported && wirdEndOrdinal != null &&
                        chunk.lastOrdinal >= wirdEndOrdinal - 1
                    ) {
                        wirdReported = true
                        onAdvanceKhatma(wirdEndOrdinal - 1)
                    }
                }
            }
        }

        // Reading font size is independent of the app-wide font
        // scale: pin fontScale to 1 inside the page so A-/A+ mean
        // exactly what they say.
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, 1f)
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.5.dp, ornament.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                            .background(ornament.copy(alpha = if (night) 0.10f else 0.08f))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "۞ سورة ${meta.name} ۞",
                            color = ink,
                            fontFamily = quranFont,
                            fontSize = 26.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        "${if (meta.meccan) "مكية" else "مدنية"} · آياتها ${arabicDigits(meta.ayahCount)}",
                        color = ornament,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    val bas = basmala
                    if (bas != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            bas,
                            color = ink,
                            fontFamily = quranFont,
                            fontSize = (fontSize + 2).sp,
                            lineHeight = ((fontSize + 2) * 1.9f).sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            itemsIndexed(chunks, key = { _, chunk -> chunk.firstOrdinal }) { _, chunk ->
                val annotated = remember(chunk, highlightAyah, fontSize, night) {
                    buildAnnotatedString {
                        chunk.ayahs.forEach { ayah ->
                            val start = length
                            append(ayah.text)
                            if (ayah.ayah == highlightAyah) {
                                addStyle(
                                    SpanStyle(
                                        background = ornament.copy(alpha = 0.30f),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    start, length
                                )
                            }
                            withStyle(
                                SpanStyle(
                                    color = ornament,
                                    fontSize = (fontSize * 0.72f).sp
                                )
                            ) {
                                append(" ﴿${arabicDigits(ayah.ayah)}﴾ ")
                            }
                        }
                    }
                }
                Text(
                    text = annotated,
                    color = ink,
                    fontFamily = quranFont,
                    fontSize = fontSize.sp,
                    lineHeight = (fontSize * 1.95f).sp,
                    textAlign = TextAlign.Justify,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item(key = "footer") {
                Column(modifier = Modifier.padding(vertical = 18.dp)) {
                    if (settings.quranKhatmaId > 0L && !settings.quranKhatmaCompleted) {
                        ReaderWideButton(
                            "علّم تقدّم الختمة لحد آخر آية شايفها (+${QuranKhatma.WIRD_POINTS} لورد اليوم)",
                            ink, ornament
                        ) {
                            onAdvanceKhatma(currentOrdinal)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (surah > 1) {
                            Box(modifier = Modifier.weight(1f)) {
                                ReaderWideButton(
                                    "› سورة ${QuranMeta.surah(surah - 1).name}",
                                    ink, ornament
                                ) { onOpenSurah(surah - 1, 1) }
                            }
                        }
                        if (surah < 114) {
                            Box(modifier = Modifier.weight(1f)) {
                                ReaderWideButton(
                                    "سورة ${QuranMeta.surah(surah + 1).name} ‹",
                                    ink, ornament
                                ) { onOpenSurah(surah + 1, 1) }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        "صدق الله العظيم",
                        color = ornament,
                        fontFamily = quranFont,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        }
        }
    }
}

private fun chunkAyahs(ayahs: List<QuranAyah>): List<AyahChunk> {
    val chunks = ArrayList<AyahChunk>()
    var current = ArrayList<QuranAyah>()
    var chars = 0
    for (ayah in ayahs) {
        val pageBreak = current.isNotEmpty() &&
            QuranMeta.pageOfOrdinal(ayah.ordinal) !=
            QuranMeta.pageOfOrdinal(current.first().ordinal)
        if (current.isNotEmpty() &&
            (pageBreak || current.size >= 4 || chars + ayah.text.length > 750)
        ) {
            chunks.add(AyahChunk(current))
            current = ArrayList()
            chars = 0
        }
        current.add(ayah)
        chars += ayah.text.length
    }
    if (current.isNotEmpty()) chunks.add(AyahChunk(current))
    return chunks
}

@Composable
private fun ReaderToolButton(
    label: String,
    ink: Color,
    ornament: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, ornament.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

@Composable
private fun ReaderWideButton(
    label: String,
    ink: Color,
    ornament: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, ornament.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .background(ornament.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
    }
}
