package io.github.domicc.lara.core.announce

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DirectRouteRulesTest {

    @Test
    fun `the direct way is taken when the hearing aid is an output and nothing else has the ear`() {
        assertNull(DirectRouteRules.refuse(call = false, sessionBusy = false, aidIsAnOutput = true))
    }

    @Test
    fun `not into a phone call, not into a session, not without the hearing aid`() {
        assertEquals("phone_call", DirectRouteRules.refuse(call = true, sessionBusy = false, aidIsAnOutput = true))
        assertEquals("session_busy", DirectRouteRules.refuse(call = false, sessionBusy = true, aidIsAnOutput = true))
        assertEquals("hearing_aid_is_no_output", DirectRouteRules.refuse(call = false, sessionBusy = false, aidIsAnOutput = false))
        // a call in the car is the case that matters most: it is named first
        assertEquals("phone_call", DirectRouteRules.refuse(call = true, sessionBusy = true, aidIsAnOutput = false))
    }

    @Test
    fun `while Android has not said where the sound goes the silence in front is waited out`() {
        assertNull(DirectRouteRules.stop(toAid = null, confirmed = false, elapsedMs = 0, quietMs = 600))
        assertNull(DirectRouteRules.stop(toAid = null, confirmed = false, elapsedMs = 600L - DirectRouteRules.MARGIN_MS - 1, quietMs = 600))
    }

    @Test
    fun `without an answer in time nothing audible is played`() {
        assertEquals(
            "direct_route_unknown",
            DirectRouteRules.stop(toAid = null, confirmed = false, elapsedMs = 600L - DirectRouteRules.MARGIN_MS, quietMs = 600),
        )
    }

    @Test
    fun `a sound that Android sends elsewhere is stopped at once`() {
        // the car took it although it was tied to the hearing aid
        assertEquals("direct_route_refused", DirectRouteRules.stop(toAid = false, confirmed = false, elapsedMs = 40, quietMs = 600))
        // the hearing aid went away in the middle of a word
        assertEquals("output_lost", DirectRouteRules.stop(toAid = false, confirmed = true, elapsedMs = 2_000, quietMs = 600))
    }

    @Test
    fun `once the hearing aid has the sound it plays on`() {
        assertNull(DirectRouteRules.stop(toAid = true, confirmed = false, elapsedMs = 80, quietMs = 600))
        assertNull(DirectRouteRules.stop(toAid = true, confirmed = true, elapsedMs = 3_000, quietMs = 600))
        // an answer that is missing for a moment after a good one stops nothing
        assertNull(DirectRouteRules.stop(toAid = null, confirmed = true, elapsedMs = 3_000, quietMs = 600))
    }

    @Test
    fun `the silence in front is long enough to ask in`() {
        assertEquals(DirectRouteRules.MIN_QUIET_MS, DirectRouteRules.quiet(450))
        assertEquals(1_500, DirectRouteRules.quiet(1_500))
        assertEquals(3_000, DirectRouteRules.quiet(3_000))
    }
}
