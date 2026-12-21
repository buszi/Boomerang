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

    /**
     * Incremented on every change that can give a catcher something new to catch: [storeValue], [storeEvent] and
     * [restoreState]. Removing a value can't, so `dropValue` and a successful catch don't count.
     *
     * It only wakes up the coroutines of [launchCatchingOnChange]. Whether a change is new to a particular catcher is
     * decided by its [Watcher], because one change can be new to one catcher and not to another (see [changed]).
     */
    internal val version: StateFlow<Int> = mutableVersion.asStateFlow()

    /**
     * One [Watcher] for every running [launchCatchingOnChange], so [changed] can tell each of them separately whether
     * a change is new to it.
     *
     * This is the only place the store refers to anything a screen owns: each watcher holds its catcher's `key`
     * lambda (in Compose it reads the composition's latest key). A watcher is added when catching starts and removed
     * when its coroutine completes, which is when the composition is disposed or the Fragment's `lifecycleScope`
     * ends. It never holds the catcher, the lifecycle or the screen, and it isn't part of the saved state.
     */
    internal val watchers = mutableListOf<Watcher>()

    /**
     * The keys being caught right now, by any catcher: on a store change, or on a lifecycle event through the same
     * [tryConsumeValue]. A list rather than a set, because a catcher can catch another key, or the same key again,
     * from inside its own catch; each call removes only its own entry.
     */
    private val keysBeingCaught = mutableListOf<String>()

    override fun storeValue(key: String, value: Boomerang) {
        delegate.storeValue(key, value)
        changed()
    }

    override fun storeEvent(key: String) {
        delegate.storeEvent(key)
        changed()
    }

    override fun restoreState(boomerang: Boomerang) {
        delegate.restoreState(boomerang)
        changed()
    }

    override fun tryConsumeValue(key: String, catcher: BoomerangCatcher) {
        // Overridden to know which keys are being caught, see changed(). Every catch goes through here, whether it
        // comes from a store change or from a lifecycle event, so both are covered.
        //
        // This catch looks at the store as it is now, so every change before it is handled for this catcher's own
        // watcher. Without this, a change stored while the screen was stopped could still be waiting in the
        // watcher's coroutine when the screen starts and its lifecycle catch takes (and maybe forwards) the value;
        // the coroutine would then catch whatever is under the key now, a forwarded value included. Only the same
        // catcher is matched: the lifecycle path and the change path of one screen share their catcher instance,
        // while another screen catching the same key may still need the change.
        watchers.forEach { watcher ->
            if (watcher.catcher() === catcher && watcher.key() == key) watcher.handled = watcher.latestChange
        }
        //
        // The catch itself goes to the delegate on purpose: when the catcher doesn't catch, the delegate puts the
        // value back with its own storeValue, which isn't counted as a change, so it doesn't wake the catchers again.
        keysBeingCaught += key
        try {
            delegate.tryConsumeValue(key, catcher)
        } finally {
            keysBeingCaught.removeAt(keysBeingCaught.lastIndex)
        }
    }

    /**
     * Records a change: marks it as new for every watcher whose key isn't being caught right now, then wakes the
     * watchers up.
     *
     * A change made while key K is being caught is not new to the watchers of K. The usual case is forwarding: screen
     * B catches C's result under K and stores a changed result under K for screen A. Without this, B's own change
     * catcher would see that store as a new change and catch the forwarded value again, forwarding it twice.
     *
     * Comparing against a single counter isn't enough, because the catch that made the change can come from the
     * lifecycle event, outside the change catcher: a stopped Fragment stays alive with its change catcher running,
     * and its `ON_START` catch is where it forwards. So the store, which sees every catch, decides.
     *
     * Watchers of other keys still get the change, so forwarding to a visible screen under another key reaches it
     * right away.
     */
    private fun changed() {
        val next = mutableVersion.value + 1
        // Before the StateFlow update, so a watcher resumed by it already sees its new latestChange
        watchers.forEach { watcher ->
            if (watcher.key() !in keysBeingCaught) watcher.latestChange = next
        }
        mutableVersion.value = next
    }

    /**
     * The store's record of one running [launchCatchingOnChange]: which key it catches, the last change that is
     * new to it, and the last change it has handled. Its coroutine catches when [latestChange] has moved past
     * [handled].
     *
     * @property key The key being caught, read on every change because a Compose catcher's key can change
     * @property catcher The catcher, read like [key]; [tryConsumeValue] compares it to recognize this watcher's own
     * catcher when it catches on its lifecycle event
     */
    internal class Watcher(val key: () -> String, val catcher: () -> BoomerangCatcher) {
        /** The version of the last change that is new to this watcher; [changed] leaves it alone for its own key. */
        var latestChange = 0

        /**
         * The version of the last change this watcher's catcher has dealt with: set by its coroutine, and by
         * [tryConsumeValue] when the same catcher catches on its lifecycle event.
         */
        var handled = 0
    }
}

/**
 * Starts catching [key] in [scope] every time this store changes while [lifecycle] is at least at the state
 * [lifecycleEvent] leads to. Catching on the lifecycle event itself is not part of this; callers do that as before.
 *
 * [scope] has to run on the main thread. A catch always runs in a later dispatch, after the call that stored the value
 * has returned, also with a dispatcher that can resume in place such as `Dispatchers.Main.immediate`. A scope without
 * a dispatcher, or with `Dispatchers.Unconfined`, is rejected with an [IllegalArgumentException].
 *
 * Changes made before this call are not caught here. Changes made while [key] is being caught, on a change or on the
 * lifecycle event, are not caught either: a catcher that forwards a result under the same key would catch its own
 * value again. Cancel the returned [Job], or [scope], to stop catching.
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
    // Registered now, not when the coroutine starts, so a change in between isn't missed. latestChange starts at 0,
    // so changes made before this call are never new to it.
    val watcher = ObservableBoomerangStore.Watcher(key, catcher)
    watchers += watcher
    val job = scope.launch {
        version.collect {
            // Wait for a later dispatch, so the catch never runs inside the storeValue call that made the change,
            // even when the dispatcher resumed this coroutine in place
            yield()
            // Checked after the yield: in between, the screen may have started and caught on its lifecycle event,
            // which marks the change as handled (see tryConsumeValue)
            if (watcher.latestChange > watcher.handled) {
                // Handled even when the screen is below its state: a value stored while it is stopped is left for
                // its lifecycle event, which catches it as without this store
                watcher.handled = watcher.latestChange
                if (lifecycle.currentState.isAtLeast(lifecycleEvent().targetState)) {
                    val currentKey = key()
                    logger?.log("ObservableBoomerangStore", "Store changed, trying to consume value for key $currentKey")
                    // Through this store, not the delegate, so the key counts as being caught (see changed): what
                    // the catcher stores now isn't new to this watcher
                    tryConsumeValue(currentKey, catcher())
                }
            }
        }
    }
    // Also when the job is cancelled before it starts
    job.invokeOnCompletion { watchers -= watcher }
    return job
}
