package com.salawati.app.util

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

object DateUtils {
    val DAYS_AR = arrayOf(
        "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )
    val MONTHS_AR = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    val HMONTHS_AR = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun todayKey(): String = keyOf(todayCalendar())

    fun todayCalendar(): Calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun keyOf(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun parseKey(key: String): Calendar {
        val parts = key.split("-")
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, parts[0].toInt())
            set(Calendar.MONTH, parts[1].toInt() - 1)
            set(Calendar.DAY_OF_MONTH, parts[2].toInt())
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun addDays(cal: Calendar, days: Int): Calendar {
        return (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, days)
        }
    }

    fun addDaysToKey(key: String, days: Int): String = keyOf(addDays(parseKey(key), days))

    fun daysBetween(startKey: String, endKey: String): Int {
        val c1 = parseKey(startKey)
        val c2 = parseKey(endKey)
        val utc1 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(c1.get(Calendar.YEAR), c1.get(Calendar.MONTH), c1.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        val utc2 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(c2.get(Calendar.YEAR), c2.get(Calendar.MONTH), c2.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
        return ((utc2 - utc1) / 86_400_000L).toInt()
    }

    fun nowTimestamp(): String {
        val c = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d %02d:%02d:%02d",
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH),
            c.get(Calendar.HOUR_OF_DAY),
            c.get(Calendar.MINUTE),
            c.get(Calendar.SECOND)
        )
    }

    fun gregText(key: String): String {
        val c = parseKey(key)
        val dayName = DAYS_AR[c.get(Calendar.DAY_OF_WEEK) - 1]
        val dayNum = c.get(Calendar.DAY_OF_MONTH)
        val monthName = MONTHS_AR[c.get(Calendar.MONTH)]
        val year = c.get(Calendar.YEAR)
        return "$dayName، $dayNum $monthName $year"
    }

    fun dayNameShort(key: String): String {
        val c = parseKey(key)
        return DAYS_AR[c.get(Calendar.DAY_OF_WEEK) - 1]
    }

    fun dayNumber(key: String): Int = parseKey(key).get(Calendar.DAY_OF_MONTH)

    /**
     * Uses Android's built-in Umm al-Qura calendar (API 24+ via android.icu.util.IslamicCalendar)
     * with the tabular fallback from the original HTML app.
     */
    fun hijriText(key: String): String {
        val c = parseKey(key)
        return try {
            val cal = android.icu.util.IslamicCalendar()
            cal.calculationType = android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            cal.set(
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
            )
            val hYear = cal.get(android.icu.util.Calendar.YEAR)
            val hMonth = cal.get(android.icu.util.Calendar.MONTH)
            val hDay = cal.get(android.icu.util.Calendar.DAY_OF_MONTH)
            if (hYear in 1300..1699 && hMonth in 0..11) {
                "$hDay ${HMONTHS_AR[hMonth]} $hYear هـ"
            } else {
                hijriManual(c)
            }
        } catch (_: Throwable) {
            hijriManual(c)
        }
    }

    private fun hijriManual(c: Calendar): String {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        }
        val jd = floor(utc.timeInMillis.toDouble() / 86_400_000.0).toLong() + 2_440_589L
        var l = jd - 1_948_440L + 10_632L
        val n = (l - 1L) / 10_631L
        l = l - 10_631L * n + 354L
        val j = ((10_985L - l) / 5_316L) * ((50L * l) / 17_719L) +
            (l / 5_670L) * ((43L * l) / 15_238L)
        l = l - ((30L - j) / 15L) * ((17_719L * j) / 50L) -
            (j / 16L) * ((15_238L * j) / 43L) + 29L
        val m = (24L * l) / 709L
        val dd = l - (709L * m) / 24L
        val y = 30L * n + j - 30L
        val monthIdx = (m.toInt() - 1).coerceIn(0, 11)
        return "$dd ${HMONTHS_AR[monthIdx]} $y هـ"
    }
}
