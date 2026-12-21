package io.buszi.boomerang

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.pressBack
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Results that travel back through the Fragment back stack. Every case runs with both stores: the observable store has
 * to behave exactly like the plain one when the catching Fragment isn't visible.
 */
@RunWith(Parameterized::class)
class FragmentBackStackTest(private val observableStore: Boolean) {

    private lateinit var scenario: ActivityScenario<FullFragmentPreviewActivity>

    @Before
    fun openSample() {
        scenario = launchFragmentSample(observableStore)
        tap("Results through the back stack")
        assertShown("Home Fragment")
    }

    @After
    fun close() {
        scenario.close()
    }

    private fun openResultFragment() {
        tap("Navigate to Intermediate Fragment")
        tap("Continue to Result Fragment")
    }

    @Test
    fun a_result_is_caught_after_going_back() {
        assertShown("Current result: No result yet")
        openResultFragment()
        tap("Store Result and Return")
        pressBack()

        assertShown("Current result: $RESULT_TEXT")
    }

    @Test
    fun an_event_is_caught_once_per_stored_event() {
        openResultFragment()
        tap("Trigger Event and Return")
        pressBack()
        assertShown("Events received: 1")

        // Visible again without a new event: nothing is caught a second time
        openResultFragment()
        pressBack()
        pressBack()
        assertShown("Events received: 1")

        openResultFragment()
        tap("Trigger Event and Return")
        pressBack()
        assertShown("Events received: 2")
    }

    @Test
    fun a_serializable_result_is_caught_by_its_type() {
        openResultFragment()
        tap("Store Serializable Result and Return")
        pressBack()

        assertShown("Serializable item: $SERIALIZABLE_RESULT")
    }

    @Test
    fun a_dropped_result_never_arrives() {
        openResultFragment()
        tap("Store Result and Return")
        tap("Drop Home Result")
        pressBack()

        assertShown("Current result: No result yet")
    }

    @Test
    fun a_result_taken_on_the_way_back_does_not_reach_home() {
        openResultFragment()
        tap("Store Result and Return")
        tap("Take Value")
        assertShown("Taken value: $RESULT_TEXT")
        pressBack()

        assertShown("Current result: No result yet")
    }

    @Test
    fun a_result_forwarded_under_the_same_key_reaches_home_once() {
        tap("Navigate to Intermediate Fragment")
        tap("Forwarding to Home: off")
        tap("Continue to Result Fragment")
        tap("Store Result and Return")
        // B caught it and stored the forwarded value. With the observable store, that new value must not make B
        // catch it again
        pressBack()

        assertShown("Current result: $RESULT_TEXT (forwarded)")
    }

    @Test
    fun a_waiting_result_survives_recreation() {
        openResultFragment()
        tap("Store Result and Return")
        assertShown("Intermediate Fragment")

        scenario.recreate()
        pressBack()

        assertShown("Current result: $RESULT_TEXT")
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "observableStore={0}")
        fun stores(): List<Boolean> = listOf(false, true)
    }
}
