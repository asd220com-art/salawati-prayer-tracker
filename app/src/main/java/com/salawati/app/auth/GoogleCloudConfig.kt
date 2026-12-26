package com.salawati.app.auth

/**
 * Configuration point for future real Google Sign-In + Google Drive AppData sync.
 *
 * To enable live Google Drive cloud backup & automatic restore on fresh install:
 * 1. Create a project in Google Cloud Console and enable the "Google Drive API".
 * 2. Configure an OAuth Consent Screen and add scope: https://www.googleapis.com/auth/drive.appdata
 * 3. Create an Android OAuth Client ID using package name "com.salawati.app" and your signing SHA-1.
 * 4. Create a Web OAuth Client ID and paste it into [GOOGLE_WEB_CLIENT_ID] below.
 */
object GoogleCloudConfig {
    const val GOOGLE_WEB_CLIENT_ID: String = ""

    val isConfigured: Boolean
        get() = GOOGLE_WEB_CLIENT_ID.isNotBlank()
}
