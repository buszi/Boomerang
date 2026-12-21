package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.annotation.InternalBoomerangApi
import io.buszi.boomerang.core.launchCatchingOnChange

@OptIn(InternalBoomerangApi::class)
@ExperimentalBoomerangApi
@Composable
public fun CatchObservableBoomerangLifecycleEffect(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    catcher: BoomerangCatcher,
) {
    val store = (LocalBoomerangStore.current as? ObservableBoomerangStore) ?: error(
        """
        Boomerang Experimental Observable Api misuse.
        Did you forget to wrap your BoomerangStore with ObservableBoomerangStore?
        Provide one with `CompositionHostedBoomerangStoreScope(init = { ObservableBoomerangStore() })`.
        """.trimIndent()
    )

    CatchBoomerangLifecycleEffect(key, lifecycleEvent, catcher)

    val currentKey = rememberUpdatedState(key)
    val currentLifecycleEvent = rememberUpdatedState(lifecycleEvent)
    val currentCatcher = rememberUpdatedState(catcher)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()

    // A DisposableEffect, not a LaunchedEffect: it starts in the same apply pass as the lifecycle effect above,
    // so a value stored right after that one has run is still caught here
    DisposableEffect(store, lifecycle) {
        val job = store.launchCatchingOnChange(
            scope = scope,
            lifecycle = lifecycle,
            lifecycleEvent = { currentLifecycleEvent.value },
            key = { currentKey.value },
            catcher = { currentCatcher.value },
        )
        onDispose { job.cancel() }
    }
}
