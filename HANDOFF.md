# HANDOFF.md

Cross-platform session state. Read at session start; update before finishing a major task.

## Current status & active branch
- Source of truth folder: `C:\Projects\05-mobile-desktop\step-tracker-android` (transferred from `C:\Users\ManojAcharya\Projects\Claude\step-tracker-android`, tracking `origin/main` at `https://github.com/ysmpixel/steps-tracker`).
- Latest implemented feature: Automatic GitHub Release update checker + background notifications + one-tap in-app APK installer + release-signed APK build + `.github/workflows/release.yml` CI pipeline.

## Recently completed
- Built the app from the user's design: Today (progress ring, "steps due today", Log Steps, Goal/Done/Due tiles), History (last 30 days, tap a day to correct it), Goal (persistent daily target).
- Wrapped it with Capacitor into an Android APK with a green footprint launcher icon.
- Created GitHub repo `ysmpixel/steps-tracker` and pushed the source (APK excluded via `.gitignore`).
- Log Steps quick-add options changed to +28, +50, +100, +500.
- Added walk timer: Start Walk Timer, live elapsed time and estimated steps, Stop & Log Steps adds `round(minutes * 100)` steps to today; Discard walk; survives app close.
- Added automatic GitHub Release updater (`WorkManager` 12h polling + ETag caching, Android 13+ `POST_NOTIFICATIONS`, `FileProvider` + `REQUEST_INSTALL_PACKAGES` one-tap self-update, `VersionComparator` JUnit tests).
- Switched to consistent release keystore signing (`Option A`, keystore at `C:\Users\ManojAcharya\.android\steptracker-release.jks`, git-ignored `android/keystore.properties`) and added `.github/workflows/release.yml`.
- Reduced Today step counter ring by 50% (`min(39vw, 170px)`) and tightened Today spacing in `www/index.html` so everything fits on one screen without scrolling.

## In progress / next steps
- End-to-end auto-update verified on device (`v2.0.0` received the GitHub `v2.1.0` notification, downloaded `StepTracker.apk`, and installed `v2.1.0` in place).
- Future releases: commit changes, tag (`git tag v2.x.y`), and `git push origin main --tags` (or `git push origin v2.x.y`).

## Known issues / blockers
- None blocking local or CI builds. Data is stored in the app's `localStorage`; future Option A updates install in place without losing data.

## Key architectural decisions
- Single-file vanilla web app wrapped by Capacitor (chosen over Expo/React Native for speed; Android SDK and Android Studio JDK were already installed).
- Manual entry only, no account, no backend; `localStorage` keys `stepTracker.v1` and `stepTracker.walk`.
- Goal is one global value applied to all days, including past ones.
- Walk timer stores a start timestamp and computes elapsed time on demand, so it is correct after backgrounding or reloads.
- APK is distributed via GitHub Releases, not committed to git.
- `../step-tracker/` (outside the repo) is a browser-preview copy kept identical to `www/index.html`.
