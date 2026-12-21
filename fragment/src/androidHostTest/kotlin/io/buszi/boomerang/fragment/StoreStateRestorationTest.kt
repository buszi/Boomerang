package io.buszi.boomerang.fragment

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.core.storeValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalBoomerangApi::class)
@RunWith(RobolectricTestRunner::class)
class StoreStateRestorationTest {

    @Before
    fun resetActivityStore() {
        GenericHostActivity.init = { DefaultBoomerangStore() }
    }

    @Test
    fun a_store_comes_back_with_its_values_after_recreation() {
        val controller = Robolectric.buildActivity(GenericHostActivity::class.java).setup()
        controller.get().boomerangStore!!.storeValue(KEY) { putInt("value", 42) }

        controller.recreate()

        val store = controller.get().boomerangStore!!
        assertTrue(store is DefaultBoomerangStore)
        assertEquals(42, store.getValue(KEY)?.getInt("value"))
    }

    @Test
    fun an_observable_store_comes_back_as_an_observable_store() {
        GenericHostActivity.init = { ObservableBoomerangStore() }
        val controller = Robolectric.buildActivity(GenericHostActivity::class.java).setup()
        controller.get().boomerangStore!!.storeValue(KEY) { putInt("value", 42) }

        controller.recreate()

        val store = controller.get().boomerangStore!!
        assertTrue(store is ObservableBoomerangStore)
        assertEquals(42, store.getValue(KEY)?.getInt("value"))
    }

    @Test
    fun without_saved_state_the_store_is_new_and_empty() {
        val host = object : BoomerangStoreHost {
            override var boomerangStore: BoomerangStore? = null
        }

        host.createOrRestoreBoomerangStore(null) { DefaultBoomerangStore() }

        assertNull(host.boomerangStore!!.getValue(KEY))
    }

    @Test
    fun saving_without_a_store_says_how_to_create_one() {
        val host = object : BoomerangStoreHost {
            override var boomerangStore: BoomerangStore? = null
        }

        val error = assertThrows(IllegalStateException::class.java) { host.saveBoomerangStoreState(Bundle()) }

        assertTrue(error.message!!.contains("createOrRestoreBoomerangStore"))
    }

    @Suppress("DEPRECATION")
    @Test
    fun state_saved_by_the_deprecated_functions_is_restored_by_the_new_ones() {
        val old = object : BoomerangStoreHost {
            override var boomerangStore: BoomerangStore? = null
        }
        old.createOrRestoreDefaultBoomerangStore(null)
        old.boomerangStore!!.storeValue(KEY) { putInt("value", 42) }
        val saved = Bundle().also { old.saveDefaultBoomerangStoreState(it) }

        val new = object : BoomerangStoreHost {
            override var boomerangStore: BoomerangStore? = null
        }
        new.createOrRestoreBoomerangStore(saved) { ObservableBoomerangStore() }

        assertEquals(42, new.boomerangStore!!.getValue(KEY)?.getInt("value"))
    }

    @Suppress("DEPRECATION")
    @Test
    fun the_deprecated_save_still_rejects_a_store_that_is_not_a_DefaultBoomerangStore() {
        val host = object : BoomerangStoreHost {
            override var boomerangStore: BoomerangStore? = ObservableBoomerangStore()
        }

        assertThrows(IllegalStateException::class.java) { host.saveDefaultBoomerangStoreState(Bundle()) }
    }

    class GenericHostActivity : FragmentActivity(), BoomerangStoreHost {
        override var boomerangStore: BoomerangStore? = null

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            createOrRestoreBoomerangStore(savedInstanceState, init)
        }

        override fun onSaveInstanceState(outState: Bundle) {
            super.onSaveInstanceState(outState)
            saveBoomerangStoreState(outState)
        }

        companion object {
            var init: () -> BoomerangStore = { DefaultBoomerangStore() }
        }
    }

    private companion object {
        const val KEY = "result"
    }
}
