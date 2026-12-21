package io.buszi.boomerang.fragment

import android.os.Bundle
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.storeValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

/** The Fragment catchers with an [ObservableBoomerangStore], which also catch when a value is stored. */
@OptIn(ExperimentalBoomerangApi::class)
@RunWith(RobolectricTestRunner::class)
class ObservableStoreCatchingTest {

    private val caught = mutableListOf<Int?>()

    private fun launch(
        store: BoomerangStore = ObservableBoomerangStore(),
        register: Fragment.() -> Unit = {
            catchBoomerangWithLifecycleEvent(KEY) { caught += it.getInt("value"); true }
        },
    ): Screen {
        val controller = Robolectric.buildActivity(HostActivity::class.java)
        controller.get().initialStore = store
        controller.setup()
        val fragment = CatchingFragment().apply { onCreateBlock = register }
        controller.get().supportFragmentManager.beginTransaction().add(fragment, null).commitNow()
        return Screen(controller, fragment)
    }

    private class Screen(val controller: ActivityController<HostActivity>, val fragment: CatchingFragment) {
        val store: BoomerangStore get() = controller.get().boomerangStore!!
    }

    private fun runMainLooper() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun catches_a_value_stored_while_the_fragment_is_visible() {
        val screen = launch()

        screen.store.storeValue(KEY) { putInt("value", 42) }
        runMainLooper()

        assertEquals(listOf<Int?>(42), caught)
        assertNull(screen.store.getValue(KEY))
    }

    @Test
    fun catches_after_storeValue_returns_not_inside_it() {
        val screen = launch()

        screen.store.storeValue(KEY) { putInt("value", 42) }
        assertEquals(emptyList<Int?>(), caught)

        runMainLooper()
        assertEquals(listOf<Int?>(42), caught)
    }

    @Test
    fun waits_for_the_lifecycle_event_while_the_fragment_is_stopped() {
        val screen = launch()
        screen.controller.pause().stop()

        screen.store.storeValue(KEY) { putInt("value", 42) }
        runMainLooper()
        assertEquals(emptyList<Int?>(), caught)
        assertNotNull(screen.store.getValue(KEY))

        screen.controller.start()
        runMainLooper()

        assertEquals(listOf<Int?>(42), caught)
    }

    @Test
    fun event_variant_catches_an_event_stored_while_the_fragment_is_visible() {
        var events = 0
        val screen = launch(register = { catchEventBoomerangWithLifecycleEvent(KEY) { events++ } })

        screen.store.storeEvent(KEY)
        runMainLooper()

        assertEquals(1, events)
    }

    @Test
    fun a_removed_fragment_stops_catching() {
        val screen = launch()
        screen.controller.get().supportFragmentManager.beginTransaction().remove(screen.fragment).commitNow()

        screen.store.storeValue(KEY) { putInt("value", 42) }
        runMainLooper()

        assertEquals(emptyList<Int?>(), caught)
        assertNotNull(screen.store.getValue(KEY))
    }

    @Test
    fun a_plain_store_still_waits_for_the_lifecycle_event() {
        val screen = launch(store = DefaultBoomerangStore())

        screen.store.storeValue(KEY) { putInt("value", 42) }
        runMainLooper()
        assertEquals(emptyList<Int?>(), caught)

        screen.controller.pause().stop().start()
        runMainLooper()

        assertEquals(listOf<Int?>(42), caught)
    }

    class HostActivity : FragmentActivity(), BoomerangStoreHost {
        var initialStore: BoomerangStore? = null
        override var boomerangStore: BoomerangStore? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            boomerangStore = initialStore
        }
    }

    class CatchingFragment : Fragment() {
        var onCreateBlock: Fragment.() -> Unit = {}

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            onCreateBlock()
        }
    }

    private companion object {
        const val KEY = "result"
    }
}
