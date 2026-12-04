# GEMINI.md

The primary rulebook for this repo is `AGENTS.md`. Read and follow it; it holds the stack, commands, conventions and hard boundaries. Do not duplicate those rules here.

## Antigravity workflow
- Use a reviewable plan/artifact before multi-file changes. Most work only touches `www/index.html`.
- Verify UI behavior in the browser: serve `www/` (`python -m http.server 5173`) and check it at phone size (375x812), including the console.
- Android builds need the user's own terminal (`build-apk.ps1`); sandboxed shells hit a Gradle loopback error.
- Stay within this workspace. `../step-tracker/` is a sibling preview copy of the web app; keep it identical to `www/index.html`.
- Read `HANDOFF.md` before starting and update it before finishing a major task.
- Ask before pushing to GitHub or publishing a release.
