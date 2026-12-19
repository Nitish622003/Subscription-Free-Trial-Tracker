package com.app.myapplication

import com.app.myapplication.crash.CrashFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V25CrashFormatTest {

    private fun sample() = CrashFormat.Entry(
        timestampEpochMs = 1_700_000_000_000L,
        appVersionName = "1.1.0",
        appVersionCode = 2,
        androidVersion = "Android 16 (API 36)",
        threadName = "main",
        throwableType = "java.lang.IllegalStateException",
        message = "boom",
        stackTrace = "java.lang.IllegalStateException: boom\n\tat com.app.Foo.bar(Foo.kt:12)"
    )

    @Test fun renderParseRoundTrip() {
        val parsed = CrashFormat.parse(CrashFormat.render(sample()))
        requireNotNull(parsed)
        assertEquals(1_700_000_000_000L, parsed.timestampEpochMs)
        assertEquals("1.1.0", parsed.appVersionName)
        assertEquals(2, parsed.appVersionCode)
        assertEquals("main", parsed.threadName)
        assertEquals("java.lang.IllegalStateException", parsed.throwableType)
        assertEquals("boom", parsed.message)
        assertTrue(parsed.stackTrace.contains("Foo.kt:12"))
    }

    @Test fun nullAndGarbageAreRejected() {
        assertNull(CrashFormat.parse(null))
        assertNull(CrashFormat.parse("   "))
        assertNull(CrashFormat.parse("not a crash report"))
        assertNull(CrashFormat.parse("Renewals crash report\nApp: 1.0 (1)"))
    }

    @Test fun stackIsTruncatedToBound() {
        val huge = "x".repeat(CrashFormat.MAX_STACK_CHARS + 5_000)
        val trimmed = CrashFormat.stackOf(huge)
        assertTrue(trimmed.length < huge.length)
        assertTrue(trimmed.endsWith("... truncated"))
    }

    @Test fun nullMessageRenders() {
        val entry = sample().copy(message = null)
        val parsed = CrashFormat.parse(CrashFormat.render(entry))
        requireNotNull(parsed)
        assertEquals("java.lang.IllegalStateException", parsed.throwableType)
        assertNull(parsed.message)
    }
}
