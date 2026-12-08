# Testing

## What exists

| Suite | Location | Framework | Runs on |
|---|---|---|---|
| Core unit tests | `core/src/commonTest` | `kotlin.test` | Desktop (JVM), iOS simulator |
| Serialization unit tests | `serialization-kotlinx/src/commonTest` | `kotlin.test` | Desktop (JVM), iOS simulator |
| UI / integration tests | `app/src/androidInstrumentedTest` (`ComposeBoomerangTest`) | JUnit4, Compose UI Test, Espresso | Android device or emulator |

The KMP library modules have no Android host-test target. **`AndroidBoomerang` is only covered by the
instrumented tests**, through the sample app. `compose`, `fragment` and the `*-serialization-kotlinx`
integration modules have no unit tests of their own either. The UI tests cover them.

## Running tests

```bash
# What CI runs first (fast, JVM only)
./gradlew :core:desktopTest :serialization-kotlinx:desktopTest

# Every available target of a module (Desktop + iOS simulator on macOS with Xcode)
./gradlew :core:allTests
./gradlew :serialization-kotlinx:allTests

# One target / one class / one method
./gradlew :serialization-kotlinx:iosSimulatorArm64Test
./gradlew :serialization-kotlinx:desktopTest --tests "io.buszi.boomerang.serialization.kotlinx.BoomerangMapTest"
./gradlew :core:desktopTest --tests "*DefaultBoomerangStoreTest.*"

# Android UI tests (needs a running emulator or device, API 21+)
./gradlew :app:connectedAndroidTest
./gradlew :app:connectedAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=io.buszi.boomerang.ComposeBoomerangTest
```

Reports are written to `<module>/build/reports/tests/` (unit tests) and `app/build/reports/androidTests/connected/` (UI tests).

## CI

`.github/workflows/android-ui-tests.yml` runs on pushes and pull requests to `main`:

1. `unit-tests`: `:core:desktopTest :serialization-kotlinx:desktopTest` on Ubuntu, JDK 17.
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
- Lifecycle, navigation and state restoration need the UI tests in `app`. They drive the sample app's screens,
  so a new library feature usually needs a sample-app screen as well.
- For flaky UI tests, use `composeTestRule.waitUntil { … }`, not sleeps.

## Trying changes by hand

The `app` module is the sample app:

```bash
./gradlew :app:installDebug   # Android (Compose and Fragment demos are separate activities)
./gradlew :app:run            # Desktop
```

For iOS, open `iosApp/iosApp.xcodeproj` in Xcode and run it on a simulator.
