package io.buszi.boomerang.core

import androidx.lifecycle.Lifecycle
import io.buszi.boomerang.core.BoomerangConfig.logger
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.annotation.InternalBoomerangApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import kotlin.coroutines.ContinuationInterceptor

/**
 * A [BoomerangStore] that lets catchers of screens that are already visible catch a value as soon as it is stored,
 * instead of waiting for their next lifecycle event.
 *
 * Wrap the store where it is created, for example
 * `CompositionHostedBoomerangStoreScope(init = { ObservableBoomerangStore() })`. The catching functions need no
 * changes: with this store they catch on their lifecycle event as before, and also when a value is stored while
 * their screen is at least at the state that event leads to. This works for the Compose and Fragment catchers.
 *
 * All operations go to [delegate], so this store saves and restores exactly like the store it wraps. It only adds
 * a change counter, which is not part of the saved state. Like every store, use it from the main thread only.
 *
 * Experimental since 1.8.0, so the behavior may still change. The plan is to make catching on store changes the
 * default for every store in 2.0.0, after which wrapping a store in this class won't be needed.
 *
 * @param delegate The store that holds the values
 */
@ExperimentalBoomerangApi
public class ObservableBoomerangStore(
    private val delegate: BoomerangStore = DefaultBoomerangStore(),
) : BoomerangStore by delegate {

    private val mutableVersion = MutableStateFlow(0)

    /** Incremented on every change that can give a catcher something new to catch. */
    internal val version: StateFlow<Int> = mutableVersion.asStateFlow()

    override fun storeValue(key: String, value: Boomerang) {
        delegate.storeValue(key, value)
        mutableVersion.value++
    }

    override fun storeEvent(key: String) {
        delegate.storeEvent(key)
        mutableVersion.value++
    }

    override fun restoreState(boomerang: Boomerang) {
        delegate.restoreState(boomerang)
        mutableVersion.value++
    }

    // tryConsumeValue goes to the delegate on purpose: putting back a value that wasn't caught calls
    // delegate.storeValue, which doesn't count as a change, so it doesn't trigger catchers again.
}

/**
 * Starts catching [key] in [scope] every time this store changes while [lifecycle] is at least at the state
 * [lifecycleEvent] leads to. Catching on the lifecycle event itself is not part of this; callers do that as before.
 *
 * [scope] has to run on the main thread. A catch always runs in a later dispatch, after the call that stored the value
 * has returned, also with a dispatcher that can resume in place such as `Dispatchers.Main.immediate`. A scope without
 * a dispatcher, or with `Dispatchers.Unconfined`, is rejected with an [IllegalArgumentException].
 *
 * Changes made before this call are not caught here. Values a catcher stores itself, for example to forward a result
 * under the same key, don't make it catch again. Cancel the returned [Job], or [scope], to stop catching.
 *
 * The lambdas are read on every change, so callers can pass the latest values.
 */
@InternalBoomerangApi
@ExperimentalBoomerangApi
public fun ObservableBoomerangStore.launchCatchingOnChange(
    scope: CoroutineScope,
    lifecycle: Lifecycle,
    lifecycleEvent: () -> Lifecycle.Event,
    key: () -> String,
    catcher: () -> BoomerangCatcher,
): Job {
    // Only what is wrong for every call is checked: no dispatcher at all (launch would use Dispatchers.Default), or
    // Unconfined (runs on whatever thread stored the value). Whether a dispatcher resumes in place can't be checked
    // here, because isDispatchNeeded can answer differently on every call; the yield below covers that case.
    val interceptor = scope.coroutineContext[ContinuationInterceptor]
    require(interceptor != null && interceptor != Dispatchers.Unconfined) {
        "Catching on store changes needs a scope with a main-thread dispatcher, like Dispatchers.Main. " +
            "It was given $interceptor."
    }
    // Read now, not when the coroutine starts, so a change in between isn't missed
    var handled = version.value
    return scope.launch {
        version
            .filter { it > handled }
            .collect {
                // Wait for a later dispatch, so the catch never runs inside the storeValue call that made the change,
                // even when the dispatcher resumed this coroutine in place
                yield()
                if (lifecycle.currentState.isAtLeast(lifecycleEvent().targetState)) {
                    val currentKey = key()
                    logger?.log("ObservableBoomerangStore", "Store changed, trying to consume value for key $currentKey")
                    tryConsumeValue(currentKey, catcher())
                }
                handled = version.value
            }
    }
}
