package com.app.myapplication.crash

/**
 * Pure formatting for crash reports. Kept Android-free so the shape of what a user
 * would share can be unit tested. No user data beyond what the user typed into names
 * or notes is ever included.
 */
object CrashFormat {

    const val MAX_STACK_CHARS = 12_000

    data class Entry(
        val timestampEpochMs: Long,
        val appVersionName: String,
        val appVersionCode: Int,
        val androidVersion: String,
        val threadName: String,
        val throwableType: String,
        val message: String?,
        val stackTrace: String
    )

    /** Trims a throwable to a bounded, readable stack so storage never balloons. */
    fun stackOf(stack: String): String =
        if (stack.length <= MAX_STACK_CHARS) stack else stack.take(MAX_STACK_CHARS) + "\n... truncated"

    fun render(entry: Entry): String = buildString {
        appendLine("Renewals crash report")
        appendLine("Time: ${entry.timestampEpochMs}")
        appendLine("App: ${entry.appVersionName} (${entry.appVersionCode})")
        appendLine("Android: ${entry.androidVersion}")
        appendLine("Thread: ${entry.threadName}")
        appendLine()
        appendLine("${entry.throwableType}${entry.message?.let { ": $it" } ?: ""}")
        appendLine(stackOf(entry.stackTrace))
    }

    /** Parses back what [render] wrote. Tolerant: unknown or corrupt input yields null. */
    fun parse(raw: String?): Entry? {
        if (raw.isNullOrBlank()) return null
        val lines = raw.lines()
        fun after(prefix: String): String? =
            lines.firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix)?.trim()?.takeIf { it.isNotEmpty() }

        val time = after("Time: ")?.toLongOrNull() ?: return null
        val appLine = after("App: ") ?: return null
        val android = after("Android: ") ?: ""
        val thread = after("Thread: ") ?: ""
        val headerIndex = lines.indexOfFirst { it.isBlank() }
        val header = if (headerIndex >= 0) lines.getOrNull(headerIndex + 1) ?: "" else ""
        val type = header.substringBefore(':').ifBlank { "Unknown" }
        val message = header.substringAfter(':', "").trim().takeIf { it.isNotEmpty() }
        val stackStart = if (headerIndex >= 0) headerIndex + 2 else 0
        val stack = lines.drop(stackStart).joinToString("\n").trim()
        val versionName = appLine.substringBefore(" (").trim()
        val versionCode = appLine.substringAfter("(", "").substringBefore(")").trim().toIntOrNull() ?: 0

        return Entry(
            timestampEpochMs = time,
            appVersionName = versionName,
            appVersionCode = versionCode,
            androidVersion = android,
            threadName = thread,
            throwableType = type,
            message = message,
            stackTrace = stack
        )
    }
}
