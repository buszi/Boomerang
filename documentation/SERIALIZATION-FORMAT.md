# Serialization format

How `serialization-kotlinx` turns a `@Serializable` object into a `Boomerang` and back. You need this when you
change `BoomerangEncoder.kt` / `BoomerangDecoder.kt`, or when you debug a value that doesn't round-trip.

## Entry points

```kotlin
BoomerangFormat.serialize(value: T): Boomerang                 // serializer looked up in serializersModule
BoomerangFormat.serialize(serializer, value): Boomerang
BoomerangFormat.deserialize<T>(boomerang): T
BoomerangFormat.deserialize(deserializer, boomerang): T
```

Every helper (`storeValue<T>`, `getSerializable<T>`, `putSerializable`, `kotlinxSerializationBoomerangCatcher`, and
the Compose/Fragment `Catch/ConsumeSerializable*` functions) goes through `BoomerangConfig.format`. Its default is
the `BoomerangFormat` companion with an empty `SerializersModule`.

## The model: slots

Every value is written into a **slot**: a `Boomerang` plus the key it's stored under. Primitives and enums go
into the slot directly. A structure always gets a **new** `Boomerang` (for an object) or a `List<Boomerang>`
(for a collection), which is stored in the slot. That's why values can be nested to any depth.

| Where the value is | Slot |
|---|---|
| Top level, the value is an object | None: its properties are written straight into the root `Boomerang` |
| Top level, any other value (collection, primitive, enum) | Root `Boomerang`, key `__root__` (`ROOT_VALUE_KEY`) |
| A property of an object | The object's `Boomerang`, key = the property's serial name |
| An element of a list or map | A new `Boomerang` for that element, key `"v"` (`ELEMENT_VALUE_KEY`) |

## Encoding rules

| Kotlin value | Stored in its slot as |
|---|---|
| `String`, `Int`, `Long`, `Float`, `Double`, `Boolean`, `Byte`, `Char`, `Short` | The matching typed `put*` |
| Enum | `String` with the constant's serial name |
| Value class (`@JvmInline`) | Its underlying value |
| `null` | Nothing. The key is left out. |
| Class or `object` | A child `Boomerang` with one key per property |
| Sealed or polymorphic value | A child `Boomerang` with `type` (the serial name) and `value` (the object) |
| `List` / `Set` / array | `List<Boomerang>`, one element per item, each holding the item under `"v"` |
| `Map` | The same list, flattened as key and value pairs: `[k0, v0, k1, v1, …]` |

Example: `Order(id = 1, tags = listOf("a", null), owner = User("Ann"), shape = Circle(2), note = null)` is stored as

```
{ id: 1,
  tags:  [ {v: "a"}, {} ],                     // a null element is an element without "v"
  owner: { name: "Ann" },
  shape: { type: "Circle", value: { radius: 2 } } }
                                               // no "note" key
```

Map keys are stored as ordinary elements, so keys of any type work: `Int`, enums, even objects.

## Decoding rules

Decoding is **strict**. It never makes up a value.

- A missing key for a **nullable** property decodes as `null`. That's how `null` is encoded.
- A missing key for a property with a **default value** decodes as that default.
- A missing key for a **required** property throws `MissingFieldException`.
- A value of the wrong type, a missing nested object or list, or an unknown enum name throws `SerializationException`.
  On Android, a primitive of the wrong type may still read as the `Bundle` default (for example `0`).
  See the parity note in [ARCHITECTURE.md](ARCHITECTURE.md#design-rules).

The encoder always writes every property, defaults included. So data it wrote never takes the "default" path.
That path only matters for a `Boomerang` built by hand.

## Limitations

| Case | Behaviour |
|---|---|
| A nullable property whose default isn't `null`, read from a `Boomerang` without that key | Decodes as `null`, not the default, because a missing key is how `null` is stored |
| Type-keyed helpers (`storeValue(value)` without a key) | The key is `T::class.qualifiedName`, so every `List<…>` shares one key, and so do all instances of a type |
| Enums at the top level on iOS | Like everywhere in kotlinx.serialization on Kotlin/Native, the enum needs `@Serializable` |

## Code map

Both files follow the same pattern: an abstract base class handles primitives, enums, nulls and starting
nested structures. Small subclasses decide where the slots are.

| Encoder (`BoomerangEncoder.kt`) | Decoder (`BoomerangDecoder.kt`) | Handles |
|---|---|---|
| `RootEncoder` | `RootDecoder` | The top-level value |
| `ObjectEncoder` | `ObjectDecoder` | Properties of classes, objects and polymorphic wrappers |
| `CollectionEncoder` | `CollectionDecoder` | Elements of lists and maps |

Each nested structure gets its own child encoder or decoder. A child encoder hands its result to the parent's
slot once, when its own structure ends.

## Rules for changes

- **Change the encoder and decoder together**, and add a round-trip test to `serialization-kotlinx/src/commonTest`.
  `StructureRoundTripTest` covers nesting, polymorphism, nulls and invalid data. The other test classes check the
  stored layout.
- Run the tests on iOS as well (`./gradlew :serialization-kotlinx:allTests` on a Mac). Kotlin/Native looks up
  serializers differently.
- The format only uses `Boomerang` primitives, so it behaves the same on every platform. Keep it that way: no
  platform-specific encoding.
- Stored values only live in memory and in saved UI state, so the format doesn't need long-term
  backward compatibility. But a value saved before process death is restored by the same app build, so a release
  must never write data that its own decoder reads differently.
- Keep the reserved keys (`"v"`, `__root__`, `type`/`value` from kotlinx, `BoomerangStore.EVENT_KEY`) as they are.
