package com.salawati.app.reminders

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import com.salawati.app.model.Prayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The adhan currently sounding; drives the in-app top banner. */
data class AdhanAlert(
    val prayerId: String,
    val prayerName: String,
    val notificationId: Int,
    /** True when this is the iqama (إقامة) alert, not the adhan itself. */
    val isIqama: Boolean = false
)

/**
 * Single owner of adhan audio (custom muezzin file, Fajr-only file, or the
 * device default alarm sound) so the notification action and the in-app
 * banner can both really stop it. The notification channel itself is
 * silent; all sound comes from here, which is what makes «إيقاف الأذان»
 * work for the default sound too.
 */
object AdhanPlayback {
    /** Custom muezzin files may play up to this long. */
    const val CUSTOM_CAP_MS = 4 * 60_000L

    /** The looping default alarm sound stops after this long. */
    const val DEFAULT_CAP_MS = 60_000L

    private val _active = MutableStateFlow<AdhanAlert?>(null)
    val active: StateFlow<AdhanAlert?> = _active.asStateFlow()

    private val lock = Any()
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var generation = 0
    private var timeoutRunnable: Runnable? = null

    /**
     * Starts the adhan/iqama for [prayer]. [uriString] is the chosen
     * custom file; when it is "" and [embeddedKind] is set (iqama), the
     * app's own embedded sound plays instead of the device alarm.
     * Otherwise "" = device default alarm sound, looped up to
     * [DEFAULT_CAP_MS]. A broken custom file falls back to the embedded
     * sound when there is one, then to the default, so it is never silent.
     */
    fun start(
        context: Context,
        prayer: Prayer,
        uriString: String,
        notificationId: Int,
        volumePercent: Int = 100,
        isIqama: Boolean = false,
        embeddedKind: String? = null
    ) {
        val appContext = context.applicationContext
        synchronized(lock) {
            stopLocked(appContext, cancelNotification = false)
            generation++
            val gen = generation
            _active.value = AdhanAlert(prayer.id, prayer.arabicName, notificationId, isIqama)
            val custom = uriString.isNotBlank()
            val embedded = if (custom) null else embeddedKind
            playLocked(
                appContext, uriString, custom, gen,
                allowFallback = custom || embedded != null,
                volumePercent = volumePercent,
                embeddedKind = embedded,
                fallbackEmbeddedKind = if (custom) embeddedKind else null
            )
            val cap = if (custom || embedded != null) {
                CUSTOM_CAP_MS
            } else {
                DEFAULT_CAP_MS
            }
            val runnable = Runnable { stop(appContext) }
            timeoutRunnable = runnable
            handler.postDelayed(runnable, cap)
            scheduleCleanupAlarm(appContext, cap)
        }
    }

    /** Stops the sound, clears the banner state and cancels the notification. */
    fun stop(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            generation++
            stopLocked(appContext, cancelNotification = true)
        }
    }

    private fun stopLocked(context: Context, cancelNotification: Boolean) {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        timeoutRunnable = null
        try {
            player?.stop()
        } catch (_: Throwable) {
        }
        try {
            player?.release()
        } catch (_: Throwable) {
        }
        player = null
        val alert = _active.value
        _active.value = null
        if (cancelNotification) {
            // Cancel every adhan/iqama notification id, not only the
            // active one: if the process was killed while the adhan
            // sounded, _active is already null in the new process but
            // the ongoing notification is still stuck in the shade
            // (ALaa, v4.35 — the adhan notification must disappear
            // when the adhan ends).
            try {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager
                if (alert != null) nm.cancel(alert.notificationId)
                for (id in 3000..3004) nm.cancel(id)
                for (id in 3060..3064) nm.cancel(id)
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Alarm that fires the stop action after the adhan should have
     * ended. It wakes the receiver even if this process was killed
     * while sounding, so the shade notification, banner state and
     * centred box never outlive the adhan (v4.35). Re-arming replaces
     * the previous cleanup alarm.
     */
    private fun scheduleCleanupAlarm(context: Context, delayMs: Long) {
        try {
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderScheduler.ACTION_STOP_ADHAN
            }
            val pending = PendingIntent.getBroadcast(
                context, 1901, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + delayMs.coerceAtLeast(1_000L),
                pending
            )
        } catch (_: Throwable) {
        }
    }

    private fun playLocked(
        context: Context,
        uriString: String,
        custom: Boolean,
        gen: Int,
        allowFallback: Boolean,
        volumePercent: Int = 100,
        embeddedKind: String? = null,
        fallbackEmbeddedKind: String? = null
    ) {
        val uri: Uri? = if (custom) {
            try {
                val parsed = Uri.parse(uriString)
                // A chosen file that was moved/deleted (or a library
                // download that vanished) must fall back at once, not
                // hang in prepareAsync and leave the adhan silent.
                if (parsed.scheme == "file") {
                    val f = java.io.File(parsed.path ?: "")
                    if (!f.exists() || f.length() == 0L) null else parsed
                } else {
                    parsed
                }
            } catch (_: Throwable) {
                null
            }
        } else if (embeddedKind != null) {
            EmbeddedSounds.uri(context, embeddedKind)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        if (uri == null) {
            when {
                fallbackEmbeddedKind != null -> playLocked(
                    context, "", custom = false, gen = gen,
                    allowFallback = true, volumePercent = volumePercent,
                    embeddedKind = fallbackEmbeddedKind
                )
                allowFallback -> playLocked(
                    context, "", custom = false, gen = gen,
                    allowFallback = false, volumePercent = volumePercent
                )
                else -> stopLocked(context, cancelNotification = true)
            }
            return
        }
        try {
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(
                        if (custom || embeddedKind != null) {
                            AudioAttributes.CONTENT_TYPE_MUSIC
                        } else {
                            AudioAttributes.CONTENT_TYPE_SONIFICATION
                        }
                    )
                    .build()
            )
            mp.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            // User adhan-volume slider (0..100); sqrt curve so the
            // middle of the slider still sounds clearly audible.
            val v = kotlin.math.sqrt(volumePercent.coerceIn(0, 100) / 100f)
            mp.setVolume(v, v)
            mp.isLooping = !custom && embeddedKind == null
            mp.setDataSource(context, uri)
            var started = false
            // Watchdog: if prepareAsync neither succeeds nor errors
            // within 10s (broken/unsupported file), fall back instead
            // of staying silent for the whole adhan.
            handler.postDelayed({
                synchronized(lock) {
                    if (gen == generation && player === mp && !started) {
                        onPlaybackErrorLocked(
                            context, gen, allowFallback, volumePercent,
                            fallbackEmbeddedKind
                        )
                    }
                }
            }, 10_000L)
            mp.setOnPreparedListener { prepared ->
                synchronized(lock) {
                    if (gen != generation || player !== prepared) return@synchronized
                    try {
                        prepared.start()
                        started = true
                        // The notification must go when the sound ends:
                        // arm the cleanup for the real duration (plus a
                        // small grace), not only the 4-minute cap, so
                        // even a killed process leaves no stuck
                        // notification behind (v4.35).
                        val duration = try {
                            prepared.duration
                        } catch (_: Throwable) {
                            -1
                        }
                        if (duration > 0 && !prepared.isLooping) {
                            scheduleCleanupAlarm(
                                context, duration.toLong() + 2_000L
                            )
                        }
                    } catch (_: Throwable) {
                        onPlaybackErrorLocked(
                                context, gen, allowFallback, volumePercent,
                                fallbackEmbeddedKind
                            )
                    }
                }
            }
            mp.setOnCompletionListener {
                synchronized(lock) {
                    if (gen == generation) stopLocked(context, cancelNotification = true)
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                synchronized(lock) {
                    if (gen == generation) {
                        onPlaybackErrorLocked(
                            context, gen, allowFallback, volumePercent,
                            fallbackEmbeddedKind
                        )
                    }
                }
                true
            }
            mp.prepareAsync()
        } catch (_: Throwable) {
            onPlaybackErrorLocked(
                context, gen, allowFallback, volumePercent,
                fallbackEmbeddedKind
            )
        }
    }

    private fun onPlaybackErrorLocked(
        context: Context,
        gen: Int,
        allowFallback: Boolean,
        volumePercent: Int = 100,
        fallbackEmbeddedKind: String? = null
    ) {
        try {
            player?.release()
        } catch (_: Throwable) {
        }
        player = null
        if (fallbackEmbeddedKind != null) {
            // Custom file moved/deleted/unsupported: the embedded
            // iqama voice instead, then the default if that fails too.
            playLocked(
                context, "", custom = false, gen = gen,
                allowFallback = true, volumePercent = volumePercent,
                embeddedKind = fallbackEmbeddedKind
            )
        } else if (allowFallback) {
            // Custom/embedded failed: default sound instead.
            playLocked(
                context, "", custom = false, gen = gen,
                allowFallback = false, volumePercent = volumePercent
            )
        } else {
            stopLocked(context, cancelNotification = true)
        }
    }
}

/**
 * One-shot player for the salawat-reminder sound: the user's file when
 * chosen, otherwise the app's embedded salawat voice. Plays once
 * (capped), and calls [onFallback] if the file is missing or broken so
 * the caller can speak the TTS reminder instead — the reminder is
 * never silently lost.
 */
object SalawatSoundPlayback {
    const val CAP_MS = 60_000L
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var timeout: Runnable? = null

    fun play(
        context: Context,
        uriString: String,
        volumePercent: Int = 100,
        onFallback: () -> Unit
    ) {
        val appContext = context.applicationContext
        stop()
        val uri = try {
            Uri.parse(uriString)
        } catch (_: Throwable) {
            null
        }
        if (uri == null) {
            onFallback()
            return
        }
        var fellBack = false
        fun fallbackOnce() {
            if (!fellBack) {
                fellBack = true
                stop()
                onFallback()
            }
        }
        try {
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
            val v = kotlin.math.sqrt(volumePercent.coerceIn(0, 100) / 100f)
            mp.setVolume(v, v)
            mp.isLooping = false
            mp.setDataSource(appContext, uri)
            mp.setOnPreparedListener { prepared ->
                try {
                    prepared.start()
                } catch (_: Throwable) {
                    fallbackOnce()
                }
            }
            mp.setOnCompletionListener { stop() }
            mp.setOnErrorListener { _, _, _ ->
                fallbackOnce()
                true
            }
            mp.prepareAsync()
            val runnable = Runnable { stop() }
            timeout = runnable
            handler.postDelayed(runnable, CAP_MS)
        } catch (_: Throwable) {
            fallbackOnce()
        }
    }

    fun stop() {
        timeout?.let { handler.removeCallbacks(it) }
        timeout = null
        try {
            player?.stop()
        } catch (_: Throwable) {
        }
        try {
            player?.release()
        } catch (_: Throwable) {
        }
        player = null
    }
}

/**
 * Draws the navy/gold adhan banner (mosque, crescent, bell) used as the
 * notification's big picture, in the spirit of the reference artwork.
 */
object AdhanBannerArt {
    fun create(prayerName: String): Bitmap {
        val w = 1200
        val h = 560
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF0A1E4A.toInt(), 0xFF12306E.toInt(), 0xFF050F28.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD9A93F.toInt() }
        val goldLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF3D98B.toInt() }
        val cream = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF6DE.toInt() }
        val navyCut = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0D2560.toInt() }

        // Gold frame
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            color = 0xFFD9A93F.toInt()
        }
        canvas.drawRoundRect(RectF(18f, 18f, w - 18f, h - 18f), 70f, 70f, frame)

        // Crescent over the mosque (left side, as in the reference)
        canvas.drawCircle(300f, 150f, 72f, goldLight)
        canvas.drawCircle(332f, 128f, 62f, navyCut)
        canvas.drawCircle(430f, 105f, 7f, cream)
        canvas.drawCircle(150f, 90f, 5f, cream)

        // Mosque: central dome, side domes, minarets, base
        fun dome(cx: Float, baseY: Float, r: Float, paint: Paint) {
            val path = Path().apply {
                moveTo(cx - r, baseY)
                cubicTo(cx - r, baseY - r * 0.9f, cx - r * 0.35f, baseY - r * 1.25f, cx, baseY - r * 1.55f)
                cubicTo(cx + r * 0.35f, baseY - r * 1.25f, cx + r, baseY - r * 0.9f, cx + r, baseY)
                close()
            }
            canvas.drawPath(path, paint)
            canvas.drawRect(cx - 4f, baseY - r * 1.55f - 34f, cx + 4f, baseY - r * 1.55f, paint)
            canvas.drawCircle(cx, baseY - r * 1.55f - 42f, 9f, paint)
        }
        fun minaret(cx: Float, topY: Float, baseY: Float) {
            canvas.drawRect(cx - 13f, topY + 55f, cx + 13f, baseY, gold)
            val cap = Path().apply {
                moveTo(cx - 24f, topY + 58f)
                lineTo(cx, topY)
                lineTo(cx + 24f, topY + 58f)
                close()
            }
            canvas.drawPath(cap, goldLight)
            canvas.drawRect(cx - 22f, topY + 120f, cx + 22f, topY + 136f, goldLight)
        }
        val baseY = 470f
        minaret(105f, 205f, baseY)
        minaret(495f, 205f, baseY)
        dome(300f, baseY, 118f, gold)
        dome(165f, baseY, 58f, goldLight)
        dome(435f, baseY, 58f, goldLight)
        canvas.drawRect(80f, baseY, 520f, baseY + 42f, gold)
        // Door arch
        val door = Path().apply {
            moveTo(268f, baseY + 42f)
            lineTo(268f, baseY - 55f)
            cubicTo(268f, baseY - 95f, 332f, baseY - 95f, 332f, baseY - 55f)
            lineTo(332f, baseY + 42f)
            close()
        }
        canvas.drawPath(door, navyCut)

        // Bell (top corner)
        canvas.drawCircle(1085f, 105f, 46f, gold)
        canvas.drawRect(1039f, 105f, 1131f, 140f, gold)
        canvas.drawCircle(1085f, 158f, 15f, goldLight)
        val bellArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            strokeCap = Paint.Cap.ROUND
            color = 0xFFF3D98B.toInt()
        }
        canvas.drawArc(RectF(1005f, 45f, 1165f, 185f), -55f, 70f, false, bellArc)
        canvas.drawArc(RectF(1005f, 45f, 1165f, 185f), 165f, 70f, false, bellArc)

        // Text block (right side)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF3D98B.toInt()
            textSize = 74f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFF6DE.toInt()
            textSize = 118f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFF6DE.toInt()
            textSize = 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("حان الآن موعد", 855f, 150f, titlePaint)
        canvas.drawText("أذان $prayerName", 855f, 300f, bigPaint)
        canvas.drawRect(620f, 385f, 790f, 392f, gold)
        canvas.drawRect(920f, 385f, 1090f, 392f, gold)
        val diamond = Path().apply {
            moveTo(855f, 368f)
            lineTo(878f, 388f)
            lineTo(855f, 408f)
            lineTo(832f, 388f)
            close()
        }
        canvas.drawPath(diamond, goldLight)
        canvas.drawText("حي على الصلاة", 855f, 478f, subPaint)

        return bitmap
    }
}
