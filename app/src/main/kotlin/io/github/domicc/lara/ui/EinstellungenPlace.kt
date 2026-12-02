package io.github.domicc.lara.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.BuildInfo
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.core.input.TapProgram
import io.github.domicc.lara.core.scan.ScanConfig
import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.screen.Checklist
import io.github.domicc.lara.core.screen.EinstellungenView
import io.github.domicc.lara.core.screen.IdleScanEffect
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.ScreenWords
import io.github.domicc.lara.core.screen.SetupIds
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.ButtonSize
import io.github.domicc.lara.ui.kit.ChoiceRow
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.KeyValueRow
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.StatusChip
import io.github.domicc.lara.ui.kit.ThinBar
import io.github.domicc.lara.ui.kit.TitleRow
import io.github.domicc.lara.ui.kit.ToggleRow
import io.github.domicc.lara.ui.kit.Tone

/**
 * The values of the settings place 03 shows.
 *
 * @param tap what a tap on the hearing aid starts
 * @param wakes "Shelly weckt auf"
 * @param scan the scan settings: how the phone listens for the remote
 */
data class EinstellungenSettings(val tap: TapProgram, val wakes: Boolean, val scan: ScanConfig)

/** What the owner can do on place 03. Every callback has a default that does nothing, for the pictures. */
class EinstellungenActions(
    /** Open the choice of the hearing aid. */
    val onChooseAid: () -> Unit = {},
    val onTap: (TapProgram) -> Unit = {},
    /** Open the page "Shelly". */
    val onShelly: () -> Unit = {},
    val onWakes: (Boolean) -> Unit = {},
    /** The button of a row of the checklist; the argument is the row's id ([SetupIds]). */
    val onFix: (String) -> Unit = {},
    val onIdleScan: (ScanMode) -> Unit = {},
    /** "Scan erneuern": every so many minutes, 0 for never. */
    val onRefresh: (Int) -> Unit = {},
    val onSessionScan: (ScanMode) -> Unit = {},
    val onRescue: (Boolean) -> Unit = {},
    val onRebuildPhrases: () -> Unit = {},
)

/**
 * Place 03, "Einstellungen", as the app shows it: made from the app's state.
 *
 * @param onFix a button of the checklist was pressed; the root has the remedies, because the
 * alert of the start screen offers the same ones
 * @param onShelly open the page "Shelly"
 */
@Composable
fun EinstellungenPlace(state: ScreenState, onFix: (String) -> Unit, onShelly: () -> Unit) {
    val app = LaraApp.instance
    val view = state.einstellungen
    val actions = remember(state, onFix, onShelly) {
        EinstellungenActions(
            onChooseAid = { onFix(SetupIds.HEARING_AID) },
            onTap = app.tapStore::setProgram,
            onShelly = onShelly,
            onWakes = app.shellyStore::setWakes,
            onFix = onFix,
            // each change is stored, journaled and applied by the running listener at once
            onIdleScan = { app.shellyStore.setScan(app.shellyStore.scan.value.copy(idle = it)) },
            onRefresh = { app.shellyStore.setScan(app.shellyStore.scan.value.copy(refreshMinutes = it)) },
            onSessionScan = { app.shellyStore.setScan(app.shellyStore.scan.value.copy(session = it)) },
            onRescue = { app.shellyStore.setScan(app.shellyStore.scan.value.copy(rescue = it)) },
            onRebuildPhrases = { app.prompts.rebuild("screen") },
        )
    }
    EinstellungenContent(view, EinstellungenSettings(state.tap, state.wakes, state.scan), state.phrases, BuildInfo.label, actions)
}

/**
 * Place 03: what the app is connected to and what it needs from Android.
 *
 * - **Hörgerät**: the one device all sound goes to (a tap on the row opens the choice), and
 *   what a tap on the hearing aid starts.
 * - **Shelly**: the remote (a tap on the row opens its page: search, enrol, forget),
 *   whether a press wakes a session, and how the phone listens for it while no session is
 *   open: the scan mode and how often the scan is registered anew. Under the two choices
 *   stands what the pair chosen right now does to a single press with the screen dark and
 *   what it costs ([IdleScanEffect]); the two only work together, so no choice can say it
 *   alone.
 * - **Einrichtung**: all eight rows of the setup checklist, each with its remedy if the
 *   screen has one.
 * - **Stimme**: the button that makes the spoken phrases of the sessions anew. How many of
 *   them are made stands in the checklist's row "Stimme", directly above, and only there.
 * - **Für Messungen**: the scan settings only a measurement varies, with the listener's status
 *   beside them, because they change it. Each change is stored, journaled and applied by the
 *   running listener at once. "Passive Scan-Art" is not here: it stands under the scan
 *   button of the live test under Debug, because switching it restarts that scan.
 * - **Über**: the app's name and its build.
 *
 * @param phrases how many of the spoken phrases are made
 * @param build which build this is ("Build 24 · 0.1.0-dev · 9ff1cad")
 */
@Composable
fun EinstellungenContent(
    view: EinstellungenView,
    settings: EinstellungenSettings,
    phrases: StartFacts.Phrases,
    build: String,
    actions: EinstellungenActions,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val body = MaterialTheme.typography.bodyMedium
    BracketFrame(PageFrame, eyebrow = Place.EINSTELLUNGEN.eyebrow, heading = Place.EINSTELLUNGEN.label) {
        Hairline()
        Group("Hörgerät", rule = false) {
            TitleRow(
                view.aid.title,
                detail = view.aid.detail,
                onClick = actions.onChooseAid,
                onClickLabel = "Hörgerät wählen",
                trailing = { view.aid.chip?.let { StatusChip(it, tone = view.aid.level.tone()) } },
            )
            Spacer(Modifier.height(4.dp))
            ChoiceRow(
                "Hörgeräte-Tap startet",
                TapProgram.entries.map(::tapWord),
                TapProgram.entries.indexOf(settings.tap),
                { actions.onTap(TapProgram.entries[it]) },
                detail = "Die Shelly-Sitzung sagt jeden Tastendruck an; ohne angelernten Shelly läuft der Echo-Test. Die Zählsitzung zählt für Messreihen.",
            )
        }

        Group("Shelly") {
            TitleRow(
                view.remote.title,
                detail = view.remote.detail,
                onClick = actions.onShelly,
                onClickLabel = "Shelly suchen, anlernen, vergessen",
                trailing = { view.remote.chip?.let { StatusChip(it, tone = view.remote.level.tone()) } },
            )
            ToggleRow(
                "Shelly weckt auf",
                settings.wakes,
                actions.onWakes,
                detail = "Ein Druck öffnet eine Shelly-Sitzung. Aus: Drücke außerhalb einer Sitzung werden nur protokolliert und gezählt.",
            )
            Spacer(Modifier.height(8.dp))
            ChoiceRow(
                "Scan ohne Sitzung",
                ScanMode.entries.map(ScreenWords::scanMode),
                ScanMode.entries.indexOf(settings.scan.idle),
                { actions.onIdleScan(ScanMode.entries[it]) },
                detail = "Wie viel das Telefon bei dunklem Bildschirm auf den Shelly lauscht: spar 5 % der Zeit, mittel 25 %, " +
                    "schnell durchgehend. Ein Druck funkt etwa eine Sekunde; mittel reicht rechnerisch für jeden, " +
                    "spar verpasst die meisten. Mehr Lauschen kostet mehr Akku.",
            )
            Spacer(Modifier.height(8.dp))
            ChoiceRow(
                "Scan erneuern",
                IdleScanEffect.REFRESH_CHOICES.map(IdleScanEffect::refreshWord),
                IdleScanEffect.REFRESH_CHOICES.indexOf(settings.scan.refreshMinutes),
                { actions.onRefresh(IdleScanEffect.REFRESH_CHOICES[it]) },
                detail = "Android stuft einen Scan nach ${IdleScanEffect.TIMEOUT_MINUTES} Minuten auf die Sparstufe herunter. " +
                    "Erneuern meldet ihn vorher neu an; ohne das helfen mittel und schnell nur kurz. Jedes Erneuern weckt das " +
                    "Telefon für einen Moment. Liegt es lange still, lässt Android das nur alle 9 Minuten zu.",
            )
            Spacer(Modifier.height(10.dp))
            val effect = IdleScanEffect.of(settings.scan.idle, settings.scan.refreshMinutes)
            Text("So wirkt die Auswahl bei dunklem Bildschirm", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            KeyValueRow("Lauscht", effect.listening, stacked = true)
            KeyValueRow("Ein einzelner Druck", effect.press, stacked = true, tone = if (effect.reliable) Tone.Ok else Tone.Attention)
            KeyValueRow("Akku", effect.battery, stacked = true)
            Spacer(Modifier.height(6.dp))
            Text(
                "Die Zeiten stammen aus Androids Quelltext. Beim Akku sind es Verhältnisse; in Prozent ist noch nichts gemessen.",
                color = muted,
                style = body,
            )
        }

        Group("Einrichtung", note = view.summary, noteTone = view.summaryLevel.tone()) {
            view.setup.forEach { row ->
                TitleRow(
                    row.label,
                    detail = row.detail,
                    dot = row.level.tone(),
                    trailing = row.action?.let { action -> { LaraButton(action.label, { actions.onFix(row.id) }, size = ButtonSize.Small) } },
                )
            }
        }

        Group(Checklist.PHRASES) {
            val warming = phrases.state == StartFacts.Phrases.State.WARMING
            if (warming && phrases.total > 0) {
                ThinBar(phrases.ready.toFloat() / phrases.total)
                Spacer(Modifier.height(12.dp))
            }
            LaraButton("Ansagen neu erzeugen", actions.onRebuildPhrases, Modifier.fillMaxWidth(), enabled = !warming, size = ButtonSize.Compact)
            Spacer(Modifier.height(10.dp))
            Text(
                "Erzeugt die Sätze neu, die Lara in einer Sitzung sagt („Taste 1 kurz“, „Beende“). Nötig nach einem Wechsel der Stimme " +
                    "in den Android-Einstellungen. Bis sie fertig sind, spielt die App Töne.",
                color = muted,
                style = body,
            )
        }

        Group("Für Messungen") {
            val modes = ScanMode.entries.map(ScreenWords::scanMode)
            ChoiceRow(
                "Scan in der Sitzung",
                modes,
                ScanMode.entries.indexOf(settings.scan.session),
                { actions.onSessionScan(ScanMode.entries[it]) },
                detail = "Gilt, solange eine Sitzung offen ist, und 15 Sekunden danach. Sitzungen sind kurz; am Akku ändert die Wahl wenig.",
            )
            ToggleRow(
                "Rettungs-Scan",
                settings.scan.rescue,
                actions.onRescue,
                detail = "Ein zweiter Scan, der die App auch nach ihrem Ende wieder startet.",
            )
            KeyValueRow(view.listener.label, view.listener.detail, stacked = true, tone = view.listener.level.tone())
            Spacer(Modifier.height(6.dp))
            Text("„Passive Scan-Art“ steht beim Live-Test unter Debug: Der Schalter startet dessen Scan neu.", color = muted, style = body)
        }

        Group("Über") {
            KeyValueRow("App", APP_NAME)
            KeyValueRow("Version", build)
        }
    }
}

/** The names of the three things a tap on the hearing aid can start. */
private fun tapWord(program: TapProgram): String = when (program) {
    TapProgram.REMOTE -> "Shelly-Sitzung"
    TapProgram.ECHO -> "Echo-Test"
    TapProgram.COUNT -> "Zählsitzung"
}
