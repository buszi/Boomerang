package io.buszi.boomerang.fragment

import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.annotation.InternalBoomerangApi
import io.buszi.boomerang.core.launchCatchingOnChange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * The part of [catchBoomerangWithLifecycleEvent] that catches on store changes, used when the store is an
 * [ObservableBoomerangStore]. Catching on the lifecycle event stays in [catchBoomerangWithLifecycleEvent].
 * It stops when the Fragment is destroyed, together with its `lifecycleScope`.
 */
@OptIn(InternalBoomerangApi::class)
@ExperimentalBoomerangApi
internal fun Fragment.catchOnStoreChange(
    store: ObservableBoomerangStore,
    key: String,
    lifecycleEvent: Lifecycle.Event,
    catcher: BoomerangCatcher,
) {
    // Dispatchers.Main instead of lifecycleScope's Main.immediate: a catch waits for a later dispatch anyway
    val scope = CoroutineScope(lifecycleScope.coroutineContext + Dispatchers.Main)
    store.launchCatchingOnChange(
        scope = scope,
        lifecycle = lifecycle,
        lifecycleEvent = { lifecycleEvent },
        key = { key },
        catcher = { catcher },
    )
}
