package com.salawati.app.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.salawati.app.MainActivity

/**
 * Reopens the app right after an update is installed, so the user lands
 * directly on the "what's new" dialog. Some Android versions may block the
 * background launch; in that case the dialog still shows on next manual open.
 */
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            // The update is installed: its notifications leave the shade.
            UpdateNotifier.cancelAll(context)
            context.getSharedPreferences("salawati_prefs", Context.MODE_PRIVATE)
                .edit().remove("last_notified_update_code").apply()
            UpdateScheduler.schedule(context)
            try {
                val launch = Intent(context, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                }
                context.startActivity(launch)
            } catch (_: Throwable) {
                // Background launch blocked; what's-new shows on next open.
            }
        }
    }
}
