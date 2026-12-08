Boomerang provides type-safe navigation results for Compose Multiplatform and AndroidX Fragment apps.
One screen stores a result and another catches it when it becomes visible again. It works on Android, iOS and Desktop.

This site is the API reference. Each module below starts with its own guide (installation, setup and usage),
followed by its packages.

**Getting started:** [README](https://github.com/buszi/Boomerang#readme)

**Working on Boomerang:**
[Contributing](https://github.com/buszi/Boomerang/blob/main/CONTRIBUTING.md) ·
[Architecture](https://github.com/buszi/Boomerang/blob/main/documentation/ARCHITECTURE.md) ·
[Serialization format](https://github.com/buszi/Boomerang/blob/main/documentation/SERIALIZATION-FORMAT.md) ·
[Testing](https://github.com/buszi/Boomerang/blob/main/documentation/TESTING.md) ·
[Dependencies](https://github.com/buszi/Boomerang/blob/main/documentation/DEPENDENCIES.md) ·
[Releasing](https://github.com/buszi/Boomerang/blob/main/documentation/RELEASING.md)

**Release notes:** [GitHub releases](https://github.com/buszi/Boomerang/releases)

| Module | Platforms | Use it for |
|---|---|---|
| `core` | Android, iOS, Desktop | The container, store and catcher concepts. Every other module depends on it. |
| `compose` | Android, iOS, Desktop | Providing the store to Compose and catching results with lifecycle effects |
| `fragment` | Android | Hosting the store in an Activity and catching results in Fragments |
| `serialization-kotlinx` | Android, iOS, Desktop | Storing `@Serializable` objects instead of key-value pairs |
| `compose-serialization-kotlinx` | Android, iOS, Desktop | Catching `@Serializable` objects in Compose |
| `fragment-serialization-kotlinx` | Android | Catching `@Serializable` objects in Fragments |
