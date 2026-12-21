package io.buszi.boomerang.core

/**
 * Interface for a component that hosts a BoomerangStore.
 * This interface is typically implemented by Activities, or by Fragments that provide a store of their own to their child Fragments.
 * A Fragment uses the store of the nearest host above it (see findBoomerangStore in the fragment module).
 * Implementation of this interface is required for Fragments and mixed navigation result to work.
 * To create the store and save its state, use createOrRestoreBoomerangStore and saveBoomerangStoreState in the fragment module.
 * [Example implementation](https://github.com/buszi/Boomerang/blob/main/androidApp/src/main/kotlin/io/buszi/boomerang/FullFragmentPreviewActivity.kt)
 */
public interface BoomerangStoreHost {
    /**
     * The BoomerangStore hosted by this component. Should be null by default.
     * This property can be null if the store has not been initialized yet or has been destroyed.
     */
    public var boomerangStore: BoomerangStore?
}
