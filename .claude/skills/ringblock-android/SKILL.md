---
name: ringblock-android
description: House rules for this repo (RingBlock / RegexCaller, a Kotlin + Jetpack Compose + Room call-screening app). Use for any code, UI, build, or release change in this repository, and read it before applying the broader Android skills so their advice is adapted to this codebase rather than copied wholesale.
---

# RingBlock Android house rules

RingBlock blocks or silences incoming calls whose numbers match user-defined
patterns (prefix, wildcard, regex). It runs as a `CallScreeningService` that holds
`ROLE_CALL_SCREENING`. Package: `com.regexcaller.callblocker`. Single `app` module.

Toolchain (Dec 2026): AGP 9 with built-in Kotlin (no `kotlin-android` plugin), Gradle 9.6,
Kotlin 2.4 + KSP2, Room Gradle plugin for schemas, compileSdk 37 / targetSdk 36 / minSdk 29.
No AppCompat: the Activity is a `ComponentActivity` on a platform theme.

## Map of the code

| Area | Path (under `app/src/main/java/com/regexcaller/callblocker/`) |
|---|---|
| Call screening entry point | `engine/CallBlockerService.kt` |
| Matching logic (pure Kotlin, hot path) | `engine/PatternMatcher.kt`, `engine/NumberNormalizer.kt` |
| Persistence | `data/db/` (Room: `BlockRule`, `BlockRuleDao`, `AppDatabase`), `data/repository/` |
| JSON import/export | `data/transfer/RuleTransferManager.kt` |
| UI | `ui/screens/*Screen.kt`, `ui/viewmodel/BlockRuleViewModel.kt`, `MainActivity.kt` (Navigation Compose host, routes in `ui/Routes.kt`) |
| Design system | `ui/theme/Color.kt`, `Theme.kt`, `RingBlockDefaults.kt` |
| Unit tests | `app/src/test/...` (JUnit4 + Truth + coroutines-test) |

## How to use the other skills here

- `claude-android-ninja`: general Kotlin/Compose/architecture reference. It assumes
  Hilt and multi-module Gradle. **This app is small (~2.5k lines, one module). Do not
  introduce Hilt, extra modules, Retrofit, or a domain layer unless Giri asks.** Take its
  Compose, coroutines, Room, theming, accessibility and testing guidance; skip the
  scaffolding. Ignore its Iconify `curl` icon recipe (it saves SVG as `.xml`); use
  `material-icons-extended` or Android Studio's Vector Asset tool instead.
- Google's official skills (`edge-to-edge`, `jetpack-compose-performance`, `adaptive`,
  `testing-setup`, `android-permissions-security`, `android-intent-security`,
  `play-policy-insights`, `anr-audit-and-fix`, `r8-analyzer`, `agp-9-upgrade`) are the
  authority on their narrow topic. Prefer them over the general skill when they overlap.

## Non-negotiables

1. **Screening path must be fast and never crash.** `CallBlockerService.onScreenCall`
   must always call `respondToCall`, even on exceptions, and finish well under the
   system timeout. No network, no main-thread disk I/O, no unbounded regex work there.
   Treat regex from users as untrusted: guard against catastrophic backtracking.
2. **Privacy.** Phone numbers and contacts never leave the device. No analytics,
   crash reporters, or network libraries without explicit approval. Don't log full
   numbers in release builds.
3. **Secrets.** Never commit keystores, passwords, or `local.properties`. Release signing
   reads `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`,
   `RELEASE_KEY_PASSWORD` from Gradle properties or env vars only.
4. **Room schema changes** need a version bump, an exported schema in `app/schemas/`,
   and a `Migration` (no `fallbackToDestructiveMigration` on user rules).
5. **Permissions.** Only `READ_CONTACTS` and the screening role today. Any new
   permission needs a Play-policy justification (run `play-policy-insights`).

## UI and design

- Material 3 only. The app is dark-themed with an orange accent; colours live in
  `ui/theme/Color.kt` and the full `darkColorScheme` in `Theme.kt`. Use
  `MaterialTheme.colorScheme.*` roles and the helpers in `RingBlockDefaults.kt`
  (`ringBlockPrimaryButtonColors()`, `ringBlockSectionCardColors()`, chip colours, top
  bar colours). Never hard-code `Color(0x...)` in screens.
- Typography via `MaterialTheme.typography`; spacing on a 4dp grid (4/8/12/16/24).
- Every interactive element: 48dp minimum touch target and a `contentDescription` (or
  `null` when decorative). Text must meet WCAG AA contrast on the dark surfaces.
- Screens take state + lambdas; keep `navController` and ViewModel lookup at the route
  level so screen bodies stay previewable. Add `@Preview` for new screens.
- Collect flows with `collectAsStateWithLifecycle()`; expose UI state as `StateFlow`.
- Go edge-to-edge (`enableEdgeToEdge()` + inset padding) when touching `MainActivity`.

## Verify before you push

- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:bundleRelease`. CI
  (`.github/workflows/android-ci.yml`) runs the same on pushes to `main` and `upgrade`.
  The cloud container can't reach dl.google.com (no SDK, no Google Maven), so verify through
  CI there and never claim a build passed without seeing it.
- Add or update unit tests for any change to `engine/` or `data/transfer/`.
