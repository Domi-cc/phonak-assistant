package io.github.domicc.lara.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.announce.HourlyAnnouncement
import io.github.domicc.lara.core.announce.AnnounceChannel
import io.github.domicc.lara.core.announce.AnnounceSettings
import io.github.domicc.lara.core.announce.AnnounceTexts
import io.github.domicc.lara.core.announce.LeadIn
import io.github.domicc.lara.core.input.InputSource
import io.github.domicc.lara.core.screen.AnsagenScreen
import io.github.domicc.lara.core.screen.AnsagenView
import io.github.domicc.lara.core.screen.Answer
import io.github.domicc.lara.core.screen.Answers
import io.github.domicc.lara.core.screen.LoudnessView
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.RemindersView
import io.github.domicc.lara.core.screen.ScreenWords
import io.github.domicc.lara.ui.kit.AnswerLine
import io.github.domicc.lara.ui.kit.BracketFrame
import io.github.domicc.lara.ui.kit.ButtonSize
import io.github.domicc.lara.ui.kit.CalmBlock
import io.github.domicc.lara.ui.kit.CheckRow
import io.github.domicc.lara.ui.kit.ChoiceRow
import io.github.domicc.lara.ui.kit.Group
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.SpeechRow
import io.github.domicc.lara.ui.kit.StatusLine
import io.github.domicc.lara.ui.kit.StepSlider
import io.github.domicc.lara.ui.kit.TitleRow
import io.github.domicc.lara.ui.kit.ToggleRow
import io.github.domicc.lara.ui.kit.Tone
import java.time.ZoneId

/**
 * One calendar of the phone in the list of place 02.
 *
 * Not a data class, like everything that carries the name of a calendar or of an account
 * (an account's name is an e-mail address): nothing may print them by accident.
 *
 * @param checked the calendar is announced
 */
class CalendarLine(val id: Long, val name: String, val account: String, val checked: Boolean)

/**
 * The answer lines of place 02: what became of the last use of the control each stands
 * under. Null where there is nothing to answer.
 *
 * @param sample under the loudness slider
 * @param rehearsal under "Erinnerung testen"
 * @param now under "Ansage jetzt"
 * @param next under "Nächsten Termin jetzt ansagen"
 */
@Immutable
data class AnsagenAnswers(val sample: Answer? = null, val rehearsal: Answer? = null, val now: Answer? = null, val next: Answer? = null)

/** What the owner can do on place 02. Every callback has a default that does nothing, for the pictures. */
class AnsagenActions(
    /** The slider was let go at this step. */
    val onRelease: (Int) -> Unit = {},
    val onOwnLevel: (Boolean) -> Unit = {},
    val onHourly: (Boolean) -> Unit = {},
    val onAnnounceNow: () -> Unit = {},
    val onReminders: (Boolean) -> Unit = {},
    /** The switch "Zusätzlich 1 Minute vorher". */
    val onLastMinute: (Boolean) -> Unit = {},
    /** The switch "Zusätzlich zum Beginn". */
    val onAtBegin: (Boolean) -> Unit = {},
    /** The button of the row "Kalender-Berechtigung fehlt". */
    val onAllowCalendar: () -> Unit = {},
    val onRehearse: () -> Unit = {},
    val onSayNext: () -> Unit = {},
    /** A calendar was ticked (true) or unticked. */
    val onCalendar: (Long, Boolean) -> Unit = { _, _ -> },
    val onLeadIn: (LeadIn) -> Unit = {},
    val onChannel: (AnnounceChannel) -> Unit = {},
)

/**
 * Place 02, "Ansagen", as the app shows it: made from the app's state, and every control
 * wired to the call it has always made.
 *
 * What it owns while it is shown: the request for the permission to read the calendar. The
 * moments of the presses that are answered by a line are the root's ([Presses]).
 */
@Composable
fun AnsagenPlace(state: ScreenState, presses: Presses) {
    val app = LaraApp.instance
    val context = LocalContext.current
    val origin = InputSource.SCREEN.word
    // Whether Android will not show its question any more, so that only its settings can
    // grant. It asks twice at most. Nothing says so beforehand: it shows in the answer to a
    // request, and after the place was left the app has to ask once more to find out.
    var refused by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // After a refusal Android offers to explain the permission for as long as it would
        // still ask. After the last one it does not. A question that was only waved away
        // looks the same as that last refusal; it costs one detour through the settings.
        refused = !granted && (context as? Activity)?.shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR) == false
        app.calendar.requestPlan("permission_answered")
    }

    // journals the state of the volumes each time the place is opened
    LaunchedEffect(Unit) {
        app.volume.onSection()
        state.refresh()
    }

    val view = state.ansagen
    val zone = state.zone
    val journal = state.journal
    val calendars = state.calendar.calendars.map { CalendarLine(it.id, it.name, it.account, state.calendarChoice.selects(it.id, it.visible)) }
    val answers = AnsagenAnswers(
        sample = Answers.slider(presses.sliderSaid, state.report, presses.since(Press.SAMPLE), journal),
        rehearsal = presses.since(Press.REHEARSAL)?.let { Answers.rehearsal(it, journal) },
        now = presses.since(Press.ANNOUNCE_NOW)?.let { Answers.announcement(origin, it, journal) },
        next = presses.since(Press.NEXT_EVENT)?.let { Answers.nextEvent(it, journal) },
    )

    val actions = remember(state, presses, permission) {
        AnsagenActions(
            onRelease = { step ->
                presses.note(Press.SAMPLE)
                val result = app.volume.release(step, origin)
                presses.sliderAnswered(result.line)
                result.sample?.let(app.announcer::sample)
                state.refresh()
            },
            onOwnLevel = { on ->
                presses.sliderAnswered(null)
                app.volume.setOwnLevel(on, origin)
                state.refresh()
            },
            onHourly = { on ->
                HourlyAnnouncement.setEnabled(context, on)
                state.refresh()
            },
            onAnnounceNow = {
                presses.note(Press.ANNOUNCE_NOW)
                app.announcer.announce(HourlyAnnouncement.timeText(System.currentTimeMillis()), origin)
            },
            onReminders = { on ->
                app.calendarStore.setEnabled(on)
                if (on && !app.calendar.hasPermission()) permission.launch(Manifest.permission.READ_CALENDAR)
            },
            onLastMinute = { on -> app.calendarStore.setLastMinute(on) },
            onAtBegin = { on -> app.calendarStore.setAtBegin(on) },
            onAllowCalendar = {
                if (refused) {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                } else {
                    permission.launch(Manifest.permission.READ_CALENDAR)
                }
            },
            onRehearse = {
                presses.note(Press.REHEARSAL)
                app.calendar.rehearse(origin)
            },
            onSayNext = {
                presses.note(Press.NEXT_EVENT)
                app.calendar.announceNext(origin)
            },
            onCalendar = { id, on -> app.calendarStore.setSelected(id, on) },
            onLeadIn = { app.volume.store.setLeadIn(it, origin) },
            onChannel = {
                presses.sliderAnswered(null)
                app.volume.store.setChannel(it, origin)
                state.refresh()
            },
        )
    }
    AnsagenContent(view, state.announce, calendars, answers, refused, zone, actions, lastMinute = state.lastMinuteOn, atBegin = state.atBeginOn)
}

/**
 * Place 02: everything Lara says into the hearing aid by herself, and how loud.
 *
 * - **Lautstärke** is the instrument the owner asked for, and it is whole on the first
 *   screen: the step as a large figure over the slider in the real steps of Android's media
 *   volume, and directly under it "Erinnerung testen". The slider acts when it is let go:
 *   then the step is stored or written and the sample "Lautstärke Stufe N" is played as an
 *   announcement, so that it sounds like one. "Erinnerung testen" plays the reminder exactly
 *   as it sounds ten minutes before the next appointment; it is always there, because it is
 *   how the owner tries out how loud a reminder is. Each of the two has its answer line.
 *   Under them the switch between "as loud as the phone's media" and a step of the app's
 *   own. A line that says what an announcement would be played with stands above the figure
 *   only while something is the matter (amber or red): otherwise the figure says it.
 * - **Zur vollen Stunde**: the hourly announcement, the next one as it will be said, and
 *   "Ansage jetzt", which says the time of this moment.
 * - **Vor Terminen**: the reminders, the next one as it will be said, and "Nächsten Termin
 *   jetzt ansagen" (to hear that the app reads the calendars he means).
 * - **Kalender**: which calendars are announced.
 * - **Zum Ausprobieren**: the two settings an ear test varies, the silence in front of an
 *   announcement and the volume channel.
 *
 * This is the one place besides the start screen's stage where titles of appointments and
 * names of calendars are shown. They are not in the journal.
 *
 * A button never answers by changing its label and never by sound alone: what became of a
 * press stands in the line under it.
 *
 * @param settings for the two choices of the last group
 * @param permissionRefused Android does not ask for the calendar permission any more; only its settings can grant it
 * @param zone the answer lines show their time in it
 */
@Composable
fun AnsagenContent(
    view: AnsagenView,
    settings: AnnounceSettings,
    calendars: List<CalendarLine>,
    answers: AnsagenAnswers,
    permissionRefused: Boolean,
    zone: ZoneId,
    actions: AnsagenActions,
    lastMinute: Boolean = false,
    atBegin: Boolean = true,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val body = MaterialTheme.typography.bodyMedium
    BracketFrame(PageFrame, eyebrow = Place.ANSAGEN.eyebrow, heading = Place.ANSAGEN.label) {
        if (view.calm) {
            CalmBlock(AnsagenScreen.NOT_CONNECTED, AnsagenScreen.NOT_HEARD, kicker = "Hörgerät")
        } else {
            Hairline()
        }

        Group("Lautstärke", note = view.loudness.mode, noteTone = Tone.Off, rule = view.calm) {
            Loudness(view.loudness, answers, zone, actions)
        }

        Group("Zur vollen Stunde") {
            ToggleRow("Stundenansage", view.hourly, actions.onHourly, detail = "Die Uhrzeit ins Hörgerät.")
            view.hour?.let { SpeechRow(it.time, it.sentence) }
            Spacer(Modifier.height(8.dp))
            LaraButton("Ansage jetzt", actions.onAnnounceNow, Modifier.fillMaxWidth(), size = ButtonSize.Compact)
            Answered(answers.now, zone)
        }

        Group("Vor Terminen") {
            val reminders = view.reminders
            ToggleRow("Termine ansagen", view.remindersOn, actions.onReminders, detail = "10 Minuten vorher ins Hörgerät.")
            if (view.remindersOn) {
                ToggleRow("Zusätzlich 1 Minute vorher", lastMinute, actions.onLastMinute, detail = "Eine weitere Ansage kurz vor Beginn.")
                ToggleRow("Zusätzlich zum Beginn", atBegin, actions.onAtBegin, detail = "Noch eine Ansage, wenn der Termin anfängt: „Jetzt: …“.")
            }
            when {
                reminders.next != null -> reminders.next?.let { SpeechRow(it.time, it.sentence, note = it.note) }
                reminders.state == RemindersView.State.NO_PERMISSION -> TitleRow(
                    "Kalender-Berechtigung fehlt",
                    detail = if (permissionRefused) "In den Android-Einstellungen der App unter „Berechtigungen“ den Kalender erlauben."
                    else "Ohne sie kann die App keine Termine lesen und sagt nichts an.",
                    dot = reminders.level.tone(),
                    trailing = {
                        LaraButton(if (permissionRefused) "Android-Einstellungen" else "Erlauben", actions.onAllowCalendar, size = ButtonSize.Small)
                    },
                )
                else -> reminders.line?.let { StatusLine(it, tone = reminders.level.tone()) }
            }
            if (reminders.canSayNext) {
                Spacer(Modifier.height(8.dp))
                LaraButton("Nächsten Termin jetzt ansagen", actions.onSayNext, Modifier.fillMaxWidth(), size = ButtonSize.Compact)
                Answered(answers.next, zone)
            }
        }

        if (view.reminders.listsCalendars && (calendars.isNotEmpty() || view.reminders.state != RemindersView.State.UNREADABLE)) {
            Group("Kalender", note = AnsagenScreen.chosen(calendars.count { it.checked }, calendars.size)) {
                if (calendars.isEmpty()) Text("Auf dem Telefon ist kein Kalender eingerichtet.", color = muted, style = body)
                calendars.forEach { calendar ->
                    CheckRow(
                        calendar.name.ifBlank { "(ohne Namen)" },
                        calendar.checked,
                        { actions.onCalendar(calendar.id, it) },
                        detail = calendar.account,
                    )
                }
                if (calendars.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Ohne eigene Auswahl gilt, was die Kalender-App anzeigt. Ganztägige, abgesagte und abgelehnte Termine werden nicht angesagt.",
                        color = muted,
                        style = body,
                    )
                }
            }
        }

        Group("Zum Ausprobieren", note = "für die Hörprobe", noteTone = Tone.Off) {
            ChoiceRow(
                AnnounceTexts.LEAD_IN,
                LeadIn.entries.map(AnnounceTexts::leadIn),
                LeadIn.entries.indexOf(settings.leadIn),
                { actions.onLeadIn(LeadIn.entries[it]) },
                detail = AnnounceTexts.LEAD_IN_DETAIL,
            )
            Spacer(Modifier.height(8.dp))
            ChoiceRow(
                AnnounceTexts.CHANNEL,
                AnnounceChannel.entries.map(AnnounceTexts::channel),
                AnnounceChannel.entries.indexOf(settings.channel),
                { actions.onChannel(AnnounceChannel.entries[it]) },
                detail = AnnounceTexts.CHANNEL_DETAIL,
            )
        }
    }
}

/**
 * The group "Lautstärke", top to bottom: what is the matter, if something is; the step and
 * the slider with its answer line; "Erinnerung testen" with its answer line; the switch for
 * the app's own step; and last, in one quiet paragraph, what slider and button do.
 */
@Composable
private fun Loudness(loudness: LoudnessView, answers: AnsagenAnswers, zone: ZoneId, actions: AnsagenActions) {
    if (loudness.showsStatus) {
        StatusLine(loudness.status, tone = loudness.level.tone())
        Spacer(Modifier.height(8.dp))
    }
    val slider = loudness.slider
    if (slider != null) {
        // the step under the finger while the slider is moved; null while it is not
        var dragged by remember { mutableStateOf<Int?>(null) }
        val shown = dragged ?: slider.step
        StepSlider(
            step = shown ?: slider.first,
            last = slider.last,
            onStep = { dragged = it },
            first = slider.first,
            onRelease = {
                // Also after a touch that moved nothing: the sample once more. Read here and
                // not from `shown`: a tap on the track moves and lets go within one frame.
                actions.onRelease(dragged ?: slider.step ?: slider.first)
                dragged = null
            },
            enabled = slider.canSet,
            figure = shown?.toString() ?: "–",
        )
    }
    Answered(answers.sample, zone)
    Spacer(Modifier.height(12.dp))
    LaraButton("Erinnerung testen", actions.onRehearse, Modifier.fillMaxWidth(), filled = true)
    Answered(answers.rehearsal, zone)
    loudness.ownLevel?.let { own ->
        Spacer(Modifier.height(8.dp))
        ToggleRow(AnnounceTexts.OWN_LEVEL, own, actions.onOwnLevel, detail = AnnounceTexts.OWN_LEVEL_DETAIL)
    }
    Spacer(Modifier.height(8.dp))
    Text(
        loudness.detail + " " + AnsagenScreen.REHEARSAL,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * The answer line under a control, if there is an answer: what happened and when, amber for
 * something that was skipped, red for something that failed.
 */
@Composable
internal fun Answered(answer: Answer?, zone: ZoneId) {
    if (answer == null) return
    Spacer(Modifier.height(8.dp))
    AnswerLine(answer.text, time = answer.atMs?.let { ScreenWords.timeWithSeconds(it, zone) }, tone = answer.level.tone())
}
