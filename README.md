# Steps Tracker

A simple Android app to log the steps you walk each day and see how many are still due. Built with plain HTML/CSS/JS wrapped by [Capacitor](https://capacitorjs.com).

- Today: progress ring, steps done and steps due against your goal
- Walk timer: start a walk, and on stop it logs steps at 100 steps per minute
- Quick add: +28, +50, +100, +500, or type any number
- History: last 30 days, tap a day to correct it
- Goal: set a daily target that stays active until you change it
- Manual entry, no account, data stored on the device

## Prerequisites

- Node.js and npm
- Android Studio (provides the JDK and the Android SDK). The build script expects the JDK at `C:\Program Files\Android\Android Studio\jbr` and the SDK at `%LOCALAPPDATA%\Android\Sdk`.
- No environment variables or `.env` file are needed.

## Build the APK (Windows)

```bash
npm install
npx cap sync android
powershell -ExecutionPolicy Bypass -File build-apk.ps1
```

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`. Copy it to your phone and open it to install (allow installs from that source).

The web app lives in `www/`; run `npx cap sync android` after editing it.

## Try it in a browser

```bash
python -m http.server 5173 --directory www
```

Open http://localhost:5173 and use your browser's phone-size view.

## For AI coding agents

See `AGENTS.md` (shared rules), `CLAUDE.md`, `GEMINI.md`, and `HANDOFF.md` (current progress).
