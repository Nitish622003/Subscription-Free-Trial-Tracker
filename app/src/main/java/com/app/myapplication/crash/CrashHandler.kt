package com.app.myapplication.crash

import android.content.Context

/**
 * Installs a last-resort handler that records the crash locally, then delegates to the
 * platform default so Android's normal crash dialog and Play Console reporting still work.
 * Never uploads anything by itself.
 */
object CrashHandler {

    fun install(context: Context, versionName: String, versionCode: Int) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                CrashStore(appContext).record(CrashStore.entryFrom(thread, throwable, versionName, versionCode))
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
