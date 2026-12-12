package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.BoomerangConfig
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.assertValidForBoomerangCatcher
import kotlinx.coroutines.flow.filter

@ExperimentalBoomerangApi
@Composable
public fun CatchObservableBoomerangLifecycleEffect(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    catcher: BoomerangCatcher,
) {
    lifecycleEvent.assertValidForBoomerangCatcher()
    CatchBoomerangLifecycleEffect(key, lifecycleEvent, catcher)

    val store = (LocalBoomerangStore.current as? ObservableBoomerangStore) ?: error(
        """
        Boomerang Experimental Observable Api misuse.
        Did you forget to wrap your BoomerangStore with ObservableBoomerangStore?
        Provide one with `CompositionHostedBoomerangStoreScope(init = { ObservableBoomerangStore() })`.
        """.trimIndent()
    )

    val currentKey = rememberUpdatedState(key)
    val currentLifecycleEvent = rememberUpdatedState(lifecycleEvent)
    val currentCatcher = rememberUpdatedState(catcher)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(store, lifecycle) {
        var handled = Snapshot.withoutReadObservation { store.version }
        snapshotFlow { store.version }
            .filter { it > handled }
            .collect {
                if (lifecycle.currentState.isAtLeast(currentLifecycleEvent.value.targetState)) {
                    BoomerangConfig.logger?.log(
                        tag = "ObservableBoomerang",
                        message = "Consume value with key '${currentKey.value}' triggered by ObservableBoomerangStore.",
                    )
                    store.tryConsumeValue(currentKey.value, currentCatcher.value)
                }
                handled = Snapshot.withoutReadObservation { store.version }
            }
    }
}
