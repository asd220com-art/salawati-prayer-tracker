package com.salawati.app.auth

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope

/**
 * Real Google Sign-In. Requests the Drive appdata scope so the backup can be
 * stored in the app's private folder on the user's Google Drive.
 *
 * Requires an Android OAuth client in Google Cloud Console for package
 * com.salawati.app with the signing certificate SHA-1. No client ID or secret
 * is embedded in the app.
 */
object GoogleAuthManager {

    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

    fun client(context: Context): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DRIVE_APPDATA_SCOPE))
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    fun signInIntent(context: Context): Intent = client(context).signInIntent

    fun lastAccount(context: Context): GoogleSignInAccount? =
        GoogleSignIn.getLastSignedInAccount(context)

    fun signOut(context: Context, onDone: () -> Unit) {
        try {
            client(context).signOut().addOnCompleteListener { onDone() }
        } catch (_: Throwable) {
            onDone()
        }
    }

    /** Returns the signed-in account, or throws with an Arabic message. */
    fun accountFromResult(data: Intent?): GoogleSignInAccount {
        try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            return task.getResult(ApiException::class.java)
                ?: throw IllegalStateException("لم يكتمل تسجيل الدخول، حاول مرة أخرى.")
        } catch (e: ApiException) {
            throw IllegalStateException(arabicError(e.statusCode))
        }
    }

    fun arabicError(statusCode: Int): String = when (statusCode) {
        CommonStatusCodes.CANCELED, 12501 ->
            "تم إلغاء تسجيل الدخول."
        CommonStatusCodes.NETWORK_ERROR ->
            "لا يوجد اتصال بالإنترنت. تحقق من الاتصال وحاول مرة أخرى."
        CommonStatusCodes.DEVELOPER_ERROR, 10 ->
            "تسجيل الدخول بجوجل غير مفعّل بعد لهذا التطبيق. " +
                "يلزم إكمال إعداد OAuth في Google Cloud Console " +
                "(عميل Android باسم الحزمة وبصمة SHA-1). يمكنك المتابعة بدون تسجيل الآن."
        12500 ->
            "تعذّر تسجيل الدخول بجوجل. تأكد أن حسابك مضاف كمستخدم اختبار " +
                "في Google Cloud Console، أو حاول مرة أخرى."
        else ->
            "تعذّر تسجيل الدخول بجوجل (رمز $statusCode). حاول مرة أخرى."
    }
}
