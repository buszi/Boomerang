package io.buszi.boomerang

import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import io.buszi.boomerang.compose.CatchBoomerangLifecycleEffect
import io.buszi.boomerang.compose.CatchEventBoomerangLifecycleEffect
import io.buszi.boomerang.compose.LocalBoomerangStore
import io.buszi.boomerang.compose.serialization.kotlinx.ConsumeSerializableLifecycleEffect
import io.buszi.boomerang.core.boomerangOf
import io.buszi.boomerang.serialization.kotlinx.storeValue
import kotlinx.serialization.Serializable

/*
 * The classic flow: Home opens Intermediate, which opens Result. Result stores a value and goes back, and Home catches
 * it when it is visible again. Intermediate can drop the value, take it for itself, forward it, or recreate the app
 * while the value waits in the store.
 */

@Serializable
internal data object BackStackHome

@Serializable
internal data object BackStackIntermediate

@Serializable
internal data object BackStackResult

/** A result with nested objects and lists, to show the kotlinx.serialization support. */
@Serializable
data class SerializableResult(
    val name: String,
    val age: Int,
    val ids: List<Long>,
    val metadata: Metadata,
    val users: List<User>,
) {
    @Serializable
    data class Metadata(val states: List<String>)

    @Serializable
    data class User(val id: Long)
}

internal const val HOME_KEY = "home"
internal const val HOME_EVENT_KEY = "home_event"
const val RESULT_TEXT = "Result from result screen"
internal val SERIALIZABLE_RESULT = SerializableResult(
    name = "Serializable name",
    age = 10,
    ids = listOf(1, 2, 3),
    metadata = SerializableResult.Metadata(states = listOf("A", "B", "C")),
    users = listOf(SerializableResult.User(1), SerializableResult.User(2)),
)

@Composable
internal fun BackStackHomeScreen(navController: NavController) {
    var result by rememberSaveable { mutableStateOf<String?>(null) }
    var eventCount by rememberSaveable { mutableStateOf(0) }
    var serializableItem by rememberSaveable { mutableStateOf<String?>(null) }

    // Caught on ON_START, so when this screen is visible again after Result goes back
    CatchBoomerangLifecycleEffect(HOME_KEY) { boomerang ->
        result = boomerang.getString("result")
        true
    }
    CatchEventBoomerangLifecycleEffect(HOME_EVENT_KEY) {
        eventCount++
    }
    // Keyed by the type, so Result doesn't need to know a key
    ConsumeSerializableLifecycleEffect<SerializableResult> { item ->
        serializableItem = item.toString()
    }

    ScreenColumn {
        ScreenTitle("Home Screen", navController)
        Text(text = "Current result: ${result ?: "No result yet"}")
        Text(text = "Events received: $eventCount")
        Text(text = "Serializable item: ${serializableItem ?: "No item yet"}")
        HorizontalDivider()
        Button(onClick = { navController.navigate(BackStackIntermediate) }) {
            Text(text = "Navigate to Intermediate Screen")
        }
        Button(onClick = { result = null; eventCount = 0; serializableItem = null }) {
            Text(text = "Clear")
        }
    }
}

@Composable
internal fun BackStackIntermediateScreen(navController: NavController, recreateApp: () -> Unit) {
    val store = LocalBoomerangStore.current
    var takenValue by rememberSaveable { mutableStateOf<String?>(null) }
    var forwardToHome by rememberSaveable { mutableStateOf(false) }

    // Forwarding: catch Result's value on the way back and store a changed one under the same key for Home.
    // The catcher stores the value itself, and Boomerang keeps it for Home instead of removing it.
    CatchBoomerangLifecycleEffect(HOME_KEY) { boomerang ->
        if (!forwardToHome) return@CatchBoomerangLifecycleEffect false
        store.storeValue(HOME_KEY, boomerangOf("result" to "${boomerang.getString("result")} (forwarded)"))
        true
    }

    ScreenColumn {
        ScreenTitle("Intermediate Screen", navController)
        Text(text = "Taken value: ${takenValue ?: "No value"}")
        HorizontalDivider()
        Button(onClick = { navController.navigate(BackStackResult) }) {
            Text(text = "Continue to Result Screen")
        }
        Button(onClick = { forwardToHome = !forwardToHome }) {
            Text(text = if (forwardToHome) "Forwarding to Home: on" else "Forwarding to Home: off")
        }
        Button(onClick = { store.dropValue(HOME_KEY) }) {
            Text(text = "Drop Home Result")
        }
        Button(onClick = {
            // Take the value for this screen, so Home doesn't get it
            store.tryConsumeValue(HOME_KEY) { boomerang ->
                takenValue = boomerang.getString("result")
                true
            }
        }) {
            Text(text = "Take Value")
        }
        Button(onClick = recreateApp) {
            Text(text = "Recreate Activity (Config Change)")
        }
    }
}

@Composable
internal fun BackStackResultScreen(navController: NavController) {
    val store = LocalBoomerangStore.current
    ScreenColumn {
        ScreenTitle("Result Screen", navController)
        HorizontalDivider()
        Button(onClick = {
            store.storeValue(HOME_KEY, boomerangOf("result" to RESULT_TEXT))
            navController.popBackStack()
        }) {
            Text(text = "Store Result and Return")
        }
        Button(onClick = {
            store.storeEvent(HOME_EVENT_KEY)
            navController.popBackStack()
        }) {
            Text(text = "Trigger Event and Return")
        }
        Button(onClick = {
            store.storeValue(SERIALIZABLE_RESULT)
            navController.popBackStack()
        }) {
            Text(text = "Store Serializable Result and Return")
        }
    }
}
