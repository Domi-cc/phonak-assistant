package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.scan.ScanStatus

/**
 * One row of the setup checklist: the wording, whether it is in order, and its colour.
 *
 * @param id one of [SetupIds]
 * @param ok true in order, false not in order (counted as "offen"), null neither
 * @param level the colour of the row, the same wherever the row is shown
 */
data class SetupCheck(val id: String, val label: String, val ok: Boolean?, val detail: String, val level: Level)

/**
 * What the app reads from Android for the setup checklist, once a second while it is on the
 * screen (`ui.SetupStatus`). Only facts: every word and every colour is made here in `core`,
 * where it is tested.
 *
 * @param permissions the runtime permissions the app needs, as Android names them
 * @param missing those of them that are not granted
 * @param roleHeld the app is Android's digital assistant
 * @param serviceBound Android has bound the assistant service
 * @param voiceKey which app Android would start for the hearing-aid tap right now
 * @param voiceKeyApp the package of that app, for [VoiceKey.OTHER]
 * @param aid the hearing aid the owner chose; null if he has not
 * @param remote the remote that is enrolled; null if none is
 */
class SetupFacts(
    val permissions: List<String>,
    val missing: List<String>,
    val roleHeld: Boolean,
    val serviceBound: Boolean,
    val voiceKey: VoiceKey,
    val voiceKeyApp: String?,
    val aid: StartFacts.Aid?,
    val batteryExempt: Boolean,
    val remote: StartFacts.Remote?,
    val listener: StartFacts.Listener,
    val phrases: StartFacts.Phrases,
) {
    enum class VoiceKey {
        /** No app answers the hearing aid's voice key. */
        NOBODY,

        /** Lara, chosen with "Immer". */
        LARA,

        /** Android would ask which app to use. */
        NO_DEFAULT,

        /** Another app is the default. */
        OTHER,
    }
}

/**
 * The setup checklist "Einrichtung" in words and colours: eight rows, made from what the app
 * reads from Android. The start screen's rows of "Zustand" and the tab "Live-Test" take the
 * same readings ([aid], [remote], [listener], [phrases]), so that one fact has one wording
 * and one colour wherever it stands.
 *
 * The colours: red for a real fault (a permission, the assistant role, the hearing aid's
 * voice key, no hearing aid chosen, the listener not running although a remote is enrolled),
 * amber for everything else that is not in order and for the hearing aid that is chosen and
 * not connected, a hollow dot for what is neither good nor bad.
 */
object Checklist {

    /**
     * What one row says about its subject.
     *
     * @param state the words that must be readable ("verbunden", "läuft · Scan spar")
     * @param ok true in order, false not in order, null neither
     * @param name what the state is said about, shown before it ("R-Phonak Hörgerät")
     * @param more what only the checklist has room for
     */
    data class Reading(val state: String, val level: Level, val ok: Boolean?, val name: String? = null, val more: String? = null) {
        /** The whole of it in one line, as the checklist shows it. */
        val detail: String get() = listOfNotNull(name, state, more).joinToString(" · ")
    }

    fun rows(facts: SetupFacts): List<SetupCheck> = listOf(
        permissions(facts),
        role(facts),
        voiceKey(facts),
        check(SetupIds.HEARING_AID, "Hörgerät", aid(facts.aid).let { if (facts.aid == null) it.copy(more = "ohne Auswahl bleibt die App stumm") else it }),
        if (facts.batteryExempt) SetupCheck(SetupIds.BATTERY, "Akku-Ausnahme", true, "erteilt", Level.OK)
        else SetupCheck(SetupIds.BATTERY, "Akku-Ausnahme", false, "fehlt", Level.ATTENTION),
        check(SetupIds.SHELLY, "Shelly-Fernbedienung", remote(facts.remote)),
        check(SetupIds.LISTENER, "Lausch-Dienst", listener(facts.listener, enrolled = facts.remote != null)),
        check(SetupIds.PROMPTS, PHRASES, phrases(facts.phrases)),
    )

    /** The rows by their [SetupIds], as the start screen's facts take them. */
    fun checks(rows: List<SetupCheck>): Map<String, Boolean?> = rows.associate { it.id to it.ok }

    private fun check(id: String, label: String, reading: Reading) = SetupCheck(id, label, reading.ok, reading.detail, reading.level)

    private fun permissions(facts: SetupFacts): SetupCheck =
        if (facts.missing.isEmpty()) SetupCheck(SetupIds.PERMISSIONS, "Berechtigungen", true, ScreenWords.permissions(facts.permissions), Level.OK)
        else SetupCheck(SetupIds.PERMISSIONS, "Berechtigungen", false, "fehlt: " + ScreenWords.permissions(facts.missing), Level.FAULT)

    private fun role(facts: SetupFacts): SetupCheck = when {
        facts.roleHeld && facts.serviceBound -> SetupCheck(SetupIds.ROLE, "Assistentenrolle", true, "Lara · Dienst gebunden", Level.OK)
        facts.roleHeld -> SetupCheck(SetupIds.ROLE, "Assistentenrolle", false, "Lara gewählt · Dienst noch nicht gebunden", Level.FAULT)
        else -> SetupCheck(SetupIds.ROLE, "Assistentenrolle", false, "nicht gewählt", Level.FAULT)
    }

    private fun voiceKey(facts: SetupFacts): SetupCheck {
        val label = "Hörgeräte-Sprachtaste"
        return when (facts.voiceKey) {
            SetupFacts.VoiceKey.LARA -> SetupCheck(SetupIds.VOICE_BUTTON, label, true, "öffnet Lara („Immer“)", Level.OK)
            SetupFacts.VoiceKey.NOBODY -> SetupCheck(SetupIds.VOICE_BUTTON, label, false, "keine App zuständig", Level.FAULT)
            SetupFacts.VoiceKey.NO_DEFAULT ->
                SetupCheck(SetupIds.VOICE_BUTTON, label, false, "kein Standard · entsperrt tippen, Lara mit „Immer“ wählen", Level.FAULT)
            SetupFacts.VoiceKey.OTHER -> SetupCheck(SetupIds.VOICE_BUTTON, label, false, "öffnet " + facts.voiceKeyApp.orEmpty(), Level.FAULT)
        }
    }

    /** The hearing aid: not chosen is a fault; chosen and not connected is calm, it lies in its charger every night. */
    fun aid(aid: StartFacts.Aid?): Reading = when {
        aid == null -> Reading(NOT_CHOSEN, Level.FAULT, false)
        aid.connected -> Reading("verbunden", Level.OK, true, name = aid.name)
        else -> Reading("nicht verbunden", Level.ATTENTION, null, name = aid.name)
    }

    /** The remote. Without one the app still works by tap, so a missing one is neither good nor bad. */
    fun remote(remote: StartFacts.Remote?): Reading = when {
        remote == null -> Reading("nicht angelernt", Level.OFF, null)
        else -> Reading(lastPress(remote), Level.OK, true, name = remote.address)
    }

    /** "Druck vor 21 min", wherever the remote's last press is told. Short: it shares a line with the address. */
    fun lastPress(remote: StartFacts.Remote): String =
        remote.lastPressAgoMs?.let { "Druck vor " + ScreenWords.ago(it) } ?: "seit App-Start kein Druck"

    /**
     * The listener. It counts as fine only while it really scans. Not running is a real fault
     * when a remote is enrolled; without a remote it has nothing to listen for and is
     * neither good nor bad. Running without its scan is worth a look, and says why.
     *
     * @param enrolled a remote is enrolled
     */
    fun listener(listener: StartFacts.Listener, enrolled: Boolean): Reading {
        val scan = listener.scan
        val mode = scan.mode
        return when {
            !listener.running -> if (enrolled) Reading("läuft nicht", Level.FAULT, false) else Reading("läuft nicht", Level.OFF, null)
            mode != null -> Reading(
                if (listener.sessionOpen) "Scan ${ScreenWords.scanMode(mode)} · Sitzung offen" else "läuft · Scan ${ScreenWords.scanMode(mode)}",
                Level.OK,
                true,
                more = listOfNotNull(if (scan.passive) "passiv" else "aktiv", if (scan.rescue) "Rettungs-Scan an" else null).joinToString(" · "),
            )
            else -> when (scan.off) {
                ScanStatus.NOT_ENROLLED -> Reading("läuft · kein Scan", Level.OFF, null, more = "Shelly nicht angelernt")
                // the listener starts the scan by itself as soon as Android's budget allows
                ScanStatus.WAITING -> Reading("Scan startet in bis zu 30 s", Level.ATTENTION, false)
                ScanStatus.BLUETOOTH_OFF -> Reading("kein Scan · Bluetooth ist aus", Level.ATTENTION, false)
                ScanStatus.NO_SCAN_PERMISSION -> Reading("kein Scan · Berechtigung fehlt", Level.ATTENTION, false)
                else -> Reading("kein Scan · Start fehlgeschlagen", Level.ATTENTION, false, more = ScreenWords.IN_THE_JOURNAL)
            }
        }
    }

    /**
     * The spoken phrases of the sessions ("Taste 1 kurz", "Beende"). Missing ones are no
     * obstacle: sessions then use tones. So this is amber only when making them failed, and
     * neither good nor bad while they are being made or have not been asked for yet.
     */
    fun phrases(phrases: StartFacts.Phrases): Reading {
        val count = "${phrases.ready} von ${phrases.total}"
        return when {
            phrases.ready == phrases.total -> Reading("$count Sätze bereit", Level.OK, true)
            phrases.state == StartFacts.Phrases.State.WARMING -> Reading("Sätze werden erzeugt · $count", Level.OFF, null)
            phrases.state == StartFacts.Phrases.State.FAILED -> {
                val problem = phrases.problem.orEmpty()
                val why = when {
                    problem.startsWith("engine_init") || problem.startsWith("engine_timeout") -> "keine Sprachausgabe auf dem Telefon erreichbar"
                    problem.startsWith("no_german_voice") -> "keine deutsche Stimme installiert"
                    else -> "Sprachausgabe scheitert · " + ScreenWords.IN_THE_JOURNAL
                }
                Reading("$count Sätze bereit · sonst Töne", Level.ATTENTION, false, more = why)
            }
            else -> Reading("$count Sätze bereit · sonst Töne", Level.OFF, null)
        }
    }

    /** The name of the phrases on the screen. Not "Ansagen": that is the place for what Lara says by herself. */
    const val PHRASES = "Stimme"

    /** The hearing aid has not been chosen: the word of the dialog that chooses it ("Gewählt"). */
    const val NOT_CHOSEN = "nicht gewählt"
}
