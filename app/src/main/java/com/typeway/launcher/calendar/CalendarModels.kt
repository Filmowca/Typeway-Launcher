package com.typeway.launcher.calendar

/** A local device calendar available through CalendarContract. */
data class LocalCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val color: Int? = null,
)

/** A local calendar event instance returned for the At a Glance window. */
data class UpcomingEvent(
    val eventId: Long,
    val calendarId: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val location: String? = null,
)

/**
 * Pure filtering and sorting for At a Glance calendar events.
 *
 * Window rules:
 * - Ongoing events (begin <= now < end) are always included and sorted first, ending soonest first.
 * - Upcoming events starting within the next [UPCOMING_WINDOW_HOURS] are included afterwards,
 *   sorted by start time.
 * - Ended events and events outside the window are dropped.
 * - Only events belonging to [selectedCalendarIds] are included; an empty selection yields none.
 */
object CalendarEventLogic {

    const val UPCOMING_WINDOW_HOURS = 48L
    const val UPCOMING_WINDOW_MS = UPCOMING_WINDOW_HOURS * 3_600_000L

    // Repository query lookback so long-running / multi-day ongoing events are not missed.
    const val LOOKBACK_HOURS = 24L * 30L
    const val LOOKBACK_MS = LOOKBACK_HOURS * 3_600_000L

    fun isOngoing(event: UpcomingEvent, nowMillis: Long): Boolean =
        event.beginMillis <= nowMillis && event.endMillis > nowMillis

    fun selectUpcoming(
        events: List<UpcomingEvent>,
        selectedCalendarIds: Set<Long>,
        nowMillis: Long,
        windowHours: Long = UPCOMING_WINDOW_HOURS,
    ): List<UpcomingEvent> {
        if (selectedCalendarIds.isEmpty()) return emptyList()

        val horizon = nowMillis + windowHours.coerceAtLeast(0L) * 3_600_000L
        val selected = events.asSequence()
            .filter { it.calendarId in selectedCalendarIds }
            .filter { it.endMillis > it.beginMillis }
            .filter { it.endMillis > nowMillis }
            .filter { it.beginMillis <= nowMillis || it.beginMillis <= horizon }
            .distinctBy { EventKey(it.eventId, it.beginMillis, it.endMillis, it.calendarId) }
            .toList()

        return selected.sortedWith(eventComparator(nowMillis))
    }

    private fun eventComparator(nowMillis: Long): Comparator<UpcomingEvent> =
        Comparator { first, second ->
            val firstOngoing = isOngoing(first, nowMillis)
            val secondOngoing = isOngoing(second, nowMillis)
            when {
                firstOngoing != secondOngoing -> if (firstOngoing) -1 else 1
                firstOngoing -> compareValuesBy(
                    first,
                    second,
                    { it.endMillis },
                    { it.beginMillis },
                    { it.calendarId },
                    { it.eventId },
                    { it.title },
                )
                else -> compareValuesBy(
                    first,
                    second,
                    { it.beginMillis },
                    { it.endMillis },
                    { it.calendarId },
                    { it.eventId },
                    { it.title },
                )
            }
        }

    private data class EventKey(
        val eventId: Long,
        val beginMillis: Long,
        val endMillis: Long,
        val calendarId: Long,
    )
}
