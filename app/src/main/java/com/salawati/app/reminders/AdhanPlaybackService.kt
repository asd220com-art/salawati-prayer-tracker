package com.salawati.app.reminders

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.salawati.app.model.Prayer

/**
 * Foreground service that keeps the adhan/iqama process alive for
 * the whole sound (v4.36).
 *
 * Before this, playback was owned by the broadcast receiver with
 * goAsync and a waiting thread; once the receiver's time budget ran
 * out the system could kill the process mid-adhan despite the
 * wake lock, which is why the adhan cut off before finishing.
 * A mediaPlayback foreground service is not killed that way.
 *
 * The service itself only foregrounds with the very same adhan
 * notification (same id, stop action and full-screen intent, built
 * by [AdhanNotification]); [AdhanPlayback] still owns the player,
 * and stopping it stops this service. If the system refuses a
 * background foreground-service start, [start] returns false and
 * the receiver keeps the old goAsync keep-alive as the fallback,
 * so the adhan is never silent either way.
 */
class AdhanPlaybackService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prayer = Prayer.fromId(intent?.getStringExtra(EXTRA_PRAYER))
        val notificationId = intent?.getIntExtra(EXTRA_NOTIFICATION_ID, 0) ?: 0
        val isIqama = intent?.getBooleanExtra(EXTRA_IS_IQAMA, false) ?: false
        // startForeground must happen immediately, even if playback
        // already ended in a race: foreground first, then stop.
        try {
            val notification = if (prayer != null && notificationId != 0) {
                AdhanNotification.build(this, prayer, notificationId, isIqama)
            } else {
                AdhanNotification.buildFallback(this)
            }
            val id = if (notificationId != 0) notificationId else FALLBACK_ID
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(
                    id,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(id, notification)
            }
        } catch (_: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (AdhanPlayback.active.value == null) {
            // Playback already finished/stopped before we came up.
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    companion object {
        private const val EXTRA_PRAYER = "prayer_id"
        private const val EXTRA_NOTIFICATION_ID = "notification_id"
        private const val EXTRA_IS_IQAMA = "is_iqama"
        private const val FALLBACK_ID = 3099

        /**
         * Starts the service; false when the system refuses a
         * background foreground-service start, so the caller can
         * fall back to the receiver keep-alive thread.
         */
        fun start(
            context: Context,
            prayer: Prayer,
            notificationId: Int,
            isIqama: Boolean
        ): Boolean {
            return try {
                val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                    putExtra(EXTRA_PRAYER, prayer.id)
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                    putExtra(EXTRA_IS_IQAMA, isIqama)
                }
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(
                    Intent(context, AdhanPlaybackService::class.java)
                )
            } catch (_: Throwable) {
            }
        }
    }
}
