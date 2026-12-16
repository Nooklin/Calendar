package org.nooklin.calendar.ui.editor

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.nooklin.calendar.data.recurrence.Recurrence

/** What another app filled in for a new event. The editor starts with these values; nothing is saved before the user saves. */
data class EditorPrefill(
    val title: String = "",
    val location: String = "",
    val notes: String = "",
    val allDay: Boolean = false,
    val rrule: String? = null
)

/** The values of the request of another app as they arrive, with the times in milliseconds as Android sends them. */
data class RawExternalEvent(
    val title: String?,
    val location: String?,
    val notes: String?,
    val allDay: Boolean,
    val rrule: String?,
    val beginMs: Long?,
    val endMs: Long?
) {
    /** The start and the end are null when the other app gave none (or an end that is not after the start). */
    class Result(val prefill: EditorPrefill, val start: LocalDateTime?, val end: LocalDateTime?)

    fun toResult(zone: ZoneId): Result {
        val rule = rrule?.trim()?.removePrefix("RRULE:")?.takeIf { it.isNotEmpty() && Recurrence.parse(it) != null }
        val prefill = EditorPrefill(
            title = title.orEmpty().trim().take(MAX_LINE),
            location = location.orEmpty().trim().take(MAX_LINE),
            notes = notes.orEmpty().trim().take(MAX_NOTES),
            allDay = allDay,
            rrule = rule
        )
        if (beginMs == null) return Result(prefill, null, null)
        return if (allDay) {
            // A whole day is sent as midnight in UTC, and the end is the start of the day after the last day
            val start = Instant.ofEpochMilli(beginMs).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay()
            val end = endMs?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay() }
            Result(prefill, start, end?.takeIf { it > start } ?: start.plusDays(1))
        } else {
            val start = Instant.ofEpochMilli(beginMs).atZone(zone).toLocalDateTime()
            val end = endMs?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime() }
            Result(prefill, start, end?.takeIf { it > start })
        }
    }

    private companion object {
        const val MAX_LINE = 1000
        const val MAX_NOTES = 50_000
    }
}
