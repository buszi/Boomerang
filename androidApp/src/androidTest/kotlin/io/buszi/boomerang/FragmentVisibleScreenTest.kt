package io.buszi.boomerang

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.buszi.boomerang.serialization.kotlinx.serializableKeyOf
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Results stored while the catching Fragment stays visible: the case the experimental observable store is for. The
 * plain-store cases document the behavior without it, so a change to either shows up here.
 */
@RunWith(AndroidJUnit4::class)
class FragmentVisibleScreenTest {

    private var scenario: ActivityScenario<FullFragmentPreviewActivity>? = null

    private fun open(sample: String, observableStore: Boolean) {
        scenario = launchFragmentSample(observableStore)
        tap(sample)
    }

    @After
    fun close() {
        scenario?.close()
    }

    private fun saveQuantity(item: String, plus: Int) {
        tap("Edit $item")
        repeat(plus) { tap("+") }
        tap("Save quantity")
    }

    // Two child Fragments of a parent that hosts their store: no lifecycle event happens when the detail pane saves

    @Test
    fun observable_store_the_list_pane_gets_the_result_right_away() {
        open("Two panes in a parent Fragment", observableStore = true)
        saveQuantity("Apples", plus = 2)

        assertShown("Apples: 2")
        assertShown("Results caught by the list: 1")
    }

    @Test
    fun observable_store_every_save_reaches_the_list_once() {
        open("Two panes in a parent Fragment", observableStore = true)
        saveQuantity("Pears", plus = 1)
        saveQuantity("Plums", plus = 3)

        assertShown("Pears: 1")
        assertShown("Plums: 3")
        assertShown("Results caught by the list: 2")
    }

    @Test
    fun plain_store_the_list_pane_gets_the_result_only_when_it_starts_again() {
        open("Two panes in a parent Fragment", observableStore = false)
        saveQuantity("Apples", plus = 1)

        assertShown("Apples: 0")
        assertShown("Results caught by the list: 0")
        // The value went to the parent Fragment's store, not the Activity's
        scenario!!.onActivity { activity ->
            assertNull(activity.boomerangStore!!.getValue(serializableKeyOf<QuantityChanged>()))
        }

        tap("Open a screen on top")
        pressBack()
        assertShown("Apples: 1")
        assertShown("Results caught by the list: 1")
    }

    @Test
    fun plain_store_a_result_waiting_in_the_parents_store_survives_recreation() {
        open("Two panes in a parent Fragment", observableStore = false)
        saveQuantity("Plums", plus = 2)
        assertShown("Plums: 0")

        // The parent saves its store; after recreation the list pane starts again and catches the value
        scenario!!.recreate()

        assertShown("Plums: 2")
        assertShown("Results caught by the list: 1")
    }

    @Test
    fun observable_store_still_catches_on_visible_panes_after_recreation() {
        open("Two panes in a parent Fragment", observableStore = true)
        scenario!!.recreate()

        // The parent's store comes back as an observable store, and the restored panes catch on changes again
        saveQuantity("Pears", plus = 2)

        assertShown("Pears: 2")
        assertShown("Results caught by the list: 1")
    }

    // A DialogFragment over a Fragment: the Fragment under it stays RESUMED, no lifecycle event happens at all

    @Test
    fun observable_store_both_catchers_get_the_result_while_the_dialog_is_open() {
        open("A dialog over a Fragment", observableStore = true)
        tap("Open color dialog")
        tap("Send Red")

        scenario!!.assertShownUnderDialog("Caught on ON_START: Red")
        scenario!!.assertShownUnderDialog("Caught on ON_RESUME: Red")
    }

    @Test
    fun observable_store_a_color_sent_after_the_first_one_is_caught_too() {
        open("A dialog over a Fragment", observableStore = true)
        tap("Open color dialog")
        tap("Send Red")
        tap("Send Blue")

        scenario!!.assertShownUnderDialog("Caught on ON_START: Blue")
        scenario!!.assertShownUnderDialog("Caught on ON_RESUME: Blue")
    }

    @Test
    fun plain_store_the_result_waits_until_the_fragment_starts_again() {
        open("A dialog over a Fragment", observableStore = false)
        tap("Open color dialog")
        tap("Send Red")
        tap("Close dialog")

        // Closing a DialogFragment doesn't change the lifecycle of the Fragment under it
        assertShown("Caught on ON_START: nothing yet")
        assertShown("Caught on ON_RESUME: nothing yet")

        tap("Open a screen on top")
        pressBack()
        assertShown("Caught on ON_START: Red")
        assertShown("Caught on ON_RESUME: Red")
    }
}
