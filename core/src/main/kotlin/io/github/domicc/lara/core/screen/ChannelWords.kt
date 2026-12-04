package io.github.domicc.lara.core.screen

import io.github.domicc.lara.core.audio.ChannelNow
import io.github.domicc.lara.core.stats.ChannelTexts

/**
 * The words for the two sound channels to the hearing aid as they are right now: the rows
 * "jetzt" of the tab "Zähler", and what the app answers when the owner presses "Ich höre
 * gerade nichts". Here and not in the screen's code, so that the wording is tested.
 */
object ChannelWords {

    /** The row of the media stream: "zu seit 12 min", "offen seit 34 s · Ansage dieser App". */
    fun media(now: ChannelNow): String = when {
        !now.watching -> UNKNOWN
        now.mediaOpenMs != null -> "offen seit ${ChannelTexts.duration(now.mediaOpenMs)} · ${mediaWho(now)}"
        else -> closed(now.mediaClosedMs)
    }

    /** The row of the voice link: "zu", "offen seit 20 s · Sitzung". */
    fun voice(now: ChannelNow): String = when {
        !now.watching -> UNKNOWN
        now.voiceOpenMs != null -> "offen seit ${ChannelTexts.duration(now.voiceOpenMs)} · ${voiceWho(now.voiceOwner)}"
        else -> closed(now.voiceClosedMs)
    }

    /** Whether the row is worth a look: its channel is open, or nobody can say. */
    fun mediaLevel(now: ChannelNow): Level = if (!now.watching || now.mediaOpenMs != null) Level.ATTENTION else Level.OK

    fun voiceLevel(now: ChannelNow): Level = if (!now.watching || now.voiceOpenMs != null) Level.ATTENTION else Level.OK

    /**
     * What the phone can say at the moment the owner hears nothing. It never says what the
     * hearing aid does, only whether the phone holds a channel open.
     */
    fun verdict(now: ChannelNow): String = when {
        !now.watching ->
            "Die App bekommt die Meldungen über die Kanäle nicht (Berechtigung „Geräte in der Nähe“). Sie kann nichts dazu sagen."
        now.aidConnected == false ->
            "Das Hörgerät ist gerade nicht mit dem Telefon verbunden. Vom Telefon kommt nichts bei ihm an."
        now.voiceOpenMs != null ->
            "Der Sprach-Kanal ist offen, seit ${ChannelTexts.duration(now.voiceOpenMs)} (${voiceWho(now.voiceOwner)}). " +
                "Solange bleibt das Hörgerät in seinem Telefon-Programm."
        now.mediaOpenMs != null ->
            "Der Musik-Kanal ist offen, seit ${ChannelTexts.duration(now.mediaOpenMs)} (${mediaWho(now)}). " +
                "Solange bleibt das Hörgerät in seinem Streaming-Programm."
        else ->
            "Das Telefon hält keinen Kanal offen (Musik-Kanal ${closed(now.mediaClosedMs)}, Sprach-Kanal ${closed(now.voiceClosedMs)}). " +
                "Hörst du trotzdem nichts, liegt es nicht an einem offenen Kanal des Telefons."
    }

    /** Android's usage of a player in the owner's words; an unknown one as it is. */
    fun player(usage: String): String = when (usage) {
        "media" -> "Medien"
        "game" -> "Spiel"
        "sonification" -> "Bedienton"
        "notification" -> "Benachrichtigung"
        "ringtone" -> "Klingelton"
        "alarm" -> "Wecker"
        "voice_communication" -> "Gespräch"
        "assistant" -> "Assistent"
        "navigation" -> "Navigation"
        "accessibility" -> "Bedienungshilfe"
        else -> usage
    }

    private fun mediaWho(now: ChannelNow): String = when {
        now.mediaOwn != null -> "Ansage dieser App"
        now.players.isNotEmpty() -> "anderes: " + now.players.distinct().joinToString(", ") { player(it) }
        else -> "niemand spielt"
    }

    private fun voiceWho(owner: ChannelNow.VoiceOwner): String = when (owner) {
        ChannelNow.VoiceOwner.SESSION -> "Sitzung"
        ChannelNow.VoiceOwner.CALL -> "Telefonat"
        ChannelNow.VoiceOwner.OTHER -> "anderes"
    }

    private fun closed(agoMs: Long?): String = if (agoMs == null) "zu" else "zu seit ${ChannelTexts.duration(agoMs)}"

    private const val UNKNOWN = "unbekannt: die Meldungen kommen nicht an"
}
