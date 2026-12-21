package io.buszi.boomerang

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController
import io.buszi.boomerang.compose.CatchBoomerangLifecycleEffect
import io.buszi.boomerang.compose.LocalBoomerangStore
import io.buszi.boomerang.core.boomerangOf
import kotlinx.serialization.Serializable

/*
 * A dialog destination over a screen. While a dialog destination is shown, the screen under it stays visible but goes
 * from RESUMED down to STARTED. The dialog stores the same color for two catchers on the screen: one catching on
 * ON_START, one on ON_RESUME.
 *
 * - With the observable store the ON_START catcher gets it while the dialog is still open, because the screen is
 *   STARTED. The ON_RESUME catcher waits until the dialog closes.
 * - With a plain store only the ON_RESUME catcher gets it, when the dialog closes. ON_START doesn't happen again, so
 *   the ON_START catcher's value waits in the store until the screen is started the next time.
 */

@Serializable
internal data object DialogHost

@Serializable
internal data object ColorDialog

internal const val COLOR_ON_START_KEY = "color_on_start"
internal const val COLOR_ON_RESUME_KEY = "color_on_resume"
internal val DIALOG_COLORS = listOf("Red", "Blue")

@Composable
internal fun DialogHostScreen(navController: NavController) {
    var onStartColor by rememberSaveable { mutableStateOf<String?>(null) }
    var onResumeColor by rememberSaveable { mutableStateOf<String?>(null) }

    CatchBoomerangLifecycleEffect(COLOR_ON_START_KEY) { boomerang ->
        onStartColor = boomerang.getString("color")
        true
    }
    CatchBoomerangLifecycleEffect(COLOR_ON_RESUME_KEY, Lifecycle.Event.ON_RESUME) { boomerang ->
        onResumeColor = boomerang.getString("color")
        true
    }

    ScreenColumn {
        ScreenTitle("Dialog over a screen", navController)
        Text(text = "Caught on ON_START: ${onStartColor ?: "nothing yet"}")
        Text(text = "Caught on ON_RESUME: ${onResumeColor ?: "nothing yet"}")
        Button(onClick = { navController.navigate(ColorDialog) }) {
            Text(text = "Open color dialog")
        }
    }
}

@Composable
internal fun ColorDialogContent(navController: NavController) {
    val store = LocalBoomerangStore.current
    Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
        ScreenColumn {
            Text(text = "Pick a color", style = MaterialTheme.typography.titleLarge)
            DIALOG_COLORS.forEach { color ->
                OutlinedButton(onClick = {
                    // The dialog stays open, so the screen under it stays visible
                    store.storeValue(COLOR_ON_START_KEY, boomerangOf("color" to color))
                    store.storeValue(COLOR_ON_RESUME_KEY, boomerangOf("color" to color))
                }) {
                    Text(text = "Send $color")
                }
            }
            Button(onClick = { navController.popBackStack() }) {
                Text(text = "Close dialog")
            }
        }
    }
}
