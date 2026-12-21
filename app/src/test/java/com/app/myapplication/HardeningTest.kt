package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.OcrParser
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.security.PinHasher
import java.security.MessageDigest
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Hardening pass: PIN formats, parser fuzzing and forgiving search. */
class HardeningTest {

    @Test fun pbkdf2PinVerifiesAndWrongPinFails() {
        val stored = PinHasher.hashPin("1234")
        assertTrue(stored.startsWith("pbkdf2$"))
        assertTrue(PinHasher.verify("1234", stored))
        assertFalse(PinHasher.verify("1235", stored))
        assertFalse(PinHasher.needsUpgrade(stored))
    }

    @Test fun legacySha256PinStillVerifiesAndIsUpgradeable() {
        val salt = ByteArray(16) { (it + 1).toByte() }
        val digest = MessageDigest.getInstance("SHA-256")
            .apply { update(salt) }
            .digest("4321".toByteArray(Charsets.UTF_8))
        val stored = salt.joinToString("") { "%02x".format(it) } + ":" +
            digest.joinToString("") { "%02x".format(it) }
        assertTrue(PinHasher.verify("4321", stored))
        assertFalse(PinHasher.verify("0000", stored))
        assertTrue(PinHasher.needsUpgrade(stored))
    }

    @Test fun moneyUsesHundredthsConsistently() {
        assertEquals(500L, MoneyUtils.parseToMinor("5.00"))
        assertEquals("5.00", MoneyUtils.minorToText(500))
        assertEquals(1500L, MoneyUtils.parseToMinor("15"))
        assertNull(MoneyUtils.parseToMinor("1.234"))
        assertNull(MoneyUtils.parseToMinor("-1"))
        assertNull(MoneyUtils.parseToMinor(""))
    }

    @Test fun parsersSurviveRandomNoise() {
        val random = Random(42)
        repeat(400) {
            val text = (0 until random.nextInt(0, 6)).joinToString("\n") {
                (0 until random.nextInt(0, 40)).map { random.nextInt(32, 127).toChar() }.joinToString("")
            }
            assertTrue(runCatching { OcrParser.parse(text.lines()) }.isSuccess)
            assertTrue(runCatching { MoneyUtils.parseToMinor(text) }.isSuccess)
            val import = runCatching { Backup.importJsonDetailed(text) }
            val failure = import.exceptionOrNull()
            assertTrue(
                "Unexpected failure type: $failure",
                import.isSuccess || failure is IllegalArgumentException || failure is IllegalStateException
            )
        }
    }

    @Test fun fuzzySearchMatchesSubsequencesAndTokens() {
        val item = RenewalItem(
            id = 1,
            name = "Spotify Premium",
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 1199,
            currencyCode = "USD",
            startEpochDay = 0,
            nextRenewalEpochDay = 7,
            recurrence = Recurrence.MONTHLY
        )
        assertTrue(HomeQuery(text = "spot").matches(item))
        assertTrue(HomeQuery(text = "spfy").matches(item))
        assertTrue(HomeQuery(text = "prem spot").matches(item))
        assertTrue(HomeQuery(text = "usd").matches(item))
        assertFalse(HomeQuery(text = "netflix").matches(item))
    }
}
