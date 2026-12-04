# Steps Tracker

A simple Android app to log the steps you walk each day and see how many are still due. Built with plain HTML/CSS/JS wrapped by [Capacitor](https://capacitorjs.com).

- Today: progress ring, steps done and steps due against your goal
- Walk timer: start a walk, and on stop it logs steps at 100 steps per minute
- Quick add: +28, +50, +100, +500, or type any number
- History: last 30 days, tap a day to correct it
- Goal: set a daily target that stays active until you change it
- Auto-updates: checks `ysmpixel/steps-tracker` GitHub Releases in the background (`WorkManager`) and on launch, notifies on new versions, and downloads/installs `StepTracker.apk` in-app
- Manual entry, no account, data stored on the device

## Prerequisites

- Node.js and npm
- Android Studio (provides the JDK and the Android SDK). The build script expects the JDK at `C:\Program Files\Android\Android Studio\jbr` and the SDK at `%LOCALAPPDATA%\Android\Sdk`.
- No `.env` file is needed. Local release signing reads `android/keystore.properties` (git-ignored) if present, otherwise `build-apk.ps1` falls back to a debug APK.

## Build the APK (Windows)

```bash
npm install
powershell -ExecutionPolicy Bypass -File build-apk.ps1
```

`build-apk.ps1` runs `npx cap sync android`, builds the signed release APK (when `android/keystore.properties` exists) or debug APK, and copies it to `StepTracker.apk` in the repo root.

## Automated GitHub Releases

Pushing a version tag (e.g. `git tag v2.1.0 && git push origin v2.1.0`) triggers `.github/workflows/release.yml` to build a signed `StepTracker.apk` and publish a GitHub Release automatically. Configure these repository secrets in GitHub (`Settings -> Secrets and variables -> Actions`):

- `ANDROID_KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

## Try it in a browser

```bash
python -m http.server 5173 --directory www
```

Open http://localhost:5173 and use your browser's phone-size view.

## For AI coding agents

See `AGENTS.md` (shared rules), `CLAUDE.md`, `GEMINI.md`, and `HANDOFF.md` (current progress).
