package io.buszi.boomerang

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

/** Shows the sample app, with the observable store if [observableStore], and opens the sample named [sample]. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.openSample(sample: String, observableStore: Boolean) {
    setContent { ComposePreviewApp(recreateApp = {}) }
    if (observableStore) onNodeWithTag(OBSERVABLE_STORE_SWITCH).performClick()
    tap(sample)
}

/** Clicks the node with [text], scrolling to it first if it is in a scrollable screen. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.tap(text: String) {
    val node = onNodeWithText(text)
    scrollToIfScrollable(node)
    node.performClick()
    waitForIdle()
}

/** Scrolls to [node] if it is in a scrollable screen; a pane without scrolling has nothing to scroll. */
private fun scrollToIfScrollable(node: SemanticsNodeInteraction) {
    try {
        node.performScrollTo()
    } catch (_: AssertionError) {
        // Not in a scrollable container
    }
}

/** The in-app back button, which works the same on every platform. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.goBack() {
    onNodeWithContentDescription(BACK).performClick()
    waitForIdle()
}

/** Asserts that a node with exactly [text] is shown. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.assertShown(text: String) {
    val node = onNodeWithText(text)
    scrollToIfScrollable(node)
    node.assertIsDisplayed()
}
