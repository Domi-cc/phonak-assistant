package io.github.domicc.lara.core.shelly

import io.github.domicc.lara.core.bthome.ButtonEvent
import io.github.domicc.lara.core.input.Gesture

/**
 * The words for a press on the remote: "Taste 1 kurz". One wording for what is spoken into
 * the hearing aid and for what the screen shows about it, so that the two cannot drift apart.
 * A spoken phrase is identified by its text: change a word here and the phrase is made anew.
 */
object RemoteWords {

    fun press(button: Int, gesture: Gesture): String = "Taste $button ${word(gesture)}"

    /**
     * The same from a journal line, which has the button as a number and the gesture as the
     * lower-case name of its [Gesture].
     *
     * @return "Taste 2" for a gesture this build does not know, null without a button
     */
    fun press(button: Any?, gesture: Any?): String? {
        val number = (button as? Number)?.toInt() ?: return null
        val known = Gesture.entries.firstOrNull { it.name.lowercase() == gesture }
        return if (known == null) "Taste $number" else press(number, known)
    }

    /**
     * The gesture of a raw advertisement in the same words, for the lists of the screen's
     * scan: "kurz", "lang doppelt"; "–" for a button that reports nothing.
     */
    fun word(event: ButtonEvent): String = Gesture.entries.firstOrNull { it.name == event.name }?.let(::word) ?: "–"

    private fun word(gesture: Gesture): String = when (gesture) {
        Gesture.PRESS -> "kurz"
        Gesture.DOUBLE -> "doppelt"
        Gesture.TRIPLE -> "dreifach"
        Gesture.LONG -> "lang"
        Gesture.LONG_DOUBLE -> "lang doppelt"
        Gesture.LONG_TRIPLE -> "lang dreifach"
        Gesture.HOLD -> "gehalten"
        Gesture.HOLD_RELEASE -> "losgelassen"
        Gesture.UNKNOWN -> "unbekannt"
    }
}
