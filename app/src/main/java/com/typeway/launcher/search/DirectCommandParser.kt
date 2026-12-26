package com.typeway.launcher.search

import androidx.compose.runtime.Immutable

/** Recognized direct spotlight command (phone number, timer, or alarm). */
@Immutable
sealed interface DirectCommand {
    data class PhoneNumber(
        val displayNumber: String,
        val dialNumber: String,
    ) : DirectCommand

    data class SetTimer(
        val durationSeconds: Int,
        val label: String?,
    ) : DirectCommand

    data class SetAlarm(
        val hour: Int,
        val minute: Int,
        val label: String?,
    ) : DirectCommand
}

/**
 * Pure JVM-testable parser for direct phone numbers, timers (`timer 10 min`, `minutnik 5m jajka`),
 * and alarms (`alarm 7:30 praca`, `budzik 06:45`).
 */
object DirectCommandParser {

    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{1,2}-\d{1,2}$""")
    private val PHONE_ALLOWED_REGEX = Regex("""^\+?[0-9][0-9\s\-().]{4,22}$""")

    private val TIMER_PREFIX_REGEX = Regex(
        pattern = """^(?:timer|minutnik|stoper|odlicz|countdown)\s+(.+)$""",
        option = RegexOption.IGNORE_CASE,
    )

    private val TIMER_SEGMENT_REGEX = Regex(
        pattern = """(\d+)\s*(h|hr|hrs|hour|hours|godz|godzina|godziny|godzin|g|m|min|mins|minute|minutes|minut|minuty|minuta|s|sec|secs|second|seconds|sek|sekund|sekundy|sekunda)\b""",
        option = RegexOption.IGNORE_CASE,
    )

    private val ALARM_REGEX = Regex(
        pattern = """^(?:alarm|budzik)\s+(\d{1,2})[:.](\d{2})(?:\s+(.+))?$""",
        option = RegexOption.IGNORE_CASE,
    )

    fun parse(input: String): DirectCommand? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        parseAlarm(trimmed)?.let { return it }
        parseTimer(trimmed)?.let { return it }
        parsePhoneNumber(trimmed)?.let { return it }
        return null
    }

    fun parseAlarm(input: String): DirectCommand.SetAlarm? {
        val match = ALARM_REGEX.matchEntire(input.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        val label = match.groupValues[3].trim().takeIf { it.isNotEmpty() }
        return DirectCommand.SetAlarm(hour = hour, minute = minute, label = label)
    }

    fun parseTimer(input: String): DirectCommand.SetTimer? {
        val match = TIMER_PREFIX_REGEX.matchEntire(input.trim()) ?: return null
        val body = match.groupValues[1].trim()
        if (body.isEmpty()) return null

        val segments = TIMER_SEGMENT_REGEX.findAll(body).toList()
        if (segments.isEmpty()) {
            // Support bare number as minutes: "timer 10" or "minutnik 5 pasta"
            val bareMatch = Regex("""^(\d+)(?:\s+(.+))?$""").matchEntire(body) ?: return null
            val minutes = bareMatch.groupValues[1].toIntOrNull() ?: return null
            if (minutes !in 1..1440) return null
            val label = bareMatch.groupValues[2].trim().takeIf { it.isNotEmpty() }
            return DirectCommand.SetTimer(durationSeconds = minutes * 60, label = label)
        }

        var totalSeconds = 0L
        var lastEnd = 0
        for (seg in segments) {
            val amount = seg.groupValues[1].toLongOrNull() ?: continue
            val unit = seg.groupValues[2].lowercase()
            val multiplier = when {
                unit.startsWith("h") || unit.startsWith("g") -> 3600L
                unit.startsWith("m") -> 60L
                else -> 1L
            }
            totalSeconds += amount * multiplier
            lastEnd = seg.range.last + 1
        }
        if (totalSeconds <= 0L || totalSeconds > 24L * 3600L) return null
        val label = body.substring(lastEnd).trim().takeIf { it.isNotEmpty() }
        return DirectCommand.SetTimer(durationSeconds = totalSeconds.toInt(), label = label)
    }

    fun parsePhoneNumber(input: String): DirectCommand.PhoneNumber? {
        val trimmed = input.trim()
        if (ISO_DATE_REGEX.matches(trimmed)) return null
        // Avoid colliding with math expressions like "123-45" or "500 + 200".
        if (trimmed.any { it in "*/×÷^%=" }) return null
        if (trimmed.indexOf('+', startIndex = 1) >= 0) return null
        if (!PHONE_ALLOWED_REGEX.matches(trimmed)) return null

        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.length < 6 || digitsOnly.length > 15) return null
        // Single hyphen between two short numbers looks like subtraction (e.g., "1000-500").
        val hyphenCount = trimmed.count { it == '-' }
        if (hyphenCount == 1 && !trimmed.startsWith("+") && !trimmed.contains(' ') && digitsOnly.length < 9) {
            return null
        }

        val dialNumber = buildString {
            if (trimmed.startsWith("+")) append('+')
            append(digitsOnly)
        }
        return DirectCommand.PhoneNumber(
            displayNumber = trimmed,
            dialNumber = dialNumber,
        )
    }
}
