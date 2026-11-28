package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.announce.AnnounceChannel
import io.github.domicc.lara.core.announce.AnnounceSettings
import io.github.domicc.lara.core.announce.AnnounceTexts
import io.github.domicc.lara.core.announce.AnnounceVolumeRules
import io.github.domicc.lara.core.announce.VolumeLive
import io.github.domicc.lara.core.calendar.CalendarTexts
import java.time.ZoneId

/**
 * Everything place 02, "Ansagen", is made from, as the app holds it at one moment. Nothing
 * here is new state.
 *
 * Not a data class: [calendar] carries the titles of an appointment.
 *
 * @param aid the hearing aid the owner chose; null if he has not
 * @param settings how announcements are played, as the owner set it
 * @param live Android's volumes, as the screen reads them every second
 * @param hourly the hourly announcement is switched on
 * @param remindersOn the switch "Termine ansagen", as it stands now
 * @param calendar the state of the calendar's last plan, which can be older than the switch
 */
class AnsagenFacts(
    val nowMs: Long,
    val zone: ZoneId,
    val aid: StartFacts.Aid?,
    val settings: AnnounceSettings,
    val live: VolumeLive,
    val hourly: Boolean,
    val remindersOn: Boolean,
    val calendar: CalendarFacts,
)

/**
 * How loud an announcement is, for the first group of the place.
 *
 * @param status the one line that says what an announcement would be played with right now
 * @param showsStatus false while that line would only repeat what stands beside it: the step
 * of the large figure when all is well, or the block above it when the hearing aid is not
 * connected. With a step of the app's own it is always shown: the figure is then the app's
 * step, and the line is the only place that tells the phone's
 * @param mode the setting in two words, for the right end of the group's name
 * @param slider null where there is no scale to show
 * @param detail what the slider does in this setting, or why there is nothing to set
 * @param ownLevel the switch "Eigene Lautstärke nur für Ansagen"; null where it is not offered
 */
data class LoudnessView(
    val status: String,
    val showsStatus: Boolean,
    val level: Level,
    val mode: String,
    val slider: Slider?,
    val detail: String,
    val ownLevel: Boolean?,
) {
    /**
     * @param step where the slider stands; null while there is no step to show
     * @param first the lowest step that can be chosen: 1 for media, where 0 mutes
     * @param canSet false for a slider that only shows
     */
    data class Slider(val step: Int?, val first: Int, val last: Int, val canSet: Boolean)
}

/**
 * One sentence Lara will say by herself, as a row shows it: when, what, and a remark.
 *
 * @param sentence without quotation marks; it can name an appointment, so it is kept out of [toString]
 */
data class SpokenLine(val time: String, val sentence: String, val note: String?) {
    override fun toString(): String = "SpokenLine(time=$time, note=$note)"
}

/**
 * The reminders before appointments, for the group "Vor Terminen".
 *
 * @param next the next reminder; only in [State.AHEAD]
 * @param line what stands in its place in the other states; null where nothing does
 * @param listsCalendars the calendars of the phone are listed under the group
 * @param canSayNext "Nächsten Termin jetzt ansagen" is offered; it needs the calendar
 */
data class RemindersView(
    val state: State,
    val next: SpokenLine?,
    val line: String?,
    val level: Level,
    val listsCalendars: Boolean,
    val canSayNext: Boolean,
) {
    enum class State {
        /** The switch is off. */
        OFF,

        /** Switched on, and the plan that reads the calendar has not run yet. */
        PLANNING,

        /** The app may not read the calendar. */
        NO_PERMISSION,

        /** The calendar storage could not be read at the last plan. */
        UNREADABLE,

        /** Read, and the next 24 hours hold nothing to announce. */
        NOTHING_AHEAD,

        /** A reminder is ahead. */
        AHEAD,
    }
}

/**
 * The model of place 02.
 *
 * @param calm the hearing aid is chosen and not connected: announcements are not heard, and
 * that is no fault
 * @param hour the next full hour; null while the hourly announcement is off
 */
data class AnsagenView(
    val calm: Boolean,
    val loudness: LoudnessView,
    val hourly: Boolean,
    val hour: SpokenLine?,
    val remindersOn: Boolean,
    val reminders: RemindersView,
)

/**
 * Makes place 02 from the facts: how loud, what is said at the full hour, what is said before
 * appointments. The wording of the loudness is [AnnounceTexts]', the rules are
 * [AnnounceVolumeRules]'; this decides what is shown and in which colour.
 */
object AnsagenScreen {

    const val NOT_CONNECTED = StartScreen.NOT_CONNECTED

    /** Under [NOT_CONNECTED] on this place. */
    const val NOT_HEARD = "Ansagen fallen aus, bis es wieder da ist. " + StartScreen.IN_THE_CHARGER

    fun of(facts: AnsagenFacts): AnsagenView = AnsagenView(
        calm = facts.aid?.connected == false,
        loudness = loudness(facts.settings, facts.live, calm = facts.aid?.connected == false),
        hourly = facts.hourly,
        hour = if (facts.hourly) hour(facts.nowMs, facts.zone) else null,
        remindersOn = facts.remindersOn,
        reminders = reminders(facts),
    )

    /** Under "Erinnerung testen": what the button plays. */
    const val REHEARSAL = "„Erinnerung testen“ spielt die Erinnerung für den nächsten Termin, ohne Termin mit „Beispieltermin“."

    /** "2 von 3" for the name of the group of calendars; null without calendars. */
    fun chosen(selected: Int, all: Int): String? = if (all == 0) null else "$selected von $all"

    private fun loudness(settings: AnnounceSettings, live: VolumeLive, calm: Boolean): LoudnessView {
        val status = AnnounceTexts.status(settings, live)
        if (settings.channel == AnnounceChannel.ASSISTANT) {
            val step = live.assistantStep
            val last = live.assistantMax
            val level = when {
                !live.aidSelected -> Level.FAULT
                !live.assistantToAid || live.doNotDisturb -> Level.ATTENTION
                else -> Level.OK
            }
            return LoudnessView(
                status = status,
                showsStatus = level != Level.OK && !(calm && !live.assistantToAid),
                level = level,
                mode = "Assistent-Kanal",
                // another output's number is not shown as the hearing aid's
                slider = if (live.assistantToAid && step != null && last != null && last > 0) {
                    LoudnessView.Slider(step.coerceIn(0, last), first = 0, last = last, canSet = false)
                } else {
                    null
                },
                detail = AnnounceTexts.ASSISTANT_DETAIL,
                ownLevel = null,
            )
        }
        val level = when {
            !live.aidSelected -> Level.FAULT
            !live.mediaToAid || live.mediaSilent || !live.mediaGoverned -> Level.ATTENTION
            else -> Level.OK
        }
        return LoudnessView(
            status = status,
            // with a step of the app's own the figure is that step, and only the line tells the phone's
            showsStatus = (level != Level.OK || settings.ownLevel) && !(calm && !live.mediaToAid),
            level = level,
            mode = if (settings.ownLevel) "eigene Stufe" else "wie Telefon",
            slider = if (live.mediaMax < 2) {
                null
            } else {
                LoudnessView.Slider(
                    step = AnnounceTexts.sliderStep(settings, live),
                    first = 1,
                    last = live.mediaMax,
                    canSet = AnnounceVolumeRules.sliderEnabled(settings.channel, settings.ownLevel, live.mediaToAid, live.mediaSilent, live.mediaFixed),
                )
            },
            detail = if (settings.ownLevel) AnnounceTexts.OWN_SLIDER_DETAIL else AnnounceTexts.PHONE_SLIDER_DETAIL,
            ownLevel = settings.ownLevel,
        )
    }

    private fun hour(nowMs: Long, zone: ZoneId): SpokenLine {
        val at = NextAnnouncement.fullHourAfter(nowMs, zone)
        return SpokenLine(ScreenWords.time(at, zone), NextAnnouncement.timeSentence(at, zone), null)
    }

    private fun reminders(facts: AnsagenFacts): RemindersView {
        fun view(state: RemindersView.State, line: String?, level: Level, next: SpokenLine? = null): RemindersView {
            val read = state == RemindersView.State.UNREADABLE || state == RemindersView.State.NOTHING_AHEAD || state == RemindersView.State.AHEAD
            return RemindersView(state, next, line, level, listsCalendars = read, canSayNext = read)
        }
        if (!facts.remindersOn) return view(RemindersView.State.OFF, null, Level.OFF)
        // the plan that follows the switch is still on its way
        if (!facts.calendar.enabled) return view(RemindersView.State.PLANNING, PLANNING, Level.OFF)
        val outlook = NextAnnouncement.of(facts.nowMs, facts.zone, hourly = false, calendar = facts.calendar)
        return when (outlook.calendar) {
            NextAnnouncement.CalendarState.OFF -> view(RemindersView.State.OFF, null, Level.OFF)
            NextAnnouncement.CalendarState.PLANNING -> view(RemindersView.State.PLANNING, PLANNING, Level.OFF)
            NextAnnouncement.CalendarState.NO_PERMISSION -> view(RemindersView.State.NO_PERMISSION, null, Level.ATTENTION)
            NextAnnouncement.CalendarState.UNREADABLE -> view(
                RemindersView.State.UNREADABLE,
                "Der Kalender des Telefons ließ sich nicht lesen. Mehr im Protokoll unter Debug.",
                Level.ATTENTION,
            )
            NextAnnouncement.CalendarState.ON -> {
                val next = outlook.first
                    ?: return view(RemindersView.State.NOTHING_AHEAD, CalendarTexts.NO_EVENT + ".", Level.OFF)
                val begin = next.beginMs ?: next.atMs
                view(
                    RemindersView.State.AHEAD,
                    null,
                    Level.OK,
                    SpokenLine(
                        CalendarTexts.clock(facts.nowMs, next.atMs, facts.zone),
                        next.sentence,
                        "Beginn " + CalendarTexts.clock(facts.nowMs, begin, facts.zone),
                    ),
                )
            }
        }
    }

    private const val PLANNING = "Der Kalender wird gelesen."
}
