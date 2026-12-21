package io.buszi.boomerang.fragment

import androidx.fragment.app.Fragment
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost

/**
 * Extension function for Fragment that finds the BoomerangStore of the nearest [BoomerangStoreHost] above it: its parent
 * Fragment, that Fragment's parent and so on, and finally its Activity. The Fragment itself is not checked, so a Fragment
 * that hosts a store for its child Fragments uses the store above it for its own results, like the Activity does.
 *
 * This lets a parent Fragment, for example one with its own navigation graph, keep the results of its children in a
 * store of its own. Create and save that store the same way as in an Activity, with [createOrRestoreBoomerangStore]
 * and [saveBoomerangStoreState].
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/androidApp/src/main/kotlin/io/buszi/boomerang/FullFragmentPreviewActivity.kt)
 *
 * @return The BoomerangStore of the nearest host
 * @throws IllegalStateException if the Fragment is not attached to an Activity, if no parent Fragment and not the
 * Activity implements BoomerangStoreHost, or if the nearest host has no BoomerangStore
 */
public fun Fragment.findBoomerangStore(): BoomerangStore {
    val currentActivity = activity ?: error("This Fragment was not attached to an Activity yet.")
    val storeHost = findParentBoomerangStoreHost()
        ?: currentActivity as? BoomerangStoreHost
        ?: error("Neither a parent Fragment nor the Activity this Fragment is hosted in implements BoomerangStoreHost.")
    // The nearest host is used even without a store: falling back to one further up would split the results
    // between two stores
    val store = storeHost.boomerangStore
        ?: error("BoomerangStore not initialized inside the host ${storeHost::class.simpleName}. Either the function was used after the host got destroyed or you forgot to initialize the store with f.e. createOrRestoreBoomerangStore.")
    return store
}

/** The nearest parent Fragment that is a [BoomerangStoreHost], not counting this Fragment. */
private fun Fragment.findParentBoomerangStoreHost(): BoomerangStoreHost? {
    var parent = parentFragment
    while (parent != null) {
        if (parent is BoomerangStoreHost) return parent
        parent = parent.parentFragment
    }
    return null
}
