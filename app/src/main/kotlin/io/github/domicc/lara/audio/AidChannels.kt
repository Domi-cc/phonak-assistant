package io.github.domicc.lara.audio

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.PowerManager
import android.os.SystemClock
import io.github.domicc.lara.announce.Announcer
import io.github.domicc.lara.core.audio.ChannelNow
import io.github.domicc.lara.core.audio.ChannelWatch
import io.github.domicc.lara.core.audio.StuckVoiceLink
import io.github.domicc.lara.core.journal.JournalNames
import io.github.domicc.lara.input.InputRouter
import io.github.domicc.lara.journal.Journal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference

/**
 * Journals when a sound channel to the hearing aid is really open, all day, and looks after a
 * voice link that did not go down when its session ended.
 *
 * Why: every sound channel the phone opens makes the hearing aid leave its hearing program for
 * a streaming program and come back afterwards (CLAUDE.md, "What a sound channel does to the
 * hearing aid"). The owner's rule is that the app must not get in the way of the aid's own
 * job. How long a channel was open, and how much of that was this app's doing, the journal
 * could not tell: it had the app's own `announce_*` and `session_*` lines, and nothing for the
 * seconds Android adds after the last sound, for the sounds of the phone and of other apps,
 * or for a voice link outside a session.
 *
 * Two reports of the Bluetooth stack are journaled, for the selected hearing aid only
 * ([HearingAidStore]). Reports about other devices are ignored.
 * - `aid_media_stream` with `state` = `playing` or `stopped`: the media stream (A2DP) was
 *   really started or suspended, whoever plays. `announcing` says whether an announcement of
 *   this app was playing or had ended within the last [ANNOUNCE_TAIL_MS], and
 *   `announceReason` which one. That tells the app's share from the phone's own sounds.
 *   A third state, `not_playing`, is no stream at all: Android reports "not playing" every
 *   time the hearing aid's media profile connects (when the aid is switched on, comes back
 *   into range or leaves its charger), and this is the word for such a report with no start
 *   before it. Nobody counts it.
 * - `hfp_audio_state` with `state` = `connecting`, `connected` or `disconnected`: the voice
 *   link (hands-free audio). `mode` is the phone's audio mode, where a phone call shows.
 *   `session` says whether a session of this app is busy and the phone is not in a call; on
 *   `disconnected` it is true if that held at any report about this link. A session frees
 *   itself as soon as it sees the link down, which can be a moment before the report of that
 *   arrives here, and a link that stayed up after its session is still that session's.
 *   A second `connected` for the same link carries `repeated=true`: Android sends one when
 *   closing the audio failed. A fourth state, `not_connected`, is Android's "disconnected"
 *   after "disconnected": an attempt that was refused or failed at once, and no link.
 *
 * The line that closes a channel carries `onMs`, how long it was open, if this process saw it
 * open. For the voice link it also carries `callMs` if the phone went into a call while the
 * link was up or coming up: how much of `onMs` came after that. A call that comes in during
 * a session can take the session's link over without a report in between, and that time is
 * not the session's. The day counters add all of this up
 * ([io.github.domicc.lara.core.stats.DayStatsCounter]).
 *
 * Both reports are sent by the Bluetooth app under its own uid, so the receiver has to be
 * registered as exported (read from the Android 17 source; [SessionService] receives the
 * hands-free one that way, and that has run on the phone). They go to holders of the
 * permission for nearby devices only. The receiver is therefore registered when that
 * permission is held, and the journal says from when on it listens (`aid_channels_watching`):
 * before that line, no report does not mean no channel. It is never unregistered. It lives as
 * long as the process, which the assistant binding and the listener service keep alive. A
 * process lives for days and the owner shares single days, so the first line of every day
 * file says it again ([watching]).
 *
 * What was open when the process started: `aid_channels_at_start` for the voice link, once the
 * hands-free service can be asked, and `aid_media_at_start` for the media stream, once the
 * A2DP service can. The end of a stream that began before the process still reads
 * `not_playing`, like the report at a connect, and its time is in no number.
 *
 * Since build 41, for the owner's report that an announcement sometimes seems never to be over
 * and he hears nothing (4 December 2026), the class also says what the phone knows while a
 * channel is open, so that such a case shows without anybody having watched:
 * - Every `aid_media_stream` line carries `players`: what Android lists as playing at that
 *   moment, by usage ("media", "sonification"). That tells a touch sound from music.
 * - `aid_channel_open`: a look at a channel that stays open, after 15 s, a minute, five
 *   minutes and then every quarter of an hour ([ChannelWatch]). It carries `channel`,
 *   `openMs`, the players, the audio mode, and what the Bluetooth services answer when asked
 *   directly (`a2dpPlaying`, `hfpAudio`). For the media stream `nobodyPlays=true` marks the
 *   case to look for: open, although no announcement of this app plays or has just ended and
 *   Android lists no player. The looks are timers and come late while the phone sleeps;
 *   `openMs` is right all the same.
 * - `aid_profile`: the hearing aid's media or hands-free profile connected or disconnected.
 * - A channel whose end was never reported is closed in the books when its profile
 *   disconnects, when Bluetooth goes off, or when a look finds the service saying it is
 *   closed. The closing line then carries `seen` with the reason (`profile_disconnected`,
 *   `bluetooth_off`, `asked`). Before that, a voice link that was up when Bluetooth was
 *   switched off stayed "connected" in the journal for good.
 * - `aid_report`: everything above in one line, written when the owner presses "Ich höre
 *   gerade nichts" or a command asks ([report]).
 * For the direct questions a connection to the A2DP service is opened as well
 * (`aid_media_at_start` says whether a stream was playing when it answered).
 *
 * No address is journaled: every line here is about the one selected device.
 *
 * The time of a line is the time the report reached the app. Not tried on the phone: whether
 * a report can be held back while the phone sleeps. The journal's two clocks that count with
 * and without sleep show it if it happens.
 *
 * Nothing in this class makes a sound. Everything in it runs on the main thread, except
 * [followStuckLink], which may be called from anywhere.
 */
class AidChannels(
    private val context: Context,
    private val journal: Journal,
    private val headsetLink: HeadsetLink,
    private val announcer: Announcer,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val audio = context.getSystemService(AudioManager::class.java)

    /**
     * Whether the reports of the Bluetooth stack arrive. Written on the main thread; read
     * from any thread for the first line of a day file.
     */
    @Volatile
    var watching = false
        private set
    private var missingPermissionJournaled = false

    /** When the media stream was reported playing; null while it is not, or not known to be. */
    private var mediaSince: Long? = null

    /** When the voice link that is up was reported connected; null while none is, or not known since when. */
    private var voiceSince: Long? = null

    /**
     * A session was busy, and the phone not in a call, at one of the reports about the voice
     * link that is coming up or up: the link is that session's.
     */
    private var voiceInSession = false

    /**
     * When the phone went into a call while the voice link was up or coming up; null if it
     * has not. From then on the link is the call's, whoever opened it.
     */
    private var voiceCallSince: Long? = null

    /** When the voice link was last reported disconnected, on the elapsed-realtime clock. */
    @Volatile
    private var voiceDownAt = Long.MIN_VALUE

    /** When the media stream was last reported closed; null if this process has not seen that. */
    private var mediaClosedAt: Long? = null

    /** When the voice link was last reported down; null if this process has not seen that. */
    private var voiceClosedAt: Long? = null

    /**
     * When the A2DP service, asked directly, said that a stream plays which no report has
     * announced: one that began before this process. For the screen only; no number counts it.
     */
    private var mediaFoundOpenAt: Long? = null

    /** The same for a voice link that was up when the process started. */
    private var voiceFoundOpenAt: Long? = null

    /** The looks at a channel that stays open ([ChannelWatch]); null while it is closed. */
    private var mediaLooks: Job? = null
    private var voiceLooks: Job? = null

    /** The A2DP service, for direct questions; null until it answers and after Bluetooth went off. */
    @Volatile
    private var a2dp: BluetoothA2dp? = null
    private var a2dpAsked = false

    /** The follow-up that is looking after a voice link right now, if any. */
    private val followUp = AtomicReference<Job?>(null)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                val adapterState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1)
                if (adapterState == BluetoothAdapter.STATE_TURNING_OFF || adapterState == BluetoothAdapter.STATE_OFF) {
                    closeUnreported("bluetooth_off", media = true, voice = true)
                }
                return
            }
            val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            if (!headsetLink.store.isSelected(device)) return
            val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
            when (intent.action) {
                BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED -> onMediaStream(state)
                BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED ->
                    onVoiceLink(state, intent.getIntExtra(BluetoothProfile.EXTRA_PREVIOUS_STATE, -1))
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> onProfile("media", state)
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> onProfile("handsfree", state)
            }
        }
    }

    /** Call once at process start, after the request for the hands-free service. */
    fun start() {
        val since = SystemClock.elapsedRealtime()
        watch("process_start")
        // A call that comes in during a session can take over the link that is up without a
        // report about the link in between (read from the Android 17 source; which way this
        // phone goes is not known). The change of the audio mode is the only sign of it.
        // Needs no permission and is never taken back, like the receiver.
        audio.addOnModeChangedListener(context.mainExecutor) { mode ->
            if (voiceSince != null) noteCall(mode, SystemClock.elapsedRealtime())
        }
        scope.launch {
            val headset = headsetLink.ready.filterNotNull().first()
            // The hands-free service only answers to holders of the permission: this is the
            // moment the receiver can be registered if it could not be at process start.
            watch("hfp_proxy_ready")
            val voiceLink = withContext(Dispatchers.Default) { voiceLinkUp(headset) }
            // up before this process looked, since nobody knows when: for the screen only
            if (voiceLink == true && voiceSince == null) voiceFoundOpenAt = SystemClock.elapsedRealtime()
            journal.log(
                "aid_channels_at_start",
                mapOf(
                    "voiceLink" to voiceLink,
                    "session" to SessionService.busy,
                    "mode" to modeWord(audio.mode),
                    // long if Bluetooth was off or the permission came later
                    "waitedMs" to SystemClock.elapsedRealtime() - since,
                ),
            )
        }
    }

    /**
     * The app came onto the screen. Nothing tells an app that a permission was granted in
     * Android's settings, so this is where it is noticed, like for the listener service.
     */
    fun onScreen() {
        // does nothing if the service was asked for before, or without the permission
        headsetLink.connect()
        watch("on_screen")
    }

    private fun watch(at: String) {
        if (watching) return
        if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            // once: the journal must show that the channel lines are missing, and why
            if (!missingPermissionJournaled) journal.log("aid_channels_no_permission", mapOf("at" to at))
            missingPermissionJournaled = true
            return
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        try {
            // Exported: the sender is the Bluetooth app, not the system uid. With
            // RECEIVER_NOT_EXPORTED Android would drop both reports without a word.
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            watching = true
            journal.log("aid_channels_watching", mapOf("at" to at))
            askA2dp()
        } catch (e: Exception) {
            journal.log("aid_channels_error", mapOf("at" to at, "exception" to e.toString()))
        }
    }

    private fun onMediaStream(state: Int) {
        val now = SystemClock.elapsedRealtime()
        val fields = LinkedHashMap<String, Any?>()
        when (state) {
            BluetoothA2dp.STATE_PLAYING -> {
                fields[JournalNames.STATE] = "playing"
                // Also if a start is known already: Android reports "playing" only for a
                // stream that was not, so the stop in between was lost and this start is
                // the one the next stop belongs to.
                mediaSince = now
                mediaFoundOpenAt = null
                mediaLooks?.cancel()
                mediaLooks = looks(MEDIA, now)
            }
            BluetoothA2dp.STATE_NOT_PLAYING -> {
                val since = mediaSince
                if (since == null) {
                    // No start was seen, so this is not the end of a stream anybody saw.
                    // Android sends this report every time the hearing aid's media profile
                    // connects ("upon connected, the audio starts out as stopped",
                    // A2dpStateMachine in the Android 17 source), and says "previous state:
                    // playing" then too. The end of a stream that began before this process
                    // looks the same. A word of its own, so that nobody counts it as a stream.
                    fields[JournalNames.STATE] = "not_playing"
                } else {
                    fields[JournalNames.STATE] = JournalNames.STATE_STOPPED
                    fields[JournalNames.ON_MS] = now - since
                }
                mediaSince = null
                mediaFoundOpenAt = null
                mediaClosedAt = now
                mediaLooks?.cancel()
                mediaLooks = null
            }
            else -> fields[JournalNames.STATE] = state.toString()
        }
        val reason = announcer.playing ?: announcer.lastEnded?.takeIf { now - it.elapsedMs <= ANNOUNCE_TAIL_MS }?.reason
        fields[JournalNames.ANNOUNCING] = reason != null
        if (reason != null) fields["announceReason"] = reason
        fields["players"] = players()
        journal.log(JournalNames.AID_MEDIA_STREAM, fields)
    }

    /**
     * @param previous the state before, as Android reports it with every change. It tells a
     * new link from a second report about the same one, which the state alone cannot.
     */
    private fun onVoiceLink(state: Int, previous: Int) {
        val now = SystemClock.elapsedRealtime()
        val mode = audio.mode
        val fields = LinkedHashMap<String, Any?>()
        when (state) {
            BluetoothHeadset.STATE_AUDIO_CONNECTING, BluetoothHeadset.STATE_AUDIO_CONNECTED -> {
                // A link begins here. Whatever is still remembered belongs to a link whose
                // end was never reported (the Bluetooth process died, say) and must not
                // lend its start or its session to this one.
                if (previous == BluetoothHeadset.STATE_AUDIO_DISCONNECTED) forgetVoiceLink()
                noteCall(mode, now)
                // Not for a link that comes up in a call. A call that comes in during a
                // session ends it, and the link for the ringing can be on its way while
                // the session is still closing and the service still busy.
                val session = SessionService.busy && voiceCallSince == null
                voiceInSession = voiceInSession || session
                fields[JournalNames.SESSION] = session
                if (state == BluetoothHeadset.STATE_AUDIO_CONNECTING) {
                    fields[JournalNames.STATE] = JournalNames.STATE_CONNECTING
                } else {
                    fields[JournalNames.STATE] = JournalNames.STATE_CONNECTED
                    if (previous == BluetoothHeadset.STATE_AUDIO_CONNECTED) {
                        // "Connected" after "connected": Android did not get the audio
                        // closed and says so this way (HeadsetStateMachine in the Android 17
                        // source: back from AudioDisconnecting to AudioOn, or a failed
                        // disconnect). The link was up all the time, so the start stays. A
                        // clock that began anew here would leave out the time the link was
                        // stuck, which is the time this class is there to show.
                        fields["repeated"] = true
                    } else {
                        voiceSince = now
                        voiceFoundOpenAt = null
                        voiceLooks?.cancel()
                        voiceLooks = looks(VOICE, now)
                    }
                }
            }
            BluetoothHeadset.STATE_AUDIO_DISCONNECTED -> {
                if (previous == BluetoothHeadset.STATE_AUDIO_DISCONNECTED) {
                    // "Disconnected" after "disconnected" is not the end of a link: by the
                    // same source Android reports an attempt that was refused or failed at
                    // once this way. A word of its own, so that nobody counts an opening.
                    fields[JournalNames.STATE] = JournalNames.STATE_NOT_CONNECTED
                } else {
                    fields[JournalNames.STATE] = JournalNames.STATE_DISCONNECTED
                    val since = voiceSince
                    if (since != null) {
                        fields[JournalNames.ON_MS] = now - since
                        voiceCallSince?.let { fields[JournalNames.CALL_MS] = now - maxOf(it, since) }
                    }
                }
                fields[JournalNames.SESSION] = voiceInSession || (SessionService.busy && voiceCallSince == null)
                forgetVoiceLink()
                // for the follow-up, either way: Android says that no link is up now
                voiceDownAt = now
                voiceClosedAt = now
            }
            else -> {
                fields[JournalNames.STATE] = state.toString()
                fields[JournalNames.SESSION] = SessionService.busy
            }
        }
        fields["mode"] = modeWord(mode)
        journal.log(JournalNames.HFP_AUDIO_STATE, fields)
    }

    private fun forgetVoiceLink() {
        voiceSince = null
        voiceInSession = false
        voiceCallSince = null
        voiceFoundOpenAt = null
        voiceLooks?.cancel()
        voiceLooks = null
    }

    /** The hearing aid's media or hands-free profile connected or disconnected. */
    private fun onProfile(profile: String, state: Int) {
        val word = when (state) {
            BluetoothProfile.STATE_CONNECTED -> "connected"
            BluetoothProfile.STATE_CONNECTING -> "connecting"
            BluetoothProfile.STATE_DISCONNECTING -> "disconnecting"
            BluetoothProfile.STATE_DISCONNECTED -> "disconnected"
            else -> state.toString()
        }
        journal.log("aid_profile", mapOf("profile" to profile, JournalNames.STATE to word))
        if (state == BluetoothProfile.STATE_DISCONNECTED) {
            closeUnreported("profile_disconnected", media = profile == "media", voice = profile == "handsfree")
        }
    }

    /**
     * Closes in the books a channel that cannot be open any more although its end was never
     * reported, with the usual closing line and how the app knows ([seen]). Without this a
     * voice link that was up when Bluetooth was switched off stayed "connected" for good
     * (seen in the journal of 4 December 2026), and the screen would call it open for hours.
     */
    private fun closeUnreported(seen: String, media: Boolean, voice: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (seen == "bluetooth_off") a2dp = null
        if (media) {
            mediaSince?.let { since ->
                journal.log(
                    JournalNames.AID_MEDIA_STREAM,
                    mapOf(
                        JournalNames.STATE to JournalNames.STATE_STOPPED,
                        JournalNames.ON_MS to now - since,
                        JournalNames.ANNOUNCING to (announcer.playing != null),
                        "seen" to seen,
                    ),
                )
                mediaClosedAt = now
            }
            mediaSince = null
            mediaFoundOpenAt = null
            mediaLooks?.cancel()
            mediaLooks = null
        }
        if (voice) {
            voiceSince?.let { since ->
                val fields = LinkedHashMap<String, Any?>()
                fields[JournalNames.STATE] = JournalNames.STATE_DISCONNECTED
                fields[JournalNames.ON_MS] = now - since
                voiceCallSince?.let { fields[JournalNames.CALL_MS] = now - maxOf(it, since) }
                fields[JournalNames.SESSION] = voiceInSession
                fields["mode"] = modeWord(audio.mode)
                fields["seen"] = seen
                journal.log(JournalNames.HFP_AUDIO_STATE, fields)
                voiceDownAt = now
                voiceClosedAt = now
            }
            forgetVoiceLink()
        }
    }

    /**
     * Looks at a channel for as long as it stays open ([ChannelWatch.nextLookMs]). The job is
     * cancelled by the report that closes the channel.
     */
    private fun looks(channel: String, since: Long): Job = scope.launch {
        while (true) {
            val next = ChannelWatch.nextLookMs(SystemClock.elapsedRealtime() - since)
            delay(since + next - SystemClock.elapsedRealtime())
            val now = SystemClock.elapsedRealtime()
            val truth = asked()
            val fields = LinkedHashMap<String, Any?>()
            fields["channel"] = channel
            fields["openMs"] = now - since
            fields.putAll(about(now, truth, mediaOpen = channel == MEDIA))
            journal.log("aid_channel_open", fields)
            // the service says the channel is closed: its end was never reported
            if (channel == MEDIA && truth.a2dpPlaying == false) closeUnreported("asked", media = true, voice = false)
            if (channel == VOICE && truth.hfpAudio == false) closeUnreported("asked", media = false, voice = true)
        }
    }

    /** What the Bluetooth services answer when asked directly; null where nobody can be asked. */
    private class Asked(val a2dpPlaying: Boolean?, val a2dpConnected: Boolean?, val hfpAudio: Boolean?, val hfpConnected: Boolean?)

    @SuppressLint("MissingPermission")
    private fun asked(): Asked {
        val media = a2dp
        val mediaAid = media?.let { service -> runCatching { service.connectedDevices.firstOrNull { headsetLink.store.isSelected(it) } }.getOrNull() }
        val headset = headsetLink.current()
        val voiceAid = headset?.let { runCatching { headsetLink.hearingAid(it) }.getOrNull() }
        return Asked(
            a2dpPlaying = if (media == null) null else mediaAid?.let { runCatching { media.isA2dpPlaying(it) }.getOrNull() } ?: false,
            a2dpConnected = if (media == null) null else mediaAid != null,
            hfpAudio = if (headset == null) null else voiceAid?.let { runCatching { headset.isAudioConnected(it) }.getOrNull() } ?: false,
            hfpConnected = if (headset == null) null else voiceAid != null,
        )
    }

    /**
     * What the phone knows about its sound right now, for a look and for a report.
     *
     * @param mediaOpen whether the media stream is open: only then `nobodyPlays` says anything
     */
    private fun about(now: Long, truth: Asked, mediaOpen: Boolean): Map<String, Any?> {
        val players = players()
        val ended = announcer.lastEnded
        val endedAgo = ended?.let { now - it.elapsedMs }
        val fields = LinkedHashMap<String, Any?>()
        fields["players"] = players
        if (mediaOpen) fields["nobodyPlays"] = ChannelWatch.nobodyPlays(announcer.playing != null, endedAgo, players.size)
        fields[JournalNames.ANNOUNCING] = announcer.playing != null
        if (ended != null) {
            fields["lastAnnouncement"] = ended.reason
            fields["lastAnnouncementAgoMs"] = endedAgo
        }
        fields[JournalNames.SESSION] = SessionService.busy
        fields["mode"] = modeWord(audio.mode)
        fields["musicActive"] = audio.isMusicActive
        fields["a2dpPlaying"] = truth.a2dpPlaying
        fields["a2dpConnected"] = truth.a2dpConnected
        fields["hfpAudio"] = truth.hfpAudio
        fields["hfpConnected"] = truth.hfpConnected
        return fields
    }

    /** What Android lists as playing right now, by usage; this app's own players included. */
    private fun players(): List<String> =
        runCatching { audio.activePlaybackConfigurations.map { usageWord(it.audioAttributes.usage) } }.getOrDefault(emptyList())

    /**
     * The two channels as the phone sees them right now, for the screen. Asks the hands-free
     * service whether the hearing aid is connected and Android what plays; main thread.
     */
    fun now(): ChannelNow {
        val now = SystemClock.elapsedRealtime()
        val own = announcer.playing ?: announcer.lastEnded?.takeIf { now - it.elapsedMs <= ANNOUNCE_TAIL_MS }?.reason
        val mediaOpen = mediaSince ?: mediaFoundOpenAt
        val voiceOpen = voiceSince ?: voiceFoundOpenAt
        return ChannelNow(
            watching = watching,
            aidConnected = if (headsetLink.current() == null) null else headsetLink.hearingAidConnected(),
            mediaOpenMs = mediaOpen?.let { now - it },
            mediaOwn = own,
            players = if (mediaOpen != null) players() else emptyList(),
            voiceOpenMs = voiceOpen?.let { now - it },
            voiceOwner = when {
                voiceCallSince != null || InputRouter.isCall(audio.mode) -> ChannelNow.VoiceOwner.CALL
                voiceInSession || SessionService.busy -> ChannelNow.VoiceOwner.SESSION
                else -> ChannelNow.VoiceOwner.OTHER
            },
            mediaClosedMs = mediaClosedAt?.let { now - it },
            voiceClosedMs = voiceClosedAt?.let { now - it },
        )
    }

    /**
     * Writes down everything the phone knows about the two channels at this moment
     * (`aid_report`) and returns it. For the moment the owner hears nothing: the line says
     * whether the phone still holds a channel open, since when, who plays, and what the
     * Bluetooth services answer when asked directly. Main thread.
     *
     * @param origin who asked: the screen or a command
     */
    fun report(origin: String): ChannelNow {
        val now = SystemClock.elapsedRealtime()
        val state = now()
        val fields = LinkedHashMap<String, Any?>()
        fields["origin"] = origin
        fields["watching"] = state.watching
        fields["aidConnected"] = state.aidConnected
        fields["mediaOpen"] = state.mediaOpenMs != null
        state.mediaOpenMs?.let { fields["mediaOpenMs"] = it }
        state.mediaClosedMs?.let { fields["mediaClosedAgoMs"] = it }
        fields["voiceOpen"] = state.voiceOpenMs != null
        state.voiceOpenMs?.let {
            fields["voiceOpenMs"] = it
            fields["voiceOwner"] = state.voiceOwner.word
        }
        state.voiceClosedMs?.let { fields["voiceClosedAgoMs"] = it }
        fields.putAll(about(now, asked(), mediaOpen = state.mediaOpenMs != null))
        journal.log("aid_report", fields)
        return state
    }

    /** Asks for the A2DP service once the permission is there; the answer comes later, or never without Bluetooth. */
    private fun askA2dp() {
        if (a2dpAsked) return
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        a2dpAsked = runCatching {
            adapter.getProfileProxy(
                context,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, service: BluetoothProfile) {
                        a2dp = service as? BluetoothA2dp
                        val truth = asked()
                        if (truth.a2dpPlaying == true && mediaSince == null) mediaFoundOpenAt = SystemClock.elapsedRealtime()
                        journal.log("aid_media_at_start", mapOf("playing" to truth.a2dpPlaying, "connected" to truth.a2dpConnected))
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        a2dp = null
                    }
                },
                BluetoothProfile.A2DP,
            )
        }.getOrDefault(false)
    }

    /** Remembers the moment the phone went into a call, ringing included, for the link that is up or coming up. */
    private fun noteCall(mode: Int, now: Long) {
        if (voiceCallSince == null && InputRouter.isCall(mode)) voiceCallSince = now
    }

    /**
     * A session has closed its voice link and the hands-free audio of the hearing aid was
     * still up when the session gave up waiting for it (`session_link_down down=false`).
     * While that audio is up the hearing aid stays in a streaming program (probably its phone
     * program; nobody has shown that for a voice-recognition link) instead of its hearing
     * program. So the app looks again, three times ([StuckVoiceLink.LOOKS_AFTER_MS]). A look
     * that finds the link still up and still the session's writes `aid_voice_link_stuck`,
     * and the first such look of a follow-up vibrates. What a look does is decided by
     * [StuckVoiceLink.FollowUp]; it never touches a link that the session did not open.
     *
     * Only one look of a follow-up may stop voice recognition once more, and only if the
     * session's own stop was not taken (`action=stop_again`). What the stop can do, read
     * from the Android 17 source and not tried: it closes the audio only while Android has a
     * voice recognition marked as started, and every stop that reaches that mark clears it.
     * After a stop that Android took, a second one closes nothing and sends the hearing aid
     * an error result. An ordinary app has no stronger call, so in that case the line and
     * the vibration are all there is (`action=report_only`). By the same source Android
     * refuses a tap and every start of a voice recognition while the audio is up, so the
     * one stop cannot take away a tap that waits for its answer or end a recognition that
     * another app has started for another device.
     *
     * Every follow-up ends with one line: `aid_voice_link_follow_up` with the reason in
     * `end` (what the look found, `replaced` by the follow-up of a later session, or
     * `not_watching` if the reports about the link do not reach this class), or
     * `aid_voice_link_gave_up` if the third look still found the link up.
     *
     * It runs in this class's own scope and not in the session: the service must be free for
     * the next tap long before the last look. A wake lock of its own keeps the phone awake
     * for the looks, because the session's is released in a moment and the looks are timers.
     *
     * @param closingAtElapsedMs when the session began to close its link. A report that the
     * link went down at any moment from then on means it is not the session's any more.
     * @param sessionStopTaken what the session got when it stopped voice recognition, see
     * [AudioLink.voiceRecognitionStopped]
     */
    fun followStuckLink(closingAtElapsedMs: Long, sessionStopTaken: Boolean?) {
        val wakeLock = context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lara:link_follow_up")
            .apply { acquire(StuckVoiceLink.LOOKS_AFTER_MS.last() + FOLLOW_UP_WAKE_MARGIN_MS) }
        val job = scope.launch { follow(closingAtElapsedMs, sessionStopTaken) }
        // also when it is cancelled before its first line has run
        job.invokeOnCompletion { if (wakeLock.isHeld) wakeLock.release() }
        // One at a time: the newest session's. The one before it would only find out at its
        // next look that a session has been there since.
        followUp.getAndSet(job)?.takeIf { it.isActive }?.let {
            it.cancel()
            journal.log("aid_voice_link_follow_up", mapOf("end" to "replaced"))
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun follow(closingAtElapsedMs: Long, sessionStopTaken: Boolean?) {
        val since = SystemClock.elapsedRealtime()
        if (!watching) {
            // Without the reports nobody can say that the link which is up at a look is
            // still the session's, and then it is not this app's to stop. The link was up
            // a moment ago and nobody looks after it: shown as a problem on the screen.
            journal.log("aid_voice_link_follow_up", mapOf("end" to "not_watching", "problem" to "link_not_followed"))
            return
        }
        val looks = StuckVoiceLink.FollowUp(sessionStopTaken)
        for (afterMs in StuckVoiceLink.LOOKS_AFTER_MS) {
            delay(since + afterMs - SystemClock.elapsedRealtime())
            // One look runs on the main thread without a pause, from the questions to the
            // stop. A session is accepted on the main thread too ([SessionService.busy] is
            // set there), so none can begin between the question and the stop, and the stop
            // can never hit the link of a session that has just started.
            val headset = headsetLink.current()
            val aid = headset?.let { runCatching { headsetLink.hearingAid(it) }.getOrNull() }
            val connected =
                if (headset != null && aid != null) runCatching { headset.isAudioConnected(aid) }.getOrNull() else null
            val step = looks.look(
                sessionBusy = SessionService.busy,
                phoneCall = InputRouter.isCall(audio.mode),
                disconnectSeen = voiceDownAt >= closingAtElapsedMs,
                audioConnected = connected,
                // false also for a link that was up before the session began: another
                // app's audio on the hearing aid, which the session found and left there
                cameUpInSession = voiceInSession,
            )
            val fields = mapOf("look" to step.number, "afterMs" to SystemClock.elapsedRealtime() - since)
            if (!step.look.stuck || headset == null || aid == null) {
                journal.log("aid_voice_link_follow_up", fields + mapOf("end" to step.look.word, "voiceLink" to connected))
                return
            }
            val stopped = if (step.look == StuckVoiceLink.Look.STOP_AGAIN) {
                runCatching { headset.stopVoiceRecognition(aid) }.getOrDefault(false)
            } else {
                null
            }
            journal.log(
                "aid_voice_link_stuck",
                fields + mapOf("action" to step.look.word, "sessionStop" to sessionStopTaken, "voiceRecognitionStopped" to stopped),
            )
            // Nothing may be played here: no link of this app is open. Like every failure
            // outside a link, it is signalled by vibration, once for the whole follow-up.
            if (step.signal) AudioLink.vibrateFailure(context)
            if (step.gaveUp) {
                journal.log("aid_voice_link_gave_up", mapOf("looks" to step.number))
                return
            }
        }
    }

    /** Whether the hands-free audio of the selected hearing aid is up; null if the aid is not connected. */
    @SuppressLint("MissingPermission")
    private fun voiceLinkUp(headset: BluetoothHeadset): Boolean? =
        runCatching { headsetLink.hearingAid(headset)?.let(headset::isAudioConnected) }.getOrNull()

    private companion object {
        /**
         * How long after its end an announcement still counts as the reason for a report
         * about the media stream. By the Android 17 source the stream is suspended 3 s after
         * the last sound; the fourth second is for the report to arrive.
         */
        const val ANNOUNCE_TAIL_MS = 4_000L

        /** How much longer than the last look the follow-up's wake lock lasts at most. */
        const val FOLLOW_UP_WAKE_MARGIN_MS = 5_000L

        /** The two channels by the names the journal uses for them. */
        const val MEDIA = "media"
        const val VOICE = "voice"
    }
}

/** Android's usage of a player as a word for the journal; one this build does not know as its number. */
internal fun usageWord(usage: Int): String = when (usage) {
    AudioAttributes.USAGE_MEDIA -> "media"
    AudioAttributes.USAGE_GAME -> "game"
    AudioAttributes.USAGE_ASSISTANCE_SONIFICATION -> "sonification"
    AudioAttributes.USAGE_NOTIFICATION, AudioAttributes.USAGE_NOTIFICATION_EVENT -> "notification"
    AudioAttributes.USAGE_NOTIFICATION_RINGTONE -> "ringtone"
    AudioAttributes.USAGE_ALARM -> "alarm"
    AudioAttributes.USAGE_VOICE_COMMUNICATION, AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING -> "voice_communication"
    AudioAttributes.USAGE_ASSISTANT -> "assistant"
    AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE -> "navigation"
    AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY -> "accessibility"
    else -> "usage_$usage"
}

/** `AudioManager.mode` as a word for the journal; a mode this build does not know as its number. */
internal fun modeWord(mode: Int): String = when (mode) {
    AudioManager.MODE_NORMAL -> "normal"
    AudioManager.MODE_RINGTONE -> "ringtone"
    AudioManager.MODE_IN_CALL -> "in_call"
    AudioManager.MODE_IN_COMMUNICATION -> "in_communication"
    AudioManager.MODE_CALL_SCREENING -> "call_screening"
    AudioManager.MODE_CALL_REDIRECT -> "call_redirect"
    AudioManager.MODE_COMMUNICATION_REDIRECT -> "communication_redirect"
    else -> mode.toString()
}
