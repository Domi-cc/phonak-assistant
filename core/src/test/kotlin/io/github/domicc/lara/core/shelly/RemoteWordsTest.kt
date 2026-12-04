package io.github.domicc.lara.core.shelly

import io.github.domicc.lara.core.bthome.ButtonEvent
import io.github.domicc.lara.core.input.Gesture
import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteWordsTest {

    @Test
    fun `the gesture of a raw advertisement has the words of the spoken phrase`() {
        assertEquals("kurz", RemoteWords.word(ButtonEvent.PRESS))
        assertEquals("lang doppelt", RemoteWords.word(ButtonEvent.LONG_DOUBLE))
        assertEquals("unbekannt", RemoteWords.word(ButtonEvent.UNKNOWN))
        // every gesture the app can speak has an event it comes from, under the same name
        for (gesture in Gesture.entries) {
            assertEquals(RemoteWords.press(1, gesture), "Taste 1 " + RemoteWords.word(ButtonEvent.valueOf(gesture.name)))
        }
    }

    @Test
    fun `a button that reports nothing is a dash`() {
        assertEquals("–", RemoteWords.word(ButtonEvent.NONE))
    }
}
