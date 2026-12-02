package io.github.domicc.lara.core.announce

/**
 * When the app's hold on the phone's speech engine is no good any more, without Android.
 *
 * The app keeps one connection to the engine for as long as its process lives, and the process
 * lives for days. The engine is an app of its own and is updated on its own: on 2 December
 * 2026 the update came at 03:08, Android dropped the connection, and every announcement after
 * that ended in `engine_refused`, the chime without the words, until somebody would have
 * restarted the app. A connection that is dead stays dead; only a new one speaks again.
 */
object SpeechEngineRules {

    /**
     * Whether an engine that was asked for German just now can be kept.
     *
     * @param germanAvailable Android's answer to "is German available": 0 or more for yes, -1
     * for missing data, -2 for not supported. An engine Android is no longer bound to answers
     * -2 as well, which is what makes this question a test of the connection.
     */
    fun usable(germanAvailable: Int): Boolean = germanAvailable >= 0

    /**
     * Whether an announcement ended in a way that says the engine failed. The connection is
     * then given up, so that the next announcement starts with a new one whatever the reason
     * was.
     *
     * @param result how the announcement ended, as in the journal's `announce_end`; null if it
     * never got that far
     */
    fun spoilt(result: String?): Boolean = result != null && result.startsWith("engine_")
}
