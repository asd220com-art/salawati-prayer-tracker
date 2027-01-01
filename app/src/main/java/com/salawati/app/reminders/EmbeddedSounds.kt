package com.salawati.app.reminders

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.File

/**
 * The app's own built-in sounds (v4.21, recordings ALaa sent himself): the salawat reminder voice and
 * the iqama voice, embedded in the APK itself (see [EmbeddedSoundData])
 * so they play with no file chosen and no internet. Decoded once to a
 * private file; a size check re-decodes if the file was damaged or an
 * older version left a different one. A user-chosen file still wins;
 * deleting it returns to these.
 */
object EmbeddedSounds {
    const val SALAWAT = "salawat"
    const val IQAMA = "iqama"
    const val ADHAN = "adhan"
    const val PRE_PRAYER = "pre_prayer"
    const val PRE_FAJR = "pre_fajr"

    /** File for [kind] ("salawat"/"iqama"), decoding it if needed. */
    fun file(context: Context, kind: String): File? {
        val (chunks, expectedBytes, fileName) = when (kind) {
            SALAWAT -> Triple(
                EmbeddedSoundData.SALAWAT_B64,
                EmbeddedSoundData.SALAWAT_BYTES,
                "zad_salawat_embedded_v2.mp3"
            )
            IQAMA -> Triple(
                EmbeddedSoundData.IQAMA_B64,
                EmbeddedSoundData.IQAMA_BYTES,
                "zad_iqama_embedded_v2.mp3"
            )
            ADHAN -> Triple(
                EmbeddedSoundData.ADHAN_B64,
                EmbeddedSoundData.ADHAN_BYTES,
                "zad_adhan_embedded_v1.mp3"
            )
            PRE_PRAYER -> Triple(
                EmbeddedSoundData.PRE_PRAYER_B64,
                EmbeddedSoundData.PRE_PRAYER_BYTES,
                "zad_pre_prayer_embedded_v1.mp3"
            )
            PRE_FAJR -> Triple(
                EmbeddedSoundData.PRE_FAJR_B64,
                EmbeddedSoundData.PRE_FAJR_BYTES,
                "zad_pre_fajr_embedded_v1.mp3"
            )
            else -> return null
        }
        return try {
            val dir = File(context.applicationContext.filesDir, "embedded_sounds")
            if (!dir.exists()) dir.mkdirs()
            val out = File(dir, fileName)
            if (!out.exists() || out.length() != expectedBytes.toLong()) {
                val tmp = File(dir, "$fileName.tmp")
                tmp.outputStream().use { stream ->
                    chunks.forEach { chunk ->
                        stream.write(Base64.decode(chunk, Base64.DEFAULT))
                    }
                }
                if (tmp.length() != expectedBytes.toLong()) {
                    tmp.delete()
                    return null
                }
                if (out.exists()) out.delete()
                if (!tmp.renameTo(out)) {
                    tmp.copyTo(out, overwrite = true)
                    tmp.delete()
                }
            }
            if (out.exists() && out.length() == expectedBytes.toLong()) out else null
        } catch (_: Throwable) {
            null
        }
    }

    /** Playable Uri for the embedded [kind], or null if decoding failed. */
    fun uri(context: Context, kind: String): Uri? =
        file(context, kind)?.let { Uri.fromFile(it) }
}
