package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.scan.ScanMode
import java.time.Instant
import java.time.ZoneId

/**
 * Small German wordings that several places of the screen share: times, spans of time, and
 * the reasons the journal gives in its own short words. Here and not in the screen's code, so
 * that they are tested.
 */
object ScreenWords {

    /** "14:20". */
    fun time(ms: Long, zone: ZoneId): String {
        val at = Instant.ofEpochMilli(ms).atZone(zone)
        return two(at.hour) + ":" + two(at.minute)
    }

    /** "14:00:02". */
    fun timeWithSeconds(ms: Long, zone: ZoneId): String = time(ms, zone) + ":" + two(Instant.ofEpochMilli(ms).atZone(zone).second)

    /** "14:02:11.482": the time of a journal line. The journal is a measuring instrument. */
    fun timeWithMillis(ms: Long, zone: ZoneId): String =
        timeWithSeconds(ms, zone) + "." + Math.floorMod(ms, 1000L).toString().padStart(3, '0')

    /** Shows only the end of a Bluetooth address: enough to tell two remotes apart, not enough to track one. */
    fun shortAddress(address: String): String = "…" + address.takeLast(5)

    /** How long ago, as short as a row needs it: "2 s", "21 min", "3 h 12 min". */
    fun ago(ms: Long): String {
        val past = ms.coerceAtLeast(0)
        return when {
            past < MINUTE -> "${past / 1000} s"
            past < HOUR -> "${past / MINUTE} min"
            else -> "${past / HOUR} h ${past % HOUR / MINUTE} min"
        }
    }

    /** How long ago, in words: "gerade eben", "vor 2 Sekunden", "vor einer Minute". */
    fun agoSentence(ms: Long): String {
        val seconds = ms.coerceAtLeast(0) / 1000
        val minutes = seconds / 60
        return when {
            seconds < 1 -> "gerade eben"
            seconds == 1L -> "vor einer Sekunde"
            seconds < 60 -> "vor $seconds Sekunden"
            minutes == 1L -> "vor einer Minute"
            else -> "vor $minutes Minuten"
        }
    }

    /**
     * How far ahead, rounded to the nearest minute as a reminder rounds: "gleich", "in einer
     * Minute", "in 18 Minuten", "in einer Stunde", "in 1 Std. 18 Min.".
     */
    fun ahead(ms: Long): String {
        val minutes = (ms.coerceAtLeast(0) + MINUTE / 2) / MINUTE
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            minutes == 0L -> "gleich"
            minutes == 1L -> "in einer Minute"
            hours == 0L -> "in $minutes Minuten"
            rest == 0L -> if (hours == 1L) "in einer Stunde" else "in $hours Stunden"
            else -> "in $hours Std. $rest Min."
        }
    }

    /** How long something has been running, as a clock: "0:12", "1:05". */
    fun running(ms: Long): String {
        val seconds = ms.coerceAtLeast(0) / 1000
        return "${seconds / 60}:${two((seconds % 60).toInt())}"
    }

    /** A short time in tenths of a second: "0,7 s". */
    fun seconds(ms: Long): String {
        val tenths = ms.coerceAtLeast(0) / 100
        return "${tenths / 10},${tenths % 10} s"
    }

    /** The names the screen uses for the scan modes. */
    fun scanMode(mode: ScanMode): String = when (mode) {
        ScanMode.LOW_POWER -> "spar"
        ScanMode.BALANCED -> "mittel"
        ScanMode.LOW_LATENCY -> "schnell"
    }

    /**
     * Why something was not played, was cut off or did not start, in plain words. [code] is
     * what the journal says in the fields `why` and `result`. A code without words here is
     * shown as it is, with the place where the journal can be read.
     */
    fun why(code: String?): String = when (code) {
        "no_hearing_aid_selected" -> "kein Hörgerät gewählt"
        "hearing_aid_not_connected" -> "Hörgerät nicht verbunden"
        "output_is_not_the_hearing_aid", "output_changed" -> "Hörgerät ist nicht der Tonausgang"
        "output_lost", "output_going_away" -> "Hörgerät ist nicht mehr der Tonausgang"
        "session_busy", "next_session_started" -> "Sitzung läuft"
        "phone_call" -> "Telefonat"
        "no_speech_engine" -> "keine Sprachausgabe erreichbar"
        "engine_error", "engine_refused", "engine_attributes_refused" -> "Sprachausgabe scheitert"
        "timeout" -> "dauerte zu lange"
        "alarm_too_late" -> "Wecker kam zu spät"
        "superseded" -> "von einer neueren Probe abgelöst"
        "switched_off" -> "Termine ansagen ist aus"
        "no_permission" -> "Kalender-Berechtigung fehlt"
        "link_timeout" -> "keine Verbindung zum Hörgerät"
        "max_duration" -> "Höchstdauer erreicht"
        null -> IN_THE_JOURNAL
        else -> "$IN_THE_JOURNAL ($code)"
    }

    /**
     * Android permissions in the words of Android's own question, each word once and in the
     * order given: "Mikrofon, Geräte in der Nähe, Mitteilungen". A permission without a word
     * here keeps the last part of its name.
     *
     * @param names as Android names them ("android.permission.RECORD_AUDIO")
     */
    fun permissions(names: List<String>): String = names.map { name ->
        when (val short = name.substringAfterLast('.')) {
            "RECORD_AUDIO" -> "Mikrofon"
            "BLUETOOTH_CONNECT", "BLUETOOTH_SCAN" -> "Geräte in der Nähe"
            "POST_NOTIFICATIONS" -> "Mitteilungen"
            "READ_CALENDAR" -> "Kalender"
            else -> short
        }
    }.distinct().joinToString(", ")

    /** Where the owner finds what the screen has no words for. */
    const val IN_THE_JOURNAL = "siehe Protokoll unter Debug"

    private fun two(number: Int): String = number.toString().padStart(2, '0')

    private const val MINUTE = 60_000L
    private const val HOUR = 3_600_000L
}
