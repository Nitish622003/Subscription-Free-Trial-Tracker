package com.app.myapplication

import com.app.myapplication.domain.Validation
import com.app.myapplication.ui.ValidationMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V17BestInClassTest {

    @Test fun validationReturnsStableKeysForLocalization() {
        assertEquals(Validation.KEY_NAME_REQUIRED, Validation.validateName(""))
        assertEquals(Validation.KEY_NAME_TOO_LONG, Validation.validateName("x".repeat(Validation.MAX_NAME_LEN + 1)))
        assertEquals(Validation.KEY_COST_NEGATIVE, Validation.validateCostMinor(-1L))
        assertEquals(Validation.KEY_AMOUNT_INVALID, Validation.validateCostText("not-a-number"))
        assertEquals(Validation.KEY_CURRENCY_FORMAT, Validation.validateCurrencyCode("US"))
        assertEquals(Validation.KEY_CURRENCY_UNKNOWN_PREFIX + "ZZZ", Validation.validateCurrencyCode("ZZZ"))
        assertEquals(Validation.KEY_EMAIL_REQUIRED, Validation.validateEmail(""))
        assertEquals(Validation.KEY_EMAIL_INVALID, Validation.validateEmail("nope"))
        assertEquals(Validation.KEY_PASSWORD_SHORT, Validation.validatePassword("short"))
        assertEquals(Validation.KEY_PASSWORD_MISMATCH, Validation.validatePasswordConfirmation("password123", "password124"))
        assertNull(Validation.validateName("Music"))
        assertNull(Validation.validateEmail("user@example.com"))
    }

    @Test fun validationMessageMapperCoversDomainKeys() {
        assertEquals("name_required", ValidationMessages.keyFor(Validation.KEY_NAME_REQUIRED))
        assertEquals("currency_unknown", ValidationMessages.keyFor(Validation.KEY_CURRENCY_UNKNOWN_PREFIX + "ZZZ"))
        assertEquals("password_short", ValidationMessages.keyFor(Validation.KEY_PASSWORD_SHORT))
        assertNull(ValidationMessages.keyFor(null))
        assertNull(ValidationMessages.keyFor("some server message"))
        assertTrue(Validation.KEY_CURRENCY_UNKNOWN_PREFIX.startsWith("val:"))
    }
}
