package io.github.domicc.lara.shots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.domicc.lara.ui.kit.AlertBlock
import io.github.domicc.lara.ui.kit.AnswerLine
import io.github.domicc.lara.ui.kit.BackRow
import io.github.domicc.lara.ui.kit.BottomMenu
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.ButtonPair
import io.github.domicc.lara.ui.kit.ButtonSize
import io.github.domicc.lara.ui.kit.CalmBlock
import io.github.domicc.lara.ui.kit.CheckRow
import io.github.domicc.lara.ui.kit.DialogFrame
import io.github.domicc.lara.ui.kit.EventLine
import io.github.domicc.lara.ui.kit.FigureWithLabel
import io.github.domicc.lara.ui.kit.Ground
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.JournalLevel
import io.github.domicc.lara.ui.kit.JournalLine
import io.github.domicc.lara.ui.kit.KeyValueRow
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.LaraScaffold
import io.github.domicc.lara.ui.kit.LaraTextField
import io.github.domicc.lara.ui.kit.Mark
import io.github.domicc.lara.ui.kit.Marks
import io.github.domicc.lara.ui.kit.MenuItem
import io.github.domicc.lara.ui.kit.MenuMark
import io.github.domicc.lara.ui.kit.RingGauge
import io.github.domicc.lara.ui.kit.SegmentedChoice
import io.github.domicc.lara.ui.kit.SpeechRow
import io.github.domicc.lara.ui.kit.SquareMark
import io.github.domicc.lara.ui.kit.StatusChip
import io.github.domicc.lara.ui.kit.StatusDot
import io.github.domicc.lara.ui.kit.StatusRow
import io.github.domicc.lara.ui.kit.StepSlider
import io.github.domicc.lara.ui.kit.ThinBar
import io.github.domicc.lara.ui.kit.TitleRow
import io.github.domicc.lara.ui.kit.ToggleRow
import io.github.domicc.lara.ui.kit.Tone
import io.github.domicc.lara.ui.kit.TopBar
import io.github.domicc.lara.ui.theme.LaraGrid
import io.github.domicc.lara.ui.theme.LaraTheme
import io.github.domicc.lara.ui.theme.LaraType
import org.junit.Test

/**
 * The gallery of the kit (`io.github.domicc.lara.ui.kit`): every component in its states, on
 * every screen of [Screens]. Nothing here is a screen of the app; the pages only put the
 * parts next to each other so that they can be looked at, next to the dashboard they follow.
 *
 * All content is invented.
 */
class KitShots : ShotTest() {

    /** What frames a screen: top bar, way back, bracket frame, menu. */
    @Test
    fun chrome() = shot("kit-chrome", pageHeightDp = 1620) {
        Page(margin = 0.dp) {
            TopBar("Bereit", Tone.Ok, windowInsets = None)
            TopBar("Sitzung", Tone.Ok, live = true, moving = true, windowInsets = None)
            TopBar("Spricht", Tone.Ok, live = true, moving = false, windowInsets = None)
            TopBar("Achtung", Tone.Attention, windowInsets = None)
            TopBar("Stumm", Tone.Fault, subline = "Im Ohr · Messmodus", windowInsets = None)
            BackRow("Einstellungen", onClick = {})
            Column(Modifier.padding(horizontal = LaraGrid.margin)) {
                BracketFrame(eyebrow = "01 / Jetzt", heading = "Lara hört zu", hero = true, stop = Tone.Ok) {
                    Body("Der große Satz der Startseite, mit dem Punkt in der Farbe des Zustands.")
                }
                Spacer(Modifier.height(24.dp))
                BracketFrame(eyebrow = "02 / Ins Hörgerät", heading = "Ansagen", note = "3 Gruppen · 2 Kalender") {
                    Hairline()
                    Spacer(Modifier.height(16.dp))
                    Body("Ein Abschnitt mit Nummer, Titel und einer Notiz rechts. Darunter die Linie, die zur ersten Gruppe gehört.")
                }
                Spacer(Modifier.height(24.dp))
                BracketFrame(eyebrow = "03 / Geräte und Einrichtung", heading = "Einstellungen", note = "Build 18") {
                    Body("Eine lange Nummernzeile neben einer kurzen Notiz.")
                }
                Spacer(Modifier.height(24.dp))
                BracketFrame(eyebrow = "04 / Messen und Prüfen", heading = "Debug", subline = "Build 18 · 0.1.0-dev · 9ff1cad") {
                    Body("Unter dem Titel eine leise Zeile: der Stand der App.")
                }
                Spacer(Modifier.height(24.dp))
                BracketFrame {
                    Body("Ein Abschnitt ohne Kopf: nur die vier Klammern.")
                }
            }
            Spacer(Modifier.height(24.dp))
            BottomMenu(menu(), selected = 0, onSelect = {}, windowInsets = None)
            BottomMenu(menu(third = Tone.Fault), selected = 1, onSelect = {}, windowInsets = None)
            BottomMenu(menu(third = Tone.Attention), selected = 2, onSelect = {}, windowInsets = None)
            BottomMenu(menu(first = Tone.Attention), selected = 3, onSelect = {}, windowInsets = None)
        }
    }

    /** Everything that is read and not touched. */
    @Test
    fun rows() = shot("kit-rows", pageHeightDp = 2500) {
        Page {
            BracketFrame(eyebrow = "Bausteine", heading = "Zeilen") {
                Hairline()
                Group("Zustand", note = "2 offen", noteTone = Tone.Attention, rule = false) {
                    StatusRow(Tone.Ok, "Hörgerät", "verbunden", name = "R-Phonak Hörgerät")
                    StatusRow(Tone.Ok, "Shelly", "Druck vor 21 min", name = "…3A:7F")
                    StatusRow(Tone.Ok, "Lausch-Dienst", "läuft · Scan spar")
                    StatusRow(Tone.Attention, "Hörgerät", "nicht verbunden", name = "R-Phonak Hörgerät")
                    StatusRow(Tone.Attention, "Ansagen", "werden erzeugt: 9 von 14")
                    StatusRow(Tone.Fault, "Lausch-Dienst", "läuft nicht")
                    StatusRow(Tone.Off, "Shelly", "nicht angelernt")
                    StatusRow(Tone.Ok, "Freisprech-Gerät", "verbunden", name = "Ein sehr langer Gerätename aus dem Autoradio")
                }
                Group("Werte") {
                    KeyValueRow("Gespeichert", "123")
                    KeyValueRow("Datenbank", "25,4 MB")
                    KeyValueRow("Lautstärke der Ansagen beim letzten Start der App", "Stufe 18")
                    KeyValueRow("Lausch-Dienst", "läuft nicht", tone = Tone.Fault)
                    KeyValueRow("Shelly-Ereignisse", "41 empfangen (davon 5 bei laufendem Live-Test) · 2 Lücken", stacked = true)
                }
                Group("Titelzeilen") {
                    TitleRow(
                        "R-Phonak Hörgerät",
                        detail = "Nur dorthin gehen Töne, Ansagen und Sitzungen.",
                        onClick = {},
                        trailing = { StatusChip("Verbunden") },
                    )
                    TitleRow("Shelly …3A:7F", detail = "letzter Druck vor 21 min", onClick = {})
                    TitleRow("Berechtigungen", detail = "Mikrofon, Geräte in der Nähe, Mitteilungen", dot = Tone.Ok)
                    TitleRow(
                        "Hörgeräte-Sprachtaste",
                        detail = "öffnet nicht mehr Lara",
                        dot = Tone.Fault,
                        trailing = { LaraButton("Beheben", onClick = {}, size = ButtonSize.Small) },
                    )
                    TitleRow("Freisprechanlage Auto", trailing = { LaraButton("Anlernen", onClick = {}, size = ButtonSize.Small) })
                }
                Group("Sprechzeilen") {
                    SpeechRow("15:00", "15 Uhr")
                    SpeechRow("14:20", "In 10 Minuten: Zahnarzt", note = "Beginn 14:30")
                    SpeechRow("16:50", "In 10 Minuten: Jahreshauptversammlung des Kleingartenvereins", note = "Beginn 17:00")
                }
                Group("Zahlen") {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        FigureWithLabel("41", "Shelly")
                        FigureWithLabel("2", "Lücken")
                        FigureWithLabel(null, "Taps")
                    }
                    FigureWithLabel("118", "Tastendrücke in 7 Tagen")
                }
                Group("Zuletzt") {
                    EventLine("14:00:02", "Ansage · „14 Uhr“")
                    EventLine("13:41:20", "Sitzung · 3 Tasten · „Beende“")
                    EventLine("13:20:01", "Erinnerung an einen Termin · übersprungen · Hörgerät nicht verbunden")
                }
                Group("Chips") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip("Verbunden")
                        StatusChip("Nicht verbunden", tone = Tone.Attention)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip("Fehlt", tone = Tone.Fault)
                        StatusChip("Aus", tone = Tone.Off)
                        StatusChip("Angelernt")
                    }
                }
                Group("Antwortzeile") {
                    AnswerLine("Gesprochen", time = "10:05:40")
                    AnswerLine("Übersprungen: Sitzung läuft", time = "10:05:52", tone = Tone.Attention)
                    AnswerLine("Fehlgeschlagen: Die Sprachausgabe des Telefons antwortet nicht", time = "10:06:10", tone = Tone.Fault)
                    AnswerLine("Noch nichts gespielt", tone = Tone.Off)
                }
                Group("Protokoll", note = "neueste oben") {
                    JournalLine("14:02:11.482", "marker", fields = "text=surroundings_normal origin=screen", level = JournalLevel.Marker)
                    JournalLine("14:02:04.120", "announce_end", fields = "reason=screen_silence result=ok")
                    JournalLine("14:01:40.007", "calendar_test_skipped", fields = "why=session_busy", level = JournalLevel.Warning)
                    JournalLine("14:00:05.731", "announce_end", fields = "reason=hourly result=output_lost", level = JournalLevel.Error)
                    JournalLine("14:00:02.048", "announce_start", fields = "reason=hourly ·dunkel ·gesperrt ·Doze")
                    JournalLine("13:41:09.905", "shelly_press", fields = "button=1 kind=short ·dunkel")
                }
                Group("Marken") {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Mark(Marks.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Mark(Marks.ChevronRight, contentDescription = null, tint = LaraTheme.tokens.bracket)
                        Mark(Marks.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Mark(Marks.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        StatusDot(Tone.Ok)
                        StatusDot(Tone.Attention)
                        StatusDot(Tone.Fault)
                        StatusDot(Tone.Off)
                        SquareMark(MaterialTheme.colorScheme.primary)
                        SquareMark(LaraTheme.tokens.amber)
                        SquareMark(MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    /** Everything a finger uses. */
    @Test
    fun controls() = shot("kit-controls", pageHeightDp = 2760) {
        Page {
            BracketFrame(eyebrow = "Bausteine", heading = "Bedienen") {
                Hairline()
                Group("Lautstärke der Ansagen", rule = false) {
                    StepSlider(step = 18, last = 25, onStep = {})
                    AnswerLine("Probe gespielt", time = "10:04:12")
                    Spacer(Modifier.height(12.dp))
                    StepSlider(step = 0, last = 25, onStep = {})
                    Spacer(Modifier.height(12.dp))
                    StepSlider(step = 15, last = 15, onStep = {}, enabled = false)
                }
                Group("Knöpfe") {
                    LaraButton("Erinnerung testen", onClick = {}, modifier = Modifier.fillMaxWidth(), filled = true)
                    Spacer(Modifier.height(12.dp))
                    LaraButton("Nächsten Termin jetzt ansagen", onClick = {}, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    LaraButton("Ansage jetzt", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
                    Spacer(Modifier.height(12.dp))
                    Spacer(Modifier.height(8.dp))
                    AnswerLine("Übersprungen: Hörgerät nicht verbunden", time = "10:05:52", tone = Tone.Attention)
                }
                Group("Knöpfe zu zweit") {
                    ButtonPair {
                        LaraButton("Echo-Test jetzt", onClick = {}, size = ButtonSize.Compact)
                        LaraButton("Zählsitzung starten", onClick = {}, size = ButtonSize.Compact)
                    }
                    Spacer(Modifier.height(12.dp))
                    ButtonPair {
                        LaraButton("Stille-Test (5 s)", onClick = {}, size = ButtonSize.Compact)
                        LaraButton("Klingt wieder normal", onClick = {}, filled = true, size = ButtonSize.Compact)
                    }
                    Spacer(Modifier.height(12.dp))
                    ButtonPair {
                        LaraButton("Heute teilen", onClick = {}, size = ButtonSize.Compact)
                        LaraButton("Alle teilen", onClick = {}, size = ButtonSize.Compact, enabled = false)
                    }
                }
                Group("Textfeld") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LaraTextField(rememberTextFieldState(), modifier = Modifier.weight(1f), placeholder = "Marker fürs Protokoll")
                        Spacer(Modifier.width(12.dp))
                        LaraButton("Schreiben", onClick = {}, size = ButtonSize.Compact)
                    }
                    Spacer(Modifier.height(12.dp))
                    LaraTextField(rememberTextFieldState("ab jetzt zwei Stunden Ruhe"), modifier = Modifier.fillMaxWidth())
                }
                Group("Schalter") {
                    ToggleRow("Stundenansage", checked = true, onChange = {}, detail = "die Uhrzeit ins Hörgerät")
                    ToggleRow(
                        "Shelly weckt auf",
                        checked = false,
                        onChange = {},
                        detail = "ein Druck öffnet eine Shelly-Sitzung · aus = stiller Modus: Drücke außerhalb einer Sitzung werden nur protokolliert und gezählt",
                    )
                    ToggleRow("Termine ansagen", checked = true, onChange = {}, detail = "Kalender-Berechtigung fehlt", enabled = false)
                }
                Group("Auswahl") {
                    SegmentedChoice(listOf("Shelly-Sitzung", "Echo-Test", "Zählsitzung"), selected = 0, onSelect = {})
                    Spacer(Modifier.height(8.dp))
                    SegmentedChoice(listOf("Starten", "Zähler", "Live-Test", "Protokoll"), selected = 1, onSelect = {}, tabs = true)
                    Spacer(Modifier.height(8.dp))
                    SegmentedChoice(listOf("spar", "mittel", "schnell"), selected = 2, onSelect = {})
                    Spacer(Modifier.height(8.dp))
                    SegmentedChoice(
                        listOf("Nur Shelly-Sitzung", "Echo-Test ohne Shelly", "Zählsitzung für Reihen", "Nichts starten"),
                        selected = 3,
                        onSelect = {},
                    )
                    Spacer(Modifier.height(8.dp))
                    SegmentedChoice(
                        listOf("Shelly-Sitzung mit Ansage jeder Taste", "Echo-Test über das Mikrofon des Hörgeräts", "Zählsitzung"),
                        selected = 1,
                        onSelect = {},
                    )
                }
                Group("Kalender", note = "2 von 3") {
                    CheckRow("Privat", checked = true, onChange = {}, detail = "Konto auf dem Telefon")
                    CheckRow("Familie", checked = true, onChange = {}, detail = "geteilt")
                    CheckRow("Feiertage in Deutschland", checked = false, onChange = {})
                }
                Group("Ring und Balken") {
                    // one size for both figures, chosen for the longer one
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        RingGauge(9f / 14f, "9", "von 14", figureSize = 28.dp)
                        RingGauge(1f, "100 %", "Ansagen bereit", figureSize = 28.dp)
                    }
                    Spacer(Modifier.height(16.dp))
                    KeyValueRow("Ansagen werden erzeugt", "9 von 14")
                    ThinBar(9f / 14f)
                    Spacer(Modifier.height(12.dp))
                    ThinBar(0.02f)
                }
            }
        }
    }

    /** The blocks that take a stretch of a screen for themselves. */
    @Test
    fun blocks() = shot("kit-blocks", pageHeightDp = 2000) {
        Page(margin = 0.dp) {
            Box(Modifier.padding(horizontal = 8.dp)) {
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
                    hint = "Schließt sich von selbst",
                )
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.padding(horizontal = 8.dp)) {
                AlertBlock(
                    heading = "Lara hört nicht zu",
                    lead = "Der Lausch-Dienst läuft nicht.",
                    topStart = "03 / Einrichtung",
                    topEnd = "1 offen",
                    action = "Beheben",
                )
            }
            Spacer(Modifier.height(24.dp))
            Column(Modifier.padding(horizontal = LaraGrid.margin)) {
                CalmBlock(
                    title = "Hörgerät nicht verbunden",
                    text = "Ansagen und Sitzungen fallen aus, bis es wieder da ist. Liegt es im Ladegerät, ist das in Ordnung.",
                    kicker = "R-Phonak Hörgerät",
                )
                Spacer(Modifier.height(16.dp))
                CalmBlock(
                    title = "Hörgerät nicht verbunden",
                    text = "Die Probe wurde nicht gespielt. Liegt es im Ladegerät, ist das in Ordnung.",
                    action = "Anderes Hörgerät wählen",
                )
                Spacer(Modifier.height(24.dp))
                // as it stands in a dialog window: on a darkened screen
                Box(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 8.dp, vertical = 24.dp)) {
                    DialogFrame(
                        "Welches Gerät ist das Hörgerät?",
                        text = "Nur an dieses Gerät gehen Töne, Ansagen und Sitzungen. Angezeigt werden die gerade verbundenen Freisprech-Geräte.",
                    ) {
                        Hairline()
                        TitleRow("R-Phonak Hörgerät", onClick = {}, trailing = { StatusChip("Gewählt") })
                        Hairline()
                        TitleRow("Freisprechanlage Auto", onClick = {})
                        Hairline()
                        Spacer(Modifier.height(20.dp))
                        LaraButton("Abbrechen", onClick = {}, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }

    /**
     * A page in the scaffold, at the real height of each screen: top bar, a page that is longer
     * than the screen and fades out above the menu, the menu. The page is put together from
     * kit parts the way the design has "Einstellungen"; it is not that screen.
     */
    @Test
    fun page() = shot("kit-page") {
        LaraTheme {
            LaraScaffold(
                topBar = { TopBar("Achtung", Tone.Attention) },
                menu = { BottomMenu(menu(third = Tone.Fault), selected = 2, onSelect = {}) },
            ) {
                BracketFrame(
                    Modifier.padding(start = LaraGrid.margin, top = 16.dp, end = LaraGrid.margin),
                    eyebrow = "03 / Geräte und Einrichtung",
                    heading = "Einstellungen",
                ) {
                    Hairline()
                    Group("Hörgerät", rule = false) {
                        TitleRow(
                            "R-Phonak Hörgerät",
                            detail = "Nur dorthin gehen Töne, Ansagen und Sitzungen.",
                            onClick = {},
                            trailing = { StatusChip("Nicht verbunden", tone = Tone.Attention) },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Hörgeräte-Tap startet", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        SegmentedChoice(listOf("Shelly-Sitzung", "Echo-Test", "Zählsitzung"), selected = 0, onSelect = {})
                    }
                    Group("Shelly") {
                        TitleRow("Shelly …3A:7F", detail = "letzter Druck vor 21 min", onClick = {}, trailing = { StatusChip("Angelernt") })
                        ToggleRow("Shelly weckt auf", checked = true, onChange = {}, detail = "ein Druck öffnet eine Shelly-Sitzung")
                    }
                    Group("Einrichtung", note = "1 offen", noteTone = Tone.Fault) {
                        TitleRow("Berechtigungen", detail = "Mikrofon, Geräte in der Nähe, Mitteilungen", dot = Tone.Ok)
                        TitleRow("Assistentenrolle", detail = "Lara · Dienst gebunden", dot = Tone.Ok)
                        TitleRow(
                            "Hörgeräte-Sprachtaste",
                            detail = "öffnet nicht mehr Lara",
                            dot = Tone.Fault,
                            trailing = { LaraButton("Beheben", onClick = {}, size = ButtonSize.Small) },
                        )
                        TitleRow("Akku-Ausnahme", detail = "Android darf die App nicht schlafen legen", dot = Tone.Ok)
                    }
                    Group("Für Messungen") {
                        KeyValueRow("Scan ohne Sitzung", "spar")
                        KeyValueRow("Scan in der Sitzung", "schnell")
                        KeyValueRow("Lausch-Dienst", "läuft · Scan spar")
                    }
                }
            }
        }
    }

    /**
     * The check of the typeface: the monospace face has to be Droid Sans Mono, the one the
     * dashboard is set in. Its "1" has a flag and no foot, its "0" is plain (no slash, no
     * dot), its "l" has a small flag at the top left and a flat foot, its "g" has two storeys.
     */
    @Test
    fun monoSample() = shot("mono-sample", screens = Screens.reference) {
        Page {
            Text("1 0 l g", color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace, fontSize = 96.sp, lineHeight = 120.sp)
            Text("1 0 l g", color = MaterialTheme.colorScheme.onSurface, style = LaraType.monoDisplay)
            Text("1 0 l g · 14:20 · Stufe 18 von 25", color = MaterialTheme.colorScheme.onSurface, style = LaraType.monoValue)
            Text("1 0 l g · 14:02:11.482 announce_end", color = MaterialTheme.colorScheme.onSurfaceVariant, style = LaraType.monoBody)
            Spacer(Modifier.height(24.dp))
            Text("1 0 l g", color = MaterialTheme.colorScheme.onSurface, fontSize = 96.sp, lineHeight = 120.sp)
            Text("Die Textschrift zum Vergleich: 1 0 l g", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** No room for system bars: for a part that would otherwise keep clear of them in the middle of a page. */
internal val None = WindowInsets(0, 0, 0, 0)

/** A gallery page: the app's ground, clear of the status bar, the grid's margin at both sides. */
@Composable
internal fun Page(margin: androidx.compose.ui.unit.Dp = LaraGrid.margin, content: @Composable ColumnScope.() -> Unit) {
    LaraTheme {
        Ground(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = margin, vertical = 16.dp), content = content)
        }
    }
}

@Composable
internal fun Body(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
}

/** The four places of the app, with a mark on one of them at the most. */
internal fun menu(first: Tone? = null, third: Tone? = null) = listOf(
    MenuItem("01", "Lara", mark = first?.let { MenuMark(it, "Achtung") }),
    MenuItem("02", "Ansagen"),
    MenuItem("03", "Einstellungen", mark = third?.let { MenuMark(it, "Achtung") }),
    MenuItem("04", "Debug"),
)
