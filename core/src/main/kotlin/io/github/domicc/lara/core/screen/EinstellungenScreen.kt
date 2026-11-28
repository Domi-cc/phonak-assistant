package io.github.domicc.lara.core.screen

/**
 * Everything place 03, "Einstellungen", is made from apart from the values of its settings.
 *
 * @param aid the hearing aid the owner chose; null if he has not
 * @param remote the remote that is enrolled; null if none is
 * @param checks the eight rows of the checklist, in their order ([Checklist.rows])
 */
class EinstellungenFacts(
    val aid: StartFacts.Aid?,
    val remote: StartFacts.Remote?,
    val checks: List<SetupCheck>,
)

/**
 * The model of place 03: the two devices, and the checklist "Einrichtung" with its colours
 * and buttons.
 *
 * @param summary "alles in Ordnung" or "2 offen": the same count the start screen shows
 * @param listener the checklist's row about the listener, shown once more beside the scan settings
 */
data class EinstellungenView(
    val aid: Device,
    val remote: Device,
    val setup: List<Row>,
    val summary: String,
    val summaryLevel: Level,
    val listener: Row,
) {
    /**
     * A device as a row that opens something: its name, a line about it, and its state in a word.
     *
     * @param chip null for a device that is not there and need not be
     */
    data class Device(val title: String, val detail: String, val chip: String?, val level: Level)

    /** @param action the button at the end of the row; null for a row that is only read */
    data class Row(val id: String, val label: String, val detail: String, val level: Level, val action: Action?)

    enum class Action(val label: String) {
        /** Choose the hearing aid; always offered. */
        CHOOSE("Wählen"),

        /** Take the owner to the remedy: Android's question or settings. */
        FIX("Beheben"),
    }
}

/**
 * Makes place 03 from the facts. The words and colours of the checklist's rows are
 * [Checklist]'s; this adds the buttons and the count of what is open.
 */
object EinstellungenScreen {

    /** The rows the screen can take the owner to a remedy for. */
    private val fixable = setOf(SetupIds.PERMISSIONS, SetupIds.ROLE, SetupIds.BATTERY)

    fun of(facts: EinstellungenFacts): EinstellungenView {
        val rows = facts.checks.map { check ->
            EinstellungenView.Row(
                check.id,
                check.label,
                check.detail,
                check.level,
                when {
                    check.id == SetupIds.HEARING_AID -> EinstellungenView.Action.CHOOSE
                    check.ok != true && check.id in fixable -> EinstellungenView.Action.FIX
                    else -> null
                },
            )
        }
        val open = facts.checks.count { it.ok == false }
        return EinstellungenView(
            aid = aid(facts.aid),
            remote = remote(facts.remote),
            setup = rows,
            summary = if (open == 0) "alles in Ordnung" else "$open offen",
            summaryLevel = when {
                open == 0 -> Level.OK
                rows.any { it.level == Level.FAULT } -> Level.FAULT
                else -> Level.ATTENTION
            },
            listener = rows.firstOrNull { it.id == SetupIds.LISTENER }
                ?: EinstellungenView.Row(SetupIds.LISTENER, "Lausch-Dienst", "", Level.OFF, null),
        )
    }

    private fun aid(aid: StartFacts.Aid?): EinstellungenView.Device = when {
        aid == null -> EinstellungenView.Device("Kein Hörgerät gewählt", "Ohne Auswahl bleibt die App stumm.", "Fehlt", Level.FAULT)
        aid.connected -> EinstellungenView.Device(aid.name, "Nur dorthin gehen Töne, Ansagen und Sitzungen.", "Verbunden", Level.OK)
        else -> EinstellungenView.Device(aid.name, StartScreen.IN_THE_CHARGER, "Nicht verbunden", Level.ATTENTION)
    }

    /** Without a remote the app still works by tap, so a missing one is neither good nor bad. */
    private fun remote(remote: StartFacts.Remote?): EinstellungenView.Device = when {
        remote == null -> EinstellungenView.Device("Kein Shelly angelernt", "Suchen und anlernen", null, Level.OFF)
        else -> EinstellungenView.Device("Shelly " + remote.address, Checklist.lastPress(remote), "Angelernt", Level.OK)
    }
}
