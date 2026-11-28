package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.scan.ScanStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EinstellungenScreenTest {

    private val aid = StartFacts.Aid("R-Phonak Hörgerät", connected = true)
    private val remote = StartFacts.Remote("…3A:7F", 21 * 60_000L)
    private val listening = StartFacts.Listener(running = true, scan = ScanStatus(ScanMode.LOW_POWER, off = null), sessionOpen = false)
    private val stopped = StartFacts.Listener(running = false, scan = ScanStatus(), sessionOpen = false)

    private val permissions = listOf("android.permission.RECORD_AUDIO", "android.permission.BLUETOOTH_SCAN")

    /** The checklist as [Checklist] words and colours it; everything in order unless said otherwise. */
    private fun view(
        aid: StartFacts.Aid? = this.aid,
        remote: StartFacts.Remote? = this.remote,
        listener: StartFacts.Listener = listening,
        missing: List<String> = emptyList(),
        roleHeld: Boolean = true,
        voiceKey: SetupFacts.VoiceKey = SetupFacts.VoiceKey.LARA,
        batteryExempt: Boolean = true,
        phrases: StartFacts.Phrases = StartFacts.Phrases(14, 14, StartFacts.Phrases.State.IDLE),
    ) = EinstellungenScreen.of(
        EinstellungenFacts(
            aid,
            remote,
            Checklist.rows(SetupFacts(permissions, missing, roleHeld, roleHeld, voiceKey, null, aid, batteryExempt, remote, listener, phrases)),
        ),
    )

    private fun EinstellungenView.row(id: String) = setup.first { it.id == id }

    // ---- the hearing aid

    @Test
    fun `the hearing aid - connected`() {
        assertEquals(
            EinstellungenView.Device("R-Phonak Hörgerät", "Nur dorthin gehen Töne, Ansagen und Sitzungen.", "Verbunden", Level.OK),
            view().aid,
        )
    }

    @Test
    fun `the hearing aid - chosen and not connected is calm, and says why that may be fine`() {
        assertEquals(
            EinstellungenView.Device("R-Phonak Hörgerät", "Liegt es im Ladegerät, ist das in Ordnung.", "Nicht verbunden", Level.ATTENTION),
            view(aid = aid.copy(connected = false)).aid,
        )
    }

    @Test
    fun `the hearing aid - none chosen is a fault`() {
        assertEquals(
            EinstellungenView.Device("Kein Hörgerät gewählt", "Ohne Auswahl bleibt die App stumm.", "Fehlt", Level.FAULT),
            view(aid = null).aid,
        )
    }

    // ---- the remote

    @Test
    fun `the remote - enrolled, with its last press`() {
        assertEquals(EinstellungenView.Device("Shelly …3A:7F", "Druck vor 21 min", "Angelernt", Level.OK), view().remote)
        assertEquals(
            "seit App-Start kein Druck",
            view(remote = StartFacts.Remote("…3A:7F", null)).remote.detail,
        )
    }

    @Test
    fun `the remote - a missing one is neither good nor bad`() {
        assertEquals(EinstellungenView.Device("Kein Shelly angelernt", "Suchen und anlernen", null, Level.OFF), view(remote = null).remote)
    }

    // ---- the checklist

    @Test
    fun `all eight rows, in order, and nothing to do`() {
        val view = view()
        assertEquals(
            listOf(
                SetupIds.PERMISSIONS, SetupIds.ROLE, SetupIds.VOICE_BUTTON, SetupIds.HEARING_AID,
                SetupIds.BATTERY, SetupIds.SHELLY, SetupIds.LISTENER, SetupIds.PROMPTS,
            ),
            view.setup.map { it.id },
        )
        assertEquals(List(8) { Level.OK }, view.setup.map { it.level })
        assertEquals("alles in Ordnung", view.summary)
        assertEquals(Level.OK, view.summaryLevel)
        // the hearing aid can always be chosen again
        assertEquals(listOf(SetupIds.HEARING_AID), view.setup.filter { it.action != null }.map { it.id })
        assertEquals(EinstellungenView.Action.CHOOSE, view.row(SetupIds.HEARING_AID).action)
    }

    @Test
    fun `what the screen can help with gets its button while it is not in order`() {
        val view = view(
            missing = listOf("android.permission.RECORD_AUDIO"),
            roleHeld = false,
            voiceKey = SetupFacts.VoiceKey.NOBODY,
            batteryExempt = false,
        )
        assertEquals(EinstellungenView.Action.FIX, view.row(SetupIds.PERMISSIONS).action)
        assertEquals(EinstellungenView.Action.FIX, view.row(SetupIds.ROLE).action)
        assertEquals(EinstellungenView.Action.FIX, view.row(SetupIds.BATTERY).action)
        // only a tap on the hearing aid puts this right
        assertNull(view.row(SetupIds.VOICE_BUTTON).action)
        assertEquals("fehlt: Mikrofon", view.row(SetupIds.PERMISSIONS).detail)
        assertEquals("4 offen", view.summary)
        assertEquals(Level.FAULT, view.summaryLevel)
    }

    @Test
    fun `the rows keep the words and colours of the checklist`() {
        val view = view(aid = null, batteryExempt = false)
        assertEquals(
            EinstellungenView.Row(SetupIds.HEARING_AID, "Hörgerät", "nicht gewählt · ohne Auswahl bleibt die App stumm", Level.FAULT, EinstellungenView.Action.CHOOSE),
            view.row(SetupIds.HEARING_AID),
        )
        assertEquals(
            EinstellungenView.Row(SetupIds.BATTERY, "Akku-Ausnahme", "fehlt", Level.ATTENTION, EinstellungenView.Action.FIX),
            view.row(SetupIds.BATTERY),
        )
    }

    @Test
    fun `only amber rows open - the summary is amber`() {
        val view = view(batteryExempt = false)
        assertEquals("1 offen", view.summary)
        assertEquals(Level.ATTENTION, view.summaryLevel)
    }

    @Test
    fun `what is neither good nor bad does not count as open`() {
        val view = view(
            aid = aid.copy(connected = false),
            remote = null,
            listener = stopped,
            phrases = StartFacts.Phrases(3, 14, StartFacts.Phrases.State.WARMING),
        )
        assertEquals(Level.ATTENTION, view.row(SetupIds.HEARING_AID).level)
        assertEquals(Level.OFF, view.row(SetupIds.SHELLY).level)
        // without a remote the listener has nothing to listen for
        assertEquals(Level.OFF, view.row(SetupIds.LISTENER).level)
        assertEquals(Level.OFF, view.row(SetupIds.PROMPTS).level)
        assertEquals("alles in Ordnung", view.summary)
        assertEquals(Level.OK, view.summaryLevel)
    }

    @Test
    fun `the listener's row is also what the last group and the live test show`() {
        assertEquals("läuft · Scan spar · passiv", view().listener.detail)
        assertEquals(Level.OK, view().listener.level)
        // one colour for one fact: red with a remote enrolled, a hollow dot without
        assertEquals(Level.FAULT, view(listener = stopped).listener.level)
        assertEquals(Level.OFF, view(listener = stopped, remote = null).listener.level)
    }
}
