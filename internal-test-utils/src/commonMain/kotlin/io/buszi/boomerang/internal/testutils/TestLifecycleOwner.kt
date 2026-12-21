package io.buszi.boomerang.internal.testutils

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry

/**
 * A [LifecycleOwner] whose state the test sets directly, for example
 * `owner.registry.currentState = Lifecycle.State.RESUMED`. It doesn't check the thread, so tests can drive it from
 * wherever they run.
 */
class TestLifecycleOwner(initialState: Lifecycle.State = Lifecycle.State.INITIALIZED) : LifecycleOwner {
    val registry: LifecycleRegistry = LifecycleRegistry.createUnsafe(this).apply { currentState = initialState }
    override val lifecycle: Lifecycle get() = registry
}
