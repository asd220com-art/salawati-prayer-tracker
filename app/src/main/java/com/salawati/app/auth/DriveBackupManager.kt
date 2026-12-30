package com.salawati.app.auth

import android.accounts.Account
import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DriveBackupInfo(
    val fileId: String,
    val modifiedTime: String
)

/**
 * Stores a single backup file in the app's private Drive appDataFolder,
 * using the Drive REST API directly. The file content is the same
 * AppPayload JSON the app already saves locally.
 *
 * All functions block on network I/O; call them from a background dispatcher.
 */
object DriveBackupManager {

    private const val BACKUP_FILE_NAME = "salawati-backup.json"
    private const val FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

    private fun accessToken(context: Context): String {
        val googleAccount = GoogleAuthManager.lastAccount(context)
            ?: throw IllegalStateException("سجّل الدخول بحساب جوجل أولاً.")
        val account: Account = googleAccount.account
            ?: googleAccount.email?.let { Account(it, "com.google") }
            ?: throw IllegalStateException("تعذّر تحديد حساب جوجل. سجّل الدخول مرة أخرى.")
        return try {
            GoogleAuthUtil.getToken(
                context,
                account,
                "oauth2:" + GoogleAuthManager.DRIVE_APPDATA_SCOPE
            ) ?: throw IllegalStateException("تعذّر الحصول على إذن الوصول إلى Drive.")
        } catch (e: UserRecoverableAuthException) {
            throw IllegalStateException(
                "يلزم منح التطبيق إذن الوصول إلى Google Drive. سجّل الدخول مرة أخرى ووافق على الإذن."
            )
        } catch (e: IllegalStateException) {
            throw e
        } catch (e: Throwable) {
            throw IllegalStateException(
                "تعذّر الوصول إلى Google Drive. تأكد من إعداد OAuth في Google Cloud Console وحاول مرة أخرى."
            )
        }
    }

    fun findBackup(context: Context): DriveBackupInfo? {
        val token = accessToken(context)
        val query = URLEncoder.encode("name = '$BACKUP_FILE_NAME'", "UTF-8")
        val url = "$FILES_URL?spaces=appDataFolder&q=$query" +
            "&fields=files(id,name,modifiedTime)&pageSize=1"
        val body = request("GET", url, token, null, null)
        val files = JSONObject(body).optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        val first = files.optJSONObject(0) ?: return null
        val id = first.optString("id", "")
        if (id.isBlank()) return null
        return DriveBackupInfo(id, first.optString("modifiedTime", ""))
    }

    /** Uploads (creates or replaces) the backup. Returns its modified time. */
    fun uploadBackup(context: Context, json: String): String {
        val token = accessToken(context)
        val existing = findBackup(context)
        if (existing != null) {
            val url = "$UPLOAD_URL/${existing.fileId}?uploadType=media"
            val body = request("PATCH", url, token, json.toByteArray(Charsets.UTF_8), "application/json")
            return JSONObject(body).optString("modifiedTime", "")
        }
        val boundary = "salawati-boundary-" + System.currentTimeMillis()
        val metadata = JSONObject()
            .put("name", BACKUP_FILE_NAME)
            .put("parents", org.json.JSONArray().put("appDataFolder"))
            .toString()
        val payload = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadata).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json\r\n\r\n")
            append(json).append("\r\n")
            append("--").append(boundary).append("--\r\n")
        }
        val url = "$UPLOAD_URL?uploadType=multipart"
        val body = request(
            "POST",
            url,
            token,
            payload.toByteArray(Charsets.UTF_8),
            "multipart/related; boundary=$boundary"
        )
        return JSONObject(body).optString("modifiedTime", "")
    }

    /** Downloads the backup JSON, or null when no backup exists. */
    fun downloadBackup(context: Context): String? {
        val token = accessToken(context)
        val existing = findBackup(context) ?: return null
        val url = "$FILES_URL/${existing.fileId}?alt=media"
        return request("GET", url, token, null, null)
    }

    private fun request(
        method: String,
        url: String,
        token: String,
        bodyBytes: ByteArray?,
        contentType: String?
    ): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20000
            readTimeout = 60000
            setRequestProperty("Authorization", "Bearer $token")
            if (contentType != null) setRequestProperty("Content-Type", contentType)
            if (bodyBytes != null) doOutput = true
        }
        try {
            if (bodyBytes != null) {
                conn.outputStream.use { it.write(bodyBytes) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(
                    when (code) {
                        401, 403 ->
                            "رفض Google Drive الطلب. تأكد من تفعيل Drive API وإعداد OAuth، " +
                                "ثم سجّل الدخول مرة أخرى."
                        404 -> "لم يتم العثور على نسخة احتياطية على حساب جوجل."
                        else -> "تعذّر الاتصال بـ Google Drive (رمز $code). حاول مرة أخرى."
                    }
                )
            }
            return text
        } finally {
            conn.disconnect()
        }
    }
}
