package io.github.domicc.lara.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.BuildInfo
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.Recent
import io.github.domicc.lara.core.screen.StageView
import io.github.domicc.lara.core.screen.StartView
import io.github.domicc.lara.ui.kit.AlertBlock
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.EventLine
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.Rule
import io.github.domicc.lara.ui.kit.Stage
import io.github.domicc.lara.ui.kit.StageState
import io.github.domicc.lara.ui.kit.StatusRow
import io.github.domicc.lara.ui.kit.motionEnabled
import io.github.domicc.lara.ui.kit.takesSpare
import io.github.domicc.lara.ui.kit.toBracketLine
import io.github.domicc.lara.ui.theme.LaraGrid
import io.github.domicc.lara.ui.theme.LaraType

/** The start screen, place 01, as the app shows it: made from the app's state. */
@Composable
fun StartPlace(state: ScreenState, onPlace: (Place) -> Unit, onRemedy: (StartView.Remedy) -> Unit) {
    StartContent(state.start, BuildInfo.label, onPlace, onRemedy)
}

/**
 * The start screen: what Lara is doing in one large sentence, on the stage the next sentence
 * she will say into the hearing aid, then how things stand ("Zustand", five rows) and what
 * happened last ("Zuletzt"), in plain German. To be read, not operated: only a row that has
 * something to put right leads to the place where that is done.
 *
 * While a real fault is up, the red block stands where sentence and stage would, with the
 * remedy as its button; the rows stay below it.
 *
 * What is shown and how it is worded is decided in `core` ([io.github.domicc.lara.core.screen.StartScreen]).
 * This draws it.
 *
 * @param build which build this is ("Build 24 · 0.1.0-dev · 9ff1cad"): the owner names it when
 * he reports a test, so it stands at the top of the first screen he sees
 * @param onPlace a row was tapped that leads to a place
 * @param onRemedy a button of the alert was pressed
 * @param moving whether the stage's rings may move
 */
@Composable
fun StartContent(
    view: StartView,
    build: String,
    onPlace: (Place) -> Unit,
    onRemedy: (StartView.Remedy) -> Unit,
    moving: Boolean = motionEnabled(),
) {
    val alert = view.alert
    val stage = view.stage
    if (alert != null || stage == null) {
        if (alert != null) {
            Box(Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp)) {
                AlertBlock(
                    heading = alert.heading,
                    lead = alert.lead,
                    body = alert.body,
                    kicker = alert.kicker,
                    topStart = Place.LARA.eyebrow,
                    topEnd = alert.fact,
                    bottomStart = alert.footStart,
                    bottomEnd = alert.footEnd,
                    action = alert.action.label,
                    onAction = { onRemedy(alert.action.remedy) },
                    secondAction = alert.second?.label,
                    onSecondAction = { alert.second?.let { onRemedy(it.remedy) } },
                )
            }
        }
        // the block has the place's eyebrow; this frame is named for what it holds
        BracketFrame(Modifier.padding(start = LaraGrid.margin, top = 16.dp, end = LaraGrid.margin), eyebrow = "Zustand", note = build) {
            Rows(view.rows, onPlace)
            Group("Zuletzt", above = 16.dp) { RecentLines(view) }
        }
        return
    }
    BracketFrame(
        Modifier.takesSpare().padding(start = LaraGrid.margin, top = 16.dp, end = LaraGrid.margin),
        eyebrow = Place.LARA.eyebrow,
        note = build,
        heading = view.hero,
        hero = true,
        stop = view.heroLevel.tone(),
    ) {
        // the stage is laid out anew for every new state object: one object per state shown
        val state = remember(stage) { stage.toStageState() }
        Stage(state, Modifier.takesSpare(upToWidth = 1f).toBracketLine(), moving = moving)
        Hairline(rule = Rule.Bright)
        Group("Zustand", rule = false) { Rows(view.rows, onPlace) }
        Group("Zuletzt", above = 16.dp) { RecentLines(view) }
    }
}

/**
 * The five rows of "Zustand". When one of them leads somewhere, all five are as high as a row
 * that takes a touch, and their values still end under each other: one rhythm, one edge.
 */
@Composable
private fun Rows(rows: List<StartView.Row>, onPlace: (Place) -> Unit) {
    val anyLeads = rows.any { it.leadsTo != null }
    rows.forEach { row ->
        val to = row.leadsTo
        StatusRow(
            row.level.tone(),
            row.label,
            row.state,
            modifier = if (anyLeads) Modifier.heightIn(min = LaraGrid.touch) else Modifier,
            name = row.name,
            onClick = to?.let { { onPlace(it) } },
            onClickLabel = to?.let { it.label + " öffnen" },
            chevronRoom = anyLeads,
        )
    }
}

@Composable
private fun RecentLines(view: StartView) {
    if (view.recent.isEmpty()) {
        Text(Recent.NOTHING, color = MaterialTheme.colorScheme.onSurfaceVariant, style = LaraType.monoBody)
    }
    view.recent.forEach { EventLine(it.time, it.text) }
}

/** The model's stage as the kit's. The kit sets capitals and quotation marks. */
private fun StageView.toStageState(): StageState = when (this) {
    is StageView.Next -> StageState.Next(sentence, time, caption, detail, source, note)
    is StageView.Session -> StageState.Session(clock, said, waiting, caption, detail, source, note)
    is StageView.Empty -> StageState.Empty(text, level.tone(), caption, detail, source, note)
    is StageView.Calm -> StageState.Calm(sentence, line, time, caption, detail, source, note)
}
