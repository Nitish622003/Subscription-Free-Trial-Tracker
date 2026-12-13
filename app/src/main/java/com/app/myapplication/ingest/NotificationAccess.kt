package com.app.myapplication.ingest

import android.content.Context
import android.provider.Settings

object NotificationAccess {
    /** True when the user has granted this app notification-listener access in system Settings. */
    fun isEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        return flat.split(':').any { it.substringBefore('/') == context.packageName }
    }
}
