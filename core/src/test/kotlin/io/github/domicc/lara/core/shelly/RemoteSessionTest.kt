package io.github.domicc.lara.core.shelly

import io.github.domicc.lara.core.input.Gesture
import io.github.domicc.lara.core.input.Input
import io.github.domicc.lara.core.input.InputPath
import io.github.domicc.lara.core.input.InputSource
import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteSessionTest {

    private val session = RemoteSession()

    private fun press(button: Int, gesture: Gesture = Gesture.PRESS, missed: Int = 0) =
        Input(InputSource.SHELLY, 1_000, button, gesture, InputPath.BLE_CALLBACK, missed)

    @Test
    fun `a press is said with its button and gesture`() {
        assertEquals(RemoteStep.Say(1, Gesture.PRESS, missed = 0, ends = false), session.onInput(press(1)))
        assertEquals(RemoteStep.Say(2, Gesture.DOUBLE, missed = 0, ends = false), session.onInput(press(2, Gesture.DOUBLE)))
        assertEquals(2, session.presses)
    }

    @Test
    fun `a held button is said once, when it is released`() {
        // the owner's remote on 30 November 2026: "hold" while button 3 was down, "press" 150 ms later
        assertEquals(RemoteStep.Held, session.onInput(press(3, Gesture.HOLD)))
        assertEquals(RemoteStep.Say(3, Gesture.PRESS, missed = 0, ends = false), session.onInput(press(3)))
        assertEquals(RemoteStep.Held, session.onInput(press(3, Gesture.HOLD_RELEASE)))
        assertEquals(1, session.presses)
    }

    @Test
    fun `a long press of button 4 ends the session, a hold of it does not`() {
        assertEquals(RemoteStep.Held, session.onInput(press(4, Gesture.HOLD)))
        assertEquals(RemoteStep.Say(4, Gesture.LONG, missed = 0, ends = true), session.onInput(press(4, Gesture.LONG)))
        assertEquals(RemoteStep.Say(3, Gesture.LONG, missed = 0, ends = false), RemoteSession().onInput(press(3, Gesture.LONG)))
    }

    @Test
    fun `the loss before the first event is not the session's`() {
        assertEquals(RemoteStep.Say(1, Gesture.PRESS, missed = 0, ends = false), session.onInput(press(1, missed = 5)))
        assertEquals(RemoteStep.Say(2, Gesture.PRESS, missed = 1, ends = false), session.onInput(press(2, missed = 1)))
    }

    @Test
    fun `a loss seen at a hold is said with the next press`() {
        session.onInput(press(1))
        assertEquals(RemoteStep.Held, session.onInput(press(2, Gesture.HOLD, missed = 2)))
        assertEquals(RemoteStep.Say(2, Gesture.PRESS, missed = 2, ends = false), session.onInput(press(2)))
        assertEquals(RemoteStep.Say(2, Gesture.PRESS, missed = 0, ends = false), session.onInput(press(2)))
    }

    @Test
    fun `a hold as the first event takes the loss before the session with it`() {
        assertEquals(RemoteStep.Held, session.onInput(press(1, Gesture.HOLD, missed = 7)))
        assertEquals(RemoteStep.Say(1, Gesture.PRESS, missed = 0, ends = false), session.onInput(press(1)))
    }

    @Test
    fun `a tap ends, another requester asks for the echo test, a press without a button is ignored`() {
        assertEquals(RemoteStep.End, session.onInput(Input(InputSource.HEARING_AID_TAP, 1_000)))
        for (source in listOf(InputSource.SCREEN, InputSource.ADB, InputSource.ASSIST_GESTURE)) {
            assertEquals(RemoteStep.Echo, session.onInput(Input(source, 1_000)), source.name)
        }
        assertEquals(RemoteStep.Ignore, session.onInput(Input(InputSource.SHELLY, 1_000)))
        assertEquals(0, session.presses)
    }
}
