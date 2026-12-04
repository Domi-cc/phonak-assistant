package io.github.domicc.lara.core.audio

/**
 * The two sound channels to the hearing aid as the phone sees them at one moment. While one
 * of them is open the hearing aid is in a streaming program instead of its hearing program
 * (CLAUDE.md, "What a sound channel does to the hearing aid"), so this is the phone's side of
 * the owner's question of 4 December 2026: sometimes an announcement seems never to be over
 * and he hears nothing. What the hearing aid itself does nobody can read from the phone; what
 * can be read is whether the phone still holds a channel open, since when, and who plays.
 *
 * @param watching whether the reports of the Bluetooth stack reach the app at all
 * @param aidConnected whether the selected hearing aid is connected; null if nobody can say
 * @param mediaOpenMs how long the media stream has been open; null while it is closed
 * @param mediaOwn the reason of this app's announcement that plays or ended a moment ago
 * @param players what plays on the phone right now, by Android's usage ("media",
 * "sonification"), this app's own sounds included
 * @param voiceOpenMs how long the voice link has been up; null while it is down
 * @param voiceOwner whose the voice link is
 * @param mediaClosedMs how long ago the media stream closed; null if this process never saw it
 * @param voiceClosedMs the same for the voice link
 */
data class ChannelNow(
    val watching: Boolean,
    val aidConnected: Boolean?,
    val mediaOpenMs: Long? = null,
    val mediaOwn: String? = null,
    val players: List<String> = emptyList(),
    val voiceOpenMs: Long? = null,
    val voiceOwner: VoiceOwner = VoiceOwner.OTHER,
    val mediaClosedMs: Long? = null,
    val voiceClosedMs: Long? = null,
) {
    /** @param word the name used in the journal */
    enum class VoiceOwner(val word: String) {
        /** A session of this app. */
        SESSION("session"),

        /** A phone call, whoever opened the link. */
        CALL("call"),

        /** Neither: another app's voice recognition, or a link nobody here can explain. */
        OTHER("other"),
    }

    val open: Boolean get() = mediaOpenMs != null || voiceOpenMs != null
}

/**
 * When the app looks at a channel that stays open, and what it calls a channel that nobody
 * seems to use. Each look writes a journal line with everything the phone knows, so that a
 * channel which never closed shows in the journal without anybody having watched.
 */
object ChannelWatch {

    /** After this long open a channel gets its first looks; then every [EVERY_MS]. */
    val LOOKS_MS = listOf(15_000L, 60_000L, 300_000L)
    const val EVERY_MS = 900_000L

    /**
     * How long after its end an announcement no longer explains an open media stream. Android
     * keeps the stream for 3 s after the last sound; at 10 s something else holds it.
     */
    const val LINGER_MS = 10_000L

    /** The next look at a channel that has been open for [openMs]: how long after its opening. */
    fun nextLookMs(openMs: Long): Long = LOOKS_MS.firstOrNull { it > openMs } ?: ((openMs / EVERY_MS) + 1) * EVERY_MS

    /**
     * True if the media stream is open although nothing the phone knows of plays: no
     * announcement of this app plays or ended within [LINGER_MS], and Android lists no active
     * player. That is the case the owner describes, seen from the phone.
     *
     * @param ownEndedAgoMs how long ago this app's last announcement ended; null if none has
     * @param players how many active players Android lists
     */
    fun nobodyPlays(ownPlaying: Boolean, ownEndedAgoMs: Long?, players: Int): Boolean =
        !ownPlaying && players == 0 && (ownEndedAgoMs == null || ownEndedAgoMs >= LINGER_MS)
}
