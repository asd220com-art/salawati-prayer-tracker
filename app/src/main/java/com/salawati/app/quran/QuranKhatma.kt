package com.salawati.app.quran

import com.salawati.app.model.AppSettings
import com.salawati.app.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

/**
 * Khatma / daily-wird maths (v4.37), derived only from the persisted
 * settings + today's date key, so the mushaf screen, home card,
 * statistics, assistant and reminder all agree. Progress is a 0-based
 * ayah ordinal (the next ayah to read); the wird is computed in ayahs
 * and shown to the user in Madinah-mushaf pages as well.
 */
data class KhatmaInfo(
    val active: Boolean,
    val completed: Boolean,
    val days: Int,
    val totalAyahs: Int,
    val readAyahs: Int,
    val remainingAyahs: Int,
    val percent: Int,
    val perDayAyahs: Int,
    /** 0-based day index inside the khatma (0 = start day). */
    val elapsedDays: Int,
    /** Ordinal range of today's wird: [wirdStartOrdinal, wirdEndOrdinal). */
    val wirdStartOrdinal: Int,
    val wirdEndOrdinal: Int,
    val wirdDoneToday: Boolean,
    val wirdPages: Int,
    val remainingPages: Int,
    val expectedFinishDateKey: String,
    val daysLeft: Int
) {
    /** Madinah page where today's wird starts (1..604). */
    val wirdStartPage: Int
        get() = QuranMeta.pageOfOrdinal(
            wirdStartOrdinal.coerceAtMost(QuranMeta.TOTAL_AYAHS - 1)
        )

    /** Madinah page where today's wird ends (1..604). */
    val wirdEndPage: Int
        get() = QuranMeta.pageOfOrdinal(
            (wirdEndOrdinal - 1).coerceIn(0, QuranMeta.TOTAL_AYAHS - 1)
        )

    val expectedFinishKey: String get() = expectedFinishDateKey
}

object QuranKhatma {
    const val WIRD_POINTS = 50
    const val KHATMA_POINTS = 1000

    fun info(settings: AppSettings, todayKey: String): KhatmaInfo? {
        if (settings.quranKhatmaId <= 0L || settings.quranKhatmaDays <= 0 ||
            settings.quranKhatmaStartDate.isBlank()
        ) {
            return null
        }
        val start = settings.quranKhatmaStartOrdinal.coerceIn(0, QuranMeta.TOTAL_AYAHS)
        val progress = settings.quranKhatmaProgressOrdinal
            .coerceIn(start, QuranMeta.TOTAL_AYAHS)
        val total = (QuranMeta.TOTAL_AYAHS - start).coerceAtLeast(1)
        val read = progress - start
        val perDay = ceil(total.toDouble() / settings.quranKhatmaDays).toInt()
            .coerceAtLeast(1)
        val elapsed = daysBetween(settings.quranKhatmaStartDate, todayKey)
            .coerceAtLeast(0)
        val wirdTarget = minOf(
            QuranMeta.TOTAL_AYAHS,
            start + perDay * (elapsed + 1)
        )
        val wirdStart = maxOf(progress, minOf(wirdTarget, start + perDay * elapsed))
        val completed = settings.quranKhatmaCompleted || progress >= QuranMeta.TOTAL_AYAHS
        val wirdDone = completed || progress >= wirdTarget ||
            settings.quranWirdDoneDates.contains(todayKey)
        val wirdPages = if (wirdEndPage(wirdTarget) >= wirdStartPage(wirdStart)) {
            wirdEndPage(wirdTarget) - wirdStartPage(wirdStart) + 1
        } else {
            0
        }
        val remainingPages = if (progress >= QuranMeta.TOTAL_AYAHS) {
            0
        } else {
            QuranMeta.TOTAL_PAGES - QuranMeta.pageOfOrdinal(progress) + 1
        }
        return KhatmaInfo(
            active = !completed,
            completed = completed,
            days = settings.quranKhatmaDays,
            totalAyahs = total,
            readAyahs = read,
            remainingAyahs = QuranMeta.TOTAL_AYAHS - progress,
            percent = (read * 100 / total).coerceIn(0, 100),
            perDayAyahs = perDay,
            elapsedDays = elapsed,
            wirdStartOrdinal = wirdStart,
            wirdEndOrdinal = wirdTarget,
            wirdDoneToday = wirdDone,
            wirdPages = wirdPages,
            remainingPages = remainingPages,
            expectedFinishDateKey = DateUtils.addDaysToKey(
                settings.quranKhatmaStartDate,
                settings.quranKhatmaDays - 1
            ),
            daysLeft = (settings.quranKhatmaDays - elapsed).coerceAtLeast(0)
        )
    }

    private fun wirdStartPage(ordinal: Int): Int =
        QuranMeta.pageOfOrdinal(ordinal.coerceAtMost(QuranMeta.TOTAL_AYAHS - 1))

    private fun wirdEndPage(endOrdinalExclusive: Int): Int =
        QuranMeta.pageOfOrdinal(
            (endOrdinalExclusive - 1).coerceIn(0, QuranMeta.TOTAL_AYAHS - 1)
        )

    /** Whole days from [fromKey] to [toKey] (yyyy-MM-dd), DST-proof. */
    fun daysBetween(fromKey: String, toKey: String): Int {
        val from = parseDay(fromKey) ?: return 0
        val to = parseDay(toKey) ?: return 0
        return ((to - from) / 86_400_000L).toInt()
    }

    private fun parseDay(key: String): Long? = try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        fmt.parse(key)?.time
    } catch (_: Throwable) {
        null
    }

    /** Arabic label for an ordinal range, e.g. «البقرة ١٤٢ – آل عمران ٥». */
    fun rangeLabel(startOrdinal: Int, endOrdinalExclusive: Int): String {
        if (endOrdinalExclusive <= startOrdinal) return "تم ورد النهاردة ✓"
        val (s1, a1) = QuranMeta.positionOf(startOrdinal)
        val (s2, a2) = QuranMeta.positionOf(endOrdinalExclusive - 1)
        return if (s1 == s2) {
            "سورة ${QuranMeta.surah(s1).name} من الآية $a1 لحد الآية $a2"
        } else {
            "من ${QuranMeta.labelOf(s1, a1)} لحد ${QuranMeta.labelOf(s2, a2)}"
        }
    }

    /** Next daily reminder moment label helper (HH:mm already stored). */
    fun reminderLabel(settings: AppSettings): String =
        if (settings.quranReminderEnabled) {
            "تذكير الورد شغال الساعة ${settings.quranReminderTime}"
        } else {
            "تذكير الورد مقفول"
        }

}
