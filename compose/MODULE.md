# Module compose

Compose Multiplatform integration for Boomerang. Provides lifecycle-aware composables for catching navigation results and a `CompositionLocal` for accessing the store.

Targets Android, iOS, and Desktop.

## Installation

Replace `<version>` with the latest release shown in the [README](https://github.com/buszi/Boomerang/blob/main/README.md#installation).

```kotlin
implementation("io.github.buszi.boomerang:core:<version>")
implementation("io.github.buszi.boomerang:compose:<version>")
```

## Setup

### Pure Compose

Wrap your app content in a `CompositionHostedDefaultBoomerangStoreScope`. This creates a `DefaultBoomerangStore`, provides it via `LocalBoomerangStore`, and preserves its state across recompositions. On Android it also survives configuration changes and process death (via `rememberSaveable`); on iOS and Desktop the state lives as long as the composition.

```kotlin
@Composable
fun YourApplication() {
    CompositionHostedDefaultBoomerangStoreScope {
        AppNavigation()
    }
}
```

### Mixed (Compose + Fragment)

If your app uses both Compose and Fragments, set up the store in your Activity (see the [Fragment module docs](https://github.com/buszi/Boomerang/blob/main/fragment/MODULE.md)) and use `ActivityHostedBoomerangStoreScope` to share it with Compose:

```kotlin
@Composable
fun YourComposeUI() {
    ActivityHostedBoomerangStoreScope {
        // Compose content -- same store as your Fragments
    }
}
```

### Custom store

If you have your own `BoomerangStore` implementation, use `CompositionHostedBoomerangStoreScope` to provide it directly.

### Catching on visible screens (experimental)

By default a result is caught on the catching screen's lifecycle event. A screen that stays visible while a result is
stored, for example the list pane next to a detail pane, or a screen under a bottom sheet, only gets it the next time
it starts. To catch it right away, provide an `ObservableBoomerangStore`:

```kotlin
@OptIn(ExperimentalBoomerangApi::class)
@Composable
fun YourApplication() {
    CompositionHostedBoomerangStoreScope(init = { ObservableBoomerangStore() }) {
        AppNavigation()
    }
}
```

The catching effects don't change. Under a navigation dialog destination the screen is `STARTED`, so an `ON_START`
catcher gets the result while the dialog is open, and an `ON_RESUME` catcher when it closes. See
[Catching on visible screens](https://github.com/buszi/Boomerang/blob/main/core/MODULE.md#catching-on-visible-screens-experimental) in the core guide for how it works, the opt-in and the plan for 2.0.0.

## Usage

### Accessing the store

The store is meant to be used from the main thread. See [Threading](https://github.com/buszi/Boomerang/blob/main/core/MODULE.md#threading) in the core module guide.

```kotlin
val store = LocalBoomerangStore.current
```

### Storing a result

```kotlin
@Composable
fun DetailScreen(navController: NavController) {
    val store = LocalBoomerangStore.current

    Button(onClick = {
        store.storeValue("home_screen_result") {
            putString("selectedItem", "Item 1")
        }
        navController.popBackStack()
    }) {
        Text("Select and Return")
    }
}
```

### Catching a result

`CatchBoomerangLifecycleEffect` tries to catch a result when the screen reaches a lifecycle event (defaults to `ON_START`). Return `true` to consume it and remove it from the store.

```kotlin
@Composable
fun HomeScreen() {
    var selectedItem by remember { mutableStateOf<String?>(null) }

    CatchBoomerangLifecycleEffect("home_screen_result") { boomerang ->
        selectedItem = boomerang.getString("selectedItem")
        true
    }

    Text("Selected item: $selectedItem")
}
```

To catch on a different lifecycle event:

```kotlin
CatchBoomerangLifecycleEffect(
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
// Sending screen
store.storeEvent("refresh_needed")

// Receiving screen
CatchEventBoomerangLifecycleEffect("refresh_needed") {
    // react to the event
}
```

### Manual catching

You can also catch results outside of lifecycle effects:

```kotlin
val store = LocalBoomerangStore.current

Button(onClick = {
    store.tryConsumeValue("some_key") { boomerang ->
        // process
        true
    }
}) {
    Text("Check for Result")
}
```

## API Reference

| Component | What it does |
|-----------|-------------|
| `LocalBoomerangStore` | `CompositionLocal` providing the current `BoomerangStore` |
| `CompositionHostedDefaultBoomerangStoreScope` | Creates and provides a `DefaultBoomerangStore` with state preservation |
| `CompositionHostedBoomerangStoreScope` | Provides a custom `BoomerangStore` implementation |
| `ActivityHostedBoomerangStoreScope` | Provides the store from a `BoomerangStoreHost` Activity |
| `CatchBoomerangLifecycleEffect` | Catches a result at a lifecycle event |
| `CatchEventBoomerangLifecycleEffect` | Catches an event notification at a lifecycle event |
| `rememberBoomerangStore` | Remembers a store with `rememberSaveable`, so it survives recompositions, the back stack and (on Android) configuration changes and process death |

## Requirements

See [Requirements](https://github.com/buszi/Boomerang/blob/main/README.md#requirements) in the README.
