package com.salawati.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.RemoteViews
import com.salawati.app.MainActivity
import com.salawati.app.R
import com.salawati.app.data.PrayerStorage
import com.salawati.app.model.AppSettings
import com.salawati.app.model.Prayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.util.DateUtils

/**
 * Home-screen widget: «زاد», the next prayer with its time and a live
 * countdown, and today's five prayer times (manual times honored via
 * [PrayerTimes.forDate] with settings). Tapping opens the app.
 * Refreshed by the system every 30 minutes (updatePeriodMillis), on
 * every ReminderScheduler.scheduleAll (app launch, boot, settings
 * change, adhan firing), when first placed, and when resized.
 *
 * v4.23: on ALaa's phone the placed widget rendered as a black empty
 * box («تعذّرت إضافة تطبيق مصغّر») — the launcher failing to inflate
 * or update the RemoteViews. The build is now fully defensive: every
 * update is wrapped so a failure falls back to a minimal static
 * layout instead of an error box, the layout only uses plain
 * RemoteViews-safe views, and onEnabled/onAppWidgetOptionsChanged
 * re-render immediately so a freshly placed widget never sits blank
 * waiting for the periodic update.
 */
class ZadWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val settings = loadSettings(context)
        appWidgetIds.forEach { id ->
            updateOne(context, appWidgetManager, id, settings)
        }
    }

    override fun onEnabled(context: Context) {
        refreshAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        updateOne(context, appWidgetManager, appWidgetId, loadSettings(context))
    }

    companion object {
        private const val REQ_OPEN_APP = 5000

        private fun loadSettings(context: Context): AppSettings = try {
            PrayerStorage(context.applicationContext).load().payload.settings
        } catch (_: Throwable) {
            AppSettings()
        }

        /** Re-renders every placed widget; safe no-op when none is placed. */
        fun refreshAll(context: Context, settings: AppSettings? = null) {
            try {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(appContext, ZadWidgetProvider::class.java)
                )
                if (ids == null || ids.isEmpty()) return
                val effective = settings ?: loadSettings(appContext)
                ids.forEach { id -> updateOne(appContext, manager, id, effective) }
            } catch (_: Throwable) {
                // Widget refresh must never break reminder scheduling.
            }
        }

        private fun updateOne(
            context: Context,
            manager: AppWidgetManager,
            id: Int,
            settings: AppSettings
        ) {
            try {
                manager.updateAppWidget(id, buildViews(context, settings))
            } catch (_: Throwable) {
                try {
                    manager.updateAppWidget(
                        id,
                        RemoteViews(context.packageName, R.layout.widget_zad)
                    )
                } catch (_: Throwable) {
                }
            }
        }

        private fun buildViews(context: Context, settings: AppSettings): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_zad)
            val todayKey = DateUtils.todayKey()
            val today = PrayerTimes.forDate(todayKey, settings)
            val now = System.currentTimeMillis()
            val next = PrayerTimes.next(
                today,
                PrayerTimes.forDate(DateUtils.addDaysToKey(todayKey, 1), settings),
                PrayerTimes.forDate(DateUtils.addDaysToKey(todayKey, -1), settings),
                now
            )

            views.setTextViewText(
                R.id.widget_next_label,
                "الصلاة القادمة" + if (next.isTomorrow) " (غداً)" else ""
            )
            views.setTextViewText(
                R.id.widget_next_prayer,
                "${next.prayer.arabicName}  ${PrayerTimes.formatTime(next.atMillis)}"
            )
            val remaining = (next.atMillis - now).coerceAtLeast(0L)
            views.setChronometer(
                R.id.widget_countdown,
                SystemClock.elapsedRealtime() + remaining,
                "يتبقى %s",
                true
            )
            views.setChronometerCountDown(R.id.widget_countdown, true)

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
