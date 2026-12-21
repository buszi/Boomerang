package io.buszi.boomerang

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.navigation.fragment.findNavController
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.fragment.createOrRestoreBoomerangStore
import io.buszi.boomerang.fragment.findBoomerangStore
import io.buszi.boomerang.fragment.saveBoomerangStoreState
import io.buszi.boomerang.fragment.serialization.kotlinx.consumeSerializableWithLifecycleEvent
import io.buszi.boomerang.serialization.kotlinx.storeValue

/*
 * A list pane and a detail pane, two child Fragments side by side, like a list-detail layout on a tablet. The detail
 * pane stores the edited quantity and the list pane catches it. Both stay visible, so no lifecycle event happens:
 * with a plain store the list only gets the result the next time it starts, with the observable store right away.
 *
 * The parent Fragment hosts a store of its own for its children: findBoomerangStore in a child finds the nearest
 * BoomerangStoreHost above it, which is this Fragment, not the Activity. The results of the panes stay inside the
 * parent and go away with it.
 */

/** The parent: hosts the two panes and their store. */
class TwoPaneFragment : Fragment(), BoomerangStoreHost {

    override var boomerangStore: BoomerangStore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // super.onCreate restores the panes, before the store exists: they look it up on their lifecycle event
        super.onCreate(savedInstanceState)
        createOrRestoreBoomerangStore(savedInstanceState) { createStore(observableStore) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val content = ScreenBuilder(requireContext()).apply {
            title("Two panes")
            button("Open a screen on top") { findNavController().navigate(R.id.coverFragment) }
        }.column
        content.addView(LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(FrameLayout(context).apply { id = R.id.list_pane }, LinearLayout.LayoutParams(0, MATCH, 1f))
            addView(FrameLayout(context).apply { id = R.id.detail_pane }, LinearLayout.LayoutParams(0, MATCH, 1f))
        }, LinearLayout.LayoutParams(MATCH, MATCH))
        return content
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (childFragmentManager.findFragmentById(R.id.list_pane) == null) {
            childFragmentManager.commit {
                add(R.id.list_pane, ListPaneFragment())
                add(R.id.detail_pane, DetailPaneFragment())
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        saveBoomerangStoreState(outState)
    }

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    }
}

/** Catches the quantities the detail pane saves. */
class ListPaneFragment : Fragment() {
    private var quantities = IntArray(TWO_PANE_ITEMS.size)
    private var resultsCaught = 0

    private var caughtLabel: TextView? = null
    private var itemLabels: List<TextView> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            quantities = it.getIntArray(STATE_QUANTITIES) ?: quantities
            resultsCaught = it.getInt(STATE_CAUGHT)
        }
        consumeSerializableWithLifecycleEvent<QuantityChanged> { change ->
            quantities[TWO_PANE_ITEMS.indexOf(change.item)] = change.quantity
            resultsCaught++
            render()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            label().text = "List pane"
            caughtLabel = label()
            itemLabels = TWO_PANE_ITEMS.map { label() }
        }.also { render() }

    override fun onDestroyView() {
        super.onDestroyView()
        caughtLabel = null
        itemLabels = emptyList()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray(STATE_QUANTITIES, quantities)
        outState.putInt(STATE_CAUGHT, resultsCaught)
    }

    private fun render() {
        caughtLabel?.text = "Results caught by the list: $resultsCaught"
        itemLabels.forEachIndexed { index, label -> label.text = "${TWO_PANE_ITEMS[index]}: ${quantities[index]}" }
    }

    private companion object {
        const val STATE_QUANTITIES = "quantities"
        const val STATE_CAUGHT = "caught"
    }
}

/** Edits a quantity and stores it for the list pane. */
class DetailPaneFragment : Fragment() {
    private var item = TWO_PANE_ITEMS.first()
    private var draft = 0

    private var itemLabel: TextView? = null
    private var draftLabel: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.let {
            item = it.getString(STATE_ITEM) ?: item
            draft = it.getInt(STATE_DRAFT)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            itemLabel = label()
            TWO_PANE_ITEMS.forEach { candidate ->
                button("Edit $candidate") {
                    item = candidate
                    draft = 0
                    render()
                }
            }
            draftLabel = label()
            button("-") { draft--; render() }
            button("+") { draft++; render() }
            // The nearest host is the parent TwoPaneFragment, so this goes to its store
            button("Save quantity") { findBoomerangStore().storeValue(QuantityChanged(item, draft)) }
        }.also { render() }

    override fun onDestroyView() {
        super.onDestroyView()
        itemLabel = null
        draftLabel = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_ITEM, item)
        outState.putInt(STATE_DRAFT, draft)
    }

    private fun render() {
        itemLabel?.text = "Detail pane: $item"
        draftLabel?.text = "Draft: $draft"
    }

    private companion object {
        const val STATE_ITEM = "item"
        const val STATE_DRAFT = "draft"
    }
}
