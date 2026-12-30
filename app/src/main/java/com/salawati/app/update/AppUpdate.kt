package com.salawati.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val apkName: String
)

/**
 * Self-update via GitHub Releases of the app repository.
 * The workflow publishes a release tagged v<versionName> with the signed APK
 * on every push to main (when the tag does not exist yet).
 */
object AppUpdate {

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/asd220com-art/salawati-prayer-tracker/releases/latest"

    const val WHATS_NEW_TITLE = "ما الجديد في صلواتي؟"

    const val WHATS_NEW_TEXT =
        "• شكل جديد كحلي ودهبي: كروت ثلاثية الأبعاد بحواف مضيئة وأيقونات مرسومة وخط عريض.\n" +
            "• مواقيت صلاة محسوبة على جهازك بطريقة الهيئة المصرية، مع مؤذن لكل صلاة.\n" +
            "• الأذكار: الصباح والمساء وبعد الصلاة والنوم والاستيقاظ والمفضلة، بعدّاد لكل ذكر.\n" +
            "• مسبحة إلكترونية بصيغ متعددة وهدف واهتزاز، وكل عدّة بتتسجل في إحصائياتك.\n" +
            "• تذكير صوتي بالصلاة على النبي ﷺ تقدر تفعّله أو تلغيه وتختار فاصلته.\n" +
            "• إحصائيات أسبوع وشهر: سجل الصلاة، وعدّ كل ذكر، وملخص أسبوعي يوصلك كل جمعة.\n" +
            "• اتجاه القبلة، وتسجيل جوجل ونسخة احتياطية على Drive وتحديث من داخل التطبيق."

    fun currentVersion(context: Context): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: "0.0.0"
        } catch (_: Throwable) {
            "0.0.0"
        }
    }

    /** Blocking network call; invoke from a background dispatcher. */
    fun fetchLatestRelease(): ReleaseInfo? {
        val conn = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Salawati-Android")
        }
        try {
            if (conn.responseCode == 404) return null
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim()
            val version = tag.removePrefix("v").removePrefix("V")
            if (version.isBlank()) return null
            val notes = json.optString("body", "").trim()
            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkName = "salawati-update.apk"
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        apkName = name
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) return null
            return ReleaseInfo(version, notes, apkUrl, apkName)
        } finally {
            conn.disconnect()
        }
    }

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remote = parseVersion(remoteVersion)
        val current = parseVersion(currentVersion)
        val size = maxOf(remote.size, current.size)
        for (i in 0 until size) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersion(version: String): List<Int> =
        version.split(".").map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }

    /** Blocking download; invoke from a background dispatcher. */
    fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, release.apkName.ifBlank { "salawati-update.apk" })
        val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 60000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Salawati-Android")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val total = conn.contentLengthLong
            var downloaded = 0L
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            onProgress(1f)
            return target
        } finally {
            conn.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + context.packageName)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun installApk(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
