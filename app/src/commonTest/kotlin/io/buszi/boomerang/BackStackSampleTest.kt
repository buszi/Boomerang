package io.buszi.boomerang

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

/**
 * Results that travel back through the navigation back stack. Every case runs with both stores: the observable store
 * has to behave exactly like the plain one when the catching screen isn't visible.
 */
@OptIn(ExperimentalTestApi::class)
class BackStackSampleTest {

    private fun bothStores(test: (observableStore: Boolean) -> Unit) {
        test(false)
        test(true)
    }

    private fun runSample(observableStore: Boolean, block: ComposeUiTest.() -> Unit) =
        runComposeUiTest {
            openSample("Results through the back stack", observableStore)
            assertShown("Home Screen")
            block()
        }

    private fun ComposeUiTest.openResultScreen() {
        tap("Navigate to Intermediate Screen")
        tap("Continue to Result Screen")
    }

    @Test
    fun a_result_is_caught_after_going_back() = bothStores { observable ->
        runSample(observable) {
            assertShown("Current result: No result yet")
            openResultScreen()
            tap("Store Result and Return")
            goBack()

            assertShown("Current result: $RESULT_TEXT")
        }
    }

    @Test
    fun an_event_is_caught_once_per_stored_event() = bothStores { observable ->
        runSample(observable) {
            openResultScreen()
            tap("Trigger Event and Return")
            goBack()
            assertShown("Events received: 1")

            // Visible again without a new event: nothing is caught a second time
            openResultScreen()
            goBack()
            goBack()
            assertShown("Events received: 1")

            openResultScreen()
            tap("Trigger Event and Return")
            goBack()
            assertShown("Events received: 2")
        }
    }

    @Test
    fun a_serializable_result_is_caught_by_its_type() = bothStores { observable ->
        runSample(observable) {
            openResultScreen()
            tap("Store Serializable Result and Return")
            goBack()

            assertShown("Serializable item: $SERIALIZABLE_RESULT")
        }
    }

    @Test
    fun a_dropped_result_never_arrives() = bothStores { observable ->
        runSample(observable) {
            openResultScreen()
            tap("Store Result and Return")
            tap("Drop Home Result")
            goBack()

            assertShown("Current result: No result yet")
        }
    }

    @Test
    fun a_result_taken_on_the_way_back_does_not_reach_home() = bothStores { observable ->
        runSample(observable) {
            openResultScreen()
            tap("Store Result and Return")
            tap("Take Value")
            assertShown("Taken value: $RESULT_TEXT")
            goBack()

            assertShown("Current result: No result yet")
        }
    }

    @Test
    fun a_result_forwarded_under_the_same_key_reaches_home_once() = bothStores { observable ->
        runSample(observable) {
            tap("Navigate to Intermediate Screen")
            tap("Forwarding to Home: off")
            tap("Continue to Result Screen")
            tap("Store Result and Return")
            // Intermediate caught it and stored the forwarded value. With the observable store, that new value must
            // not make Intermediate catch it again
            goBack()

            assertShown("Current result: $RESULT_TEXT (forwarded)")
        }
    }
}
