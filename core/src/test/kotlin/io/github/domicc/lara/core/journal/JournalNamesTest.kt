package io.github.domicc.lara.core.journal

import kotlin.test.Test
import kotlin.test.assertEquals

class JournalNamesTest {

    /**
     * These words stand in the journal's files, in the journals the owner has already shared
     * and in the documents. The app writes them from these constants now, so a change here
     * would change what is written.
     */
    @Test
    fun `the reasons of the announcements and the marker are the words the journal has always had`() {
        assertEquals("hourly", JournalNames.REASON_HOURLY)
        assertEquals("calendar", JournalNames.REASON_REMINDER)
        assertEquals("calendar_test", JournalNames.REASON_NEXT_EVENT)
        assertEquals("calendar_rehearsal", JournalNames.REASON_REHEARSAL)
        assertEquals("screen_silence", JournalNames.REASON_SILENCE)
        assertEquals("rehearsal", JournalNames.KIND_REHEARSAL)
        assertEquals("marker", JournalNames.MARKER)
    }
}
