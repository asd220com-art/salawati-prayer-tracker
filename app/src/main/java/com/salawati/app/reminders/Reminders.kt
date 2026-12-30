package com.salawati.app.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import com.salawati.app.MainActivity
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppSettings
import com.salawati.app.model.Prayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.ui.PrayerViewModel
import com.salawati.app.util.DateUtils
import java.util.Calendar
import java.util.Locale

object ReminderScheduler {
    const val ACTION_ADHAN = "com.salawati.app.ADHAN"
    const val ACTION_SALAWAT = "com.salawati.app.SALAWAT"
    const val ACTION_ADHKAR = "com.salawati.app.ADHKAR_REMINDER"
    const val ACTION_WEEKLY = "com.salawati.app.WEEKLY_SUMMARY"
    const val EXTRA_PRAYER = "prayer_id"
    const val EXTRA_KIND = "kind"

    private const val REQ_ADHAN_BASE = 1000
    private const val REQ_SALAWAT = 2000
    private const val REQ_ADHKAR_MORNING = 2100
    private const val REQ_ADHKAR_EVENING = 2101
    private const val REQ_WEEKLY = 2200

    fun scheduleAll(context: Context) {
        val settings = try {
            PrayerStorage(context).load().payload.settings
        } catch (_: Throwable) {
            AppSettings()
        }
        scheduleAll(context, settings)
    }

    fun scheduleAll(context: Context, settings: AppSettings) {
        ensureChannels(context)
        scheduleAdhan(context, settings)
        scheduleSalawat(context, settings)
        scheduleAdhkar(context, settings)
        scheduleWeekly(context, settings)
    }

    private fun alarmManager(context: Context): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun setAlarm(context: Context, triggerAt: Long, pending: PendingIntent) {
        val am = alarmManager(context)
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
        extras: Map<String, String> = emptyMap()
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            extras.forEach { (k, v) -> putExtra(k, v) }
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
        // Schedule the next occurrence of each prayer (today or tomorrow).
        Prayer.entries.forEachIndexed { idx, prayer ->
            val pending = broadcast(
                context, ACTION_ADHAN, REQ_ADHAN_BASE + idx,
                mapOf(EXTRA_PRAYER to prayer.id)
            )
            if (!settings.adhanOn(prayer.id)) {
                alarmManager(context).cancel(pending)
                return@forEachIndexed
            }
            val today = PrayerTimes.forDate(todayKey, settings.locationLat, settings.locationLon)
            var at = today.timeOf(prayer)
            if (at <= now) {
                val tomorrow = PrayerTimes.forDate(
                    DateUtils.addDaysToKey(todayKey, 1),
                    settings.locationLat, settings.locationLon
                )
                at = tomorrow.timeOf(prayer)
            }
            setAlarm(context, at, pending)
        }
    }

    fun scheduleSalawat(context: Context, settings: AppSettings) {
        val pending = broadcast(context, ACTION_SALAWAT, REQ_SALAWAT)
        if (!settings.salawatEnabled) {
            alarmManager(context).cancel(pending)
            return
        }
        val interval = settings.salawatIntervalMin.coerceIn(5, 240) * 60_000L
        setAlarm(context, System.currentTimeMillis() + interval, pending)
    }

    fun scheduleAdhkar(context: Context, settings: AppSettings) {
        val morning = broadcast(
            context, ACTION_ADHKAR, REQ_ADHKAR_MORNING, mapOf(EXTRA_KIND to "morning")
        )
        val evening = broadcast(
            context, ACTION_ADHKAR, REQ_ADHKAR_EVENING, mapOf(EXTRA_KIND to "evening")
        )
        if (!settings.adhkarReminderEnabled) {
            alarmManager(context).cancel(morning)
            alarmManager(context).cancel(evening)
            return
        }
        setAlarm(context, nextDailyAt(6, 0), morning)
        setAlarm(context, nextDailyAt(17, 30), evening)
    }

    fun scheduleWeekly(context: Context, settings: AppSettings) {
        val pending = broadcast(context, ACTION_WEEKLY, REQ_WEEKLY)
        if (!settings.weeklySummaryEnabled) {
            alarmManager(context).cancel(pending)
            return
        }
        // Next Friday 20:00 (after Isha in Egypt year-round).
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY ||
            cal.timeInMillis <= System.currentTimeMillis()
        ) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        setAlarm(context, cal.timeInMillis, pending)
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

    fun isQuietHour(settings: AppSettings): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val start = settings.quietStartHour
        val end = settings.quietEndHour
        return if (start <= end) hour in start until end
        else hour >= start || hour < end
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
            description = "أذكار الصباح والمساء والصلاة على النبي والملخص الأسبوعي"
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null)
            enableVibration(true)
        }
        nm.createNotificationChannel(adhan)
        nm.createNotificationChannel(reminders)
    }

    const val CHANNEL_ADHAN = "adhan"
    const val CHANNEL_REMINDERS = "reminders"
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = try {
            PrayerStorage(context).load().payload.settings
        } catch (_: Throwable) {
            AppSettings()
        }
        when (intent.action) {
            ReminderScheduler.ACTION_ADHAN -> {
                val prayer = Prayer.fromId(intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER))
                if (prayer != null && settings.adhanOn(prayer.id)) {
                    notify(
                        context,
                        id = 3000 + prayer.ordinal,
                        channel = ReminderScheduler.CHANNEL_ADHAN,
                        title = "حان وقت صلاة ${prayer.arabicName}",
                        text = "الله أكبر، الله أكبر — حي على الصلاة، حي على الفلاح",
                        alarmSound = true
                    )
                }
                ReminderScheduler.scheduleAdhan(context, settings)
            }
            ReminderScheduler.ACTION_SALAWAT -> {
                if (settings.salawatEnabled && !ReminderScheduler.isQuietHour(settings)) {
                    // Keep the process alive briefly so TTS can initialize and speak.
                    val pendingResult = goAsync()
                    Thread {
                        try {
                            Thread.sleep(9000)
                        } catch (_: Throwable) {
                        } finally {
                            try {
                                pendingResult.finish()
                            } catch (_: Throwable) {
                            }
                        }
                    }.start()
                    speakSalawat(context)
                    notify(
                        context,
                        id = 3100,
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = "صلِّ على النبي ﷺ",
                        text = "اللهم صلِّ وسلم وبارك على نبينا محمد",
                        alarmSound = false
                    )
                }
                ReminderScheduler.scheduleSalawat(context, settings)
            }
            ReminderScheduler.ACTION_ADHKAR -> {
                if (settings.adhkarReminderEnabled) {
                    val morning = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) == "morning"
                    notify(
                        context,
                        id = if (morning) 3200 else 3201,
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = if (morning) "أذكار الصباح" else "أذكار المساء",
                        text = "حصّن نفسك بذكر الله، افتح التطبيق وابدأ أذكارك",
                        alarmSound = false
                    )
                }
                ReminderScheduler.scheduleAdhkar(context, settings)
            }
            ReminderScheduler.ACTION_WEEKLY -> {
                if (settings.weeklySummaryEnabled) {
                    notify(
                        context,
                        id = 3300,
                        channel = ReminderScheduler.CHANNEL_REMINDERS,
                        title = "ملخص أسبوعك في صلواتي",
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
            }
        }
    }

    private fun notify(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        text: String,
        alarmSound: Boolean
    ) {
        ReminderScheduler.ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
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
                if (alarmSound) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setCategory(
                if (alarmSound) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
        if (alarmSound) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            builder.setVibrate(longArrayOf(0, 500, 250, 500, 250, 800))
        }
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(id, builder.build())
        } catch (_: Throwable) {
        }
    }

    private fun speakSalawat(context: Context) {
        try {
            var tts: TextToSpeech? = null
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale("ar"))
                    if (result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) {
                                tts?.shutdown()
                            }
                            @Deprecated("deprecated")
                            override fun onError(utteranceId: String?) {
                                tts?.shutdown()
                            }
                        })
                        tts?.speak(
                            "اللهم صل وسلم وبارك على نبينا محمد",
                            TextToSpeech.QUEUE_FLUSH,
                            null,
                            "salawat"
                        )
                    } else {
                        tts?.shutdown()
                    }
                } else {
                    tts?.shutdown()
                }
            }
        } catch (_: Throwable) {
        }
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
