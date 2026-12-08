# Module serialization-kotlinx

Kotlinx Serialization integration for Boomerang. Store and retrieve `@Serializable` objects directly -- no manual key-value packing needed.

Supports primitives, enums, nested objects, lists, and maps. Targets Android, iOS, and Desktop.

## Installation

Replace `<version>` with the latest release shown in the [README](https://github.com/buszi/Boomerang/blob/main/README.md#installation).

```kotlin
implementation("io.github.buszi.boomerang:core:<version>")
implementation("io.github.buszi.boomerang:serialization-kotlinx:<version>")
```

This brings in the `kotlinx-serialization-core` runtime. To make your classes `@Serializable`, apply the
[Kotlin serialization plugin](https://github.com/Kotlin/kotlinx.serialization#setup) to your module:

```kotlin
plugins {
    kotlin("plugin.serialization") version "<kotlin-version>"
}
```

## Configuration

`BoomerangFormat` bridges Kotlinx Serialization and the Boomerang container. By default, the built-in format handles standard `@Serializable` classes out of the box.

Sealed classes work without any configuration. If you need open polymorphism (interfaces or abstract classes) or custom serializers, configure a global format:

```kotlin
BoomerangConfig.format = BoomerangFormat {
    serializersModule = SerializersModule {
        // polymorphic {}, contextual {}, etc.
    }
}
```

This affects all module helpers: `storeValue(value)`, `getSerializable()`, `putSerializable()`, and the catchers in the Compose and Fragment serialization modules.

You can also create a local instance for one-off use:

```kotlin
val format = BoomerangFormat { /* ... */ }
val boomerang: Boomerang = format.serialize(myObject)
val back: MyType = format.deserialize(boomerang)
```

## Usage

### Store and retrieve

```kotlin
@Serializable
data class UserPreference(
    val theme: String,
    val notificationsEnabled: Boolean,
    val fontSize: Int
)

val store: BoomerangStore = // from LocalBoomerangStore.current or findBoomerangStore()

// Store with an explicit key
store.storeValue("user_preferences", UserPreference("dark", true, 14))

// Or let the type decide the key (see below)
store.storeValue(UserPreference("dark", true, 14))

// Retrieve
val pref: UserPreference? = store.getSerializable("user_preferences")
val pref: UserPreference? = store.getSerializable() // type-based key
```

`storeValue` encodes the object when you call it, so the store holds a snapshot: changing the object afterwards
(for example a mutable property) doesn't change what the other screen receives. Each `getSerializable` call decodes
a new object.

### The type-based key

The keyless functions all use the same key, `serializableKeyOf<T>()`:

- For a class, it's the class's serial name: its fully qualified name, or the name given with `@SerialName`.
- For lists, sets, arrays and maps, it also includes the element types, so `List<Foo>` and `List<Bar>` don't collide.
- Your own generic classes are the exception: `Box<Foo>` and `Box<Bar>` share a key. Store those with an explicit key.

Call it yourself when you need the key, for example `store.dropValue(serializableKeyOf<UserPreference>())`.

### Maps

Objects with `Map` properties work out of the box:

```kotlin
@Serializable
data class AppConfig(
    val settings: Map<String, String>,
    val featureFlags: Map<String, Boolean>
)

store.storeValue(AppConfig(
    settings = mapOf("theme" to "dark", "lang" to "en"),
    featureFlags = mapOf("newUI" to true, "beta" to false)
))

val config: AppConfig? = store.getSerializable()
```

Maps with non-string keys (e.g., `Map<Int, String>`, `Map<MyEnum, Boolean>`) are supported too.

### Low-level Boomerang access

You can also add serializable objects to an existing `Boomerang` instance directly:

```kotlin
val boomerang = emptyBoomerang()
boomerang.putSerializable("prefs", UserPreference("dark", true, 14))

val pref: UserPreference? = boomerang.getSerializable("prefs")
```

### Custom catchers

If you're working with the core `tryConsumeValue` API directly, you can create a catcher that deserializes automatically. If the stored value can't be read as your type (it was stored as a different type, or it's an event), the lambda isn't called and the value stays in the store. The reason is logged through `BoomerangConfig.logger`.

```kotlin
val catcher = kotlinxSerializationBoomerangCatcher<UserPreference> { pref ->
    // use pref
    true
}
store.tryConsumeValue("user_preferences", catcher)
```

## API Reference

### BoomerangStore extensions

| Function | Description |
|----------|-------------|
| `storeValue(key, value)` | Serialize and store an object with an explicit key |
| `storeValue(value)` | Serialize and store, using `serializableKeyOf<T>()` as key |
| `getSerializable(key)` | Retrieve and deserialize an object by key |
| `getSerializable()` | Retrieve and deserialize, using `serializableKeyOf<T>()` as key |

### Boomerang extensions

| Function | Description |
|----------|-------------|
| `putSerializable(key, value)` | Add a serializable object to a Boomerang |
| `getSerializable(key)` | Retrieve a serializable object from a Boomerang |

### Other

| Component | Description |
|-----------|-------------|
| `BoomerangFormat` | Serializes objects to `Boomerang` and back. Configurable via `SerializersModule`. |
| `serializableKeyOf<T>()` | The key the type-based functions use for `T` |
| `kotlinxSerializationBoomerangCatcher` | Creates a `BoomerangCatcher` that deserializes before passing to your lambda |

## Requirements

See [Requirements](https://github.com/buszi/Boomerang/blob/main/README.md#requirements) in the README.
