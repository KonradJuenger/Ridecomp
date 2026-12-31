# RideComp fork instructions for Codex

**KonradJuenger/Ridecomp on `main` is the single source of truth for this fork.**
This policy supersedes branch and release instructions inherited from the original project in CLAUDE.md, docs, and historical reports.

- Verify the remote and fetch `origin/main` before starting. Base new work on that commit and target fork PRs at `main`. Cloud checkouts may use a local branch called `work`. Preserve any existing changes.
- Treat `development`, `integration/*`, `downloads/*` and old feature branches as historical references. Never use them as a second integration or release branch.
- For upstream syncs, fetch `wahyurama-creator/Ridecomp:main` and merge it into the fork's current main history. Preserve both parents when histories diverge. Never reset or force-push the fork to match upstream. Verify the upstream tip is an ancestor after the sync.
- Preserve Komoot tour import from Routes and Settings, worldwide offline maps and terrain with area selection up to 200 km, and subsequent fork features. Check navigation, tests, translations and privacy notes when resolving conflicts. Keep the fork package, update URLs, signing identity, build numbering and workflows intact.
- Follow [FORK.md](FORK.md) for checks and releases. Build distributable APKs only from a clean, full checkout of the current remote fork `main` commit. Run `scripts/fork-release check` for verification. A build request alone does not authorize publishing. Publish only when requested, using the existing fork signing key. Never commit signing material or APKs.
- Report verification results and any checks that could not run. Distinguish unsigned build artifacts from published signed releases.
