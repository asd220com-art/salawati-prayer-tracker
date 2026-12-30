package com.salawati.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.salawati.app.MainActivity
import com.salawati.app.R
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppSettings
import com.salawati.app.model.Prayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.util.DateUtils

/**
 * Home-screen widget: «زاد», the next prayer with its time, and today's five
 * prayer times (manual times honored via [PrayerTimes.forDate] with
 * settings). Tapping opens the app. Refreshed by the system every
 * 30 minutes (updatePeriodMillis) and on every ReminderScheduler.scheduleAll
 * (app launch, boot, settings change, adhan firing).
 */
class ZadWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val settings = loadSettings(context)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context, settings))
        }
    }

    companion object {
        private const val REQ_OPEN_APP = 5000

        private fun loadSettings(context: Context): AppSettings = try {
            PrayerStorage(context).load().payload.settings
        } catch (_: Throwable) {
            AppSettings()
        }

        /** Re-renders every placed widget; safe no-op when none is placed. */
        fun refreshAll(context: Context, settings: AppSettings? = null) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, ZadWidgetProvider::class.java)
                )
                if (ids == null || ids.isEmpty()) return
                val effective = settings ?: loadSettings(context)
                ids.forEach { id ->
                    manager.updateAppWidget(id, buildViews(context, effective))
                }
            } catch (_: Throwable) {
                // Widget refresh must never break reminder scheduling.
            }
        }

        private fun buildViews(context: Context, settings: AppSettings): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_zad)
            val todayKey = DateUtils.todayKey()
            val today = PrayerTimes.forDate(todayKey, settings)
            val next = PrayerTimes.next(
                today,
                PrayerTimes.forDate(DateUtils.addDaysToKey(todayKey, 1), settings),
                PrayerTimes.forDate(DateUtils.addDaysToKey(todayKey, -1), settings),
                System.currentTimeMillis()
            )

            views.setTextViewText(R.id.widget_next_label, "الصلاة القادمة")
            views.setTextViewText(
                R.id.widget_next_prayer,
                "${next.prayer.arabicName}  ${PrayerTimes.formatTime(next.atMillis)}" +
                    if (next.isTomorrow) " (غداً)" else ""
            )

            val rowIds = listOf(
                R.id.widget_time_fajr,
                R.id.widget_time_dhuhr,
                R.id.widget_time_asr,
                R.id.widget_time_maghrib,
                R.id.widget_time_isha
            )
            Prayer.entries.forEachIndexed { idx, prayer ->
                views.setTextViewText(
                    rowIds[idx],
                    "${prayer.arabicName}\n${PrayerTimes.formatTime(today.timeOf(prayer))}"
                )
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context, REQ_OPEN_APP, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            return views
        }
    }
}
