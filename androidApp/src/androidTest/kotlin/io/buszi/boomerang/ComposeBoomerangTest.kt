package io.buszi.boomerang

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What only Android has, on the shared Compose sample: the system back button, and recreating the Activity while a
 * result waits in the store. The rest of the sample is tested once for every platform in `app/src/commonTest`.
 */
@RunWith(AndroidJUnit4::class)
class ComposeBoomerangTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<FullComposePreviewActivity>()

    private fun tap(text: String) {
        composeTestRule.onNodeWithText(text).performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    private fun assertShown(text: String) {
        // A catch on a store change runs in a coroutine on Compose's UI dispatcher, which can wait for the next frame.
        // waitForIdle doesn't always wait for that on a slow emulator, so wait for the text itself.
        try {
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: ComposeTimeoutException) {
            // Show what was on screen instead, the timeout alone says nothing
            throw AssertionError("\"$text\" not shown within 5 s. Screen:\n${composeTestRule.onRoot().printToString()}", timeout)
        }
        composeTestRule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private fun open(sample: String, observableStore: Boolean) {
        if (observableStore) composeTestRule.onNodeWithTag(OBSERVABLE_STORE_SWITCH).performClick()
        tap(sample)
    }

    private fun recreate() {
        composeTestRule.activityRule.scenario.recreate()
        composeTestRule.waitForIdle()
    }

    @Test
    fun plain_store_result_comes_back_through_the_system_back_button() =
        resultComesBackThroughTheSystemBackButton(observableStore = false)

    @Test
    fun observable_store_result_comes_back_through_the_system_back_button() =
        resultComesBackThroughTheSystemBackButton(observableStore = true)

    private fun resultComesBackThroughTheSystemBackButton(observableStore: Boolean) {
        open("Results through the back stack", observableStore)
        tap("Navigate to Intermediate Screen")
        tap("Continue to Result Screen")
        tap("Store Result and Return")
        Espresso.pressBack()

        assertShown("Current result: $RESULT_TEXT")
    }

    @Test
    fun plain_store_a_waiting_result_survives_recreation() = aWaitingResultSurvivesRecreation(observableStore = false)

    @Test
    fun observable_store_a_waiting_result_survives_recreation() =
        aWaitingResultSurvivesRecreation(observableStore = true)

    private fun aWaitingResultSurvivesRecreation(observableStore: Boolean) {
        open("Results through the back stack", observableStore)
        tap("Navigate to Intermediate Screen")
        tap("Continue to Result Screen")
        tap("Store Result and Return")
        assertShown("Intermediate Screen")

        recreate()
        Espresso.pressBack()

        assertShown("Current result: $RESULT_TEXT")
    }

    @Test
    fun observable_store_still_catches_on_visible_screens_after_recreation() {
        open("Two panes on one screen", observableStore = true)
        recreate()

        // The store comes back as an observable store, so the list pane still gets the result right away
        tap("Apples: 0")
        tap("+")
        tap("Save quantity")

        assertShown("Apples: 1")
        assertShown("Results caught by the list: 1")
    }

    @Test
    fun observable_store_a_result_stored_under_the_dialog_survives_recreation() {
        open("A dialog over a screen", observableStore = true)
        tap("Open color dialog")
        tap("Send Red")
        assertShown("Caught on ON_START: Red")

        // The ON_RESUME catcher's value waits in the store while the dialog is open
        recreate()
        tap("Close dialog")

        assertShown("Caught on ON_RESUME: Red")
        assertShown("Caught on ON_START: Red")
    }
}
