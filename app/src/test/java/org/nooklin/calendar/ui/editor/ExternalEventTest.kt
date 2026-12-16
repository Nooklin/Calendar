package org.nooklin.calendar.ui.editor

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalEventTest {
    private val amsterdam = ZoneId.of("Europe/Amsterdam")

    // 2026-12-01 10:00 and 11:30 in Amsterdam (UTC+1) are 09:00 and 10:30 UTC
    private val nine = 1_796_115_600_000L
    private val ten30 = nine + 90 * 60_000L

    private fun raw(
        title: String? = "Dentist", location: String? = "Main street 1", notes: String? = "Bring the card", allDay: Boolean = false,
        rrule: String? = null, begin: Long? = nine, end: Long? = ten30
    ) = RawExternalEvent(title, location, notes, allDay, rrule, begin, end)

    @Test
    fun aTimedEventUsesTheZoneOfThePhone() {
        val r = raw().toResult(amsterdam)
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), r.start)
        assertEquals(LocalDateTime.of(2026, 12, 1, 11, 30), r.end)
        assertEquals("Dentist", r.prefill.title)
        assertEquals("Main street 1", r.prefill.location)
        assertEquals("Bring the card", r.prefill.notes)
    }

    @Test
    fun anEndThatIsNotAfterTheStartIsDropped() {
        assertNull(raw(end = nine).toResult(amsterdam).end)
        assertNull(raw(end = nine - 1000).toResult(amsterdam).end)
        assertNull(raw(end = null).toResult(amsterdam).end)
    }

    @Test
    fun noBeginMeansNoTimes() {
        val r = raw(begin = null, end = ten30).toResult(amsterdam)
        assertNull(r.start)
        assertNull(r.end)
        assertEquals("Dentist", r.prefill.title)
    }

    @Test
    fun aWholeDayIsReadInUtcWithTheEndOnTheDayAfter() {
        // 2026-12-01 00:00 UTC and 2026-12-03 00:00 UTC: the first and the second of December
        val day = 1_796_083_200_000L
        val r = raw(allDay = true, begin = day, end = day + 2 * 86_400_000L).toResult(amsterdam)
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), r.start)
        assertEquals(LocalDateTime.of(2026, 12, 3, 0, 0), r.end)
        assertTrue(r.prefill.allDay)
    }

    @Test
    fun aWholeDayWithoutAnEndLastsOneDay() {
        val day = 1_796_083_200_000L
        val r = raw(allDay = true, begin = day, end = null).toResult(ZoneId.of("America/Los_Angeles"))
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), r.start)
        assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), r.end)
    }

    @Test
    fun aRepeatThatIsUnderstoodIsKept() {
        assertEquals("FREQ=WEEKLY;BYDAY=MO", raw(rrule = "FREQ=WEEKLY;BYDAY=MO").toResult(amsterdam).prefill.rrule)
        assertEquals("FREQ=DAILY", raw(rrule = "RRULE:FREQ=DAILY").toResult(amsterdam).prefill.rrule)
    }

    @Test
    fun aRepeatThatIsNotUnderstoodIsLeftOut() {
        assertNull(raw(rrule = "nonsense").toResult(amsterdam).prefill.rrule)
        assertNull(raw(rrule = "").toResult(amsterdam).prefill.rrule)
        assertNull(raw(rrule = null).toResult(amsterdam).prefill.rrule)
    }

    @Test
    fun missingAndLongTextIsHandled() {
        val r = raw(title = null, location = null, notes = "x".repeat(60_000)).toResult(amsterdam)
        assertEquals("", r.prefill.title)
        assertEquals("", r.prefill.location)
        assertEquals(50_000, r.prefill.notes.length)
        assertEquals("a", raw(title = "  a  ").toResult(amsterdam).prefill.title)
    }
}
