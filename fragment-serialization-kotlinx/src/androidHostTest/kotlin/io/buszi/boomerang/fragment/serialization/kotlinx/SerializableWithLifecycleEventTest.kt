package io.buszi.boomerang.fragment.serialization.kotlinx

import android.os.Bundle
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.internal.testutils.CatchingFragment
import io.buszi.boomerang.serialization.kotlinx.getSerializable
import io.buszi.boomerang.serialization.kotlinx.storeValue
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

@OptIn(ExperimentalBoomerangApi::class)
@RunWith(RobolectricTestRunner::class)
class SerializableWithLifecycleEventTest {

    @Serializable
    data class Selection(val itemId: String, val quantity: Int)

    @Serializable
    data class Other(val name: String)

    private fun launch(store: BoomerangStore = ObservableBoomerangStore(), register: Fragment.() -> Unit): Screen {
        val controller = Robolectric.buildActivity(HostActivity::class.java)
        controller.get().initialStore = store
        controller.setup()
        val fragment = CatchingFragment().apply { onCreateBlock = register }
        controller.get().supportFragmentManager.beginTransaction().add(fragment, null).commitNow()
        return Screen(controller)
    }

    private class Screen(val controller: ActivityController<HostActivity>) {
        val store: BoomerangStore get() = controller.get().boomerangStore!!
    }

    private fun runMainLooper() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun a_value_stored_while_stopped_is_consumed_on_the_lifecycle_event() {
        var caught: Selection? = null
        val screen = launch(store = DefaultBoomerangStore()) {
            consumeSerializableWithLifecycleEvent<Selection> { caught = it }
        }
        screen.controller.pause().stop()

        screen.store.storeValue(Selection("abc", 2))
        screen.controller.start()

        assertEquals(Selection("abc", 2), caught)
        assertNull(screen.store.getSerializable<Selection>())
    }

    @Test
    fun keyed_catcher_catches_a_value_stored_while_the_fragment_is_visible() {
        var caught: Selection? = null
        val screen = launch {
            catchSerializableWithLifecycleEvent<Selection>(KEY) { caught = it; true }
        }

        screen.store.storeValue(KEY, Selection("abc", 2))
        runMainLooper()

        assertEquals(Selection("abc", 2), caught)
        assertNull(screen.store.getValue(KEY))
    }

    @Test
    fun type_keyed_consumer_catches_a_value_stored_while_the_fragment_is_visible() {
        var caught: Selection? = null
        val screen = launch {
            consumeSerializableWithLifecycleEvent<Selection> { caught = it }
        }

        screen.store.storeValue(Selection("abc", 2))
        runMainLooper()

        assertEquals(Selection("abc", 2), caught)
        assertNull(screen.store.getSerializable<Selection>())
    }

    @Test
    fun a_value_of_another_type_is_left_in_the_store() {
        var calls = 0
        val screen = launch {
            catchSerializableWithLifecycleEvent<Selection>(KEY) { calls++; true }
        }

        screen.store.storeValue(KEY, Other("x"))
        runMainLooper()

        assertEquals(0, calls)
        assertNotNull(screen.store.getValue(KEY))
    }

    @Test
    fun a_catcher_that_returns_false_leaves_the_value_in_the_store() {
        var calls = 0
        val screen = launch {
            catchSerializableWithLifecycleEvent<Selection>(KEY) { calls++; false }
        }

        screen.store.storeValue(KEY, Selection("abc", 2))
        runMainLooper()

        assertEquals(1, calls)
        assertEquals(Selection("abc", 2), screen.store.getSerializable<Selection>(KEY))
    }

    class HostActivity : FragmentActivity(), BoomerangStoreHost {
        var initialStore: BoomerangStore? = null
        override var boomerangStore: BoomerangStore? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            boomerangStore = initialStore
        }
    }

    private companion object {
        const val KEY = "result"
    }
}
