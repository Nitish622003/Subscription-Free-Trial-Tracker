package com.app.myapplication

import com.app.myapplication.data.Backup
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    @Test fun roundTrip() {
        val item = RenewalItem(name = "Spotify", category = RenewalCategory.SUBSCRIPTION, costMinor = 1199, currencyCode = "USD", startEpochDay = LocalDate.of(2026,1,1).toEpochDay(), nextRenewalEpochDay = LocalDate.of(2026,8,1).toEpochDay(), recurrence = Recurrence.MONTHLY, reminderLeadDays = 3, notes = "hi", templateKey = "spotify")
        val json = Backup.exportJson(listOf(item))
        val back = Backup.importJson(json)
        assertEquals(1, back.size)
        assertEquals("Spotify", back[0].name)
        assertEquals(1199L, back[0].costMinor)
        assertEquals(Recurrence.MONTHLY, back[0].recurrence)
        assertEquals(3, back[0].reminderLeadDays)
    }
}
