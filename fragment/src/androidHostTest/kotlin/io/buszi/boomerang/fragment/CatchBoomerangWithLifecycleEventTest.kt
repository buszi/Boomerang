package io.buszi.boomerang.fragment

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.storeValue
import io.buszi.boomerang.internal.testutils.CatchingFragment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** The Fragment catchers with a plain store: back navigation, lifecycle events and where they can be registered. */
@RunWith(RobolectricTestRunner::class)
class CatchBoomerangWithLifecycleEventTest {

    private val controller = Robolectric.buildActivity(HostActivity::class.java).setup()
    private val fragmentManager get() = controller.get().supportFragmentManager
    private val store: BoomerangStore get() = controller.get().boomerangStore!!

    private fun show(fragment: Fragment, addToBackStack: Boolean = false) {
        fragmentManager.beginTransaction()
            .replace(android.R.id.content, fragment)
            .apply { if (addToBackStack) addToBackStack(null) }
            .commit()
        fragmentManager.executePendingTransactions()
    }

    @Test
    fun a_result_stored_by_the_next_screen_is_caught_after_going_back() {
        val caught = mutableListOf<Int?>()
        show(CatchingFragment().apply {
            onCreateBlock = { catchBoomerangWithLifecycleEvent(KEY) { caught += it.getInt("value") } }
        })
        show(Fragment(), addToBackStack = true)

        store.storeValue(KEY) { putInt("value", 42) }
        assertEquals(emptyList<Int?>(), caught)
        fragmentManager.popBackStack()
        fragmentManager.executePendingTransactions()

        assertEquals(listOf<Int?>(42), caught)
        assertNull(store.getValue(KEY))
    }

    @Test
    fun an_on_resume_catcher_catches_on_resume() {
        val events = mutableListOf<Lifecycle.State>()
        lateinit var fragment: Fragment
        show(CatchingFragment().apply {
            fragment = this
            onCreateBlock = {
                catchBoomerangWithLifecycleEvent(KEY, Lifecycle.Event.ON_RESUME) { events += fragment.lifecycle.currentState }
            }
        })
        controller.pause().stop()
        store.storeValue(KEY) { putInt("value", 42) }

        controller.start()
        assertEquals(emptyList<Lifecycle.State>(), events)
        controller.resume()

        assertEquals(listOf(Lifecycle.State.RESUMED), events)
    }

    @Test
    fun registering_after_on_create_is_rejected() {
        val fragment = Fragment()
        show(fragment)

        assertThrows(IllegalStateException::class.java) {
            fragment.catchBoomerangWithLifecycleEvent(KEY) { }
        }
    }

    @Test
    fun a_lifecycle_event_other_than_on_start_or_on_resume_is_rejected() {
        var error: Throwable? = null
        show(CatchingFragment().apply {
            onCreateBlock = {
                error = runCatching { catchBoomerangWithLifecycleEvent(KEY, Lifecycle.Event.ON_CREATE) { } }.exceptionOrNull()
            }
        })

        assertEquals(IllegalArgumentException::class, error?.let { it::class })
    }

    class HostActivity : FragmentActivity(), BoomerangStoreHost {
        override var boomerangStore: BoomerangStore? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }
        }
    }

    private companion object {
        const val KEY = "result"
    }
}
