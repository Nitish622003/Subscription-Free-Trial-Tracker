package com.app.myapplication

import android.app.Application
import com.app.myapplication.crash.CrashHandler

/**
 * Application entry point. Only job right now is installing the local crash handler
 * before any activity or view model is created.
 */
class RenewalsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val versionName = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "unknown"
        val versionCode = runCatching {
            val info = packageManager.getPackageInfo(packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) info.longVersionCode.toInt() else @Suppress("DEPRECATION") info.versionCode
        }.getOrDefault(0)
        CrashHandler.install(this, versionName, versionCode)
    }
}
