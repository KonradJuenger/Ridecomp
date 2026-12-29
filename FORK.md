# RideComp fork

[Install a preview](https://github.com/KonradJuenger/Ridecomp/releases) · [Check a build](https://github.com/KonradJuenger/Ridecomp/actions) · [Upstream rules](https://github.com/wahyurama-creator/Ridecomp/blob/development/CLAUDE.md)

Choose **arm64-v8a** on most phones or **armeabi-v7a** on older 32-bit ARM devices. The app appears as **RideComp Fork**. Its Android package is `com.ridecomp.app.konradjuenger`. It checks this fork for updates. Services using OAuth may require separate registration for the package, certificate or callback scheme. Export a backup before changing apps.

## Develop one change

Keep this checkout on the fork’s `development`. Use a full HTTPS clone, Git 2.38+, Bash 4+, GitHub CLI, JDK 21 and Android SDK 37. The helper fetches the original project’s `development` and creates a sibling worktree at that exact commit. It configures the repository’s secret scanner when no hooks path is set and disables pushes to the upstream remote.

```bash
git clone --branch development https://github.com/KonradJuenger/Ridecomp.git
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
git pull --ff-only origin development
```

To contribute upstream, use the same clean feature head and target `wahyurama-creator/Ridecomp:development` separately. Confirm the ID, report and device results with maintainers first. Never send the fork integration branch upstream. If upstream advances, rebase the task on `upstream/development` and rerun checks. Resolve conflicts specific to this fork on a separate integration branch based on `origin/development`. Keep `main` for approved stable releases via a merge PR from `development`.

## Publish a development preview

Actions checks the merge result on PRs and builds both release APKs on pushes to `development`. The read-only job saves **unsigned** APKs for seven days. Install only the signed assets under Releases. A separate push-only job signs when the repository has both secrets below. With local signing, run the following from the clean fork development tip, without a `keystore.properties` file.

```bash
scripts/fork-release publish
```

The script verifies the remote commit, runs the checks, builds with R8 and verifies the package, ABI, alignment and signing certificate. It creates a prerelease tagged `v<base version>.<first-parent commit count>-fork` at that commit, with two APKs and `SHA256SUMS.txt`. Keep development history intact for increasing version codes. Use `scripts/fork-release check` to build without publishing.

The signing directory defaults to `$ANDROID_USER_HOME/ridecomp-fork` or `~/.android/ridecomp-fork`. Set `FORK_KEY_DIR` to override it. Keep encrypted backups of `signing.p12` and its separate `password` file outside Git. Losing the key prevents in-place updates. The pinned certificate fingerprint is in [README](README.md).

To enable automatic signing, a repository administrator with GitHub Actions secrets access can run these once from the signing machine. Use the existing key, alias `ridecomp-fork`. Review changes to the workflow and release script before merging.

```bash
keydir=${FORK_KEY_DIR:-${ANDROID_USER_HOME:-$HOME/.android}/ridecomp-fork}
base64 < "$keydir/signing.p12" | tr -d '\n' | gh secret set FORK_KEY_BASE64 --repo KonradJuenger/Ridecomp
gh secret set FORK_KEY_PASSWORD --repo KonradJuenger/Ridecomp < "$keydir/password"
```
