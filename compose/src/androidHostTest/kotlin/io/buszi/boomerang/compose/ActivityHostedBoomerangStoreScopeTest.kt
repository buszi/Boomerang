package io.buszi.boomerang.compose

import android.app.Activity
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The Activity is put into `LocalContext` directly, so the test doesn't need an Activity in a manifest. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class ActivityHostedBoomerangStoreScopeTest {

    @Test
    fun provides_the_store_of_the_activity() = runComposeUiTest {
        val activity = Robolectric.buildActivity(HostActivity::class.java).get()
            .apply { boomerangStore = DefaultBoomerangStore() }
        var provided: BoomerangStore? = null
        setContent {
            CompositionLocalProvider(LocalContext provides ContextThemeWrapper(activity, 0)) {
                ActivityHostedBoomerangStoreScope { provided = LocalBoomerangStore.current }
            }
        }
        waitForIdle()

        assertSame(activity.boomerangStore, provided)
    }

    @Test
    fun fails_if_the_activity_is_not_a_store_host() = runComposeUiTest {
        val activity = Robolectric.buildActivity(Activity::class.java).get()

        val error = assertFailsWith<IllegalStateException> {
            setContent {
                CompositionLocalProvider(LocalContext provides activity) { ActivityHostedBoomerangStoreScope {} }
            }
            waitForIdle()
        }

        assertTrue(error.message!!.contains("BoomerangStoreHost"))
    }

    @Test
    fun fails_if_the_activity_has_not_created_its_store() = runComposeUiTest {
        val activity = Robolectric.buildActivity(HostActivity::class.java).get()

        val error = assertFailsWith<IllegalStateException> {
            setContent {
                CompositionLocalProvider(LocalContext provides activity) { ActivityHostedBoomerangStoreScope {} }
            }
            waitForIdle()
        }

        assertTrue(error.message!!.contains("createOrRestoreBoomerangStore"))
    }

    class HostActivity : Activity(), BoomerangStoreHost {
        override var boomerangStore: BoomerangStore? = null
    }
}
