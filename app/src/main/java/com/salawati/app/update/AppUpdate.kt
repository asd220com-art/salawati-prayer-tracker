package com.salawati.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    const val WHATS_NEW_TITLE = "ما الجديد في زاد؟"

    const val WHATS_NEW_TEXT =
        "• سجل الأيام بقى شبكة زي ما طلبت: أعمدة أيام وأيقونات الصلوات ثابتة على اليمين، وكل مربع ملوّن بحالة الصلاة، ودوس على أي مربع لتعديله.\n" +
            "• حجم الخط بقى مضبوط في التطبيق كله: لما تكبّره الكلام والمربعات بيكبروا مع بعض من غير ما الصفحات تضيق أو الكلام يخرج عن مربعه.\n" +
            "• التحديث بقى أوضح: لو في نسخة جديدة هيظهر شريط فوق خالص فيه تحميل بشريط تقدم، وبعد التحميل يفتح التثبيت على طول.\n" +
            "• الأذكار كترت بروح حصن المسلم وبمربعات أصغر: تصنيفات كتير لمواقف اليوم كله."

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

/**
 * Single in-app update flow shared by the automatic check on app open and
 * the manual «تحقق من نسخة جديدة» button. State lives here so the top
 * banner (in the layout flow, pushing content down) shows availability,
 * real download progress, and the install step from anywhere in the app.
 *
 * Note: this checks GitHub Releases. Until the owner pastes the release
 * workflow, no Release exists and the check simply finds nothing.
 * Android always shows its own install confirmation; it cannot be skipped.
 */
object UpdateCenter {
    var release by androidx.compose.runtime.mutableStateOf<ReleaseInfo?>(null)
        private set
    var downloading by androidx.compose.runtime.mutableStateOf(false)
        private set
    var progress by androidx.compose.runtime.mutableFloatStateOf(0f)
        private set
    var checking by androidx.compose.runtime.mutableStateOf(false)
        private set
    var downloadedFile by androidx.compose.runtime.mutableStateOf<File?>(null)
        private set
    var needsInstallPermission by androidx.compose.runtime.mutableStateOf(false)
        private set
    private var dismissedVersion: String = ""

    private val scope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.Dispatchers.Main + kotlinx.coroutines.SupervisorJob()
    )

    /** Automatic check on app open, throttled to once per 6 hours. */
    fun checkOnOpen(context: Context) {
        val prefs = context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
        val last = prefs.getLong("last_update_check", 0L)
        if (System.currentTimeMillis() - last < 6 * 60 * 60 * 1000L) return
        prefs.edit().putLong("last_update_check", System.currentTimeMillis()).apply()
        check(context, manual = false, onMessage = {})
    }

    fun checkManual(context: Context, onMessage: (String) -> Unit) {
        val ready = downloadedFile
        if (ready != null) {
            install(context)
            return
        }
        check(context, manual = true, onMessage = onMessage)
    }

    private fun check(context: Context, manual: Boolean, onMessage: (String) -> Unit) {
        if (checking || downloading) return
        checking = true
        val appContext = context.applicationContext
        scope.launch {
            try {
                val found = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    AppUpdate.fetchLatestRelease()
                }
                val current = AppUpdate.currentVersion(appContext)
                when {
                    found == null -> if (manual) onMessage("لا توجد إصدارات منشورة بعد.")
                    AppUpdate.isNewer(found.version, current) -> {
                        if (manual || found.version != dismissedVersion) {
                            release = found
                            downloadedFile = null
                            needsInstallPermission = false
                        }
                    }
                    else -> if (manual) {
                        onMessage("أنت على أحدث نسخة ($current). لا يوجد تحديث جديد.")
                    }
                }
            } catch (_: Throwable) {
                if (manual) {
                    onMessage("تعذّر التحقق من التحديث. تأكد من اتصالك بالإنترنت وحاول مرة أخرى.")
                }
            } finally {
                checking = false
            }
        }
    }

    /** Download with real progress in the top banner, then install. */
    fun downloadAndInstall(context: Context, onMessage: (String) -> Unit) {
        val target = release ?: return
        if (downloading) return
        val appContext = context.applicationContext
        downloading = true
        progress = 0f
        scope.launch {
            try {
                val file = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    AppUpdate.downloadApk(appContext, target) { p ->
                        scope.launch { progress = p }
                    }
                }
                downloadedFile = file
                downloading = false
                install(appContext)
            } catch (_: Throwable) {
                downloading = false
                onMessage("تعذّر تنزيل التحديث. حاول مرة أخرى.")
            }
        }
    }

    fun install(context: Context) {
        val file = downloadedFile ?: return
        if (AppUpdate.canInstallPackages(context)) {
            needsInstallPermission = false
            try {
                AppUpdate.installApk(context, file)
            } catch (_: Throwable) {
                // Banner stays with the install button so the user can retry.
            }
        } else {
            needsInstallPermission = true
        }
    }

    fun openPermissionSettings(context: Context) {
        try {
            AppUpdate.openInstallPermissionSettings(context)
        } catch (_: Throwable) {
        }
    }

    fun dismiss() {
        if (downloading) return
        dismissedVersion = release?.version ?: ""
        release = null
        downloadedFile = null
        needsInstallPermission = false
        progress = 0f
    }
}
