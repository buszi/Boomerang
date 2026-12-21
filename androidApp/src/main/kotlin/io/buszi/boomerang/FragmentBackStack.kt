package io.buszi.boomerang

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import io.buszi.boomerang.core.BoomerangCatcher
import io.buszi.boomerang.core.boomerangOf
import io.buszi.boomerang.fragment.catchBoomerangWithLifecycleEvent
import io.buszi.boomerang.fragment.catchEventBoomerangWithLifecycleEvent
import io.buszi.boomerang.fragment.findBoomerangStore
import io.buszi.boomerang.fragment.serialization.kotlinx.consumeSerializableWithLifecycleEvent
import io.buszi.boomerang.serialization.kotlinx.storeValue

/*
 * The classic flow, like the Compose sample's: Home (A) opens Intermediate (B), which opens Result (C). C stores a
 * value and goes back, and A catches it when it is visible again. B can drop the value, take it for itself, forward
 * it, or recreate the Activity while the value waits in the store.
 *
 * Catchers are registered in onCreate, once per Fragment. Their state is kept in onSaveInstanceState, because a caught
 * value is gone from the store.
 */

internal const val FRAGMENT_A_KEY = "fragment_a"
internal const val FRAGMENT_A_EVENT_KEY = "fragment_a_event"

/** Home: catches a plain value, an event, and a serializable value keyed by its type. */
class FragmentA : Fragment() {
    private var result: String? = null
    private var eventCount = 0
    private var serializableItem: String? = null

    private var resultLabel: TextView? = null
    private var eventLabel: TextView? = null
    private var serializableLabel: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            result = it.getString(STATE_RESULT)
            eventCount = it.getInt(STATE_EVENT_COUNT)
            serializableItem = it.getString(STATE_SERIALIZABLE)
        }

        // Caught on ON_START, so when this Fragment is visible again after C goes back
        catchBoomerangWithLifecycleEvent(FRAGMENT_A_KEY) { boomerang ->
            result = boomerang.getString("result")
            render()
        }
        catchEventBoomerangWithLifecycleEvent(FRAGMENT_A_EVENT_KEY) {
            eventCount++
            render()
        }
        consumeSerializableWithLifecycleEvent<SerializableResult> { item ->
            serializableItem = item.toString()
            render()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            title("Home Fragment")
            resultLabel = label()
            eventLabel = label()
            serializableLabel = label()
            button("Navigate to Intermediate Fragment") { findNavController().navigate(R.id.navigateB) }
            button("Clear") {
                result = null
                eventCount = 0
                serializableItem = null
                render()
            }
        }.also { render() }

    override fun onDestroyView() {
        super.onDestroyView()
        resultLabel = null
        eventLabel = null
        serializableLabel = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_RESULT, result)
        outState.putInt(STATE_EVENT_COUNT, eventCount)
        outState.putString(STATE_SERIALIZABLE, serializableItem)
    }

    private fun render() {
        resultLabel?.text = "Current result: ${result ?: "No result yet"}"
        eventLabel?.text = "Events received: $eventCount"
        serializableLabel?.text = "Serializable item: ${serializableItem ?: "No item yet"}"
    }

    private companion object {
        const val STATE_RESULT = "result"
        const val STATE_EVENT_COUNT = "event_count"
        const val STATE_SERIALIZABLE = "serializable"
    }
}

/** Intermediate: works with A's value on the way back. */
class FragmentB : Fragment() {
    private var takenValue: String? = null
    private var forwardToHome = false

    private var takenLabel: TextView? = null
    private var forwardButton: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            takenValue = it.getString(STATE_TAKEN)
            forwardToHome = it.getBoolean(STATE_FORWARD)
        }

        // Forwarding: catch C's value on the way back and store a changed one under the same key for A. The catcher
        // stores the value itself, and Boomerang keeps it for A instead of removing it. Returning false leaves the
        // value for A when forwarding is off.
        catchBoomerangWithLifecycleEvent(FRAGMENT_A_KEY, catcher = BoomerangCatcher { boomerang ->
            if (!forwardToHome) return@BoomerangCatcher false
            findBoomerangStore().storeValue(
                FRAGMENT_A_KEY,
                boomerangOf("result" to "${boomerang.getString("result")} (forwarded)"),
            )
            true
        })
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            title("Intermediate Fragment")
            takenLabel = label()
            button("Continue to Result Fragment") { findNavController().navigate(R.id.navigateC) }
            forwardButton = button("") {
                forwardToHome = !forwardToHome
                render()
            }
            button("Drop Home Result") { findBoomerangStore().dropValue(FRAGMENT_A_KEY) }
            button("Take Value") {
                // Take the value for this Fragment, so A doesn't get it
                findBoomerangStore().tryConsumeValue(FRAGMENT_A_KEY) { boomerang ->
                    takenValue = boomerang.getString("result")
                    render()
                    true
                }
            }
            button("Recreate Activity (Config Change)") { requireActivity().recreate() }
        }.also { render() }

    override fun onDestroyView() {
        super.onDestroyView()
        takenLabel = null
        forwardButton = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_TAKEN, takenValue)
        outState.putBoolean(STATE_FORWARD, forwardToHome)
    }

    private fun render() {
        takenLabel?.text = "Taken value: ${takenValue ?: "No value"}"
        forwardButton?.text = if (forwardToHome) "Forwarding to Home: on" else "Forwarding to Home: off"
    }

    private companion object {
        const val STATE_TAKEN = "taken"
        const val STATE_FORWARD = "forward"
    }
}

/** Result: stores a value for A and goes back. */
class FragmentC : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            title("Result Fragment")
            button("Store Result and Return") {
                findBoomerangStore().storeValue(FRAGMENT_A_KEY, boomerangOf("result" to RESULT_TEXT))
                findNavController().popBackStack()
            }
            button("Trigger Event and Return") {
                findBoomerangStore().storeEvent(FRAGMENT_A_EVENT_KEY)
                findNavController().popBackStack()
            }
            button("Store Serializable Result and Return") {
                findBoomerangStore().storeValue(SERIALIZABLE_RESULT)
                findNavController().popBackStack()
            }
        }
}
