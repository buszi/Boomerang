# Architecture

How Boomerang is put together, and the rules that keep it working. Read this before changing library code.
For how to *use* the library, see the [README](../README.md) and the module docs (`<module>/MODULE.md`).

## The idea in one paragraph

Screen B writes a result into a shared **store** under a key and navigates back. When screen A becomes visible
again (lifecycle `ON_START` or `ON_RESUME`), a **catcher** registered by A looks up the key, processes the value and,
if it returns `true`, the entry is removed. Screens never reference each other, and the store holds only data
(no lambdas or screen references), so it can be saved and restored with the rest of the UI state.

## Modules

```
core  ◄──  compose  ◄──  compose-serialization-kotlinx
  ▲                            │
  ├──  serialization-kotlinx ◄─┤
  │                            │
  └──  fragment  ◄──  fragment-serialization-kotlinx
```

| Module | Targets | Source layout | Contents |
|---|---|---|---|
| `core` | Android, iOS, Desktop | KMP (`commonMain`, `androidMain`, `iosMain`, `desktopMain`) | `Boomerang`, `BoomerangStore`, `DefaultBoomerangStore`, `BoomerangCatcher`, events, `BoomerangConfig`, logging, `BoomerangStoreHost` (Android) |
| `compose` | Android, iOS, Desktop | KMP | `LocalBoomerangStore`, store scopes, `Catch*LifecycleEffect` |
| `fragment` | Android | KMP, Android target only (`androidMain`) | `findBoomerangStore`, `catch*WithLifecycleEvent`, store save/restore for the Activity |
| `serialization-kotlinx` | Android, iOS, Desktop | KMP | `BoomerangFormat` (kotlinx encoder/decoder), `storeValue<T>`/`getSerializable<T>` |
| `compose-serialization-kotlinx` | Android, iOS, Desktop | KMP | `Catch/ConsumeSerializableLifecycleEffect` |
| `fragment-serialization-kotlinx` | Android | KMP, Android target only | `catch/consumeSerializableWithLifecycleEvent` |
| `app` | Android, iOS, Desktop | KMP | Sample app: shared Compose screens, Desktop app, iOS framework. Not published. |
| `androidApp` | Android | Android application | Sample Android app, Fragment demo and the Android UI tests. Not published. |

Integration modules depend on `core` with `api(...)`, so users get `core` types transitively.
The build setup (targets, SDK levels, JVM target, Dokka) lives in convention plugins in
`build-logic/convention`. Module build scripts only declare namespaces and dependencies.

## Core concepts

### `Boomerang`: the value container

A typed key-value container, similar to Android's `Bundle`. It supports `String`, `Int`, `Long`, `Float`,
`Double`, `Boolean`, `Byte`, `ByteArray`, `Char`, `Short`, a nested `Boomerang`, and a `List<Boomerang>`.

| Platform | Implementation | Backing storage |
|---|---|---|
| Android | `AndroidBoomerang` (`androidMain`) | `Bundle` |
| iOS, Desktop | `MapBoomerang` (`commonMain`, so plain unit tests can use it) | `MutableMap<String, Any>` |

Instances are created through `BoomerangFactory` (an `expect object`) via `buildBoomerang {}`,
`emptyBoomerang()` and `boomerangOf(...)`. Android-only extras (`putParcelable`, `putJavaSerializable`,
`putBundle`, `toBundle`, `Bundle.toBoomerang`) are extensions in `core/src/androidMain` that cast to `AndroidBoomerang`.

Values are kept **by reference** on every platform: the store holds the `Boomerang` it was given, and a `Boomerang`
holds nested `Boomerang`s and `ByteArray`s as they are (a `Bundle` doesn't copy either). Lists are copied, their
elements aren't. Copies only happen when the platform saves state (Android parcels the `Bundle`). Users are told not
to change values after storing them (`core/MODULE.md`, KDoc). Keep it consistent: don't add defensive copies on one
platform only.

### `BoomerangStore`: where results wait

```kotlin
interface BoomerangStore {
    fun getValue(key: String): Boomerang?
    fun storeValue(key: String, value: Boomerang)
    fun storeEvent(key: String)
    fun dropValue(key: String)
    fun tryConsumeValue(key: String, catcher: BoomerangCatcher) // default: getValue → catcher → dropValue if true
    fun packState(): Boomerang
    fun restoreState(boomerang: Boomerang)
}
```

`DefaultBoomerangStore` keeps a `MutableMap<String, Boomerang>`. `packState()` writes each entry as a nested
`Boomerang` under its key. `restoreState()` merges them back in without clearing existing entries.

### `BoomerangCatcher`: what happens on arrival

`fun interface BoomerangCatcher { fun tryCatch(value: Boomerang): Boolean }`. Returning `true` means
"handled, remove it". Returning `false` leaves the value in the store for a later catcher.
The `Consume*` variants are wrappers that always return `true`.

### Events

`storeEvent(key)` stores a `Boomerang` with a single entry: `EVENT_KEY → key` (an internal constant in `core`, value `"boomerang_event_internal"`).
`eventBoomerangCatcher(key)` accepts a value only if it has exactly that shape. So a normal value stored under
the same key is *not* treated as an event.

### Configuration

`BoomerangConfig` is a global `object`. It holds `logger` (null by default). The serialization module adds a
`BoomerangConfig.format` extension property, backed by `BoomerangFormat.INSTANCE`. Library code logs through
`logger?.log(tag, message)` so that logging costs nothing when it's disabled.

## Who owns the store, and how it survives

| Setup | Created by | Saved by | Survives configuration change | Survives process death |
|---|---|---|---|---|
| Compose: `CompositionHosted(Default)BoomerangStoreScope` | `rememberBoomerangStore` | `rememberSaveable` with a `Saver` that uses `packState`/`restoreState` (a `Bundle` on Android, in memory on iOS/Desktop) | Android: yes | Android only |
| Activity: `BoomerangStoreHost` + `createOrRestoreBoomerangStore` / `saveBoomerangStoreState` | The Activity, in `onCreate` | `onSaveInstanceState` | yes | yes |
| Fragment: a parent Fragment that is a `BoomerangStoreHost`, same functions | The parent Fragment, in `onCreate` | Its `onSaveInstanceState` | yes | yes |
| Mixed: `ActivityHostedBoomerangStoreScope` | The Activity (above), shared with Compose | The Activity | yes | yes |

On every platform the Compose-hosted store also survives leaving the composition while its saveable state is kept,
for example as a navigation destination on the back stack (`RememberBoomerangStoreTest`).

`createOrRestoreBoomerangStore(savedInstanceState, init)` and `saveBoomerangStoreState` work for any store, the same way
`rememberBoomerangStore(init)` does in Compose: the state is what `packState()` returns, and it is restored into
`init()`. So `init` has to create the same kind of store every time. The older `createOrRestoreDefaultBoomerangStore`
and `saveDefaultBoomerangStoreState` are deprecated wrappers that use the same `Bundle` key, so apps can switch
without losing saved state. The deprecated save still throws for a store that isn't a `DefaultBoomerangStore`.

`findBoomerangStore()` uses the **nearest** `BoomerangStoreHost` above a Fragment: parent Fragments first, then the
Activity. This matches nested `CompositionHostedBoomerangStoreScope`s in Compose. Two rules keep it predictable:

- **The Fragment itself doesn't count.** A host provides its store to its children; its own results go to the store
  above it, the same as for Fragments of an Activity.
- **The nearest host is used even if it has no store yet.** `findBoomerangStore()` throws then instead of trying a
  host further up, which would split one screen's results between two stores.

It works with restoration for the same reason as the Activity: a restored child is created inside its parent's
`super.onCreate`, before the parent creates its store, but catchers only look up the store when their event fires
(`FindBoomerangStoreTest`).

## Catching on lifecycle events

- **Compose** (`CatchBoomerangLifecycleEffect`): uses `LifecycleEventEffect` with the latest key and catcher
  through `rememberUpdatedState`. It runs every time the event fires, for as long as the composable is in the composition.
- **Fragment** (`catchBoomerangWithLifecycleEvent`): has to be called in `onCreate`. It throws if the lifecycle is
  past `INITIALIZED`. It adds a `LifecycleEventObserver` that looks up the store *when the event fires* (not when it
  registers) and removes itself on `ON_DESTROY`.
- Both accept only `ON_START` or `ON_RESUME` (`assertValidForBoomerangCatcher`). These are the events that fire
  when a screen becomes visible again after back navigation. Earlier events don't fire again on return, and later
  events mean the screen is going away.

### Catching on store changes (experimental)

Lifecycle events don't fire for a screen that stays visible while a result is stored, for example under a bottom
sheet or next to another pane. `ObservableBoomerangStore` (`core`, `@ExperimentalBoomerangApi`) covers that case. It
wraps another store and counts the changes that can give a catcher something new (`storeValue`, `storeEvent`,
`restoreState`) in an internal `StateFlow`. The counter is not part of `packState()`.

- **The store turns it on, not the catcher.** There are no separate catching functions. When the provided store is an
  `ObservableBoomerangStore`, `CatchBoomerangLifecycleEffect` also starts `launchCatchingOnChange`
  (`@InternalBoomerangApi`, shared by the integration modules) from the internal `CatchOnStoreChangeEffect`. Every
  other Compose catcher, the serialization ones included, calls `CatchBoomerangLifecycleEffect`, so they all get it.
  In Fragment the same goes for `catchBoomerangWithLifecycleEvent` and the internal `catchOnStoreChange`. With any
  other store nothing changes. It is experimental in 1.8.0; the plan is to make it the default in 2.0.0, which means
  making the default store observable.
- **It adds to the lifecycle path, it doesn't replace it.** The lifecycle event still catches as before.
  `launchCatchingOnChange` catches on each change, but only while the lifecycle is at least at the state the
  catcher's event leads to. A stopped screen still waits for its event.
- **No change is missed between the two paths.** `launchCatchingOnChange` reads the counter when it is called, not
  when its coroutine starts. That's why the Compose effect launches it from a `DisposableEffect` (same apply pass as
  the lifecycle effect) and not a `LaunchedEffect`, whose body only starts on a later dispatch.
- **No catch runs twice for one change.** The store knows which keys are being caught right now, on a change or on a
  lifecycle event (it wraps `tryConsumeValue`). A change made while key K is being caught doesn't count as new for
  K's change catchers, so a catcher that forwards a result under its own key doesn't catch it again. This has to
  cover the lifecycle path too: a Fragment stays alive while stopped, so its change catcher runs while its lifecycle
  catch forwards. Watchers of other keys still see the change. A catch also marks every earlier change as handled
  for the watcher of the same catcher (the lifecycle and change paths share one catcher instance): a change stored
  while the screen was stopped can still be queued in the watcher's coroutine when the screen starts and its
  lifecycle catch takes the value, and the coroutine must not then catch what is under the key now. Putting back a value that wasn't caught goes to the
  wrapped store's `storeValue`, which isn't counted at all.
- **The caller picks the dispatcher.** It has to run on the main thread. A catch runs after `storeValue` has
  returned, never inside it: before each catch the coroutine calls `yield()`, which always waits for a later dispatch,
  even on a dispatcher that resumed it in place (`Main.immediate`). `core` doesn't use `Dispatchers.Main` itself: Desktop only has it with
  `kotlinx-coroutines-swing` (the sample Desktop app doesn't have it), and Compose UI tests drive the composition's
  dispatcher, not `Dispatchers.Main`. Compose uses its effect dispatcher (`rememberCoroutineScope`). `fragment` uses
  `lifecycleScope` with `Dispatchers.Main`, because `lifecycleScope` defaults to `Main.immediate`.
  `launchCatchingOnChange` throws for a scope without a dispatcher and for `Unconfined`. It doesn't check
  `isDispatchNeeded`: a dispatcher can answer differently on every call. Compose 1.13's `FlushCoroutineDispatcher`
  on Desktop and iOS asks the dispatcher it wraps, and answered `false` when the effect started although it
  dispatches later, so such a check rejected Compose's own dispatcher. That the scope runs on the main thread can't be
  checked in common code.
- **Fragment starts it on the first lifecycle event, not in `onCreate`.** `catchBoomerangWithLifecycleEvent` looks up
  the store only when its event fires, because a Fragment the Activity restores is created inside the Activity's
  `super.onCreate`, before the Activity has created its store. The change catching starts there too, right after the
  first lifecycle catch, so there's no gap between the two. Before that event the Fragment isn't visible, so it has
  nothing to miss. `lifecycleScope` stops it when the Fragment is destroyed.
- **It still holds no references to screens (rule 5).** While a catcher collects the counter, the `StateFlow` holds
  its coroutine, but only until that coroutine is cancelled: when the composable leaves the composition, or with the
  lifecycle that launched it. Nothing of it is in the store's data or saved state. Don't replace this with a
  listener registry that callers have to clean up themselves.

The catcher itself stays a plain `BoomerangCatcher`, not a suspend function: it only delivers the result. Coroutines
appear in the public API only in `@InternalBoomerangApi` declarations.

## Design rules

These are the guarantees users rely on. A change that breaks one needs a deliberate decision and a note in the release.

1. **The platforms behave the same.** `AndroidBoomerang` and `MapBoomerang` should return the same results for the
   same calls: `null` for a missing key, and the same `getKeys()`. A new value type goes into the `Boomerang`
   interface and *both* implementations, with tests. Reading a key as the wrong type returns `null` too: the
   typed `Bundle` getters would return a default such as `0`, so `AndroidBoomerang` reads the raw value and casts
   it safely. `commonTest` runs against both implementations (see [TESTING.md](TESTING.md)).
2. **`commonMain` has no platform types.** Android-only APIs belong in `androidMain` as extensions, like
   `AndroidExtensions.kt`. Platform-specific behaviour goes through `expect`/`actual`, like
   `BoomerangFactory`, `boomerangOf` and `rememberBoomerangStore`.
3. **Everything in a store has to be saveable.** On Android a store becomes a `Bundle`. Don't add anything that
   can't go through `packState()` → `restoreState()`.
4. **Watch the public API.** Users implement `Boomerang`, `BoomerangStore`, `BoomerangCatcher` and
   `BoomerangLogger`. Adding an abstract member breaks their code. Prefer an extension function or a member with a
   default implementation, and treat renames and removals as breaking changes. The API dumps in
   `<module>/api/` make every change visible: `./gradlew check` fails when the code and the dump differ.
   After an intended change, run `./gradlew updateKotlinAbi` and commit the updated dumps with it.
5. **The store holds no references to screens.** Catchers are registered per screen and tied to its lifecycle.
   The store only ever holds data.
6. **Main thread only, no locking.** Stores and `Boomerang` values are used from the main thread, where navigation
   and lifecycle events happen, so they're not synchronized. This is documented for users (KDoc and
   `core/MODULE.md#threading`). Don't add a public API that suggests otherwise, such as a suspend function that
   stores from a background dispatcher.
7. **Return copies, not live views.** Getters like `getKeys()` return snapshots, so callers can modify the
   `Boomerang` while they iterate. A live view would behave differently on each platform, because the backing collections do.
8. **KDoc on every public declaration.** Dokka builds the published API reference from it (see [RELEASING.md](RELEASING.md)).
   Explicit API mode makes every public declaration say `public`, so they're easy to spot.

## Adding a new integration module

1. Create the module folder with `build.gradle.kts`, `gradle.properties` (`POM_ARTIFACT_ID`, `POM_NAME`,
   `POM_DESCRIPTION`) and `MODULE.md`, starting with `# Module <module-name>`.
2. Apply `plugins.multiplatform.library` (or `plugins.android.library` for Android-only; it is still a KMP module,
   with code in `androidMain`), `plugins.dokka` and `vanniktech.publish`, and depend on `api(projects.core)`.
   Run `./gradlew :<name>:updateKotlinAbi` and commit the `api/` folder.
3. Register it in `settings.gradle.kts`, add `dokka(projects.<name>)` to the root `build.gradle.kts`, and add
   its publish task to `.github/workflows/release.yaml`.
4. List it in the README module table and installation section, and in [INDEX.md](INDEX.md).
