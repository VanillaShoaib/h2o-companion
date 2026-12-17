package com.h2ocompanion.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderWindowTest {
    @Test
    fun sameDayWindowUsesSimpleDifference() {
        assertEquals(13 * 60, ReminderWindow.durationMinutes(8 * 60, 21 * 60))
    }

    @Test
    fun overnightWindowWrapsPastMidnight() {
        assertEquals(8 * 60, ReminderWindow.durationMinutes(22 * 60, 6 * 60))
    }

    @Test
    fun windowEndingAtMidnightUsesTheRestOfTheDay() {
        assertEquals(17 * 60, ReminderWindow.durationMinutes(7 * 60, 0))
    }

    @Test
    fun equalTimesAreRejected() {
        assertNull(ReminderWindow.durationMinutes(7 * 60, 7 * 60))
    }
}
