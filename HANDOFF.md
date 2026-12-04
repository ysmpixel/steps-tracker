# HANDOFF.md

Cross-platform session state. Read at session start; update before finishing a major task.

## Current status & active branch
- Branch: `main` (only branch), tracking `origin/main` at https://github.com/ysmpixel/steps-tracker.
- Latest commit: `667a227` "Add walk timer that logs steps at 100 steps per minute". Pushed. Docs files added after it (AGENTS.md, CLAUDE.md, GEMINI.md, HANDOFF.md, README/.gitignore edits) are **not yet committed or pushed**.
- App is working: web preview tested at phone size, APK builds and was built from the current code. Not yet tested on a real phone by the assistant; the user installs the APK themselves.

## Recently completed
- Built the app from the user's design: Today (progress ring, "steps due today", Log Steps, Goal/Done/Due tiles), History (last 30 days, tap a day to correct it), Goal (persistent daily target).
- Wrapped it with Capacitor into an Android debug APK with a green footprint launcher icon.
- Created GitHub repo `ysmpixel/steps-tracker` and pushed the source (APK excluded via `.gitignore`).
- Log Steps quick-add options changed to +28, +50, +100, +500.
- Added walk timer: Start Walk Timer, live elapsed time and estimated steps, Stop & Log Steps adds `round(minutes * 100)` steps to today; Discard walk; survives app close.
- Installed GitHub CLI (`gh` 2.104.0); sign-in not completed.

## In progress / next steps
- Upload the new `StepTracker.apk` (repo root, ~4 MB) to the existing GitHub Release: edit the release, delete the old APK, attach the new one. The user was going to do this in the browser; `gh` is not signed in.
- Commit and push the documentation files.
- Optional ideas the user has not asked for: GitHub Actions workflow to build and attach the APK on version tags (user declined for now), signed release build for the Play Store, configurable steps-per-minute pace.

## Known issues / blockers
- Gradle fails from an agent's sandboxed shell ("Unable to establish loopback connection"); builds work in the user's terminal via `build-apk.ps1`.
- `gh auth login` not completed. An earlier attempt ended in `access_denied`; browser sign-in via the in-app browser pane and Claude in Chrome did not work. Pushing with plain `git` works via Git Credential Manager (a stale cached credential once caused a 403; fixed with `cmdkey /delete:git:https://github.com`).
- Debug-signed APKs from different machines/builds have different signing keys; installing one over another can fail, requiring an uninstall (which erases data).
- No automated tests or linter.
- Data is only in the app's local storage; uninstalling erases history.

## Key architectural decisions
- Single-file vanilla web app wrapped by Capacitor (chosen over Expo/React Native for speed; Android SDK and Android Studio JDK were already installed).
- Manual entry only, no account, no backend; `localStorage` keys `stepTracker.v1` and `stepTracker.walk`.
- Goal is one global value applied to all days, including past ones.
- Walk timer stores a start timestamp and computes elapsed time on demand, so it is correct after backgrounding or reloads.
- APK is distributed via GitHub Releases, not committed to git.
- `../step-tracker/` (outside the repo) is a browser-preview copy kept identical to `www/index.html`.
