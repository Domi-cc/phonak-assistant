package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.input.Gesture
import io.github.domicc.lara.core.scan.ScanMode
import io.github.domicc.lara.core.shelly.RemoteWords
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenWordsTest {

    private val zone = ZoneId.of("Europe/Berlin")

    private fun at(hour: Int, minute: Int = 0, second: Int = 0): Long =
        ZonedDateTime.of(2026, 11, 28, hour, minute, second, 0, zone).toInstant().toEpochMilli()

    @Test
    fun `the four places carry the numbers of the menu`() {
        assertEquals(listOf("01", "02", "03", "04"), Place.entries.map { it.number })
        assertEquals(listOf("Lara", "Ansagen", "Einstellungen", "Debug"), Place.entries.map { it.label })
        assertEquals("01 / Jetzt", Place.LARA.eyebrow)
        assertEquals("02 / Ins Hörgerät", Place.ANSAGEN.eyebrow)
        assertEquals("03 / Geräte und Einrichtung", Place.EINSTELLUNGEN.eyebrow)
        assertEquals("04 / Messen und prüfen", Place.DEBUG.eyebrow)
    }

    @Test
    fun `a time is shown with and without its seconds`() {
        assertEquals("14:20", ScreenWords.time(at(14, 20, 59), zone))
        assertEquals("08:05", ScreenWords.time(at(8, 5), zone))
        assertEquals("14:00:02", ScreenWords.timeWithSeconds(at(14, 0, 2), zone))
    }

    @Test
    fun `the journal's times have milliseconds`() {
        assertEquals("14:02:11.482", ScreenWords.timeWithMillis(at(14, 2, 11) + 482, zone))
        assertEquals("08:05:00.007", ScreenWords.timeWithMillis(at(8, 5) + 7, zone))
    }

    @Test
    fun `an address is shown by its end only`() {
        assertEquals("…3A:7F", ScreenWords.shortAddress("AA:BB:CC:DD:" + "3A:7F"))
        assertEquals("…3A:7F", ScreenWords.shortAddress("3A:7F"))
    }

    @Test
    fun `how long ago, in the short form of a row`() {
        assertEquals("0 s", ScreenWords.ago(400))
        assertEquals("2 s", ScreenWords.ago(2_900))
        assertEquals("21 min", ScreenWords.ago(21 * 60_000L + 59_000))
        assertEquals("3 h 12 min", ScreenWords.ago(3 * 3_600_000L + 12 * 60_000L))
        // a clock that was set back in between
        assertEquals("0 s", ScreenWords.ago(-5_000))
    }

    @Test
    fun `how long ago, as the stage says it`() {
        assertEquals("gerade eben", ScreenWords.agoSentence(900))
        assertEquals("vor einer Sekunde", ScreenWords.agoSentence(1_000))
        assertEquals("vor 2 Sekunden", ScreenWords.agoSentence(2_400))
        assertEquals("vor einer Minute", ScreenWords.agoSentence(61_000))
        assertEquals("vor 5 Minuten", ScreenWords.agoSentence(5 * 60_000L))
    }

    @Test
    fun `how far ahead, rounded to the minute like a reminder`() {
        assertEquals("gleich", ScreenWords.ahead(29_000))
        assertEquals("in einer Minute", ScreenWords.ahead(30_000))
        assertEquals("in 18 Minuten", ScreenWords.ahead(18 * 60_000L))
        assertEquals("in 18 Minuten", ScreenWords.ahead(17 * 60_000L + 30_000))
        assertEquals("in einer Stunde", ScreenWords.ahead(60 * 60_000L))
        assertEquals("in 2 Stunden", ScreenWords.ahead(120 * 60_000L))
        assertEquals("in 1 Std. 18 Min.", ScreenWords.ahead(78 * 60_000L))
        assertEquals("in 9 Std. 5 Min.", ScreenWords.ahead(545 * 60_000L))
        assertEquals("gleich", ScreenWords.ahead(-1))
    }

    @Test
    fun `the clock of a session counts minutes and seconds`() {
        assertEquals("0:00", ScreenWords.running(0))
        assertEquals("0:12", ScreenWords.running(12_900))
        assertEquals("1:05", ScreenWords.running(65_000))
        assertEquals("61:00", ScreenWords.running(61 * 60_000L))
        assertEquals("0:00", ScreenWords.running(-3))
    }

    @Test
    fun `a short time is given in tenths of a second, with a comma`() {
        assertEquals("0,7 s", ScreenWords.seconds(749))
        assertEquals("1,0 s", ScreenWords.seconds(1_000))
        assertEquals("12,3 s", ScreenWords.seconds(12_340))
    }

    @Test
    fun `the scan modes have the words of the settings`() {
        assertEquals("spar", ScreenWords.scanMode(ScanMode.LOW_POWER))
        assertEquals("mittel", ScreenWords.scanMode(ScanMode.BALANCED))
        assertEquals("schnell", ScreenWords.scanMode(ScanMode.LOW_LATENCY))
    }

    @Test
    fun `a press is named as it is spoken`() {
        assertEquals("Taste 1 kurz", RemoteWords.press(1, Gesture.PRESS))
        assertEquals("Taste 4 lang", RemoteWords.press(4, Gesture.LONG))
        assertEquals("Taste 2 doppelt", RemoteWords.press(2, Gesture.DOUBLE))
        assertEquals("Taste 3 dreifach", RemoteWords.press(3, Gesture.TRIPLE))
        assertEquals("Taste 1 lang doppelt", RemoteWords.press(1, Gesture.LONG_DOUBLE))
        assertEquals("Taste 1 lang dreifach", RemoteWords.press(1, Gesture.LONG_TRIPLE))
        assertEquals("Taste 1 gehalten", RemoteWords.press(1, Gesture.HOLD))
        assertEquals("Taste 1 losgelassen", RemoteWords.press(1, Gesture.HOLD_RELEASE))
        assertEquals("Taste 1 unbekannt", RemoteWords.press(1, Gesture.UNKNOWN))
    }

    @Test
    fun `a press is read back from the words the journal has for it`() {
        assertEquals("Taste 1 kurz", RemoteWords.press(1, "press"))
        assertEquals("Taste 4 lang", RemoteWords.press(4L, "long"))
        // a number as the journal's decoder returns it, and a gesture of a later build
        assertEquals("Taste 2", RemoteWords.press(2L, "squeeze"))
        assertEquals(null, RemoteWords.press(null, "press"))
        assertEquals(null, RemoteWords.press("one", "press"))
    }

    @Test
    fun `why something was not played, in plain words`() {
        assertEquals("kein Hörgerät gewählt", ScreenWords.why("no_hearing_aid_selected"))
        assertEquals("Hörgerät nicht verbunden", ScreenWords.why("hearing_aid_not_connected"))
        assertEquals("Hörgerät ist nicht der Tonausgang", ScreenWords.why("output_is_not_the_hearing_aid"))
        assertEquals("Hörgerät ist nicht der Tonausgang", ScreenWords.why("output_changed"))
        assertEquals("Hörgerät ist nicht mehr der Tonausgang", ScreenWords.why("output_lost"))
        assertEquals("Hörgerät ist nicht mehr der Tonausgang", ScreenWords.why("output_going_away"))
        assertEquals("Sitzung läuft", ScreenWords.why("session_busy"))
        assertEquals("Sitzung läuft", ScreenWords.why("next_session_started"))
        assertEquals("Telefonat", ScreenWords.why("phone_call"))
        assertEquals("keine Sprachausgabe erreichbar", ScreenWords.why("no_speech_engine"))
        assertEquals("Sprachausgabe scheitert", ScreenWords.why("engine_error"))
        assertEquals("Sprachausgabe scheitert", ScreenWords.why("engine_refused"))
        assertEquals("dauerte zu lange", ScreenWords.why("timeout"))
        assertEquals("Wecker kam zu spät", ScreenWords.why("alarm_too_late"))
        assertEquals("von einer neueren Probe abgelöst", ScreenWords.why("superseded"))
        assertEquals("Termine ansagen ist aus", ScreenWords.why("switched_off"))
        assertEquals("Kalender-Berechtigung fehlt", ScreenWords.why("no_permission"))
        assertEquals("keine Verbindung zum Hörgerät", ScreenWords.why("link_timeout"))
        assertEquals("Höchstdauer erreicht", ScreenWords.why("max_duration"))
    }

    @Test
    fun `a reason this build has no words for points to the journal`() {
        assertEquals("siehe Protokoll unter Debug (brand_new)", ScreenWords.why("brand_new"))
        assertEquals("siehe Protokoll unter Debug", ScreenWords.why(null))
    }

    @Test
    fun `missing permissions are named as Android's own question names them, each once`() {
        assertEquals(
            "Mikrofon, Geräte in der Nähe, Mitteilungen",
            ScreenWords.permissions(
                listOf(
                    "android.permission.RECORD_AUDIO",
                    "android.permission.BLUETOOTH_CONNECT",
                    "android.permission.BLUETOOTH_SCAN",
                    "android.permission.POST_NOTIFICATIONS",
                ),
            ),
        )
        assertEquals("Geräte in der Nähe", ScreenWords.permissions(listOf("android.permission.BLUETOOTH_SCAN")))
        assertEquals("Kalender", ScreenWords.permissions(listOf("android.permission.READ_CALENDAR")))
        // one this build has no word for keeps the name Android gives it
        assertEquals("Mikrofon, BODY_SENSORS", ScreenWords.permissions(listOf("android.permission.RECORD_AUDIO", "android.permission.BODY_SENSORS")))
    }
}
