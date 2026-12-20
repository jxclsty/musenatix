# MUSENATIX V1 — development report

| Phase | Status |
|---|---|
| 1 Foundation (Gradle, theme, navigation, dashboard) | Code written |
| 2 Database (Room entity, DAO, repository) | Code written |
| 3 Account management (CRUD, search, favorites, cap of 20) | Code written |
| 4 Integration (MuseLauncher, detection, failure handling) | Code written |
| 5 Settings (theme, sort, backup, restore, clear data) | Code written |
| 6 Quality control | Tests written; **not executed** (see below) |
| 7 Delivery | Source + GitHub Actions workflow delivered; **APK not built** |

## Verification honesty

The authoring sandbox had no Android SDK, no Gradle and no network. Nothing here has been compiled,
run, or tested, and no APK exists yet. The first real verification is the GitHub Actions run.
Expect that the first build may surface compile errors that need a fix pass.

## Android limitations and chosen alternatives

- Cannot switch another app's logged-in account → V1 opens the app and shows which account to pick manually.
- Unknown Muse AI package name → configurable at runtime; installed-app picker uses the `<queries>` launcher intent
  (no QUERY_ALL_PACKAGES permission).
- Encrypted backup is out of scope for V1 → plain profile-only JSON, so no Keystore key is needed.
