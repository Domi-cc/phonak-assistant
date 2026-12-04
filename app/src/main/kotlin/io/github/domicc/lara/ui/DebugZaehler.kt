package io.github.domicc.lara.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.core.screen.ZaehlerView
import io.github.domicc.lara.ui.kit.ButtonSize
import io.github.domicc.lara.ui.kit.FigureWithLabel
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.KeyValueRow
import io.github.domicc.lara.ui.kit.LaraButton

/**
 * The tab "Zähler": today's numbers, counted from the journal of today (see
 * [io.github.domicc.lara.journal.DayCounters]) and from nothing else, so they are what
 * anybody gets who counts the same lines in a shared file. Simulated presses are not in them.
 *
 * The channel rows are the numbers for the owner's question whether the app gets in the way
 * of the hearing aid: how often and how long a sound channel to it was really open.
 *
 * On top, "Hörgerät jetzt": the two channels at this moment, and the one button of the tab.
 * The owner said on 4 December 2026 that an announcement sometimes seems never to be over and
 * he then hears nothing. "Ich höre gerade nichts" writes down what the phone knows in that
 * moment (`aid_report`) and says it in a sentence: which channel the phone still holds open,
 * or that it holds none.
 *
 * @param onReport the button was pressed
 * @param answer what the app answered to the last press, with its time; null before the first
 */
@Composable
fun DebugZaehlerContent(
    view: ZaehlerView,
    onTab: (DebugTab) -> Unit,
    liveScan: Boolean = false,
    onReport: () -> Unit = {},
    answer: String? = null,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val body = MaterialTheme.typography.bodyMedium
    DebugFrame(DebugTab.ZAEHLER, onTab, liveScan) {
        Group("Hörgerät jetzt", rule = false) {
            view.now.forEach { KeyValueRow(it.label, it.value, stacked = true, tone = it.level.tone()) }
            Spacer(Modifier.height(8.dp))
            LaraButton("Ich höre gerade nichts", onReport, Modifier.fillMaxWidth(), size = ButtonSize.Compact)
            if (answer != null) {
                Spacer(Modifier.height(10.dp))
                Text(answer, color = MaterialTheme.colorScheme.onSurface, style = body)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Solange das Telefon einen Ton-Kanal offen hält, bleibt das Hörgerät in seinem Streaming-Programm. " +
                    "Der Knopf hält fest, was das Telefon in diesem Moment weiß, und schreibt es ins Protokoll. " +
                    "Was das Hörgerät selbst tut, kann das Telefon nicht sehen.",
                color = muted,
                style = body,
            )
        }
        Group("Heute") {
            Figures(view.figures.map { it.figure to it.label }, columns = 2)
        }
        Group("Empfangen") {
            view.received.forEach { KeyValueRow(it.label, it.value, stacked = true) }
            Spacer(Modifier.height(8.dp))
            Text(
                "Aus dem Protokoll von heute gezählt. „Lücken“ sind fehlende Paketnummern des Shelly: meist ein verlorener Druck, " +
                    "manchmal nur seine Bake oder ein Neustart des Shelly. Simulierte Drücke zählen nicht.",
                color = muted,
                style = body,
            )
        }
        Group("Kanäle zum Hörgerät") {
            view.channels.forEach { KeyValueRow(it.label, it.value, stacked = true) }
            Spacer(Modifier.height(8.dp))
            Text(
                "Wie oft und wie lange wirklich ein Ton-Kanal zum Hörgerät offen war, gezählt, sobald er wieder zu ist. " +
                    "„App“: während einer Ansage dieser App. „anderes“: Töne des Telefons und anderer Apps, beim Sprach-Kanal Telefonate.",
                color = muted,
                style = body,
            )
        }
    }
}

/**
 * Numbers at a glance, [columns] to a row, each with what it counts. Under each other when
 * one of them does not fit into its column: a number is never cut off or squeezed.
 *
 * @param figures a number and its label ("41" to "Shelly")
 */
@Composable
internal fun Figures(figures: List<Pair<String, String>>, columns: Int, modifier: Modifier = Modifier) {
    Layout(
        content = { figures.forEach { (figure, label) -> Box { FigureWithLabel(figure, label) } } },
        modifier = modifier,
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = 16.dp.roundToPx()
        val column = (width - gap * (columns - 1)) / columns
        val perRow = if (measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= column }) columns else 1
        val cell = if (perRow == 1) width else column
        val placeables = measurables.map { it.measure(Constraints(maxWidth = cell)) }
        val rows = placeables.chunked(perRow)
        layout(width, rows.sumOf { row -> row.maxOf { it.height } }) {
            var y = 0
            for (row in rows) {
                row.forEachIndexed { index, placeable -> placeable.place(index * (cell + gap), y) }
                y += row.maxOf { it.height }
            }
        }
    }
}
