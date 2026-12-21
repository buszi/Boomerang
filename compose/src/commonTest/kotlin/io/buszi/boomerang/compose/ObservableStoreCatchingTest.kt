package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.storeValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The catching effects with an [ObservableBoomerangStore], which also catch when a value is stored. */
@OptIn(ExperimentalTestApi::class, ExperimentalBoomerangApi::class)
class ObservableStoreCatchingTest : PlatformTest() {

    private val owner = TestLifecycleOwner()

    private fun ComposeUiTest.setCatcher(
        init: () -> BoomerangStore = { ObservableBoomerangStore() },
        catcher: @Composable () -> Unit,
    ): () -> BoomerangStore {
        var store: BoomerangStore? = null
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                CompositionHostedBoomerangStoreScope(init = init) {
                    store = LocalBoomerangStore.current
                    catcher()
                }
            }
        }
        waitForIdle()
        return { store!! }
    }

    @Test
    fun catches_a_value_stored_while_the_screen_is_visible() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var caught: Int? = null
        val store = setCatcher {
            CatchBoomerangLifecycleEffect(KEY) { caught = it.getInt("value"); true }
        }

        runOnIdle { store().storeValue(KEY) { putInt("value", 42) } }
        waitUntil { caught != null }

        assertEquals(42, caught)
        assertNull(store().getValue(KEY))
    }

    @Test
    fun waits_for_the_lifecycle_event_while_the_screen_is_stopped() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.CREATED
        var caught: Int? = null
        val store = setCatcher {
            CatchBoomerangLifecycleEffect(KEY) { caught = it.getInt("value"); true }
        }

        runOnIdle { store().storeValue(KEY) { putInt("value", 42) } }
        waitForIdle()
        assertNull(caught)
        assertNotNull(store().getValue(KEY))

        runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
        waitForIdle()

        assertEquals(42, caught)
    }

    @Test
    fun consume_variant_catches_a_value_stored_while_the_screen_is_visible() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var caught: Int? = null
        val store = setCatcher {
            ConsumeBoomerangLifecycleEffect(KEY) { caught = it.getInt("value") }
        }

        runOnIdle { store().storeValue(KEY) { putInt("value", 42) } }
        waitUntil { caught != null }

        assertEquals(42, caught)
        assertNull(store().getValue(KEY))
    }

    @Test
    fun event_variant_catches_an_event_stored_while_the_screen_is_visible() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var events = 0
        val store = setCatcher {
            CatchEventBoomerangLifecycleEffect(KEY) { events++ }
        }

        runOnIdle { store().storeEvent(KEY) }
        waitUntil { events > 0 }

        assertEquals(1, events)
        assertNull(store().getValue(KEY))
    }

    @Test
    fun a_plain_store_still_waits_for_the_lifecycle_event() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var caught: Int? = null
        val store = setCatcher(init = { DefaultBoomerangStore() }) {
            CatchBoomerangLifecycleEffect(KEY) { caught = it.getInt("value"); true }
        }

        runOnIdle { store().storeValue(KEY) { putInt("value", 42) } }
        waitForIdle()
        assertNull(caught)

        runOnIdle {
            owner.registry.currentState = Lifecycle.State.CREATED
            owner.registry.currentState = Lifecycle.State.RESUMED
        }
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
