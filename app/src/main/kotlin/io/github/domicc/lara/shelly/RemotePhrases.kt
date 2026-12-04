package io.github.domicc.lara.shelly

import io.github.domicc.lara.core.input.Gesture
import io.github.domicc.lara.core.shelly.RemoteWords

/**
 * What the app says for a press on the remote, for example "Taste 1 kurz". The words are in
 * [RemoteWords], where the screen takes them from too.
 */
object RemotePhrases {

    fun forPress(button: Int, gesture: Gesture): String = RemoteWords.press(button, gesture)

    /** Every phrase a four-button remote can cause; synthesised ahead of time. */
    fun all(): List<String> =
        (1..4).flatMap { button -> Gesture.entries.map { gesture -> forPress(button, gesture) } } +
            listOf(MISSED_ONE, MISSED_SEVERAL)

    const val MISSED_ONE = "einer fehlt"
    const val MISSED_SEVERAL = "mehrere fehlen"
}
