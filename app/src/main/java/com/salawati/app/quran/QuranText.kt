package com.salawati.app.quran

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import java.io.File

data class QuranAyah(
    val surah: Int,
    val ayah: Int,
    val ordinal: Int,
    val text: String
)

data class QuranSearchHit(
    val ayah: QuranAyah,
    /** Character range inside [QuranAyah.text] that matched. */
    val matchStart: Int,
    val matchEnd: Int
)

/**
 * The full Uthmani Quran text, bundled offline in
 * assets/quran/quran-uthmani.txt (Tanzil Project v1.1, CC BY 3.0,
 * verbatim with its notice at the top of the file; source shown in
 * the mushaf screen with a link to tanzil.net). Loaded once, lazily,
 * off the main thread by callers.
 */
object QuranText {
    @Volatile
    private var ayahs: List<QuranAyah>? = null

    @Volatile
    private var basmalas: Map<Int, String> = emptyMap()

    @Volatile
    private var normalized: List<String>? = null

    fun isLoaded(): Boolean = ayahs != null

    /** Loads (once) and returns all 6236 ayahs in order. Blocking IO. */
    fun load(context: Context): List<QuranAyah> {
        ayahs?.let { return it }
        synchronized(this) {
            ayahs?.let { return it }
            val list = ArrayList<QuranAyah>(QuranMeta.TOTAL_AYAHS)
            val bas = HashMap<Int, String>()
            try {
                context.applicationContext.assets
                    .open("quran/quran-uthmani.txt")
                    .bufferedReader(Charsets.UTF_8)
                    .useLines { lines ->
                        for (line in lines) {
                            when {
                                line.startsWith("A|") -> {
                                    val p1 = line.indexOf('|', 2)
                                    val p2 = if (p1 > 0) line.indexOf('|', p1 + 1) else -1
                                    if (p1 > 0 && p2 > p1) {
                                        val surah = line.substring(2, p1).toIntOrNull() ?: continue
                                        val ayah = line.substring(p1 + 1, p2).toIntOrNull() ?: continue
                                        list.add(
                                            QuranAyah(
                                                surah = surah,
                                                ayah = ayah,
                                                ordinal = QuranMeta.ordinalOf(surah, ayah),
                                                text = line.substring(p2 + 1)
                                            )
                                        )
                                    }
                                }
                                line.startsWith("B|") -> {
                                    val p1 = line.indexOf('|', 2)
                                    if (p1 > 0) {
                                        val surah = line.substring(2, p1).toIntOrNull()
                                        if (surah != null) {
                                            bas[surah] = line.substring(p1 + 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
            } catch (_: Throwable) {
                // Asset missing/corrupt: return what we have; the UI
                // shows an honest empty state instead of crashing.
            }
            list.sortBy { it.ordinal }
            basmalas = bas
            ayahs = list
            return list
        }
    }

    /** Basmala shown before a surah (null for Al-Fatiha and At-Tawba). */
    fun basmala(context: Context, surah: Int): String? {
        load(context)
        return basmalas[surah]
    }

    fun ayahsOfSurah(context: Context, surah: Int): List<QuranAyah> =
        load(context).filter { it.surah == surah }

    /**
     * Diacritic-insensitive search: «الرحمن» and «اياك نعبد» find their
     * ayahs without typing any tashkeel. At most [limit] hits, in
     * Quran order, each with the matched range in the original text.
     */
    fun search(context: Context, rawQuery: String, limit: Int = 100): List<QuranSearchHit> {
        val query = normalize(rawQuery).trim()
        if (query.length < 2) return emptyList()
        val all = load(context)
        val norm = normalized ?: synchronized(this) {
            normalized ?: all.map { normalize(it.text) }.also { normalized = it }
        }
        val hits = ArrayList<QuranSearchHit>()
        for (i in all.indices) {
            val idx = norm[i].indexOf(query)
            if (idx < 0) continue
            val (mapped, map) = normalizeWithMap(all[i].text)
            val start = if (idx < map.size) map[idx] else 0
            val endIdx = idx + query.length - 1
            val end = if (endIdx < map.size) {
                (map[endIdx] + 1).coerceAtMost(all[i].text.length)
            } else {
                all[i].text.length
            }
            hits.add(QuranSearchHit(all[i], start, end.coerceAtLeast(start)))
            if (hits.size >= limit) break
        }
        return hits
    }

    /**
     * Arabic normalization for search: strips tashkeel, tatweel and
     * Quranic annotation marks, unifies alef/hamza/ya/ta-marbuta forms.
     */
    fun normalize(s: String): String = normalizeWithMap(s).first

    /** Normalized text plus, per normalized char, its original index. */
    fun normalizeWithMap(s: String): Pair<String, IntArray> {
        val out = StringBuilder(s.length)
        val map = ArrayList<Int>(s.length)
        for (i in s.indices) {
            val c = s[i]
            val mapped: Char? = when {
                c in '\u064B'..'\u065F' -> null // harakat + shadda etc.
                c == '\u0670' -> null // superscript alef
                c == '\u0640' -> null // tatweel
                c in '\u06D6'..'\u06ED' -> null // Quranic marks (pause, sajda…)
                c in '\u08E3'..'\u08FF' -> null // extended Quranic marks
                c == 'ٱ' || c == 'إ' || c == 'أ' || c == 'آ' -> 'ا'
                c == 'ؤ' -> 'و'
                c == 'ئ' || c == 'ى' -> 'ي'
                c == 'ة' -> 'ه'
                else -> c
            }
            if (mapped != null) {
                out.append(mapped)
                map.add(i)
            }
        }
        return out.toString() to map.toIntArray()
    }
}

/**
 * Amiri Quran (SIL OFL 1.1, aliftype/amiri v1.003) — a Quranic Naskh
 * face that renders Uthmani marks correctly. The snapshot push is
 * text-only, so the TTF travels Base64 in assets and is decoded to
 * cache once; the OFL text ships beside it in assets/quran/.
 */
@Composable
fun rememberQuranFontFamily(): FontFamily {
    val context = LocalContext.current
    return remember(context) {
        try {
            val file = File(context.cacheDir, "amiri-quran-v1003.ttf")
            if (!file.exists() || file.length() == 0L) {
                val b64 = context.assets.open("quran/amiri-quran.ttf.b64")
                    .bufferedReader(Charsets.US_ASCII)
                    .readText()
                    .filter { !it.isWhitespace() }
                file.writeBytes(Base64.decode(b64, Base64.DEFAULT))
            }
            FontFamily(Font(file, FontWeight.Normal))
        } catch (_: Throwable) {
            FontFamily.Serif
        }
    }
}
