# Android development

S3 Estate Info is a Kotlin and Jetpack Compose app for viewing saved estate reports. It supports Android 8.0 (API 26) and later, compiles against API 37.1 and targets API 35. App version, application ID and dependency versions are defined in [app/build.gradle.kts](../app/build.gradle.kts) and the [root build configuration](../build.gradle.kts).

For Room table ownership, schema exports and safe upgrades, see the [database and migration guide](android-database.md).

## Current behavior

Estate Dashboard, Estate Details, Field Details, Crop Production, and Upkeep and Cultivation display snapshot-backed reports. Planter Tools provides six offline calculators. Appearance and user-profile preferences stay on the device; the profile is not a signed-in server account.

Settings → Estate Data Sync downloads a complete snapshot from an administrator-configured HTTPS address using a privately issued token. Users review and confirm a newer revision before it replaces the saved snapshot. Downloaded records remain available offline. Android can export a private snapshot backup; current screens do not offer manual estate-file import, operational data entry or production uploads. Retained production/import code should not be taken as an enabled UI feature.

Missing or unusable report values remain Pending, while measured zero stays zero. The footer shows connectivity and saved update/sync information. No estate operational records or access tokens are bundled into the app. See the [snapshot guide](data-updates.md) for the data contract and [settings guide](settings.md) for the user workflow.

## Build locally

Install JDK 17, Android SDK platform 37.1 (`platforms;android-37.1`) and build tools 36.0.0. Android Studio can provide them. Set `ANDROID_HOME`, or create an ignored `local.properties` containing your `sdk.dir` path. Open the repository root in Android Studio.

The build uses AGP 9.5.3 and Gradle 9.9.3 with AGP's built-in Kotlin support. The explicit Kotlin runtime and Compose compiler are aligned at 2.5.0; KSP is 2.3.15. Do not reapply `org.jetbrains.kotlin.android` to the app. Configure Kotlin through `kotlin.compilerOptions`, rather than the removed `android.kotlinOptions` DSL. Dependabot groups the Android plugins and AndroidX libraries because their compatibility requirements must be reviewed together. Wrapper and CI SDK changes still need manual coordination. The higher compile SDK does not change the app's minimum or target SDK.

Review Android plugin, Kotlin, Compose, Gradle wrapper and SDK changes together. The checked-in build files and wrapper define the selected versions; CI validates compilation, lint, unit tests and emulator behavior for that combination. Passing CI does not establish vendor support for every tooling combination. The serialization BOM is aligned at 1.13.0 for the app and Room's migration tests.

From the repository root:

```sh
./gradlew --no-daemon testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

On Windows, use `gradlew.bat`. The checked-in Gradle wrapper downloads its pinned distribution and verifies its checksum. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`; the instrumentation APK is written to `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`.

Build success verifies compilation and unit/lint checks. It does not execute device tests. To run those, connect a device or start an emulator, then run:

```sh
./gradlew --no-daemon connectedDebugAndroidTest
```

## What CI runs

The [Android test APK workflow](../.github/workflows/android.yml) runs for main pushes, pull requests and manual dispatch.

| Event | Checks and outputs |
| --- | --- |
| Main push, manual dispatch or non-draft PR | Unit tests, lint, app/test APK compilation, committed Room schema verification, and instrumentation tests on an API 29 emulator. Uploads the debug APK and check reports. |
| Draft PR | Unit tests, lint and committed Room schema verification. Uploads source-check reports; skips APK generation and emulator execution. |

Instrumentation covers offline storage, migrations, navigation and layout. See the [database guide](android-database.md) for the schema-based upgrade test. Emulator coverage complements hands-on checks of appearance, accessibility, file export and a real HTTPS download on a phone.

## Get a test APK

Open a successful full workflow run in GitHub Actions and download its debug APK artifact. The artifact's current name is defined in the workflow; extract the ZIP to obtain `app-debug.apk`. Artifacts are retained for 14 days, and downloading them may require GitHub sign-in. Draft PR source-check runs do not publish APKs.

The APK is debug-signed for testing. A release for real users needs a separately configured, securely retained signing identity. No release signing keys are included in this repo.

## Code ownership

| Area | Owning code |
| --- | --- |
| App entry, preferences and routes | [MainActivity.kt](../app/src/main/java/com/selendang3/app/MainActivity.kt), [EstateApp.kt](../app/src/main/java/com/selendang3/app/ui/EstateApp.kt), [EstateAppState.kt](../app/src/main/java/com/selendang3/app/ui/EstateAppState.kt) and [navigation/](../app/src/main/java/com/selendang3/app/navigation/) |
| Download, review and offline replacement | [EstateDataScreen.kt](../app/src/main/java/com/selendang3/app/EstateDataScreen.kt), [EstatePackage.kt](../app/src/main/java/com/selendang3/app/data/EstatePackage.kt) and [EstateUpdates.kt](../app/src/main/java/com/selendang3/app/data/EstateUpdates.kt) |
| Overview source lookup | [OverviewValues.kt](../app/src/main/java/com/selendang3/app/data/OverviewValues.kt); shared by estate area, workforce, worker ratios and FFB costs |
| Dashboard summaries | [HomeDashboardData.kt](../app/src/main/java/com/selendang3/app/data/HomeDashboardData.kt); operational cards and retained compact rows use `DashboardSummary` for period eligibility and calculations |
| Detailed estate panels | [EstateDashboard.kt](../app/src/main/java/com/selendang3/app/EstateDashboard.kt), [EstateDashboardPanels.kt](../app/src/main/java/com/selendang3/app/EstateDashboardPanels.kt) and feature models in [data/](../app/src/main/java/com/selendang3/app/data/) |
| Local database | [EstateDatabase.kt](../app/src/main/java/com/selendang3/app/data/EstateDatabase.kt); see the [migration guide](android-database.md) |

Keep overview lookup separate from numeric parsing: each report owns its accepted number format, range and reporting-period rules. Estate-name lookup intentionally trims source labels; report lookup uses exact labels. Detailed panels may show historical periods while current summaries reject stale/future years. Preserve those differences when sharing helpers.

## Adapting the app

Start with [MainActivity.kt](../app/src/main/java/com/selendang3/app/MainActivity.kt) for the entry point, [EstateDataScreen.kt](../app/src/main/java/com/selendang3/app/EstateDataScreen.kt) for snapshot controls and review, and [EstatePackage.kt](../app/src/main/java/com/selendang3/app/data/EstatePackage.kt) for parsing. [EstateUpdates.kt](../app/src/main/java/com/selendang3/app/data/EstateUpdates.kt) separates downloading from transactional database replacement.

When using this repo as a base, review the application ID, app name/artwork, estate ID and API paths, snapshot column names, domain formulas, units and reporting timezone. Keep the server, Android and iOS contracts aligned if all remain in your fork. Use the [fictional sample snapshot](../sample-data/estate-update.example.json) and [snapshot contract](data-updates.md) to learn the format; the basic sample does not populate every dashboard extension.

## Private data

Keep actual estate records, financial/personnel information, credentials and database exports outside this public checkout. `private-data/`, local settings, signing files and common secret files are ignored as an extra safeguard. Use fictional records in tests and examples; do not place tokens in source, APK resources, URLs or logs.

## Build references

- [Android Gradle plugin releases](https://developer.android.com/build/releases/gradle-plugin)
- [Built-in Kotlin migration](https://developer.android.com/build/migrate-to-built-in-kotlin)
- [Compose compiler Gradle plugin](https://developer.android.com/develop/ui/compose/compiler)
- [Room releases](https://developer.android.com/jetpack/androidx/releases/room)

## Version 1.0 release candidate

The full Android workflow also builds an unsigned release APK. Verify the workflow commit, successful tests and archive digest before extracting it. Sign the unchanged release APK locally using Android SDK apksigner and the retained release keystore outside the checkout. Verify the signature and compare the certificate SHA-256 against the prior release before distribution. Keep an encrypted recovery copy of the keystore and its password separately. Never sign a debug APK for distribution.

Alpha builds used temporary debug certificates. Before switching, export and verify a private snapshot backup, record any local-only information and confirm access to the estate server. Snapshot export does not cover all app data. If Android refuses the update, preserve the existing installation until recovery is confirmed. Check offline viewing, navigation, the five age bands and data persistence on a physical device before rollout.
