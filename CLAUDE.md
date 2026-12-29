# Calculator Plus — Agent Guidance

## Project Overview

**Calculator Plus** is a single-module Android calculator app (package `com.gigaworks.tech.calculator`) supporting both a standard numpad and a scientific pad. Current release is **v3.3.0** (versionCode 92, compileSdk 37, targetSdk 37, minSdk 24).

---

## Build System

| Tool | Version |
|---|---|
| Gradle | 9.4.1 |
| Kotlin | 2.3.21 |
| KSP | 2.3.16 |
| AGP | 9.2.1 |
| Java compatibility | VERSION_17 |

### Key Gradle Commands

```bash
./gradlew assembleDebug          # debug APK
./gradlew bundleRelease          # release AAB (for Play Store)
./gradlew test                   # run unit tests
./gradlew lint                   # lint check
./gradlew bumpVersionCode        # increment VERSION_CODE in version.properties
./gradlew printVersionName       # prints current versionName
./gradlew clean                  # clean build directory
```

### Version Management

- `versionCode` lives in `version.properties` as `VERSION_CODE` — **never edit this manually**, the `bumpVersionCode` Gradle task owns it.
- `versionName` is hardcoded in `app/build.gradle` `defaultConfig.versionName` — update this manually before a release.
- Release signing secrets (`SIGNING_KEY`, `ALIAS`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD`) are GitHub Actions secrets — do not hardcode them.

---

## Architecture

Clean layered architecture within a single `app` module:

```
ui/           → Activities, Fragments, ViewModels, custom Views
├── base/     → BaseActivity<B: ViewBinding>, BaseFragment<B: ViewBinding>
├── main/     → MainActivity, MainViewModel, helper functions
├── history/  → HistoryFragment (shown inside MainActivity), HistoryViewModel, HistoryAdapter
├── converter/ → ConverterActivity, ConverterViewModel, units and conversion helpers
├── tools/    → Tool (sheet and fields), NumberToolActivity, DateDifferenceActivity, calculations
├── constants/ → ScientificConstant (values) and the sheet that inserts one into the calculation
├── tile/     → CalculatorTileService (Quick Settings tile)
├── settings/ → SettingsActivity, SettingsViewModel, SettingsHelper
└── about/    → AboutActivity, fragments for About/Changelog/OpenSource

domain/       → Pure data classes: History, HistoryAdapterItem, License
repository/   → HistoryRepository (suspending functions, wraps Room DAO)
cache/        → Room database, HistoryDao, HistoryEntity, CacheUtil, Response<T>
di/           → Hilt modules: AppModule (AppPreference), CacheModule (Room DB)
util/         → AppPreference, constants, extension functions, enums, Logger
```

**Dependency injection:** Hilt (`@AndroidEntryPoint`, `@HiltViewModel`, `@Inject`). All ViewModels use `@HiltViewModel`.

**View binding:** Enabled project-wide. Every activity/fragment uses `getViewBinding(inflater)` via the generic `BaseActivity<B>` / `BaseFragment<B>` pattern. Never use `findViewById`.

**Navigation:** Activity-based (no single-activity nav graph), except for the history, which is a fragment above the calculator in `MainActivity` (see History). `AboutActivity` uses Jetpack Navigation internally for its three fragments.

---

## Key Files

| File | Purpose |
|---|---|
| `app/build.gradle` | App-level dependencies, build types, SDK versions |
| `build.gradle` | Root classpath, Kotlin/Hilt/Firebase plugin versions |
| `version.properties` | `VERSION_CODE` — auto-managed by CI |
| `app/src/main/res/xml/remote_config_defaults.xml` | Default values for Firebase Remote Config keys |
| `app/src/main/java/.../util/AppPreference.kt` | All SharedPreferences keys in one place |
| `app/src/main/java/.../util/Constants.kt` | Firebase Analytics event name constants |
| `app/src/main/java/.../ui/main/helper/Evaluate.kt` | Core expression evaluator using `ch.obermuhlner:big-math` |
| `app/src/main/java/.../ui/main/helper/HandleButtonClicks.kt` | Pure functions for expression string manipulation |
| `app/src/main/java/.../ui/main/helper/ExpressionCursor.kt` | Applies button clicks and deletes at the cursor position |
| `app/src/main/java/.../ui/main/helper/Memory.kt` | Decimal arithmetic and storage format of the memory keys |
| `app/src/main/java/.../ui/main/helper/FormatResult.kt` | Normal, scientific, engineering and fraction results |
| `app/src/main/java/.../ui/main/helper/PastedExpression.kt` | Turns clipboard text into an expression, or rejects it |
| `app/src/main/java/.../ui/main/HistoryPullDown.kt` | Opens and closes the history by dragging |
| `app/src/main/java/.../ui/main/HistoryTransition.kt` | Turns the display into a history row and back |
| `app/src/main/java/.../ui/main/MorphingText.kt` | Moves the display's texts into the lines of that row |
| `app/src/main/java/.../ui/main/DisplayMenu.kt` | Copy and paste menu of the display |
| `app/src/main/java/.../ui/converter/helper/MeasurementUnit.kt` | Every unit of the converter, with its category and exact factor |
| `app/src/main/java/.../ui/converter/helper/ConvertUnits.kt` | Converts between two units and formats the result |
| `app/src/main/java/.../ui/main/helper/NumberInput.kt` | A number typed with the digit pad, for the converter and the tools |
| `app/src/main/java/.../ui/tools/Tool.kt` | Every tool with its fields, and the sheet that lists them |
| `app/src/main/java/.../ui/tools/helper/ToolCalculations.kt` | Split bill, discount and loan |
| `app/src/main/java/.../ui/constants/ScientificConstant.kt` | Every scientific constant with its value, symbol and unit |
| `app/src/main/java/.../ui/history/HistorySearch.kt` | Which entries a search finds |
| `app/src/main/java/.../util/Clipboard.kt` | Clipboard access |
| `app/src/main/java/.../util/NumberStyle.kt` | Groups digits and converts between internal and displayed numbers |
| `app/src/main/java/.../ui/main/helper/NumberFormat.kt` | Number separator, rounding, formatting helpers |
| `app/src/main/java/.../util/GoogleMobileAdsConsentManager.kt` | GDPR/UMP consent flow wrapper |

---

## Calculation Engine

The evaluator lives in `ui/main/helper/Evaluate.kt`. Key facts:

- Uses `ch.obermuhlner:big-math:2.3.2` for arbitrary-precision arithmetic — never swap this for `java.lang.Math`.
- Throws `CalculationException(msg: CalculationMessage)` for four error states: `INVALID_EXPRESSION`, `DIVIDE_BY_ZERO`, `VALUE_TOO_LARGE`, `DOMAIN_ERROR`.
- There is no timeout, so an operation that can be slow needs a limit that throws `VALUE_TOO_LARGE`: `MAX_FACTORIAL` for factorials, and `power()` for extreme numbers such as `10^400000000`, whose digits `BigDecimalMath` would all write out.
- `prepareExpression(expr)` normalises the string before evaluation (converts display symbols to math operators).
- `tryBalancingBrackets(expr)` is called by `MainViewModel` when the expression is unbalanced and Smart Calculation is on.
- A minus binds looser than `^`: `−2^2` is `−4` and `(−2)^2` is `4`.
- Trig functions respect the `AngleType` (DEG/RAD) preference passed into `getResult(expression, angleType)`.

- Everything behind the views (evaluator, history, memory, saved expression) uses `,` for grouping and `.` for decimals. `NumberStyle` converts them with `toDisplayed` and `toInternal` where text is shown or read back, so never store or evaluate text straight from a view.
- `=` puts a fraction result into the expression as `(3÷8)`, see `resultToExpression`.

**Never call the evaluator on the main thread for long expressions.** `MainViewModel.calculateExpression()` runs synchronously but is called from `afterTextChanged`; keep expression prep fast.

---

## Preferences (AppPreference)

All preference keys are `const val` in `AppPreference.companion`. The SharedPreferences file name equals `BuildConfig.APPLICATION_ID`. Known keys:

| Key constant | Default | Purpose |
|---|---|---|
| `ANGLE_TYPE` | `DEG` | Trig angle unit |
| `NUMBER_SEPARATOR` | `INTERNATIONAL` | Digit grouping: none, `1,234,567`, Indian, space or apostrophe |
| `SMART_CALCULATION` | `true` | Auto-balance brackets |
| `ANSWER_PRECISION` | `6` | Decimal places in result |
| `DECIMAL_SEPARATOR` | `POINT` | Decimal point or comma on screen |
| `RESULT_FORMAT` | `NORMAL` | Normal, scientific, engineering or fraction |
| `KEEP_SCREEN_ON` | `false` | Keep the screen on while the calculator is open |
| `CLEAR_ON_START` | `false` | Start without the saved expression |
| `DEFAULT_KEYPAD` | `BASIC` | Whether the scientific pad starts expanded |
| `MEMORY` | `""` | Stored memory value |
| `EXPRESSION` | `""` | Saved expression across sessions |
| `CONVERTER_CATEGORY` | `LENGTH` | Last category of the unit converter |
| `CONVERTER_TOP_UNIT`, `CONVERTER_BOTTOM_UNIT` | `defaultUnits` | Last units of a category; the key ends with the category's name |
| `APP_THEME` | `SYSTEM_DEFAULT` | Light / Dark / System |
| `ACCENT_THEME` | `BLUE` | Accent color scheme |
| `HISTORY_AUTO_DELETE` | — | History retention policy |
| `LAUNCH_COUNT` | `0` | App launch counter |
| `LAST_LAUNCH_DAY` | `0L` | Timestamp of first launch |
| `DISABLE_ADS` | `false` | User-level ad disable flag |

---

## Firebase & Remote Config

Remote Config keys (with defaults in `res/xml/remote_config_defaults.xml`):

| Key | Type | Purpose |
|---|---|---|
| `enable_ads` | Boolean | Master switch to disable all ads remotely |
| `main_ad_id` | String | AdMob banner ad unit ID |
| `allow_disabling_ads` | Boolean | Feature flag for user-controlled ad disable (currently commented out) |

Remote Config is fetched in `MainActivity.setupRemoteConfig()` on every cold start. Defaults are applied first, then a live fetch is attempted.

**Do not hardcode ad unit IDs.** The production ID comes from Remote Config. The test ID `ca-app-pub-3940256099942544/6300978111` is in a comment in `MainActivity.enableAds()` — only uncomment it for local testing, never commit it enabled.

---

## Ads (AdMob + UMP)

Ad lifecycle is managed in `MainActivity`:

1. `enableAds()` — checks Remote Config, then calls `GoogleMobileAdsConsentManager.gatherConsent()`.
2. `initializeMobileAdsSdk(adUnitId)` — guarded by `AtomicBoolean isMobileAdsInitializeCalled` to prevent double-init.
3. Banner ad is added dynamically to `binding.adViewContainer`.

The Privacy Settings menu item is only visible when `googleMobileAdsConsentManager.isPrivacyOptionsRequired` is true (EEA users).

---

## Themes & Accent Colors

- **App theme** (Light/Dark/System): controlled by the `AppTheme` enum. `MainApplication` applies it, because shortcuts open tools without `MainActivity`, and `SettingsViewModel` when it changes.
- **Accent themes** (`AccentTheme` enum): applied before `super.onCreate()` in `BaseActivity` using `setTheme(getAccentTheme(accentTheme))`. Available accents: `BLUE`, `TEAL`, `GREEN`, `OLIVE`, `AMBER`, `ORANGE`, `RED`, `PINK`, `MAGENTA`, `PURPLE`, `GREY`, `MONO`, and `DYNAMIC` (Material You, Android 12+, the default there).
- Theme must be set **before** `super.onCreate()` — changing the order will break theme application.
- All themes and styles live in `res/values/themes.xml` only. Light and dark differ through `res/values/colors.xml` and `res/values-night/colors.xml`, so there is no night copy of the theme to keep in sync.
- An accent overrides six roles: `colorPrimary`, `colorPrimaryContainer`, `colorSecondaryContainer` and their `colorOn*` pairs. A new accent needs those six colors in both `colors.xml` files, a style in `themes.xml` and an `AccentTheme` entry. The picker (`ui/settings/AccentSheet.kt`) is a bottom sheet built from the enum, in enum order. `AccentPalette` reads the colors for its swatches and live preview from each accent's theme, so it needs no change.
- **Use M3 roles (`?attr/colorPrimaryContainer`, …), never a raw `@color`**, or Dynamic Colors will not reach the view.

### Font

- Google Sans Flex (rounded), bundled in `res/font/` as `google_sans_flex` (regular and bold) and `google_sans_flex_medium`. `docs/fonts/build_fonts.py` builds the files: they hold only the characters the app shows, and `π` and `∛` are drawn by the script.
- A text style must set **both** `fontFamily` and `android:fontFamily`. The Material parents set `fontFamily`, which wins, so setting only the other keeps the system font.
- Keys, the expression, the result and history entries use medium. Titles and body text use regular.

### Keypad

- Keys use the `Widget.CalculatorPlus.Key.*` styles (`Digit`, `Function`, `Operator`, `Equal`, `Scientific`, `Memory`). Text sizes and gaps are dimens (`key_*`), overridden per screen size — do not set them in layouts.
- The gap between keys is a `MaterialButton` inset, not a margin, so touch targets stay contiguous.
- In portrait below sw480dp, `KeypadLayout` (`ui/view/`) hides the scientific pad above the numpad. The toggle in the display's corner, or a downward drag on the keys, expands it until both pads form one 4-column grid (`ui/main/ScientificKeypad.kt` does the wiring). Windows shorter than 640dp use a single scrolling row instead (`layout/scientific_pad.xml`). Every other configuration always shows both pads.
- `KeypadLayout` always has its expanded size, and at rest leaves a gap at the top (`restingInset`) where the display shows. While it expands, only the numpad is measured again; the scientific pad just moves. Do not call `requestLayout()` on the keypad for every frame, and do not bring `ConstraintLayout` back into `num_pad.xml`: both make the drag stutter.
- `layout-h640dp/scientific_pad.xml` has an `inverse` key in place of `asin`/`acos`/`atan`, so those bindings are nullable. Keys type their own label, so `inverse` only swaps the labels.
- The pressed shape comes from `res/xml/key_shape.xml`; setting `cornerRadius` on a key would override it.
- `NumPadBinding.applyAccentColors()` (`ui/main/KeypadColors.kt`) re-applies accent colors at runtime. Keep it in step with the key styles.

### History

- `HistoryPullDown` owns the gesture and the state, `HistoryTransition` how it looks. Swiping down on the display opens it; swiping up closes it wherever the list cannot scroll further down.
- The display turns into the last row of the history: the unfinished calculation (the "Current" row) or, right after `=`, the newest entry. Tapping an entry grows that card into the display. While the row is hidden, `MorphingText` draws the display's texts on their way to it: a long text is one scrolled line in the display and wrapped in the row, so it is drawn from both layouts instead of moving the views. With an empty display, or a list scrolled away from its end, the calculator slides out as it is.
- `HistoryTransition` positions views from their layout on every frame, so it must not depend on other animations of them. `MainActivity` ends its own before the history opens.
- A single line that is aligned to its end is scrolled by about a million pixels (`scrollX`), and `offsetDescendantRectToMyCoords` subtracts that. Use `boundsOf`, which does not.
- The newest entry is at the bottom (`reverseLayout`), so a swipe up right after opening closes the history. The adapter's position 0 is therefore the bottom row, which is the current calculation if there is one.
- The fragment lives as long as `MainActivity`. Anything that should only run while the history is on screen, such as ads, belongs in `onOpened()` / `onClosed()`, not in the fragment lifecycle.
- `HistoryViewModel.query` is null while the search is closed. A search hides the "Current" row, the ads and the trash button, and ends when the history closes.
- `searchHistory` compares both sides without grouping and reads the query in the user's `NumberStyle`. Symbols that a keyboard lacks have typed forms (`*`, `/`, `sqrt`, `pi`) in `TYPED_SYMBOLS`.

### Tools

- The calculator's toolbar opens a sheet with every `Tool` (`showToolSheet`). A tool that calculates from a few numbers only needs an entry in `Tool` with its `ToolField`s and a branch in `calculateTool`; `NumberToolActivity` shows it. The first `ToolResult` is the large one, and there is room for two more.
- Kotlin's `/` on `BigDecimal` rounds to the scale of the number before it, so divide with a `MathContext` instead. Amounts are only rounded by `formatAmount`.
- `java.time` needs Android 8, so `getDateDifference` uses `Calendar`. Its test compares it with `java.time.Period`.

### Scientific constants

- `Tool.CONSTANTS` has no screen (`getIntent` is null). `MainActivity` shows `showConstantSheet`, and a tap inserts the value at the cursor like recalling the memory does.
- The value goes into the expression as a number and not as its symbol, because the evaluator reads letters such as `c` and `g` as parts of function names, and `e` as Euler's number.
- Values are CODATA 2022 in SI units. Copy new ones from the NIST table, never from memory, and add a law that connects them to the others in `ScientificConstantTest`.
- The font has no Greek letters besides `π`, so `ε`, `α`, `σ` and `Ω` come from the system font.

### Shortcuts and tile

- `res/xml/shortcuts.xml` holds the shortcuts of the app icon. Launchers show four, so the most useful tools are listed and Date Difference is not. `ShortcutsTest` checks the class and tool names in it, which nothing else would notice.
- A shortcut starts in a new task with only the tool created, and `MainActivity` below it for back. Nothing that a tool needs may be set up in `MainActivity`.
- The icons of these tools are also the shortcut icons. Launchers draw them without the app's theme, so they are white instead of `?attr/textPrimary`, and need a tint inside the app.
- `CalculatorTileService` starts `MainActivity` with the same intent as the app icon. Another action or category would open a second calculator in the task.

### Unit converter

- `ConverterActivity` opens from the tools and types with the same digit pad as them (`digit_pad.xml`, `DigitPad.kt`). `ActivityConverterBinding.applyAccentColors()` colors its keys.
- The two cards (`converter_card.xml`) can both be typed into. `Conversion.edited` is the `Side` that is typed, and the other card shows the result. The edited card is the selected view, and the `converter_card_*` color selectors give it the accent.
- Tapping the other card makes its result the input. The result is rounded on screen, so `NumberInput` also keeps the exact value until a digit is typed or deleted. Otherwise the first number would change.
- The category and unit pickers are bottom sheets, see `ui/view/OptionSheet.kt`.
- A new unit needs an entry in `MeasurementUnit` and a string; the picker lists the units in enum order. Factors are the exact definition of the unit, so never enter a rounded one. A unit without a finite factor means that the category needs another base, see the comment on `MeasurementUnit`.
- The names of `UnitCategory` and `MeasurementUnit` are saved in the preferences, so they can't be renamed.
- Results follow the Answer Precision and Result Format settings, with two exceptions: below 1 the precision counts significant digits, and Fraction shows decimals.

---

## Testing

Unit tests are in `app/src/test/java/com/gigaworks/tech/calculator/ui/main/helper/`:

| File | Coverage |
|---|---|
| `CalculationUnitTest.kt` | Number formatting, bracket balancing, number separator logic |
| `EvaluateUnitTest.kt` | Expression evaluation correctness |
| `ExtensionUnitTest.kt` | String extension helpers |
| `HandleButtonClickTest.kt` | Button click expression building |
| `ExpressionCursorTest.kt` | Inserting and deleting at the cursor position |
| `CursorEvaluationTest.kt` | Results of expressions edited at the cursor, including seeded random edits |
| `MemoryTest.kt` | Memory store, add and subtract |
| `FormatResultTest.kt` | Result formats and reusing a result |
| `PastedExpressionTest.kt` | Accepted and rejected clipboard text |
| `NumberInputTest.kt` | Typing a number in the converter and the tools |

`ui/history/HistoryRowsTest.kt` covers grouping the history by day, `HistorySearchTest.kt` searching it, and `ui/main/HistoryPullDownTest.kt` when a swipe opens or closes it.

`ui/converter/helper/ConvertUnitsTest.kt` covers the units, conversions and result formatting of the converter.

`ui/tools/helper/ToolCalculationsTest.kt` and `DateDifferenceTest.kt` cover the tools, and `ui/tools/ShortcutsTest.kt` the shortcuts of the app icon.

`ui/constants/ScientificConstantTest.kt` checks the constants against physical laws and inserts each one into a calculation.

`util/NumberStyleTest.kt` covers how numbers look with every pair of separators, and reading them back.

`util/AccentThemeTest.kt` checks that every accent resolves to its style and has readable colors in light and dark.

Framework: **JUnit 4**. No instrumentation or UI tests exist yet.

**Run tests before any PR:** `./gradlew test`. All tests must pass.

**When adding new calculation features**, add corresponding test cases to `EvaluateUnitTest.kt` and `CalculationUnitTest.kt`.

---

## CI/CD Workflows

| Workflow | Trigger | What it does |
|---|---|---|
| `build-release.yml` | Manual (`workflow_dispatch`) | Builds AAB → signs → uploads to Play Store beta → bumps VERSION_CODE → creates GitHub Release (debug APK) → posts to Slack |
| `build-prerelease.yml` | Push to `beta` branch | Builds debug APK → creates pre-release tag `v{VERSION}-rc{run_number}` → posts to Slack |
| `copilot-setup-steps.yml` | Copilot setup | Sets up JDK for GitHub Copilot workspace |

**Release track:** The CI deploys to the **beta** track on Play Store. Promoting to production is a manual step in the Play Console.

**What's new files:** Located at `docs/whatsnew/whatsnew-en-GB` (and other locales). This file is used as the release body for both GitHub Releases and Play Store release notes. Update it before triggering a release.

---

## Code Conventions

- **Language:** Kotlin only. No Java source files.
- **Null safety:** Avoid `!!` — use safe calls, `let`, or `Elvis`. `AppPreference.getStringPreference` uses `!!` on SharedPreferences which is safe since defaults are always provided.
- **Logging:** Use `logD(tag, message)` and `logE(tag, message)` from `util/Logger.kt`. These are no-ops in release builds. Do not use `Log.d`/`Log.e` directly.
- **Analytics:** Use `logEvent(CONSTANT_NAME)` or `logEvent(CONSTANT_NAME) { param(...) }` from `BaseActivity`. All event name constants live in `util/Constants.kt`.
- **Comments:** Only for non-obvious WHY (constraints, workarounds). No block comments describing what the code does.
- **No mock databases in tests** — prefer in-memory Room for integration tests if added.

---

## Known Issues / Things to Watch

1. **R8 minification + resource shrinking are enabled** in release builds (`minifyEnabled true`, `shrinkResources true`). Keep rules for BigMath, custom views, and enums are in `app/proguard-rules.pro`. If adding a new library that uses reflection, add a corresponding keep rule there.
2. **Commented-out ad-disable feature** in `MainActivity.enableAds()` lines 154–163 — the `allow_disabling_ads` Remote Config key and `DISABLE_ADS` pref key are wired up but the UI toggle is not yet surfaced. Do not remove without also removing `AppPreference.DISABLE_ADS` and `MainViewModel.getDisableAds()`.
3. **`MainActivity` is over 900 lines** — ad management, animation, and click handling are all in one class. New features should not add more responsibilities here; extract into helpers or managers instead.
4. **No Lint baseline** — `./gradlew lint` will report all issues. Do not suppress lint warnings globally; fix them or add targeted `@SuppressLint` annotations.

---

## Adding a New Feature Checklist

- [ ] Domain model (if new data) → `domain/`
- [ ] Room entity + DAO migration (if DB change) → `cache/`, bump `DATABASE_VERSION` in `Database.kt`
- [ ] Repository method → `repository/`
- [ ] ViewModel logic → appropriate ViewModel in `ui/<screen>/viewmodel/`
- [ ] UI wiring in Activity/Fragment using View Binding
- [ ] Preference key added to `AppPreference` companion if a setting is involved
- [ ] Analytics event constant added to `util/Constants.kt`, `logEvent()` called at the right moment
- [ ] Unit tests added or updated
- [ ] `docs/whatsnew/whatsnew-en-GB` updated if user-facing

---

## Release Checklist

1. Update `versionName` in `app/build.gradle` (e.g., `2.6.0` → `2.7.0`)
2. Update `docs/whatsnew/whatsnew-en-GB` and locale variants
3. Run `./gradlew test` — all tests must pass
4. Run `./gradlew lint` — resolve any new errors
5. Commit and push to `main`
6. Trigger `App Release` workflow manually from GitHub Actions
7. Verify the beta track upload in Play Console
8. Promote from beta to production in Play Console after soak period
