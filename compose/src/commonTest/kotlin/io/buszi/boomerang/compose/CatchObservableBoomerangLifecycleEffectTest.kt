package io.buszi.boomerang.compose

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.storeValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class, ExperimentalBoomerangApi::class)
class CatchObservableBoomerangLifecycleEffectTest : PlatformTest() {

    private val owner = TestLifecycleOwner()

    private fun ComposeUiTest.setCatcher(onCatch: (Int?) -> Unit): () -> BoomerangStore {
        var store: BoomerangStore? = null
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                CompositionHostedBoomerangStoreScope(init = { ObservableBoomerangStore() }) {
                    store = LocalBoomerangStore.current
                    CatchObservableBoomerangLifecycleEffect(KEY) { onCatch(it.getInt("value")); true }
                }
            }
        }
        return { store!! }
    }

    @Test
    fun catches_a_value_stored_while_the_screen_is_visible() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var caught: Int? = null
        val store = setCatcher { caught = it }
        waitForIdle()

        runOnIdle { store().storeValue(KEY) { putInt("value", 42) } }
        waitUntil { caught != null }

        assertEquals(42, caught)
        assertNull(store().getValue(KEY))
    }

    @Test
    fun waits_for_the_lifecycle_event_while_the_screen_is_stopped() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.CREATED
        var caught: Int? = null
        val store = setCatcher { caught = it }
        waitForIdle()

        runOnIdle { store().storeValue(KEY) { putInt("value", 42) } }
        waitForIdle()
        assertNull(caught)
        assertNotNull(store().getValue(KEY))

        runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
        waitForIdle()

        assertEquals(42, caught)
    }

    private class TestLifecycleOwner : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private companion object {
        const val KEY = "result"
    }
}
