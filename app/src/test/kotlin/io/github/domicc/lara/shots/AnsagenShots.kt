package io.github.domicc.lara.shots

import io.github.domicc.lara.core.announce.AnnounceChannel
import io.github.domicc.lara.core.announce.AnnounceSettings
import io.github.domicc.lara.core.announce.AnnounceTexts
import io.github.domicc.lara.core.announce.AnnounceVolumeRules
import io.github.domicc.lara.core.announce.LeadIn
import io.github.domicc.lara.core.announce.StoredStep
import io.github.domicc.lara.core.announce.VolumeLive
import io.github.domicc.lara.core.announce.VolumeReport
import io.github.domicc.lara.core.calendar.InstanceKey
import io.github.domicc.lara.core.calendar.Reminder
import io.github.domicc.lara.core.screen.AnsagenFacts
import io.github.domicc.lara.core.screen.AnsagenScreen
import io.github.domicc.lara.core.screen.Answers
import io.github.domicc.lara.core.screen.Place
import io.github.domicc.lara.core.screen.Pressed
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.core.screen.StartScreen
import io.github.domicc.lara.shots.Invented.at
import io.github.domicc.lara.shots.Invented.elapsed
import io.github.domicc.lara.shots.Invented.facts
import io.github.domicc.lara.shots.Invented.record
import io.github.domicc.lara.ui.AnsagenActions
import io.github.domicc.lara.ui.AnsagenAnswers
import io.github.domicc.lara.ui.AnsagenContent
import io.github.domicc.lara.ui.CalendarLine
import io.github.domicc.lara.ui.LaraFrame
import io.github.domicc.lara.ui.theme.LaraTheme
import org.junit.Test

/**
 * Place 02, "Ansagen", in each of its states. The state is invented ([Invented]) and goes the
 * way the app's own does: facts, then the models in `core`, then [AnsagenContent] inside the
 * frame every place stands in. The answer lines are made by the same functions from invented
 * journal lines.
 *
 * `ansagen` is the place as a phone shows it when it is opened; `ansagen-full` is the whole
 * page in one piece.
 */
class AnsagenShots : ShotTest() {

    /** All is well: announcements follow the phone, both kinds are on, a reminder is ahead. */
    @Test
    fun allWell() = ansagen("ansagen")

    @Test
    fun allWellFullLength() = ansagen("ansagen-full", pageHeightDp = FULL)

    /**
     * A step of the app's own, and the three answer lines after a round of trying out: the
     * sample was played, the time was said, the reminder was spoken with the sample title.
     */
    @Test
    fun ownLevelWithAnswers() = ansagen(
        "ansagen-own",
        settings = AnnounceSettings(ownLevel = true, step = StoredStep(21, 25), leadIn = LeadIn.MEDIUM),
        answers = AnsagenAnswers(
            sample = Answers.slider(
                null,
                VolumeReport(AnnounceTexts.SAMPLE_REASON, action = AnnounceVolumeRules.Action.SET, step = 21),
                pressed,
                listOf(record(at(14, 1, 43), "announce_end", "reason" to AnnounceTexts.SAMPLE_REASON, "result" to "ok")),
            ),
            now = Answers.announcement("screen", pressed, listOf(record(at(14, 1, 50), "announce_end", "reason" to "screen", "result" to "ok"))),
            rehearsal = Answers.rehearsal(
                pressed,
                listOf(
                    record(at(14, 1, 55), "calendar_test", "kind" to "rehearsal", "events" to 1L, "sample" to false),
                    record(at(14, 1, 59), "announce_end", "reason" to "calendar_rehearsal", "result" to "ok"),
                ),
            ),
        ),
        pageHeightDp = FULL + 135,
    )

    /**
     * A session is running: the top bar says so, and what was asked for in the meantime was
     * skipped (amber) or cut off (red).
     */
    @Test
    fun sessionRunningSkippedAndFailed() = ansagen(
        "ansagen-session",
        facts = facts(sessionBusy = true, journal = Invented.earlier + Invented.sessionRunning, listener = Invented.inSession),
        answers = AnsagenAnswers(
            sample = Answers.slider(
                null,
                VolumeReport(AnnounceTexts.SAMPLE_REASON, action = AnnounceVolumeRules.Action.SET, step = 18, ended = "output_lost"),
                pressed,
                listOf(record(at(14, 1, 43), "announce_end", "reason" to AnnounceTexts.SAMPLE_REASON, "result" to "output_lost")),
            ),
            now = Answers.announcement(
                "screen",
                pressed,
                listOf(record(at(14, 1, 50), "announce_skipped", "reason" to "screen", "why" to "session_busy")),
            ),
            rehearsal = Answers.rehearsal(
                pressed,
                listOf(record(at(14, 1, 55), "calendar_test_skipped", "kind" to "rehearsal", "why" to "session_busy")),
            ),
        ),
        pageHeightDp = FULL + 145,
    )

    /**
     * The hearing aid in its charger: the calm block, no step to show, and a slider that
     * cannot be moved because the number would be the phone speaker's.
     */
    @Test
    fun calm() = ansagen(
        "ansagen-calm",
        facts = facts(aid = StartFacts.Aid(Invented.AID, connected = false)),
        live = Invented.volumesWithoutAid,
        answers = AnsagenAnswers(
            rehearsal = Answers.rehearsal(
                pressed,
                listOf(
                    record(at(14, 1, 55), "calendar_test", "kind" to "rehearsal", "events" to 1L, "sample" to false),
                    record(at(14, 1, 56), "announce_skipped", "reason" to "calendar_rehearsal", "why" to "hearing_aid_not_connected"),
                ),
            ),
        ),
    )

    @Test
    fun calmFullLength() = ansagen(
        "ansagen-calm-full",
        facts = facts(aid = StartFacts.Aid(Invented.AID, connected = false)),
        live = Invented.volumesWithoutAid,
        screens = listOf(Screens.phoneDark, Screens.phoneLight, Screens.narrowLargeType),
        pageHeightDp = FULL + 145,
    )

    /** A real fault: no hearing aid chosen. The first line of the place says it in red. */
    @Test
    fun noHearingAid() = ansagen(
        "ansagen-alert",
        facts = facts(Invented.setupFacts(aid = null)),
        live = Invented.volumesWithoutAid.copy(aidSelected = false),
        screens = listOf(Screens.phoneDark, Screens.phoneLight, Screens.owner),
    )

    /** Nothing planned: both kinds of announcement switched off. What is left is the loudness and the two tests. */
    @Test
    fun nothingPlanned() = ansagen(
        "ansagen-nothing",
        facts = facts(hourly = false, calendar = Invented.calendarOff, journal = emptyList()),
        remindersOn = false,
        calendars = emptyList(),
        pageHeightDp = 1625,
    )

    /** Reminders are on and the next 24 hours hold none: the line says so, and one calendar has no name. */
    @Test
    fun nothingAhead() = ansagen(
        "ansagen-nothing-ahead",
        facts = facts(hourly = false, calendar = Invented.calendar(next = null)),
        calendars = listOf(CalendarLine(1, "", "Beispielkonto", checked = true)),
        screens = Screens.reference,
        pageHeightDp = 1915,
    )

    /**
     * A phone on which nothing is set up: no hearing aid, and the reminders were just
     * switched on without the permission to read the calendar.
     */
    @Test
    fun freshPhone() = ansagen(
        "ansagen-fresh",
        facts = facts(Invented.freshSetup(), hourly = false, calendar = Invented.calendar(next = null, permission = false), journal = emptyList()),
        live = Invented.volumesWithoutAid.copy(aidSelected = false),
        calendars = emptyList(),
        pageHeightDp = 1705,
    )

    /** Android does not ask for the calendar any more: the row leads to its settings. */
    @Test
    fun permissionRefused() = ansagen(
        "ansagen-refused",
        facts = facts(calendar = Invented.calendar(next = null, permission = false)),
        calendars = emptyList(),
        refused = true,
        screens = listOf(Screens.phoneDark, Screens.narrowLargeType),
        pageHeightDp = 1805,
    )

    /** The calendar could not be read, and the phone's media are muted: the status line is back above the figure. */
    @Test
    fun unreadableAndMuted() = ansagen(
        "ansagen-unreadable",
        facts = facts(calendar = Invented.calendar(next = null, readable = false)),
        live = Invented.volumes.copy(mediaMuted = true),
        calendars = emptyList(),
        // "Nächsten Termin jetzt ansagen" was pressed: nothing was said, and the line says why
        answers = AnsagenAnswers(
            next = Answers.nextEvent(pressed, listOf(record(at(14, 1, 41), "calendar_provider_error", "what" to "instances", "why" to "timeout"))),
        ),
        screens = Screens.reference,
        pageHeightDp = 1805,
    )

    /** The assistant channel: Android's own volume, shown and not to be set. */
    @Test
    fun assistantChannel() = ansagen(
        "ansagen-assistant",
        settings = AnnounceSettings(channel = AnnounceChannel.ASSISTANT),
        pageHeightDp = FULL - 85,
    )

    /** The slider's own answers: a release that Android did not take, and one that came during an announcement. */
    @Test
    fun sliderRefused() = ansagen(
        "ansagen-slider-refused",
        answers = AnsagenAnswers(
            sample = Answers.slider(AnnounceTexts.refused(AnnounceVolumeRules.Why.DND), null, pressed, emptyList()),
            now = Answers.announcement("screen", pressed, listOf(record(at(14, 1, 50), "announce_start", "reason" to "screen", "text" to "14 Uhr 1"))),
        ),
        screens = listOf(Screens.phoneDark, Screens.narrowLargeType),
    )

    /** A long title, two appointments at once and a time on the next day: what the reminder's row grows by. */
    @Test
    fun longTitles() = ansagen(
        "ansagen-long-title",
        facts = facts(
            nowMs = at(23, 40),
            calendar = Invented.calendar(
                next = Reminder(
                    Invented.tomorrow(8, 0),
                    listOf(InstanceKey(1, Invented.tomorrow(8, 0)), InstanceKey(2, Invented.tomorrow(8, 0))),
                    listOf("Jahreshauptversammlung des Kleingartenvereins", "Nachtzug nach Wien"),
                ),
            ),
        ),
        calendars = Invented.calendars + CalendarLine(4, "Verein für Heimatpflege und Kleingartenwesen Musterstadt", "Beispielkonto des Vereins", checked = true),
        screens = listOf(Screens.phoneDark, Screens.narrowLargeType),
        pageHeightDp = FULL + 165,
    )

    /** The moment of the presses the answer lines answer: twenty seconds before the picture. */
    private val pressed = Pressed(elapsed(at(14, 1, 40)), at(14, 1, 40))

    private fun ansagen(
        name: String,
        facts: StartFacts = facts(),
        settings: AnnounceSettings = AnnounceSettings(),
        live: VolumeLive = Invented.volumes,
        remindersOn: Boolean = true,
        calendars: List<CalendarLine> = Invented.calendars,
        answers: AnsagenAnswers = AnsagenAnswers(),
        refused: Boolean = false,
        screens: List<Screen> = Screens.all,
        pageHeightDp: Int? = null,
    ) = shot(name, screens, pageHeightDp) {
        val start = StartScreen.of(facts)
        val view = AnsagenScreen.of(AnsagenFacts(facts.nowMs, facts.zone, facts.aid, settings, live, facts.hourly, remindersOn, facts.calendar))
        LaraTheme {
            LaraFrame(start.bar, start.marks, Place.ANSAGEN, onPlace = {}) {
                AnsagenContent(view, settings, calendars, answers, refused, facts.zone, AnsagenActions())
            }
        }
    }

    private companion object {
        /** What the whole page needs on the reference phone when everything is on. */
        const val FULL = 2070
    }
}
