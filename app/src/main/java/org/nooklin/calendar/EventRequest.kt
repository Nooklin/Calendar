package org.nooklin.calendar

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.nooklin.calendar.ui.editor.RawExternalEvent

/**
 * Another app asks to add an event: the standard request of Android to add a calendar event. The app root picks it up,
 * opens the editor with the values filled in and clears it. Nothing is saved until the user saves.
 */
object EventRequest {
    var pending by mutableStateOf<RawExternalEvent?>(null)

    fun from(intent: Intent?) {
        if (intent == null) return
        if (intent.action != Intent.ACTION_INSERT && intent.action != Intent.ACTION_EDIT) return
        // A request to change an event of another calendar app (an address with an event number) is not ours to open
        if (intent.data.hasEventNumber()) return
        pending = RawExternalEvent(
            title = intent.getCharSequenceExtra(CalendarContract.Events.TITLE)?.toString(),
            location = intent.getCharSequenceExtra(CalendarContract.Events.EVENT_LOCATION)?.toString(),
            notes = intent.getCharSequenceExtra(CalendarContract.Events.DESCRIPTION)?.toString(),
            allDay = intent.getBooleanExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false),
            rrule = intent.getStringExtra(CalendarContract.Events.RRULE),
            beginMs = intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, NONE).takeIf { it != NONE },
            endMs = intent.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, NONE).takeIf { it != NONE }
        )
    }

    private const val NONE = Long.MIN_VALUE

    private fun Uri?.hasEventNumber() = this?.lastPathSegment?.toLongOrNull() != null
}
