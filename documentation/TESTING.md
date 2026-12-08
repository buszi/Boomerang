# Testing

## What exists

| Suite | Location | Framework | Runs on |
|---|---|---|---|
| Core unit tests | `core/src/commonTest` | `kotlin.test` | Desktop (JVM), iOS simulator, Android (JVM with Robolectric) |
| Serialization unit tests | `serialization-kotlinx/src/commonTest` | `kotlin.test` | Desktop (JVM), iOS simulator, Android (JVM with Robolectric) |
| Compose unit tests | `compose/src/commonTest` (`RememberBoomerangStoreTest`, with `runComposeUiTest`) and `compose/src/androidHostTest` (`FindActivityTest`) | `kotlin.test`, Compose UI Test | Desktop (JVM), iOS simulator, Android (JVM with Robolectric) |
| UI / integration tests | `androidApp/src/androidTest` (`ComposeBoomerangTest`) | JUnit4, Compose UI Test, Espresso | Android device or emulator |

On Android, `commonTest` runs as host tests (`testAndroidHostTest`) with Robolectric. So the same tests check
`AndroidBoomerang` and its real `Bundle`, with no emulator. Android-only behaviour has its own tests in
`androidHostTest` (for example `ToBundleTest` in `core`).
`compose`, `fragment` and the `*-serialization-kotlinx` integration modules are covered by the UI tests.

### How the Android host tests are set up

- Every library module (`plugins.multiplatform.library` and `plugins.android.library` in `build-logic/convention`)
  enables `withHostTest` and adds JUnit and Robolectric to `androidHostTest`. So `fragment` tests can go in
  `fragment/src/androidHostTest` without any build changes.
- Every test class in `commonTest` extends **`PlatformTest`**: an `expect abstract class` with an Android actual
  annotated `@RunWith(RobolectricTestRunner::class)` and empty actuals for Desktop and iOS. Each module with
  tests has its own copy (`core`, `serialization-kotlinx`). **A test class that doesn't extend it fails on Android**
  with "Method ... not mocked" or `initializationError`.
- `compose` runs Compose UI tests (`runComposeUiTest`) on all three platforms. On Android they need
  `ui-test-manifest` and a current Espresso (Compose's own Espresso 3.5 crashes on Robolectric's newer SDKs). On
  Desktop they need the rendering runtime for the current OS; `compose/build.gradle.kts` picks it.
- Host tests run on Android SDK 37 (`compileSdk`), which needs Java 21, so they use a Java 21 toolchain even when
  Gradle runs on 17. Without it every test class fails with "Android SDK 37 requires Java 21".
- The first run downloads Robolectric's Android framework jar into `~/.m2`. Later runs take about 2 seconds per module.

## Running tests

```bash
# What CI runs first (fast, JVM only)
./gradlew :core:desktopTest :serialization-kotlinx:desktopTest \
  :core:testAndroidHostTest :serialization-kotlinx:testAndroidHostTest

# Every available target of a module (Desktop + iOS simulator on macOS with Xcode)
./gradlew :core:allTests
./gradlew :serialization-kotlinx:allTests

# One target / one class / one method
./gradlew :serialization-kotlinx:iosSimulatorArm64Test
./gradlew :serialization-kotlinx:desktopTest --tests "io.buszi.boomerang.serialization.kotlinx.BoomerangMapTest"
./gradlew :core:desktopTest --tests "*DefaultBoomerangStoreTest.*"
./gradlew :core:testAndroidHostTest --tests "*BoomerangTypeMismatchTest*"

# Android host tests that only exist for Android
./gradlew :compose:testAndroidHostTest

# Android UI tests (needs a running emulator or device, API 24+)
./gradlew :androidApp:connectedAndroidTest
./gradlew :androidApp:connectedAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=io.buszi.boomerang.ComposeBoomerangTest
```

Reports are written to `<module>/build/reports/tests/` (unit tests) and `androidApp/build/reports/androidTests/connected/` (UI tests).

## CI

`.github/workflows/android-ui-tests.yml` runs on pushes and pull requests to `main`:

1. `unit-tests`: the Desktop and Android host tests of `core` and `serialization-kotlinx`, the Android host
   tests of `compose`, and the public API check (`checkKotlinAbi`), on Ubuntu, JDK 17.
2. `ui-tests` (only if step 1 passes): `connectedAndroidTest` on an API 29 emulator.

iOS targets are **not** tested in CI. If you change `iosMain` code or anything `expect`/`actual`, run
`allTests` locally on a Mac.

## Writing tests

- Put logic in `commonMain` where you can, so a single `commonTest` covers every platform.
  `MapBoomerang` is in `commonMain`, so the iOS/Desktop container can be tested anywhere.
- Serialization changes need a **round-trip** test: serialize, deserialize, compare. Add an assertion on the
  stored `Boomerang` shape too when the layout is the point of the test
  (see [SERIALIZATION-FORMAT.md](SERIALIZATION-FORMAT.md)).
- A test for a bug fix should fail without the fix.
- Store-level behaviour (catching, events, consume vs. keep) can be tested with `DefaultBoomerangStore`
  directly, without UI. See `DefaultBoomerangStoreTest` and `EventBoomerangCatcherTest`.
- Lifecycle, navigation and state restoration need the UI tests in `androidApp`. They drive the sample app's screens,
  so a new library feature usually needs a sample-app screen as well.
- For flaky UI tests, use `composeTestRule.waitUntil { … }`, not sleeps.

## Trying changes by hand

The sample app is split in two. `app` holds the shared Compose screens, the Desktop application and the iOS
framework. `androidApp` is the Android application, with the Fragment demo and the UI tests. AGP 9 doesn't allow
an Android application in a Kotlin Multiplatform module.

```bash
./gradlew :androidApp:installDebug   # Android (Compose and Fragment demos are separate activities)
./gradlew :app:run                   # Desktop
```

For iOS, open `iosApp/iosApp.xcodeproj` in Xcode and run it on an Apple silicon simulator or a device.
Intel simulators (`iosX64`) aren't supported.
