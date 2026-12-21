# Module fragment

AndroidX Fragment integration for Boomerang. Provides lifecycle-aware extension functions for catching navigation results in Fragments.

Android only.

## Installation

Replace `<version>` with the latest release shown in the [README](https://github.com/buszi/Boomerang/blob/main/README.md#installation).

```kotlin
implementation("io.github.buszi.boomerang:core:<version>")
implementation("io.github.buszi.boomerang:fragment:<version>")
```

## Setup

Make your Activity implement `BoomerangStoreHost` and initialize the store:

```kotlin
class MainActivity : AppCompatActivity(), BoomerangStoreHost {

    override var boomerangStore: BoomerangStore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }
        setContentView(R.layout.activity_main)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        saveBoomerangStoreState(outState)
    }
}
```

This creates a `DefaultBoomerangStore` and makes it available to all Fragments in the Activity. The store's state is preserved across configuration changes and process death. Any store works the same way: `init` creates it, and it is restored from what its `packState()` saved, so `init` has to create the same kind of store every time.

`createOrRestoreDefaultBoomerangStore` and `saveDefaultBoomerangStoreState` are deprecated in favour of these two. They save the same state, so switching doesn't lose it.

### A store per parent Fragment

A Fragment can host a store for its child Fragments too, for example a Fragment with its own navigation graph. Implement `BoomerangStoreHost` on it and create and save the store the same way as in the Activity:

```kotlin
class CheckoutFlowFragment : Fragment(), BoomerangStoreHost {

    override var boomerangStore: BoomerangStore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createOrRestoreBoomerangStore(savedInstanceState) { DefaultBoomerangStore() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        saveBoomerangStoreState(outState)
    }
}
```

`findBoomerangStore()`, and every catcher, uses the nearest host above the Fragment: its parent Fragment, that Fragment's parent and so on, and finally the Activity. The hosting Fragment itself uses the store above it, like the Activity's Fragments do, so its own results still go to its parent. Results stored in a child store stay there: a screen outside the parent Fragment won't see them.

Compose content in such a Fragment doesn't see its store: `ActivityHostedBoomerangStoreScope` only looks at the Activity.

### Catching on visible screens (experimental)

By default a result is caught on the catching Fragment's lifecycle event. A Fragment that stays visible while a result
is stored, for example a list pane next to a detail pane, or a Fragment under a `DialogFragment` (it stays `RESUMED`),
only gets it the next time it starts. To catch it right away, create an `ObservableBoomerangStore` in the host:

```kotlin
@OptIn(ExperimentalBoomerangApi::class)
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    createOrRestoreBoomerangStore(savedInstanceState) { ObservableBoomerangStore() }
    setContentView(R.layout.activity_main)
}
```

The catching functions don't change. A Fragment starts catching on changes after its lifecycle event first happens, and
keeps watching the store it found then. See [Catching on visible screens](https://github.com/buszi/Boomerang/blob/main/core/MODULE.md#catching-on-visible-screens-experimental) in the core guide for how it works,
the opt-in and the plan for 2.0.0.

## Usage

### Accessing the store

The store is meant to be used from the main thread. See [Threading](https://github.com/buszi/Boomerang/blob/main/core/MODULE.md#threading) in the core module guide.

```kotlin
val store = findBoomerangStore()
```

### Storing a result

```kotlin
class DetailFragment : Fragment() {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<Button>(R.id.selectButton).setOnClickListener {
            findBoomerangStore().storeValue("home_screen_result") {
                putString("selectedItem", "Item 1")
            }
            findNavController().popBackStack()
        }
    }
}
```

### Catching a result

`catchBoomerangWithLifecycleEvent` sets up a lifecycle observer that tries to catch a result when the Fragment reaches a lifecycle event (defaults to `ON_START`). Return `true` to consume it.

```kotlin
class HomeFragment : Fragment() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        catchBoomerangWithLifecycleEvent("home_screen_result") { boomerang ->
            val selectedItem = boomerang.getString("selectedItem")
            true
        }
    }
}
```

To catch on a different lifecycle event:

```kotlin
catchBoomerangWithLifecycleEvent(
    key = "home_screen_result",
    lifecycleEvent = Lifecycle.Event.ON_RESUME
) { boomerang ->
    // ...
    true
}
```

### Event notifications

For signals without data:

```kotlin
// Sending fragment
findBoomerangStore().storeEvent("refresh_needed")

// Receiving fragment
catchEventBoomerangWithLifecycleEvent("refresh_needed") {
    // react to the event
}
```

### Manual catching

You can also catch results outside of lifecycle events:

```kotlin
val store = findBoomerangStore()
store.tryConsumeValue("some_key") { boomerang ->
    // process
    true
}
```

## API Reference

| Component | What it does |
|-----------|-------------|
| `findBoomerangStore()` | Finds the `BoomerangStore` of the nearest host: a parent Fragment or the Activity |
| `catchBoomerangWithLifecycleEvent` | Catches a result at a lifecycle event |
| `catchEventBoomerangWithLifecycleEvent` | Catches an event notification at a lifecycle event |
| `createOrRestoreBoomerangStore` | Creates the store of a `BoomerangStoreHost` with `init`, and restores its saved state |
| `saveBoomerangStoreState` | Saves the store's state to a `Bundle` for configuration changes and process death |

## Requirements

See [Requirements](https://github.com/buszi/Boomerang/blob/main/README.md#requirements) in the README.
