package com.typeway.launcher.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarEventLogicTest {

    private val now = 1_800_000_000_000L
    private val minute = 60_000L
    private val hour = 3_600_000L

    private fun event(
        eventId: Long,
        calendarId: Long = 1L,
        title: String = "Event $eventId",
        beginOffset: Long,
        endOffset: Long,
        allDay: Boolean = false,
    ) = UpcomingEvent(
        eventId = eventId,
        calendarId = calendarId,
        title = title,
        beginMillis = now + beginOffset,
        endMillis = now + endOffset,
        allDay = allDay,
    )

    @Test
    fun `ended and far-future events are excluded`() {
        val events = listOf(
            event(1, beginOffset = -2 * hour, endOffset = -1 * hour), // ended
            event(2, beginOffset = -1 * hour, endOffset = 0L), // ends exactly now -> ended
            event(3, beginOffset = 1 * hour, endOffset = 2 * hour), // upcoming within window
            event(4, beginOffset = 48 * hour, endOffset = 49 * hour), // starts at horizon -> included
            event(5, beginOffset = 48 * hour + minute, endOffset = 49 * hour), // beyond horizon
        )
        val result = CalendarEventLogic.selectUpcoming(events, setOf(1L), now)
        assertEquals(listOf(3L, 4L), result.map { it.eventId })
    }

    @Test
    fun `ongoing events are included and sorted before upcoming events`() {
        val events = listOf(
            event(10, title = "Upcoming A", beginOffset = 2 * hour, endOffset = 3 * hour),
            event(11, title = "Ongoing long", beginOffset = -5 * hour, endOffset = 4 * hour),
            event(12, title = "Upcoming B", beginOffset = 1 * hour, endOffset = 2 * hour),
            event(13, title = "Ongoing ending soon", beginOffset = -1 * hour, endOffset = 30 * minute),
            event(14, title = "Ongoing ends later", beginOffset = -3 * hour, endOffset = 1 * hour),
        )
        val result = CalendarEventLogic.selectUpcoming(events, setOf(1L), now)
        assertEquals(listOf(13L, 14L, 11L, 12L, 10L), result.map { it.eventId })
        assertTrue(CalendarEventLogic.isOngoing(result[0], now))
        assertTrue(CalendarEventLogic.isOngoing(result[1], now))
        assertTrue(CalendarEventLogic.isOngoing(result[2], now))
        assertFalse(CalendarEventLogic.isOngoing(result[3], now))
        assertFalse(CalendarEventLogic.isOngoing(result[4], now))
    }

    @Test
    fun `only selected calendar ids are included`() {
        val events = listOf(
            event(1, calendarId = 1L, beginOffset = 1 * hour, endOffset = 2 * hour),
            event(2, calendarId = 2L, beginOffset = 1 * hour, endOffset = 2 * hour),
            event(3, calendarId = 3L, beginOffset = 1 * hour, endOffset = 2 * hour),
            event(4, calendarId = 2L, beginOffset = -30 * minute, endOffset = 30 * minute),
        )
        // The ongoing event (id 4) sorts before the upcoming event (id 2).
        assertEquals(listOf(4L, 2L), CalendarEventLogic.selectUpcoming(events, setOf(2L), now).map { it.eventId })
        assertEquals(listOf(1L, 3L), CalendarEventLogic.selectUpcoming(events, setOf(1L, 3L), now).map { it.eventId })
        assertEquals(emptyList<Long>(), CalendarEventLogic.selectUpcoming(events, emptySet(), now).map { it.eventId })
    }

    @Test
    fun `upcoming events with equal start time tie-break deterministically`() {
        val events = listOf(
            event(3, title = "Later end", beginOffset = hour, endOffset = 3 * hour),
            event(2, title = "Early end", beginOffset = hour, endOffset = 2 * hour),
            event(1, title = "Same time", beginOffset = hour, endOffset = 2 * hour),
        )
        val first = CalendarEventLogic.selectUpcoming(events, setOf(1L), now).map { it.eventId }
        val second = CalendarEventLogic.selectUpcoming(events.reversed(), setOf(1L), now).map { it.eventId }
        assertEquals(listOf(1L, 2L, 3L), first)
        assertEquals(first, second)
    }

    @Test
    fun `all-day ongoing events and multi-day ongoing events are retained`() {
        val events = listOf(
            event(1, title = "All day today", beginOffset = -12 * hour, endOffset = 12 * hour, allDay = true),
            event(2, title = "Conference", beginOffset = -48 * hour, endOffset = 2 * hour),
        )
        val result = CalendarEventLogic.selectUpcoming(events, setOf(1L), now)
        assertEquals(listOf(2L, 1L), result.map { it.eventId })
        assertTrue(result[1].allDay)
    }

    @Test
    fun `invalid events with end before begin are dropped and duplicates collapse`() {
        val events = listOf(
            event(1, beginOffset = 2 * hour, endOffset = 1 * hour), // invalid
            event(2, beginOffset = 1 * hour, endOffset = 2 * hour),
            event(2, beginOffset = 1 * hour, endOffset = 2 * hour), // duplicate instance
            event(3, beginOffset = -hour, endOffset = hour), // ongoing
        )
        val result = CalendarEventLogic.selectUpcoming(events, setOf(1L), now)
        assertEquals(listOf(3L, 2L), result.map { it.eventId })
    }

    @Test
    fun `custom window hours are respected`() {
        val events = listOf(
            event(1, beginOffset = 90 * minute, endOffset = 3 * hour),
            event(2, beginOffset = 3 * hour, endOffset = 4 * hour),
        )
        assertEquals(listOf(1L), CalendarEventLogic.selectUpcoming(events, setOf(1L), now, windowHours = 2L).map { it.eventId })
        assertEquals(listOf(1L, 2L), CalendarEventLogic.selectUpcoming(events, setOf(1L), now, windowHours = 3L).map { it.eventId })
        assertEquals(emptyList<Long>(), CalendarEventLogic.selectUpcoming(events, setOf(1L), now, windowHours = 0L).map { it.eventId })
    }
}
