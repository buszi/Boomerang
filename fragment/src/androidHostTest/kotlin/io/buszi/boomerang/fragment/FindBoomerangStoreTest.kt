package io.buszi.boomerang.fragment

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.storeValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
class FindBoomerangStoreTest {

    private val controller: ActivityController<HostActivity> =
        Robolectric.buildActivity(HostActivity::class.java).setup()
    private val activity get() = controller.get()

    private fun Fragment.addChild(child: Fragment): Fragment = child.also {
        childFragmentManager.beginTransaction().add(it, null).commitNow()
    }

    private fun addToActivity(fragment: Fragment): Fragment = fragment.also {
        activity.supportFragmentManager.beginTransaction().add(it, null).commitNow()
    }

    @Test
    fun a_fragment_without_a_host_above_it_uses_the_activitys_store() {
        val fragment = addToActivity(Fragment())

        assertSame(activity.boomerangStore, fragment.findBoomerangStore())
    }

    @Test
    fun a_child_fragment_uses_the_store_of_its_hosting_parent() {
        val host = addToActivity(HostFragment()) as HostFragment
        val child = host.addChild(Fragment())

        assertSame(host.boomerangStore, child.findBoomerangStore())
    }

    @Test
    fun the_nearest_host_is_found_through_fragments_that_are_not_hosts() {
        val host = addToActivity(HostFragment()) as HostFragment
        val grandchild = host.addChild(Fragment()).addChild(Fragment())

        assertSame(host.boomerangStore, grandchild.findBoomerangStore())
    }

    @Test
    fun a_hosting_fragment_uses_the_store_above_it_not_its_own() {
        val host = addToActivity(HostFragment())

        assertSame(activity.boomerangStore, host.findBoomerangStore())
    }

    @Test
    fun the_nearest_host_without_a_store_fails_instead_of_using_one_further_up() {
        val host = addToActivity(HostFragment()) as HostFragment
        val child = host.addChild(Fragment())
        host.boomerangStore = null

        assertThrows(IllegalStateException::class.java) { child.findBoomerangStore() }
    }

    @Test
    fun a_fragment_with_no_host_at_all_fails() {
        val controller = Robolectric.buildActivity(FragmentActivity::class.java).setup()
        val fragment = Fragment()
        controller.get().supportFragmentManager.beginTransaction().add(fragment, null).commitNow()

        assertThrows(IllegalStateException::class.java) { fragment.findBoomerangStore() }
    }

    @Test
    fun a_child_catches_from_its_hosts_store_after_recreation() {
        addToActivity(HostFragment()).addChild(CatchingChildFragment())
        controller.pause().stop()
        val host = activity.supportFragmentManager.fragments.single() as HostFragment
        host.boomerangStore!!.storeValue(KEY) { putInt("value", 42) }

        // The restored child is created inside the restored host's super.onCreate, before the host creates its store
        controller.recreate()

        val restoredHost = controller.get().supportFragmentManager.fragments.single() as HostFragment
        val restoredChild = restoredHost.childFragmentManager.fragments.single() as CatchingChildFragment
        assertEquals(42, restoredChild.caught)
    }

    class HostActivity : FragmentActivity(), BoomerangStoreHost {
        override var boomerangStore: BoomerangStore? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }
        }

        override fun onSaveInstanceState(outState: Bundle) {
            super.onSaveInstanceState(outState)
            saveBoomerangStoreState(outState)
        }
    }

    class HostFragment : Fragment(), BoomerangStoreHost {
        override var boomerangStore: BoomerangStore? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }
        }

        override fun onSaveInstanceState(outState: Bundle) {
            super.onSaveInstanceState(outState)
            saveBoomerangStoreState(outState)
        }
    }

    class CatchingChildFragment : Fragment() {
        var caught: Int? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            catchBoomerangWithLifecycleEvent(KEY) { caught = it.getInt("value") }
        }
    }

    private companion object {
        const val KEY = "result"
    }
}
