# MUSENATIX V1 — Android multi-account manager (Account Switcher)

Organize up to **20 Muse AI account profiles** on your phone, mark favorites, search, and open Muse AI
with one tap. Built with Kotlin, Jetpack Compose (Material 3), MVVM, Room and DataStore.

## What it does (and does not do)

- Stores **profile data only**: name, optional email, notes, avatar color, favorite flag, timestamps.
- **Use Account** opens the Muse AI app you configure (or an optional web link). It then records the
  account as "last used". **You still switch accounts manually inside Muse AI** — Android does not allow
  one app to change another app's login, and MUSENATIX never touches Muse AI cookies, tokens or passwords.
- No server, no network access, no permissions requested. `allowBackup` is off.
- Backup/restore = JSON file you pick with the Android file picker (no credentials inside).
  Backups are plain JSON in V1 (not encrypted), so Android Keystore is not used yet.

## First run

1. Open **Settings → Configure Muse AI app**.
2. Tap **Pick from installed apps** and choose Muse AI (or type its package name). Optionally add a web link fallback.
   The package name is deliberately **not hard-coded** because it is unverified.

## Build the APK without a computer (GitHub Actions)

1. Create a free GitHub account and a **new private repository**.
2. Open the repo, press `.` (or use **Add file → Upload files** on the web) and upload this project.
   On a phone the easiest route is **Codespaces**: *Code → Codespaces → Create*, upload
   `MUSENATIX.zip` in the Explorer, then in the terminal run:
   `unzip MUSENATIX.zip -d tmp && cp -r tmp/MUSENATIX/. . && rm -rf tmp MUSENATIX.zip`
   then `git add -A && git commit -m "MUSENATIX V1" && git push`.
3. Open the **Actions** tab → **Build debug APK** (it also runs on every push; use *Run workflow* to start it manually).
4. When it turns green, open the run and download the **musenatix-debug-apk** artifact (a zip containing `app-debug.apk`).
5. Extract it on your phone (Samsung *My Files* can unzip), tap the APK and allow **Install unknown apps** for the app you opened it from.
   Play Protect may show a warning because it is a debug build you made yourself.
6. If the build fails, open the failed step's log and send it to me to fix.

## Build with Android Studio (if you have a computer)

Open this folder in Android Studio (Ladybug or newer, JDK 17), let Gradle sync, press **Run**.
Android Studio will create the Gradle wrapper for you. Or run `gradle assembleDebug` with Gradle 8.9.

## Tests

- JVM unit tests (`gradle testDebugUnitTest`): validation, repository CRUD, 20-account cap, duplicates,
  search/favorites/sort, backup encode/decode/validation, ViewModel logic.
- Instrumented tests (`gradle connectedDebugAndroidTest`, needs a device/emulator): real Room DAO and bottom-navigation.

## Project layout

```
app/src/main/java/com/musenatix/app/
  data/local        Room: AccountEntity, AccountDao, AppDatabase
  data/model        models, validation, filtering
  data/repository   AccountManager (interface) + AccountRepository
  data/settings     DataStore preferences
  data/backup       JSON codec + Storage Access Framework service
  integration       MuseIntegration / MuseLauncher (future API or deep-link goes here)
  ui                theme, components, navigation, 4 screens + ViewModels
```

## Known limits

- Targets API 35 (Android 15 SDK) with AGP 8.7.3 for build stability; it installs and runs on Android 16.
  Move to API 36 later by upgrading AGP/Gradle.
- Release signing and Play Store packaging are not configured (debug APK only).
- English UI strings only.
