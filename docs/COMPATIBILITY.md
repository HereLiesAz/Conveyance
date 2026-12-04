# Compatibility

The manifesto is implemented by several repositories that release independently. This page says which release of each pairs with which, how their vocabularies line up where the names differ, and what has and has not been checked. It is a table of observed facts with dates, not a promise; where something was not checked it says so.

## The repositories

| Repository | What it is | Uses this repository's artifacts | Latest tag | Notes |
|---|---|---|---|---|
| [Conveyance](https://github.com/HereLiesAz/Conveyance) | The canon (this documentation) and the reference SDK: `conveyance-core`, `conveyance-compose`, `conveyance-auditor` | | `0.5.6` | `version.properties` says `0.5.6`; merging that line releases it. `0.5.6` adds `Act.crossesNetwork`. |
| [convey](https://github.com/HereLiesAz/convey) | A Compose Multiplatform design system with a WordNet and VerbNet backed kinetic-typography layer | No | `0.5.1` | Written against the 2026-09-02 spec, not against this SDK. Implements the typography profile. |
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

- The model profile is implemented by `conveyance-core` and `conveyance-compose`. `convey` and `convey-web` implement their own vocabulary of the same ideas (grammar, enforcement registries, mechanisms) and are not a binding of this SDK.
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

## The demo, and why it is pinned to tags

`conveyance-demo` and `conveyance-demo-android` show the framework beside the five composable sets and `convey`. They are not part of the default build. Opt in with `-Pconveyance.includeDemo=true`:

~~~text
./gradlew -Pconveyance.includeDemo=true :conveyance-demo:desktopTest :conveyance-demo-android:assembleDebug
~~~

Two reasons the demo is opt-in. The sets depend on this repository's JitPack artifacts, and this repository's demo depends on the sets, so a build that includes the demo needs the network and the sets' health to compile the framework. And a dependency on `main-SNAPSHOT` made the demo build on one day and not the next.

The pins live in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml): `h2g2 = "0.7.6"`, `composableSets = "0.5.1"`, `convey = "0.5.1"`. A tag never changes, so the demo builds the same tomorrow.

**What is not checked.** The sets resolve canon artifacts at `0.5.0` and `0.5.2` (table above), but the demo excludes those and puts this repository's current classes on the classpath instead, so it runs the old sets against new SDK code. A set that calls something changed since its tag can compile and then fail at run time. Nothing has shown the pinned tags link against `0.5.4`: the demo job in CI is non-blocking for that reason, and it should become blocking once one run passes. The pins were chosen because they are the latest tags that resolve on JitPack, not because they were tested against this commit.

### Moving a pin

1. Change the version in `gradle/libs.versions.toml`.
2. Run the command above. Both tasks must pass.
3. Update the tables on this page, with the date.

### Consuming the SDK

From JitPack, a git tag is a version: `com.github.HereLiesAz.Conveyance:conveyance-core:<tag>` (see [Publishing](PUBLISHING.md) for the full set of coordinates and the multi-target caveat). The group's capitalisation differs between the sets' POMs (above); Gradle compares groups case-sensitively, so an exclusion has to name both spellings.
