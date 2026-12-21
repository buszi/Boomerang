package io.buszi.boomerang

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.ObservableBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi
import io.buszi.boomerang.fragment.createOrRestoreBoomerangStore
import io.buszi.boomerang.fragment.saveBoomerangStoreState

/**
 * The Fragment demo. The Activity hosts the store for its Fragments, a plain [DefaultBoomerangStore] or, with
 * [EXTRA_OBSERVABLE_STORE], an [ObservableBoomerangStore] (experimental). The screens are the same for both, like in
 * the Compose sample.
 */
class FullFragmentPreviewActivity : AppCompatActivity(), BoomerangStoreHost {

    override var boomerangStore: BoomerangStore? = null

    /** Whether this Activity uses the observable store. Parent Fragments with a store of their own use it too. */
    val observableStore: Boolean get() = intent.getBooleanExtra(EXTRA_OBSERVABLE_STORE, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // After super.onCreate, and with the same kind of store every time, so the saved state can be restored
        createOrRestoreBoomerangStore(savedInstanceState) { createStore(observableStore) }
        setContentView(R.layout.full_fragment_preview_activity_layout)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        saveBoomerangStoreState(outState)
    }

    companion object {
        const val EXTRA_OBSERVABLE_STORE = "observable_store"

        fun intent(context: Context, observableStore: Boolean): Intent =
            Intent(context, FullFragmentPreviewActivity::class.java)
                .putExtra(EXTRA_OBSERVABLE_STORE, observableStore)
    }
}

@OptIn(ExperimentalBoomerangApi::class)
internal fun createStore(observable: Boolean): BoomerangStore =
    if (observable) ObservableBoomerangStore() else DefaultBoomerangStore()

internal val Fragment.observableStore: Boolean
    get() = (requireActivity() as FullFragmentPreviewActivity).observableStore

/** The start destination: one button per sample. */
class FragmentMenu : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            title("Boomerang Fragment samples")
            label().text = if (observableStore) {
                "Observable store (experimental): results are also caught while the catching Fragment stays visible."
            } else {
                "Plain store: results are caught on the catching Fragment's next lifecycle event."
            }
            button("Results through the back stack") { findNavController().navigate(R.id.fragmentA) }
            button("Two panes in a parent Fragment") { findNavController().navigate(R.id.twoPaneFragment) }
            button("A dialog over a Fragment") { findNavController().navigate(R.id.dialogHostFragment) }
        }
}

/** A screen to open on top of another one, so the one below is stopped and started again when coming back. */
class CoverFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        screen {
            title("Screen on top")
            button("Go back") { findNavController().popBackStack() }
        }
}
