package io.github.domicc.lara.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.SoundEffectOnInteraction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.ui.kit.DialogFrame
import io.github.domicc.lara.ui.kit.Hairline
import io.github.domicc.lara.ui.kit.LaraButton
import io.github.domicc.lara.ui.kit.StatusChip
import io.github.domicc.lara.ui.theme.LaraGrid

/**
 * One connected hands-free device in the choice of the hearing aid.
 *
 * @param key what [HearingAidChoice]'s `onChoose` is called with; the app passes the address,
 * which the dialog never shows
 * @param chosen this is the device the app plays into today
 */
data class AidOption(val key: String, val name: String, val chosen: Boolean)

/**
 * The owner says which of the connected hands-free devices is the hearing aid. Everything
 * audible depends on this one choice, so it is made by hand and never guessed.
 *
 * @param onClose called when the dialog goes away, with or without a choice
 */
@Composable
fun HearingAidDialog(onClose: () -> Unit) {
    val app = LaraApp.instance
    val chosen = app.hearingAid.address
    val devices = app.headset.connectedDevices()
    HearingAidChoice(
        options = devices.map { (address, name) -> AidOption(address, name, address.equals(chosen, ignoreCase = true)) },
        onChoose = { address ->
            val name = devices.firstOrNull { it.first == address }?.second
            app.hearingAid.select(address, name)
            app.journal.log("hearing_aid_selected", mapOf("name" to name))
            onClose()
        },
        onClose = onClose,
    )
}

/**
 * The dialog "Welches Gerät ist das Hörgerät?": the connected hands-free devices as rows
 * between hairlines, the one that is chosen today marked with a chip, and "Abbrechen". A tap
 * on a row chooses and closes. No touch in it clicks, as nowhere in the app.
 */
@Composable
fun HearingAidChoice(options: List<AidOption>, onChoose: (String) -> Unit, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // as wide as the screen allows, with the grid's margin: Android's own width is narrower than the page behind it
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // A dialog is a window of its own, and Compose hands every window its own click sound:
        // the "no click" of the root does not reach in here (read from the Compose library,
        // not tried on the phone). A click would go into the hearing aid like every sound.
        SoundEffectOnInteraction(enabled = false) {
            Box(Modifier.fillMaxWidth().padding(horizontal = LaraGrid.margin, vertical = 24.dp), contentAlignment = Alignment.Center) {
                DialogFrame(
                    "Welches Gerät ist das Hörgerät?",
                    Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    text = "Nur an dieses Gerät gehen Töne, Ansagen und Sitzungen. Angezeigt werden die gerade verbundenen Freisprech-Geräte.",
                ) {
                    Hairline()
                    if (options.isEmpty()) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.CenterStart) {
                            Text("Kein Freisprech-Gerät verbunden.", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                        }
                        Hairline()
                    }
                    options.forEach { option ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable(onClickLabel = "als Hörgerät wählen", role = Role.Button) { onChoose(option.key) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(option.name, modifier = Modifier.weight(1f), color = scheme.onSurface, style = MaterialTheme.typography.titleMedium)
                            if (option.chosen) {
                                Spacer(Modifier.width(12.dp))
                                StatusChip("Gewählt")
                            }
                        }
                        Hairline()
                    }
                    Spacer(Modifier.height(20.dp))
                    LaraButton("Abbrechen", onClose, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
