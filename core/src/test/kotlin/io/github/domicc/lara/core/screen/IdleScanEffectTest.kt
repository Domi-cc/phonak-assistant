package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.scan.ScanMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IdleScanEffectTest {

    @Test
    fun `the frugal mode loses most single presses and costs least`() {
        val lines = IdleScanEffect.of(ScanMode.LOW_POWER, 0)
        assertEquals("0,5 s alle 10 s (5 %)", lines.listening)
        assertEquals("etwa jeder sechste kommt an", lines.press)
        assertEquals("am wenigsten", lines.battery)
        assertFalse(lines.reliable)
    }

    @Test
    fun `renewing the frugal scan only costs wake-ups`() {
        val lines = IdleScanEffect.of(ScanMode.LOW_POWER, 2)
        assertEquals("0,5 s alle 10 s (5 %)", lines.listening)
        assertEquals("am wenigsten fürs Lauschen, dazu 30 kurze Weckrufe pro Stunde, die in dieser Stufe nichts bringen", lines.battery)
        assertFalse(lines.reliable)
    }

    @Test
    fun `a higher mode without renewal falls back after the timeout`() {
        for (mode in listOf(ScanMode.BALANCED, ScanMode.LOW_LATENCY)) {
            val lines = IdleScanEffect.of(mode, 0)
            assertTrue(lines.listening.startsWith("nur die ersten 5 Minuten "), lines.listening)
            assertTrue(lines.listening.endsWith("danach 0,5 s alle 10 s (5 %)"), lines.listening)
            assertEquals("nach 5 Minuten etwa jeder sechste", lines.press)
            assertEquals("kaum mehr als spar", lines.battery)
            assertFalse(lines.reliable)
        }
    }

    @Test
    fun `the middle mode renewed below the timeout hears every press`() {
        val lines = IdleScanEffect.of(ScanMode.BALANCED, 2)
        assertEquals("0,18 s alle 0,73 s (25 %)", lines.listening)
        assertEquals("sollte jedes Mal ankommen", lines.press)
        assertEquals("fünfmal so viel Lauschen wie spar, dazu 30 kurze Weckrufe pro Stunde", lines.battery)
        assertTrue(lines.reliable)
        assertEquals("fünfmal so viel Lauschen wie spar, dazu 15 kurze Weckrufe pro Stunde", IdleScanEffect.of(ScanMode.BALANCED, 4).battery)
    }

    @Test
    fun `the fast mode renewed listens all the time`() {
        val lines = IdleScanEffect.of(ScanMode.LOW_LATENCY, 4)
        assertEquals("durchgehend (100 %)", lines.listening)
        assertEquals("zwanzigmal so viel Lauschen wie spar, dazu 15 kurze Weckrufe pro Stunde", lines.battery)
        assertTrue(lines.reliable)
    }

    @Test
    fun `a renewal no faster than the timeout covers only part of the time`() {
        val atTimeout = IdleScanEffect.of(ScanMode.BALANCED, 5)
        assertFalse(atTimeout.reliable)
        val lines = IdleScanEffect.of(ScanMode.BALANCED, 60)
        assertEquals("5 von 60 Minuten 0,18 s alle 0,73 s (25 %), sonst 0,5 s alle 10 s (5 %)", lines.listening)
        assertEquals("nur in 5 von 60 Minuten sicher", lines.press)
        assertEquals("zwischen spar und fünfmal so viel Lauschen, dazu ein kurzer Weckruf alle 60 Minuten", lines.battery)
        assertFalse(lines.reliable)
    }

    @Test
    fun `every offered renewal stays below the timeout`() {
        assertEquals(0, IdleScanEffect.REFRESH_CHOICES.first())
        assertTrue(IdleScanEffect.REFRESH_CHOICES.drop(1).all { it in 1 until IdleScanEffect.TIMEOUT_MINUTES })
        assertEquals(listOf("nie", "2 min", "4 min"), IdleScanEffect.REFRESH_CHOICES.map(IdleScanEffect::refreshWord))
    }
}
