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
import java.util.zip.ZipInputStream

data class ReleaseInfo(
    val version: String,
    val versionCode: Int,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    /** True when apkUrl points to a zip (Actions artifact) holding the APK. */
    val isZip: Boolean
)

/** The newest version is announced in the repo but its APK is not built yet. */
class StillBuildingException : Exception("update still building")

/**
 * Self-update without leaving the app and without a published GitHub Release:
 *
 * 1. The newest version is read straight from the public repository
 *    (version.json on main, cross-checked with app/build.gradle.kts), so the
 *    check works as soon as a new version is pushed.
 * 2. The APK itself is the latest GitHub Actions artifact, downloaded
 *    unauthenticated through nightly.link as a zip, extracted in-app, then
 *    handed to the system installer. If a GitHub Release with an APK asset
 *    exists for that version, it is preferred, but never required.
 *
 * Android always shows its own install confirmation; it cannot be skipped.
 */
object AppUpdate {

    private const val REPO = "asd220com-art/salawati-prayer-tracker"
    private const val VERSION_JSON_URL =
        "https://raw.githubusercontent.com/$REPO/main/version.json"
    private const val BUILD_GRADLE_URL =
        "https://raw.githubusercontent.com/$REPO/main/app/build.gradle.kts"
    private const val NIGHTLY_BRANCH_ZIP_URL =
        "https://nightly.link/$REPO/workflows/build-apk.yml/main/Salawati-signed-apk.zip"
    private const val LATEST_RUN_URL =
        "https://api.github.com/repos/$REPO/actions/workflows/build-apk.yml/runs" +
            "?branch=main&status=success&per_page=1"
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/$REPO/releases/latest"

    const val WHATS_NEW_TITLE = "ما الجديد في زاد؟"

    // Keep this short (ALaa, v4.19): the important changes only, in
    // brief bullets — not every detail.
    const val WHATS_NEW_TEXT =
        "• دوس على «نقاطي» في الرئيسية تفتح صفحة نقاطك ومستواك وأوسمتك.\n" +
            "• شريط الصوت بقى لكل أصوات التذكير، والمواقيت بالثانية مع ضبط يطابق مسجدك، ومربع أذان في نص الشاشة وهي مقفولة.\n" +
            "• ٦ أشكال مسبحة جديدة وشخصيات جديدة في بروفايلي مع مربع تسجيل دخول وخروج."

    fun currentVersion(context: Context): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: "0.0.0"
        } catch (_: Throwable) {
            "0.0.0"
        }
    }

    fun currentVersionCode(context: Context): Long {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
        } catch (_: Throwable) {
            0L
        }
    }

    private fun fetchText(url: String, accept: String? = null): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 15000
            instanceFollowRedirects = true
            if (accept != null) setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "Salawati-Android")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
        } finally {
            conn.disconnect()
        }
    }

    private data class RemoteVersion(val versionName: String, val versionCode: Int)

    /**
     * Newest version announced in the repository. Reads version.json and
     * app/build.gradle.kts and takes the higher versionCode, so a forgotten
     * version.json bump cannot hide an update. Throws only if both fail.
     */
    private fun fetchRemoteVersion(): RemoteVersion {
        val candidates = mutableListOf<RemoteVersion>()
        var lastError: Throwable? = null
        try {
            val json = JSONObject(fetchText(VERSION_JSON_URL))
            val code = json.optInt("versionCode", 0)
            val name = json.optString("versionName", "").trim()
            if (code > 0 && name.isNotBlank()) candidates += RemoteVersion(name, code)
        } catch (t: Throwable) {
            lastError = t
        }
        try {
            val gradle = fetchText(BUILD_GRADLE_URL)
            val code = Regex("""versionCode\s*=\s*(\d+)""")
                .find(gradle)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val name = Regex("""versionName\s*=\s*"([^"]+)"""")
                .find(gradle)?.groupValues?.get(1)?.trim().orEmpty()
            if (code > 0 && name.isNotBlank()) candidates += RemoteVersion(name, code)
        } catch (t: Throwable) {
            lastError = t
        }
        if (candidates.isEmpty()) {
            throw lastError ?: IllegalStateException("no version info")
        }
        return candidates.maxWithOrNull(
            compareBy<RemoteVersion> { it.versionCode }
                .thenBy { parseVersion(it.versionName).joinToString(".") { p -> "%05d".format(p) } }
        )!!
    }

    /** Optional GitHub Release; null when none is published. Never fatal. */
    private fun fetchLatestReleaseOrNull(): ReleaseInfo? {
        return try {
            val body = fetchText(LATEST_RELEASE_URL, "application/vnd.github+json")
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
            ReleaseInfo(version, 0, notes, apkUrl, apkName, isZip = false)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Zip URL of the newest successful Actions run. The run-specific
     * nightly.link URL is used because the branch URL can keep serving the
     * previous run's artifact from cache for a while after a new build;
     * the branch URL remains the fallback if the API call fails.
     */
    private fun fetchLatestRunZipUrl(): String {
        return try {
            val json = JSONObject(fetchText(LATEST_RUN_URL, "application/vnd.github+json"))
            val runs = json.optJSONArray("workflow_runs")
            val runId = runs?.optJSONObject(0)?.optLong("id", 0L) ?: 0L
            if (runId > 0) {
                "https://nightly.link/$REPO/actions/runs/$runId/Salawati-signed-apk.zip"
            } else {
                NIGHTLY_BRANCH_ZIP_URL
            }
        } catch (_: Throwable) {
            NIGHTLY_BRANCH_ZIP_URL
        }
    }

    /**
     * Latest available update info. Blocking network call; invoke from a
     * background dispatcher. Throws on network failure so callers can show a
     * retry message instead of a misleading "no new version".
     */
    fun fetchLatestUpdate(): ReleaseInfo {
        val remote = fetchRemoteVersion()
        val release = fetchLatestReleaseOrNull()
        if (release != null && !isNewer(remote.versionName, release.version)) {
            // A published Release carries this version: prefer its direct APK.
            return release.copy(versionCode = remote.versionCode)
        }
        return ReleaseInfo(
            version = remote.versionName,
            versionCode = remote.versionCode,
            notes = if (release != null && release.version == remote.versionName) {
                release.notes
            } else {
                ""
            },
            apkUrl = fetchLatestRunZipUrl(),
            apkName = "zad-update-${remote.versionName}.zip",
            isZip = true
        )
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

    /**
     * Downloads the update (zip artifact or direct APK), extracts the APK
     * when needed, and verifies it really is a newer build of this app
     * before returning it. Blocking; invoke from a background dispatcher.
     */
    fun downloadUpdate(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val downloaded = File(dir, release.apkName.ifBlank { "zad-update.zip" })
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
            var done = 0L
            conn.inputStream.use { input ->
                downloaded.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) {
                            onProgress((done.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }

        val apkFile = if (release.isZip) {
            extractApkFromZip(downloaded, File(dir, "zad-${release.version}.apk"))
        } else {
            downloaded
        }
        verifyApk(context, apkFile)
        onProgress(1f)
        return apkFile
    }

    private fun extractApkFromZip(zipFile: File, target: File): File {
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val baseName = entry.name.substringAfterLast('/')
                if (!entry.isDirectory && baseName.endsWith(".apk", ignoreCase = true)) {
                    target.outputStream().use { output -> zip.copyTo(output) }
                    if (target.length() < 1024 * 1024) {
                        throw IllegalStateException("extracted apk too small")
                    }
                    return target
                }
                entry = zip.nextEntry
            }
        }
        throw IllegalStateException("no apk inside update zip")
    }

    private fun verifyApk(context: Context, apkFile: File) {
        val archive = context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
            ?: throw IllegalStateException("downloaded file is not an apk")
        if (archive.packageName != context.packageName) {
            throw IllegalStateException("downloaded apk is a different app")
        }
        val archiveCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (archiveCode <= currentVersionCode(context)) {
            // Version announced in the repo, but Actions has not finished
            // building it yet, so the artifact is still the previous build.
            throw StillBuildingException()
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
 * real download progress, errors with retry, and the install step.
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
    var error by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    private var dismissedVersion: String = ""
    private var dismissedAt: Long = 0L
    private var lastPeriodicCheck: Long = 0L
    private var currentAppContext: Context? = null

    private val scope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.Dispatchers.Main + kotlinx.coroutines.SupervisorJob()
    )

    /**
     * Automatic check on app open and on resume from background,
     * throttled to once per 5 minutes. A found update shows the top
     * banner at once and posts the shade notification too (once per
     * version), so the user never needs the settings check button.
     */
    fun checkOnOpen(context: Context) {
        currentAppContext = context.applicationContext
        val prefs = context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
        val last = prefs.getLong("last_update_check", 0L)
        if (System.currentTimeMillis() - last < 5 * 60 * 1000L) return
        prefs.edit().putLong("last_update_check", System.currentTimeMillis()).apply()
        check(context, manual = false, onMessage = {})
    }

    /**
     * While the app stays open (v4.27): re-check about once a minute so a
     * new version's banner appears over whatever list/page the user is
     * in, without waiting for a reopen or resume. Skips the fetch while
     * the banner is already showing or a download is running.
     */
    fun checkPeriodic(context: Context) {
        if (release != null || downloading || checking) return
        val now = System.currentTimeMillis()
        if (now - lastPeriodicCheck < 55 * 1000L) return
        lastPeriodicCheck = now
        currentAppContext = context.applicationContext
        check(context, manual = false, onMessage = {})
    }

    fun checkManual(context: Context, onMessage: (String) -> Unit) {
        currentAppContext = context.applicationContext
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
                    AppUpdate.fetchLatestUpdate()
                }
                val currentName = AppUpdate.currentVersion(appContext)
                val currentCode = AppUpdate.currentVersionCode(appContext)
                val newer = found.versionCode > currentCode ||
                    (found.versionCode == 0 && AppUpdate.isNewer(found.version, currentName))
                if (newer) {
                    if (!manual && found.versionCode > 0) {
                        val prefs = appContext.getSharedPreferences(
                            "salawati_prefs", Context.MODE_PRIVATE
                        )
                        if (prefs.getInt("last_notified_update_code", 0) != found.versionCode) {
                            prefs.edit()
                                .putInt("last_notified_update_code", found.versionCode)
                                .apply()
                            UpdateNotifier.notifyAvailable(appContext, found.version)
                        }
                    }
                    val snoozed = found.version == dismissedVersion &&
                        System.currentTimeMillis() - dismissedAt < 30 * 60 * 1000L
                    if (manual || !snoozed) {
                        release = found
                        downloadedFile = null
                        needsInstallPermission = false
                        error = null
                        if (manual) {
                            onMessage("في نسخة جديدة (${found.version})، دوس تحميل فوق.")
                        }
                    }
                } else if (manual) {
                    onMessage("أنت على أحدث نسخة ($currentName). لا يوجد تحديث جديد.")
                }
            } catch (_: Throwable) {
                if (manual) {
                    onMessage("تعذّر التحقق من التحديث. تأكد من اتصالك بالإنترنت ودوس تحقق مرة أخرى.")
                }
            } finally {
                checking = false
            }
        }
    }

    /**
     * Download via the foreground service, so it keeps going with a
     * progress notification after the user leaves the app; the banner
     * mirrors the same progress while the app is open. On completion the
     * service posts «تم تحميل التحديث» and, if the app is in front, the
     * installer opens right away.
     */
    fun downloadAndInstall(context: Context, onMessage: (String) -> Unit) {
        val target = release ?: return
        if (downloading) return
        val appContext = context.applicationContext
        downloading = true
        progress = 0f
        error = null
        try {
            UpdateDownloadService.start(appContext, target)
        } catch (_: Throwable) {
            downloading = false
            error = "تعذّر بدء تنزيل التحديث، دوس إعادة المحاولة."
            onMessage(error!!)
        }
    }

    internal fun onDownloadProgress(p: Float) {
        scope.launch { progress = p }
    }

    internal fun onDownloadFinished(finished: ReleaseInfo, file: File) {
        scope.launch {
            release = finished
            downloadedFile = file
            downloading = false
            progress = 1f
            error = null
            // If the app is in front this opens the installer now; if it
            // is in the background Android may block the launch and the
            // «تم تحميل التحديث» notification carries the install action.
            install(currentAppContext ?: return@launch)
        }
    }

    internal fun onDownloadFailed(message: String) {
        scope.launch {
            downloading = false
            error = message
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
        // Snooze, not forever: the banner returns after 30 minutes (or on
        // the next app open) so a dismissed update is never lost (v4.27).
        dismissedAt = System.currentTimeMillis()
        release = null
        downloadedFile = null
        needsInstallPermission = false
        error = null
        progress = 0f
    }
}
