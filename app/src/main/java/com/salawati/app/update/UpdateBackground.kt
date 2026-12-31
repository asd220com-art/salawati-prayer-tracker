package com.salawati.app.update

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.salawati.app.MainActivity
import com.salawati.app.R
import java.io.File

/**
 * Background update notifications: a new version found while the app is
 * in the background, download progress that survives leaving the UI, and
 * «تم تحميل التحديث» with an install action. All three are cancelled
 * once the installed version catches up (after the update is installed).
 */
object UpdateNotifier {
    // v2 channel: HIGH importance so a new-version notice actually
    // pops up; the old DEFAULT channel could sit silently in the shade
    // (and a created channel's importance cannot be raised in code).
    const val CHANNEL_ID = "zad_updates_v2"
    // Silent low-importance channel ONLY for download progress (v4.14):
    // progress used to ride the HIGH channel above, so every 1% update
    // popped up / alerted again and hammered the phone. A created
    // channel's importance cannot be lowered in code, hence a new one.
    const val PROGRESS_CHANNEL_ID = "zad_update_progress"
    const val ID_AVAILABLE = 9101
    const val ID_PROGRESS = 9102
    const val ID_DOWNLOADED = 9103
    const val ID_FAILED = 9104

    fun manager(context: Context): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "تحديثات زاد",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "إشعار عند توفر نسخة جديدة من زاد واكتمال تحميلها"
                }
            )
        }
    }

    private fun ensureProgressChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(PROGRESS_CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    PROGRESS_CHANNEL_ID,
                    "تقدم تحميل تحديث زاد",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "شريط تقدم صامت أثناء تحميل تحديث زاد"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }
            )
        }
    }

    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun baseBuilder(context: Context): NotificationCompat.Builder {
        ensureChannel(context)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, 9200))
    }

    fun notifyAvailable(context: Context, version: String) {
        val notification = baseBuilder(context)
            .setContentTitle("في نسخة جديدة من زاد: $version")
            .setContentText("دوس عشان تحمّلها وتثبّتها من جوه البرنامج")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        try {
            manager(context).notify(ID_AVAILABLE, notification)
        } catch (_: SecurityException) {
            // Notification permission not granted; in-app banner still works.
        }
    }

    /**
     * One silent progress notification, updated in place (same ID).
     * OnlyAlertOnce + silent + LOW channel: no sound, no vibration and
     * no repeated heads-up while the percent climbs.
     */
    fun progressNotification(context: Context, version: String, percent: Int): android.app.Notification {
        ensureProgressChannel(context)
        return NotificationCompat.Builder(context, PROGRESS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle("جارٍ تحميل تحديث زاد $version")
            .setContentText("تم تحميل $percent%")
            .setProgress(100, percent.coerceIn(0, 100), false)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openAppIntent(context, 9200))
            .build()
    }

    /** Exactly one failure notice; replaces the progress notification. */
    fun notifyDownloadFailed(context: Context, version: String, message: String) {
        val notification = baseBuilder(context)
            .setContentTitle("تعذّر تحميل تحديث زاد $version")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            val nm = manager(context)
            nm.cancel(ID_PROGRESS)
            nm.notify(ID_FAILED, notification)
        } catch (_: SecurityException) {
        }
    }

    fun notifyDownloaded(context: Context, version: String, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val installPending = PendingIntent.getActivity(
            context, 9201, installIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = baseBuilder(context)
            .setContentTitle("تم تحميل التحديث $version")
            .setContentText("دوس تثبيت عشان تكمل تحديث زاد")
            .setContentIntent(installPending)
            .addAction(0, "تثبيت", installPending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            val nm = manager(context)
            nm.cancel(ID_PROGRESS)
            nm.cancel(ID_AVAILABLE)
            nm.notify(ID_DOWNLOADED, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelAll(context: Context) {
        try {
            val nm = manager(context)
            nm.cancel(ID_AVAILABLE)
            nm.cancel(ID_PROGRESS)
            nm.cancel(ID_DOWNLOADED)
            nm.cancel(ID_FAILED)
        } catch (_: Throwable) {
        }
    }

    /**
     * After an update is installed (or on any app open), stale update
     * notifications must leave the shade: if the last notified version is
     * no longer newer than the installed one, cancel them all.
     */
    fun clearIfUpToDate(context: Context) {
        val prefs = context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
        val notifiedCode = prefs.getInt("last_notified_update_code", 0)
        if (notifiedCode > 0 && notifiedCode <= AppUpdate.currentVersionCode(context)) {
            cancelAll(context)
            prefs.edit().remove("last_notified_update_code").apply()
        }
    }
}

/**
 * Periodic background check with AlarmManager (no extra library): an
 * inexact alarm roughly every hour, plus a check on every app open /
 * resume (throttled in UpdateCenter). Android may still defer the
 * alarm in Doze or under battery restriction, and a force-stopped app
 * runs nothing until opened again, so the notice can arrive later
 * than the release — but never waits for a manual settings check.
 */
object UpdateScheduler {
    const val ACTION_CHECK = "com.salawati.app.ACTION_UPDATE_CHECK"
    private const val INTERVAL_MS = 60L * 60L * 1000L

    fun schedule(context: Context, delayMs: Long = INTERVAL_MS) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, UpdateCheckReceiver::class.java).apply {
                action = ACTION_CHECK
            }
            val pending = PendingIntent.getBroadcast(
                context, 9300, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + delayMs,
                pending
            )
        } catch (_: Throwable) {
        }
    }
}

class UpdateCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        // Always re-arm the next check, whatever this one finds.
        UpdateScheduler.schedule(appContext)
        val pendingResult = goAsync()
        Thread {
            try {
                val found = AppUpdate.fetchLatestUpdate()
                val currentCode = AppUpdate.currentVersionCode(appContext)
                if (found.versionCode > currentCode) {
                    val prefs = appContext.getSharedPreferences(
                        "salawati_prefs", Context.MODE_PRIVATE
                    )
                    val lastNotified = prefs.getInt("last_notified_update_code", 0)
                    if (found.versionCode != lastNotified) {
                        prefs.edit()
                            .putInt("last_notified_update_code", found.versionCode)
                            .apply()
                        UpdateNotifier.notifyAvailable(appContext, found.version)
                    }
                } else {
                    UpdateNotifier.clearIfUpToDate(appContext)
                }
            } catch (_: Throwable) {
                // Offline or GitHub hiccup: next scheduled check retries.
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Throwable) {
                }
            }
        }.start()
    }
}

/**
 * Foreground download service: the update keeps downloading with a
 * progress notification after the user leaves the app, and finishes
 * with a «تم تحميل التحديث» notification carrying an install action.
 */
class UpdateDownloadService : Service() {
    @Volatile
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val release = ReleaseInfo(
            version = intent?.getStringExtra(EXTRA_VERSION).orEmpty(),
            versionCode = intent?.getIntExtra(EXTRA_VERSION_CODE, 0) ?: 0,
            notes = "",
            apkUrl = intent?.getStringExtra(EXTRA_URL).orEmpty(),
            apkName = intent?.getStringExtra(EXTRA_NAME).orEmpty(),
            isZip = intent?.getBooleanExtra(EXTRA_IS_ZIP, true) ?: true
        )
        if (release.version.isBlank() || release.apkUrl.isBlank() || running) {
            if (!running) stopSelf(startId)
            return START_NOT_STICKY
        }
        running = true
        val notification = UpdateNotifier.progressNotification(this, release.version, 0)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    UpdateNotifier.ID_PROGRESS,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(UpdateNotifier.ID_PROGRESS, notification)
            }
        } catch (_: Throwable) {
            running = false
            stopSelf(startId)
            return START_NOT_STICKY
        }

        Thread {
            var lastPercent = -1
            var lastBannerPercent = -1
            var lastNotifyMs = 0L
            try {
                val file = AppUpdate.downloadUpdate(applicationContext, release) { p ->
                    val percent = (p * 100).toInt().coerceIn(0, 100)
                    // In-app banner: refresh only when the percent moves.
                    if (percent != lastBannerPercent) {
                        lastBannerPercent = percent
                        UpdateCenter.onDownloadProgress(p)
                    }
                    // Shade progress (v4.14): throttled hard — at most
                    // every 5% or every 4 seconds, never every 1%, so
                    // the phone is not spammed while downloading.
                    val now = System.currentTimeMillis()
                    val due = percent != lastPercent &&
                        (lastPercent < 0 || percent - lastPercent >= 5 ||
                            now - lastNotifyMs >= 4000L)
                    if (due) {
                        lastPercent = percent
                        lastNotifyMs = now
                        try {
                            UpdateNotifier.manager(applicationContext).notify(
                                UpdateNotifier.ID_PROGRESS,
                                UpdateNotifier.progressNotification(
                                    applicationContext, release.version, percent
                                )
                            )
                        } catch (_: SecurityException) {
                        }
                    }
                }
                UpdateCenter.onDownloadFinished(release, file)
                UpdateNotifier.notifyDownloaded(applicationContext, release.version, file)
            } catch (_: StillBuildingException) {
                UpdateCenter.onDownloadFailed("النسخة الجديدة لسه بتتبني، حاول تاني بعد دقائق.")
                UpdateNotifier.notifyDownloadFailed(
                    applicationContext, release.version,
                    "النسخة الجديدة لسه بتتبني، حاول تاني بعد دقائق."
                )
            } catch (_: Throwable) {
                UpdateCenter.onDownloadFailed(
                    "تعذّر تنزيل التحديث، تأكد من الإنترنت ودوس إعادة المحاولة."
                )
                UpdateNotifier.notifyDownloadFailed(
                    applicationContext, release.version,
                    "تأكد من الإنترنت وافتح زاد ودوس إعادة المحاولة."
                )
            } finally {
                running = false
                try {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } catch (_: Throwable) {
                }
                stopSelf(startId)
            }
        }.start()
        return START_NOT_STICKY
    }

    companion object {
        private const val EXTRA_VERSION = "version"
        private const val EXTRA_VERSION_CODE = "versionCode"
        private const val EXTRA_URL = "url"
        private const val EXTRA_NAME = "name"
        private const val EXTRA_IS_ZIP = "isZip"

        fun start(context: Context, release: ReleaseInfo) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                putExtra(EXTRA_VERSION, release.version)
                putExtra(EXTRA_VERSION_CODE, release.versionCode)
                putExtra(EXTRA_URL, release.apkUrl)
                putExtra(EXTRA_NAME, release.apkName)
                putExtra(EXTRA_IS_ZIP, release.isZip)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
