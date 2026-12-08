package io.buszi.boomerang.compose

import android.app.Activity
import android.content.ContextWrapper
import android.view.ContextThemeWrapper
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertNull
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
class FindActivityTest {

    private val activity = Robolectric.buildActivity(Activity::class.java).get()

    @Test
    fun activity_is_found_directly() {
        assertSame(activity, activity.findActivity())
    }

    @Test
    fun activity_is_found_through_wrappers() {
        val wrapped = ContextWrapper(ContextThemeWrapper(activity, 0))
        assertSame(activity, wrapped.findActivity())
    }

    @Test
    fun application_context_has_no_activity() {
        assertNull(RuntimeEnvironment.getApplication().findActivity())
    }
}
