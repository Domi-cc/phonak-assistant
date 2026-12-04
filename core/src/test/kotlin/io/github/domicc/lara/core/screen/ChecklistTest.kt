package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.scan.ScanStatus
import io.github.domicc.lara.core.screen.StartFacts.Phrases
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChecklistTest {

    private val all = listOf(
        "android.permission.RECORD_AUDIO",
        "android.permission.BLUETOOTH_CONNECT",
        "android.permission.BLUETOOTH_SCAN",
        "android.permission.POST_NOTIFICATIONS",
    )
    private val scanning = StartFacts.Listener(running = true, scan = ScanStatus(ScanMode.LOW_POWER, off = null), sessionOpen = false)

    /** Everything set up and in order. */
    private fun facts(
        missing: List<String> = emptyList(),
        roleHeld: Boolean = true,
        serviceBound: Boolean = true,
        voiceKey: SetupFacts.VoiceKey = SetupFacts.VoiceKey.LARA,
        voiceKeyApp: String? = null,
        aid: StartFacts.Aid? = StartFacts.Aid("R-Phonak Hörgerät", connected = true),
        batteryExempt: Boolean = true,
        remote: StartFacts.Remote? = StartFacts.Remote("…3A:7F", 21 * 60_000L),
        listener: StartFacts.Listener = scanning,
        phrases: Phrases = Phrases(14, 14, Phrases.State.IDLE),
    ) = SetupFacts(all, missing, roleHeld, serviceBound, voiceKey, voiceKeyApp, aid, batteryExempt, remote, listener, phrases)

    private fun row(facts: SetupFacts, id: String) = Checklist.rows(facts).first { it.id == id }

    @Test
    fun `eight rows in their order, all in order`() {
        assertEquals(
            listOf(
                SetupCheck(SetupIds.PERMISSIONS, "Berechtigungen", true, "Mikrofon, Geräte in der Nähe, Mitteilungen", Level.OK),
                SetupCheck(SetupIds.ROLE, "Assistentenrolle", true, "Lara · Dienst gebunden", Level.OK),
                SetupCheck(SetupIds.VOICE_BUTTON, "Hörgeräte-Sprachtaste", true, "öffnet Lara („Immer“)", Level.OK),
                SetupCheck(SetupIds.HEARING_AID, "Hörgerät", true, "R-Phonak Hörgerät · verbunden", Level.OK),
                SetupCheck(SetupIds.BATTERY, "Akku-Ausnahme", true, "erteilt", Level.OK),
                SetupCheck(SetupIds.SHELLY, "Shelly-Fernbedienung", true, "…3A:7F · Druck vor 21 min", Level.OK),
                SetupCheck(SetupIds.LISTENER, "Lausch-Dienst", true, "läuft · Scan spar · passiv", Level.OK),
                SetupCheck(SetupIds.PROMPTS, "Stimme", true, "14 von 14 Sätze bereit", Level.OK),
            ),
            Checklist.rows(facts()),
        )
    }

    @Test
    fun `missing permissions are named in German and are a fault`() {
        assertEquals(
            SetupCheck(SetupIds.PERMISSIONS, "Berechtigungen", false, "fehlt: Mikrofon, Mitteilungen", Level.FAULT),
            row(facts(missing = listOf("android.permission.RECORD_AUDIO", "android.permission.POST_NOTIFICATIONS")), SetupIds.PERMISSIONS),
        )
    }

    @Test
    fun `the assistant role - not chosen, or chosen and its service not bound`() {
        assertEquals(
            SetupCheck(SetupIds.ROLE, "Assistentenrolle", false, "nicht gewählt", Level.FAULT),
            row(facts(roleHeld = false, serviceBound = false), SetupIds.ROLE),
        )
        assertEquals(
            SetupCheck(SetupIds.ROLE, "Assistentenrolle", false, "Lara gewählt · Dienst noch nicht gebunden", Level.FAULT),
            row(facts(serviceBound = false), SetupIds.ROLE),
        )
    }

    @Test
    fun `the voice key of the hearing aid - nobody, no default, another app`() {
        fun detail(key: SetupFacts.VoiceKey, app: String? = null) = row(facts(voiceKey = key, voiceKeyApp = app), SetupIds.VOICE_BUTTON)
        assertEquals(SetupCheck(SetupIds.VOICE_BUTTON, "Hörgeräte-Sprachtaste", false, "keine App zuständig", Level.FAULT), detail(SetupFacts.VoiceKey.NOBODY))
        assertEquals("kein Standard · entsperrt tippen, Lara mit „Immer“ wählen", detail(SetupFacts.VoiceKey.NO_DEFAULT).detail)
        assertEquals("öffnet com.example.assistant", detail(SetupFacts.VoiceKey.OTHER, "com.example.assistant").detail)
        assertEquals(Level.FAULT, detail(SetupFacts.VoiceKey.OTHER, "com.example.assistant").level)
    }

    @Test
    fun `the hearing aid - not chosen is a fault, not connected is calm`() {
        assertEquals(
            SetupCheck(SetupIds.HEARING_AID, "Hörgerät", false, "nicht gewählt · ohne Auswahl bleibt die App stumm", Level.FAULT),
            row(facts(aid = null), SetupIds.HEARING_AID),
        )
        assertEquals(
            SetupCheck(SetupIds.HEARING_AID, "Hörgerät", null, "R-Phonak Hörgerät · nicht verbunden", Level.ATTENTION),
            row(facts(aid = StartFacts.Aid("R-Phonak Hörgerät", connected = false)), SetupIds.HEARING_AID),
        )
    }

    @Test
    fun `a missing battery exemption is worth a look`() {
        assertEquals(SetupCheck(SetupIds.BATTERY, "Akku-Ausnahme", false, "fehlt", Level.ATTENTION), row(facts(batteryExempt = false), SetupIds.BATTERY))
    }

    @Test
    fun `the remote - missing is neither good nor bad`() {
        assertEquals(SetupCheck(SetupIds.SHELLY, "Shelly-Fernbedienung", null, "nicht angelernt", Level.OFF), row(facts(remote = null), SetupIds.SHELLY))
        assertEquals("…3A:7F · seit App-Start kein Druck", row(facts(remote = StartFacts.Remote("…3A:7F", null)), SetupIds.SHELLY).detail)
    }

    @Test
    fun `the listener - one rule for its colour, wherever it is shown`() {
        val down = StartFacts.Listener(running = false, scan = ScanStatus(), sessionOpen = false)
        // with a remote enrolled a listener that does not run is a real fault
        assertEquals(SetupCheck(SetupIds.LISTENER, "Lausch-Dienst", false, "läuft nicht", Level.FAULT), row(facts(listener = down), SetupIds.LISTENER))
        // without a remote it has nothing to listen for: neither good nor bad, and not counted as open
        assertEquals(
            SetupCheck(SetupIds.LISTENER, "Lausch-Dienst", null, "läuft nicht", Level.OFF),
            row(facts(remote = null, listener = down), SetupIds.LISTENER),
        )
        assertEquals(Checklist.Reading("läuft nicht", Level.OFF, null), Checklist.listener(down, enrolled = false))
        assertEquals(Checklist.Reading("läuft nicht", Level.FAULT, false), Checklist.listener(down, enrolled = true))
    }

    @Test
    fun `the listener - its scan, the session, the rescue scan`() {
        fun detail(scan: ScanStatus, sessionOpen: Boolean = false) =
            row(facts(listener = StartFacts.Listener(true, scan, sessionOpen)), SetupIds.LISTENER).detail
        assertEquals("läuft · Scan spar · aktiv", detail(ScanStatus(ScanMode.LOW_POWER, passive = false, off = null)))
        assertEquals("Scan mittel · Sitzung offen · passiv · Rettungs-Scan an", detail(ScanStatus(ScanMode.BALANCED, rescue = true, off = null), sessionOpen = true))
    }

    @Test
    fun `the listener - running without its scan says why and is worth a look`() {
        fun row(off: String, remote: StartFacts.Remote? = StartFacts.Remote("…3A:7F", null)) =
            row(facts(remote = remote, listener = StartFacts.Listener(true, ScanStatus(off = off), false)), SetupIds.LISTENER)
        assertEquals(SetupCheck(SetupIds.LISTENER, "Lausch-Dienst", false, "kein Scan · Bluetooth ist aus", Level.ATTENTION), row(ScanStatus.BLUETOOTH_OFF))
        assertEquals("kein Scan · Berechtigung fehlt", row(ScanStatus.NO_SCAN_PERMISSION).detail)
        assertEquals("Scan startet in bis zu 30 s", row(ScanStatus.WAITING).detail)
        assertEquals("kein Scan · Start fehlgeschlagen · siehe Protokoll unter Debug", row(ScanStatus.SCAN_FAILED).detail)
        assertEquals(
            SetupCheck(SetupIds.LISTENER, "Lausch-Dienst", null, "läuft · kein Scan · Shelly nicht angelernt", Level.OFF),
            row(ScanStatus.NOT_ENROLLED, remote = null),
        )
    }

    @Test
    fun `the phrases - made, being made, missing, failed`() {
        fun row(phrases: Phrases) = row(facts(phrases = phrases), SetupIds.PROMPTS)
        assertEquals(SetupCheck(SetupIds.PROMPTS, "Stimme", null, "Sätze werden erzeugt · 3 von 14", Level.OFF), row(Phrases(3, 14, Phrases.State.WARMING)))
        assertEquals(SetupCheck(SetupIds.PROMPTS, "Stimme", null, "9 von 14 Sätze bereit · sonst Töne", Level.OFF), row(Phrases(9, 14, Phrases.State.IDLE)))
        assertEquals(
            SetupCheck(SetupIds.PROMPTS, "Stimme", false, "9 von 14 Sätze bereit · sonst Töne · keine deutsche Stimme installiert", Level.ATTENTION),
            row(Phrases(9, 14, Phrases.State.FAILED, problem = "no_german_voice: de")),
        )
        assertEquals(
            "0 von 14 Sätze bereit · sonst Töne · keine Sprachausgabe auf dem Telefon erreichbar",
            row(Phrases(0, 14, Phrases.State.FAILED, problem = "engine_timeout")).detail,
        )
        assertEquals(
            "0 von 14 Sätze bereit · sonst Töne · Sprachausgabe scheitert · siehe Protokoll unter Debug",
            row(Phrases(0, 14, Phrases.State.FAILED, problem = "synthesis")).detail,
        )
        assertNull(Checklist.phrases(Phrases(14, 14, Phrases.State.IDLE)).more)
    }

    @Test
    fun `what is read once is the same for the start screen's facts`() {
        val facts = facts(roleHeld = true, serviceBound = false)
        assertEquals(
            mapOf(
                SetupIds.PERMISSIONS to true, SetupIds.ROLE to false, SetupIds.VOICE_BUTTON to true, SetupIds.HEARING_AID to true,
                SetupIds.BATTERY to true, SetupIds.SHELLY to true, SetupIds.LISTENER to true, SetupIds.PROMPTS to true,
            ),
            Checklist.checks(Checklist.rows(facts)),
        )
    }
}
