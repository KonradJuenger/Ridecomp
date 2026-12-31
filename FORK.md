# RideComp fork

[Install a preview](https://github.com/KonradJuenger/Ridecomp/releases) · [Check a build](https://github.com/KonradJuenger/Ridecomp/actions) · [Upstream rules](https://github.com/wahyurama-creator/Ridecomp/blob/development/CLAUDE.md)

Choose **arm64-v8a** on most phones or **armeabi-v7a** on older 32-bit ARM devices. The app appears as **RideComp Fork**. Its Android package is `com.ridecomp.app.konradjuenger`. It checks this fork for updates. Services using OAuth may require separate registration for the package, certificate or callback scheme. Export a backup before changing apps.

## One integration branch

`KonradJuenger/Ridecomp:main` combines the original project's releases with the fork's Komoot import, worldwide maps and other accepted changes. Start features here and merge them back here. The old development and integration branches are historical. See [AGENTS.md](AGENTS.md) for the policy used by Codex.

Use a full HTTPS clone, Git 2.38+, Bash 4+, GitHub CLI, JDK 21 and Android SDK 37. Set `ANDROID_HOME`. The task helper creates a sibling worktree from freshly fetched `origin/main` and disables pushes to the upstream remote.

```bash
git clone --branch main https://github.com/KonradJuenger/Ridecomp.git
cd Ridecomp
scripts/fork-task start feature/T40.1-example
cd ../Ridecomp-T40.1-example
```

Replace the example with the agreed task ID and slug. Use `fix/T40.1-example` for a bug fix. Read [MEMORY](docs/MEMORY.md), the [task checklist](docs/core/10-FEATURE-CHECKLIST.md) and [security rules](docs/core/11-SECURITY-RULES.md). Agree on the plan and any UI or dependency changes first. Include tests, translations and a [Feature Report](docs/templates/FEATURE_REPORT.md) under `docs/phase/phaseXX-slug/T40.1-example/REPORT.md`. Record review and device results honestly. Update phase status and project tracking when accepted.

```bash
./gradlew ktlintCheck detekt lint test koverVerify
scripts/check-docs-links.sh
scripts/check-status-sync.py
# Stage only the task files, then use a subject such as
git commit -m 'feat(T40.1): describe the change'
cd ../Ridecomp
scripts/fork-task pr feature/T40.1-example
```

Upstream at `e57218cf` pins only the macOS AAPT2 binary. On Linux, the fork’s merge build includes the verified Google Maven checksum for Linux. Keep verification enabled. Keep platform fixes separate from feature commits.

## Accept a feature

Review the report and the PR diff. After acceptance, run these from the fork checkout. The first command checks the exact PR head, waits for checks and requests a merge commit. The feature branch stays on GitHub.

```bash
scripts/fork-task land feature/T40.1-example
git pull --ff-only origin main
```

## Sync the original project

Start with a clean branch based on the latest fork main. Merge the original project's main and review both sets of features before landing the result on the fork.

```bash
git fetch origin main
git switch -c sync/upstream origin/main
git fetch --no-tags https://github.com/wahyurama-creator/Ridecomp.git main
git merge FETCH_HEAD
scripts/fork-release check
```

Resolve conflicts and finish the merge before running checks. Preserve the merge history when landing the sync so future updates have a common ancestor. Prepare any contribution to the original project separately.

## Build and publish from main

Actions verifies PRs targeting `main` and builds both release APKs on pushes to `main`. The read-only job saves **unsigned** APKs for seven days. Install only signed assets from Releases.

To publish a prerelease, use **Actions → RideComp fork → Run workflow** on `main` with both signing secrets configured. This rebuilds and checks the selected commit before signing in a separate job. For local signing, use the following command at the clean, current fork main tip without a `keystore.properties` file.

```bash
scripts/fork-release publish
```

The script verifies the remote commit, runs the checks, builds with R8 and verifies the package, ABI, alignment and signing certificate. It creates a prerelease tagged `v<base version>.<build>-fork` at that commit, with two APKs and `SHA256SUMS.txt`. The Android version code is the first-parent commit count on main plus 87. The migration merge has count 253, so build 340 follows the last development release, 339. Keep main history intact and retain this offset. Use `scripts/fork-release check` to build without publishing.

The signing directory defaults to `$ANDROID_USER_HOME/ridecomp-fork` or `~/.android/ridecomp-fork`. Set `FORK_KEY_DIR` to override it. Keep encrypted backups of `signing.p12` and its separate `password` file outside Git. Losing the key prevents in-place updates. The pinned certificate fingerprint is in [README](README.md).

To enable signing in Actions, a repository administrator with GitHub Actions secrets access can run these once from the signing machine. Use the existing key, alias `ridecomp-fork`. Review changes to the workflow and release script before merging.

```bash
keydir=${FORK_KEY_DIR:-${ANDROID_USER_HOME:-$HOME/.android}/ridecomp-fork}
base64 < "$keydir/signing.p12" | tr -d '\n' | gh secret set FORK_KEY_BASE64 --repo KonradJuenger/Ridecomp
gh secret set FORK_KEY_PASSWORD --repo KonradJuenger/Ridecomp < "$keydir/password"
```
