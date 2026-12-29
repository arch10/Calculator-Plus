# Changelog

## Unreleased

### New Features
- **Unit converter**: converts length, weight, temperature, area, volume, speed and data (`ConverterActivity`). It works offline and uses exact factors with `BigDecimal` (`MeasurementUnit.kt`, `ConvertUnits.kt`). It remembers the last category and the units of each one, and follows the digit grouping, decimal separator, answer precision and result format settings. Both units have a card, and typing into either one updates the other. Long-press a value to copy it
- **Tools**: a button in the calculator's toolbar opens a sheet with the unit converter and four new tools (`Tool.kt`)
  - **Split Bill**: what each person pays, with a tip
  - **Discount**: the final price and what is saved
  - **Loan (EMI)**: the monthly payment, total interest and total payment, for a term in years or months
  - **Date Difference**: the days between two dates, also in years, months and weeks
- **History search**: finds calculations and results, whether or not the digits are grouped (`HistorySearch.kt`). `*`, `/`, `sqrt` and `pi` find `×`, `÷`, `√` and `π`
- **Scientific constants**: 29 constants in the Tools sheet, from the speed of light to the parsec (`ScientificConstant.kt`). A tap inserts the value at the cursor
- **App shortcuts**: long-pressing the app icon opens the unit converter, Split Bill, Discount or Loan directly (`shortcuts.xml`, Android 7.1+)
- **Quick Settings tile**: opens the calculator from the notification shade (`CalculatorTileService`)
- The Light/Dark setting is applied when the app starts instead of in `MainActivity`, so it also reaches a tool that a shortcut opens
- New analytics events: `click_tools`, `open_tool`, `search_history`, `open_shortcut`, `click_tile` and `insert_constant`

### Android 17 (API 37) Support
- **targetSdk 36 → 37**: no code changes were needed. The app doesn't lock its orientation or size, which Android 17 no longer allows on large screens, and neither the app nor its libraries use the reflection on `MessageQueue` that Android 17 breaks

### Dependencies
- `androidx.core:core-ktx` 1.19.1 → 1.20.0
- `androidx.activity:activity-ktx` 1.13.0 → 1.13.1
- `play-services-ads` 25.5.0 → 25.6.0
- `google-services` plugin 4.5.0 → 4.6.0
- `firebase-crashlytics-gradle` 3.0.7 → 3.0.8
- KSP 2.3.8 → 2.3.16

---

## v4.1.0

### New Features
- **Space and apostrophe digit grouping**: numbers can be shown as `1 234 567.89` or `1’234’567.89`, with a decimal point or comma (`NumberSeparator.SPACE`, `NumberSeparator.APOSTROPHE`). The space is a no-break space, so a long number does not wrap at it. Grouping and the conversion between displayed and internal numbers moved into `NumberStyle`, which replaces `applyDecimalSeparator`

### Bug Fixes
- **Freeze on large factorials and powers**: `12!!` and `2^8!!` could freeze the app, because factorials had no upper limit and `BigDecimalMath.pow` writes out every digit of extreme numbers. Factorials above `100000!` now report "Value too large" (`MAX_FACTORIAL`), and `power()` in `NumberFormat.kt` works out extreme powers without `BigDecimalMath.pow`
- **Freeze on pasted text**: Android's regex engine tried every way to split a long number before it rejected text such as `1111111111111111&`. `SUPPORTED_EXPRESSION` in `PastedExpression.kt` now uses a possessive quantifier
- **Keys stayed square after a hold and swipe**: a key that was held until it looked pressed kept that shape when the press turned into a drag of the scientific pad, because a background with a fixed shape never hears of the release. `KeypadLayout` now releases the key before it swaps the shape
- **Copy was missing for long results with a decimal comma**: `DisplayMenu` checked the text on screen instead of the internal number, so a result with two or more separators, such as `1.234.567`, was not recognized as a number
- **Crash in Google's ads SDK**: `HsdpShimActivity`, which shows the Play Store page of an advertised app, threw `targetPackageName is null` when it started without its intent extras. `hsdp` 2.2.0, a dependency of `play-services-ads` 25.6.0, closes the activity instead

### UI
- **Redrawn app icon**: new launcher, round and Play Store icons, with a matching splash screen animation and About icon. The adaptive icon's layers are vector drawables instead of PNGs
- **Digit Grouping setting**: "Number Separator" is renamed, and its options show an example instead of "International" and "Indian". The examples follow the decimal separator, and those of the Decimal Separator setting follow the grouping
- The setting's title was mistranslated in German, French, Spanish and Portuguese, and its options were always in English. Both are fixed

### Dependencies
- `play-services-ads` 25.5.0 → 25.6.0

---

## v4.0.0

### New Features
- **Movable cursor**: tapping the expression places a cursor, and the number pad, scientific pad, memory recall and delete all act there (`ExpressionCursor.kt`). It keeps its place when thousands separators are re-applied, and treats function names such as `sin(` as one unit. The soft keyboard stays hidden
- **Implicit multiplication**: `5π`, `2(3)` and `5√4` are now evaluated as products, since edits in the middle of an expression can produce them (`addImplicitMultiplication` in `Evaluate.kt`)
- **Expandable scientific keypad**: the scientific keys open above the number pad and form one 4-column grid with it (`KeypadLayout`, `ScientificKeypad.kt`), replacing the side drawer (`CalculatorPadViewPager`) that covered the digits. A toggle in the display or a drag on the keys opens and closes it, and an inverse key switches `sin`, `cos` and `tan`. Windows shorter than 640dp get one scrolling row; landscape and tablets keep showing both pads
- **History by swiping**: swiping down on the display opens the history and swiping up closes it, both following the finger (`HistoryPullDown`, `SwipeDetector`). `HistoryActivity` is now `HistoryFragment` in the calculator's window. The newest entry is at the bottom, next to the calculator
- **The display becomes a history entry**: while the history opens, the display turns into its last row, and tapping an entry grows its card into the display (`HistoryTransition`). A calculation that is not saved yet gets its own "Current" row. Long expressions wrap line by line on their way (`MorphingText`)
- **Copy and paste**: long-press the expression or result to copy, and the expression to paste (`DisplayMenu.kt`, `Clipboard.kt`). `PastedExpression.kt` turns clipboard text into an expression or rejects it
- **Result formats**: normal, scientific, engineering or fraction (`FormatResult.kt`, `AppPreference.RESULT_FORMAT`)
- **Decimal comma**: the decimal separator can be a point or a comma (`applyDecimalSeparator`, `AppPreference.DECIMAL_SEPARATOR`)
- **More settings**: keep the screen on (`KEEP_SCREEN_ON`), start with a clear screen (`CLEAR_ON_START`) and choose the default keypad (`DEFAULT_KEYPAD`)
- **Six more accent colors**: Teal, Olive, Amber, Orange, Magenta and Mono. A bottom sheet with a live preview replaces the color dialog, and nothing is saved until Apply (`AccentSheet.kt`, `AccentPalette.kt`)
- New analytics events: `copy_calculation`, `paste_expression`, `swipe_history`, `swipe_history_close`, `change_decimal_separator`, `change_result_format`, `change_keep_screen_on`, `change_clear_on_start` and `change_default_keypad`. The history's `screen_view` now reports `HistoryFragment` instead of `HistoryActivity`

### Bug Fixes
- **Minus signs with powers, brackets and functions**: a minus was attached to the number after it before powers were solved, so `5−2^2` gave 9 instead of 1. It now applies to the whole power (`solveNegation` in `NumberFormat.kt`)
- **Leading negative percentages**: `−10%` was read as a percentage of the zero added in front of it. It now gives `−0.1`
- **Very small results could not be reused**: the minus in `3.0E-7` was read as an operator. It now belongs to the number
- **Large results in locales with a decimal comma**: `2^100` was shown as `1,2676506E30`, which the app could not read back, so `=` and the memory keys rejected it. `formatNumber` no longer uses the device locale
- **Invalid roots, logarithms and powers**: the square root of a negative number, `log(0)`, `ln(0)` and fractional powers of negative numbers now report a domain error, and `0^−1` a division by zero
- **Memory keys**: M+ and M- used `Double` and did nothing while the memory was empty. They now use decimal arithmetic and start from zero (`Memory.kt`)

### UI
- **Material 3 tonal redesign**: rounded keys that square off while pressed, `=` as the one filled key, and a rounded display card. Settings, About, History and the licenses share one grouped list style
- History moved from the overflow menu to the toolbar. It has a new empty state and asks before clearing everything
- Every accent has a full set of tonal roles for light and dark; dark accents were dark blue on near-black and hard to read. One `themes.xml` replaces six overlapping copies
- **Google Sans Flex**: the rounded font is bundled in `res/font/` instead of being requested from Play Services. Text styles set only `android:fontFamily`, which the `fontFamily` of the Material parents overrode, so labels were drawn in the system font
- **Smoother scientific keypad**: every frame of the drag measured the whole window again. `KeypadLayout` now keeps its expanded size, so a frame only resizes the number pad and moves the scientific pad

### Dependencies
- Added `androidx.dynamicanimation:dynamicanimation` 1.1.0

---

## v3.3.0

### Build & Toolchain
- **minSdk raised 23 → 24 (Android 7.0)**: `androidx.navigation` 2.10.2 and `play-services-ads` 25.5.0 both declare `minSdkVersion 24`, so manifest merging failed at 23. Android 6.0 devices no longer receive updates
- **compileSdk 36 → 37**: `androidx.core` 1.19.1 requires dependants to compile against API 37. `targetSdk` stays at 36, so runtime behaviour is unchanged
- **Kotlin compiler pinned to 2.3.21**: Firebase BOM 35.3.0 ships Kotlin 2.4 metadata, which the KGP bundled with AGP 9.2.1 (2.2.0) cannot read, so every `logEvent { param(...) }` call and the `firebase.analytics` imports in `BaseActivity`, `BaseFragment` and the screens using them failed to compile. AGP 9's built-in Kotlin takes its version from the buildscript classpath, not the `kotlin { version }` block, so `org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.21` is now declared there in `build.gradle`
- Hilt 2.59.2 → 2.61

### Dependencies
- `androidx.core:core-ktx` 1.18.0 → 1.19.1
- `androidx.appcompat:appcompat` 1.7.1 → 1.8.0
- `com.google.android.material:material` 1.13.0 → 1.14.0
- `androidx.constraintlayout:constraintlayout` 2.2.1 → 2.2.2
- `androidx.core:core-splashscreen` 1.0.1 → 1.2.0
- `androidx.navigation` 2.9.2 → 2.10.2
- `androidx.activity:activity-ktx` 1.10.1 → 1.13.0
- `androidx.lifecycle` 2.10.0 → 2.11.1
- `androidx.browser:browser` 1.8.0 → 1.10.0
- `firebase-bom` 34.13.0 → 35.3.0
- `androidx.room` 2.7.2 → 2.8.5
- `play-services-ads` 24.8.0 → 25.5.0
- `user-messaging-platform` 3.2.0 → 4.0.0
- TapMind adapter moved from `io.github.tapmind-tech:customadapter-admob:3.0.2` to `com.tapmind:tapmindsdk-adapter-admob:1.4.0.1.0`. The new artifact still ships `com.tapmind.mediation.TapMindAdmobAdapter`, the class name mapped in the AdMob console, so the waterfall mapping is unchanged; the comment in `proguard-rules.pro` was updated to match

---

## v3.2.0

### New Features
- **Ad placement priority system**: new `util/AdPlacement.kt` resolves the single ad a screen may show before any request goes out — `AdPlacement.Inline`, `AdPlacement.BottomBanner` or `AdPlacement.None(reason)`. `resolveAdPlacement(inlineKey, bannerKey)` reads Remote Config only, so a screen that picks the inline ad never falls back to the banner on a no-fill and the experiment reads cleanly. An inline unit id left empty falls through to the banner
- **Inline 300x250 placements on History and Settings**: `HistoryActivity` and `SettingsActivity` route through `resolveAdPlacement` into `showInlineAd` or `showBottomBannerAd`. The inline ad is gated on `enable_inline_ads` on top of the master `enable_ads` switch. `createInlineAdView` surfaces the `AdView` only from `onAdLoaded`, since a `MEDIUM_RECTANGLE` reserves its full height even when the request does not fill
- **Inline ad row in the history list**: `HistoryAdapter` now serves two view types and takes an optional `AdView`. The row sits at `HISTORY_INLINE_AD_POSITION` (3), clamped to the list size so shorter lists render it last, and is inserted via `showInlineAd` once the request fills. `HistoryActivity.attachInlineAd` routes the loaded ad to the list row or to the empty-state `noHistoryAdContainer`, and re-routes when the list flips between empty and non-empty
- **Standalone 300x250 on the About screen**: `AboutFragment` loads its own `about_ad_id` placement into `inlineAdViewContainer`, gated on `enable_ads` alone and independent of the `enable_inline_ads` experiment. `BaseFragment` gained a `logEvent(eventName, block)` overload so fragments can log parameterised analytics events
- New analytics event constant `INLINE_ADS_ENABLED` (`inline_ads_enabled`) in `util/Constants.kt`

### Bug Fixes
- **Play Store rejected the v3.1.2 upload**: `upload-google-play` failed with `notes in language en-GB with length 685, which is too long (max: 500)` at the end of the release workflow, after the AAB had already built. Play counts UTF-16 code units including the trailing newline, so most emoji cost 2 each and both `wc -c` and `wc -m` under-report. `docs/whatsnew/whatsnew-en-GB` was trimmed to 434 units with every user-facing theme kept
- **Stale rows in the history list**: `HistoryViewHolder.bind` only ever hid the date and border views, never restored them, so a recycled holder could keep a hidden date or border. Both are now set from the item on every bind
- `HistoryAdapter` context menu switched from the deprecated `adapterPosition` to `bindingAdapterPosition`
- `AdView` instances are destroyed in `onDestroy` / `onDestroyView` on all three screens

### CI & Tooling
- New `build-pr.yml` workflow: runs `./gradlew test`, `./gradlew lint` and `./gradlew assembleDebug` on every pull request, uploading the debug APK and the test and lint reports as artifacts for 14 days. Lint has no baseline yet so it reports rather than blocks, via `continue-on-error`. Concurrency is grouped per ref with `cancel-in-progress`
- `build-prerelease.yml` can now be triggered manually with `workflow_dispatch` in addition to pushes to `beta`
- The release skill now requires the user to approve the CHANGELOG and what's new texts before anything is committed, then asks permission before pushing. It also documents the 500-unit Play limit, the UTF-16 counting rule with a command to verify it, and that the what's new file must cover every version since the one on the production track

---

## v3.1.2

### Bug Fixes
- **Accent colours lost in the clear animation**: the `clearView` reveal read `colorPrimaryContainer` directly in `MainActivity` and all six `activity_main.xml` variants, bypassing the tinted `@color/primary*Clear` values each static accent theme defines, so every accent animated in the same container colour. The layouts and `MainActivity.setAccentColor` now resolve `?attr/clearColor`, and `MaterialDynamicTheme` declares its own `clearColor` pointing at `colorPrimaryContainer` in both `values/themes.xml` and `values-night/themes.xml` so Dynamic Colors still resolves through the overlay

### Build & Toolchain
- Added the `com.google.android.gms.ads.flag.OPTIMIZE_AD_LOADING` manifest flag, letting the Mobile Ads SDK move part of its initialisation off the critical path — the banner loads during `MainActivity` startup

### CI & Tooling
- **Fastlane `bump` lane overwrote `versionName`**: the lane ran `bump_patch(read_version_name)` and wrote the result back to `app/build.gradle`. Because `auto-bump.yml` fires on every push to `main`, a release commit setting a new `versionName` was immediately overwritten with a patch bump of the old one, making any minor or major release impossible to ship — this is how 3.1.0 became 3.1.1. The lane now bumps `VERSION_CODE` only and commits `version.properties` alone; `versionName` stays human-owned. Removed the dead `write_version_name` and `bump_patch` helpers

---

## v3.1.1

### New Features
- **TapMind waterfall mediation**: integrated the TapMind custom event adapter as waterfall backfill beneath AdMob bidding on all three banner placements (main, history, settings). Three eCPM tiers are mapped in the AdMob console against `com.tapmind.mediation.TapMindAdmobAdapter`
- **Ad source logging**: new `ResponseInfo.logAdSource()` extension in `ExtensionFunctions.kt` logs the winning ad source plus the full waterfall attempt list (adapter class, latency, per-rung error) from `onAdLoaded` and `onAdFailedToLoad`. Debug builds only — `printLogD` is a no-op in release
- **Height-gated banner**: the banner is now gated on a `show_banner_ad` bool, `false` in `values/` and `true` in `values-h400dp/`. A 50dp banner needs roughly 387dp of height to coexist with the system chrome, expression and five numpad rows, so short configurations (landscape phones, small split-screen windows) drop it instead of clipping the pads. Only `MainActivity` is gated; History and Settings scroll

### Bug Fixes
- **Release crash on launch**: R8 could rename or inline Hilt-generated superclasses, breaking the `GeneratedComponentManagerHolder` instanceof check inside `ActivityComponentManager.createComponent`. Added a keep rule for `@HiltAndroidApp`-annotated classes (issue #72)
- **Live result hidden on tall, narrow screens**: every layout showing the result view was gated behind an `sw` qualifier, so a device whose smallestWidth falls under 360dp dropped to base `layout/` and got compact mode regardless of available height. A OnePlus 11R (1240x2772 @ 560dpi) resolves to sw354dp/h792dp — it misses the floor by 6dp. Added an unqualified `layout-h500dp/result_pad.xml` so the height qualifier can apply on its own
- **Landscape rendered the portrait layout**: `-land` variants existed only for sw360dp, sw400dp and sw480dp, so devices below the sw360dp floor fell through to the portrait base layout with the numpad crushed into unreadable slivers. Added `layout-land/`
- **Numpad clipped in landscape**: `Widget.CalculatorPlus.NumPad.*` inherits AppCompat's 48dp/88dp `minHeight`/`minWidth` via `Widget.Material3.Button`, but landscape allocates roughly 32dp per row, so buttons overflowed their rows and glyphs were sliced. Cleared both minimums and set `includeFontPadding=false` on `NumPad.Primary`, `NumPad.Operator` and `NumPad.Secondary`

### UI
- Qualified layouts realigned with the v3.0.0 Material You migration, which had only updated the base `layout/` files — most phones (sw>=360dp) were still getting the pre-3.0 design. Deleted `layout-sw360dp/num_pad.xml` and `layout-sw400dp/num_pad.xml` (byte-identical to base apart from 5 stale divider Views and the pre-M3 operator styling) and `layout-sw360dp/activity_main.xml` and `layout-sw400dp/activity_main.xml` (a single stale `clearView` background)
- Ported M3 tokens into the variants carrying real differences: `operatorBtnColor` to `colorPrimary`, `clearColor` to `colorPrimaryContainer`, and the missing `colorSurface` root background on `scientific_pad`
- `values-land/themes.xml` drops the numpad type scale to `TitleLarge`, restored to the full portrait scale for tablets in `values-sw480dp-land/themes.xml`
- The result view is hidden in the landscape result pads and the expression takes the whole area; pressing equals writes the result into the expression via the existing compact path

### Dependencies
- `com.google.android.material:material` 1.12.0 → 1.13.0
- `com.google.gms:google-services` 4.4.4 → 4.5.0
- Added `io.github.tapmind-tech:customadapter-admob:3.0.2` and the JitPack repository
- `play-services-ads` is declared as 24.8.0 but now resolves to 25.0.0, pulled up transitively by the TapMind SDK

---

## v3.0.0

### New Features
- **Haptic feedback**: optional vibration on every button tap; toggled in Settings (`AppPreference.HAPTIC_FEEDBACK`, `HapticFeedback.kt`)
- **Compact mode**: result display area compresses automatically on small or landscape screens; layout breakpoints defined in `result_pad.xml` for sw360dp, sw400dp, sw480dp

### Material You Design Overhaul
- Migrated all `TextAppearance` styles from `TextAppearance.MaterialComponents.*` to `TextAppearance.Material3.*` parents
- Re-pointed all custom theme attrs (`operatorBtnColor`, `numPadPrimary`, `textPrimary`, etc.) to M3 semantic tokens so Dynamic Colors works automatically
- Added `MaterialDynamicTheme` style — activates `DynamicColors.applyToActivityIfAvailable()` on Android 12+ to colour the UI from the device wallpaper
- Added `DYNAMIC` to `AccentTheme` enum; Dynamic swatch appears in the colour picker only on API 31+ devices
- Centralised accent theme application in `BaseActivity` — `HistoryActivity` and `AboutActivity` now correctly inherit the selected accent theme
- Replaced Open Sans with Google Sans across all `TextAppearance` styles

### Bug Fixes
- **DynamicColors broken on API 27+ devices**: `values-v27/themes.xml` and `values-night-v27/themes.xml` were not updated during the Material You migration — custom attrs (`textPrimary`, `textSecondary`, `border`, `operatorBtnColor`, etc.) were pointing to static colour resources instead of M3 semantic tokens, so Dynamic Colors had no effect on the vast majority of active devices

### Splash Screen
- Replaced static mipmap launcher icon with `ic_splash_animated.xml` — an `AnimatedVectorDrawable` containing the four calculator symbols (+, −, ×, =); on API 31+ they cascade-pulse with a 150 ms stagger; the first frame is fully rendered so the compat layer displays correctly on Android 7+
- Icon uses `@color/splashIcon` (dark in light mode, white in dark mode) against `@color/background` — no forced brand colour that clashes with accent themes

### Numpad & Buttons
- `button_corner_radius` raised `0dp` → `16dp` — all buttons now have M3 medium-shape rounded corners
- Added `3dp` margins to each button and `4dp` outer padding to numpad container — creates visible gaps between buttons
- Operator buttons (÷, ×, +, −) switched to `NumPad.Secondary` style — accent-colour fill with white text, clearly distinct from number keys
- Removed flat border dividers between number and operator columns

### Settings Screen
- Each settings section (General, User Interface, App) wrapped in a `MaterialCardView` with `12dp` corner radius and `colorSurfaceContainerHigh` background
- Internal row dividers use `?attr/colorOutlineVariant`
- Added Haptic Feedback toggle row with vibrate icon

### About Screen
- Items (Join Beta, Open Source, Privacy Policy, Terms of Use) regrouped into a single `MaterialCardView` matching the settings page pattern — 72dp rows with two-line title/subtitle layout (`Body1`/`Body2`) and `colorOutlineVariant` dividers between items
- All `MaterialCardView` corner radii bumped from `0dp` to `12dp`

## v2.7.0

### Build & Toolchain
- Upgraded Gradle wrapper 8.13 → 9.4.1 (required by AGP 9.2)
- Upgraded AGP 8.11.1 → 9.2.0 → 9.2.1
- Upgraded Kotlin 2.1.20 → 2.3.21 (now managed via `android.kotlin.version`, KGP classpath removed)
- Upgraded KSP to independent versioning: 2.3.8
- Upgraded Hilt 2.57 → 2.59.2 (required for AGP 9 — drops `BaseExtension` dependency)
- Upgraded Firebase perf-plugin 2.0.0 → 2.0.2 (fixes AGP 9 Transform API removal)
- Migrated from `kotlinOptions { jvmTarget }` to `kotlin { jvmToolchain(17) }`
- Bumped `compileSdk` 35 → 36

### Android 16 (API 36) Support
- Bumped `targetSdkVersion` 35 → 36
- Added `android:enableOnBackInvokedCallback="true"` to `AndroidManifest.xml` to enable predictive back gesture animations (all activities already use `OnBackPressedCallback`)

### R8 Minification & Resource Shrinking
- Enabled `minifyEnabled true` and `shrinkResources true` in the release build type
- Added ProGuard keep rules for: BigMath, custom XML-inflated views, enums, Firebase Crashlytics stack traces, TapTargetView, Play Review API
- Enabled source file and line number attributes so Crashlytics stack traces remain readable after obfuscation
- Release APK size reduced ~68%: 14.85 MB → 4.72 MB (~10 MB saved)

### Bug Fixes
- **Theme crash on Android 16**: Migrated all `BaseTheme` variants from `Theme.MaterialComponents` (M2) to `Theme.Material3.DayNight.NoActionBar` — `MaterialToolbar` in `material:1.12.0` requires `colorSurfaceContainer` which M2 does not define, causing an `InflateException` on API 36
- **Release build crash (Firebase Perf)**: Disabled Firebase Perf bytecode instrumentation (`instrumentationEnabled = false`) — the AGP 9.x transform was corrupting the themed `Context` passed into `MaterialToolbar`'s constructor; runtime data collection (network, custom traces, app start) is unaffected
- **ProGuard stripping**: Added keep rules for `MainActivity.changeAngleType` (referenced by name in `main_menu.xml`) and About fragments (instantiated via `Navigation`'s `Class.forName`)

### UI
- Added padding and `maxLines` constraint to NumPad button styles (`res/values/themes.xml`)

### Dependencies
- `androidx.core:core-ktx` 1.16.0 → 1.18.0
- `androidx.lifecycle` (viewmodel + livedata) 2.9.2 → 2.10.0
- `firebase-bom` 34.0.0 → 34.13.0
- `play-services-ads` 24.5.0 → 24.8.0
- `google-services` plugin 4.4.3 → 4.4.4
- `firebase-crashlytics-gradle` 3.0.5 → 3.0.7

### CI / Tooling
- Added Fastlane configuration for version bumping and release management
- Added GitHub Copilot environment setup workflow (`copilot-setup-steps.yml`)
- Refined CI workflow triggers, removed redundant dependency downloads
- Added `CLAUDE.md` with agent guidance for the project
- Removed volatile `.idea/` files from version control (added to `.gitignore`)

---

## v2.6.0

### New Features
- **Calculation History**: Complete history management system - view, clear, and reuse your previous calculations
- **Theme Customization**: Multiple app themes including system default, light, and dark modes
- **Accent Colors**: Choose from 6 different accent colors (Blue, Green, Purple, Pink, Red, Grey) to personalize your experience
- **Smart Calculation**: Auto-complete equations for faster input
- **Memory Functions**: Store and recall values with memory buttons (MS/MR)

### Improvements  
- **Android 14 Support**: Updated target SDK to Android 14 for better compatibility
- **Themed Icons**: Added support for Android's themed icon system
- **Enhanced Performance**: Updated core libraries for improved calculation speed
- **Better Settings**: Organized settings with number separators, precision control, and auto-delete history options
- **Multi-language Support**: Available in English, German, Spanish, French, Portuguese, and Hindi

### Technical Updates
- Updated all library dependencies for security and performance
- Improved error handling for invalid expressions and edge cases
- Enhanced UI responsiveness across different screen sizes