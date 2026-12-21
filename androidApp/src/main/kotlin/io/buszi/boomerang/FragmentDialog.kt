package io.buszi.boomerang

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import io.buszi.boomerang.core.boomerangOf
import io.buszi.boomerang.fragment.catchBoomerangWithLifecycleEvent
import io.buszi.boomerang.fragment.findBoomerangStore

/*
 * A DialogFragment over a Fragment. Unlike a Compose dialog destination, showing a DialogFragment doesn't change the
 * lifecycle of the Fragment under it: it stays RESUMED. The dialog stores the same color for two catchers, one on
 * ON_START and one on ON_RESUME.
 *
 * - With the observable store both catch it while the dialog is still open.
 * - With a plain store neither does, not even when the dialog closes: no lifecycle event happens. The values wait in
 *   the store until the Fragment is started again, for example after a screen on top of it goes back.
 */

internal const val FRAGMENT_COLOR_ON_START_KEY = "fragment_color_on_start"
internal const val FRAGMENT_COLOR_ON_RESUME_KEY = "fragment_color_on_resume"

/** The Fragment the dialog is shown over. */
class DialogHostFragment : Fragment() {
    private var onStartColor: String? = null
    private var onResumeColor: String? = null

    private var onStartLabel: TextView? = null
    private var onResumeLabel: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            onStartColor = it.getString(STATE_ON_START)
            onResumeColor = it.getString(STATE_ON_RESUME)
        }
        catchBoomerangWithLifecycleEvent(FRAGMENT_COLOR_ON_START_KEY) { boomerang ->
            onStartColor = boomerang.getString("color")
            render()
        }
        catchBoomerangWithLifecycleEvent(FRAGMENT_COLOR_ON_RESUME_KEY, Lifecycle.Event.ON_RESUME) { boomerang ->
            onResumeColor = boomerang.getString("color")
            render()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            title("Dialog over a Fragment")
            onStartLabel = label()
            onResumeLabel = label()
            button("Open color dialog") { ColorDialogFragment().show(childFragmentManager, ColorDialogFragment.TAG) }
            button("Open a screen on top") { findNavController().navigate(R.id.coverFragment) }
        }.also { render() }

    override fun onDestroyView() {
        super.onDestroyView()
        onStartLabel = null
        onResumeLabel = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_ON_START, onStartColor)
        outState.putString(STATE_ON_RESUME, onResumeColor)
    }

    private fun render() {
        onStartLabel?.text = "Caught on ON_START: ${onStartColor ?: "nothing yet"}"
        onResumeLabel?.text = "Caught on ON_RESUME: ${onResumeColor ?: "nothing yet"}"
    }

    private companion object {
        const val STATE_ON_START = "on_start"
        const val STATE_ON_RESUME = "on_resume"
    }
}

/** Stores colors while it stays open. Its parent isn't a store host, so it uses the Activity's store. */
class ColorDialogFragment : DialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            title("Pick a color")
            DIALOG_COLORS.forEach { color ->
                button("Send $color") {
                    findBoomerangStore().storeValue(FRAGMENT_COLOR_ON_START_KEY, boomerangOf("color" to color))
                    findBoomerangStore().storeValue(FRAGMENT_COLOR_ON_RESUME_KEY, boomerangOf("color" to color))
                }
            }
            button("Close dialog") { dismiss() }
        }

    companion object {
        const val TAG = "color_dialog"
    }
}
