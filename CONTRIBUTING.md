# Contributing

Burkan is a small Android app with one unusual property: most of what it does can only be confirmed on a real
Galaxy S23. This page covers building and testing, the rules that protect the user's phone, and the code
conventions. How the app works is in [`docs/architecture.md`](docs/architecture.md).

## Building and testing

Requires the Android SDK (platform 37); `local.properties` or `ANDROID_HOME` points to it. Gradle resolves the
JDK 25 toolchain by itself.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest          # unit tests
./gradlew :app:verifyRoborazziDebug       # compare every preview against its baseline
./gradlew :app:recordRoborazziDebug       # re-record after an intentional UI change
./gradlew :app:lintDebug
./gradlew spotlessApply                   # format every Kotlin file and build script
```

Format the code, then run the tests, the screenshot comparison, a debug build and lint before opening a pull request, as
CI does. CI fails on a file `spotlessApply` would change.

Screenshot baselines are recorded on macOS. Another platform anti-aliases a few edges differently, so compare and
record on the same one.

## What only a phone can show

Pairing, connecting to the phone's own wireless debugging, the run after a restart, and anything specific to
One UI cannot be tested without the device.

- Do not claim a device behaviour works because the code compiles or a fake passed. Say what was and was not
  checked, and add an item to [`docs/testing.md`](docs/testing.md) for what was not.
- Every shell command goes through `ShellExecutor`, so the logic around it is tested against a fake fed with
  captured output.
- When something is measured on a phone, record it in [`docs/device-notes.md`](docs/device-notes.md) in the same
  change as the code that relies on it.

## Rules that protect the phone

- **The command set is fixed.** The app builds its shell commands itself from constants and validated package
  names. It never runs text a user typed, and there is no "run a custom command" feature.
- **A package name is validated against `^[A-Za-z0-9_.]+$` before it reaches a command.** Any other value that
  goes into a command is wrapped in single quotes with embedded quotes escaped: the device shell re-parses the
  whole line.
- **`null` from `settings get` means "unset".** Never write it back.
- **Read device state before changing it and restore it afterwards**, including when a run fails or is cancelled.
  What was read is kept on the phone until it is back, so it also goes back when the connection is lost for good
  or the app's process dies under the run.
- **Vulkan is tried before the phone is moved to it, and watched while it is** (`VulkanProbe`, `CrashWatch`). A phone
  whose graphics driver crashes on it is unusable from the moment the launcher is restarted, so nothing of the phone is
  restarted on Vulkan by a way that skips them.
- **Wireless debugging is switched off again after a run** when the app was the one that switched it on.
- **Shizuku is a choice, and the default stays wireless debugging.** A change that touches how the shell is got
  keeps the default's behaviour and its tests as they were. With Shizuku the app switches nothing on and starts
  nothing, and a run never force-stops Shizuku's own app.
- **The ADB private key never leaves encrypted storage**: not in logs, not in exports, not in backups.
- **Nothing private goes into the repository**: no serial numbers, and no list of apps taken from a real phone.

## Commits and pull requests

- **A commit subject is a Conventional Commit**: a type, an optional scope, `!` before the colon for a breaking
  change, then an imperative sentence saying what changed, as in `feat: Add the pairing notification flow` or
  `fix(setup): Keep the pairing code when the screen rotates`. The type is one of `feat`, `fix`, `perf`,
  `refactor`, `docs`, `test`, `build`, `ci`, `chore` or `revert`. The body says why, with a short bullet list when
  several things changed.
- **Turn the hook on once in each clone**: `git config core.hooksPath .githooks`. `.githooks/commit-msg` then
  refuses a commit whose subject does not follow the rule; it lets through what git writes itself, a merge, a
  revert or a `fixup!`.
- **Every commit lands on `main` as it is.** Pull requests are merged with a merge commit, so the branch's commits
  keep their authors and signatures, and release-please reads each one's subject: `feat` raises the minor version,
  `fix` and `perf` the patch, `!` or a `BREAKING CHANGE:` line the major, and each `feat`, `fix` and `perf` commit
  is a line of the changelog. The subject of the merge commit GitHub adds, "Merge pull request #…", is no
  Conventional Commit; its body is the title, below. `.github/workflows/conventional-commits.yml` fails a pull
  request with a commit that does not follow the rule, git's own `Revert "…"` and `fixup!` subjects included:
  reword a revert as `revert: …`.
- **Fold fix-ups into the commit they fix before merging** (`git rebase --autosquash`). A `fix:` for a bug that
  never reached `main` would otherwise be a line of the changelog, and the check refuses a `fixup!` commit left
  on the branch.
- **A pull request's title is a plain sentence**, as in `Add the quick settings tile`. The merge commit's body is
  the title, and release-please reads a Conventional Commit there as one more change, so a title that is a
  `feat`, `fix` or `perf`, or marked breaking, would put its change in the changelog twice. The check refuses
  one; other types pass, as Dependabot's `chore(deps)` titles do.
- **A `Release-As: 1.4.0` line in a commit's body** sets the next version by hand. A changelog line that came out
  wrong is corrected in `CHANGELOG.md` on the release pull request's branch, after the last merge to `main`, as
  its store changelogs are. Never put release-please's `BEGIN_COMMIT_OVERRIDE` in a description: with merge
  commits it would replace the message of every commit the pull request brought.
- Keep a change scoped to one thing.
- Never commit `local.properties`, `keystore.properties`, keystores or build output.

---

## The stack

| Concern | Library |
|---|---|
| UI | Jetpack Compose, Material 3 Expressive |
| Theme colour | MaterialKolor, from the chosen seed and palette style; Android's dynamic scheme for Wallpaper |
| State | Orbit MVI |
| Dependency injection | Metro (`metrox-android`, `metrox-viewmodel-compose`) |
| Navigation | Navigation 3, an alpha, with the Compose alpha it needs |
| Errors | Arrow `Either` |
| Settings storage | DataStore Preferences |
| Secret storage | KSafe |
| Logging | Kermit |
| Icons | Material Symbols outlined (`com.composables:icons-material-symbols-outlined-cmp`) |
| Blur | Haze (`dev.chrisbanes.haze:haze`, `haze-blur`), for the Material style's frosted bars |
| ADB client | `libadb-android` with Conscrypt |
| Shizuku client | `dev.rikka.shizuku:api` and `provider`, through a user service declared in AIDL |
| Serialization | kotlinx-serialization (routes, stored models) |
| Screenshots | Roborazzi through the Compose preview scanner, on Robolectric |
| Open-source licences | AboutLibraries: the Android Gradle plugin and `aboutlibraries-core`, shown in the app's own list |
| Tests | JUnit 4, `kotlin-test` with the power-assert plugin, `kotlinx-coroutines-test`, `orbit-test` |

Versions live only in `gradle/libs.versions.toml`; `./gradlew versionCatalogUpdate` refreshes them. Dependabot
(`.github/dependabot.yml`) also proposes updates every Monday, for the libraries, the Gradle wrapper and the actions
in the workflows, once a release is a week old. It leaves the pinned versions alone, Compose and Navigation 3 among
them while they are alphas, and groups the rest: Kotlin with Metro, the ADB client with its cryptography, the
screenshot tools, and everything else together.

`.github/workflows/dependabot-auto-merge.yml` merges the minor and patch updates of the libraries and Gradle once the
checks `main` requires have passed. Three kinds are merged by hand: a major update; the ADB client's group, to be
tried on a phone first, where a new libadb also needs its checksums recorded again, as described under "Build" below;
and the actions, which run beside the release key.

Metro is a compiler plugin tied to the Kotlin version: move Kotlin first, then Metro.

---

## Project shape

One module, `:app`. Under the package root `io.github.barqallayl.burkan`:

```
<root>/
├── MainActivity.kt, BurkanApplication.kt, App.kt   Entry points and the composition root — nothing else here
├── designsystem/    BurkanTheme, theme options, component/, preview/
├── core/
│   ├── di/          AppGraph; the bindings no class can make for itself
│   ├── model/       Types more than one feature needs: AppError, AppErrorType, enumOrNull
│   ├── navigation/  Routes, Navigator, navigation entries
│   ├── shell/       ShellExecutor and its ADB implementation
│   ├── storage/     DataStore- and KSafe-backed storage
│   ├── store/       The app-scoped stores the screens open on
│   └── ui/          Composables and Android helpers more than one feature uses
└── feature/<feature>/
    ├── data/        Repositories, parsers, anything that touches the shell or the system
    ├── model/       Domain types and the feature's errors
    └── ui/          *Screen.kt, *ViewModel.kt
```

- **Split by feature, then by responsibility** — never by technical layer across the whole app.
- **`model/` is plain Kotlin.** No Android framework types, no serialization annotations. A type that needs one
  belongs in `data/`.
- **Raw shell output never leaves `data/`.** Screens and ViewModels see domain models.
- **Promote into `core/` when a second feature actually needs a type, never in anticipation.**
- **The design system is a `designsystem` package at the root**, beside `core/`. It holds the theme, the
  `Burkan*` components and the preview annotations. It has no feature logic and no user-facing text of its
  own: a component that needs text takes it as a parameter.
- **No dead code.** No unused state fields, side effects, parameters, strings or public API with no caller.
  Removing the last caller removes the API.

Services and broadcast receivers are entry points like an activity: they resolve what they need from the graph
and hand over to a class in a feature's `data/`. No logic lives in them. The one service that does more is
`ApplyService`: it holds the run's job and the job that waits for the lock, which have to live as long as the
service does, and decides between them as intents arrive. What a run does and what it waits for are decided in
`ApplyController` and `AutoApply`, which are tested; keep it that way.

---

## A screen

Three functions, in `feature/<feature>/ui/<Name>Screen.kt`:

1. **The public screen** takes route arguments and nothing else. It resolves its ViewModel in the body — never
   as a default parameter — collects state and side effects, reads composition locals, and passes plain values
   and callbacks down.
2. **A private stateless content composable** takes state and callbacks. No ViewModel, no composition-local
   reads: everything arrives as a parameter, so a preview can supply it.
3. **A preview** of the content composable with sample state.

**A screen too large for one file** keeps those three in `<Name>Screen.kt`, and gives each part of it a file of its own
beside it, named after the screen: `HomeNotices.kt`, `HomeSurfaces.kt`. What only one file uses stays `private` in it.
The previews stay with the screen, also those of a part: a screenshot is named after the file its preview is in.

```kotlin
@Composable
fun SettingsScreen() {
    val viewModel = metroViewModel<SettingsViewModel>()
    val state by viewModel.collectAsState()
    val navigator = LocalNavigator.current
    viewModel.collectSideEffect { effect ->
        when (effect) {
            SettingsSideEffect.OpenLicences -> navigator.push(LicencesRoute)
        }
    }
    SettingsContent(state = state, onLicencesClick = viewModel::openLicences)
}
```

**The ViewModel** is Orbit MVI, with its state and side effects in the same file. There are no `*Contract.kt`
files:

```kotlin
@Immutable
data class SettingsState(val applyOnBoot: Boolean = true, val isSaving: Boolean = false)

sealed interface SettingsSideEffect {
    data object OpenLicences : SettingsSideEffect
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SettingsViewModel(
    private val settings: SettingsStorage,
) : OrbitContainerHost<SettingsState, SettingsState, SettingsSideEffect>, ViewModel() {
    override val container = orbitContainer<SettingsState, SettingsSideEffect>(SettingsState())
}
```

- **A screen that posts no side effects uses `Nothing`** as the type. No empty sealed interface.
- **No business logic in composables**, and no user-facing text in a ViewModel. It holds errors and keys; the UI
  resolves them to strings.
- **Nothing outside the composition navigates.** There is no app-scoped navigator. Background code that must move
  the user signals through state, and `App.kt` reacts.
- **`App.kt` decides the start destination** from whether setup is complete. No screen navigates on finishing
  setup or on losing it; a second authority over that decision races the first.

---

## Navigation

Navigation 3, used directly:

- Routes are `@Serializable` objects and classes implementing `NavKey`, all declared in `core/navigation/`.
- `Navigator` wraps the back stack and exposes `push`, `pop`, `replaceAll`. It is created in `App.kt` and provided
  through `LocalNavigator`. A screen already on top is not pushed again, so two quick taps open it once.
- **The start route is read once; moving elsewhere altogether is `replaceAll`.** Never give `NavDisplay` a new back
  stack in place of the old one, by a changing start route or a key: a stack dropped whole takes nothing off it, so
  its screens' ViewModels are not cleared, and the next time one of those screens opens it gets the old ViewModel
  back with what it held. `replaceAll` takes the old screens off, which clears them; `ReplaceAllViewModelTest`
  pins both halves.
- One `entryProvider` maps every route to its screen.
- **Every route round-trips through serialization in a test**, so a route that cannot be saved fails a test
  instead of crashing on the first rotation.
- **Every destination change moves by the style's `ScreenMotion`** (`core/navigation/ScreenTransition.kt`): a transition
  for going forward and back, and where both screens are while a finger holds the back gesture. `ScreenHost` gives it
  to `NavDisplay` for the app's screens, and `PageHost` to setup's pages. What each style does is under UI, below. A
  screen does not set its own transition.
- **Navigation 3 stays on 1.3 or later.** There the gesture only places the screens (`predictivePopTransformSpec`),
  and as the finger lifts the way back takes over from where they are, at their speed. 1.2 plays the gesture's own
  transition to its end instead, at an even pace, and stops dead. 1.3 needs Compose 1.14, so both are pinned as
  alphas in `gradle/libs.versions.toml` and moved together by hand. Compose UI and Foundation have to be of one
  version, or the app crashes at the first drag; `ComposeVersionsTest` checks it. Try a drag, a swipe back and a sheet
  on a device after each move.
- **A Settings screen opens as Settings' own window** (`Context.openSettings`), not inside the app's entry under
  recent apps.
- **A link opens with `openIfPossible`** (`feature/settings/ui/Links.kt`), not with Compose's own `openUri`, which
  throws on a phone that has nothing to open a link with.

---

## Dependency injection

Metro, one graph:

- `core/di/AppGraph` is the `@DependencyGraph(AppScope::class)`, created in `BurkanApplication` with the
  `Application` passed to its factory.
- **A class binds itself**, so adding a feature never edits a file another feature shares. An implementation
  carries `@ContributesBinding(AppScope::class)` beside `@Inject`, and one the app holds a single copy of adds
  `@SingleIn(AppScope::class)`:

  ```kotlin
  @Inject
  @SingleIn(AppScope::class)
  @ContributesBinding(AppScope::class)
  class DataStoreDeviceStateStorage(
      @Named(DEVICE_STATE_STORE) private val dataStore: DataStore<Preferences>,
  ) : DeviceStateStorage
  ```

- **A `@BindingContainer` in `core/di/` provides only what no class can bind itself**: values (the app's own
  package name, its version, the app-wide coroutine scope, the clock) and the DataStore files (`AppBindings`,
  `StorageBindings`).
- ViewModels are contributed with `@ContributesIntoMap` + `@ViewModelKey` and resolved with `metroViewModel()`.
  `LocalMetroViewModelFactory` is provided once, in `App.kt`.
- Activities, services and receivers are constructed through `metrox-android`'s component factory.
- **Never give a `@DependencyGraph` interface a companion object.** The compiler plugin generates one, and a
  hand-written one crashes the compiler.

---

## Errors

- **A function that can fail returns `Either<AppError, T>`.** It does not throw across a layer boundary.
- `AppError` is an interface in `core/model/`. Each feature adds its own errors as a sealed type that implements
  it, in the feature's `model/`. `AppError` itself cannot be sealed: Kotlin requires a sealed type's direct
  subtypes to be in its own package.
- **Cancellation is rethrown, always.** Catching `CancellationException` as a failure turns a closed screen into
  an error message.
- **Only the unexpected is logged as an error.** "No Wi-Fi", "not paired", "wrong pairing code" are known
  outcomes with their own error types.
- **Errors become text through `AppErrorType`**, in `core/model/`: an enum with one entry per user-facing message,
  each carrying its string resource, and one function mapping errors onto it:

  ```kotlin
  enum class AppErrorType(@StringRes val resource: Int) {
      NoWifi(R.string.error_no_wifi),
      NotPaired(R.string.error_not_paired),
      Unexpected(R.string.error_unexpected),
  }

  fun AppError.messageRes(): Int = when (this) {
      ConnectionError.NoWifi -> AppErrorType.NoWifi.resource
      ConnectionError.NotPaired -> AppErrorType.NotPaired.resource
      else -> AppErrorType.Unexpected.resource
  }
  ```

  State holds the `AppError`; the UI calls `stringResource(error.messageRes())`.

---

## Storage

- **DataStore holds settings**: apply on boot, the user's exclusions, the appearance preferences, the run log.
  A file is opened with `preferencesStore` (`core/storage/`), which replaces one that can no longer be read with an
  empty one: left as it was, it would fail every write as well as every read. It is read through `dataOrEmpty`,
  which reads as empty when the file cannot be read, and written through `editOrLog`, which logs a failed write
  and goes on. An enum is stored by its name and read back with `enumOrNull`, as a name from another version of
  the app may not be one of this version's.
- **KSafe holds secrets**: the ADB private key and certificate. Encrypted, excluded from backup.
- **Reads that touch disk are flows**, collected by a store or a ViewModel. Never a blocking read in a composition or in a
  ViewModel constructor.

---

## Stores

- **What a screen shows on opening is already in memory.** A store is an app-scoped class that reads its data
  ahead of the screens and keeps it current in a `StateFlow`: `SettingsStore` (the settings and the phone's
  state), `RunLogStore`, `InstalledAppsStore` and `LibraryStore`. `StoreWarmUp`, called when the activity is
  created, starts them; the services do not.
- **A ViewModel takes the store's value as its first state** and then collects the store, so a screen opens with
  its content. Its state is nullable or `Loading` only for the case the store has nothing yet, which a screen
  still draws as loading.
- **A store only reads.** Writes go through the storage interface; the store sees the change like anyone else.
- **Data that can go stale is refreshed without being withdrawn**: the list of installed apps is listed again each
  time its screen opens, and the old list stays on screen until the new one replaces it.

## UI

- **Material 3 Expressive components**, Expressive variants where one exists (buttons, loading and progress
  indicators, app bars). Colours come from the scheme and type from the theme; nothing is styled at a call site.
  `ExperimentalMaterial3ExpressiveApi` is opted in module-wide.
- **A button is one of the design system's** (`designsystem/component/BurkanButtons.kt`): `BurkanButton`,
  `BurkanTonalButton`, `BurkanTextButton` and `BurkanIconButton`. In the Material style they are round and turn
  squarer while pressed, with Material's 16 dp beside the label; One UI's stay pills. A screen's main actions are
  Material's medium size: give the button `heightIn(min = ActionHeight)`, `burkanButtonShapes(ActionHeight)` and
  the label `ButtonDefaults.textStyleFor(ActionHeight)`. The height is a least height, never a fixed one: at a
  large text size the label has to be able to grow. One filled button to a screen where that can be had.
  Use `burkanButtonColors()` for a filled action and `accentTextColor` for accent text. In One UI the fill
  is dark enough for white labels, and the text colour depends on the surface. Marks and large words keep the
  original blue. Quiet text is `onSurfaceVariant`; on what One UI raises off its cards, a neutral pill or the
  floating search, it is `raisedQuietText`, a shade stronger. A sheet sets that for everything on it.
  In `ActionPair`, put the main button first. When both labels do not fit side by side at their requested
  size, the main action goes above the alternative. Sheet actions lose their optional icons first.
- **A tooltip names what an icon alone does not, and says what a word of Android's means** (`BurkanTooltip`):
  every `BurkanIconButton` shows its label when touched and held, and Home's renderer cells say what part of the
  phone each is, in a bubble above the cell where the finger does not hide it. A tap shows it too wherever a tap
  does nothing else, as on those cells; such a bubble is persistent (`rememberTooltipState(isPersistent = true)`)
  and stays until the next touch elsewhere, long enough to read a sentence. A tooltip is never the only place for
  something that must be read; nor is it on a row whose tap does something else, or in a sheet, which say what
  they mean in words.
  A quieter button takes `burkanTonalButtonColors()`: Material's secondary container in the Material style, grey
  in One UI. Neither is set at a call site.
  At rest Home docks its actions in Material's split button (`SplitButtonLayout`): the main action, and a menu of
  the rarer ones beside it, so there is one place to act and the content holds no action rows. From the start of a
  run until Done there is one thing to do, and its button takes the whole width.
- **Text that stands out takes `emphasis(base, emphasized)`** (`designsystem/Emphasis.kt`): Material's emphasized
  twin of the style in the Material style, a heavier weight of the same style in One UI. No `fontWeight` is set
  on a Material screen.
- **A wait of a few seconds turns Material's loading indicator; a longer one, a progress indicator.** Reading the
  status and the light apply are the first kind, restarting every app the second.
- **A list being read is a skeleton of itself, never a spinner** (`designsystem/component/BurkanSkeleton.kt`):
  `BurkanSkeletonItem` rows in the list's own shape, with soft blocks where their icon, lines and control will be,
  each line exactly one line of its text style tall, and what is already known (a search field, a filter bar as
  `BurkanFilterRowSkeleton`) in its place. They breathe together with the screen's `rememberSkeletonPulse`, and
  are still with Android's animations removed. The first row tells a screen reader what is loading; the rest say
  nothing. The list arrives in the same place and nothing moves. Exclusions and the licences do this.
- **An indicator for a read from the phone itself waits `waitedLongEnough` (200 ms) before it shows**, so a read
  that is over in a frame or two shows nothing rather than an indicator that flashes. The log and Settings do this.
- **Material's top bars are frosted glass** (`designsystem/component/Glass.kt`, built on Haze). A screen's list
  runs under its top bar and shows through it blurred and washed with the screen's colour. The screen marks its
  scrolling content with `Modifier.glassSource(appBar)`, and `BurkanTopBar` frosts itself as the content is scrolled
  under it, which it learns from `contentScroll`. A screen whose list is
  searched, Never restart these apps and the licences, has the search as its top bar instead (`BurkanSearchAppBar`):
  the way back and the field, glass too, going as the list is scrolled on and back on the first scroll the other
  way, with the screen's title heading the list (`BurkanListTitle`). Material's own `AppBarWithSearch` is not used,
  as it keeps the keyboard from its field until a search of its own opens. Buttons docked at the
  foot are not glass, as Material blurs nothing behind its own docked and floating actions: they float over the
  content on their own fill, and the foot takes `Modifier.footFade()`, a fade of the screen's colour from
  the middle of the lowest button to its end, so that a row does not come out below it cut in half. Above that nothing is
  laid behind the buttons; a disabled one, whose fill is a see-through tint, is backed with the screen's colour so
  the content does not show through it. `FadeRise` is the room kept above the buttons. A blur reads across a whole
  bar; around a button it only smears the text under it. A screen does not set a bar's colours. A screen's title is as large as its
  `rememberBurkanAppBar(BarSize…)` asks, with `Modifier.topBarScroll` on the scaffold: medium on Home and on the
  screens that list things or are reached from Settings, large on Settings, small on a report (the crash screen).
  Getting started after Welcome has no title in its bar: each page is a `GettingStartedPage`, whose heading is the
  page's own, under its mark, with its action docked at its foot. A medium or large title shrinks into the bar as
  the content scrolls, and wraps to a second line rather than be cut; a count or a state of what the screen holds is the bar's `subtitle`. In a window
  less than 480 dp tall every bar is small, so the content keeps the window. One UI's bars are not glass:
  its content fades out under them, and is gone altogether under the status bar and the navigation buttons.
  With Android's three navigation buttons in place of gestures, a Material screen whose content scrolls to the foot
  has a strip of the same glass behind them: `bottomBar = { NavigationButtonsGlass(appBar) }`, or under what is
  docked there. Android's own strip is off in the app's window, and `BurkanBottomSheet` turns it off in its own, which
  is a separate one. Look at a new screen with the buttons too:
  `adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton`, and the same
  with `gestural` to go back.
  Previews draw the glass without its blur, as an all but solid wash: the screenshot tests' renderer cannot
  compile the blur's shader. The phone gets the same wash in battery saver and while One UI's "Reduce transparency
  and blur" is on (`designsystem/GlassPreference.kt`; device notes, section 14).
  Android's own word on blur, `isCrossWindowBlurEnabled`, is not followed: the S23 is not built for blur between
  windows, so it is false there all the time.
- **Motion comes from `burkanMotion`** (`designsystem/Motion.kt`), not from a spring or a tween written at a call
  site. In the Material style what moves, changes size or changes colour rides the theme's motion scheme: a
  spatial spring for the first two, an effects spring for colour. A fade that makes way for another is timed
  (`vanish()`, then `appear()`), because the second has to wait for the first and a spring cannot wait. In One UI
  they are that style's fixed curve. Going from one screen to the next is the exception: each style
  has the system's own motion, with the system's own values. Material's is the one Material 3 has had since 1.6 and
  Android draws between two of its screens: both slide a fifth of the width and change places in one short fade
  (`slideTransition`), and under the back gesture both shrink, the one before under a scrim, and follow the finger up
  and down (`slideSwipe`), with the leaving one's corners rounded (`SwipedCorners`), which a transition cannot do. It is
  Material's `HorizontalSharedAxisNavigationTransitions` written out, because that does not turn round right to left;
  `MaterialTransitionTest` runs both and compares every frame. Both screens fade at once, so what is behind them shows
  for a moment: keep the app's surface the colour of its screens. One UI slides the new screen over the old, which
  gives way and dims (`oneUiTransition`): the phone's own, measured in its Settings (device notes, section 18). Under
  the back gesture (`oneUiSwipe`) the screen stays with the finger to the middle and goes on slower. Change a value
  there only with a new measurement, which `OneUiTransitionTest` then holds it to. Setup's pages use the same motions.
  All of them turn round in a right-to-left layout.
  - The same object names the common changes, so a screen does not build them: `swapInPlace()` for a small thing
    replaced in its place, an icon or an indicator, which shrinks away as the new one grows in;
    `expandInPlace()` and `shrinkInPlace()` for a line that opens under what is there; and
    `Modifier.listRowMotion(this, motion)` on a lazy list's row, which fades in and out and glides to its new place
    when a filter or a search changes the rows before it. A list whose rows open in place passes `glides = false`:
    the rows under an opening one would chase each new height and trail it.
- **A control that changes the app's look holds still until the look changes.** The old look is pictured the
  moment the control is tapped, so anything of it still moving would be frozen half way in the picture. Such a
  control draws no ripple, does not change shape while pressed, and shows its own new state through
  `heldUntilRevealed(value)`. `BurkanChoiceList(changesLook = true)` does all three.
- **What a screen reader needs is said in the design system.** A bar's title, a group's title and a sheet's
  title are headings (`semantics { heading() }`), set in `BurkanTopBar`, `BurkanSectionTitle` and the sheet's
  parts. Text that changes by itself, as Home's status and its notices do, is a polite live region.
- **Material's margin follows the window**: `ScreenMargin` and `ContentMargin` are 16 dp in a compact window and
  24 dp from 600 dp of width up. One UI's do not change.
- **A question that interrupts is `BurkanConfirm`**: Material's dialog in the Material style, with an icon at its
  head, a centred title, text that scrolls while the buttons stay put, and a confirm button that names its action.
  A confirm that removes something, as redoing setup forgets the pairing, is `destructive`, and it and the icon are
  in the error colour. One UI asks the same on its floating sheet. A choice is never a dialog: it is a sheet.
- **A sheet ends once, and a question is answered once.** What a button in a sheet does goes in `hide { … }`: it runs when
  the sheet has gone, and only the first tap counts, whatever is touched on the way (`SheetExit`). `BurkanConfirm` takes
  the first answer alone too. What an answer does names what it is to be (`choose(target)`), never "the other one": done
  twice, that would undo itself.
- **A setting of the phone's that the look follows is read with `rememberGlobalSetting`**, which reads it again each time
  the app comes to the front: Android may hold back word of a change from an app that is behind Settings.
- **What can be taken back is done at once, and offered back**: no question first, then `BurkanSnackbarHost` says
  what was done, with Undo, for Android's long snackbar time (longer with a screen reader). A screen has one
  `SnackbarHostState`, and shows its host in one place at a time: in its `Scaffold`, or inside a sheet open over
  it, which would otherwise hide it, between the sheet's content and its buttons. Undo shows its result where the
  user can see it. Ask first, with `BurkanConfirm`, only for what cannot be taken back.
- **A sheet or a dialog frosts the screens behind it**, in both styles, and `App` blurs its screens for them
  (`glassBackdrop`). A sheet takes `Modifier.frostsBehind()`: the blur is as strong as the sheet is up, so it clears under
  the finger that pulls the sheet down and is gone when the sheet is. A dialog, which comes and goes in its place, calls
  `GlassBehindWindow()`. The blur is the app's own. Android's blur behind
  a window (`FLAG_BLUR_BEHIND`) does nothing on the Galaxy S23, which is not built with it.
- **What floats over the content in One UI is a piece of glass** (`Modifier.glassPane`): the round buttons of its
  bar, and its floating search. It blurs less than a bar and keeps half of its own colour, so that a line of
  text passing under it still shows.
- **A screen's content keeps to a readable width.** Whatever holds it ends its modifiers with
  `Modifier.readableWidth()` (`designsystem/component/ReadableWidth.kt`), after any scrolling: on a phone held
  sideways or in a wide window the content is centred at 640 dp, and the bars still span the screen.
- **A row's value is its trailing text**, not a pill, where it only informs: a version, On or Off, a renderer. A
  second line that is an identifier, a package name above all, takes `supportingOneLine` and is shortened in its
  middle instead of wrapping.
- **Content sits in segmented groups.** Related rows form one group whose outer corners are large and whose inner
  corners are small, with a 2 dp gap between segments (`designsystem/component/BurkanSegment.kt`). A row of a list
  is a `BurkanSegmentItem`; anything else goes in a `BurkanSegment`. Pass each its index and the group's count.
  There is no free-standing card and no divider: a group of one is still a segment.
  - A group has a `BurkanSectionTitle` when the screen has more than one kind of group.
  - A segment that needs to stand out takes a container colour from the scheme: `primaryContainer` for the row to
    tap in a setup page's way through Settings, the held-up container for a notice in One UI. A notice in the
    Material style keeps the segment's own colour, and only its badge is held up: nothing on Home outweighs the
    picture.
  - Home's status is not a segment in the Material style: it is the phone set on a shape of the state (`PhoneHero`,
    over `MorphingShape`), the shape and its fill saying the state before a word is read, and morphing from one state
    to the next. Welcome and Home share `PhoneDrawing` and `PhoneShapes`. The smaller phone on Home keeps the
    volcano and uses fewer, larger keys. During a run it carries the progress, a wavy ring round the shape
    (`HomeHero`), and what is under it stays folded so that the picture keeps the screen.
  - A click or a toggle goes inside the segment (`onClick`, `interaction`), so its ripple follows the corners.
- **The look is tuned through preferences, not code.** `BurkanTheme` takes every appearance choice as a
  parameter: the scheme's inputs go to MaterialKolor's `DynamicMaterialExpressiveTheme`. The typeface is not a
  preference: the Material style is set in Google Sans Flex on `MaterialTypography`, and the One UI style in the
  phone's own font on One UI's type scale. The only defaults are those in
  `SettingsStorage.Defaults`.
- **The appearance preferences** are stored in `SettingsStorage` and edited in Settings:

  | Preference | Options | Default |
  |---|---|---|
  | Style | Material, One UI | Material. An install from before this default, on a Samsung phone, keeps One UI |
  | Dark theme | System, light, dark | System |
  | Pure black (Material only, under Dark theme) | On, off | On |
  | Color (Material only) | Wallpaper, blue, indigo, purple, pink, red, orange, green, teal | Blue |
  | Palette style (Material only; set by the phone with Wallpaper) | The ten MaterialKolor styles | Tonal spot |

  The size of text is the phone's own setting, and the app does not change it.

  `SettingsStorage.appearance()` combines their flows into one `Appearance`; `App.kt` collects it through
  `AppViewModel` and passes the values to `BurkanTheme`. The Material style's scheme is generated from the chosen
  colour in the chosen palette style, under Material's 2026 colour spec; with Wallpaper it is Android's own dynamic
  scheme, which carries the wallpaper's other colours and the phone's style and follows its contrast setting. One UI
  takes its accent from `BurkanBlue` whatever the Material style's colour is. The colour and the palette style are
  stored under the keys version 1.2.0 used, so a choice made then comes back. A change of theme or colour spreads from the tap in a circle; a
  change of style is wiped down the screen, a level line running from the top edge to the bottom with the new look
  above it (`ThemeReveal`, with the shape from `ThemeColors.revealShapeTo`). A change made during a reveal starts
  its own over it, from the look then in place, and the first runs on to its end underneath. A sheet, being a
  window of its own, changes in the same circle or on the same line as a `RevealParticipant`. `App` reports whether
  the app is dark through `onThemeChange`, and `MainActivity` colours the system bars' icons to match. Defaults
  live in one `Defaults` object in the storage class, so a preview and a fresh install agree.
- **A list row is `BurkanSegmentItem`**, Material's segmented list item: a pressed row and a selected or ticked one
  change shape as well as colour. A setting that is switched on is not a selected row; only its switch shows it.
- **A choice is made in a bottom sheet** (`BurkanBottomSheet`), open in full or closed, never half open. In the
  Material style it is Material's: as wide as the screen, docked to the bottom, in `surfaceContainerLow`, with
  its groups a tone higher. In One UI it is a card floating above the bottom of the screen. A preview draws a
  sheet's content inside `BurkanSheetPreview`, so it is on the sheet's own colour.
  One option out of several is a `BurkanChoiceList` of radio segments and applies at once with the sheet left
  open, so a theme can be compared in place; the style's sheet closes as a style is chosen, since the sheet
  changes with it, and the new style wipes down the screen once the sheet has gone.
- **A row that removes or forgets something** (Redo setup) has its name and icon in the error colour in the
  Material style, its line under them in the quiet colour, and asks in `BurkanConfirm` with `destructive`.
- **A filter over a list is `BurkanFilterRow`**, one option at a time with its count: Material's connected toggle
  buttons in the Material style, sharing the width while they fit and turning into chips that scroll sideways once
  they do not, and chips in One UI. A list with nothing in it shows no filter. A short choice of settings, the dark
  theme, takes `FilterFit.Shrink`: it stays one bar of buttons sharing the width at any text size. When the labels
  do not fit, the buttons drop their icons first, then the labels get smaller together until the longest fits, down
  to 11 sp.
- **Body text breaks its lines by the paragraph** (`withEvenLines`), which leaves them closer to one length. Titles and
  labels, which are short, break as they come, and so does a licence, whose web addresses it would break.
- **One font is bundled, and none is downloaded.** The Material style is set in Google Sans Flex, Material 3
  Expressive's own face, carried as one variable file in `res/font` and set at each weight the scale asks for
  (`designsystem/Typography.kt`): display and the larger headlines bold, titles semibold, labels medium, body
  regular, and each emphasized style a step heavier. One UI keeps the phone's own font, which is part of its look.
  What has to line up in columns, the log's steps and the crash report, is in the phone's fixed-width font
  (`FontFamily.Monospace`) in both. A font has an entry in `app/aboutlibraries/libraries/`, with its licence in
  `app/aboutlibraries/licenses/`, so it appears on the licences screen.
- **English only.** One `res/values/strings.xml`. No user-facing string as a literal, in a composable or a
  ViewModel.
- **Say it in fewer words.** If a word can go, it goes. In particular:
  - The voice is calm and exact: no contractions, no "we", and no "your" where the screen already says whose.
  - A row's subtitle is a phrase of three to six words, not a sentence, with no full stop.
  - An error says what happened, then what to do, in two short sentences at most.
  - A dialog's text says only what follows from the choice and what it costs; its title already names the action.
  - One word for one thing: "turn on" and "turn off", never "switch"; **Wireless debugging** with a capital, as the
    setting is named; "restart", not "close and reopen", unless the difference matters.
  - To send the user to a setting, give a button that opens it, rather than a path in words. Where no button can
    go, as in the Log, name the screen, not every step to it.
- Use `start`/`end`, never `left`/`right`.
- **The app is English on every phone, and reads as English on every phone.** A paragraph takes the direction of its own
  words and keeps to the side the screen starts from (`inItsOwnDirection`, which `BurkanTheme` lays over both type
  scales), so a text's style comes from the theme; left to the phone's language, an Arabic phone put the full stops at the
  wrong end. Numbers are written 0 to 9 (`Context.westernDigits`, laid over the application and
  `MainActivity`). A digit that is typed may be any language's: read it with `digitToIntOrNull`, never against `[0-9]`.
- **Icons are Material Symbols outlined** (`MaterialSymbols.Outlined.*`), in both styles and in the top bars too.
  Do not hand-roll a vector the set has. Anything that points, back, a chevron, an undo, comes from `BurkanIcons`
  (`designsystem/BurkanIcons.kt`), where each is mirrored once for a right-to-left layout: the set has no mirrored
  copies of its own.
- **The phone answers in touch where an outcome matters**, through Compose's `LocalHapticFeedback`: a switch ticks
  on and off (`ToggleOn`, `ToggleOff`), and a run the user watched on Home ends in `Confirm` when it went as it
  should and `Reject` when it failed. Nothing else vibrates: a haptic that fires on every tap stops meaning anything.
- **Never colour alone** to carry meaning. Pair a status colour with an icon or a label: "Vulkan" and "OpenGL"
  are written out, not shown as green and red dots.
- **Marks are round, and Material's expressive shapes lead** (`designsystem/component/BurkanBadge.kt`): an icon
  badge (`BurkanIconBadge`) and an outcome, a run's result or a step done (`BurkanStatusMark`), sit in a circle of
  their tone's container on rows, cards and sheets. The shape library is kept for the few marks that lead a screen:
  the drawn phone on its shape on Welcome and Home (`PhoneHero`), a setup page's working mark in a
  nine-sided cookie and its step done in a soft burst, and the chosen colour's swatch. Material asks for those shapes
  sparingly; on every row they would compete with Home's. The shape follows what the mark stands for, never its state,
  which the tone and the glyph say. One UI's marks are all round.
- **Illustrations** live in `designsystem/illustration`, one drawing for each style. Material's
  (`MaterialPictures`) is an object in rounded lines, in two tones of the theme's colour, on one pale shape. One
  UI's (`OneUiPictures`) is one solid white symbol on a rounded tile, in a gradient of close colours that belongs
  to its subject and does not follow the accent. In both, leave out the app's logo, sparkles and small detail. Draw
  each piece on a 160-unit square, with its pivot in the same coordinates. The words beside it must make sense on
  their own. An empty list or an error moves once, a prompt plays three times, and finishing setup gets one
  celebration. Previews and reduced motion show the last frame.
- **A state has colours of its own, never the accent.** Good and held up are generated as roles with containers
  (`designsystem/StatusColors.kt`, read through `burkanStatusColors`) from fixed seeds, One UI's own green and
  orange, at the tones of Material's error role, so they stay apart from the app's blue.
  The colour is for text and icons on a surface, the container for a fill, with its `on…Container` on it.
  What has failed is the scheme's error role. The primary means chosen or in progress, never a state.
  `StatusColorsTest` holds each container's text to 4.5:1.

---

## Previews and screenshots

- **`@BurkanPreview`** is the multipreview annotation. Paired with
  `@PreviewWrapper(BurkanPreviewWrapper::class)`, the preview renders in the app's theme with the default
  preferences, in Android Studio and in screenshot tests alike. `@PreviewWrapper` can only annotate a function,
  so it goes on each preview rather than inside `@BurkanPreview`. A preview that needs dark, large text or
  the other style leaves the wrapper off and wraps its body in `BurkanPreviewTheme(…)`.
- **Preview the stateless content composable with sample state.** A preview that resolves a ViewModel renders in
  neither Android Studio nor a screenshot test.
- **Sample data is pinned to a fixed date**, and nothing in a preview reads the real clock.
- **Every preview is a screenshot test.** Roborazzi's `generateComposePreviewRobolectricTests` renders each one
  under Robolectric, private previews included. There are no hand-written screenshot tests to keep in sync.

  ```kotlin
  roborazzi {
      generateComposePreviewRobolectricTests {
          enable = true
          packages = listOf("io.github.barqallayl.burkan")
          includePrivatePreviews = true
          robolectricConfig = mapOf(
              "sdk" to "[34]",
              "qualifiers" to "\"w411dp-h914dp-xxhdpi\"",
              "application" to "io.github.barqallayl.burkan.RoborazziTestApplication::class",
          )
      }
      outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
  }
  ```

  - **Baselines are committed**, under `app/src/test/screenshots`. Left in `build/`, a clean wipes them and
    `verify` compares against nothing and passes.
  - **`RoborazziTestApplication`** implements `MetroApplication` with stand-ins for the receivers. Robolectric creates
    the manifest's receivers as it starts, and ours take constructor arguments, which its plain `Application` has none to
    give.
  - Robolectric may not start on the newest SDK; render at one it supports. The `apiLevel` in a preview annotation
    names the image and does not select the runtime.
  - `android.testOptions.unitTests.isIncludeAndroidResources = true`, or every screenshot is blank.
- **Look at the new images before keeping them.** Recording accepts whatever renders. One preview is recorded alone
  with `./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true --tests '*Name*'`.
- **The image of a deleted or renamed preview comes back**: recording copies whatever is left in
  `app/build/intermediates/roborazzi`. Delete it there as well as from `app/src/test/screenshots`.
- **A state worth looking at deserves a preview**: loading, failed, not set up, dark, large text. They are the
  states awkward to reach on a real phone.
- **Every screen that loads has a loading, an empty and a failed preview**, where the screen has such a state. A
  list that is empty or could not be read shows `BurkanMessage` (`designsystem/component/`): a picture, a title,
  a sentence saying what will appear or what went wrong, and a way on where there is one. Loading keeps the layout
  of what is loading where it can, so nothing jumps when it arrives: a list's is its skeleton.

---

## Testing

- **Exercise the real class.** Instantiate the repository or ViewModel under test and give it fakes for its
  collaborators. A test that asserts on a fake's canned answer tests nothing.
- **Fakes, not mocking frameworks.** Extract an interface rather than making a class `open` for a test.
- **Parse captured device output, not hand-built strings.** The fixtures in `app/src/test/resources/fixtures/`
  follow the formats in `docs/device-notes.md`, with invented third-party package names. When the device shows a new shape, add it as a fixture.
- **Assert on the commands sent.** For every flow there is a test that runs it against a recording fake shell and
  compares the exact command list, in order.
- **Unit tests construct no Android framework types** (`Application`, `Context`). Code that needs one sits behind
  an interface.
- `ComposeVersionsTest` holds Compose's UI and Foundation to one version. A library updated ahead of the BOM can raise
  one alone, which every other test passes and the first drag in the app crashes on.
- A fake that reimplements a production rule shares that rule's code, so an assertion against the fake means
  something.
- **Assertions are `kotlin.test`'s,** which Kotlin's power-assert plugin rewrites in test code so that a failure
  prints the values in its expression. A `kotlin.test` function not yet in the `powerAssert` list in
  `app/build.gradle.kts` gets no diagram until it is added there.

---

## Build

- **JDK 25 toolchain, JVM 17 bytecode**, the Gradle wrapper, versions only in `gradle/libs.versions.toml`.
- **Compile with `-Xreturn-value-checker=check`.** Consume a returned value — bind it, `fold` it — or say in a
  comment why it is dropped.
- **Opt-ins go in `compilerOptions.optIn`** at module level, not as `@OptIn` scattered through the source.
- **Context parameters are not used.** A class gets what it needs through its constructor, from the graph, and a
  function through its arguments, so a call shows everything it depends on. A context parameter would be a second,
  unseen way in.
- **A release is a merged pull request.** After each push to `main`, release-please
  (`release-please-config.json`, run by `.github/workflows/release.yml`) keeps a pull request titled
  `chore: release <version>` open, with the version chosen from the titles merged since the last release, the
  raised `versionName` and `.release-please-manifest.json`, and the version's section of `CHANGELOG.md`. The
  workflow then adds the next `versionCode`, one more than `main`'s, and the store changelog under each processor's
  version code (`fastlane/metadata/android/en-US/changelogs/<versionCode>1.txt`, `…2.txt` and `…3.txt`, the same
  text in each), made from that section and cut to F-Droid's 500 characters
  (`.github/scripts/prepare-release-pr.sh`), and marks the pull request `release/ready`. Edit the changelog files
  on the branch if they need it, after the last merge to `main`, since a new one rewrites the branch. Merging it
  makes release-please tag the commit `v<versionName>` and open a draft release; the workflow runs the tests, the
  screenshots and lint, builds the signed APKs with `./gradlew :app:githubRelease`, uploads them to the draft and
  publishes it. The workflow's own token makes the pull request, so `check.yml` does not run on it by itself:
  approve its workflows on the pull request, or merge past the checks `main` requires, as an administrator can.
- **`./gradlew :app:checkRelease`** says what stands in the way of releasing and changes nothing: the signing key,
  the NDK, the three changelogs (the same, and no longer than 500 characters), a `versionCode` above the last
  release's, `.release-please-manifest.json` at the version, a clean tree and no release of it yet. F-Droid takes
  a new version from the tag, so never push a `v…` tag for anything that is not a release.
- **Without the pull request**, raise `versionName`, `versionCode` and `.release-please-manifest.json`, add the
  changelogs, and commit on `main`. Then either run `./gradlew :app:githubRelease`, which tags the commit
  `v<versionName>`, builds the signed release, pushes the branch and the tag, and publishes the APKs with that
  changelog; or make the signed tag yourself (`git tag --sign v<versionName> -m "Burkan <versionName>"`) and push
  `main` and the tag, and `release.yml` checks that the tag is that version's and on `main`, runs the checks and
  the same task, which on GitHub Actions makes and pushes no tag. The release key and passwords are the secrets of
  the repository's `release` environment: `RELEASE_KEYSTORE` (the keystore file in base64),
  `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Started by hand from the Actions
  tab, the workflow builds the signed APKs of `main` and keeps them as an artifact, publishing nothing.
- **The release tasks**, `checkRelease` and `githubRelease`, are in `app/release.gradle.kts`, which the app's
  build script applies after handing it the version, whether there is a signing key, and the NDK.
- **Every push to `main` and every pull request is checked** by `.github/workflows/check.yml`: the
  formatting, the unit tests, the screenshots, a debug build and lint. When it fails, the run keeps the reports and the
  screenshot comparisons.
- **Spotless formats the Kotlin with ktlint** (`spotless` in the root build script). The rules are in `.editorconfig`, with
  the reason beside each that is off, and the IDE's own reformat agrees with them. Turn a rule off there, for everyone,
  and not with a suppression in a file.
- **Lint fails on a constant newer than `minSdk`** (`InlinedApi`), which an older phone would not understand. Check
  `Build.VERSION.SDK_INT` before using one.
- **Lint warns only about what can be wrong.** A check that cannot apply to this app is turned off in the
  `lint {}` block with the reason beside it, and a version held back in `gradle/libs.versions.toml` carries
  `# @pin`, its reason and a `#noinspection` line for the newer-version checks.
- **A release is built with the NDK named in `app/build.gradle.kts`.** The app compiles nothing with it, but the
  build strips its dependencies' native libraries with it, and F-Droid ships a release only if its own build
  comes out identical. Install that version from Android Studio's SDK Manager; `checkRelease` says when it is
  missing. When it changes, the `ndk` line in F-Droid's recipe changes with it.
- **A release is four APKs**, one for each processor (`armeabi-v7a`, `arm64-v8a`, `x86_64`) and a universal one
  with all three, published as `Burkan-<versionName>-<processor>.apk` and `Burkan-<versionName>-universal.apk`.
  Each has its own version code: the version's times ten, plus 1, 2 or 3 for its processor and 0 for the
  universal APK, which is set in `app/build.gradle.kts` beside the splits.
- Release builds are minified and resource-shrunk. Keep rules that a library needs go in
  `app/src/main/keepRules/`, as `.keep` files; resources that are only read by name at run time are kept in
  `res/raw/keep.xml`.
- **The licences list is generated at build time** by the AboutLibraries Android plugin, in offline mode, into
  `R.raw.aboutlibraries`; nothing is fetched at run time. Corrections to what a library's metadata says go in
  `app/aboutlibraries/`. Artifacts of one group under one licence are merged into one entry; the plugin is pinned
  to 15.1.0 because later versions stopped merging them. The plugin resolves the release classpaths while configuring, which Gradle reports as a
  performance note on a configuration cache miss; the cache entry is still stored and reused.
- JitPack is declared with a content filter so only `com.github.MuntashirAkon` (and its `spake2-java` group)
  resolves from it.
- **What JitPack serves is checked against `gradle/verification-metadata.xml`.** JitPack builds an artifact from
  its source when it is first asked for, and could build it again; Google's repository and Maven Central do not
  change a file once it is published, so everything else is trusted without a checksum. When libadb's version
  changes, record the new checksums with `./gradlew --write-verification-metadata sha256 :app:assembleDebug`.
- **The wrapper checks the Gradle it downloads** against `distributionSha256Sum` in
  `gradle/wrapper/gradle-wrapper.properties`. A new Gradle version needs its own checksum, from
  `https://gradle.org/release-checksums/`: pass it to the `wrapper` task as `--gradle-distribution-sha256-sum`.
- Conscrypt's Android artifact is left off the unit-test runtime classpath: its native code is Android-only, and on
  the JVM it shadows the Conscrypt Robolectric installs for itself.
