# Lessons

Patterns from corrections, each with the rule that prevents the repeat.

## Do not run Gradle locally in this environment

- **Correction:** "No. GitHub will run tests. You work."
- **Cause:** Maven Central through the agent proxy rate-limits (HTTP 429, also on too many open connections), and there is no Android SDK. Local Gradle burned time and produced nothing CI would not.
- **Rule:** Kotlin builds and tests run on GitHub CI. Locally, write code and read CI results (`gh api repos/{owner}/{repo}/commits/{sha}/check-runs`). npm and Vitest in `convey-web` do run locally.

## Do not add states or features nobody confirmed

- **Correction:** Asked for Preparing/Loading states on Yield, then "no" and "don't add".
- **Rule:** When a request is ambiguous about scope, ask once, then act on the answer. A cancelled request leaves the tree as it was; check `git status` rather than assume.

## A skipped suite body still runs

- **Cause:** `describe.skipIf(...)` still evaluates the suite body, so file reads at the top of it threw ENOENT in CI where the sibling repo is absent.
- **Rule:** Read optional fixtures inside `beforeAll`, never in the suite body.

## A central hand-off workflow only runs what it is told to

- **Cause:** `HereLiesAz/workflows` `convey-web-build.yml` runs `npm ci`, `npm run build`, `npm test` and nothing else, so tests needing Chromium failed there while the repo's own `ci.yml` (which installs it) passed.
- **Rule:** `npm test` must provision what it needs (`pretest` runs `scripts/ensure-chromium.mjs`). Check the central workflow's steps before adding a test dependency.

## Custom resource roots replace, not add

- **Cause:** `compose.resources.customDirectory` replaces a module's own `composeResources`, so the Azrienoch font vanished and `Res.font.azrienoch_vf` was unresolved.
- **Rule:** When pointing at a generated resource root, copy the module's own `composeResources` into it.
