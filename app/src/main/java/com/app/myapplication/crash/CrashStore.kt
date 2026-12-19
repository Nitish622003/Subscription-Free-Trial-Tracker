package com.app.myapplication.crash

import android.content.Context
import android.os.Build
import java.io.File

/**
 * Local-only crash storage. Writes the most recent crash to a single small file in the
 * app's private storage. Nothing is uploaded. Cleared on read once the user confirms.
 */
class CrashStore(private val context: Context) {

    private val file: File get() = File(context.filesDir, FILE_NAME)

    fun record(entry: CrashFormat.Entry) {
        runCatching {
            // Keep only one crash so storage stays tiny and the file can never grow.
            file.writeText(CrashFormat.render(entry))
        }
    }

    fun latest(): CrashFormat.Entry? = runCatching {
        if (!file.exists()) null else CrashFormat.parse(file.readText())
    }.getOrNull()

    fun clear() {
        runCatching { if (file.exists()) file.delete() }
    }

    fun hasCrash(): Boolean = runCatching { file.exists() }.getOrDefault(false)

    companion object {
        private const val FILE_NAME = "last_crash.txt"

        fun entryFrom(thread: Thread, throwable: Throwable, versionName: String, versionCode: Int): CrashFormat.Entry =
            CrashFormat.Entry(
                timestampEpochMs = System.currentTimeMillis(),
                appVersionName = versionName,
                appVersionCode = versionCode,
                androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                threadName = thread.name,
                throwableType = throwable.javaClass.name,
                message = throwable.message,
                stackTrace = throwable.stackTraceToString()
            )
    }
}
