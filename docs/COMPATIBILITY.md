# Compatibility

The manifesto is implemented by several repositories that release independently. This page says which release of each pairs with which, how their vocabularies line up where the names differ, and what has and has not been checked. It is a table of observed facts with dates, not a promise; where something was not checked it says so.

## The repositories

| Repository | What it is | Uses this repository's artifacts | Latest tag | Notes |
|---|---|---|---|---|
| [Conveyance](https://github.com/HereLiesAz/Conveyance) | The canon (this documentation) and the reference SDK: `conveyance-core`, `conveyance-compose`, `conveyance-auditor` | | `0.5.2` | `version.properties` says `0.5.3`, which is the next release and is not tagged yet. |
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

So four of the five sets were compiled against an SDK two releases older than the current tag, and none against `0.5.3`.

### Profiles

Canon clauses carry a status ([Clauses](SPEC-CLAUSES.md#status-vocabulary)): `canon-normative` for the model, `reference-binding` for a choice these libraries make, `retired`. Each clause also has a scope: `model`, `typography` or `tooling`.

- The model profile is implemented by `conveyance-core` and `conveyance-compose`. `convey` and `convey-web` implement their own vocabulary of the same ideas (grammar, enforcement registries, mechanisms) and are not a binding of this SDK.
- The typography profile (Parts XI and XII of the old numbering, clauses `design.*`, `body.*` and `text.*`) is implemented only by `convey` and `convey-web`. This SDK has none of it.
- The tooling profile (`Conscience`, the auditor) is implemented only here.

A library conforms to a profile by meeting that profile's `canon-normative` clauses; a `reference-binding` clause may be met differently if the difference is stated.

## Weight and ActEmphasis

Three names for related things have been used across the repositories, and two of them are the same idea.

| Where | Name | What it is |
|---|---|---|
| This SDK | `Weight` (`Light`, `Medium`, `Heavy`) | Inertia: how heavy an element's motion feels. **Derived** from consequence class, scope and reversibility, never chosen. |
| This SDK | `ActEmphasis` (`Heroic`, `Primary`, `Secondary`, `Tertiary`, `Supporting`) | The functional hierarchy of Acts on a screen. **Declared**, default `Supporting`; at most one visible `Heroic`, resolved by demoting every contender one rung. |
| `convey` (Kotlin) | `ConveyWeight` (`Hero`, `Primary`, `Secondary`, `Ghost`) | A four-tier visual hierarchy with a quota on `Primary` (`maxPrimary`, default 3). This is canon's emphasis under another name, from before the five-level ladder, and it carries the retired quota. |
| `convey-web` | `weight` (`heroic`, `primary`, `secondary`, `tertiary`, `supporting`) | Canon's `ActEmphasis`, spelled "weight", with the same ladder and demotion and no quota. It matches canon in behavior and differs in name. |

In canon, "weight" means inertia only, and the Act hierarchy is emphasis ([`weight.inertia`](SPEC-CLAUSES.md#weight.inertia), [`emphasis.ladder`](SPEC-CLAUSES.md#emphasis.ladder)). Reading `convey`'s code, the closest translation is:

| `ConveyWeight` | `ActEmphasis` | Where it is not exact |
|---|---|---|
| `Hero` | `Heroic` | `ConveyWeight` reports a second Hero as a violation; canon demotes. |
| `Primary` | `Primary` | `ConveyWeight` caps Primary at `maxPrimary`; canon has no quota ([`emphasis.no-quota`](SPEC-CLAUSES.md#emphasis.no-quota)). |
| `Secondary` | `Secondary` | |
| `Ghost` | `Supporting` | `Ghost` here has nothing to do with the destruction residue canon also calls a Ghost. |

`convey`'s hierarchy is being moved onto `ActEmphasis` naming. As of this writing `ConveyWeight.kt` in `convey` still has the four-tier enum and `maxPrimary`, so the table above describes what is there today; when it changes, `convey`'s own `LIBRARY.md` is the authority and this section should be updated with it.

## The demo, and why it is pinned to tags

`conveyance-demo` and `conveyance-demo-android` show the framework beside the five composable sets and `convey`. They are not part of the default build. Opt in with `-Pconveyance.includeDemo=true`:

~~~text
./gradlew -Pconveyance.includeDemo=true :conveyance-demo:desktopTest :conveyance-demo-android:assembleDebug
~~~

Two reasons the demo is opt-in. The sets depend on this repository's JitPack artifacts, and this repository's demo depends on the sets, so a build that includes the demo needs the network and the sets' health to compile the framework. And a dependency on `main-SNAPSHOT` made the demo build on one day and not the next.

The pins live in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml): `h2g2 = "0.7.6"`, `composableSets = "0.5.1"`, `convey = "0.5.1"`. A tag never changes, so the demo builds the same tomorrow.

**What is not checked.** The sets resolve canon artifacts at `0.5.0` and `0.5.2` (table above), but the demo excludes those and puts this repository's current classes on the classpath instead, so it runs the old sets against new SDK code. A set that calls something changed since its tag can compile and then fail at run time. Nothing has shown the pinned tags link against `0.5.3`: the demo job in CI is non-blocking for that reason, and it should become blocking once one run passes. The pins were chosen because they are the latest tags that resolve on JitPack, not because they were tested against this commit.

### Moving a pin

1. Change the version in `gradle/libs.versions.toml`.
2. Run the command above. Both tasks must pass.
3. Update the tables on this page, with the date.

### Consuming the SDK

From JitPack, a git tag is a version: `com.github.HereLiesAz.Conveyance:conveyance-core:<tag>` (see [Publishing](PUBLISHING.md) for the full set of coordinates and the multi-target caveat). The group's capitalisation differs between the sets' POMs (above); Gradle compares groups case-sensitively, so an exclusion has to name both spellings.
