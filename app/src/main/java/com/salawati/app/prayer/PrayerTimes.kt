package com.salawati.app.prayer

import com.salawati.app.model.AppSettings
import com.salawati.app.model.Prayer
import com.salawati.app.util.DateUtils
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline prayer-time calculation, Egyptian General Authority of Survey method
 * (Fajr 19.5°, Isha 17.5°, Asr shadow factor 1), PrayTimes-style solar math.
 */
data class DayTimes(
    val dateKey: String,
    val fajr: Long,
    val sunrise: Long,
    val dhuhr: Long,
    val asr: Long,
    val maghrib: Long,
    val isha: Long
) {
    fun timeOf(prayer: Prayer): Long = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }
}

data class NextPrayer(
    val prayer: Prayer,
    val atMillis: Long,
    val previousMillis: Long,
    val isTomorrow: Boolean
)

object PrayerTimes {
    private const val FAJR_ANGLE = 19.5
    private const val ISHA_ANGLE = 17.5

    fun forDate(dateKey: String, lat: Double, lon: Double): DayTimes {
        val cal = DateUtils.parseKey(dateKey)
        val tzHours = TimeZone.getDefault().getOffset(cal.timeInMillis) / 3_600_000.0
        val jDate = julian(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)) - lon / (15.0 * 24.0)

        fun sunPosition(jd: Double): Pair<Double, Double> {
            val d = jd - 2451545.0
            val g = fixAngle(357.529 + 0.98560028 * d)
            val q = fixAngle(280.459 + 0.98564736 * d)
            val l = fixAngle(q + 1.915 * sin(deg(g)) + 0.020 * sin(deg(2 * g)))
            val e = 23.439 - 0.00000036 * d
            val ra = fixHour(rad(atan2(cos(deg(e)) * sin(deg(l)), cos(deg(l)))) / 15.0)
            val decl = rad(asin(sin(deg(e)) * sin(deg(l))))
            val eqt = q / 15.0 - ra
            return decl to eqt
        }

        fun midDay(t: Double): Double {
            val eqt = sunPosition(jDate + t).second
            return fixHour(12.0 - eqt)
        }

        fun angleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val decl = sunPosition(jDate + t).first
            val noon = midDay(t)
            val cosH = (-sin(deg(angle)) - sin(deg(decl)) * sin(deg(lat))) /
                (cos(deg(decl)) * cos(deg(lat)))
            val h = rad(acos(cosH.coerceIn(-1.0, 1.0))) / 15.0
            return if (ccw) noon - h else noon + h
        }

        fun asrTime(t: Double): Double {
            val decl = sunPosition(jDate + t).first
            val angle = -rad(atan(1.0 / (1.0 + tan(deg(kotlin.math.abs(lat - decl))))))
            return angleTime(angle, t, false)
        }

        // initial guesses (fraction of day)
        var fajr = angleTime(FAJR_ANGLE, 5.0 / 24, true)
        var sunrise = angleTime(0.833, 6.0 / 24, true)
        var dhuhr = midDay(12.0 / 24)
        var asr = asrTime(13.0 / 24)
        var maghrib = angleTime(0.833, 18.0 / 24, false)
        var isha = angleTime(ISHA_ANGLE, 18.0 / 24, false)

        // one refinement pass
        fajr = angleTime(FAJR_ANGLE, fajr / 24, true)
        sunrise = angleTime(0.833, sunrise / 24, true)
        dhuhr = midDay(dhuhr / 24)
        asr = asrTime(asr / 24)
        maghrib = angleTime(0.833, maghrib / 24, false)
        isha = angleTime(ISHA_ANGLE, isha / 24, false)

        val adjust = tzHours - lon / 15.0
        fun toMillis(hours: Double): Long {
            // Second precision (v4.34): times used to be rounded to
            // the whole minute, so the adhan could fire up to 30s
            // away from the computed moment and never matched a
            // mosque clock to the second.
            val h = fixHour(hours + adjust)
            val c = DateUtils.parseKey(dateKey)
            val totalSeconds = floor(h * 3600.0 + 0.5).toInt()
            c.set(Calendar.HOUR_OF_DAY, (totalSeconds / 3600) % 24)
            c.set(Calendar.MINUTE, (totalSeconds / 60) % 60)
            c.set(Calendar.SECOND, totalSeconds % 60)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }

        return DayTimes(
            dateKey = dateKey,
            fajr = toMillis(fajr),
            sunrise = toMillis(sunrise),
            dhuhr = toMillis(dhuhr),
            asr = toMillis(asr),
            maghrib = toMillis(maghrib),
            isha = toMillis(isha)
        )
    }

    /**
     * Settings-aware day times: when manual times are enabled, each prayer
     * with a valid "HH:mm" entry in [AppSettings.manualTimes] uses that clock
     * time on [dateKey]; prayers without a manual entry (and sunrise) keep
     * the location-based calculation.
     */
    fun forDate(dateKey: String, settings: AppSettings): DayTimes {
        val computed = forDate(dateKey, settings.locationLat, settings.locationLon)
        val base = if (!settings.manualTimesEnabled || settings.manualTimes.isEmpty()) {
            computed
        } else {
            fun manual(prayer: Prayer, fallback: Long): Long {
                val hm = parseHhMm(settings.manualTimes[prayer.id]) ?: return fallback
                return millisAt(dateKey, hm.first, hm.second)
            }
            computed.copy(
                fajr = manual(Prayer.FAJR, computed.fajr),
                dhuhr = manual(Prayer.DHUHR, computed.dhuhr),
                asr = manual(Prayer.ASR, computed.asr),
                maghrib = manual(Prayer.MAGHRIB, computed.maghrib),
                isha = manual(Prayer.ISHA, computed.isha)
            )
        }
        // User's seconds trim (v4.34) so the adhan matches his mosque.
        val offsetMs = settings.prayerTimeOffsetSeconds.coerceIn(-300, 300) * 1000L
        if (offsetMs == 0L) return base
        return base.copy(
            fajr = base.fajr + offsetMs,
            dhuhr = base.dhuhr + offsetMs,
            asr = base.asr + offsetMs,
            maghrib = base.maghrib + offsetMs,
            isha = base.isha + offsetMs
        )
    }

    /** Parses "HH:mm" (24h) into (hour, minute), or null when invalid. */
    fun parseHhMm(value: String?): Pair<Int, Int>? {
        if (value.isNullOrBlank()) return null
        val parts = value.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    /** Formats (hour, minute) as zero-padded 24h "HH:mm". */
    fun formatHhMm(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    /** "HH:mm" (24h) of an epoch-millis instant, for seeding manual times. */
    fun hhMmOf(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return formatHhMm(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    /** Epoch millis of [hour]:[minute] on the day named by [dateKey]. */
    fun millisAt(dateKey: String, hour: Int, minute: Int): Long {
        val c = DateUtils.parseKey(dateKey)
        c.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        c.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun next(today: DayTimes, tomorrow: DayTimes, yesterday: DayTimes, now: Long): NextPrayer {
        val entries = Prayer.entries.map { it to today.timeOf(it) }
        for ((idx, e) in entries.withIndex()) {
            if (now < e.second) {
                val prev = if (idx == 0) yesterday.isha else entries[idx - 1].second
                return NextPrayer(e.first, e.second, prev, false)
            }
        }
        return NextPrayer(Prayer.FAJR, tomorrow.fajr, today.isha, true)
    }

    fun formatTime(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        var h = c.get(Calendar.HOUR_OF_DAY)
        val m = c.get(Calendar.MINUTE)
        val suffix = if (h < 12) "ص" else "م"
        h %= 12
        if (h == 0) h = 12
        return String.format(Locale.US, "%02d:%02d %s", h, m, suffix)
    }

    /** Like [formatTime] but with seconds, e.g. "05:13:24 ص". */
    fun formatTimeWithSeconds(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        var h = c.get(Calendar.HOUR_OF_DAY)
        val m = c.get(Calendar.MINUTE)
        val s = c.get(Calendar.SECOND)
        val suffix = if (h < 12) "ص" else "م"
        h %= 12
        if (h == 0) h = 12
        return String.format(Locale.US, "%02d:%02d:%02d %s", h, m, s, suffix)
    }

    fun formatCountdown(diffMillis: Long): String {
        val totalSec = (diffMillis / 1000).coerceAtLeast(0)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) {
            String.format(Locale.US, "يتبقى %d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "يتبقى %02d:%02d", m, s)
        }
    }

    /** Bearing to the Kaaba in degrees from north. */
    fun qiblaBearing(lat: Double, lon: Double): Double {
        val kaabaLat = 21.4225
        val kaabaLon = 39.8262
        val dLon = deg(kaabaLon - lon)
        val y = sin(dLon)
        val x = cos(deg(lat)) * tan(deg(kaabaLat)) - sin(deg(lat)) * cos(dLon)
        return fixAngle(rad(atan2(y, x)))
    }

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun deg(d: Double): Double = d * PI / 180.0
    private fun rad(r: Double): Double = r * 180.0 / PI

    private fun fixAngle(a: Double): Double {
        var x = a % 360.0
        if (x < 0) x += 360.0
        return x
    }

    private fun fixHour(h: Double): Double {
        var x = h % 24.0
        if (x < 0) x += 24.0
        return x
    }
}
