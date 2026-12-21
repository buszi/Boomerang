# Testing

## What exists

| Suite | Location | Framework | Runs on |
|---|---|---|---|
| Core unit tests | `core/src/commonTest` | `kotlin.test` | Desktop (JVM), iOS simulator, Android (JVM with Robolectric) |
| Serialization unit tests | `serialization-kotlinx/src/commonTest` | `kotlin.test` | Desktop (JVM), iOS simulator, Android (JVM with Robolectric) |
| Compose unit tests | `compose/src/commonTest` (`CatchBoomerangLifecycleEffectTest`, `ObservableStoreCatchingTest`, `RememberBoomerangStoreTest`, with `runComposeUiTest`) and `compose/src/androidHostTest` (`ActivityHostedBoomerangStoreScopeTest`, `FindActivityTest`) | `kotlin.test`, Compose UI Test | Desktop (JVM), iOS simulator, Android (JVM with Robolectric) |
| Compose serialization unit tests | `compose-serialization-kotlinx/src/commonTest` (`SerializableLifecycleEffectTest`) | `kotlin.test`, Compose UI Test | Desktop (JVM), iOS simulator, Android (JVM with Robolectric) |
| Fragment unit tests | `fragment/src/androidHostTest` (`CatchBoomerangWithLifecycleEventTest`, `FindBoomerangStoreTest`, `ObservableStoreCatchingTest`, `StoreStateRestorationTest`) | JUnit4, Robolectric | Android (JVM with Robolectric) |
| Fragment serialization unit tests | `fragment-serialization-kotlinx/src/androidHostTest` (`SerializableWithLifecycleEventTest`) | JUnit4, Robolectric | Android (JVM with Robolectric) |
| Sample app UI tests | `app/src/commonTest` (`BackStackSampleTest`, `VisibleScreenSampleTest`, with `runComposeUiTest`) | `kotlin.test`, Compose UI Test | Desktop (JVM), iOS simulator |
| Android UI tests | `androidApp/src/androidTest` (`ComposeBoomerangTest`, `FragmentBackStackTest`, `FragmentVisibleScreenTest`) | JUnit4, Compose UI Test, Espresso | Android device or emulator |

On Android, `commonTest` runs as host tests (`testAndroidHostTest`) with Robolectric. So the same tests check
`AndroidBoomerang` and its real `Bundle`, with no emulator. Android-only behaviour has its own tests in
`androidHostTest` (for example `ToBundleTest` and `AndroidBoomerangListTest` in `core`).
The UI tests cover `compose`, `fragment` and the `*-serialization-kotlinx` integration modules end to end, on a real
device, including configuration changes and navigation.

### Shared test helpers: `:internal-test-utils`

Helpers that more than one module's tests need live in `:internal-test-utils`, for example `PlatformTest`,
`TestLifecycleOwner` (a lifecycle the test sets directly) and `CatchingFragment` (registers catchers in `onCreate`).
Add it with `implementation(projects.internalTestUtils)` to `commonTest`, or to `androidHostTest` in the
Android-only modules.

- It is **not published**: it has no publishing plugin, and isn't in Dokka or the release workflow. Its convention
  plugin, `plugins.multiplatform.internal-test-utils`, has the libraries' targets and compiler setup, but no ABI dump
  and no explicit API mode.
- It **must not depend on Boomerang's modules**, because their tests depend on it. Helpers that need a Boomerang
  type, such as an Activity that implements `BoomerangStoreHost`, stay in the module's own tests.

### How the Android host tests are set up

- Every library module (`plugins.multiplatform.library` and `plugins.android.library` in `build-logic/convention`)
  enables `withHostTest` and adds JUnit and Robolectric to `androidHostTest`. So `fragment` tests can go in
  `fragment/src/androidHostTest` without any build changes.
- Every test class in `commonTest` extends **`PlatformTest`** from `:internal-test-utils`: an
  `expect abstract class` with an Android actual annotated `@RunWith(RobolectricTestRunner::class)` and empty
  actuals for Desktop and iOS. `@RunWith` is inherited, so it applies to the test classes of every module. **A test class that doesn't extend it fails on Android**
  with "Method ... not mocked" or `initializationError`.
- `compose` and `compose-serialization-kotlinx` run Compose UI tests (`runComposeUiTest`) on all three platforms. On
  Android they need `ui-test-manifest` and a current Espresso (Compose's own Espresso 3.5 crashes on Robolectric's
  newer SDKs). On Desktop they need the rendering runtime for the current OS, which the module's build script picks
  with `currentDesktopOs` from `build-logic`.
- Fragment tests build a `FragmentActivity` with `Robolectric.buildActivity`, add Fragments with `commitNow()`, and
  drive the lifecycle through the `ActivityController` (`pause()`, `stop()`, `start()`, `recreate()`). Work posted
  to `Dispatchers.Main` runs when the test idles the main looper (`shadowOf(Looper.getMainLooper()).idle()`).
- Host tests run on Android SDK 37 (`compileSdk`), which needs Java 21, so they use a Java 21 toolchain even when
  Gradle runs on 17. Without it every test class fails with "Android SDK 37 requires Java 21".
- The first run downloads Robolectric's Android framework jar into `~/.m2`. Later runs take about 2 seconds per module.

## Running tests

```bash
# What CI runs first (fast, JVM only)
./gradlew :core:desktopTest :serialization-kotlinx:desktopTest :compose:desktopTest :compose-serialization-kotlinx:desktopTest \
  :core:testAndroidHostTest :serialization-kotlinx:testAndroidHostTest :compose:testAndroidHostTest \
  :compose-serialization-kotlinx:testAndroidHostTest :fragment:testAndroidHostTest \
  :fragment-serialization-kotlinx:testAndroidHostTest :app:desktopTest checkKotlinAbi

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
./gradlew :fragment:testAndroidHostTest :fragment-serialization-kotlinx:testAndroidHostTest

# The sample app's UI tests, without an emulator
./gradlew :app:desktopTest :app:iosSimulatorArm64Test

# Android UI tests (needs a running emulator or device, API 24+)
./gradlew :androidApp:connectedAndroidTest
./gradlew :androidApp:connectedAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=io.buszi.boomerang.ComposeBoomerangTest
```

Reports are written to `<module>/build/reports/tests/` (unit tests) and `androidApp/build/reports/androidTests/connected/` (UI tests).

## CI

`.github/workflows/android-ui-tests.yml` runs on pushes and pull requests to `main`:

1. `unit-tests`: the command under "What CI runs first" above (the Desktop and Android host tests of every
   library, the sample app's Desktop UI tests and the public API check), on Ubuntu, JDK 17.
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
- Lifecycle and navigation behaviour across screens is tested on the sample app, so a new library feature usually
  needs a sample screen as well. The shared Compose sample is tested in `app/src/commonTest`, which runs on Desktop
  and iOS without an emulator. Use the in-app back button there (`goBack()`), not the system back.
- The sample has a switch between a plain store and the observable store (experimental). Test a new behaviour with
  both: on screens that aren't visible the two have to behave the same, and on visible screens (`TwoPanes`, the
  dialog over `DialogHost`) the tests describe the difference.
- `androidApp/src/androidTest` is for what only Android has: the system back button, recreating the Activity, and
  the Fragment demo. The Fragment demo has the same samples as the Compose one, opened with either store
  (`launchFragmentSample(observableStore)`); `FragmentBackStackTest` runs every case with both stores
  (`Parameterized`). While a dialog is open, Espresso only checks the dialog's window: read the Fragment's labels with
  `assertShownUnderDialog`.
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
