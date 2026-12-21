package io.buszi.boomerang.compose

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.buszi.boomerang.compose.LocalBoomerangStore.LocalBoomerangStoreInternal
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.storeValue
import io.buszi.boomerang.internal.testutils.PlatformTest
import io.buszi.boomerang.internal.testutils.TestLifecycleOwner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The catching effects with any store: lifecycle events, changing parameters and the composition around them. */
@OptIn(ExperimentalTestApi::class, ExperimentalBoomerangApi::class)
class CatchBoomerangLifecycleEffectTest : PlatformTest() {

    private val owner = TestLifecycleOwner()

    private fun restart() {
        owner.registry.currentState = Lifecycle.State.CREATED
        owner.registry.currentState = Lifecycle.State.RESUMED
    }

    @Test
    fun the_latest_key_is_used_on_the_next_lifecycle_event() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        val store = DefaultBoomerangStore()
        var key by mutableStateOf("first")
        val caught = mutableListOf<Int?>()
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalBoomerangStoreInternal provides store) {
                CatchBoomerangLifecycleEffect(key) { caught += it.getInt("value"); true }
            }
        }
        waitForIdle()

        store.storeValue("second") { putInt("value", 2) }
        key = "second"
        waitForIdle()
        runOnIdle { restart() }
        waitForIdle()

        assertEquals(listOf<Int?>(2), caught)
    }

    @Test
    fun the_latest_catcher_is_used_on_the_next_lifecycle_event() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        val store = DefaultBoomerangStore()
        var label by mutableStateOf("old")
        val caughtBy = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalBoomerangStoreInternal provides store) {
                val current = label
                CatchBoomerangLifecycleEffect(KEY) { caughtBy += current; true }
            }
        }
        waitForIdle()

        label = "new"
        waitForIdle()
        store.storeValue(KEY) { putInt("value", 1) }
        runOnIdle { restart() }
        waitForIdle()

        assertEquals(listOf("new"), caughtBy)
    }

    @Test
    fun an_on_resume_catcher_waits_for_on_resume() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.CREATED
        val store = DefaultBoomerangStore().apply { storeValue(KEY) { putInt("value", 1) } }
        var caught = false
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalBoomerangStoreInternal provides store) {
                CatchBoomerangLifecycleEffect(KEY, Lifecycle.Event.ON_RESUME) { caught = true; true }
            }
        }
        waitForIdle()

        runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
        waitForIdle()
        assertTrue(!caught, "Caught on ON_START")

        runOnIdle { owner.registry.currentState = Lifecycle.State.RESUMED }
        waitForIdle()
        assertTrue(caught)
    }

    @Test
    fun a_lifecycle_event_other_than_on_start_or_on_resume_is_rejected() = runComposeUiTest {
        assertFailsWith<IllegalArgumentException> {
            setContent {
                CompositionLocalProvider(LocalBoomerangStoreInternal provides DefaultBoomerangStore()) {
                    CatchBoomerangLifecycleEffect(KEY, Lifecycle.Event.ON_CREATE) { true }
                }
            }
            waitForIdle()
        }
    }

    @Test
    fun catching_without_a_store_says_how_to_provide_one() = runComposeUiTest {
        val error = assertFailsWith<IllegalArgumentException> {
            setContent { CatchBoomerangLifecycleEffect(KEY) { true } }
            waitForIdle()
        }

        assertTrue(error.message!!.contains("CompositionHostedBoomerangStoreScope"))
    }

    @Test
    fun switching_to_an_observable_store_starts_catching_on_changes() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var store: BoomerangStore by mutableStateOf(DefaultBoomerangStore())
        var caught: Int? = null
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalBoomerangStoreInternal provides store) {
                CatchBoomerangLifecycleEffect(KEY) { caught = it.getInt("value"); true }
            }
        }
        waitForIdle()

        val observable = ObservableBoomerangStore()
        store = observable
        waitForIdle()
        runOnIdle { observable.storeValue(KEY) { putInt("value", 42) } }
        waitUntil { caught != null }

        assertEquals(42, caught)
    }

    @Test
    fun a_catcher_that_left_the_composition_stops_catching_on_changes() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        val store = ObservableBoomerangStore()
        var visible by mutableStateOf(true)
        var caught = false
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalBoomerangStoreInternal provides store) {
                if (visible) CatchBoomerangLifecycleEffect(KEY) { caught = true; true }
            }
        }
        waitForIdle()

        visible = false
        waitForIdle()
        runOnIdle { store.storeValue(KEY) { putInt("value", 42) } }
        waitForIdle()

        assertTrue(!caught)
        assertNotNull(store.getValue(KEY))
    }

    @Test
    fun a_value_caught_on_the_lifecycle_event_is_gone_for_the_next_one() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.CREATED
        val store = DefaultBoomerangStore().apply { storeValue(KEY) { putInt("value", 1) } }
        var calls = 0
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalBoomerangStoreInternal provides store) {
                CatchBoomerangLifecycleEffect(KEY) { calls++; true }
            }
        }
        waitForIdle()

        runOnIdle { restart() }
        waitForIdle()
        runOnIdle { restart() }
        waitForIdle()

        assertEquals(1, calls)
        assertNull(store.getValue(KEY))
    }

    private companion object {
        const val KEY = "result"
    }
}
