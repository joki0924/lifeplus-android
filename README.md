# LifePlus Android UI Kit

LifePlus uses a native Jetpack Compose design system. This project includes a reusable Android library and a standalone component catalog with fictional data.

| Module | Purpose |
| --- | --- |
| `:core:designsystem` | Theme resolution, design tokens, reusable Compose components and adaptive layout helpers |
| `:app` | Component catalog, Android Studio previews and Compose instrumentation tests |
| `:health` | My Health Android application and debug screenshot launcher |

## Run the catalog

Open this directory in Android Studio, set the Gradle JDK to 17 or 21, install Android SDK Platform 35 and Build Tools 35.0.0, then run the `app` configuration. The launcher entry is **LifePlus UI Kit**. On a first build, allow Gradle to resolve the pinned dependencies. The catalog runs offline.

```bash
./gradlew :app:assembleDebug :core:designsystem:testDebugUnitTest
./gradlew :app:assembleDebugAndroidTest
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:lintDebug :core:designsystem:lintDebug
```

On Windows, replace `./gradlew` with `gradlew.bat`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. The catalog Android SDK settings are provisional and apply to this harness. The product specifications leave the shipping API baseline open.

Open `CatalogActivity.kt` in Android Studio's Compose Preview for compact, expanded, RTL, large-text, high-contrast and reduced-motion previews. The running catalog includes controls to change preset, appearance, accent, contrast, text size and motion. The catalog opens on **Today preview**, with appearance controls immediately below it. Its **Previews** tab shows light and dark samples for each palette.

## Use the library

Add `:core:designsystem` to the consuming project's Gradle settings and version catalog, then add `implementation(project(":core:designsystem"))` to the app module. Enable Java time desugaring in the consuming app if it supports Android API levels below 26.

```kotlin
LifePlusTheme(appearance = AppearancePreferences()) {
    LpMetricCard(
        title = "Water",
        value = LpValue.Known("750\u00a0mL"),
        family = LpMetric.Hydration,
        supportingText = "Goal · 1,500 mL",
    )
}
```

The screen owns record and draft values, stable IDs, localization, validation, navigation, durable writes, permissions and privacy-filtered presentation. Supply safe retained data only for refresh and failed states. Feed a confirmed mutation to quick logging and streak components from the owning feature after persistence succeeds. Widget and notification previews accept data-free redaction variants.

## Component catalog

| Spec | Catalog section | Primary APIs |
| --- | --- | --- |
| C01 | Foundation | `LpButton`, `LpIconButton` |
| C02–C04 | Tracking | `LpMetricCard`, `LpDailyHero`, `LpQuickLog` |
| C05 | Forms | `LpQuantity` |
| C06–C07 | Tracking | `LpLinearProgress`, `LpProgressRing` |
| C08 | Data | `LpChart`, `LpDataTable` |
| C09–C11 | Forms | `LpDateStrip`, `LpDatePicker`, `LpDateRangePicker`, `LpTimePicker`, `LpZoneSelector`, `LpTextField`, `LpNumericField`, `LpEditorScaffold`, `LpSelect`, `LpChoiceChip`, `LpSwitchRow` |
| C12 | Foundation | `LpPrimaryNavigation`, `LpTabs`, `LpAppBar`, `LpAdaptivePanes` |
| C13 | Data | `LpTimeline`, `LpTimelineRow` |
| C14–C18 | Feedback | `LpSheet`, `LpDialog`, `LpStatusBadge`, `LpNotificationPreview`, `LpSnackbarHost`, `LpBanner`, `LpFieldMessage`, `LpContentState`, `LpSkeleton` |
| C19 | Forms | `LpMealComposer`, `LpSessionComposer`, `LpTypedForm` |
| C20–C21 | Previews | `LpReminderCard`, `LpStreakCard`, `LpThemePreview`, `LpWidgetPreview`, `LpReorderRow` |

## Implementation coverage and limits

- The Today hero uses Haze 1.1.1 to frost a bounded decorative layer. A brighter two-tone backdrop, lit rim and progress halo provide depth, with opaque backing for the greeting and progress value. Older or software renderers retain the tinted artwork and rim. Utility cards and controls use opaque fills with a small reflected highlight. High contrast and private decoration previews use flat surfaces. Reduced motion keeps the static material treatment and stops the moving highlight.
- The theme implements the ten specified light/dark palettes, curated accent pairs, high contrast, app text scaling, native system appearance, semantic and metric roles, and motion, geometry and elevation tokens.
- Charts consume the owning screen's normalized coordinates, ticks, coverage labels and comparison scale. They include bar, point, line, interval and sparkline renderers, pattern and marker differentiation, observation details and an accessible data table. Supply the full comparable series order through `LpDataset.seriesOrder` to preserve marks when filtering. Rating, proportion and hourly rendering use the shared plot primitives. Domain calculations, bucketing and large-dataset paging belong to the feature.
- The reusable picker uses Material's locale and calendar behavior. Explicit report week start, DST validation, all-day attribution and product locale translations remain integration work.
- The adaptive layout uses measured safe space and AndroidX folding features. Physical foldable posture, IME/focus restoration, D-pad, Switch Access and TalkBack require device validation.
- The widget preview renders fictional or privacy-filtered content with size fallback. The production launcher widget, drag-reordering, exact host layout, and cross-process writes belong to feature integration. Reorder buttons support a non-gesture path.
- Some native Material controls retain their own visual behavior. Full pixel parity across every component variant and interaction state, persistent overlay focus restoration and a rendered screenshot acceptance baseline remain open.

## Verification

| Check | Result |
| --- | --- |
| Catalog debug APK | Built and APK signature verified |
| JVM unit tests | 6 passed. Coverage includes 120 palette, accent and contrast combinations, progress states, simulated hinge geometry, chart coordinate conversion and widget size fallback |
| Android Lint | Both modules passed with zero errors and warnings |
| Compose instrumentation | Test APK built. The API 35 software emulator did not reach an interactive Android session. UI tests still need a device run |
| Device acceptance | Physical foldable posture, keyboard and assistive-technology checks, and full visual sign-off remain open |

## Run My Health

Launch the `health` configuration in Android Studio on Android 6.0 (API 23) or later.
The launcher entry is **My Health**. Use JDK 17 or 21, Android SDK Platform 35 and Build Tools 35.0.0.

```bash
./gradlew :health:assembleDebug :health:testDebugUnitTest :core:designsystem:testDebugUnitTest :health:lintDebug
./gradlew :health:installDebug
```

The debug APK is at `health/build/outputs/apk/debug/health-debug.apk`. My Health starts with an empty log and keeps entries in a private SQLite database. Android 13 and later require notification permission for daily reminders. Reminder delivery uses inexact alarms.

| Screen | What you can do |
| --- | --- |
| Today | Browse dates, add or subtract a preset, open the daily log and edit a counter |
| Statistics | Review daily, weekly and monthly water and steps charts, select points and open the daily data table |
| Insights | Review a goal score, weekly comparisons and suggestions based on recorded totals |
| Sleep | Edit an overnight interval and review daily durations |
| Edit Counter | Change the name, icon, target, display unit, color and widget eligibility |
| Widgets & Settings | Preview and pin the home-screen widget, set visibility and quick actions, and manage appearance, accessibility and reminders |

### Screen captures

| Today | Statistics | Insights |
| --- | --- | --- |
| [![Today](health/screenshots/01-today.png)](health/screenshots/01-today.png) | [![Statistics](health/screenshots/02-statistics.png)](health/screenshots/02-statistics.png) | [![Insights](health/screenshots/03-insights.png)](health/screenshots/03-insights.png) |

| Sleep | Edit Counter | Widgets & Settings |
| --- | --- | --- |
| [![Sleep](health/screenshots/04-sleep.png)](health/screenshots/04-sleep.png) | [![Edit Counter](health/screenshots/05-edit-counter.png)](health/screenshots/05-edit-counter.png) | [![Widgets & Settings](health/screenshots/06-widgets-settings.png)](health/screenshots/06-widgets-settings.png) |

Screenshots use fictional entries from a debug-only launcher on Android API 35. The launcher uses an isolated database and preferences. The three drawable JPEGs are photographic reconstructions of the inline backdrops.

```bash
adb shell am start -W -n com.health.lifeplus/.ShowcaseActivity --es screen Statistics
adb exec-out screencap -p > statistics.png
```

Use `Today`, `Statistics`, `Insights`, `Sleep`, `Edit` or `Widgets` as the `screen` extra. Run the navigation and record checks on a device with `./gradlew :health:connectedDebugAndroidTest`.
