package io.buszi.boomerang.fragment

import android.os.Bundle
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.DefaultBoomerangStore

/**
 * Extension function for BoomerangStoreHost that creates a new DefaultBoomerangStore or restores one from a saved state.
 * This function is typically called in a lifecycle-aware component's onCreate method (f.e. Activity) to initialize or restore the DefaultBoomerangStore.
 *
 * Deprecated: [createOrRestoreBoomerangStore] does the same for any store, for example
 * `createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }`. It uses the same saved state, so
 * the two can be swapped without losing it.
 *
 * @param savedInstanceState The Bundle containing the saved state, or null if there is no saved state
 */
@Deprecated(
    message = "Use createOrRestoreBoomerangStore, which works with any store.",
    replaceWith = ReplaceWith(
        "createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }",
        "io.buszi.boomerang.fragment.createOrRestoreBoomerangStore",
        "io.buszi.boomerang.core.DefaultBoomerangStore",
    ),
)
public fun BoomerangStoreHost.createOrRestoreDefaultBoomerangStore(savedInstanceState: Bundle?) {
    createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }
}

/**
 * Extension function for BoomerangStoreHost that saves the state of a DefaultBoomerangStore to a Bundle.
 * This function is typically called in a lifecycle-aware component's onSaveInstanceState method (f.e. Activity) to save the DefaultBoomerangStore's state.
 *
 * Deprecated: [saveBoomerangStoreState] does the same for any store. It uses the same saved state, so the two can be
 * swapped without losing it.
 *
 * @param outState The Bundle to save the state to
 * @throws IllegalStateException if the BoomerangStore was not created, or is not a DefaultBoomerangStore
 */
@Deprecated(
    message = "Use saveBoomerangStoreState, which works with any store.",
    replaceWith = ReplaceWith(
        "saveBoomerangStoreState(outState)",
        "io.buszi.boomerang.fragment.saveBoomerangStoreState",
    ),
)
public fun BoomerangStoreHost.saveDefaultBoomerangStoreState(outState: Bundle) {
    when (boomerangStore) {
        null -> error("BoomerangStore was not initialized. Call createOrRestoreDefaultBoomerangStore in onCreate first.")
        !is DefaultBoomerangStore ->
            error("Saving custom BoomerangStore implementation state is not supported by saveDefaultBoomerangStoreState function.")
        else -> saveBoomerangStoreState(outState)
    }
}
