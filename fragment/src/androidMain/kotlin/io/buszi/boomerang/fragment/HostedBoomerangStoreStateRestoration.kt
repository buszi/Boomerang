package io.buszi.boomerang.fragment

import android.os.Bundle
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.BoomerangStoreHost
import io.buszi.boomerang.core.toBoomerang
import io.buszi.boomerang.core.toBundle

/**
 * Key the store's state is saved under in the host's `Bundle`. The deprecated `Default` functions use it too, so state
 * saved by one pair can be restored by the other.
 */
internal const val BOOMERANG_STORE_STATE_KEY: String = "default_boomerang_store_state_key"

/**
 * Creates the host's [BoomerangStore] with [init], and restores its state if [savedInstanceState] has some.
 * Call it in the Activity's `onCreate`, after `super.onCreate`, and save the state with [saveBoomerangStoreState].
 *
 * ```
 * createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }
 * ```
 *
 * [init] has to create the same kind of store every time, so it can read the state the previous one saved: the store
 * is restored with `init().restoreState(…)`, the same way `rememberBoomerangStore` restores one in Compose.
 * To catch results on Fragments that stay visible, create an `ObservableBoomerangStore()` (experimental) here.
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/androidApp/src/main/kotlin/io/buszi/boomerang/FullFragmentPreviewActivity.kt)
 *
 * @param savedInstanceState The Bundle containing the saved state, or null if there is no saved state
 * @param init Creates an empty store
 */
public fun BoomerangStoreHost.createOrRestoreBoomerangStore(
    savedInstanceState: Bundle?,
    init: () -> BoomerangStore,
) {
    val savedState = savedInstanceState?.getBundle(BOOMERANG_STORE_STATE_KEY)
    boomerangStore = init().apply {
        if (savedState != null) restoreState(savedState.toBoomerang())
    }
}

/**
 * Saves the state of the host's [BoomerangStore] to [outState], so [createOrRestoreBoomerangStore] can restore it
 * after a configuration change or process death. Call it in the Activity's `onSaveInstanceState`.
 * Works for any store, because it saves what [BoomerangStore.packState] returns.
 * [Example usage](https://github.com/buszi/Boomerang/blob/main/androidApp/src/main/kotlin/io/buszi/boomerang/FullFragmentPreviewActivity.kt)
 *
 * @param outState The Bundle to save the state to
 * @throws IllegalStateException if the host has no store, because [createOrRestoreBoomerangStore] wasn't called
 */
public fun BoomerangStoreHost.saveBoomerangStoreState(outState: Bundle) {
    val store = checkNotNull(boomerangStore) {
        "This BoomerangStoreHost has no BoomerangStore to save. Create it with createOrRestoreBoomerangStore in onCreate."
    }
    outState.putBundle(BOOMERANG_STORE_STATE_KEY, store.packState().toBundle())
}
