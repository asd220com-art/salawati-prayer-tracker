package com.salawati.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import android.app.NotificationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.salawati.app.model.AppSettings
import com.salawati.app.model.CustomReminder
import com.salawati.app.model.Prayer
import com.salawati.app.prayer.PrayerTimes
import com.salawati.app.reminders.EmbeddedSounds
import com.salawati.app.reminders.ReminderScheduler
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.Chip3D
import com.salawati.app.ui.components.DrawnKind
import com.salawati.app.ui.components.GoldButton3D
import com.salawati.app.ui.components.GoldDivider
import com.salawati.app.ui.components.MedallionIcon
import com.salawati.app.ui.components.SectionTitle3D
import com.salawati.app.ui.components.ToggleRow3D
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.theme.SalawatiColors
import com.salawati.app.util.DateUtils
import com.salawati.app.widget.ZadWidgetProvider
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * «إعدادات الصلاة» — prayer notifications, GPS/manual times, muezzin sound,
 * per-prayer adhan, adhkar/wird/Kahf/salawat reminders, custom reminders,
 * font scale, and the home-screen widget. All changes persist through
 * [onUpdateSettings] (the parent reschedules reminders on settings change).
 */
@Composable
fun PrayerSettingsScreen(
    state: UiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetAdhan: (Prayer, Boolean) -> Unit,
    onSetSalawat: (Boolean, Int?) -> Unit,
    onSetLocation: (Double, Double, String) -> Unit,
    onShowToast: (String) -> Unit,
    onOpenSalawat: () -> Unit = {},
    onOpenAdhanLibrary: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val settings = state.settings
    val widgetManager = remember { AppWidgetManager.getInstance(context) }
    val pinSupported = remember {
        Build.VERSION.SDK_INT >= 26 &&
            widgetManager?.isRequestPinAppWidgetSupported == true
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    val todayTimes = remember(state.todayKey, settings) {
        PrayerTimes.forDate(state.todayKey, settings)
    }
    val tomorrowTimes = remember(state.todayKey, settings) {
        PrayerTimes.forDate(DateUtils.addDaysToKey(state.todayKey, 1), settings)
    }

    /* ---------------- location (GPS) ---------------- */
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            updateLocationFromDevice(context, onSetLocation, onShowToast)
        } else {
            onUpdateSettings { it.copy(useGpsLocation = false) }
            onShowToast("بدون إذن الموقع هنفضل على الموقع المحفوظ: ${settings.locationName}")
        }
    }

    fun onGpsToggle(enabled: Boolean) {
        if (!enabled) {
            onUpdateSettings { it.copy(useGpsLocation = false) }
            onShowToast("هنحسب المواقيت على الموقع المحفوظ: ${settings.locationName}")
            return
        }
        onUpdateSettings { it.copy(useGpsLocation = true) }
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            updateLocationFromDevice(context, onSetLocation, onShowToast)
        } else {
            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    /* ---------------- muezzin sound preview ---------------- */
    val previewPlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    // Which sound is previewing: "general", "fajr", "iqama", or null.
    var previewTarget by remember { mutableStateOf<String?>(null) }

    fun stopPreview() {
        try {
            previewPlayer.value?.stop()
        } catch (_: Throwable) {
        }
        try {
            previewPlayer.value?.release()
        } catch (_: Throwable) {
        }
        previewPlayer.value = null
        previewTarget = null
    }

    fun startPreview(kind: String) {
        stopPreview()
        val chosen = when (kind) {
            "fajr" -> settings.fajrAdhanSoundUri.ifBlank { settings.adhanSoundUri }
            "iqama" -> settings.iqamaSoundUri
            "pre", "preFajr" -> ""
            else -> settings.adhanSoundUri
        }
        val uriString = chosen.ifBlank {
            when (kind) {
                // Defaults are the voices embedded in the app itself.
                "iqama" ->
                    EmbeddedSounds.uri(context, EmbeddedSounds.IQAMA)?.toString() ?: ""
                "pre" ->
                    EmbeddedSounds.uri(context, EmbeddedSounds.PRE_PRAYER)?.toString() ?: ""
                "preFajr" ->
                    EmbeddedSounds.uri(context, EmbeddedSounds.PRE_FAJR)?.toString() ?: ""
                else ->
                    EmbeddedSounds.uri(context, EmbeddedSounds.ADHAN)?.toString() ?: ""
            }
        }
        if (uriString.isBlank()) {
            onShowToast("لا يوجد صوت افتراضي متاح للمعاينة على هذا الجهاز")
            return
        }
        try {
            val player = MediaPlayer()
            previewPlayer.value = player
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            val pv = kotlin.math.sqrt(settings.adhanVolumePercent.coerceIn(0, 100) / 100f)
            player.setVolume(pv, pv)
            player.setDataSource(context, Uri.parse(uriString))
            player.setOnPreparedListener {
                try {
                    it.start()
                    previewTarget = kind
                } catch (_: Throwable) {
                    stopPreview()
                    onShowToast("تعذّر تشغيل المعاينة")
                }
            }
            player.setOnCompletionListener { stopPreview() }
            player.setOnErrorListener { _, _, _ ->
                stopPreview()
                onShowToast("تعذّر تشغيل هذا الملف، جرّب ملفاً آخر بصيغة mp3 أو m4a")
                true
            }
            player.prepareAsync()
        } catch (_: Throwable) {
            stopPreview()
            onShowToast("تعذّر تشغيل هذا الملف، جرّب ملفاً آخر بصيغة mp3 أو m4a")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                previewPlayer.value?.release()
            } catch (_: Throwable) {
            }
            previewPlayer.value = null
        }
    }

    // Which sound the file picker is choosing: "general", "fajr", "iqama".
    var audioTarget by remember { mutableStateOf("general") }
    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Throwable) {
            // Some providers don't offer persistable grants; the URI may
            // still work for this install. Playback has a fallback anyway.
        }
        stopPreview()
        val name = queryDisplayName(context, uri)
        when (audioTarget) {
            "fajr" -> {
                onUpdateSettings {
                    it.copy(fajrAdhanSoundUri = uri.toString(), fajrAdhanSoundName = name)
                }
                onShowToast("تم اختيار صوت أذان الفجر: $name")
            }
            "iqama" -> {
                onUpdateSettings {
                    it.copy(iqamaSoundUri = uri.toString(), iqamaSoundName = name)
                }
                onShowToast("تم اختيار صوت الإقامة: $name")
            }
            else -> {
                onUpdateSettings {
                    it.copy(adhanSoundUri = uri.toString(), adhanSoundName = name)
                }
                onShowToast("تم اختيار صوت المؤذن: $name")
            }
        }
    }

    /* ---------------- custom reminder dialog state ---------------- */
    var showAddDialog by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newHour by remember { mutableStateOf(8) }
    var newMinute by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("prayer-settings"))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        /* ---------- master toggles ---------- */
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.BELL, size = 40.dp, iconSize = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ToggleRow3D(
                        title = "إشعارات الصلاة",
                        subtitle = "تنبيه عند دخول وقت كل صلاة",
                        checked = settings.prayerNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(prayerNotificationsEnabled = enabled) }
                        }
                    )
                }
            }
            GoldDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.COMPASS, size = 40.dp, iconSize = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ToggleRow3D(
                        title = "أوقات حسب الموقع الجغرافي",
                        subtitle = settings.locationName,
                        checked = settings.useGpsLocation,
                        onCheckedChange = { onGpsToggle(it) }
                    )
                }
            }
            GoldDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.GEAR, size = 40.dp, iconSize = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ToggleRow3D(
                        title = "تحديد أوقات الصلاة يدوياً",
                        subtitle = "اختر الموعد اللي يناسبك لكل صلاة",
                        checked = settings.manualTimesEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                // Seed any missing manual entry from today's
                                // location-based time so editing starts sane.
                                val computed = PrayerTimes.forDate(
                                    state.todayKey,
                                    settings.locationLat,
                                    settings.locationLon
                                )
                                val seeded = settings.manualTimes.toMutableMap()
                                Prayer.entries.forEach { prayer ->
                                    if (PrayerTimes.parseHhMm(seeded[prayer.id]) == null) {
                                        seeded[prayer.id] =
                                            PrayerTimes.hhMmOf(computed.timeOf(prayer))
                                    }
                                }
                                onUpdateSettings {
                                    it.copy(manualTimesEnabled = true, manualTimes = seeded)
                                }
                                onShowToast("عدّل وقت كل صلاة بالضغط على وقتها")
                            } else {
                                onUpdateSettings { it.copy(manualTimesEnabled = false) }
                            }
                        }
                    )
                }
            }
            if (settings.manualTimesEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                Prayer.entries.forEach { prayer ->
                    val hm = PrayerTimes.parseHhMm(settings.manualTimes[prayer.id])
                    val shown = if (hm != null) {
                        PrayerTimes.formatTime(
                            PrayerTimes.millisAt(state.todayKey, hm.first, hm.second)
                        )
                    } else {
                        PrayerTimes.formatTime(todayTimes.timeOf(prayer))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "صلاة ${prayer.arabicName}",
                            color = SalawatiColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Chip3D(text = "✎ $shown", selected = true) {
                            val start = hm ?: run {
                                val c = java.util.Calendar.getInstance().apply {
                                    timeInMillis = todayTimes.timeOf(prayer)
                                }
                                c.get(java.util.Calendar.HOUR_OF_DAY) to
                                    c.get(java.util.Calendar.MINUTE)
                            }
                            showTimePicker(context, start.first, start.second) { h, m ->
                                onUpdateSettings { s ->
                                    s.copy(
                                        manualTimes = s.manualTimes +
                                            (prayer.id to PrayerTimes.formatHhMm(h, m))
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    "الأوقات اليدوية ثابتة كل يوم وتُستخدم في الأذان والويدجت بدل الحساب بالموقع.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        /* ---------- seconds trim + full-screen adhan box (v4.34) ---------- */
        SectionTitle3D("ضبط وقت الصلاة بالثانية")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            val offset = settings.prayerTimeOffsetSeconds
            Text(
                "المواقيت بتتحسب بالثانية دلوقتي، ولو أذان مسجدك بيفرق ثواني " +
                    "عن البرنامج ظبطها من هنا لحد ما يطابق مسجدك بالظبط. " +
                    "المطابقة التامة بتعتمد على موقع المسجد وطريقة حسابه، " +
                    "فجرّب وعدّل ثانية ثانية.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "تقديم / تأخير كل المواقيت",
                    color = SalawatiColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    when {
                        offset == 0 -> "بدون ضبط"
                        offset > 0 -> "تأخير $offset ثانية"
                        else -> "تقديم ${-offset} ثانية"
                    },
                    color = SalawatiColors.Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(-10, -1, 1, 10).forEach { step ->
                    Chip3D(
                        text = if (step > 0) "+$step" else "$step",
                        selected = false
                    ) {
                        onUpdateSettings {
                            it.copy(
                                prayerTimeOffsetSeconds =
                                    (it.prayerTimeOffsetSeconds + step)
                                        .coerceIn(-300, 300)
                            )
                        }
                    }
                }
                if (offset != 0) {
                    Chip3D(text = "تصفير", selected = false) {
                        onUpdateSettings { it.copy(prayerTimeOffsetSeconds = 0) }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "الصلاة الجاية: " +
                    PrayerTimes.formatTimeWithSeconds(
                        PrayerTimes.next(
                            todayTimes, tomorrowTimes,
                            PrayerTimes.forDate(
                                DateUtils.addDaysToKey(state.todayKey, -1), settings
                            ),
                            now
                        ).atMillis
                    ) +
                    " — والمواقيت في خانة الصلاة باينة بالثواني.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            if (Build.VERSION.SDK_INT >= 34) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                    as? NotificationManager
                val canFullScreen = nm?.canUseFullScreenIntent() == true
                Spacer(modifier = Modifier.height(10.dp))
                GoldDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "مربع الأذان في نص الشاشة",
                    color = SalawatiColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (canFullScreen) {
                        "مفعّل: لما الشاشة مقفولة ووقت الصلاة يدخل، هيظهر " +
                            "مربع متوسط في نص الشاشة فيه اسم الصلاة وزر إيقاف الأذان."
                    } else {
                        "عشان مربع الأذان يظهر في نص الشاشة وهي مقفولة، " +
                            "فعّل إذن «الإشعارات بملء الشاشة» لزاد من إعدادات الجهاز."
                    },
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!canFullScreen) {
                    Spacer(modifier = Modifier.height(7.dp))
                    GoldButton3D(text = "تفعيل مربع الأذان بملء الشاشة") {
                        try {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                    Uri.parse("package:" + context.packageName)
                                )
                            )
                        } catch (_: Throwable) {
                            onShowToast("افتح إعدادات الجهاز وفعّل إشعارات ملء الشاشة لزاد")
                        }
                    }
                }
            }
        }

        /* ---------- muezzin sound ---------- */
        SectionTitle3D("اختر المؤذن")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.MOSQUE, size = 44.dp, iconSize = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (settings.adhanSoundUri.isBlank()) {
                            "صوتك: الأذان الافتراضي"
                        } else {
                            "صوتك: ${settings.adhanSoundName.ifBlank { "ملف صوتي من جهازك" }}"
                        },
                        color = SalawatiColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (settings.adhanSoundUri.isBlank()) {
                            "الأذان المدمج في التطبيق عند دخول وقت الصلاة"
                        } else {
                            "يُشغَّل كاملاً عند الأذان، من المكتبة أو من ملفات جهازك"
                        },
                        color = SalawatiColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip3D(
                    text = if (previewTarget == "general") "⏸ إيقاف المعاينة" else "▶ معاينة",
                    selected = previewTarget == "general"
                ) {
                    if (previewTarget == "general") stopPreview() else startPreview("general")
                }
                if (settings.adhanSoundUri.isNotBlank()) {
                    Chip3D(text = "↩ رجوع للأذان الافتراضي", selected = false) {
                        stopPreview()
                        onUpdateSettings { it.copy(adhanSoundUri = "", adhanSoundName = "") }
                        onShowToast("رجعنا لصوت الأذان الافتراضي")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoldButton3D(text = "🎙 مكتبة أصوات المؤذنين") {
                stopPreview()
                onOpenAdhanLibrary(false)
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoldButton3D(
                text = if (settings.adhanSoundUri.isBlank()) {
                    "اختيار صوت أذان من جهازك"
                } else {
                    "استبدال الملف"
                }
            ) {
                try {
                    audioTarget = "general"
                    audioLauncher.launch(arrayOf("audio/*"))
                } catch (_: Throwable) {
                    onShowToast("لا يوجد تطبيق لاختيار الملفات على هذا الجهاز")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "الصيغ المدعومة: mp3 / m4a / ogg / wav. اختر ملفاً واضحاً، " +
                    "وسيُحفظ اختيارك ويعمل عند كل أذان حتى بعد إعادة تشغيل الجهاز. " +
                    "لو اتحذف الملف من مكانه، هنرجع تلقائياً للأذان المدمج في التطبيق.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        /* ---------- adhan volume ---------- */
        SectionTitle3D("حجم صوت الأذان والتذكيرات")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            var volumeDraft by remember(settings.adhanVolumePercent) {
                mutableFloatStateOf(settings.adhanVolumePercent.toFloat())
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "قوة صوت كل التذكيرات",
                    color = SalawatiColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "${volumeDraft.toInt()}%",
                    color = SalawatiColors.Gold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Slider(
                value = volumeDraft,
                onValueChange = { v ->
                    volumeDraft = v
                    // Live-adjust a running preview so he hears the level.
                    val pv = kotlin.math.sqrt(v.coerceIn(0f, 100f) / 100f)
                    try {
                        previewPlayer.value?.setVolume(pv, pv)
                    } catch (_: Throwable) {
                    }
                },
                onValueChangeFinished = {
                    onUpdateSettings {
                        it.copy(adhanVolumePercent = volumeDraft.toInt().coerceIn(0, 100))
                    }
                },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = SalawatiColors.Gold,
                    activeTrackColor = SalawatiColors.Gold,
                    inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "هادئ",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "أعلى صوت",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "الشريط ده بيتحكم في كل أصوات التذكير في البرنامج: الأذان وصوت الفجر " +
                    "والصلاة على النبي ﷺ واقتراب الصلاة والإقامة وأي معاينة صوت. " +
                    "جرّبه بزر المعاينة فوق وانت بتسحب الشريط.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        /* ---------- pre-prayer reminder ---------- */
        SectionTitle3D("تنبيه اقتراب الصلاة")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            ToggleRow3D(
                title = "اقترب وقت الصلاة",
                subtitle = "إشعار قبل كل صلاة بالدقائق اللي تختارها، وبيحترم مفاتيح أذان كل صلاة",
                checked = settings.prePrayerReminderEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(prePrayerReminderEnabled = enabled) }
                }
            )
            if (settings.prePrayerReminderEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                var showPrePrayerDialog by remember { mutableStateOf(false) }
                DurationChoiceRow(
                    label = "ينبهك قبل الصلاة بـ",
                    valueText = "${settings.prePrayerReminderMinutes} دقيقة"
                ) { showPrePrayerDialog = true }
                if (showPrePrayerDialog) {
                    MinutesPickerDialog(
                        title = "تنبيه اقتراب الصلاة قبلها بـ",
                        options = listOf(5, 10, 15, 20, 30).map { it to "$it دقيقة" },
                        current = settings.prePrayerReminderMinutes,
                        onPick = { minutes ->
                            onUpdateSettings {
                                it.copy(prePrayerReminderMinutes = minutes)
                            }
                            showPrePrayerDialog = false
                            onShowToast("هيوصلك تنبيه قبل كل صلاة بـ $minutes دقيقة")
                        },
                        onDismiss = { showPrePrayerDialog = false }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "الصوت مدمج في التطبيق: «اقترب موعد الصلاة»، وللفجر «اقتربت صلاة الفجر».",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip3D(
                        text = if (previewTarget == "pre") "⏸ إيقاف" else "▶ سماع صوت الاقتراب",
                        selected = previewTarget == "pre"
                    ) {
                        if (previewTarget == "pre") stopPreview() else startPreview("pre")
                    }
                    Chip3D(
                        text = if (previewTarget == "preFajr") "⏸ إيقاف" else "▶ سماع صوت اقتراب الفجر",
                        selected = previewTarget == "preFajr"
                    ) {
                        if (previewTarget == "preFajr") stopPreview() else startPreview("preFajr")
                    }
                }
            }
        }


        /* ---------- iqama ---------- */
        SectionTitle3D("إقامة الصلاة")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            ToggleRow3D(
                title = "إقامة الصلاة",
                subtitle = "تنبيه بصوت الإقامة بعد الأذان بالمدة اللي تختارها، " +
                    "وبيحترم مفاتيح أذان كل صلاة والأوقات اليدوية",
                checked = settings.iqamaEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(iqamaEnabled = enabled) }
                    onShowToast(
                        if (enabled) {
                            "هتوصلك إقامة كل صلاة بعد الأذان بـ ${settings.iqamaDelayMinutes} دقيقة"
                        } else {
                            "اتقفل تنبيه إقامة الصلاة"
                        }
                    )
                }
            )
            if (settings.iqamaEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                var showIqamaDialog by remember { mutableStateOf(false) }
                DurationChoiceRow(
                    label = "وقت الإقامة بعد الأذان بـ",
                    valueText = "${settings.iqamaDelayMinutes} دقيقة"
                ) { showIqamaDialog = true }
                if (showIqamaDialog) {
                    MinutesPickerDialog(
                        title = "وقت الإقامة بعد الأذان بـ",
                        options = listOf(5, 10, 15, 20, 30).map { it to "$it دقيقة" },
                        current = settings.iqamaDelayMinutes,
                        onPick = { minutes ->
                            onUpdateSettings { it.copy(iqamaDelayMinutes = minutes) }
                            showIqamaDialog = false
                            onShowToast("الإقامة هتكون بعد الأذان بـ $minutes دقيقة")
                        },
                        onDismiss = { showIqamaDialog = false }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MedallionIcon(DrawnKind.MOSQUE, size = 40.dp, iconSize = 28.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (settings.iqamaSoundUri.isBlank()) {
                                "صوت الإقامة: المدمج في التطبيق"
                            } else {
                                "صوت الإقامة: " +
                                    settings.iqamaSoundName.ifBlank { "ملف صوتي من جهازك" }
                            },
                            color = SalawatiColors.TextPrimary,
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (settings.iqamaSoundUri.isBlank()) {
                                "صوت إقامة جوه التطبيق نفسه، بيشتغل من غير ما تختار ملف، " +
                                    "أو اختر صوت إقامة من هاتفك"
                            } else {
                                "ملف من هاتفك يُشغَّل عند وقت الإقامة، مع إشعار وزر إيقاف"
                            },
                            color = SalawatiColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip3D(
                        text = if (previewTarget == "iqama") {
                            "⏸ إيقاف المعاينة"
                        } else {
                            "▶ معاينة"
                        },
                        selected = previewTarget == "iqama"
                    ) {
                        if (previewTarget == "iqama") {
                            stopPreview()
                        } else {
                            startPreview("iqama")
                        }
                    }
                    if (settings.iqamaSoundUri.isNotBlank()) {
                        Chip3D(text = "حذف صوت الإقامة", selected = false) {
                            stopPreview()
                            onUpdateSettings {
                                it.copy(iqamaSoundUri = "", iqamaSoundName = "")
                            }
                            onShowToast("رجع صوت الإقامة للمدمج في التطبيق")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                GoldButton3D(
                    text = if (settings.iqamaSoundUri.isBlank()) {
                        "اختيار صوت إقامة من هاتفك"
                    } else {
                        "استبدال ملف الإقامة"
                    }
                ) {
                    try {
                        audioTarget = "iqama"
                        audioLauncher.launch(arrayOf("audio/*"))
                    } catch (_: Throwable) {
                        onShowToast("لا يوجد تطبيق لاختيار الملفات على هذا الجهاز")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "الصيغ المدعومة: mp3 / m4a / ogg / wav. لو اتحذف الملف من مكانه، " +
                        "هنرجع تلقائياً لصوت الإقامة المدمج في التطبيق. وإقامة فات وقتها " +
                        "مش هتتعلن متأخرة لما تفتح التطبيق.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        /* ---------- Fajr-only muezzin sound ---------- */
        SectionTitle3D("صوت أذان الفجر")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.MOON, size = 44.dp, iconSize = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (settings.fajrAdhanSoundUri.isBlank()) {
                            "الفجر: نفس صوت باقي الصلوات"
                        } else {
                            "الفجر: ${settings.fajrAdhanSoundName.ifBlank { "ملف صوتي من جهازك" }}"
                        },
                        color = SalawatiColors.TextPrimary,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (settings.fajrAdhanSoundUri.isBlank()) {
                            "اختر ملفاً خاصاً بالفجر لوحده، وباقي الصلوات تفضل على صوتها"
                        } else {
                            "ملف خاص بأذان الفجر فقط، وباقي الصلوات على صوتها"
                        },
                        color = SalawatiColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip3D(
                    text = if (previewTarget == "fajr") "⏸ إيقاف المعاينة" else "▶ معاينة",
                    selected = previewTarget == "fajr"
                ) {
                    if (previewTarget == "fajr") stopPreview() else startPreview("fajr")
                }
                if (settings.fajrAdhanSoundUri.isNotBlank()) {
                    Chip3D(text = "حذف صوت الفجر", selected = false) {
                        stopPreview()
                        onUpdateSettings {
                            it.copy(fajrAdhanSoundUri = "", fajrAdhanSoundName = "")
                        }
                        onShowToast("رجع أذان الفجر لصوت باقي الصلوات")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoldButton3D(text = "🎙 مكتبة المؤذنين لأذان الفجر") {
                stopPreview()
                onOpenAdhanLibrary(true)
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoldButton3D(
                text = if (settings.fajrAdhanSoundUri.isBlank()) {
                    "اختيار صوت أذان الفجر من جهازك"
                } else {
                    "استبدال ملف الفجر"
                }
            ) {
                try {
                    audioTarget = "fajr"
                    audioLauncher.launch(arrayOf("audio/*"))
                } catch (_: Throwable) {
                    onShowToast("لا يوجد تطبيق لاختيار الملفات على هذا الجهاز")
                }
            }
        }

        /* ---------- per-prayer adhan ---------- */
        SectionTitle3D("أذان كل صلاة")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            if (!settings.prayerNotificationsEnabled) {
                Text(
                    "إشعارات الصلاة مقفولة من الأعلى، فالأذان لن يعمل حتى لو مفاتيح الصلوات مفتوحة.",
                    color = Color(0xFFFFC98A),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Prayer.entries.forEachIndexed { idx, prayer ->
                val todayAt = todayTimes.timeOf(prayer)
                val remaining = if (todayAt > now) {
                    remainingText(todayAt - now, tomorrow = false)
                } else {
                    remainingText(tomorrowTimes.timeOf(prayer) - now, tomorrow = true)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(SalawatiColors.Gold)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            prayer.arabicName,
                            color = SalawatiColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "الأذان ${PrayerTimes.formatTime(todayAt)} · $remaining",
                            color = SalawatiColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Switch(
                        checked = settings.adhanOn(prayer.id),
                        onCheckedChange = { onSetAdhan(prayer, it) },
                        colors = zadSwitchColors()
                    )
                }
                if (idx < Prayer.entries.lastIndex) GoldDivider()
            }
        }

        /* ---------- adhkar reminders ---------- */
        SectionTitle3D("تذكيرات الأذكار")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            ReminderTimeRow(
                icon = DrawnKind.SUN,
                title = "أذكار الصباح",
                subtitle = "يومياً عند ${displayTime(settings.adhkarMorningTime)}",
                enabled = settings.adhkarMorningEnabled,
                onToggle = { enabled ->
                    onUpdateSettings { it.copy(adhkarMorningEnabled = enabled) }
                },
                onEditTime = {
                    val hm = PrayerTimes.parseHhMm(settings.adhkarMorningTime) ?: (6 to 0)
                    showTimePicker(context, hm.first, hm.second) { h, m ->
                        onUpdateSettings {
                            it.copy(adhkarMorningTime = PrayerTimes.formatHhMm(h, m))
                        }
                    }
                }
            )
            GoldDivider()
            ReminderTimeRow(
                icon = DrawnKind.MOON,
                title = "أذكار المساء",
                subtitle = "يومياً عند ${displayTime(settings.adhkarEveningTime)}",
                enabled = settings.adhkarEveningEnabled,
                onToggle = { enabled ->
                    onUpdateSettings { it.copy(adhkarEveningEnabled = enabled) }
                },
                onEditTime = {
                    val hm = PrayerTimes.parseHhMm(settings.adhkarEveningTime) ?: (17 to 30)
                    showTimePicker(context, hm.first, hm.second) { h, m ->
                        onUpdateSettings {
                            it.copy(adhkarEveningTime = PrayerTimes.formatHhMm(h, m))
                        }
                    }
                }
            )
        }

        /* ---------- daily wird ---------- */
        SectionTitle3D("تذكيرات الورد اليومي")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            ReminderTimeRow(
                icon = DrawnKind.BOOK,
                title = "ورد القرآن اليومي — الصبح",
                subtitle = "يومياً عند ${displayTime(settings.wirdMorningTime)}",
                enabled = settings.wirdMorningEnabled,
                onToggle = { enabled ->
                    onUpdateSettings { it.copy(wirdMorningEnabled = enabled) }
                },
                onEditTime = {
                    val hm = PrayerTimes.parseHhMm(settings.wirdMorningTime) ?: (7 to 0)
                    showTimePicker(context, hm.first, hm.second) { h, m ->
                        onUpdateSettings {
                            it.copy(wirdMorningTime = PrayerTimes.formatHhMm(h, m))
                        }
                    }
                }
            )
            GoldDivider()
            ReminderTimeRow(
                icon = DrawnKind.MOON,
                title = "ورد القرآن اليومي — المغرب",
                subtitle = "يومياً عند ${displayTime(settings.wirdEveningTime)}",
                enabled = settings.wirdEveningEnabled,
                onToggle = { enabled ->
                    onUpdateSettings { it.copy(wirdEveningEnabled = enabled) }
                },
                onEditTime = {
                    val hm = PrayerTimes.parseHhMm(settings.wirdEveningTime) ?: (18 to 30)
                    showTimePicker(context, hm.first, hm.second) { h, m ->
                        onUpdateSettings {
                            it.copy(wirdEveningTime = PrayerTimes.formatHhMm(h, m))
                        }
                    }
                }
            )
        }

        /* ---------- Kahf ---------- */
        SectionTitle3D("تذكير سورة الكهف")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            ReminderTimeRow(
                icon = DrawnKind.BOOK,
                title = "قراءة سورة الكهف",
                subtitle = "يوم الجمعة عند ${displayTime(settings.kahfTime)}",
                enabled = settings.kahfEnabled,
                onToggle = { enabled ->
                    onUpdateSettings { it.copy(kahfEnabled = enabled) }
                },
                onEditTime = {
                    val hm = PrayerTimes.parseHhMm(settings.kahfTime) ?: (9 to 0)
                    showTimePicker(context, hm.first, hm.second) { h, m ->
                        onUpdateSettings { it.copy(kahfTime = PrayerTimes.formatHhMm(h, m)) }
                    }
                }
            )
        }

        /* ---------- salawat ---------- */
        SectionTitle3D("الصلاة على النبي ﷺ")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.HEART, size = 40.dp, iconSize = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ToggleRow3D(
                        title = "الصلاة على النبي ﷺ",
                        subtitle = "تذكير صوتي كل ${settings.salawatIntervalMin} دقيقة، " +
                            "طول اليوم، صوت بس من غير إشعار",
                        checked = settings.salawatEnabled,
                        onCheckedChange = { onSetSalawat(it, null) }
                    )
                }
            }
            var showSalawatDialog by remember { mutableStateOf(false) }
            DurationChoiceRow(
                label = "تكرار صوت الذكر كل",
                valueText = when (settings.salawatIntervalMin) {
                    30 -> "نص ساعة"
                    60 -> "ساعة"
                    else -> "${settings.salawatIntervalMin} دقائق"
                }
            ) { showSalawatDialog = true }
            if (showSalawatDialog) {
                MinutesPickerDialog(
                    title = "تكرار صوت الصلاة على النبي ﷺ كل",
                    options = listOf(
                        5 to "5 دقائق",
                        10 to "10 دقائق",
                        15 to "15 دقيقة",
                        30 to "نص ساعة",
                        60 to "ساعة"
                    ),
                    current = settings.salawatIntervalMin,
                    onPick = { minutes ->
                        onSetSalawat(settings.salawatEnabled, minutes)
                        showSalawatDialog = false
                    },
                    onDismiss = { showSalawatDialog = false }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoldButton3D(text = "إعدادات صوت التذكير ووقته ‹") { onOpenSalawat() }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "دوس على الزرار عشان تختار صوت من ملفاتك يشتغل كل وقت معين، " +
                    "وتختار التكرار كل 5 أو 10 أو 15 أو نص ساعة أو ساعة.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        /* ---------- custom reminders ---------- */
        SectionTitle3D("تذكيراتك الخاصة")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            if (settings.customReminders.isEmpty()) {
                Text(
                    "لسه ما عندكش تذكيرات خاصة. ضيف تذكيراً يومياً باسمك ووقتك، " +
                        "زي ورد أو دعاء أو صدقة.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(7.dp))
            }
            settings.customReminders.forEachIndexed { idx, reminder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MedallionIcon(DrawnKind.BELL, size = 38.dp, iconSize = 27.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            reminder.title,
                            color = SalawatiColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "يومياً عند ${displayTime(PrayerTimes.formatHhMm(reminder.hour, reminder.minute))}",
                            color = SalawatiColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Chip3D(text = "✎", selected = false) {
                        showTimePicker(context, reminder.hour, reminder.minute) { h, m ->
                            onUpdateSettings { s ->
                                s.copy(
                                    customReminders = s.customReminders.map {
                                        if (it.id == reminder.id) {
                                            it.copy(hour = h, minute = m)
                                        } else {
                                            it
                                        }
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = reminder.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { s ->
                                s.copy(
                                    customReminders = s.customReminders.map {
                                        if (it.id == reminder.id) {
                                            it.copy(enabled = enabled)
                                        } else {
                                            it
                                        }
                                    }
                                )
                            }
                        },
                        colors = zadSwitchColors()
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "حذف",
                        color = Color(0xFFFF9D8A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                ReminderScheduler.cancelCustom(context, reminder.id)
                                onUpdateSettings { s ->
                                    s.copy(
                                        customReminders = s.customReminders
                                            .filterNot { it.id == reminder.id }
                                    )
                                }
                                onShowToast("اتحذف تذكير «${reminder.title}»")
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                    )
                }
                if (idx < settings.customReminders.lastIndex) GoldDivider()
            }
            Spacer(modifier = Modifier.height(7.dp))
            GoldButton3D(text = "＋ إضافة تذكير") {
                newTitle = ""
                newHour = 8
                newMinute = 0
                showAddDialog = true
            }
        }

        /* ---------- home-screen widget ---------- */
        SectionTitle3D("ويدجت الشاشة الرئيسية")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.HOME, size = 40.dp, iconSize = 28.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "مواقيت الصلاة على شاشتك الرئيسية",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "الويدجت يعرض الصلاة القادمة ووقتها ومواقيت اليوم الخمسة، " +
                            "ويتحدث تلقائياً مع تغيير الإعدادات، والضغط عليه يفتح زاد.",
                        color = SalawatiColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (pinSupported) {
                GoldButton3D(text = "تثبيت الويدجت على الشاشة الرئيسية") {
                    val ok = try {
                        widgetManager?.requestPinAppWidget(
                            ComponentName(context, ZadWidgetProvider::class.java),
                            null,
                            null
                        ) == true
                    } catch (_: Throwable) {
                        false
                    }
                    if (!ok) {
                        onShowToast(
                            "اللانشر رفض التثبيت المباشر، ضيفه يدوياً: ضغطة طويلة على الشاشة الرئيسية ثم «الويدجت» ثم «زاد»"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "أو يدوياً: ضغطة طويلة على مكان فاضي في الشاشة الرئيسية، اختر «الويدجت»، ثم «زاد — مواقيت الصلاة».",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    "لانشر جهازك لا يدعم التثبيت المباشر من داخل التطبيق. " +
                        "ضيفه يدوياً: ضغطة طويلة على مكان فاضي في الشاشة الرئيسية، " +
                        "اختر «الويدجت» (Widgets)، دور على «زاد — مواقيت الصلاة» واسحبه لمكانه.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    /* ---------- add-custom-reminder dialog ---------- */
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = SalawatiColors.SheetBg,
            title = {
                Text(
                    "إضافة تذكير خاص",
                    color = SalawatiColors.TextPrimary,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it.take(60) },
                        label = { Text("اسم التذكير") },
                        placeholder = { Text("مثال: قراءة ورد المساء") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SalawatiColors.TextPrimary,
                            unfocusedTextColor = SalawatiColors.TextPrimary,
                            focusedBorderColor = SalawatiColors.Gold,
                            unfocusedBorderColor = Color(0xFF3D5A94),
                            cursorColor = SalawatiColors.Gold,
                            focusedLabelColor = SalawatiColors.Gold,
                            unfocusedLabelColor = SalawatiColors.TextSecondary,
                            focusedPlaceholderColor = SalawatiColors.TextDim,
                            unfocusedPlaceholderColor = SalawatiColors.TextDim
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "الوقت",
                            color = SalawatiColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Chip3D(
                            text = "✎ ${displayTime(PrayerTimes.formatHhMm(newHour, newMinute))}",
                            selected = true
                        ) {
                            showTimePicker(context, newHour, newMinute) { h, m ->
                                newHour = h
                                newMinute = m
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "هيتكرر يومياً في نفس الوقت، وتقدر تقفله أو تحذفه في أي لحظة.",
                        color = SalawatiColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newTitle.isNotBlank(),
                    onClick = {
                        val reminder = CustomReminder(
                            id = "custom_${System.currentTimeMillis()}",
                            title = newTitle.trim(),
                            hour = newHour,
                            minute = newMinute,
                            enabled = true
                        )
                        onUpdateSettings {
                            it.copy(customReminders = it.customReminders + reminder)
                        }
                        showAddDialog = false
                        onShowToast(
                            "اتضاف تذكير «${reminder.title}» يومياً عند " +
                                displayTime(PrayerTimes.formatHhMm(newHour, newMinute))
                        )
                    }
                ) {
                    Text(
                        "حفظ التذكير",
                        color = SalawatiColors.Gold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(
                        "إلغاء",
                        color = SalawatiColors.TextSecondary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        )
    }
}

/* ------------------------------- helpers ------------------------------- */

@Composable
private fun zadSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = SalawatiColors.GoldDeep,
    uncheckedThumbColor = Color(0xFFC9D4EA),
    uncheckedTrackColor = Color(0xFF1A2C52),
    uncheckedBorderColor = Color(0xFF3D5A94)
)

/**
 * A tappable duration box (v4.21): tapping any timing/duration in
 * prayer settings opens a dialog to choose it, instead of chips
 * directly on the page (ALaa's request).
 */
@Composable
private fun DurationChoiceRow(
    label: String,
    valueText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, SalawatiColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = SalawatiColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            valueText,
            color = SalawatiColors.Gold,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            "‹",
            color = SalawatiColors.Gold,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black
        )
    }
}

/** Dialog listing duration options; the current one is marked ✓. */
@Composable
private fun MinutesPickerDialog(
    title: String,
    options: List<Pair<Int, String>>,
    current: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalawatiColors.SheetBg,
        title = {
            Text(
                title,
                color = SalawatiColors.TextPrimary,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column {
                options.forEach { (minutes, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (minutes == current) {
                                    SalawatiColors.Gold.copy(alpha = 0.16f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable { onPick(minutes) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            label,
                            color = if (minutes == current) {
                                SalawatiColors.Gold
                            } else {
                                SalawatiColors.TextPrimary
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (minutes == current) {
                            Text(
                                "✓",
                                color = SalawatiColors.Gold,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "إلغاء",
                    color = SalawatiColors.TextSecondary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    )
}

@Composable
private fun ReminderTimeRow(
    icon: DrawnKind,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onEditTime: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MedallionIcon(icon, size = 40.dp, iconSize = 28.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = SalawatiColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                subtitle,
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Chip3D(text = "✎ تعديل", selected = false, onClick = onEditTime)
        Spacer(modifier = Modifier.width(6.dp))
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = zadSwitchColors()
        )
    }
}


private fun showTimePicker(
    context: Context,
    hour: Int,
    minute: Int,
    onPicked: (Int, Int) -> Unit
) {
    try {
        TimePickerDialog(
            context,
            { _, h, m -> onPicked(h, m) },
            hour.coerceIn(0, 23),
            minute.coerceIn(0, 59),
            false
        ).show()
    } catch (_: Throwable) {
    }
}

/** "HH:mm" (24h) → Arabic 12-hour display like «06:00 ص». */
private fun displayTime(hhMm: String): String {
    val hm = PrayerTimes.parseHhMm(hhMm) ?: return hhMm
    val suffix = if (hm.first < 12) "ص" else "م"
    var h = hm.first % 12
    if (h == 0) h = 12
    return String.format(Locale.US, "%02d:%02d %s", h, hm.second, suffix)
}

private fun remainingText(diffMillis: Long, tomorrow: Boolean): String {
    val totalMinutes = (diffMillis.coerceAtLeast(0) / 60_000L).toInt()
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    val core = when {
        h > 0 && m > 0 -> "بعد ${h}س ${m}د"
        h > 0 -> "بعد ${h} ساعة"
        m > 0 -> "بعد ${m} دقيقة"
        else -> "بعد أقل من دقيقة"
    }
    return if (tomorrow) "غداً · $core" else core
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    try {
        context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    } catch (_: Throwable) {
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "ملف صوتي من جهازك"
}

/** Same last-known-location approach as PrayerTabScreen in V3Screens. */
private fun updateLocationFromDevice(
    context: Context,
    onSetLocation: (Double, Double, String) -> Unit,
    onShowToast: (String) -> Unit
) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: android.location.Location? = null
        for (provider in providers) {
            try {
                @Suppress("MissingPermission")
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null && (best == null || loc.time > best.time)) best = loc
            } catch (_: Throwable) {
            }
        }
        if (best != null) {
            onSetLocation(
                best.latitude,
                best.longitude,
                String.format(
                    Locale.US,
                    "موقعي الحالي (%.3f, %.3f)",
                    best.latitude,
                    best.longitude
                )
            )
            onShowToast("تم تحديث الموقع وحساب المواقيت عليه")
        } else {
            onShowToast("لسه مفيش موقع معروف للجهاز، جرّب تفتح خرائط جوجل لحظة وبعدين ارجع")
        }
    } catch (_: Throwable) {
        onShowToast("تعذّر قراءة موقع الجهاز")
    }
}

/**
 * «تذكير الصلاة على النبي ﷺ» settings page (v4.19, embedded voice and
 * interval dialog v4.20): opened by tapping the salawat card. The
 * default sound is the salawat voice embedded in the app itself; a
 * device file can replace it (preview/delete returns to embedded).
 * Tapping the repeat-time box opens a dialog to choose the interval
 * (5/10/15/30/60 minutes). Sound only, around the clock (v4.24).
 */
@Composable
fun SalawatSettingsScreen(
    state: UiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetSalawat: (Boolean, Int?) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings

    val previewPlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    var previewing by remember { mutableStateOf(false) }

    fun stopPreview() {
        try {
            previewPlayer.value?.stop()
        } catch (_: Throwable) {
        }
        try {
            previewPlayer.value?.release()
        } catch (_: Throwable) {
        }
        previewPlayer.value = null
        previewing = false
    }

    fun startPreview() {
        stopPreview()
        // No file chosen: preview the voice embedded in the app.
        val previewUri = settings.salawatSoundUri.ifBlank {
            EmbeddedSounds.uri(context, EmbeddedSounds.SALAWAT)?.toString() ?: ""
        }
        if (previewUri.isBlank()) {
            onShowToast("تعذّر تشغيل المعاينة")
            return
        }
        try {
            val player = MediaPlayer()
            previewPlayer.value = player
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            val pv = kotlin.math.sqrt(
                settings.adhanVolumePercent.coerceIn(0, 100) / 100f
            )
            player.setVolume(pv, pv)
            player.setDataSource(context, Uri.parse(previewUri))
            player.setOnPreparedListener {
                try {
                    it.start()
                    previewing = true
                } catch (_: Throwable) {
                    stopPreview()
                    onShowToast("تعذّر تشغيل المعاينة")
                }
            }
            player.setOnCompletionListener { stopPreview() }
            player.setOnErrorListener { _, _, _ ->
                stopPreview()
                onShowToast("تعذّر تشغيل هذا الملف، جرّب ملفاً آخر بصيغة mp3 أو m4a")
                true
            }
            player.prepareAsync()
        } catch (_: Throwable) {
            stopPreview()
            onShowToast("تعذّر تشغيل هذا الملف، جرّب ملفاً آخر بصيغة mp3 أو m4a")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                previewPlayer.value?.release()
            } catch (_: Throwable) {
            }
            previewPlayer.value = null
        }
    }

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Throwable) {
        }
        stopPreview()
        val name = queryDisplayName(context, uri)
        onUpdateSettings {
            it.copy(salawatSoundUri = uri.toString(), salawatSoundName = name)
        }
        onShowToast("تم اختيار صوت التذكير: $name")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("salawat-settings"))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.HEART, size = 44.dp, iconSize = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ToggleRow3D(
                        title = "تذكير الصلاة على النبي ﷺ",
                        subtitle = "يشتغل كل ${settings.salawatIntervalMin} دقيقة، " +
                            if (settings.salawatPauseEnabled) {
                                "وساكت في فترة التوقف من " +
                                    "${displayTime(settings.salawatPauseStart)} لحد " +
                                    "${displayTime(settings.salawatPauseEnd)}، " +
                                    "صوت بس من غير إشعار"
                            } else {
                                "طول اليوم، صوت بس من غير إشعار"
                            },
                        checked = settings.salawatEnabled,
                        onCheckedChange = { onSetSalawat(it, null) }
                    )
                }
            }
        }

        SectionTitle3D("وقت تكرار صوت الذكر")
        var showIntervalDialog by remember { mutableStateOf(false) }
        // Tapping the repeat-time box opens a dialog to choose the time
        // (ALaa, v4.20) instead of choosing directly on the page.
        Card3D(
            corner = 20.dp,
            contentPadding = 11.dp,
            onClick = { showIntervalDialog = true }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.BELL, size = 44.dp, iconSize = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "وقت التذكير",
                        color = SalawatiColors.TextPrimary,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "الصوت يشتغل بعد كل " + when (settings.salawatIntervalMin) {
                            30 -> "نص ساعة"
                            60 -> "ساعة"
                            else -> "${settings.salawatIntervalMin} دقائق"
                        } + " — دوس هنا عشان تختار الوقت",
                        color = SalawatiColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "‹",
                    color = SalawatiColors.Gold,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                if (settings.salawatPauseEnabled) {
                    "الصوت بيشتغل بالتكرار اللي تختاره برا فترة التوقف، " +
                        "من غير إشعار في الستارة."
                } else {
                    "الصوت بيشتغل طول اليوم بالتكرار اللي تختاره، من غير إشعار في الستارة."
                },
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (showIntervalDialog) {
            AlertDialog(
                onDismissRequest = { showIntervalDialog = false },
                containerColor = SalawatiColors.SheetBg,
                title = {
                    Text(
                        "اختار وقت التذكير",
                        color = SalawatiColors.TextPrimary,
                        fontWeight = FontWeight.Black
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "صوت الصلاة على النبي ﷺ يشتغل بعد كل:",
                            color = SalawatiColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        listOf(5, 10, 15, 30, 60).forEach { minutes ->
                            val selected = settings.salawatIntervalMin == minutes
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) {
                                            SalawatiColors.Gold.copy(alpha = 0.18f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) {
                                            SalawatiColors.Gold
                                        } else {
                                            SalawatiColors.Gold.copy(alpha = 0.3f)
                                        },
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        onSetSalawat(settings.salawatEnabled, minutes)
                                        showIntervalDialog = false
                                        onShowToast(
                                            if (minutes == 60) {
                                                "هيشتغل صوت الذكر كل ساعة"
                                            } else {
                                                "هيشتغل صوت الذكر كل $minutes دقيقة"
                                            }
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (selected) "●" else "○",
                                    color = SalawatiColors.Gold,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    when (minutes) {
                                        30 -> "نص ساعة"
                                        60 -> "ساعة"
                                        else -> "$minutes دقائق"
                                    },
                                    color = SalawatiColors.TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showIntervalDialog = false }) {
                        Text("إغلاق", fontWeight = FontWeight.Black, color = SalawatiColors.Gold)
                    }
                }
            )
        }

        SectionTitle3D("فترة توقف التذكير")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.MOON, size = 44.dp, iconSize = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ToggleRow3D(
                        title = "فترة توقف من اختياري",
                        subtitle = if (settings.salawatPauseEnabled) {
                            "التذكير ساكت من ${displayTime(settings.salawatPauseStart)}" +
                                " لحد ${displayTime(settings.salawatPauseEnd)}،" +
                                " ويكمل بعدها على طول"
                        } else {
                            "مقفولة: التذكير بيشتغل طول اليوم." +
                                " فعّلها واختار وقت التذكير ميشتغلش فيه"
                        },
                        checked = settings.salawatPauseEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(salawatPauseEnabled = enabled) }
                            onShowToast(
                                if (enabled) {
                                    "اتفعّلت فترة التوقف من " +
                                        "${displayTime(settings.salawatPauseStart)} لحد " +
                                        displayTime(settings.salawatPauseEnd)
                                } else {
                                    "اتقفلت فترة التوقف، التذكير هيشتغل طول اليوم"
                                }
                            )
                        }
                    )
                }
            }
            if (settings.salawatPauseEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip3D(
                        text = "يبدأ التوقف: ${displayTime(settings.salawatPauseStart)}",
                        selected = false
                    ) {
                        val hm = PrayerTimes.parseHhMm(settings.salawatPauseStart)
                            ?: (23 to 0)
                        showTimePicker(context, hm.first, hm.second) { h, m ->
                            onUpdateSettings {
                                it.copy(
                                    salawatPauseStart = PrayerTimes.formatHhMm(h, m)
                                )
                            }
                        }
                    }
                    Chip3D(
                        text = "ينتهي التوقف: ${displayTime(settings.salawatPauseEnd)}",
                        selected = false
                    ) {
                        val hm = PrayerTimes.parseHhMm(settings.salawatPauseEnd)
                            ?: (6 to 0)
                        showTimePicker(context, hm.first, hm.second) { h, m ->
                            onUpdateSettings {
                                it.copy(
                                    salawatPauseEnd = PrayerTimes.formatHhMm(h, m)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "دوس على الوقت عشان تغيّره. الفترة ممكن تعدّي نص الليل، " +
                        "زي من 11 بالليل لحد 6 الصبح، والتذكير يكمل بعدها " +
                        "من غير ما يتكدس. لو البداية والنهاية نفس الوقت " +
                        "يبقى مفيش توقف.",
                    color = SalawatiColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        SectionTitle3D("اختيار صوت التذكير")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MedallionIcon(DrawnKind.BELL, size = 44.dp, iconSize = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (settings.salawatSoundUri.isBlank()) {
                            "الصوت الحالي: المدمج في التطبيق"
                        } else {
                            "الصوت الحالي: " +
                                settings.salawatSoundName.ifBlank { "ملف صوتي من جهازك" }
                        },
                        color = SalawatiColors.TextPrimary,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (settings.salawatSoundUri.isBlank()) {
                            "صوت جوه التطبيق نفسه بيقول «اللهم صلِّ وسلِّم " +
                                "على نبينا محمد»، من غير ما تختار ملف، " +
                                "أو اختر صوتاً من ملفاتك يشتغل مكانه"
                        } else {
                            "ملف من جهازك يُشغَّل كل وقت التكرار اللي اخترته"
                        },
                        color = SalawatiColors.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip3D(
                    text = if (previewing) "⏸ إيقاف المعاينة" else "▶ معاينة",
                    selected = previewing
                ) {
                    if (previewing) stopPreview() else startPreview()
                }
                if (settings.salawatSoundUri.isNotBlank()) {
                    Chip3D(text = "حذف الصوت والرجوع للمدمج", selected = false) {
                        stopPreview()
                        onUpdateSettings {
                            it.copy(salawatSoundUri = "", salawatSoundName = "")
                        }
                        onShowToast("رجعنا لصوت التذكير المدمج في التطبيق")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoldButton3D(
                text = if (settings.salawatSoundUri.isBlank()) {
                    "اختيار صوت من الملفات"
                } else {
                    "استبدال الملف"
                }
            ) {
                try {
                    audioLauncher.launch(arrayOf("audio/*"))
                } catch (_: Throwable) {
                    onShowToast("لا يوجد تطبيق لاختيار الملفات على هذا الجهاز")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "الصيغ المدعومة: mp3 / m4a / ogg / wav. اختر ملفاً قصيراً واضحاً، " +
                    "وسيُحفظ اختيارك ويشتغل كل وقت التكرار حتى بعد إعادة تشغيل الجهاز. " +
                    "لو اتحذف الملف من مكانه، هنرجع تلقائياً للصوت المدمج في التطبيق.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
