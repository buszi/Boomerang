package io.buszi.boomerang.fragment

import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import io.buszi.boomerang.core.Boomerang
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.assertValidForBoomerangCatcher
import io.buszi.boomerang.core.eventBoomerangCatcher

/**
 * Extension function for Fragment that sets up a lifecycle observer to catch a boomerang value when a specific lifecycle event occurs.
 * This function should be called in the Fragment's onCreate method to not multiply the observers.
 * The observer will try to catch the value when the specified lifecycle event occurs and will remove itself when the fragment is destroyed.
 *
 * If the store is an [ObservableBoomerangStore] (experimental), it also tries to catch every time a value is stored
 * while the Fragment is at least at the state [lifecycleEvent] leads to, starting from the first time that event
 * occurs. So a Fragment that stays visible gets the value without waiting for its next lifecycle event. It keeps
 * watching the store it found then, until the Fragment is destroyed. Every other variant of this function calls this
 * one, so they all behave the same way.
 *
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/androidApp/src/main/kotlin/io/buszi/boomerang/FullFragmentPreviewActivity.kt)
 *
 * @param key The key to try to catch the value for
 * @param lifecycleEvent The lifecycle event that triggers the catch attempt (default is ON_START)
 * @param catcher The BoomerangCatcher to use for catching the value
 * @throws IllegalArgumentException if the lifecycleEvent is not ON_START or ON_RESUME
 * @throws IllegalStateException if called after Fragment's onCreate. The store is looked up later, on each
 * [lifecycleEvent], with [findBoomerangStore], which throws if there is no store to use.
 */
public fun Fragment.catchBoomerangWithLifecycleEvent(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    catcher: BoomerangCatcher,
) {
    lifecycleEvent.assertValidForBoomerangCatcher()
    if (lifecycle.currentState != Lifecycle.State.INITIALIZED)
        error("This function should be used in Fragment's onCreate.")

    val observer = object : LifecycleEventObserver {
        private var catchingOnStoreChange = false

        override fun onStateChanged(
            source: LifecycleOwner,
            event: Lifecycle.Event
        ) {
            if (event == lifecycleEvent) {
                val store = findBoomerangStore()
                store.tryConsumeValue(key, catcher)

                // Started here, not in onCreate: a Fragment restored by the Activity is created before the Activity
                // has created its store
                @OptIn(ExperimentalBoomerangApi::class)
                if (!catchingOnStoreChange && store is ObservableBoomerangStore) {
                    catchingOnStoreChange = true
                    catchOnStoreChange(store, key, lifecycleEvent, catcher)
                }
            }
            if (event == Lifecycle.Event.ON_DESTROY) {
                lifecycle.removeObserver(this)
            }
        }
    }
    lifecycle.addObserver(observer)
}

/**
 * Extension function for Fragment that sets up a lifecycle observer to catch a boomerang value when a specific lifecycle event occurs.
 * This is an inline version that accepts a lambda function instead of a BoomerangCatcher.
 * This function should be called in the Fragment's onCreate method to not multiply the observers.
 *
 * With an [ObservableBoomerangStore] (experimental) it also catches values stored while the Fragment is visible, like
 * the [catchBoomerangWithLifecycleEvent] that takes a [BoomerangCatcher].
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/androidApp/src/main/kotlin/io/buszi/boomerang/FullFragmentPreviewActivity.kt)
 *
 * @param key The key to try to catch the value for
 * @param lifecycleEvent The lifecycle event that triggers the catch attempt (default is ON_START)
 * @param catcher Lambda function that will be called with the caught Boomerang value
 * @throws IllegalArgumentException if the lifecycleEvent is not ON_START or ON_RESUME
 * @throws IllegalStateException if called after Fragment's onCreate. The store is looked up later, on each
 * [lifecycleEvent], with [findBoomerangStore], which throws if there is no store to use.
 */
public inline fun Fragment.catchBoomerangWithLifecycleEvent(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    crossinline catcher: (Boomerang) -> Unit,
) {
    catchBoomerangWithLifecycleEvent(
        key = key,
        lifecycleEvent = lifecycleEvent,
        catcher = BoomerangCatcher { boomerang ->
            catcher(boomerang)
            true
        },
    )
}

/**
 * Extension function for Fragment that simplifies catching event notifications from the BoomerangStore.
 * This is a specialized version of catchBoomerangWithLifecycleEvent specifically for handling
 * simple event notifications without additional data.
 * 
 * This function should be called in the Fragment's onCreate method to not multiply the observers.
 *
 * With an [ObservableBoomerangStore] (experimental) it also catches values stored while the Fragment is visible, like
 * the [catchBoomerangWithLifecycleEvent] that takes a [BoomerangCatcher].
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/androidApp/src/main/kotlin/io/buszi/boomerang/FullFragmentPreviewActivity.kt)
 *
 * @param key The event key to catch
 * @param lifecycleEvent The lifecycle event that triggers the catch attempt (default is ON_START)
 * @param onEvent Callback function to execute when the event is caught
 * @throws IllegalArgumentException if the lifecycleEvent is not ON_START or ON_RESUME
 * @throws IllegalStateException if called after Fragment's onCreate. The store is looked up later, on each
 * [lifecycleEvent], with [findBoomerangStore], which throws if there is no store to use.
 */
public inline fun Fragment.catchEventBoomerangWithLifecycleEvent(
    key: String,
    lifecycleEvent: Lifecycle.Event = Lifecycle.Event.ON_START,
    crossinline onEvent: () -> Unit,
) {
    catchBoomerangWithLifecycleEvent(
        key = key,
        lifecycleEvent = lifecycleEvent,
        catcher = eventBoomerangCatcher(key, onEvent),
    )
}
