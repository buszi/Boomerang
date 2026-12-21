# Contributing to Boomerang

This is the starting point for anyone changing Boomerang. For how to *use* the library, see the [README](README.md).

## Read next

| Guide | Read it when |
|---|---|
| [Architecture](documentation/ARCHITECTURE.md) | You change library code. It covers the modules, core concepts, store lifecycle and design rules. |
| [Serialization format](documentation/SERIALIZATION-FORMAT.md) | You change `serialization-kotlinx` or debug a value that doesn't round-trip |
| [Testing](documentation/TESTING.md) | You add or run tests, or wonder what CI checks |
| [Dependencies](documentation/DEPENDENCIES.md) | You add or bump a dependency, or change Kotlin, AGP, Gradle or SDK levels |
| [Releasing](documentation/RELEASING.md) | You publish a version or update the generated API docs |
| `<module>/MODULE.md` | You change a module's public API. Its user guide has to stay accurate. |

## Prerequisites

- **JDK 17 or newer** (the build targets JVM 17; CI uses Temurin 17). The Robolectric host tests run on a Java 21
  toolchain, which Gradle downloads if you don't have one
- **Android SDK**. Point `local.properties` at it (`sdk.dir=…`), or set `ANDROID_HOME`. AGP downloads the
  `compileSdk` platform itself if it's missing.
- **macOS with Xcode**, only for iOS targets (compiling, simulator tests, the `iosApp` sample)
- An IDE with Kotlin Multiplatform support (Android Studio or IntelliJ IDEA). Open the root folder as a Gradle project.

Versions of Kotlin, AGP, Compose Multiplatform, Dokka and the libraries are in
[`gradle/libs.versions.toml`](gradle/libs.versions.toml). SDK levels are there too.

## Project layout

```
core/  compose/  fragment/                 library modules (each has MODULE.md = its user guide)
serialization-kotlinx/                     kotlinx.serialization support
compose-serialization-kotlinx/  fragment-serialization-kotlinx/
app/                                       sample app: shared Compose screens, Desktop app, iOS framework
androidApp/                                sample app: Android application, Fragment demo, Android UI tests
iosApp/                                    Xcode project wrapping the sample app for iOS
internal-test-utils/                       test helpers for the libraries' own tests (PlatformTest, …), not published
build-logic/convention/                    Gradle convention plugins: targets, SDKs, JVM target, Dokka
documentation/                             contributor guides and the API site's landing page (INDEX.md)
```

Build configuration that applies to every module goes in `build-logic/convention`, not in module scripts.
The plugins are `plugins.multiplatform.library`, `plugins.android.library`, `plugins.multiplatform.compose`, `plugins.multiplatform.internal-test-utils`,
`plugins.multiplatform.application` (`app`), `plugins.android.application` (`androidApp`) and `plugins.dokka`.

## Everyday commands

```bash
./gradlew build                                   # build everything
./gradlew :core:build                             # one module
./gradlew :core:desktopTest :serialization-kotlinx:desktopTest   # fast unit tests on the JVM
./gradlew :core:testAndroidHostTest :serialization-kotlinx:testAndroidHostTest   # same tests on Android (Robolectric)
./gradlew :core:allTests                          # all targets incl. iOS simulator (macOS)
./gradlew :androidApp:connectedAndroidTest        # UI tests, needs an emulator
./gradlew :app:run                                # sample app on Desktop
./gradlew :androidApp:installDebug                # sample app on Android
./gradlew :dokkaGenerate                          # API reference into build/dokka/html (CI publishes it on release)
```

## Conventions

- **Kotlin style**: the official Kotlin code style (`kotlin.code.style=official`). Match the code around your change.
- **KDoc on every public declaration** in library modules. It becomes the published API reference.
- **Explicit API mode** is on for library modules: every declaration states its visibility (`public`, `internal`, …)
  and every public one its return type. Make new declarations `internal` unless they're meant for users.
- **No platform types in `commonMain`.** Use `expect`/`actual` or platform-specific extensions. See the design rules in
  [Architecture](documentation/ARCHITECTURE.md#design-rules).
- **Keep the public API stable.** Users implement the core interfaces, so a new abstract member is a breaking change.
  Each library has its public API dumped in `<module>/api/`; `./gradlew check` fails when the code no longer matches.
  If the change is intended, run `./gradlew updateKotlinAbi` and commit the dumps, so reviewers see the API diff.
- **Logging**: library code logs only through `BoomerangConfig.logger?.log(tag, message)`, which does nothing when logging is off.
- **No version numbers in module docs.** They use `<version>`. The version only appears in `gradle.properties` and the README.

## Before you open a pull request

- [ ] The JVM and Robolectric tests pass: the first command under "Running tests" in [Testing](documentation/TESTING.md#running-tests), which is what CI runs
- [ ] New behaviour or bug fixes have tests ([Testing](documentation/TESTING.md) explains where they go)
- [ ] `allTests` passes on a Mac if you changed `iosMain`, `expect`/`actual` code or serialization
- [ ] `./gradlew :androidApp:connectedAndroidTest` passes if you changed `compose`, `fragment` or lifecycle behaviour
- [ ] New or bumped dependencies follow [Dependencies](documentation/DEPENDENCIES.md)
- [ ] `./gradlew checkKotlinAbi` passes. If you changed the public API on purpose, the updated `api/` dumps are committed
- [ ] KDoc is updated for changed public API
- [ ] The relevant `MODULE.md` and the README are updated if usage changed
- [ ] The guides in `documentation/` are updated if you changed something they describe

Release notes are written in the GitHub release, so you don't need to edit a changelog file.
