package io.buszi.boomerang

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import io.buszi.boomerang.compose.CompositionHostedBoomerangStoreScope
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import kotlinx.serialization.Serializable

/**
 * The Compose sample app. It runs on Android, iOS and Desktop, and the UI tests in `commonTest` drive it.
 *
 * The menu has a switch between a plain [DefaultBoomerangStore] and an [ObservableBoomerangStore] (experimental).
 * The screens are the same for both, so the difference shows directly: with the plain store a result is caught on the
 * catcher's next lifecycle event, with the observable store also while the screen stays visible.
 *
 * @param recreateApp Recreates the app to simulate a configuration change, where the platform supports it
 */
@Composable
fun ComposePreviewApp(recreateApp: () -> Unit) {
    var observableStore by rememberSaveable { mutableStateOf(false) }
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            // A new store, and with it a new navigation graph, when the switch changes
            key(observableStore) {
                CompositionHostedBoomerangStoreScope(init = { createStore(observableStore) }) {
                    Navigation(
                        observableStore = observableStore,
                        onObservableStoreChange = { observableStore = it },
                        recreateApp = recreateApp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalBoomerangApi::class)
private fun createStore(observable: Boolean): BoomerangStore =
    if (observable) ObservableBoomerangStore() else DefaultBoomerangStore()

@Serializable
internal data object Menu

@Composable
private fun Navigation(
    observableStore: Boolean,
    onObservableStoreChange: (Boolean) -> Unit,
    recreateApp: () -> Unit,
) {
    val navController = rememberNavController()
    NavHost(
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
        navController = navController,
        startDestination = Menu,
    ) {
        composable<Menu> {
            MenuScreen(navController, observableStore, onObservableStoreChange)
        }
        composable<BackStackHome> { BackStackHomeScreen(navController) }
        composable<BackStackIntermediate> { BackStackIntermediateScreen(navController, recreateApp) }
        composable<BackStackResult> { BackStackResultScreen(navController) }
        composable<TwoPanes> { TwoPaneScreen(navController) }
        composable<DialogHost> { DialogHostScreen(navController) }
        dialog<ColorDialog> { ColorDialogContent(navController) }
    }
}

@Composable
private fun MenuScreen(
    navController: NavController,
    observableStore: Boolean,
    onObservableStoreChange: (Boolean) -> Unit,
) {
    ScreenColumn {
        Text(text = "Boomerang samples", style = MaterialTheme.typography.headlineMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(
                modifier = Modifier.testTag(OBSERVABLE_STORE_SWITCH),
                checked = observableStore,
                onCheckedChange = onObservableStoreChange,
            )
            Text(text = "Observable store (experimental)")
        }
        Text(
            text = if (observableStore) {
                "Results are also caught while the catching screen stays visible."
            } else {
                "Results are caught on the catching screen's next lifecycle event."
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = { navController.navigate(BackStackHome) }) { Text("Results through the back stack") }
        Button(onClick = { navController.navigate(TwoPanes) }) { Text("Two panes on one screen") }
        Button(onClick = { navController.navigate(DialogHost) }) { Text("A dialog over a screen") }
    }
}

/** A scrollable column with the spacing every sample screen uses. */
@Composable
internal fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

/** The title of a screen with a back button, which the tests also use on platforms without a system back. */
@Composable
internal fun ScreenTitle(title: String, navController: NavController) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { navController.popBackStack() }) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = BACK)
        }
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
    }
}

const val OBSERVABLE_STORE_SWITCH = "observable_store_switch"
const val BACK = "Back"
