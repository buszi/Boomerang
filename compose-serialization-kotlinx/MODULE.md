# Module compose-serialization-kotlinx

Compose lifecycle effects for catching `@Serializable` objects from the Boomerang store. This module connects the Compose module with the Serialization module, so you can catch typed objects in a single composable call.

Supports primitives, enums, nested objects, lists, and maps. Targets Android, iOS, and Desktop.

## Installation

Replace `<version>` with the latest release shown in the [README](https://github.com/buszi/Boomerang/blob/main/README.md#installation).

```kotlin
implementation("io.github.buszi.boomerang:core:<version>")
implementation("io.github.buszi.boomerang:compose:<version>")
implementation("io.github.buszi.boomerang:serialization-kotlinx:<version>")
implementation("io.github.buszi.boomerang:compose-serialization-kotlinx:<version>")
```

## Usage

### Catching a serializable object

`CatchSerializableLifecycleEffect` deserializes the result and passes it to your lambda. Return `true` to consume (remove from store), `false` to leave it. If the stored value can't be read as your type (it was stored as a different type, or it's an event), your lambda isn't called and the value stays in the store. The reason is logged through `BoomerangConfig.logger`.

```kotlin
@Composable
fun PreferencesScreen() {
    var pref by remember { mutableStateOf<UserPreference?>(null) }

    CatchSerializableLifecycleEffect<UserPreference>("user_preferences") { preference ->
        pref = preference
        true
    }
}
```

### Consuming (always remove)

If you always want to consume the result, use `ConsumeSerializableLifecycleEffect` -- it automatically returns `true` for you:

```kotlin
ConsumeSerializableLifecycleEffect<UserPreference>("user_preferences") { preference ->
    pref = preference
}
```

### Using type as key

Both `Catch` and `Consume` variants have overloads that derive the key from the type ([`serializableKeyOf<T>()`](https://github.com/buszi/Boomerang/blob/main/serialization-kotlinx/MODULE.md#the-type-based-key)), so you don't need to manage key strings:

```kotlin
// These use serializableKeyOf<UserPreference>() as the key
CatchSerializableLifecycleEffect<UserPreference> { preference ->
    pref = preference
    true
}

ConsumeSerializableLifecycleEffect<UserPreference> { preference ->
    pref = preference
}
```

This pairs with `store.storeValue(userPreference)` (no explicit key) on the sending side.

### Storing

Storing is done through the serialization module's extension functions -- this module only adds the Compose catching side:

```kotlin
val store = LocalBoomerangStore.current
store.storeValue(UserPreference("dark", true, 14))

// Or with an explicit key
store.storeValue("user_preferences", UserPreference("dark", true, 14))
```

### Custom lifecycle event

By default, catching happens on `ON_START`. You can change this:

```kotlin
CatchSerializableLifecycleEffect<UserPreference>(
    key = "user_preferences",
    lifecycleEvent = Lifecycle.Event.ON_RESUME
) { preference ->
    pref = preference
    true
}
```

## Configuration

If you need custom serializers, configure `BoomerangFormat` globally (see [Serialization module docs](https://github.com/buszi/Boomerang/blob/main/serialization-kotlinx/MODULE.md)):

```kotlin
BoomerangConfig.format = BoomerangFormat {
    serializersModule = SerializersModule { /* ... */ }
}
```

## API Reference

| Component | Description |
|-----------|-------------|
| `CatchSerializableLifecycleEffect(key, ...) { }` | Catch and optionally consume a `@Serializable` object at a lifecycle event |
| `CatchSerializableLifecycleEffect<T> { }` | Same, using `serializableKeyOf<T>()` as key |
| `ConsumeSerializableLifecycleEffect(key, ...) { }` | Catch and always consume a `@Serializable` object at a lifecycle event |
| `ConsumeSerializableLifecycleEffect<T> { }` | Same, using `serializableKeyOf<T>()` as key |

## Requirements

See [Requirements](https://github.com/buszi/Boomerang/blob/main/README.md#requirements) in the README.
