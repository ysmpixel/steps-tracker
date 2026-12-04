@AGENTS.md

# Claude-specific workflow
- Plan briefly before multi-step or multi-file changes; for small UI tweaks just edit `www/index.html`.
- Verify UI changes in a browser preview at 375x812 before reporting them done; check the console for errors.
- Keep diffs focused. This is a one-file app, so avoid refactors the user didn't ask for.
- Gradle builds must run in the user's terminal tab (`build-apk.ps1`), not the agent shell (see AGENTS.md).
- Ask before anything outward-facing: `git push`, GitHub Releases, installing tools. The `gh` CLI is installed but may not be signed in.
- Read `HANDOFF.md` at session start and update it when a task completes.

# References
- Project overview and setup for humans: `README.md`
