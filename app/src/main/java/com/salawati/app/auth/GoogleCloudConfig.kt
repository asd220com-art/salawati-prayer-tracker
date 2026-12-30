package com.salawati.app.auth

/**
 * Google Sign-In + Drive backup configuration notes.
 *
 * No client ID or secret is embedded in the app. For sign-in to work, the
 * app owner must, in Google Cloud Console:
 * 1. Create a project and enable the Google Drive API.
 * 2. Configure the OAuth consent screen (External), add the drive.appdata
 *    scope, add test users while testing, and publish before public launch.
 * 3. Create an Android OAuth client with package name "com.salawati.app"
 *    and the signing certificate SHA-1 fingerprint.
 *
 * End users never do any of this; they only sign in with their Google
 * account inside the app.
 */
object GoogleCloudConfig {
    const val DRIVE_SCOPE: String = GoogleAuthManager.DRIVE_APPDATA_SCOPE
    const val BACKUP_FILE_NAME: String = "salawati-backup.json"
}
