# Lessons

Patterns from corrections, each with the rule that prevents the repeat.

## The manifesto is the authority

- **Correction:** "Mind you, I only wrote the readme. The rest is derivative according to ai."
- **Rule:** Design from `README.md`. Check the other docs, including ones written this session, against it before building from them.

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

## Latest means latest, everywhere

- **Correction:** "Every dependency in conveyance and convey should use AT LEAST the latest stable version." Then: "bumps like the ones in the pr's are MANDATORY".
- **Cause:** activity-compose was left at 1.13.0 here because versions were checked from a list, not from every catalog entry; `compose.material3` in convey silently resolved 1.9.0.
- **Rule:** Check every entry of every version catalog, the inline pins, and the resolved graph against the registries. Dependabot's open bumps are a floor, not the list.

## The JDK stays at 21

- **Correction:** "android doesn't use 25. Its highest is 21".
- **Rule:** Do not propose or make a move past JDK 21.

## Documentation ships in the same change

- **Cause:** The toolchain upgrade merged without a changelog entry and with old version numbers in the docs.
- **Rule:** Before opening a PR, search the Markdown for every version being replaced and add the changelog entry.

## "Predictive UI" means the interface predicts the person

- **Correction:** "this is not a predictive ui. It's helpful, needs to be expanded, but it's not what I asked for".
- **Cause:** The Score spent its design on forecasting a screen for the agent and left predicting the person to a last phase.
- **Rule:** Start a design from the thing named in the request. Restate it in one sentence and check the core of the design does that.

## Predictive means absent until needed

- **Correction:** "Only the things that the user needs should be on the screen at the given time."
- **Cause:** Recomposition was designed as reordering, keeping everything on screen.
- **Rule:** Design presence from need. Do not preserve an element on screen out of caution; give a way to call it back.
