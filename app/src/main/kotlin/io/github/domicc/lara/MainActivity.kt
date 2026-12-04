package io.github.domicc.lara

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.domicc.lara.shelly.ListenerService
import io.github.domicc.lara.ui.LaraScreen
import io.github.domicc.lara.ui.theme.LaraTheme

/**
 * The app's one activity. What it shows is [LaraScreen]: four places in a menu, in the look
 * of [LaraTheme].
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The first run takes the speech engine some seconds; the owner is looking at the
        // screen now, not waiting for a phrase in the hearing aid.
        LaraApp.instance.prompts.warm("main_activity")
        // The screen is drawn from edge to edge; top bar and menu keep clear of the system's
        // bars themselves.
        enableEdgeToEdge()
        // After the call above, which switches it on: behind a bar with three buttons Android
        // would lay a veil over the menu's lower edge.
        window.isNavigationBarContrastEnforced = false
        setContent {
            LaraTheme { LaraScreen(lifecycle) }
        }
    }

    /**
     * The one place from which the listener can be started before the app is the assistant.
     * Every time the app comes onto the screen, not only when the activity is created: the
     * permission the listener needs may have been granted in Android's settings in the
     * meantime, and nothing tells the app about that. Costs one journal line if it runs.
     * The same goes for the permission to read the calendar, and for the watch of the sound
     * channels to the hearing aid, which needs the permission for nearby devices too. And the
     * journal gets the state of the volumes the owner is about to look at.
     */
    override fun onStart() {
        super.onStart()
        ListenerService.start(this, "main_activity")
        LaraApp.instance.calendar.onScreen()
        LaraApp.instance.channels.onScreen()
        LaraApp.instance.volume.onScreen()
    }
}
