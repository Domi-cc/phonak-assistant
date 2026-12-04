package io.github.domicc.lara.core.announce

/**
 * The rules of the direct way into the hearing aid, without Android.
 *
 * Normally an announcement goes where Android sends media, and is skipped unless that is the
 * hearing aid alone. In the car that is never so: Android Auto takes the media, and for two
 * days every announcement on the road was skipped although the hearing aid was connected and
 * in the ear. The owner on 2 December 2026: the announcement could still have gone to the
 * hearing aid; what matters is that it never comes out of the car.
 *
 * So when media would go elsewhere, the app plays chime and speech itself and ties its sound
 * to the hearing aid. Android may or may not honour such a tie. That is why the sound starts
 * with silence: in it the app asks where Android really sends the sound, and plays on only
 * if the answer is the hearing aid.
 */
object DirectRouteRules {

    /**
     * The silence in front of a tied sound is at least this long, whatever the lead-in
     * setting says: the question for the route needs the time.
     */
    const val MIN_QUIET_MS = 600

    /**
     * The question has to be answered this long before the silence ends. What Android has
     * taken out of the app's buffer by then is still silence.
     */
    const val MARGIN_MS = 150

    /** The silence in front of the chime on the direct way, from the setting "Vorlauf". */
    fun quiet(leadInMs: Int): Int = maxOf(leadInMs, MIN_QUIET_MS)

    /**
     * Why an announcement does not take the direct way, or null. The normal way does not need
     * these questions: during a call or a session media does not go to the hearing aid's
     * media channel, so it skips by itself. A tied sound would go there all the same.
     *
     * @param call the phone is in a call or rings
     * @param sessionBusy a session has the voice link to the hearing aid
     * @param aidIsAnOutput Android lists the hearing aid's media channel as an output
     */
    fun refuse(call: Boolean, sessionBusy: Boolean, aidIsAnOutput: Boolean): String? = when {
        call -> "phone_call"
        sessionBusy -> "session_busy"
        !aidIsAnOutput -> "hearing_aid_is_no_output"
        else -> null
    }

    /**
     * Why a tied sound that is playing has to stop now, or null. Asked again and again from
     * its first sample to its last.
     *
     * @param toAid where Android says the sound goes: true for the hearing aid, false for
     * anything else, null if it has not said
     * @param confirmed an earlier look at this sound found it going to the hearing aid
     * @param elapsedMs since the sound was started
     * @param quietMs how much silence the sound begins with
     */
    fun stop(toAid: Boolean?, confirmed: Boolean, elapsedMs: Long, quietMs: Int): String? = when {
        toAid == false -> if (confirmed) "output_lost" else "direct_route_refused"
        toAid == null && !confirmed && elapsedMs >= quietMs - MARGIN_MS -> "direct_route_unknown"
        else -> null
    }
}
