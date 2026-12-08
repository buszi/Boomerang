# Serialization format

How `serialization-kotlinx` turns a `@Serializable` object into a `Boomerang` and back. You need this when you
change `BoomerangEncoder.kt` / `BoomerangDecoder.kt`, or when you debug a value that doesn't round-trip.

## Entry points

```kotlin
BoomerangFormat.serialize(value: T): Boomerang      // RootBoomerangEncoder
BoomerangFormat.deserialize<T>(boomerang): T        // RootBoomerangDecoder
```

Every helper (`storeValue<T>`, `getSerializable<T>`, `putSerializable`, `kotlinxSerializationBoomerangCatcher`, and
the Compose/Fragment `Catch/ConsumeSerializable*` functions) goes through `BoomerangConfig.format`. Its default is
the `BoomerangFormat` companion with an empty `SerializersModule`.

## Encoding rules

| Kotlin value | Stored as |
|---|---|
| Root object | Its properties become keys **directly in the root** `Boomerang` (key = serial name) |
| `String`, `Int`, `Long`, `Float`, `Double`, `Boolean`, `Byte`, `Char`, `Short` | The matching typed `put*` under the property name |
| Enum | `String` with the constant's serial name |
| `null` | Nothing. The key is left out. |
| Nested object | A child `Boomerang` under the property name |
| `List` / `Set` / array | `putBoomerangsList(property, elements)`, one `Boomerang` per element |
| `Map` | The same list, flattened as key and value pairs: `[k0, v0, k1, v1, …]` |
| Root-level collection (`serialize(listOf(…))`) | The list is stored under the reserved key `__root_list__` (`ROOT_LIST_KEY`) |

Each list element is a `Boomerang`:
- A primitive or enum is stored under the key `"v"`.
- An object is stored with its properties as keys, the same as a nested object.

Because map keys are stored as ordinary elements, non-`String` keys (`Int`, enums, …) work.

Example: `Order(id = 1, tags = listOf("a"), owner = User("Ann"), note = null)` is stored as

```
{ id: 1,
  tags: [ {v: "a"} ],
  owner: { name: "Ann" } }          // no "note" key
```

## Decoding rules

- Properties are read **in descriptor order, every one of them**. The decoder doesn't skip missing keys.
- `decodeNotNullMark()` is `contains(key)`, so a missing key decodes as `null` for a nullable property.
- A missing non-null primitive decodes as the type's zero value (`0`, `""`, `false`, `'\u0000'`).
  **Default values from the class are not used.**
- An unknown enum name decodes as the **first** constant.
- Collections are read element by element from the list, and objects inside them through a nested `RootBoomerangDecoder`.

## Known limitations

These were checked against the current code (Desktop target). Each one needs a test before someone changes it.

| Case | Current behaviour |
|---|---|
| Sealed or polymorphic properties | **Data is lost without an error**: `Holder(Circle(3))` comes back as `Holder(Circle(0))` |
| Nested collections (`List<List<Int>>`) | **They come back empty** |
| `null` elements inside a list or map (`List<String?>`) | Throws `SerializationException: 'null' is not supported by default` |
| Missing non-null fields | Zero values, not the class's defaults (see above) |
| Unknown enum name | Becomes the first constant, with no error |
| Type-keyed helpers (`storeValue(value)` without a key) | The key is `T::class.qualifiedName`, so every `List<…>` shares one key, and so do all instances of a type |

## Code map

`RootBoomerangEncoder` (root object) and its inner encoders:
- `ListEncoder`: a collection at the root or on a root property.
- `ObjectEncoder`: a nested object, or an object inside a list.
- `ListInObjectEncoder`: a collection on a nested object's property.

`RootBoomerangDecoder` decodes objects. For nested objects it creates a new `RootBoomerangDecoder`. Its inner
`ListDecoder` handles `LIST` and `MAP`.

## Rules for changes

- **Change the encoder and decoder together**, and add a round-trip test to `serialization-kotlinx/src/commonTest`.
  `BoomerangCollectionsTest`, `BoomerangMapTest`, `NestedObjectsTest` and `RootListTest` show the style.
- The format only uses `Boomerang` primitives, so it behaves the same on every platform. Keep it that way: no
  platform-specific encoding.
- Stored values only live in memory and in saved UI state, so the format doesn't need long-term
  backward compatibility. But a value saved before process death is restored by the same app build, so a release
  must never write data that its own decoder reads differently.
- Keep the reserved keys (`"v"`, `__root_list__`, `BoomerangStore.EVENT_KEY`) as they are. Changing them breaks values
  that are already saved.
