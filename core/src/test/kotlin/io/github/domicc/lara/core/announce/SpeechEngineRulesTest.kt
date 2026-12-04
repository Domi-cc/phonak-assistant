package io.github.domicc.lara.core.announce

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpeechEngineRulesTest {

    @Test
    fun `an engine that has German is kept`() {
        // Android's answers: 0 language, 1 language and country, 2 with variant
        for (answer in 0..2) assertTrue(SpeechEngineRules.usable(answer), "answer $answer")
    }

    @Test
    fun `an engine that no longer answers for German is replaced`() {
        // -1 data missing; -2 not supported, which is also what Android answers for an engine
        // it is no longer bound to
        for (answer in listOf(-1, -2)) assertFalse(SpeechEngineRules.usable(answer), "answer $answer")
    }

    @Test
    fun `an announcement the engine failed takes the engine with it`() {
        // 2 December 2026: every announcement ended this way after the engine's update at night
        assertTrue(SpeechEngineRules.spoilt("engine_refused"))
        assertTrue(SpeechEngineRules.spoilt("engine_error"))
        assertTrue(SpeechEngineRules.spoilt("engine_error_-4"))
        assertTrue(SpeechEngineRules.spoilt("engine_attributes_refused"))
    }

    @Test
    fun `any other end leaves the engine alone`() {
        for (result in listOf("ok", "timeout", "output_changed", "hearing_aid_gone", "newer_sample")) {
            assertFalse(SpeechEngineRules.spoilt(result), result)
        }
        assertFalse(SpeechEngineRules.spoilt(null))
    }
}
