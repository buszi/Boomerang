package io.buszi.boomerang

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.PerformException
import androidx.test.espresso.ViewInteraction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue

/** Opens the Fragment demo with the plain or the observable store. Close the returned scenario after the test. */
internal fun launchFragmentSample(observableStore: Boolean): ActivityScenario<FullFragmentPreviewActivity> =
    ActivityScenario.launch(
        FullFragmentPreviewActivity.intent(ApplicationProvider.getApplicationContext(), observableStore),
    )

/** Clicks the view with [text], scrolling to it first if it is in a scrollable screen. */
internal fun tap(text: String) {
    onView(withText(text)).scrollToIfScrollable().perform(click())
}

/** Asserts that a view with exactly [text] is shown, in the window that has focus. */
internal fun assertShown(text: String) {
    onView(withText(text)).scrollToIfScrollable().check(matches(isDisplayed()))
}

/**
 * Asserts that the Activity shows a text view with exactly [text] while a dialog is open. Espresso only checks the
 * window that has focus, which is the dialog's, so this reads the Activity's views directly.
 */
internal fun ActivityScenario<FullFragmentPreviewActivity>.assertShownUnderDialog(text: String) {
    InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    onActivity { activity ->
        val texts = activity.window.decorView.textViews().map { it.text.toString() }.toList()
        assertTrue("\"$text\" not found under the dialog in $texts", text in texts)
    }
}

private fun View.textViews(): Sequence<TextView> = when (this) {
    is TextView -> sequenceOf(this)
    is ViewGroup -> (0 until childCount).asSequence().flatMap { getChildAt(it).textViews() }
    else -> emptySequence()
}

private fun ViewInteraction.scrollToIfScrollable(): ViewInteraction = try {
    perform(scrollTo())
} catch (_: PerformException) {
    // Not in a ScrollView
    this
}
