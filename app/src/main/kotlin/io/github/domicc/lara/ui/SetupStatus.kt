package io.github.domicc.lara.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.SystemClock
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.assistant.LaraVoiceInteractionService
import io.github.domicc.lara.core.screen.ScreenWords
import io.github.domicc.lara.core.screen.SetupFacts
import io.github.domicc.lara.core.screen.StartFacts
import io.github.domicc.lara.journal.DeviceState
import io.github.domicc.lara.shelly.ListenerService
import io.github.domicc.lara.speech.PromptCache
import io.github.domicc.lara.trigger.VoiceCommandActivity

/**
 * Reads from Android and from the app what the setup checklist is made of. Only reads: the
 * words and the colours of the eight rows are made in `core` (`Checklist`), with tests.
 * Cheap enough to call every second.
 */
object SetupStatus {

    val runtimePermissions = arrayOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.POST_NOTIFICATIONS,
    )

    fun read(context: Context): SetupFacts {
        val app = LaraApp.instance
        val voiceKey = voiceKey(context)
        val enrolled = app.shellyStore.remote.value
        val made = app.prompts.status.value
        return SetupFacts(
            permissions = runtimePermissions.asList(),
            missing = runtimePermissions.filter { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED },
            roleHeld = DeviceState.holdsAssistantRole(context),
            serviceBound = LaraVoiceInteractionService.ready,
            voiceKey = voiceKey.first,
            voiceKeyApp = voiceKey.second,
            aid = app.hearingAid.address?.let { StartFacts.Aid(app.hearingAid.name ?: "?", app.headset.hearingAidConnected()) },
            batteryExempt = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName),
            remote = enrolled?.let { remote ->
                StartFacts.Remote(
                    ScreenWords.shortAddress(remote.address),
                    app.shelly.lastPressElapsedMs?.let { SystemClock.elapsedRealtime() - it },
                )
            },
            listener = StartFacts.Listener(ListenerService.running, ListenerService.status, ListenerService.sessionOpen),
            phrases = StartFacts.Phrases(
                made.ready,
                made.total,
                when (made.state) {
                    PromptCache.State.IDLE -> StartFacts.Phrases.State.IDLE
                    PromptCache.State.WARMING -> StartFacts.Phrases.State.WARMING
                    PromptCache.State.FAILED -> StartFacts.Phrases.State.FAILED
                },
                made.problem,
            ),
        )
    }

    /** Which app Android would start for the hearing-aid tap right now, and for another app its package. */
    private fun voiceKey(context: Context): Pair<SetupFacts.VoiceKey, String?> {
        val resolved = context.packageManager
            .resolveActivity(Intent(Intent.ACTION_VOICE_COMMAND), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo
        val ours = ComponentName(context, VoiceCommandActivity::class.java)
        return when {
            resolved == null -> SetupFacts.VoiceKey.NOBODY to null
            resolved.packageName == ours.packageName && resolved.name == ours.className -> SetupFacts.VoiceKey.LARA to null
            // Android's own chooser: no app is the default
            resolved.packageName == "android" -> SetupFacts.VoiceKey.NO_DEFAULT to null
            else -> SetupFacts.VoiceKey.OTHER to resolved.packageName
        }
    }
}
