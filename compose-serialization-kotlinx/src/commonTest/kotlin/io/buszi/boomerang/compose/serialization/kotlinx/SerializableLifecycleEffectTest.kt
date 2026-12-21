package io.buszi.boomerang.compose.serialization.kotlinx

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.buszi.boomerang.compose.CompositionHostedBoomerangStoreScope
import io.buszi.boomerang.compose.LocalBoomerangStore
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.internal.testutils.PlatformTest
import io.buszi.boomerang.internal.testutils.TestLifecycleOwner
import io.buszi.boomerang.serialization.kotlinx.getSerializable
import io.buszi.boomerang.serialization.kotlinx.storeValue
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class, ExperimentalBoomerangApi::class)
class SerializableLifecycleEffectTest : PlatformTest() {

    @Serializable
    data class Selection(val itemId: String, val quantity: Int)

    @Serializable
    data class Other(val name: String)

    private val owner = TestLifecycleOwner()

    private fun ComposeUiTest.setCatcher(
        init: () -> BoomerangStore = { ObservableBoomerangStore() },
        before: BoomerangStore.() -> Unit = {},
        catcher: @Composable () -> Unit,
    ): () -> BoomerangStore {
        var store: BoomerangStore? = null
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                CompositionHostedBoomerangStoreScope(init = { init().apply(before) }) {
                    store = LocalBoomerangStore.current
                    catcher()
                }
            }
        }
        waitForIdle()
        return { store!! }
    }

    @Test
    fun a_value_stored_before_the_screen_starts_is_consumed_on_the_lifecycle_event() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.CREATED
        var caught: Selection? = null
        val store = setCatcher(
            init = { DefaultBoomerangStore() },
            before = { storeValue(Selection("abc", 2)) },
        ) {
            ConsumeSerializableLifecycleEffect<Selection> { caught = it }
        }

        runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
        waitForIdle()

        assertEquals(Selection("abc", 2), caught)
        assertNull(store().getSerializable<Selection>())
    }

    @Test
    fun keyed_catcher_catches_a_value_stored_while_the_screen_is_visible() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var caught: Selection? = null
        val store = setCatcher {
            CatchSerializableLifecycleEffect<Selection>(KEY) { caught = it; true }
        }

        runOnIdle { store().storeValue(KEY, Selection("abc", 2)) }
        waitUntil { caught != null }

        assertEquals(Selection("abc", 2), caught)
        assertNull(store().getValue(KEY))
    }

    @Test
    fun type_keyed_consumer_catches_a_value_stored_while_the_screen_is_visible() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var caught: Selection? = null
        val store = setCatcher {
            ConsumeSerializableLifecycleEffect<Selection> { caught = it }
        }

        runOnIdle { store().storeValue(Selection("abc", 2)) }
        waitUntil { caught != null }

        assertEquals(Selection("abc", 2), caught)
        assertNull(store().getSerializable<Selection>())
    }

    @Test
    fun a_value_of_another_type_is_left_in_the_store() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var calls = 0
        val store = setCatcher {
            CatchSerializableLifecycleEffect<Selection>(KEY) { calls++; true }
        }

        runOnIdle { store().storeValue(KEY, Other("x")) }
        waitForIdle()

        assertEquals(0, calls)
        assertNotNull(store().getValue(KEY))
    }

    @Test
    fun a_catcher_that_returns_false_leaves_the_value_in_the_store() = runComposeUiTest {
        owner.registry.currentState = Lifecycle.State.RESUMED
        var calls = 0
        val store = setCatcher {
            CatchSerializableLifecycleEffect<Selection>(KEY) { calls++; false }
        }

        runOnIdle { store().storeValue(KEY, Selection("abc", 2)) }
        waitUntil { calls > 0 }
        waitForIdle()

        assertEquals(1, calls)
        assertEquals(Selection("abc", 2), store().getSerializable<Selection>(KEY))
    }

    private companion object {
        const val KEY = "result"
    }
}
