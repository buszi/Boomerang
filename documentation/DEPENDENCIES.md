# Dependencies

Boomerang is a library, so every version it publishes becomes a **minimum** for the apps that use it. Gradle
always picks the highest version requested in an app's dependency graph. So if Boomerang declares
`lifecycle 2.9.6`, every app that adds Boomerang gets at least 2.9.6, whatever it asked for. If that version
needs a newer `compileSdk`, `minSdk` or Kotlin, the app has to move too.

The rule follows from that: **published dependencies are as old as possible, build tooling is as new as possible.**

All versions live in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml). It is split into published
dependencies, sample-app-only dependencies and build tooling, with a comment on each group.

## Published dependencies

Use the **oldest version that has the API Boomerang needs**, with the latest patch of that line for bug fixes.
Bump the line only when Boomerang needs something from it, or when the old line has a bug that affects
Boomerang.

| Dependency | Line | Scope | Why this scope |
|---|---|---|---|
| Kotlin stdlib | 2.2.0 | `api` | Set by `kotlin-consumers`, see [Kotlin](#kotlin) below |
| JetBrains Lifecycle `lifecycle-common` | 2.9.x | `api` (`core`) | `Lifecycle.Event` is in the public API |
| kotlinx-coroutines `core` | 1.8.x | `api` (`core`) | `ObservableBoomerangStore` is built on `StateFlow`, and the internal catching API takes a `CoroutineScope`. `lifecycle-common` 2.9 already depends on 1.8.1, so this adds no new artifact or minimum |
| kotlinx-coroutines `android` | 1.8.x | `implementation` (`fragment`) | `Dispatchers.Main` for catching on store changes. AndroidX `fragment` 1.8 already brings 1.8.1 through `lifecycle-runtime` |
| JetBrains Lifecycle `lifecycle-runtime-compose` | 2.9.x | `implementation` (`compose`) | Only used inside the lifecycle effects |
| Compose `runtime` | 1.9.x | `api` (`compose`) | `@Composable` functions and `CompositionLocal`s are the public API |
| Compose `runtime-saveable`, `ui` | 1.9.x | `implementation` (`compose`, Android) | `rememberSaveable` and `LocalContext`, used internally |
| AndroidX `fragment` | 1.8.x | `api` (`fragment`) | The Fragment extension functions are the public API |
| kotlinx-serialization `core` | 1.9.x | `api` (`serialization-kotlinx`) | `SerializersModule` and the serialization strategies are in the public API |

Things to check before you change one of these:

- **`api` vs `implementation`.** A type that appears in a public signature needs `api`. Otherwise users have to
  add the dependency themselves to call Boomerang. Everything else is `implementation`.
- **Use the narrowest artifact.** Prefer `fragment` over `fragment-ktx` and `lifecycle-common` over
  `lifecycle-runtime`, if Boomerang only uses the smaller one. Each extra artifact is one more version an app has
  to accept.
- **What the new version requires of apps.** Recent AndroidX lines raise `minSdk` to 23 (lifecycle 2.11,
  core 1.19, savedstate 1.4), and others raise the `compileSdk` that apps must use (activity 1.11 needs 36).
  Newer Compose Multiplatform versions need a newer Kotlin on iOS. Check before you bump.
- **Compose is not tied to the Compose Multiplatform Gradle plugin.** The libraries use explicit
  `org.jetbrains.compose.*` coordinates with their own `compose-runtime` version. Bumping the plugin for the
  sample app doesn't change what users get.

To see the SDK levels the libraries' dependency graphs require of apps, look at the AAR metadata of the Android
runtime classpath. `minSdkVersion` is in each AAR's manifest, and `minCompileSdk` is in
`META-INF/com/android/build/gradle/aar-metadata.properties`. The published Gradle metadata
(`./gradlew :core:generateMetadataFileForAndroidPublication`, then
`core/build/publications/android/module.json`) shows the versions and scopes users get.

## Kotlin

Boomerang is compiled with a recent Kotlin (`kotlin` in the catalog), but restricted to an older language and
API version (`kotlin-consumers`). That way apps on older Kotlin can still use it:

- `languageVersion` and `apiVersion` are set to `kotlin-consumers`. Language features and stdlib APIs newer
  than that don't compile.
- `coreLibrariesVersion` is set to `kotlin-consumers`, so the published stdlib dependency is that version,
  not the compiler's.

`targetConsumerKotlinVersion` in `build-logic/convention` applies this to library modules, not to the sample.

How old `kotlin-consumers` can be:

- A Kotlin compiler only accepts a `languageVersion` up to three minor versions older than itself. Kotlin 2.5,
  for example, supports 2.2 as the oldest, and warns that it's deprecated.
- **Android and Desktop (JVM)** apps can read metadata up to one minor version newer than their compiler. The
  `languageVersion` sets the metadata version.
- **iOS (Kotlin/Native)** apps need a compiler at least as new as `kotlin-consumers`.
- Compose Multiplatform sets its own minimum on iOS. Check
  [its compatibility table](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html)
  for the Compose version Boomerang depends on.

When the compiler drops the old language version, raise `kotlin-consumers` and mention it in the release notes.

## Android SDK levels

- `minSdk` is published, so keep it as low as the dependencies allow (currently 21).
- `compileSdk` is build-only. It isn't published, so it can be the latest. It may include a minor level
  (`37.1`). AGP downloads missing platforms itself.
- `sample-minSdk` and `targetSdk` only apply to the sample app.

## Build tooling

The Gradle wrapper, AGP, the Kotlin compiler, Dokka, the Compose Multiplatform Gradle plugin and the publishing
plugin don't reach users, so keep them up to date. They do depend on each other:

- **The Kotlin Gradle plugin limits AGP and Gradle.** Each Kotlin release supports a range of each. See the
  table in [Configure a Gradle project](https://kotlinlang.org/docs/gradle-configure-project.html). The newest
  AGP is often ahead of that range. Kotlin 2.5.0 supports AGP up to 9.4.1 and Gradle up to 9.8.1.
- **AGP sets the minimum Gradle version.** See the
  [AGP compatibility table](https://developer.android.com/build/releases/about-agp).
- **All libraries are KMP modules**, using `com.android.kotlin.multiplatform.library`, configured through
  `kotlin { android { } }`. The Android-only ones (`fragment`, `fragment-serialization-kotlinx`) have just the
  Android target. They aren't plain Android libraries with AGP 9's built-in Kotlin, because Kotlin's ABI
  validation (the `api/` dumps) doesn't support built-in Kotlin. Only the sample `androidApp` uses built-in Kotlin.
  An Android *application* can't be in a KMP module, which is why the sample is split into `app` (shared) and
  `androidApp`.
- **Dokka and the Compose Multiplatform plugin** need versions that work with the current Kotlin and AGP. Old
  ones fail at configuration time.

To check a tooling bump, build every module and run all tests, including the Android host tests and the UI tests
(see [Testing](TESTING.md)).
