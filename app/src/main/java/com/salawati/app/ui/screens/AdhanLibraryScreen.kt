package com.salawati.app.ui.screens

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salawati.app.model.AppSettings
import com.salawati.app.reminders.AdhanLibrary
import com.salawati.app.reminders.AdhanLibraryEntry
import com.salawati.app.ui.UiState
import com.salawati.app.ui.components.Card3D
import com.salawati.app.ui.components.Chip3D
import com.salawati.app.ui.components.SectionTitle3D
import com.salawati.app.ui.components.rememberSessionScrollState
import com.salawati.app.ui.theme.SalawatiColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * «مكتبة أصوات المؤذنين» (v4.21): each adhan shows its name, its
 * owner (muezzin when the source states it, otherwise the recorder),
 * a flag thumbnail of the recording's country, duration and size.
 * Preview streams from the source before downloading; download saves
 * it on the phone for offline use; then «استخدام» makes it the adhan
 * sound (or the Fajr-only sound when opened from the Fajr card).
 * Licenses/sources are credited on every card (مصادر الأصوات).
 */
@Composable
fun AdhanLibraryScreen(
    state: UiState,
    forFajr: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings
    val scope = rememberCoroutineScope()

    val previewPlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    var previewId by remember { mutableStateOf<String?>(null) }
    var previewLoadingId by remember { mutableStateOf<String?>(null) }
    // entryId -> progress percent (-1 = unknown size), absent = idle
    val downloads = remember { mutableStateMapOf<String, Int>() }
    var refreshTick by remember { mutableStateOf(0) }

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
        previewId = null
        previewLoadingId = null
    }

    fun startPreview(entry: AdhanLibraryEntry) {
        stopPreview()
        previewLoadingId = entry.id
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
            // Downloaded sounds preview from the phone; the rest stream
            // from the source so he hears before downloading.
            if (AdhanLibrary.isDownloaded(context, entry)) {
                player.setDataSource(
                    context, Uri.parse(AdhanLibrary.localUri(context, entry))
                )
            } else {
                player.setDataSource(entry.downloadUrl)
            }
            player.setOnPreparedListener {
                try {
                    it.start()
                    previewId = entry.id
                    previewLoadingId = null
                } catch (_: Throwable) {
                    stopPreview()
                    onShowToast("تعذّر تشغيل المعاينة، اتأكد من النت وجرّب تاني")
                }
            }
            player.setOnCompletionListener { stopPreview() }
            player.setOnErrorListener { _, _, _ ->
                stopPreview()
                onShowToast("تعذّر تشغيل المعاينة، اتأكد من النت وجرّب تاني")
                true
            }
            player.prepareAsync()
        } catch (_: Throwable) {
            stopPreview()
            onShowToast("تعذّر تشغيل المعاينة، اتأكد من النت وجرّب تاني")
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

    fun chosenUri(): String =
        if (forFajr) settings.fajrAdhanSoundUri else settings.adhanSoundUri

    fun useEntry(entry: AdhanLibraryEntry) {
        stopPreview()
        val uri = AdhanLibrary.localUri(context, entry)
        if (forFajr) {
            onUpdateSettings {
                it.copy(fajrAdhanSoundUri = uri, fajrAdhanSoundName = entry.settingsName)
            }
            onShowToast("بقى أذان الفجر بصوت: ${entry.title}")
        } else {
            onUpdateSettings {
                it.copy(adhanSoundUri = uri, adhanSoundName = entry.settingsName)
            }
            onShowToast("بقى صوت الأذان: ${entry.title}")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberSessionScrollState("adhan-library-$forFajr"))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Text(
                if (forFajr) {
                    "اختر صوت أذان الفجر لوحده، وباقي الصلوات تفضل على صوتها."
                } else {
                    "اختر صوت المؤذن اللي يعجبك لكل الصلوات."
                },
                color = SalawatiColors.TextPrimary,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "دوس ▶ معاينة عشان تسمع الصوت قبل ما تحمّله، وحمّله مرة واحدة " +
                    "وبعدين هيشتغل من موبايلك من غير نت. الأصوات مش جوه التطبيق " +
                    "عشان حجمه ما يكبرش.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        SectionTitle3D(if (forFajr) "أصوات أذان الفجر" else "أصوات المؤذنين")

        // Read once per refresh so download/delete states re-render.
        val tick = refreshTick
        AdhanLibrary.entries.forEach { entry ->
            val downloaded = remember(entry.id, tick) {
                AdhanLibrary.isDownloaded(context, entry)
            }
            val isChosen = downloaded && chosenUri() ==
                AdhanLibrary.localUri(context, entry)
            val progress = downloads[entry.id]

            Card3D(corner = 20.dp, contentPadding = 11.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Country flag thumbnail with the country name under it.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF24468C), Color(0xFF0D1E42))
                                    )
                                )
                                .border(
                                    1.2.dp,
                                    SalawatiColors.Gold.copy(alpha = 0.8f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(entry.flag, fontSize = 30.sp)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            entry.countryName,
                            color = SalawatiColors.Gold,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(76.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.title,
                            color = SalawatiColors.TextPrimary,
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            entry.ownerLabel,
                            color = SalawatiColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "المدة ${entry.durationLabel} · الحجم ${entry.sizeLabel}" +
                                if (isChosen) {
                                    if (forFajr) " · صوت الفجر الحالي ✓"
                                    else " · صوت الأذان الحالي ✓"
                                } else if (downloaded) {
                                    " · محمّل على موبايلك ✓"
                                } else {
                                    ""
                                },
                            color = if (isChosen || downloaded) {
                                SalawatiColors.Gold
                            } else {
                                SalawatiColors.TextSecondary
                            },
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (progress != null) {
                    Text(
                        if (progress >= 0) {
                            "بيتحمّل دلوقتي… $progress%"
                        } else {
                            "بيتحمّل دلوقتي…"
                        },
                        color = SalawatiColors.Gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    if (progress >= 0) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            color = SalawatiColors.Gold,
                            trackColor = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            color = SalawatiColors.Gold,
                            trackColor = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip3D(
                        text = when {
                            previewId == entry.id -> "⏸ إيقاف"
                            previewLoadingId == entry.id -> "⏳ بيجهّز…"
                            else -> "▶ معاينة"
                        },
                        selected = previewId == entry.id
                    ) {
                        if (previewId == entry.id || previewLoadingId == entry.id) {
                            stopPreview()
                        } else {
                            startPreview(entry)
                        }
                    }
                    when {
                        progress != null -> {
                            // Downloading: progress bar above says it all.
                        }
                        !downloaded -> {
                            Chip3D(text = "⬇ تحميل", selected = false) {
                                downloads[entry.id] = -1
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        AdhanLibrary.download(context, entry) { p ->
                                            scope.launch { downloads[entry.id] = p }
                                        }
                                    }
                                    downloads.remove(entry.id)
                                    refreshTick++
                                    onShowToast(
                                        if (ok) {
                                            "اتحمّل «${entry.title}» على موبايلك، " +
                                                "دوس استخدام عشان يبقى صوت الأذان"
                                        } else {
                                            "التحميل ما كملش، اتأكد من النت وجرّب تاني"
                                        }
                                    )
                                }
                            }
                        }
                        else -> {
                            if (!isChosen) {
                                Chip3D(text = "✓ استخدام", selected = true) {
                                    useEntry(entry)
                                }
                            }
                            Chip3D(text = "🗑 حذف التحميل", selected = false) {
                                stopPreview()
                                val wasChosen = isChosen
                                AdhanLibrary.delete(context, entry)
                                if (wasChosen) {
                                    if (forFajr) {
                                        onUpdateSettings {
                                            it.copy(
                                                fajrAdhanSoundUri = "",
                                                fajrAdhanSoundName = ""
                                            )
                                        }
                                    } else {
                                        onUpdateSettings {
                                            it.copy(
                                                adhanSoundUri = "",
                                                adhanSoundName = ""
                                            )
                                        }
                                    }
                                }
                                refreshTick++
                                onShowToast(
                                    if (wasChosen) {
                                        "اتحذف التحميل ورجع الصوت للافتراضي"
                                    } else {
                                        "اتحذف «${entry.title}» من موبايلك"
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    "المصدر: ${entry.sourceName} · الرخصة: ${entry.license} · " +
                        "دوس هنا لصفحة التسجيل الأصلية",
                    color = SalawatiColors.TextDim,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            try {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(entry.sourceUrl)
                                    )
                                )
                            } catch (_: Throwable) {
                                onShowToast("تعذّر فتح صفحة المصدر")
                            }
                        }
                        .padding(vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        SectionTitle3D("مصادر الأصوات وحقوقها")
        Card3D(corner = 20.dp, contentPadding = 11.dp) {
            Text(
                "كل الأصوات دي تسجيلات حرة الرخصة من Wikimedia Commons وFreesound، " +
                    "اتأكدنا من رخصة كل تسجيل وصاحبه من صفحة مصدره، ومكتوب فوق كل " +
                    "صوت اسم صاحبه ورخصته وبلده لو مذكور في المصدر. مفيش في القائمة " +
                    "تسجيلات تجارية ولا أصوات مؤذنين مشهورين مأخوذة من يوتيوب، " +
                    "عشان حقوق أصحابها. لو عندك صوت مؤذن تحبه، تقدر تختاره من " +
                    "ملفات موبايلك من إعدادات الصلاة زي ما هو.",
                color = SalawatiColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
