package io.github.domicc.lara.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChannelWatchTest {

    @Test
    fun `a channel that stays open is looked at after 15 s, a minute, five minutes and then every quarter of an hour`() {
        assertEquals(15_000L, ChannelWatch.nextLookMs(0))
        assertEquals(60_000L, ChannelWatch.nextLookMs(15_000))
        assertEquals(300_000L, ChannelWatch.nextLookMs(60_003))
        assertEquals(900_000L, ChannelWatch.nextLookMs(300_000))
        assertEquals(1_800_000L, ChannelWatch.nextLookMs(900_010))
        assertEquals(2_700_000L, ChannelWatch.nextLookMs(1_800_000))
    }

    @Test
    fun `every look lies after the moment it is asked for`() {
        var open = 0L
        repeat(12) {
            val next = ChannelWatch.nextLookMs(open)
            assertTrue(next > open)
            open = next
        }
    }

    @Test
    fun `an open stream that nobody plays into is the case to find`() {
        // an announcement of this app ended twelve seconds ago, and Android lists no player
        assertTrue(ChannelWatch.nobodyPlays(ownPlaying = false, ownEndedAgoMs = 12_000, players = 0))
        // a stream the app never played into, with no player
        assertTrue(ChannelWatch.nobodyPlays(ownPlaying = false, ownEndedAgoMs = null, players = 0))
    }

    @Test
    fun `an announcement and the seconds Android adds to it explain an open stream`() {
        assertFalse(ChannelWatch.nobodyPlays(ownPlaying = true, ownEndedAgoMs = 60_000, players = 0))
        assertFalse(ChannelWatch.nobodyPlays(ownPlaying = false, ownEndedAgoMs = 3_500, players = 0))
        assertFalse(ChannelWatch.nobodyPlays(ownPlaying = false, ownEndedAgoMs = ChannelWatch.LINGER_MS - 1, players = 0))
    }

    @Test
    fun `another player explains an open stream`() {
        assertFalse(ChannelWatch.nobodyPlays(ownPlaying = false, ownEndedAgoMs = 60_000, players = 1))
    }

    @Test
    fun `open means either channel`() {
        assertFalse(ChannelNow(watching = true, aidConnected = true).open)
        assertTrue(ChannelNow(watching = true, aidConnected = true, mediaOpenMs = 1).open)
        assertTrue(ChannelNow(watching = true, aidConnected = true, voiceOpenMs = 1).open)
    }
}
