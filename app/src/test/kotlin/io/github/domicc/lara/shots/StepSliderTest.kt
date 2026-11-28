package io.github.domicc.lara.shots

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import io.github.domicc.lara.ui.kit.StepSlider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The one promise of [StepSlider] that no picture shows: its thumb stands on the step the
 * caller passes, whatever was done to it, unless a finger is dragging it right now.
 */
@OptIn(ExperimentalTestApi::class)
class StepSliderTest : ShotTest() {

    /** A caller that does not take over what it is asked for: Android may refuse a loudness. */
    @Test
    fun thumbReturnsToTheCallersStep() {
        registerHost()
        val asked = mutableListOf<Int>()
        var releases = 0
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                Page { StepSlider(step = 18, last = 25, onStep = { asked += it }, onRelease = { releases++ }) }
            }
            val slider = onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            fun thumb() = slider.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current

            slider.performTouchInput { down(Offset(30f, centerY)); up() }
            waitForIdle()
            assertTrue("a tap near the start asks for a low step", asked.isNotEmpty() && asked.last() < 5)
            assertEquals("after a tap", 18f, thumb())

            slider.performSemanticsAction(SemanticsActions.SetProgress) { it(22f) }
            waitForIdle()
            assertEquals("a screen reader's step reaches the caller", 22, asked.last())
            assertEquals("after a screen reader's step", 18f, thumb())

            slider.performTouchInput { down(center); moveBy(Offset(100f, 0f)); up() }
            waitForIdle()
            assertEquals("after a quick drag", 18f, thumb())
            assertTrue("letting go is reported", releases >= 2)
        }
    }

    /** A caller that takes over every step: the thumb stays where it was put, and no step is handed over twice. */
    @Test
    fun thumbFollowsACallerThatFollows() {
        registerHost()
        val asked = mutableListOf<Int>()
        var step by mutableIntStateOf(18)
        runAndroidComposeUiTest(ComponentActivity::class.java) {
            setContent {
                Page { StepSlider(step = step, last = 25, onStep = { asked += it; step = it }) }
            }
            val slider = onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            fun thumb() = slider.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current

            slider.performSemanticsAction(SemanticsActions.SetProgress) { it(22f) }
            waitForIdle()
            assertEquals(22, step)
            assertEquals(22f, thumb())
            assertEquals("each step is handed over once", asked.distinct(), asked)

            // the caller changes the step by itself: the loudness keys of the phone
            step = 7
            waitForIdle()
            assertEquals(7f, thumb())
        }
    }
}
