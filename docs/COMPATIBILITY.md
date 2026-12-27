# Compatibility

The manifesto is implemented by several repositories that release independently. This page says which release of each pairs with which, how their vocabularies line up where the names differ, and what has and has not been checked. It is a table of observed facts with dates, not a promise; where something was not checked it says so.

## The repositories

| Repository | What it is | Uses this repository's artifacts | Latest tag | Notes |
|---|---|---|---|---|
| [Conveyance](https://github.com/HereLiesAz/Conveyance) | The canon (this documentation) and the reference SDK: `conveyance-core`, `conveyance-score`, `conveyance-compose`, `conveyance-auditor` | | `0.7.0` | `version.properties` says `0.7.0`; merging that line releases it. `0.7.0` adds `conveyance-score`. `0.6.0` onward is built with Kotlin 2.5.0: wasmJs and iOS consumers need 2.5.0 or newer. |
| [convey](https://github.com/HereLiesAz/convey) | A Compose Multiplatform design system with a WordNet and VerbNet backed kinetic-typography layer | `conveyance-core` only | `0.5.1` | Its `main` depends on `conveyance-core` `0.6.1` for the `Act` model (`ConveyAct`); the `0.5.1` tag predates that and was written against the 2026-09-02 spec. Not on `conveyance-compose`. Implements the typography profile. |
| [convey-web](https://github.com/HereLiesAz/convey-web) | The same ideas as native Web Components, in TypeScript | No | `0.5.1` | `package.json` says `0.1.0`; the tag and the file disagree. Implements the typography profile. |
| `conveyance-h2g2` | A composable set | Yes | `0.7.6` | Its own release line. |
| `conveyance-expressive`, `-liquid`, `-bacterium`, `-space` | Composable sets | Yes | `0.5.1` each | |

Every tag in the table resolves on JitPack, checked on 2026-12-02. "Latest tag" is a snapshot of that day.

### What each composable set was built against

Read from the published POMs on JitPack on 2026-12-02, not from the repositories' own build files.

| Set | Tag | Resolves `conveyance-core` and `conveyance-compose` at |
|---|---|---|
| `conveyance-h2g2` | `0.7.6` | `0.5.2` (group `com.github.HereLiesAz.conveyance`, lower case) |
| `conveyance-expressive` | `0.5.1` | `0.5.0` (group `com.github.HereLiesAz.Conveyance`) |
| `conveyance-liquid` | `0.5.1` | `0.5.0` |
| `conveyance-bacterium` | `0.5.1` | `0.5.0` |
| `conveyance-space` | `0.5.1` | `0.5.0` |

So four of the five sets were compiled against an SDK two releases older than the current tag, and none against `0.5.4`.

### Profiles

Canon clauses carry a status ([Clauses](SPEC-CLAUSES.md#status-vocabulary)): `canon-normative` for the model, `reference-binding` for a choice these libraries make, `retired`. Each clause also has a scope: `model`, `typography` or `tooling`.

- The model profile is implemented by `conveyance-core` and `conveyance-compose`. `convey` and `convey-web` implement their own vocabulary of the same ideas (grammar, enforcement registries, mechanisms) and are not bindings of this SDK; `convey`'s `main` reads `conveyance-core`'s `Act` model, and `convey-web` ports it.
- The typography profile (Parts XI and XII of the old numbering, clauses `design.*`, `body.*` and `text.*`) is implemented only by `convey` and `convey-web`. This SDK has none of it.
- The tooling profile (`Conscience`, the auditor) is implemented only here.

A library conforms to a profile by meeting that profile's `canon-normative` clauses; a `reference-binding` clause may be met differently if the difference is stated.

## Weight and ActEmphasis

Two ideas share the name "weight" across the repositories.

| Where | Name | What it is |
|---|---|---|
| This SDK | `Weight` (`Light`, `Medium`, `Heavy`) | Inertia: how heavy an element's motion feels. **Derived** from consequence class, scope and reversibility, never chosen. |
| This SDK | `ActEmphasis` (`Heroic`, `Primary`, `Secondary`, `Tertiary`, `Supporting`) | The functional hierarchy of Acts on a screen. **Declared**, default `Supporting`; at most one visible `Heroic`, resolved by demoting every contender one rung. |
| `convey` (Kotlin) | `ConveyWeight` (`Heroic`, `Primary`, `Secondary`, `Tertiary`, `Supporting`) | Canon's `ActEmphasis` under another name: the same ladder, demotion and declared/resolved split (`declaredWeight`/`resolvedWeight`), no quota. `Hero` and `Ghost` survive only as deprecated aliases for `Heroic` and `Supporting`, and `maxPrimaryWeight` only on a deprecated `ConveySystem` overload that ignores it. |
| `convey-web` | `weight` (`heroic`, `primary`, `secondary`, `tertiary`, `supporting`) | The same, spelled in lower case, with `declaredWeight`/`resolvedWeight`. |

In canon, "weight" means inertia only, and the Act hierarchy is emphasis ([`weight.inertia`](SPEC-CLAUSES.md#weight.inertia), [`emphasis.ladder`](SPEC-CLAUSES.md#emphasis.ladder)). The three emphasis implementations differ in how a contested `Heroic` is reported, not in how it resolves:

| | Who counts | How a contest is reported |
|---|---|---|
| This SDK | Visible Acts in an `AuditFrame`, by Act rather than by element | A `HeroOfTheHill` `Warning` from `Conscience.audit`; nothing throws. |
| `convey` | Elements placed on screen with a non-empty area, per `ConveySystem` | Once per contest, after it outlasts `ConveyWeightRegistry.SETTLE_MILLIS`, through `ConveySystem(onViolation = ...)` or the platform log. It throws `ConveyViolationException` only under `ConveySystem(strict = true)`. |
| `convey-web` | Every registered element, per `<convey-system>` | A thrown `ConveyViolationError` at registration while `enforce` is on (the default); none when it is off. |

## The demos

There are two demos, and neither runs the other's code.

**`conveyance-demo` and `conveyance-demo-android`, in this repository.** One product built from `conveyance-compose` alone: a camera roll and three people to hand photographs to (see [`conveyance-demo/README.md`](../conveyance-demo/README.md)). It does not depend on `convey`, `convey-web` or any composable set, so it resolves from this build and nothing it shows rests on a third-party artifact. It is still not part of the default build. Opt in with `-Pconveyance.includeDemo=true`:

~~~text
./gradlew -Pconveyance.includeDemo=true :conveyance-demo:desktopTest :conveyance-demo-android:assembleDebug
~~~

CI runs that command in the `demo` job of `.github/workflows/android-ci.yml`, which is non-blocking (`continue-on-error`). It stays non-blocking until the job has compiled and its `DemoAudit` tests have run on CI ([TODO](TODO.md)). There are no version pins to move: `gradle/libs.versions.toml` holds the toolchain only.

**convey-web's page, in [convey-web](https://github.com/HereLiesAz/convey-web).** A message composer, black on black, built from convey-web's own custom elements: Send is a `<convey-offer>` built from a `send` Act with the page's only Heroic emphasis, a gate escorts a press with no recipient to the `To` field, and a sent message can be recalled into a residue in place. It is published at <https://hereliesaz.github.io/convey-web/> by that repository's `pages.yml`. It does not use this SDK's artifacts, and it shares no code with `conveyance-demo`.

### Consuming the SDK

From JitPack, a git tag is a version: `com.github.HereLiesAz.Conveyance:conveyance-core:<tag>` (see [Publishing](PUBLISHING.md) for the full set of coordinates and the multi-target caveat). The group's capitalisation differs between the sets' POMs (above); Gradle compares groups case-sensitively, so an exclusion has to name both spellings.
