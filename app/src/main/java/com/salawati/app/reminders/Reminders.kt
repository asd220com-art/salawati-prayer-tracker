package com.salawati.app.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.salawati.app.MainActivity
import com.salawati.app.R
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppSettings
import com.salawati.app.model.CustomReminder
import com.salawati.app.model.Prayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.util.DateUtils
import com.salawati.app.widget.ZadWidgetProvider
import java.util.Calendar

object ReminderScheduler {
    const val ACTION_ADHAN = "com.salawati.app.ADHAN"
    const val ACTION_PRE_PRAYER = "com.salawati.app.PRE_PRAYER_REMINDER"
    const val ACTION_SALAWAT = "com.salawati.app.SALAWAT"
    const val ACTION_ADHKAR = "com.salawati.app.ADHKAR_REMINDER"
    const val ACTION_WEEKLY = "com.salawati.app.WEEKLY_SUMMARY"
    const val ACTION_WIRD = "com.salawati.app.WIRD_REMINDER"
    const val ACTION_KAHF = "com.salawati.app.KAHF_REMINDER"
    const val ACTION_CUSTOM = "com.salawati.app.CUSTOM_REMINDER"
    const val ACTION_STOP_ADHAN = "com.salawati.app.STOP_ADHAN"
    const val ACTION_IQAMA = "com.salawati.app.IQAMA"
    const val ACTION_QURAN_WIRD = "com.salawati.app.QURAN_WIRD_REMINDER"
    const val EXTRA_PRAYER = "prayer_id"
    const val EXTRA_TRIGGER_AT = "trigger_at"
    const val EXTRA_PRAYER_AT = "prayer_at"
    const val EXTRA_KIND = "kind"
    const val EXTRA_CUSTOM_ID = "custom_id"

    // Request-code ranges (all unique; notification ids use 3xxx/4xxx below):
    //   adhan 1000..1004, salawat 2000, adhkar 2100/2101, weekly 2200,
    //   wird 2300/2301, kahf 2400, custom 10000..10999 (derived from id).
    private const val REQ_ADHAN_BASE = 1000
    private const val REQ_PRE_PRAYER_BASE = 1100
    private const val REQ_IQAMA_BASE = 1200
    private const val REQ_SALAWAT = 2000
    private const val REQ_ADHKAR_MORNING = 2100
    private const val REQ_ADHKAR_EVENING = 2101
    private const val REQ_WEEKLY = 2200
    private const val REQ_WIRD_MORNING = 2300
    private const val REQ_WIRD_EVENING = 2301
    private const val REQ_KAHF = 2400
    private const val REQ_QURAN_WIRD = 2500
    private const val REQ_CUSTOM_BASE = 10000
    private const val REQ_CUSTOM_SPAN = 1000

    /** Stable request code for a custom reminder, derived from its id. */
    fun customRequestCode(id: String): Int =
        REQ_CUSTOM_BASE + ((id.hashCode() and Int.MAX_VALUE) % REQ_CUSTOM_SPAN)

    fun scheduleAll(context: Context) {
        val settings = try {
            PrayerStorage(context).load().payload.settings
        } catch (_: Throwable) {
            AppSettings()
        }
        scheduleAll(context, settings)
    }

    fun scheduleAll(context: Context, settings: AppSettings) {
        // A pre-adhan volume level left saved by a killed process
        // goes back now, unless an adhan is sounding (v4.36).
        AdhanPlayback.restoreStaleAlarmVolume(context)
        ensureChannels(context)
        scheduleAdhan(context, settings)
        schedulePrePrayer(context, settings)
        scheduleIqama(context, settings)
        scheduleSalawat(context, settings)
        scheduleAdhkar(context, settings)
        scheduleWird(context, settings)
        scheduleQuranWird(context, settings)
        scheduleKahf(context, settings)
        scheduleCustom(context, settings)
        scheduleWeekly(context, settings)
        // Keep the home-screen widget in step with the new settings/times.
        ZadWidgetProvider.refreshAll(context, settings)
    }

    private fun alarmManager(context: Context): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun setAlarm(
        context: Context,
        triggerAt: Long,
        pending: PendingIntent,
        alarmClock: Boolean = false
    ) {
        // Never arm an alarm in the past: Android would deliver it
        // immediately, which is how stale adhans used to burst out
        // one after another when the app was opened late.
        if (triggerAt <= System.currentTimeMillis() + 250L) return
        val am = alarmManager(context)
        if (alarmClock) {
            // Prayer alarms (adhan / pre-prayer / iqama) ride
            // setAlarmClock: exact and doze-exempt like a clock alarm,
            // so the system cannot defer the adhan past the receiver's
            // 2-minute anti-burst guard and silently drop it while the
            // iqama minutes later still fires (ALaa, v4.24).
            try {
                val showIntent = PendingIntent.getActivity(
                    context, 1950,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, showIntent), pending
                )
                return
            } catch (_: Throwable) {
                // Fall through to exact/inexact below.
            }
        }
        try {
            val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (_: Throwable) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } catch (_: Throwable) {
            }
        }
    }

    private fun broadcast(
        context: Context,
        action: String,
        requestCode: Int,
        extras: Map<String, String> = emptyMap(),
        triggerAt: Long = 0L,
        prayerAt: Long = 0L
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            extras.forEach { (k, v) -> putExtra(k, v) }
            if (triggerAt > 0L) putExtra(EXTRA_TRIGGER_AT, triggerAt)
            if (prayerAt > 0L) putExtra(EXTRA_PRAYER_AT, prayerAt)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleAdhan(context: Context, settings: AppSettings) {
        val now = System.currentTimeMillis()
        val todayKey = DateUtils.todayKey()
        // Settings-aware times: manual times win when enabled.
        val today = PrayerTimes.forDate(todayKey, settings)
        val tomorrow by lazy {
            PrayerTimes.forDate(DateUtils.addDaysToKey(todayKey, 1), settings)
        }
        // Schedule the next occurrence of each prayer (today or tomorrow).
        Prayer.entries.forEachIndexed { idx, prayer ->
            var at = today.timeOf(prayer)
            if (at <= now) at = tomorrow.timeOf(prayer)
            // The intended trigger time rides inside the intent so the
            // receiver can tell a punctual adhan from one the system
            // deferred (Doze / battery / inexact alarm) and delivered
            // late, e.g. when the app is opened hours later.
            val pending = broadcast(
                context, ACTION_ADHAN, REQ_ADHAN_BASE + idx,
                mapOf(EXTRA_PRAYER to prayer.id),
                triggerAt = at
            )
            if (!settings.prayerNotificationsEnabled || !settings.adhanOn(prayer.id)) {
                alarmManager(context).cancel(pending)
                return@forEachIndexed
            }
            setAlarm(context, at, pending, alarmClock = true)
        }
    }

    /**
     * «اقترب وقت الصلاة»: one alarm per prayer, [prePrayerReminderMinutes]
     * before its time (manual times win, like the adhan). Respects the
     * master prayer-notifications switch and each prayer's adhan switch.
     * Never armed in the past, so a passed prayer cannot burst late.
     */
    fun schedulePrePrayer(context: Context, settings: AppSettings) {
        val now = System.currentTimeMillis()
        val todayKey = DateUtils.todayKey()
        val today = PrayerTimes.forDate(todayKey, settings)
        val tomorrow by lazy {
            PrayerTimes.forDate(DateUtils.addDaysToKey(todayKey, 1), settings)
        }
        val beforeMs = settings.prePrayerReminderMinutes.coerceIn(1, 60) * 60_000L
        Prayer.entries.forEachIndexed { idx, prayer ->
            var prayerAt = today.timeOf(prayer)
            if (prayerAt - beforeMs <= now) prayerAt = tomorrow.timeOf(prayer)
            val at = prayerAt - beforeMs
            val pending = broadcast(
                context, ACTION_PRE_PRAYER, REQ_PRE_PRAYER_BASE + idx,
                mapOf(EXTRA_PRAYER to prayer.id),
                triggerAt = at, prayerAt = prayerAt
            )
            if (!settings.prePrayerReminderEnabled ||
                !settings.prayerNotificationsEnabled || !settings.adhanOn(prayer.id)
            ) {
                alarmManager(context).cancel(pending)
                return@forEachIndexed
            }
            setAlarm(context, at, pending, alarmClock = true)
        }
    }

    /**
     * «إقامة الصلاة»: one alarm per prayer, [iqamaDelayMinutes] after its
     * adhan time (manual times win, like the adhan). Respects the iqama
     * switch, the master prayer-notifications switch and each prayer's
     * adhan switch. Never armed in the past; the intended trigger rides
     * in the intent so a deferred delivery is dropped, never burst.
     */
    fun scheduleIqama(context: Context, settings: AppSettings) {
        val now = System.currentTimeMillis()
        val todayKey = DateUtils.todayKey()
        val today = PrayerTimes.forDate(todayKey, settings)
        val tomorrow by lazy {
            PrayerTimes.forDate(DateUtils.addDaysToKey(todayKey, 1), settings)
        }
        val delayMs = settings.iqamaDelayMinutes.coerceIn(1, 60) * 60_000L
        Prayer.entries.forEachIndexed { idx, prayer ->
            var prayerAt = today.timeOf(prayer)
            if (prayerAt + delayMs <= now) prayerAt = tomorrow.timeOf(prayer)
            val at = prayerAt + delayMs
            val pending = broadcast(
                context, ACTION_IQAMA, REQ_IQAMA_BASE + idx,
                mapOf(EXTRA_PRAYER to prayer.id),
                triggerAt = at, prayerAt = prayerAt
            )
            if (!settings.iqamaEnabled ||
                !settings.prayerNotificationsEnabled || !settings.adhanOn(prayer.id)
            ) {
                alarmManager(context).cancel(pending)
                return@forEachIndexed
            }
            setAlarm(context, at, pending, alarmClock = true)
        }
    }

    /**
     * The user's own pause window for the salawat reminder (v4.33):
     * off unless he turns it on, start/end picked by him, and the
     * window may cross midnight (23:00 -> 06:00). Equal start and end
     * means no pause, so a stray pick can never silence it all day.
     */
    fun salawatPausedAt(settings: AppSettings, atMillis: Long): Boolean {
        if (!settings.salawatPauseEnabled) return false
        val start = PrayerTimes.parseHhMm(settings.salawatPauseStart) ?: return false
        val end = PrayerTimes.parseHhMm(settings.salawatPauseEnd) ?: return false
        val startMin = start.first * 60 + start.second
        val endMin = end.first * 60 + end.second
        if (startMin == endMin) return false
        val cal = Calendar.getInstance().apply { timeInMillis = atMillis }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (startMin < endMin) {
            nowMin in startMin until endMin
        } else {
            nowMin >= startMin || nowMin < endMin
        }
    }

    /** First moment at/after [atMillis] that is outside the pause window. */
    private fun salawatResumeAt(settings: AppSettings, atMillis: Long): Long {
        if (!salawatPausedAt(settings, atMillis)) return atMillis
        val end = PrayerTimes.parseHhMm(settings.salawatPauseEnd) ?: return atMillis
        val cal = Calendar.getInstance().apply {
            timeInMillis = atMillis
            set(Calendar.HOUR_OF_DAY, end.first)
            set(Calendar.MINUTE, end.second)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= atMillis) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    fun scheduleSalawat(context: Context, settings: AppSettings) {
        if (!settings.salawatEnabled) {
            val pending = broadcast(context, ACTION_SALAWAT, REQ_SALAWAT)
            alarmManager(context).cancel(pending)
            return
        }
        val interval = settings.salawatIntervalMin.coerceIn(5, 240) * 60_000L
        // Inside the user's pause window the next sound waits for the
        // window to end instead of firing into it (v4.33); one alarm
        // only, so nothing stacks up or bursts afterwards.
        val at = salawatResumeAt(settings, System.currentTimeMillis() + interval)
        // Stamp the intended time so a system-deferred delivery can be
        // recognised and dropped instead of sounding late in a burst.
        val pending = broadcast(context, ACTION_SALAWAT, REQ_SALAWAT, triggerAt = at)
        setAlarm(context, at, pending)
    }

    /**
     * One-off salawat alarm at an exact moment (just after the
     * adhan ends, v4.36), still respecting the user's pause
     * window. When it fires and plays, the receiver re-arms the
     * normal interval from there.
     */
    fun scheduleSalawatAt(context: Context, settings: AppSettings, atMillis: Long) {
        if (!settings.salawatEnabled) return
        val at = salawatResumeAt(
            settings, atMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        )
        val pending = broadcast(context, ACTION_SALAWAT, REQ_SALAWAT, triggerAt = at)
        setAlarm(context, at, pending)
    }

    fun scheduleAdhkar(context: Context, settings: AppSettings) {
        val morning = broadcast(
            context, ACTION_ADHKAR, REQ_ADHKAR_MORNING, mapOf(EXTRA_KIND to "morning")
        )
        val evening = broadcast(
            context, ACTION_ADHKAR, REQ_ADHKAR_EVENING, mapOf(EXTRA_KIND to "evening")
        )
        if (settings.adhkarMorningEnabled) {
            val hm = PrayerTimes.parseHhMm(settings.adhkarMorningTime) ?: (6 to 0)
            setAlarm(context, nextDailyAt(hm.first, hm.second), morning)
        } else {
            alarmManager(context).cancel(morning)
        }
        if (settings.adhkarEveningEnabled) {
            val hm = PrayerTimes.parseHhMm(settings.adhkarEveningTime) ?: (17 to 30)
            setAlarm(context, nextDailyAt(hm.first, hm.second), evening)
        } else {
            alarmManager(context).cancel(evening)
        }
    }

    fun scheduleWird(context: Context, settings: AppSettings) {
        val morning = broadcast(
            context, ACTION_WIRD, REQ_WIRD_MORNING, mapOf(EXTRA_KIND to "morning")
        )
        val evening = broadcast(
            context, ACTION_WIRD, REQ_WIRD_EVENING, mapOf(EXTRA_KIND to "evening")
        )
        if (settings.wirdMorningEnabled) {
            val hm = PrayerTimes.parseHhMm(settings.wirdMorningTime) ?: (7 to 0)
            setAlarm(context, nextDailyAt(hm.first, hm.second), morning)
        } else {
            alarmManager(context).cancel(morning)
        }
        if (settings.wirdEveningEnabled) {
            val hm = PrayerTimes.parseHhMm(settings.wirdEveningTime) ?: (18 to 30)
            setAlarm(context, nextDailyAt(hm.first, hm.second), evening)
        } else {
            alarmManager(context).cancel(evening)
        }
    }

    fun scheduleKahf(context: Context, settings: AppSettings) {
        val pending = broadcast(context, ACTION_KAHF, REQ_KAHF)
        if (!settings.kahfEnabled) {
            alarmManager(context).cancel(pending)
            return
        }
        val hm = PrayerTimes.parseHhMm(settings.kahfTime) ?: (9 to 0)
        setAlarm(context, nextFridayAt(hm.first, hm.second), pending)
    }

    /**
     * Daily khatma-wird reminder (v4.37): armed only while a khatma
     * is active and the switch is on, at the user's chosen time.
     * Settings changes, boot, timezone and time changes all flow
     * through scheduleAll, so it re-arms (or cancels) with them.
     */
    fun scheduleQuranWird(context: Context, settings: AppSettings) {
        val hm = PrayerTimes.parseHhMm(settings.quranReminderTime) ?: (7 to 0)
        val at = nextDailyAt(hm.first, hm.second)
        val pending = broadcast(
            context, ACTION_QURAN_WIRD, REQ_QURAN_WIRD, triggerAt = at
        )
        val khatma = com.salawati.app.quran.QuranKhatma.info(
            settings, DateUtils.todayKey()
        )
        if (!settings.quranReminderEnabled || khatma == null || khatma.completed) {
            alarmManager(context).cancel(pending)
            return
        }
        setAlarm(context, at, pending)
    }

    fun scheduleCustom(context: Context, settings: AppSettings) {
        settings.customReminders.forEach { reminder ->
            scheduleCustomOne(context, reminder)
        }
    }

    private fun scheduleCustomOne(context: Context, reminder: CustomReminder) {
        val pending = broadcast(
            context, ACTION_CUSTOM, customRequestCode(reminder.id),
            mapOf(EXTRA_CUSTOM_ID to reminder.id)
        )
        if (!reminder.enabled) {
            alarmManager(context).cancel(pending)
            return
        }
        setAlarm(
            context,
            nextDailyAt(reminder.hour.coerceIn(0, 23), reminder.minute.coerceIn(0, 59)),
            pending
        )
    }

    /** Cancels the alarm of a custom reminder that was just deleted. */
    fun cancelCustom(context: Context, reminderId: String) {
        try {
            val pending = broadcast(
                context, ACTION_CUSTOM, customRequestCode(reminderId),
                mapOf(EXTRA_CUSTOM_ID to reminderId)
            )
            alarmManager(context).cancel(pending)
        } catch (_: Throwable) {
        }
    }

    fun scheduleWeekly(context: Context, settings: AppSettings) {
        val pending = broadcast(context, ACTION_WEEKLY, REQ_WEEKLY)
        if (!settings.weeklySummaryEnabled) {
            alarmManager(context).cancel(pending)
            return
        }
        setAlarm(context, nextFridayAt(9, 0), pending)
    }

    private fun nextDailyAt(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    /** Next Friday at [hour]:[minute] (today counts if still ahead). */
    private fun nextFridayAt(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY ||
            cal.timeInMillis <= System.currentTimeMillis()
        ) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val adhan = NotificationChannel(
            CHANNEL_ADHAN, "الأذان", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه دخول وقت الصلاة"
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAttrs)
            enableVibration(true)
        }
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS, "التذكيرات", NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "أذكار الصباح والمساء والورد وسورة الكهف والصلاة على النبي والملخص الأسبوعي وتذكيراتك الخاصة"
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null)
            enableVibration(true)
        }
        // Silent high-importance adhan channel: the alert peeks from the
        // top of the screen (heads-up) with vibration, while the actual
        // sound (custom muezzin file, Fajr file, or the default alarm
        // sound) is played by AdhanPlayback so «إيقاف الأذان» can stop it.
        // A channel sound could neither be stopped nor muted per alert.
        val adhanCustom = NotificationChannel(
            CHANNEL_ADHAN_CUSTOM, "الأذان", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه دخول وقت الصلاة مع زر إيقاف الأذان"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 800)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        // Silent channel (v2 id so devices that already created the
        // old sounding channel get the silent one): the «اقترب موعد
        // الصلاة» voice embedded in the app is the sound (v4.24).
        val prePrayer = NotificationChannel(
            CHANNEL_PRE_PRAYER, "اقتراب وقت الصلاة", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه قبل دخول وقت الصلاة بالدقائق التي تختارها"
            setSound(null, null)
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        // Silent high-importance iqama channel, same idea as the adhan
        // one: heads-up + vibration, sound from AdhanPlayback so the
        // «إيقاف الإقامة» action really stops it.
        val iqama = NotificationChannel(
            CHANNEL_IQAMA, "إقامة الصلاة", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه إقامة الصلاة بعد الأذان بالمدة التي تختارها"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 800)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(adhan)
        nm.createNotificationChannel(adhanCustom)
        nm.createNotificationChannel(reminders)
        nm.createNotificationChannel(prePrayer)
        nm.createNotificationChannel(iqama)
    }

    const val CHANNEL_ADHAN = "adhan"
    const val CHANNEL_ADHAN_CUSTOM = "adhan_custom"
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_PRE_PRAYER = "pre_prayer_v2"
    const val CHANNEL_IQAMA = "iqama"
}

/**
 * The one builder of the adhan/iqama notification (v4.36): the
 * receiver posts it for the heads-up / full-screen box, and the
 * foreground service reuses the exact same notification (same id,
 * stop action and full-screen intent) for startForeground, so
 * there is never a second, different adhan notification.
 */
object AdhanNotification {

    fun notify(
        context: Context,
        prayer: Prayer,
        notificationId: Int,
        isIqama: Boolean = false
    ) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            nm.notify(notificationId, build(context, prayer, notificationId, isIqama))
        } catch (_: Throwable) {
        }
    }

    /** Minimal stand-in if the service ever starts without extras. */
    fun buildFallback(context: Context): Notification {
        ReminderScheduler.ensureChannels(context)
        return NotificationCompat.Builder(
            context, ReminderScheduler.CHANNEL_ADHAN_CUSTOM
        )
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle("زاد")
            .setContentText("حي على الصلاة، حي على الفلاح")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
    }

    /**
     * Adhan alert: heads-up banner while unlocked, and a medium
     * centred box over the lock screen via full-screen intent
     * (v4.34), titled «حان الآن موعد أذان الفجر» with a working
     * «إيقاف الأذان» action. Expanding it shows the navy/gold
     * banner art. How long it peeks and whether it peeks at all
     * still depends on the device/OEM and channel settings.
     */
    fun build(
        context: Context,
        prayer: Prayer,
        notificationId: Int,
        isIqama: Boolean = false
    ): Notification {
        ReminderScheduler.ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context, notificationId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_STOP_ADHAN
        }
        val stopPending = PendingIntent.getBroadcast(
            context, 1900, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (isIqama) {
            "إقامة صلاة ${prayer.arabicName}"
        } else {
            "حان الآن موعد أذان ${prayer.arabicName}"
        }
        val text = if (isIqama) {
            "قد قامت الصلاة، قد قامت الصلاة"
        } else {
            "حي على الصلاة، حي على الفلاح"
        }
        val banner = if (isIqama) {
            null
        } else {
            try {
                AdhanBannerArt.create(prayer.arabicName)
            } catch (_: Throwable) {
                null
            }
        }
        // Medium centred box over the lock screen (v4.34): when the
        // screen is off/locked the full-screen intent brings up
        // AdhanAlertActivity; while unlocked it stays a heads-up.
        val alertIntent = Intent(context, AdhanAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AdhanAlertActivity.EXTRA_PRAYER_NAME, prayer.arabicName)
            putExtra(AdhanAlertActivity.EXTRA_IS_IQAMA, isIqama)
            putExtra(AdhanAlertActivity.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val alertPending = PendingIntent.getActivity(
            context, notificationId + 500, alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(
            context,
            if (isIqama) {
                ReminderScheduler.CHANNEL_IQAMA
            } else {
                ReminderScheduler.CHANNEL_ADHAN_CUSTOM
            }
        )
            .setFullScreenIntent(alertPending, true)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(title)
            .setContentText(text)
            .setSubText("زاد")
            .setContentIntent(openPending)
            .setDeleteIntent(stopPending)
            .setAutoCancel(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(0xFFD9A93F.toInt())
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 800))
            .setTimeoutAfter(AdhanPlayback.CUSTOM_CAP_MS)
            .addAction(
                android.R.drawable.ic_media_pause,
                if (isIqama) "إيقاف الإقامة" else "إيقاف الأذان",
                stopPending
            )
        if (banner != null) {
            builder.setLargeIcon(banner)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(banner)
                    .bigLargeIcon(null as android.graphics.Bitmap?)
                    .setBigContentTitle(title)
                    .setSummaryText(text)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(text))
        }
        return builder.build()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = try {
            PrayerStorage(context).load().payload.settings
        } catch (_: Throwable) {
            AppSettings()
        }
        when (intent.action) {
            ReminderScheduler.ACTION_STOP_ADHAN -> {
                AdhanPlayback.stop(context)
            }
            ReminderScheduler.ACTION_ADHAN -> {
                val prayer = Prayer.fromId(intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER))
                if (prayer != null && settings.prayerNotificationsEnabled &&
                    settings.adhanOn(prayer.id) &&
                    isPunctualAdhan(context, intent, prayer, settings)
                ) {
                    // Fajr may carry its own sound file; otherwise the
                    // general muezzin file, otherwise the default sound.
                    val soundUri = settings.adhanSoundUriFor(prayer)
                    val notificationId = 3000 + prayer.ordinal
                    notifyAdhan(context, prayer, notificationId, soundUri)
                    AdhanPlayback.start(
                        context, prayer, soundUri, notificationId,
                        volumePercent = settings.adhanVolumePercent,
                        // No file chosen (or the chosen file is broken):
                        // the muezzin embedded in the app itself plays,
                        // never silence (ALaa, v4.24 — the adhan did not
                        // sound at all while the embedded iqama did).
                        embeddedKind = EmbeddedSounds.ADHAN
                    )
                    // A mediaPlayback foreground service owns keeping
                    // the process alive for the whole adhan (v4.36);
                    // the receiver thread alone let the system kill
                    // the process mid-adhan. If the system refuses
                    // the service start, the old keep-alive thread
                    // remains as the fallback.
                    if (!AdhanPlaybackService.start(
                            context, prayer, notificationId, isIqama = false
                        )
                    ) {
                        keepReceiverAliveWhileSounding(notificationId)
                    }
                }
                ReminderScheduler.scheduleAdhan(context, settings)
                ZadWidgetProvider.refreshAll(context, settings)
            }
            ReminderScheduler.ACTION_PRE_PRAYER -> {
                val prayer = Prayer.fromId(intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER))
                val intended = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_AT, 0L)
                val prayerAt = intent.getLongExtra(ReminderScheduler.EXTRA_PRAYER_AT, 0L)
                val now = System.currentTimeMillis()
                // Same anti-burst guard as the adhan: a reminder the
                // system deferred past its moment is dropped silently,
                // never announced late for a prayer already entered.
                val punctual = intended > 0L && prayerAt > now &&
                    now >= intended - 60_000L && now <= intended + 2 * 60_000L
                if (prayer != null && punctual && settings.prePrayerReminderEnabled &&
                    settings.prayerNotificationsEnabled && settings.adhanOn(prayer.id)
                ) {
                    val prefs = context.getSharedPreferences(
                        "zad_adhan_guard", Context.MODE_PRIVATE
                    )
                    val key = "pre_${prayer.id}_${intended / 60_000L}"
                    if (!prefs.getBoolean(key, false)) {
                        prefs.edit().putBoolean(key, true).apply()
                        val remainingMin =
                            ((prayerAt - now + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
                        notify(
                            context,
                            id = 3050 + prayer.ordinal,
                            channel = ReminderScheduler.CHANNEL_PRE_PRAYER,
                            title = "اقترب وقت صلاة ${prayer.arabicName}",
                            text = "باقي $remainingMin دقيقة على صلاة ${prayer.arabicName}، " +
                                "استعد وتوضأ على مهلك",
                            alarmSound = false,
                            vibrate = true
                        )
                        // ALaa's embedded voices (v4.24): «اقتربت صلاة
                        // الفجر» for Fajr, «اقترب موعد الصلاة» for the
                        // rest, at the adhan-volume slider level.
                        val voiceKind = if (prayer == Prayer.FAJR) {
                            EmbeddedSounds.PRE_FAJR
                        } else {
                            EmbeddedSounds.PRE_PRAYER
                        }
                        val voiceUri = EmbeddedSounds.uri(context, voiceKind)
                        if (voiceUri != null) {
                            val pendingResult = goAsync()
                            Thread {
                                try {
                                    Thread.sleep(10_000L)
                                } catch (_: Throwable) {
                                } finally {
                                    try {
                                        pendingResult.finish()
                                    } catch (_: Throwable) {
                                    }
                                }
                            }.start()
                            SalawatSoundPlayback.play(
                                context, voiceUri.toString(),
                                volumePercent = settings.adhanVolumePercent
                            ) { }
                        }
                    }
                }
                ReminderScheduler.schedulePrePrayer(context, settings)
            }
            ReminderScheduler.ACTION_IQAMA -> {
                val prayer = Prayer.fromId(intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER))
                val intended = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_AT, 0L)
                val now = System.currentTimeMillis()
                // Same anti-burst guard as the adhan: an iqama the system
                // deferred more than two minutes past its moment (e.g.
                // delivered when the app opens) is dropped silently.
                val punctual = intended > 0L &&
                    now >= intended - 60_000L && now <= intended + 2 * 60_000L
                if (prayer != null && punctual && settings.iqamaEnabled &&
                    settings.prayerNotificationsEnabled && settings.adhanOn(prayer.id)
                ) {
                    val prefs = context.getSharedPreferences(
                        "zad_adhan_guard", Context.MODE_PRIVATE
                    )
                    val key = "iqama_${prayer.id}_${intended / 60_000L}"
                    if (!prefs.getBoolean(key, false)) {
                        prefs.edit().putBoolean(key, true).apply()
                        val soundUri = settings.iqamaSoundUri
                        val notificationId = 3060 + prayer.ordinal
                        notifyAdhan(
                            context, prayer, notificationId, soundUri, isIqama = true
                        )
                        AdhanPlayback.start(
                            context, prayer, soundUri, notificationId,
                            volumePercent = settings.adhanVolumePercent,
                            isIqama = true,
                            // No file chosen: the iqama voice embedded
                            // in the app itself plays (offline).
                            embeddedKind = EmbeddedSounds.IQAMA
                        )
                        if (!AdhanPlaybackService.start(
                                context, prayer, notificationId, isIqama = true
                            )
                        ) {
                            keepReceiverAliveWhileSounding(notificationId)
                        }
                    }
                }
                ReminderScheduler.scheduleIqama(context, settings)
            }
            ReminderScheduler.ACTION_SALAWAT -> {
                val intended = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_AT, 0L)
                val now = System.currentTimeMillis()
                // A delivery deferred well past its moment is dropped
                // (the next interval is still armed below), so opening
                // the app never bursts stale salawat sounds. Alarms armed
                // by older versions carry no stamp and are allowed once.
                val punctual = intended <= 0L || now <= intended + 2 * 60_000L
                // No fixed quiet hours and no shade notification
                // (ALaa, v4.24): the salawat voice sounds around the
                // clock, sound only — unless the user's own pause
                // window (v4.33) covers this moment, in which case it
                // stays silent and the reschedule below waits for the
                // window to end.
                val paused = ReminderScheduler.salawatPausedAt(settings, now)
                if (settings.salawatEnabled && punctual && !paused &&
                    AdhanPlayback.active.value != null
                ) {
                    // Never over the adhan/iqama (v4.36), and the
                    // reminder is not lost: it is re-armed for just
                    // after the adhan is expected to end, and the
                    // normal interval resumes from that playing.
                    val endAt = AdhanPlayback.expectedEndAtMillis
                    val at = if (endAt > now) endAt + 5_000L else now + 30_000L
                    ReminderScheduler.scheduleSalawatAt(context, settings, at)
                } else if (settings.salawatEnabled && punctual && !paused) {
                    // Keep the process alive briefly so the sound/TTS can play.
                    val pendingResult = goAsync()
                    val keepAliveMs =
                        if (settings.salawatSoundUri.isNotBlank()) 65_000L else 15_000L
                    Thread {
                        try {
                            Thread.sleep(keepAliveMs)
                        } catch (_: Throwable) {
                        } finally {
                            try {
                                pendingResult.finish()
                            } catch (_: Throwable) {
                            }
                        }
                    }.start()
                    if (settings.salawatSoundUri.isNotBlank()) {
                        // User's own file every interval; if it was moved
                        // or deleted, fall back to the embedded voice,
                        // then to the spoken reminder.
                        SalawatSoundPlayback.play(
                            context, settings.salawatSoundUri,
                            volumePercent = settings.adhanVolumePercent
                        ) {
                            playEmbeddedSalawat(context, settings)
                        }
                    } else {
                        // Default: the salawat voice embedded in the
                        // app itself, offline, no file needed.
                        playEmbeddedSalawat(context, settings)
                    }
                    ReminderScheduler.scheduleSalawat(context, settings)
                } else if (!(settings.salawatEnabled && punctual && !paused)) {
                    ReminderScheduler.scheduleSalawat(context, settings)
                }
                // Deferred-over-adhan case: scheduleSalawatAt above
                // already armed the one-off; do not overwrite it.
            }
            ReminderScheduler.ACTION_ADHKAR -> {
                val morning = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) == "morning"
                val enabled =
                    if (morning) settings.adhkarMorningEnabled else settings.adhkarEveningEnabled
                if (enabled) {
                    notify(
                        context,
                        id = if (morning) 3200 else 3201,
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = if (morning) "أذكار الصباح" else "أذكار المساء",
                        text = if (morning) {
                            "ابدأ يومك بحصن المسلم، افتح زاد واقرأ أذكار الصباح"
                        } else {
                            "اختم يومك بذكر الله، افتح زاد واقرأ أذكار المساء"
                        },
                        alarmSound = false
                    )
                }
                ReminderScheduler.scheduleAdhkar(context, settings)
            }
            ReminderScheduler.ACTION_WIRD -> {
                val morning = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) == "morning"
                val enabled =
                    if (morning) settings.wirdMorningEnabled else settings.wirdEveningEnabled
                if (enabled) {
                    notify(
                        context,
                        id = if (morning) 3400 else 3401,
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = if (morning) "ورد القرآن اليومي — الصبح" else "ورد القرآن اليومي — المغرب",
                        text = "اقرأ وردك من القرآن الكريم، ولو صفحات قليلة، فأحب الأعمال إلى الله أدومها وإن قلّ",
                        alarmSound = false
                    )
                }
                ReminderScheduler.scheduleWird(context, settings)
            }
            ReminderScheduler.ACTION_QURAN_WIRD -> {
                val intended = intent.getLongExtra(
                    ReminderScheduler.EXTRA_TRIGGER_AT, 0L
                )
                val now = System.currentTimeMillis()
                // Anti-burst: a delivery deferred more than 3 hours
                // past its moment (or from a previous day) is dropped
                // silently, and it announces at most once per day.
                val punctual = intended > 0L &&
                    now >= intended - 60_000L && now <= intended + 3 * 60 * 60_000L
                val khatma = com.salawati.app.quran.QuranKhatma.info(
                    settings, DateUtils.todayKey()
                )
                if (punctual && settings.quranReminderEnabled &&
                    khatma != null && !khatma.completed && !khatma.wirdDoneToday
                ) {
                    val prefs = context.getSharedPreferences(
                        "zad_adhan_guard", Context.MODE_PRIVATE
                    )
                    val key = "quran_wird_" + DateUtils.todayKey()
                    if (!prefs.getBoolean(key, false)) {
                        prefs.edit().putBoolean(key, true).apply()
                        notify(
                            context,
                            id = 3600,
                            channel = ReminderScheduler.CHANNEL_REMINDERS,
                            title = "ورد الختمة النهاردة 🌿",
                            text = com.salawati.app.quran.QuranKhatma.rangeLabel(
                                khatma.wirdStartOrdinal, khatma.wirdEndOrdinal
                            ) + " · صفحة ${khatma.wirdStartPage} لحد " +
                                "${khatma.wirdEndPage} · إتمامه +50 نقطة",
                            alarmSound = false,
                            openMushaf = true
                        )
                    }
                }
                ReminderScheduler.scheduleQuranWird(context, settings)
            }
            ReminderScheduler.ACTION_KAHF -> {
                if (settings.kahfEnabled) {
                    notify(
                        context,
                        id = 3500,
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = "سورة الكهف — نور ما بين الجمعتين",
                        text = "اليوم الجمعة، اقرأ سورة الكهف واغتنم نورها وبركتها",
                        alarmSound = false
                    )
                }
                ReminderScheduler.scheduleKahf(context, settings)
            }
            ReminderScheduler.ACTION_CUSTOM -> {
                val id = intent.getStringExtra(ReminderScheduler.EXTRA_CUSTOM_ID)
                val reminder = settings.customReminders.firstOrNull { it.id == id }
                if (reminder != null && reminder.enabled) {
                    notify(
                        context,
                        id = 4000 + (ReminderScheduler.customRequestCode(reminder.id) % 1000),
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = reminder.title,
                        text = "تذكيرك اليومي من زاد — بارك الله في وقتك",
                        alarmSound = false
                    )
                }
                // Reschedule the whole custom set (deleted ones are gone
                // from settings, so their alarms simply never re-arm; the
                // settings screen also cancels explicitly on delete).
                ReminderScheduler.scheduleCustom(context, settings)
            }
            ReminderScheduler.ACTION_WEEKLY -> {
                if (settings.weeklySummaryEnabled) {
                    notify(
                        context,
                        id = 3300,
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = "ملخص أسبوعك في زاد",
                        text = weeklySummaryText(context),
                        alarmSound = false
                    )
                }
                ReminderScheduler.scheduleWeekly(context, settings)
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                ReminderScheduler.scheduleAll(context, settings)
                com.salawati.app.update.UpdateScheduler.schedule(context)
            }
        }
    }

    /**
     * Fallback keep-alive when the foreground service could not
     * start: hold the receiver open while the sound plays (custom
     * file up to its cap, or until stopped).
     */
    private fun keepReceiverAliveWhileSounding(notificationId: Int) {
        val pendingResult = goAsync()
        Thread {
            try {
                val cap = AdhanPlayback.CUSTOM_CAP_MS
                var waited = 0L
                while (waited < cap + 5_000L &&
                    AdhanPlayback.active.value?.notificationId == notificationId
                ) {
                    Thread.sleep(500)
                    waited += 500
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Throwable) {
                }
            }
        }.start()
    }

    /**
     * True only when this adhan is firing at (about) its real prayer
     * time. Alarms the system deferred — Doze, battery restrictions or
     * inexact alarms when exact-alarm permission is off — can be
     * delivered in a burst when the phone wakes or the app opens;
     * those stale adhans (Dhuhr, then Asr, then Maghrib...) must be
     * dropped silently, never announced late. A small grace window
     * keeps a slightly delayed delivery working, and each prayer
     * fires at most once per day.
     */
    private fun isPunctualAdhan(
        context: Context,
        intent: Intent,
        prayer: Prayer,
        settings: AppSettings
    ): Boolean {
        val now = System.currentTimeMillis()
        var intended = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_AT, 0L)
        if (intended <= 0L) {
            // Alarm armed by an older version without the extra:
            // judge against today's computed time for this prayer.
            intended = PrayerTimes.forDate(DateUtils.todayKey(), settings).timeOf(prayer)
        }
        val graceMs = 2 * 60_000L
        if (now < intended - 60_000L || now > intended + graceMs) return false
        val prefs = context.getSharedPreferences("zad_adhan_guard", Context.MODE_PRIVATE)
        val key = "fired_${prayer.id}_${intended / 1000L}"
        if (prefs.getBoolean(key, false)) return false
        prefs.edit().putBoolean(key, true).apply()
        return true
    }

    private fun notifyAdhan(
        context: Context,
        prayer: Prayer,
        notificationId: Int,
        soundUri: String,
        isIqama: Boolean = false
    ) {
        AdhanNotification.notify(context, prayer, notificationId, isIqama)
    }

    private fun notify(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        text: String,
        alarmSound: Boolean,
        vibrate: Boolean = alarmSound,
        openMushaf: Boolean = false
    ) {
        ReminderScheduler.ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openMushaf) putExtra(MainActivity.EXTRA_OPEN_MUSHAF, true)
        }
        val pending = PendingIntent.getActivity(
            context, id, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(
                if (alarmSound || vibrate) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setCategory(
                if (alarmSound || vibrate) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
        if (alarmSound) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        }
        // When alarmSound is false but vibrate is true (custom muezzin
        // file), the silent adhan_custom channel carries the alert while
        // MediaPlayer plays the file.
        if (vibrate) {
            builder.setVibrate(longArrayOf(0, 500, 250, 500, 250, 800))
        }
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(id, builder.build())
        } catch (_: Throwable) {
        }
    }

    /** Embedded salawat voice; TTS only if decoding somehow fails. */
    private fun playEmbeddedSalawat(context: Context, settings: AppSettings) {
        val uri = EmbeddedSounds.uri(context, EmbeddedSounds.SALAWAT)
        if (uri == null) {
            speakSalawat(context)
            return
        }
        SalawatSoundPlayback.play(
            context, uri.toString(),
            volumePercent = settings.adhanVolumePercent
        ) {
            speakSalawat(context)
        }
    }

    private fun speakSalawat(context: Context) {
        // Tracked TTS (v4.36): never starts over the adhan, and the
        // adhan stops it the moment it begins.
        SalawatTtsPlayback.speak(context)
    }

    private fun weeklySummaryText(context: Context): String {
        return try {
            val payload = PrayerStorage(context).load().payload
            val today = DateUtils.todayKey()
            var prayed = 0
            var sabah = 0
            var masaa = 0
            var dhikr = 0
            for (i in 0 until 7) {
                val key = DateUtils.addDaysToKey(today, -i)
                prayed += PrayerViewModel.countPrayed(payload.data[key])
                if (payload.adhkarDone[key]?.contains("morning") == true) sabah++
                if (payload.adhkarDone[key]?.contains("evening") == true) masaa++
                dhikr += payload.dhikrCounts[key]?.values?.sum() ?: 0
            }
            "صليت $prayed من 35 صلاة، أذكار الصباح $sabah أيام، المساء $masaa أيام، ومجموع أذكارك $dhikr ذكراً. بارك الله فيك."
        } catch (_: Throwable) {
            "افتح التطبيق لعرض ملخص صلاتك وأذكارك هذا الأسبوع."
        }
    }
}
