package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.annotation.InternalBoomerangApi
import io.buszi.boomerang.core.launchCatchingOnChange

/**
 * The part of [CatchBoomerangLifecycleEffect] that catches on store changes, used when the store is an
 * [ObservableBoomerangStore]. Catching on the lifecycle event stays in [CatchBoomerangLifecycleEffect].
 */
@OptIn(InternalBoomerangApi::class)
@ExperimentalBoomerangApi
@Composable
internal fun CatchOnStoreChangeEffect(
    store: ObservableBoomerangStore,
    key: State<String>,
    lifecycleEvent: State<Lifecycle.Event>,
    catcher: State<BoomerangCatcher>,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()

    // A DisposableEffect, not a LaunchedEffect: it starts in the same apply pass as the lifecycle effect, so a value
    // stored right after that one has run is still caught here
    DisposableEffect(store, lifecycle) {
        val job = store.launchCatchingOnChange(
            scope = scope,
            lifecycle = lifecycle,
            lifecycleEvent = { lifecycleEvent.value },
            key = { key.value },
            catcher = { catcher.value },
        )
        onDispose { job.cancel() }
    }
}
