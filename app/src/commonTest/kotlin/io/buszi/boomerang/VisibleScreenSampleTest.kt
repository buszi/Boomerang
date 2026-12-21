package io.buszi.boomerang

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

/**
 * Results stored while the catching screen stays visible: the case the experimental observable store is for. The
 * plain-store cases document the behavior without it, so a change to either shows up here.
 */
@OptIn(ExperimentalTestApi::class)
class VisibleScreenSampleTest {

    // Two panes on one screen: no lifecycle event happens when the detail pane saves

    @Test
    fun observable_store_the_list_pane_gets_the_result_right_away() = runComposeUiTest {
        openSample("Two panes on one screen", observableStore = true)
        tap("Apples: 0")
        tap("+")
        tap("+")
        tap("Save quantity")

        assertShown("Apples: 2")
        assertShown("Results caught by the list: 1")
    }

    @Test
    fun observable_store_every_save_reaches_the_list_once() = runComposeUiTest {
        openSample("Two panes on one screen", observableStore = true)
        tap("Pears: 0")
        tap("+")
        tap("Save quantity")
        tap("+")
        tap("+")
        tap("Save quantity")
        tap("Plums: 0")
        tap("-")
        tap("Save quantity")

        assertShown("Pears: 3")
        assertShown("Plums: -1")
        assertShown("Results caught by the list: 3")
    }

    @Test
    fun plain_store_the_list_pane_gets_the_result_only_when_the_screen_starts_again() = runComposeUiTest {
        openSample("Two panes on one screen", observableStore = false)
        tap("Apples: 0")
        tap("+")
        tap("Save quantity")

        assertShown("Apples: 0")
        assertShown("Results caught by the list: 0")

        // The value waits in the store: a new list screen catches it when it starts
        goBack()
        tap("Two panes on one screen")
        assertShown("Apples: 1")
        assertShown("Results caught by the list: 1")
    }

    // A dialog destination over a screen: the screen under it goes from RESUMED to STARTED

    @Test
    fun observable_store_an_on_start_catcher_gets_the_result_while_the_dialog_is_open() = runComposeUiTest {
        openSample("A dialog over a screen", observableStore = true)
        tap("Open color dialog")
        tap("Send Red")

        assertShown("Caught on ON_START: Red")
        // The screen is only STARTED under the dialog, so the ON_RESUME catcher waits
        assertShown("Caught on ON_RESUME: nothing yet")

        tap("Close dialog")
        assertShown("Caught on ON_RESUME: Red")
    }

    @Test
    fun observable_store_the_last_color_sent_while_the_dialog_is_open_wins_on_resume() = runComposeUiTest {
        openSample("A dialog over a screen", observableStore = true)
        tap("Open color dialog")
        tap("Send Red")
        tap("Send Blue")
        assertShown("Caught on ON_START: Blue")

        tap("Close dialog")
        assertShown("Caught on ON_RESUME: Blue")
    }

    @Test
    fun plain_store_only_the_on_resume_catcher_gets_the_result_when_the_dialog_closes() = runComposeUiTest {
        openSample("A dialog over a screen", observableStore = false)
        tap("Open color dialog")
        tap("Send Red")
        tap("Close dialog")

        assertShown("Caught on ON_RESUME: Red")
        // ON_START doesn't happen again when a dialog closes
        assertShown("Caught on ON_START: nothing yet")
    }
}
