package com.h2ocompanion.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun metricVolumeUsesWholeMillilitres() {
        assertEquals("250 ml", Formatters.formatVolume(250, UnitSystem.METRIC))
    }

    @Test
    fun imperialQuickAddReadsAsEightOunces() {
        assertEquals("8 oz", Formatters.formatVolume(237, UnitSystem.IMPERIAL))
    }

    @Test
    fun durationUsesHoursAndHoursAndMinutes() {
        assertEquals("13 hr", Formatters.formatDuration(13 * 60))
        assertEquals("1 hr", Formatters.formatDuration(60))
        assertEquals("1 hr 30 min", Formatters.formatDuration(90))
    }

    @Test
    fun volumeInputUsesPlainNumbersForEditing() {
        assertEquals("240", Formatters.volumeInputValue(240, UnitSystem.METRIC))
        assertEquals("8.1", Formatters.volumeInputValue(240, UnitSystem.IMPERIAL))
        assertEquals(240, Formatters.parseVolumeInput("8.1", UnitSystem.IMPERIAL))
        assertEquals(250, Formatters.parseVolumeInput("250", UnitSystem.METRIC))
    }
}
