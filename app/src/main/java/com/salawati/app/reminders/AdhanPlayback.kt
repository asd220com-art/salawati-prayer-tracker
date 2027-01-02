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
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.salawati.app.model.Prayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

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
    /** Custom muezzin files may play up to this long (v4.36: raised
     *  from 4 to 10 minutes so a long muezzin file is never cut). */
    const val CUSTOM_CAP_MS = 10 * 60_000L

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
     * When the sounding adhan/iqama is expected to finish (real
     * duration once prepared, otherwise the cap). The salawat
     * reminder uses it to wait until just after the adhan instead
     * of sounding over it or being lost (v4.36).
     */
    @Volatile
    var expectedEndAtMillis: Long = 0L
        private set

    private const val VOLUME_PREFS = "zad_adhan_volume"
    private const val KEY_SAVED_ALARM_VOLUME = "saved_alarm_volume"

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
        // The salawat voice never sounds over the adhan (v4.36): if
        // it is already playing when the adhan starts, stop it (the
        // file voice and the TTS fallback alike).
        SalawatSoundPlayback.stop()
        SalawatTtsPlayback.stop()
        synchronized(lock) {
            stopLocked(appContext, cancelNotification = false)
            generation++
            val gen = generation
            // Hardware volume buttons must control the adhan itself
            // (v4.36): save the device alarm-stream level, set the
            // stream to the in-app slider level, and play at full
            // player volume, so volume up/down moves the adhan
            // directly. stopLocked restores the saved level exactly.
            applyAlarmStreamVolumeLocked(appContext, volumePercent)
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
            expectedEndAtMillis = System.currentTimeMillis() + cap
            armTimeoutLocked(appContext, gen, cap)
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
        expectedEndAtMillis = 0L
        // Whatever stopped the adhan (it finished, the shade/banner/
        // centred-box stop button, or the cleanup alarm in a fresh
        // process), the alarm-stream level goes back to exactly what
        // it was before the adhan (v4.36).
        restoreAlarmStreamVolumeLocked(context)
        // The foreground service only exists to keep this playback
        // alive; it goes away with it (v4.36).
        AdhanPlaybackService.stop(context)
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

    /** (Re)arms the hard stop for generation [gen] after [capMs]. */
    private fun armTimeoutLocked(context: Context, gen: Int, capMs: Long) {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable {
            synchronized(lock) {
                if (gen == generation) stopLocked(context, cancelNotification = true)
            }
        }
        timeoutRunnable = runnable
        handler.postDelayed(runnable, capMs)
    }

    /**
     * Sets STREAM_ALARM to the in-app slider level after saving the
     * device's current level in prefs (committed synchronously, so
     * even a killed process leaves it restorable by the cleanup
     * alarm). A stale saved level with nothing sounding (process
     * killed mid-adhan) is restored first, never overwritten.
     */
    private fun applyAlarmStreamVolumeLocked(context: Context, volumePercent: Int) {
        try {
            restoreAlarmStreamVolumeLocked(context)
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            if (max <= 0) return
            val current = am.getStreamVolume(AudioManager.STREAM_ALARM)
            context.getSharedPreferences(VOLUME_PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_SAVED_ALARM_VOLUME, current).commit()
            // Same sqrt curve the player volume used before, now on
            // the stream itself: 0% is silent until one volume-up
            // press, 100% is the stream maximum.
            val fraction = kotlin.math.sqrt(volumePercent.coerceIn(0, 100) / 100f)
            val target = kotlin.math.round(fraction * max).toInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
        } catch (_: Throwable) {
        }
    }

    /** Restores the saved pre-adhan alarm-stream level, if any. */
    private fun restoreAlarmStreamVolumeLocked(context: Context) {
        try {
            val prefs = context.getSharedPreferences(VOLUME_PREFS, Context.MODE_PRIVATE)
            if (!prefs.contains(KEY_SAVED_ALARM_VOLUME)) return
            val saved = prefs.getInt(KEY_SAVED_ALARM_VOLUME, -1)
            prefs.edit().remove(KEY_SAVED_ALARM_VOLUME).commit()
            if (saved < 0) return
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(
                AudioManager.STREAM_ALARM, saved.coerceIn(0, max), 0
            )
        } catch (_: Throwable) {
        }
    }

    /**
     * If a saved pre-adhan volume is lying around with no adhan
     * sounding (the process was killed mid-adhan and the cleanup
     * alarm has not fired yet), put the level back now. Safe to
     * call on boot / app open / reschedule; a no-op while sounding.
     */
    fun restoreStaleAlarmVolume(context: Context) {
        synchronized(lock) {
            if (_active.value == null) {
                restoreAlarmStreamVolumeLocked(context.applicationContext)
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
            // Full player volume (v4.36): the slider level was
            // applied to STREAM_ALARM itself in start(), so the
            // hardware volume buttons are the real control while
            // the adhan sounds.
            mp.setVolume(1f, 1f)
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
                            // Real end, for the salawat reminder to
                            // wait until just after the adhan (v4.36).
                            expectedEndAtMillis =
                                System.currentTimeMillis() + duration.toLong()
                            scheduleCleanupAlarm(
                                context, duration.toLong() + 2_000L
                            )
                        } else if (prepared.isLooping) {
                            // Fallback default alarm sound loops: its
                            // shorter cap governs, even when the
                            // custom file that failed had the long cap.
                            expectedEndAtMillis =
                                System.currentTimeMillis() + DEFAULT_CAP_MS
                            armTimeoutLocked(context, gen, DEFAULT_CAP_MS)
                            scheduleCleanupAlarm(context, DEFAULT_CAP_MS + 2_000L)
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
        // Never over the adhan/iqama (v4.36), and no TTS fallback
        // either: the receiver re-arms the salawat reminder for
        // just after the adhan instead. This also silences a
        // pre-prayer voice that would land on the adhan itself.
        if (AdhanPlayback.active.value != null) return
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
 * Spoken salawat fallback (TTS), tracked so the adhan can stop it
 * the moment it starts and so it never begins over the adhan
 * (v4.36). Only used when the embedded/file voice cannot play.
 */
object SalawatTtsPlayback {
    private var tts: TextToSpeech? = null

    fun speak(context: Context) {
        if (AdhanPlayback.active.value != null) return
        stop()
        try {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    // The adhan may have started while TTS was
                    // initialising: stay silent over it.
                    if (AdhanPlayback.active.value != null) {
                        engine?.shutdown()
                        if (tts === engine) tts = null
                        return@TextToSpeech
                    }
                    val result = engine?.setLanguage(Locale("ar"))
                    if (result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine?.setOnUtteranceProgressListener(
                            object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) {}
                                override fun onDone(utteranceId: String?) {
                                    engine?.shutdown()
                                    if (tts === engine) tts = null
                                }
                                @Deprecated("deprecated")
                                override fun onError(utteranceId: String?) {
                                    engine?.shutdown()
                                    if (tts === engine) tts = null
                                }
                            }
                        )
                        engine?.speak(
                            "اللهم صل وسلم وبارك على نبينا محمد",
                            TextToSpeech.QUEUE_FLUSH,
                            null,
                            "salawat"
                        )
                    } else {
                        engine?.shutdown()
                        if (tts === engine) tts = null
                    }
                } else {
                    engine?.shutdown()
                    if (tts === engine) tts = null
                }
            }
            tts = engine
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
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
