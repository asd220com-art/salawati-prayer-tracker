package com.salawati.app.reminders

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Medium centred adhan box (v4.34): shown over the lock screen via the
 * notification's full-screen intent when the screen is off/locked, so
 * unlocking (or the screen turning on) reveals «حان الآن موعد أذان …»
 * in the middle of the screen with a working stop button. Plain views
 * on purpose: it must come up fast and reliably over the keyguard.
 * It closes itself when the adhan stops/finishes.
 */
class AdhanAlertActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var notificationId = 0
    private var startedAt = 0L

    private val watcher = object : Runnable {
        override fun run() {
            val active = AdhanPlayback.active.value
            val elapsed = System.currentTimeMillis() - startedAt
            // Grace period first: playback state is set before the
            // notification fires, but never close instantly on a race.
            if (elapsed > 3_000L &&
                (active == null || active.notificationId != notificationId)
            ) {
                cancelNotification()
                finish()
                return
            }
            if (elapsed > AdhanPlayback.CUSTOM_CAP_MS + 5_000L) {
                cancelNotification()
                finish()
                return
            }
            handler.postDelayed(this, 700L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Hardware volume buttons control the adhan stream while
        // this box is up over the lock screen (v4.36), with the
        // system volume UI showing the alarm level.
        volumeControlStream = AudioManager.STREAM_ALARM
        startedAt = System.currentTimeMillis()
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val isIqama = intent.getBooleanExtra(EXTRA_IS_IQAMA, false)
        notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val title = if (isIqama) {
            "إقامة صلاة $prayerName"
        } else {
            "حان الآن موعد أذان $prayerName"
        }
        val text = if (isIqama) {
            "قد قامت الصلاة، قد قامت الصلاة"
        } else {
            "حي على الصلاة، حي على الفلاح"
        }
        val stopLabel = if (isIqama) "إيقاف الإقامة" else "إيقاف الأذان"

        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(26), dp(30), dp(26), dp(26))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#1C3468"), Color.parseColor("#0A1836"))
            ).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(2), Color.parseColor("#D9A93F"))
            }
        }
        card.addView(TextView(this).apply {
            this.text = "🕌"
            textSize = 44f
            gravity = Gravity.CENTER
        })
        card.addView(TextView(this).apply {
            this.text = title
            textSize = 27f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })
        card.addView(TextView(this).apply {
            this.text = text
            textSize = 17f
            setTextColor(Color.parseColor("#D8C58A"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(20))
        })
        card.addView(Button(this).apply {
            this.text = stopLabel
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#2A1E03"))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#FFEEB0"), Color.parseColor("#D9A93F"))
            ).apply { cornerRadius = dp(18).toFloat() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(58)
            )
            setOnClickListener {
                AdhanPlayback.stop(applicationContext)
                if (notificationId != 0) {
                    try {
                        (getSystemService(Context.NOTIFICATION_SERVICE)
                            as NotificationManager).cancel(notificationId)
                    } catch (_: Throwable) {
                    }
                }
                finish()
            }
        })
        card.addView(Button(this).apply {
            this.text = "إغلاق المربع"
            textSize = 15f
            setTextColor(Color.parseColor("#B8C8E0"))
            background = GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#3D5A94"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)
            ).apply { topMargin = dp(10) }
            setOnClickListener { finish() }
        })

        val root = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(Color.parseColor("#66040B1E"))
            addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        setContentView(root)
        handler.postDelayed(watcher, 700L)
    }

    /** The shade notification goes with the box when the adhan ends. */
    private fun cancelNotification() {
        if (notificationId != 0) {
            try {
                (getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager).cancel(notificationId)
            } catch (_: Throwable) {
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(watcher)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_IS_IQAMA = "is_iqama"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
