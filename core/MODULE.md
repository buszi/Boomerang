# Module core

The foundation of Boomerang. Defines the core interfaces and platform implementations for storing, retrieving, and processing navigation results between screens.

This module is a dependency of every other Boomerang module. You rarely use it directly -- the Compose and Fragment modules build on top of it -- but it's the right starting point if you're building a custom integration or just want to understand how things work under the hood.

Targets Android, iOS, and Desktop.

## Installation

Replace `<version>` with the latest release shown in the [README](https://github.com/buszi/Boomerang/blob/main/README.md#installation).

```kotlin
implementation("io.github.buszi.boomerang:core:<version>")
```

## Key Concepts

### Boomerang

A typed key-value container for navigation results. Think of it like a `Bundle` that works on every platform. You put values in, pass it through the store, and pull values out on the other side.

Platform implementations:
- **Android** -- `AndroidBoomerang`, backed by `Bundle`
- **iOS / Desktop** -- `MapBoomerang`, backed by `MutableMap`

You create instances through factory functions:

```kotlin
// From key-value pairs
val boomerang = boomerangOf("name" to "Alice", "age" to 30)

// With a builder
val boomerang = buildBoomerang {
    putString("name", "Alice")
    putInt("age", 30)
}

// Empty
val boomerang = emptyBoomerang()
```

### BoomerangStore

The central store that holds navigation results. One screen writes to it, another reads from it.

```kotlin
interface BoomerangStore {
    fun getValue(key: String): Boomerang?
    fun storeValue(key: String, value: Boomerang)
    fun storeEvent(key: String)
    fun dropValue(key: String)
    fun tryConsumeValue(key: String, catcher: BoomerangCatcher)
    fun packState(): Boomerang
    fun restoreState(boomerang: Boomerang)
}
```

`DefaultBoomerangStore` is the built-in implementation. It stores entries in a `MutableMap` and supports packing/restoring its state for surviving configuration changes and process death.

### BoomerangCatcher

A functional interface that processes a `Boomerang` and returns `true` if it was successfully handled (which removes it from the store):

```kotlin
fun interface BoomerangCatcher {
    fun tryCatch(value: Boomerang): Boolean
}
```

### BoomerangStoreHost

An interface for components that own a `BoomerangStore` -- typically your Activity. Used by the Fragment module and mixed Compose+Fragment setups.

```kotlin
interface BoomerangStoreHost {
    var boomerangStore: BoomerangStore?
}
```

## Usage

Most of the time you'll interact with the store through the Compose or Fragment modules. But here's how the core API works directly.

### Storing and retrieving values

```kotlin
val store = DefaultBoomerangStore()

// Store a result
store.storeValue("result_key") {
    putString("selectedItem", "Item 1")
    putInt("quantity", 5)
}

// Retrieve it
val boomerang = store.getValue("result_key")
val selectedItem = boomerang?.getString("selectedItem")
```

### Catching values

Catching retrieves a value and removes it from the store in one step:

```kotlin
store.tryConsumeValue("result_key") { boomerang ->
    val selectedItem = boomerang.getString("selectedItem")
    true // consumed -- remove from store
}
```

### Events

For simple notifications without data:

```kotlin
store.storeEvent("refresh_needed")

val catcher = eventBoomerangCatcher("refresh_needed") {
    println("Event received!")
}
store.tryConsumeValue("refresh_needed", catcher)
```

### State preservation

Pack the store's state into a `Boomerang` for saving, and restore it later:

```kotlin
val packed = store.packState()

// Later...
val restored = DefaultBoomerangStore()
restored.restoreState(packed)
```

## Threading

Use the store and `Boomerang` values from the **main thread**, like the rest of your UI state. Nothing in Boomerang
is thread-safe: `DefaultBoomerangStore` is a plain map, and the values are `Bundle`s or maps.

The usual flow already runs on the main thread: a click handler stores the result and navigates back, and the
previous screen catches it when it starts again. If the result comes from background work, switch to the main
thread before storing it:

```kotlin
viewModelScope.launch {
    val result = withContext(Dispatchers.IO) { repository.save(form) }
    store.storeValue(SaveResult(result.id)) // back on the main thread
}
```

## Stored values are not copied

The store keeps the `Boomerang` you give it, not a copy, and a `Boomerang` keeps the nested `Boomerang`s and
`ByteArray`s you put in it. This is the same on every platform, Android included: a `Bundle` doesn't copy either.
Values are only copied when the platform really saves state, for example for process death on Android.

So **don't change a value after storing it**. The screen that catches it would see the change:

```kotlin
val result = boomerangOf("count" to 1)
store.storeValue("result", result)
result.putInt("count", 2) // the stored value now says 2 as well
```

Build a new `Boomerang` for each result instead (`boomerangOf`, `buildBoomerang`), and don't reuse `ByteArray`s you
have stored. Values stored with `kotlinx.serialization` (the `serialization-kotlinx` module) are encoded when you
store them, so later changes to your object don't affect them.

## Logging

Optional logging for debugging store operations:

```kotlin
// Android LogCat
BoomerangConfig.logger = AndroidBoomerangLogger(LogLevel.DEBUG)

// Console
BoomerangConfig.logger = BoomerangLogger.PRINT_LOGGER

// Custom
BoomerangConfig.logger = object : BoomerangLogger {
    override fun log(tag: String, message: String) {
        YourLoggingSystem.log("$tag: $message")
    }
}

// Disable (default)
BoomerangConfig.logger = null
```

## Catching on visible screens (experimental)

*Experimental since 1.8.0. The behavior may still change, and it needs an opt-in.*

### What it fixes

Catchers run on a lifecycle event: `ON_START` by default, or `ON_RESUME`. That fits the usual flow: a screen opens
another one, the other one stores a result and goes back, and the first screen is started again and catches it.

It doesn't fit when **the catching screen stays visible** while the result is stored. Then no lifecycle event happens,
and the result waits in the store until the screen is started again, for example after the user leaves it and comes
back. Some common cases:

- **Two panes on one screen**, like a list-detail layout on a tablet or a Desktop window: the detail pane saves, the
  list pane should update.
- **A bottom sheet or a `DialogFragment`** over a screen: the screen under it stays `RESUMED`, so neither catcher
  runs, not even when the sheet or dialog closes.
- **A Compose navigation dialog destination**: the screen under it goes from `RESUMED` to `STARTED` and back. An
  `ON_RESUME` catcher gets the result when the dialog closes, but an `ON_START` catcher doesn't, because `ON_START`
  doesn't happen again.
- **A result stored from the screen's own background work**, for example a `ViewModel` finishing a save while the
  screen is visible.

`ObservableBoomerangStore` closes that gap: with it, a catcher also catches **when a value is stored while its screen
is visible**, without waiting for the next lifecycle event.

| Case | Plain store | Observable store |
|---|---|---|
| Result stored by the next screen, caught after going back | On `ON_START` | The same |
| Detail pane saves, list pane on the same screen catches | When the screen is started again | Right away |
| `DialogFragment` or bottom sheet stores, the screen under it catches | When the screen is started again | Right away, while the dialog is still open |
| Compose dialog destination stores, `ON_START` catcher | When the screen is started again | Right away, while the dialog is still open |
| Compose dialog destination stores, `ON_RESUME` catcher | When the dialog closes | When the dialog closes |

### How to turn it on

Use an `ObservableBoomerangStore` where you create the store. It wraps another store, a `DefaultBoomerangStore` by
default. The catching code doesn't change: every catcher in the `compose`, `fragment` and serialization modules works
with it.

Compose:

```kotlin
@OptIn(ExperimentalBoomerangApi::class)
@Composable
fun YourApplication() {
    CompositionHostedBoomerangStoreScope(init = { ObservableBoomerangStore() }) {
        AppNavigation()
    }
}
```

Fragment, in the Activity or a parent Fragment that hosts the store:

```kotlin
@OptIn(ExperimentalBoomerangApi::class)
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    createOrRestoreBoomerangStore(savedInstanceState) { ObservableBoomerangStore() }
    setContentView(R.layout.activity_main)
}
```

With a custom store, wrap it: `ObservableBoomerangStore(delegate = YourStore())`.

### Opting in

`ObservableBoomerangStore` is marked `@ExperimentalBoomerangApi`. Using it without an opt-in is a compile error. Opt in
where you create the store, as above, with `@OptIn(ExperimentalBoomerangApi::class)`
(`io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi`). Or opt in for a whole module in its
`build.gradle.kts`:

```kotlin
kotlin {
    compilerOptions {
        optIn.add("io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi")
    }
}
```

Only the place that creates the store needs it. Catchers and the code that stores values use the plain
`BoomerangStore` API.

### How it works

- **The lifecycle event still catches, as before.** The observable store adds a second way: when a value is stored,
  each catcher whose screen is at least at the state its lifecycle event leads to tries to catch it. That's `STARTED`
  for an `ON_START` catcher and `RESUMED` for an `ON_RESUME` one. A screen below that state leaves the value for its
  lifecycle event, exactly like with a plain store.
- **The catch runs after the store call returns**, in the next main-thread dispatch, never inside `storeValue`. So
  code right after storing, such as `navController.popBackStack()`, runs first.
- **Catching is the same as on a lifecycle event.** A catcher that returns `false` leaves the value in the store, and it
  is tried again on the next change or the next lifecycle event. One value is caught once.
- **Forwarding works.** A catcher that stores a new value under its own key, to pass a result further back, doesn't
  catch that value again. Catchers of other keys get values stored inside a catch right away.
- **It saves and restores like the store it wraps.** Create it the same way every time (the same `init`), so it is an
  observable store again after a configuration change or process death.
- **Nothing outlives the screen.** A catcher stops catching on changes when its composable leaves the composition or
  its Fragment is destroyed, like the lifecycle catching. The store keeps no references to screens beyond that.
- **Use it from the main thread**, like every store (see [Threading](https://github.com/buszi/Boomerang/blob/main/core/MODULE.md#threading)).

Only `storeValue`, `storeEvent` and `restoreState` count as changes. Removing a value never gives a catcher something
new.

### Fragment specifics

A Fragment starts catching on changes after its lifecycle event happens for the first time, because a Fragment
restored by its Activity is created before the Activity has created its store. Before that event the Fragment isn't
visible, so it misses nothing. It then keeps watching the store it found, until it is destroyed.

### The plan

The plan is to make this the default behavior of every store in 2.0.0, after which wrapping a store won't be needed.
Until then the behavior may change based on feedback: please report problems and surprises in the
[GitHub issues](https://github.com/buszi/Boomerang/issues).

The [sample app](https://github.com/buszi/Boomerang/tree/main/app) has a switch between a plain and an observable
store, with a two-pane screen and a dialog screen where the difference shows. Its UI tests describe the behavior of
both.

## Requirements

See [Requirements](https://github.com/buszi/Boomerang/blob/main/README.md#requirements) in the README.
