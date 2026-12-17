package com.h2ocompanion.app.domain

import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private const val ML_PER_OZ = 29.5735295625
private const val KG_PER_LB = 0.45359237

object Formatters {
    fun formatVolume(ml: Int, units: UnitSystem): String =
        "${formatVolumeValue(ml, units)} ${volumeUnit(units)}"

    fun formatVolumeValue(ml: Int, units: UnitSystem): String {
        return when (units) {
            UnitSystem.METRIC -> NumberFormat.getIntegerInstance().format(ml)
            UnitSystem.IMPERIAL -> {
                val oz = ml / ML_PER_OZ
                val rounded = kotlin.math.round(oz * 10.0) / 10.0
                when {
                    oz < 0.1 -> String.format(Locale.getDefault(), "%.2f", oz)
                    rounded == rounded.toInt().toDouble() -> rounded.toInt().toString()
                    else -> String.format(Locale.getDefault(), "%.1f", rounded)
                }
            }
        }
    }

    fun volumeUnit(units: UnitSystem): String =
        if (units == UnitSystem.METRIC) "ml" else "oz"

    fun toDisplayVolume(ml: Int, units: UnitSystem): Double =
        if (units == UnitSystem.METRIC) ml.toDouble() else ml / ML_PER_OZ

    fun fromDisplayVolume(value: Double, units: UnitSystem): Int =
        if (units == UnitSystem.METRIC) value.roundToInt() else (value * ML_PER_OZ).roundToInt()

    fun volumeInputValue(ml: Int, units: UnitSystem): String {
        return when (units) {
            UnitSystem.METRIC -> ml.toString()
            UnitSystem.IMPERIAL -> {
                val oz = ml / ML_PER_OZ
                val rounded = kotlin.math.round(oz * 10.0) / 10.0
                if (rounded == rounded.toInt().toDouble()) {
                    rounded.toInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", rounded)
                }
            }
        }
    }

    fun parseVolumeInput(text: String, units: UnitSystem): Int? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0) return null
        return fromDisplayVolume(value, units)
    }

    fun weightValue(kg: Double, units: UnitSystem): String {
        val value = if (units == UnitSystem.METRIC) kg else kg / KG_PER_LB
        return String.format(Locale.getDefault(), "%.1f", value)
    }

    fun weightUnit(units: UnitSystem): String = if (units == UnitSystem.METRIC) "kg" else "lb"

    fun formatTime(minuteOfDay: Int): String {
        val time = LocalTime.of((minuteOfDay / 60).coerceIn(0, 23), (minuteOfDay % 60).coerceIn(0, 59))
        return time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    }

    fun formatEntryTime(dateTime: LocalDateTime): String =
        dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

    fun formatDuration(minutes: Int): String {
        val safeMinutes = minutes.coerceAtLeast(0)
        val hours = safeMinutes / 60
        val remainder = safeMinutes % 60
        return when {
            hours == 0 -> "$remainder min"
            remainder == 0 -> "$hours hr"
            else -> "$hours hr $remainder min"
        }
    }

    fun formatDayLabel(date: LocalDate): String {
        val today = LocalDate.now()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        }
    }

    fun formatShortDay(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))

    fun formatWeekday(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEEEE", Locale.getDefault()))

    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Hello"
    }

    fun percent(progress: Float): Int = (progress.coerceIn(0f, 1f) * 100f).roundToInt()

    fun formatSignedVolume(ml: Int, units: UnitSystem): String {
        if (ml == 0) return formatVolume(0, units)
        val sign = if (ml > 0) "+" else "−"
        return "$sign${formatVolume(kotlin.math.abs(ml), units)}"
    }
}
