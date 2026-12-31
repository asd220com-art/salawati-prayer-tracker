package com.salawati.app.reminders

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Muezzin sound library (v4.21): a small catalog of adhan recordings
 * whose licenses were verified on their source pages (Wikimedia
 * Commons / Freesound, checked 2026-12-31). Nothing is bundled in the
 * APK: the user previews by streaming from the source, downloads the
 * ones he likes into the app's private storage, and then they play
 * offline at adhan time through the normal custom-sound settings
 * (adhanSoundUri / fajrAdhanSoundUri hold the downloaded file:// URI).
 *
 * Attribution: every entry carries its recorder/muezzin, license and
 * source page, shown in the library screen itself (مصادر الأصوات).
 * Where the muezzin's name or the recording country is not stated by
 * the source, it says so plainly instead of inventing one.
 */
data class AdhanLibraryEntry(
    val id: String,
    /** Arabic display name of the adhan. */
    val title: String,
    /** Muezzin name when the source states it, else the recorder. */
    val ownerLabel: String,
    val countryName: String,
    /** Flag emoji used as the country thumbnail. */
    val flag: String,
    val durationSec: Int,
    val sizeBytes: Long,
    val downloadUrl: String,
    val fileExtension: String,
    val license: String,
    val sourceName: String,
    val sourceUrl: String
) {
    val durationLabel: String
        get() = "%d:%02d".format(durationSec / 60, durationSec % 60)
    val sizeLabel: String
        get() = "%.1f MB".format(sizeBytes / 1_000_000.0)
    /** Name stored in settings when this sound is chosen. */
    val settingsName: String get() = "$title — $ownerLabel"
}

object AdhanLibrary {

    val entries: List<AdhanLibraryEntry> = listOf(
        AdhanLibraryEntry(
            id = "madinah_prophet_mosque",
            title = "أذان المسجد النبوي — المدينة المنورة",
            ownerLabel = "تسجيل ejaz215 (اسم المؤذن غير مذكور في المصدر)",
            countryName = "السعودية",
            flag = "🇸🇦",
            durationSec = 187,
            sizeBytes = 2_840_000,
            downloadUrl = "https://upload.wikimedia.org/wikipedia/commons/7/7c/" +
                "33937_ejaz215_call-to-prayer-from-the-prophet-s-mo.ogg",
            fileExtension = "ogg",
            license = "CC BY 3.0",
            sourceName = "Wikimedia Commons",
            sourceUrl = "https://commons.wikimedia.org/wiki/" +
                "File:33937_ejaz215_call-to-prayer-from-the-prophet-s-mo.ogg"
        ),
        AdhanLibraryEntry(
            id = "marrakech_morocco",
            title = "أذان مراكش",
            ownerLabel = "تسجيل brightonmatt2 (اسم المؤذن غير مذكور في المصدر)",
            countryName = "المغرب",
            flag = "🇲🇦",
            durationSec = 138,
            sizeBytes = 3_061_584,
            downloadUrl = "https://cdn.freesound.org/previews/338/338239_1292607-hq.mp3",
            fileExtension = "mp3",
            license = "CC0 1.0",
            sourceName = "Freesound",
            sourceUrl = "https://freesound.org/people/brightonmatt2/sounds/338239"
        ),
        AdhanLibraryEntry(
            id = "nigeria_call",
            title = "أذان من نيجيريا",
            ownerLabel = "تسجيل Isaacayodele32 (اسم المؤذن غير مذكور في المصدر)",
            countryName = "نيجيريا",
            flag = "🇳🇬",
            durationSec = 65,
            sizeBytes = 625_484,
            downloadUrl = "https://upload.wikimedia.org/wikipedia/commons/6/68/Call_to_prayer.ogg",
            fileExtension = "ogg",
            license = "CC BY-SA 4.0",
            sourceName = "Wikimedia Commons",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Call_to_prayer.ogg"
        ),
        AdhanLibraryEntry(
            id = "aaqib_azeez",
            title = "أذان بصوت عاقب عزيز",
            ownerLabel = "المؤذن: Aaqib Azeez — تسجيل Atcovi",
            countryName = "بلد التسجيل غير مذكور في المصدر",
            flag = "🌍",
            durationSec = 87,
            sizeBytes = 1_380_000,
            downloadUrl = "https://upload.wikimedia.org/wikipedia/commons/7/7d/" +
                "The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3",
            fileExtension = "mp3",
            license = "CC0 1.0",
            sourceName = "Wikimedia Commons",
            sourceUrl = "https://commons.wikimedia.org/wiki/" +
                "File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3"
        ),
        AdhanLibraryEntry(
            id = "beautiful_adhan",
            title = "أذان هادئ (Beautiful Adhan)",
            ownerLabel = "تسجيل Adam-synagda (اسم المؤذن غير مذكور في المصدر)",
            countryName = "بلد التسجيل غير مذكور في المصدر",
            flag = "🌍",
            durationSec = 154,
            sizeBytes = 1_229_032,
            downloadUrl = "https://upload.wikimedia.org/wikipedia/commons/b/b0/Beautiful_adhan.ogg",
            fileExtension = "ogg",
            license = "CC0 1.0",
            sourceName = "Wikimedia Commons",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg"
        ),
        AdhanLibraryEntry(
            id = "azan_andrewler",
            title = "أذان كامل",
            ownerLabel = "تسجيل Andrewler (اسم المؤذن غير مذكور في المصدر)",
            countryName = "بلد التسجيل غير مذكور في المصدر",
            flag = "🌍",
            durationSec = 183,
            sizeBytes = 1_473_809,
            downloadUrl = "https://upload.wikimedia.org/wikipedia/commons/8/86/Azan.ogg",
            fileExtension = "ogg",
            license = "CC BY-SA 4.0",
            sourceName = "Wikimedia Commons",
            sourceUrl = "https://commons.wikimedia.org/wiki/File:Azan.ogg"
        )
    )

    private fun libraryDir(context: Context): File =
        File(context.filesDir, "adhan_library").apply { mkdirs() }

    fun localFile(context: Context, entry: AdhanLibraryEntry): File =
        File(libraryDir(context), "${entry.id}.${entry.fileExtension}")

    fun isDownloaded(context: Context, entry: AdhanLibraryEntry): Boolean {
        val f = localFile(context, entry)
        return f.exists() && f.length() > 50_000
    }

    fun localUri(context: Context, entry: AdhanLibraryEntry): String =
        Uri.fromFile(localFile(context, entry)).toString()

    fun delete(context: Context, entry: AdhanLibraryEntry) {
        try {
            localFile(context, entry).delete()
        } catch (_: Throwable) {
        }
    }

    /**
     * Downloads [entry] into private storage with progress (0..100,
     * or -1 when the size is unknown). Blocking: call on IO. The file
     * is verified (size + a readable audio duration) before it counts
     * as downloaded; on any failure the partial file is removed and
     * false is returned so the UI can show an Arabic error.
     */
    fun download(
        context: Context,
        entry: AdhanLibraryEntry,
        onProgress: (Int) -> Unit
    ): Boolean {
        val target = localFile(context, entry)
        val partial = File(target.parentFile, target.name + ".part")
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(entry.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Salawati-Android")
            }
            if (conn.responseCode !in 200..299) return false
            val total = conn.contentLengthLong
            var done = 0L
            var lastPercent = -2
            conn.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        val percent = if (total > 0) {
                            ((done * 100) / total).toInt().coerceIn(0, 100)
                        } else {
                            -1
                        }
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent)
                        }
                    }
                }
            }
            if (partial.length() < 50_000) {
                partial.delete()
                return false
            }
            // Integrity: the file must parse as audio with a real duration.
            val retriever = MediaMetadataRetriever()
            val durationMs = try {
                retriever.setDataSource(partial.absolutePath)
                retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
            } catch (_: Throwable) {
                0L
            } finally {
                try {
                    retriever.release()
                } catch (_: Throwable) {
                }
            }
            if (durationMs < 10_000) {
                partial.delete()
                return false
            }
            if (target.exists()) target.delete()
            partial.renameTo(target)
        } catch (_: Throwable) {
            try {
                partial.delete()
            } catch (_: Throwable) {
            }
            false
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }
}
