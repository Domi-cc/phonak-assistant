package io.github.domicc.lara.shots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.ui.kit.AlertBlock
import io.github.domicc.lara.ui.kit.BottomMenu
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.EventLine
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.LaraScaffold
import io.github.domicc.lara.ui.kit.Rule
import io.github.domicc.lara.ui.kit.Stage
import io.github.domicc.lara.ui.kit.StageState
import io.github.domicc.lara.ui.kit.StatusRow
import io.github.domicc.lara.ui.kit.Tone
import io.github.domicc.lara.ui.kit.TopBar
import io.github.domicc.lara.ui.kit.takesSpare
import io.github.domicc.lara.ui.kit.toBracketLine
import io.github.domicc.lara.ui.theme.LaraGrid
import io.github.domicc.lara.ui.theme.LaraTheme
import org.junit.Test

/**
 * The stage in each of its states, where it will stand: under the top bar and the large
 * sentence, above the rows of the start screen and the menu, on every screen of [Screens]
 * at its real height. The start screen itself is not built yet; this is the kit's parts put
 * together the way the design has them, with invented content.
 */
class StageShots : ShotTest() {

    @Test
    fun next() = shot("stage-next") {
        Start(
            "Bereit",
            Tone.Ok,
            hero = "Lara hört zu",
            state = StageState.Next(
                sentence = "In 10 Minuten: Zahnarzt",
                time = "14:20",
                caption = "Nächste Ansage",
                detail = "in 18 Minuten",
                source = "Termin · Beginn 14:30",
                note = "Danach 15:00",
            ),
        )
    }

    /** The rings of a session, caught one second into their cycle. */
    @Test
    fun session() = shot("stage-session") {
        Start("Sitzung", Tone.Ok, hero = "Sitzung läuft", state = sessionState, live = true, shellyAgo = "Druck vor 2 s", listener = "Scan mittel · Sitzung offen")
    }

    /** The same with animations switched off in Android's settings: two rings that stand still. */
    @Test
    fun sessionStill() = shot("stage-session-still", screens = Screens.reference) {
        Start(
            "Sitzung",
            Tone.Ok,
            hero = "Sitzung läuft",
            state = sessionState,
            live = true,
            moving = false,
            shellyAgo = "Druck vor 2 s",
            listener = "Scan mittel · Sitzung offen",
        )
    }

    @Test
    fun empty() = shot("stage-empty") {
        Start(
            "Bereit",
            Tone.Ok,
            hero = "Lara hört zu",
            state = StageState.Empty(
                text = "Keine Ansage in den nächsten 24 Stunden.",
                caption = "Nächste Ansage",
                detail = "keine geplant",
                source = "Stundenansage aus",
                note = "Termine an",
            ),
        )
    }

    /** Something is the matter that is not the hearing aid: a warning in the stage, no alarm. */
    @Test
    fun warning() = shot("stage-warning", screens = Screens.reference) {
        Start(
            "Achtung",
            Tone.Attention,
            hero = "Lara hört zu",
            state = StageState.Empty(
                text = "Der Kalender des Telefons ließ sich nicht lesen.",
                tone = Tone.Attention,
                caption = "Nächste Ansage",
                detail = "unbekannt",
                source = "Mehr im Protokoll unter Debug",
                note = "Stundenansage an",
            ),
        )
    }

    /**
     * The hearing aid in its charger: calm, amber, no alarm.
     *
     * OPEN: the large sentence "Lara wartet." is a placeholder of the gallery. What the start
     * screen says in this state is the owner's to decide.
     */
    @Test
    fun calm() = shot("stage-calm") {
        Start(
            "Achtung",
            Tone.Attention,
            hero = "Lara wartet",
            hearingAid = false,
            state = StageState.Calm(
                sentence = "Hörgerät nicht verbunden",
                line = "Liegt es im Ladegerät, ist das in Ordnung.",
                time = "14:20",
                caption = "Nächste Ansage",
                detail = "fällt aus",
                source = "R-Phonak Hörgerät",
                note = "Verbindet sich von selbst",
            ),
        )
    }

    /** A sentence that is cut after three lines, and labels of two: what the stage grows by. */
    @Test
    fun long() = shot("stage-long") {
        Start(
            "Bereit",
            Tone.Ok,
            hero = "Lara hört zu",
            state = StageState.Next(
                sentence = "In 10 Minuten: Jahreshauptversammlung des Kleingartenvereins mit anschließendem Grillen im Vereinsheim",
                time = "14:20",
                caption = "Nächste Ansage",
                detail = "in 1 Stunde und 18 Minuten",
                source = "Termin · Beginn 14:30 · Kalender Verein",
                note = "Danach 15:00 · volle Stunde",
            ),
        )
    }

    /** A word that is longer than a line, on the screens where that happens: divided by German rules. */
    @Test
    fun longWord() = shot("stage-long-word", screens = listOf(Screens.narrow, Screens.largeType, Screens.narrowLargeType)) {
        Start(
            "Bereit",
            Tone.Ok,
            hero = "Lara hört zu",
            state = StageState.Next(
                sentence = "In 10 Minuten: Donaudampfschifffahrtsgesellschaft",
                time = "14:20",
                caption = "Nächste Ansage",
                detail = "in 18 Minuten",
                source = "Termin · Beginn 14:30",
                note = "Danach 15:00",
            ),
        )
    }

    /**
     * A real fault: the red block stands where the stage would, and the rows below stay. The
     * menu carries its mark on the place where the fault is put right.
     */
    @Test
    fun alert() = shot("stage-alert") {
        LaraTheme {
            LaraScaffold(
                topBar = { TopBar("Stumm", Tone.Fault) },
                menu = { BottomMenu(menu(third = Tone.Fault), selected = 0, onSelect = {}) },
            ) {
                Box(Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp)) {
                    AlertBlock(
                        heading = "Lara ist stumm",
                        lead = "Kein Hörgerät gewählt.",
                        body = "Nur an das gewählte Gerät gehen Töne, Ansagen und Sitzungen. Ohne Auswahl bleibt Lara stumm.",
                        kicker = "Keine Ansage · keine Sitzung",
                        topStart = "01 / Jetzt",
                        topEnd = "Hörgerät fehlt",
                        bottomStart = "Nächste Ansage 14:20",
                        bottomEnd = "fällt aus",
                        action = "Hörgerät wählen",
                        secondAction = "Zur Einrichtung",
                    )
                }
                BracketFrame(Modifier.padding(start = LaraGrid.margin, top = 16.dp, end = LaraGrid.margin)) {
                    Group("Zustand", rule = false) {
                        StatusRow(Tone.Fault, "Hörgerät", "nicht gewählt")
                        StatusRows(hearingAid = null)
                    }
                }
            }
        }
    }
}

private val sessionState = StageState.Session(
    clock = "0:12",
    said = "Taste 1 kurz",
    waiting = "Sitzung läuft.",
    caption = "Zuletzt gesagt",
    detail = "vor 2 Sekunden",
    source = "Shelly-Sitzung",
    note = "Endet nach 30 s Ruhe",
)

/**
 * The start screen as the design has it, around the stage in one of its states. The stage
 * takes the height the screen has left over, up to a square: the frame and the stage both
 * carry `takesSpare()`. That is how the start screen is to be built.
 */
@Composable
private fun Start(
    status: String,
    tone: Tone,
    hero: String,
    state: StageState,
    live: Boolean = false,
    moving: Boolean = true,
    hearingAid: Boolean = true,
    shellyAgo: String = "Druck vor 21 min",
    listener: String = "läuft · Scan spar",
) {
    LaraTheme {
        LaraScaffold(
            topBar = { TopBar(status, tone, live = live, moving = moving) },
            menu = { BottomMenu(menu(), selected = 0, onSelect = {}) },
        ) {
            BracketFrame(
                Modifier.takesSpare().padding(start = LaraGrid.margin, top = 16.dp, end = LaraGrid.margin),
                eyebrow = "01 / Jetzt",
                heading = hero,
                hero = true,
                stop = tone,
            ) {
                Stage(state, Modifier.takesSpare(upToWidth = 1f).toBracketLine(), moving = moving)
                Hairline(rule = Rule.Bright)
                Group("Zustand", rule = false) {
                    StatusRows(hearingAid, shellyAgo, listener)
                }
                Group("Zuletzt", above = 16.dp) {
                    EventLine("14:00:02", "Ansage · „14 Uhr“")
                    EventLine("13:41:20", "Sitzung · 3 Tasten · „Beende“")
                    EventLine("13:41:09", "Shelly · Taste 1 kurz")
                }
            }
        }
    }
}

/** @param hearingAid true connected, false not connected, null left out */
@Composable
private fun StatusRows(hearingAid: Boolean?, shellyAgo: String = "Druck vor 21 min", listener: String = "läuft · Scan spar") {
    when (hearingAid) {
        true -> StatusRow(Tone.Ok, "Hörgerät", "verbunden", name = "R-Phonak Hörgerät")
        false -> StatusRow(Tone.Attention, "Hörgerät", "nicht verbunden", name = "R-Phonak Hörgerät")
        null -> Unit
    }
    StatusRow(Tone.Ok, "Shelly", shellyAgo, name = "…3A:7F")
    StatusRow(Tone.Ok, "Lausch-Dienst", listener)
    StatusRow(Tone.Ok, "Stimme", "14 von 14 Sätze bereit")
    StatusRow(Tone.Ok, "Einrichtung", "alles in Ordnung")
}
