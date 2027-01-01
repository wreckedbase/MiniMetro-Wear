# Contributing to MiniMetro Wear

Thank you for your interest in improving **MiniMetro Wear**! To keep releases stable on real smartwatches while welcoming community fixes and features, this repository uses a **`dev → main`** branching model.

---

## Branching Strategy (`dev → main`)

```text
main   ●────────────────────────●────────────────────●  (Releases only: v1.0.0, v1.1.0…)
        \                      /                    /
dev      ●────●────●──────────●────●────●──────────●    (Active integration & all PRs)
               \  /                 \  /
feat/fix        ●                    ●                  (Contributor fork branches)
```

| Branch | Purpose | Who Pushes / Merges |
| :--- | :--- | :--- |
| **`main`** | Always matches the latest verified release (`v1.0.0`, etc.). Protected against direct pushes. | Maintainer only — via tested `dev → main` release PRs (or `hotfix/*`). |
| **`dev`** | Active integration branch where all features, fixes, and community PRs land first. | PRs from `feat/*`, `fix/*`, `docs/*` branches (squash-merged after CI passes). |
| **`feat/<name>`** / **`fix/<name>`** / **`docs/<name>`** | Short-lived topic branches created off **`dev`**. | Contributors (typically in their own fork). |
| **`hotfix/<name>`** | Urgent crash/security fix branched off **`main`**, merged to **`main`** and immediately back-merged into **`dev`**. | Maintainer / urgent PRs. |

---

## How to Submit a Pull Request

1. **Fork** this repository on GitHub.
2. **Clone** your fork and branch from **`dev`**:
   ```sh
   git checkout dev
   git pull origin dev
   git checkout -b feat/your-feature-name
   ```
3. **Keep secrets and local paths out of git:**
   - Never commit `local.properties`, `keystore.properties`, `*.jks`, or personal device captures.
   - Use relative links in Markdown docs.
4. **Verify locally before opening a PR:**
   ```sh
   ./gradlew testDebugUnitTest lintRelease assembleDebug
   ```
   - If your change modifies Wear OS UI, please test on at least **Small Round (`384×384`)** and **Large Round (`454×454`)** layouts to ensure zero circular clipping or text truncation.
   - Keep touch-first ergonomics intact so watches **without** a physical rotating bezel work just as smoothly as Galaxy Watch Classic models.
5. **Open a Pull Request targeting `dev`** (not `main`) and fill out the PR checklist.

---

## Release Promotion (`dev → main`) — Maintainer Checklist

1. Verify CI is green on `dev` and smoke-test on a physical Wear OS watch + emulators.
2. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Open a Release PR from `dev` → `main` and merge once reviewed.
4. Tag the release on `main` (e.g., `v1.1.0`), build the signed R8 APK locally (`./gradlew assembleRelease`), verify with `apksigner verify`, and attach it to the GitHub Release.
5. Back-merge `main` → `dev` if any release-only commits were added.
