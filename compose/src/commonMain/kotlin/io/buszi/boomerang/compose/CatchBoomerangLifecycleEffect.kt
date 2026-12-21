package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.buszi.boomerang.core.Boomerang
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.assertValidForBoomerangCatcher
import io.buszi.boomerang.core.eventBoomerangCatcher

/**
 * A Composable effect that tries to catch a boomerang value from the BoomerangStore when a specific lifecycle event occurs.
 * This effect is typically used to process data that was stored in the BoomerangStore when the UI becomes visible.
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/app/src/commonMain/kotlin/io/buszi/boomerang/ComposePreviewApp.kt)
 *
 * If the store is an [ObservableBoomerangStore] (experimental), it also tries to catch every time a value is stored
 * while the lifecycle is at least at the state [lifecycleEvent] leads to, so a screen that stays visible gets the
 * value without waiting for its next lifecycle event. Every other variant of this effect calls this one, so they all
 * behave the same way.
 *
 * @param key The key to try to catch the value for
 * @param lifecycleEvent The lifecycle event that triggers the catch attempt (default is ON_START)
 * @param catcher The BoomerangCatcher to use for catching the value
 * @throws IllegalArgumentException if the lifecycleEvent is not ON_START or ON_RESUME
 */
@Composable
public fun CatchBoomerangLifecycleEffect(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    catcher: BoomerangCatcher,
) {
    lifecycleEvent.assertValidForBoomerangCatcher()
    val currentKey = rememberUpdatedState(key)
    val currentCatcher = rememberUpdatedState(catcher)
    val store = LocalBoomerangStore.current
    LifecycleEventEffect(lifecycleEvent) {
        store.tryConsumeValue(currentKey.value, currentCatcher.value)
    }

    @OptIn(ExperimentalBoomerangApi::class)
    if (store is ObservableBoomerangStore) {
        val currentLifecycleEvent = rememberUpdatedState(lifecycleEvent)
        CatchOnStoreChangeEffect(store, currentKey, currentLifecycleEvent, currentCatcher)
    }
}

/**
 * A Composable effect that tries to catch a boomerang value from the BoomerangStore when a specific lifecycle event occurs.
 * This is an inline version that accepts a lambda function instead of a BoomerangCatcher.
 * This effect is typically used to process data that was stored in the BoomerangStore when the UI becomes visible.
 *
 * With an [ObservableBoomerangStore] (experimental) it also catches values stored while the screen is visible, like
 * [CatchBoomerangLifecycleEffect].
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/app/src/commonMain/kotlin/io/buszi/boomerang/ComposePreviewApp.kt)
 *
 * @param key The key to try to catch the value for
 * @param lifecycleEvent The lifecycle event that triggers the catch attempt (default is ON_START)
 * @param catcher Lambda function that will be called with the caught Boomerang value
 * @throws IllegalArgumentException if the lifecycleEvent is not ON_START or ON_RESUME
 */
@Composable
public inline fun ConsumeBoomerangLifecycleEffect(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    crossinline catcher: (Boomerang) -> Unit,
) {
    CatchBoomerangLifecycleEffect(
        key = key,
        lifecycleEvent = lifecycleEvent,
        catcher = { boomerang ->
            catcher(boomerang)
            true
        }
    )
}

/**
 * A specialized Composable effect for catching event notifications from the BoomerangStore.
 * This is a convenience function that simplifies catching events in Compose UI.
 *
 * Unlike the more general CatchBoomerangLifecycleEffect, this function is specifically
 * designed for handling simple event notifications without additional data.
 *
 * With an [ObservableBoomerangStore] (experimental) it also catches values stored while the screen is visible, like
 * [CatchBoomerangLifecycleEffect].
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/app/src/commonMain/kotlin/io/buszi/boomerang/ComposePreviewApp.kt)
 *
 * @param key The event key to catch
 * @param lifecycleEvent The lifecycle event that triggers the catch attempt (default is ON_START)
 * @param onEvent Callback function to execute when the event is caught
 * @throws IllegalArgumentException if the lifecycleEvent is not ON_START or ON_RESUME
 */
@Composable
public inline fun CatchEventBoomerangLifecycleEffect(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    crossinline onEvent: () -> Unit,
) {
    CatchBoomerangLifecycleEffect(
        key = key,
        lifecycleEvent = lifecycleEvent,
        catcher = eventBoomerangCatcher(key, onEvent),
    )
}
