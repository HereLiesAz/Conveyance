# Publishing

Where the artifacts go today, how a release is made, and what stands between this repository and Maven Central. What was not run is named at the end.

## What is published

Three modules are published, all under group `com.hereliesaz.conveyance` in the build (JitPack rewrites the group, below):

| Module | Kind | Targets |
|---|---|---|
| `conveyance-core` | Kotlin Multiplatform | Android, desktop JVM, JS, wasmJs |
| `conveyance-score` | Kotlin Multiplatform | Android, desktop JVM, JS, wasmJs, iOS (on macOS) |
| `conveyance-compose` | Compose Multiplatform | Android, desktop JVM, JS, wasmJs |
| `conveyance-auditor` | Plain JVM | JVM |

`conveyance-demo` and `conveyance-demo-android` are applications that show the framework. They are not published and are not part of the default build ([Compatibility](COMPATIBILITY.md#the-demos)).

Every publication carries the same POM metadata, supplied once by the root `build.gradle.kts`: `url`, `licenses` (Apache License 2.0, matching the [`LICENSE`](../LICENSE) file), `developers` and `scm`, plus each module's own `name` and `description`.

## Where they are published

| Channel | What triggers it | Account, signing | State |
|---|---|---|---|
| JitPack | Any git tag, or `main-SNAPSHOT` for the tip of `main`. `jitpack.yml` builds the three modules with `publishToMavenLocal`, tests excluded. A release requests the new tag's POMs so the JitPack build runs then, not on a consumer's first request. | None | Working; the tags in [Compatibility](COMPATIBILITY.md) resolve. |
| GitHub Packages | A release: `Publish multiplatform libraries` (below), from macOS so the iOS klibs are included | The central `HereLiesAz/workflows` token once the workflow is bound there, this repository's `GITHUB_TOKEN` until then; consumers need a token with `read:packages` | No successful run yet: the only run, by hand for `0.5.4` on 2026-12-03, failed installing `platforms;android-37` (fixed: `platforms;android-37.0`), so `0.5.4` is tagged but not on GitHub Packages. |
| Maven Central | Nothing | Needs everything below | Not set up. |

JitPack coordinates take the tag as the version: `com.github.HereLiesAz.Conveyance:conveyance-core:<tag>`, and likewise `conveyance-score`, `conveyance-compose` and `conveyance-auditor`. Because JitPack replaces the group and version with the repository and tag it built, the build's own group and version only show up in a local `publishToMavenLocal` and on GitHub Packages.

The GitHub Packages repository is `https://maven.pkg.github.com/HereLiesAz/Conveyance`. The build only declares it when `-PpublicationVersion` is given, which the workflow does, so a plain local build never sees credentials.

## Versions

`version.properties` is the one place a version lives:

~~~text
version=0.6.1
~~~

The root build reads it for every published module. `conveyance-demo-android` takes its `versionName` from the same value and packs `major.minor.patch` into `versionCode` as `major * 10000 + minor * 100 + patch`. `-PpublicationVersion=` overrides it for one publish run.

A release tag is exactly the version, with no prefix: `0.6.1`. CI refuses a tag that does not match `version.properties`. Tags are never moved, and a version that is already tagged is never published again: a published Maven version is immutable, so a bad upload is fixed by releasing the next number.

## Making a release

A release is run by `.github/workflows/publish-multiplatform.yml`. Nobody tags or dispatches anything by hand. Either:

- **Change the number yourself.** Merge a change to `version=` in `version.properties` into `main`. That push starts the release of the new value.
- **Let the release choose it.** Run `Publish multiplatform libraries` from `main` with `bump` set to `patch`, `minor` or `major`. The release writes the next number to `version.properties` on `main` as a `[skip ci]` commit and releases that commit. `bump: none` releases the file's current value, which is how a failed release is retried.

Either way the release, in order:

1. checks out the release commit on macOS (the only host that builds `conveyance-core`'s iOS klibs);
2. runs the three modules' tests and publishes all of their targets to GitHub Packages under that version;
3. creates the tag, which starts CI for the tag (tests, the tag check, and the demo APK attached to the tag's GitHub release);
4. requests each module's POM for the tag from JitPack and waits until JitPack has built it, failing with the tail of JitPack's build log if it does not.

Nothing is tagged unless the publish succeeded, and nothing is published for a version that already has a tag.

### Where it runs

The release belongs to `HereLiesAz/workflows`, the owner's central workflow repository. That repository runs it with its shared `Maven Package Publish` executor, from the profile it keeps for this file, and reports the result on the triggering commit as the commit status `.github/workflows/publish-multiplatform.yml` (also mirrored as a check run). When the central sync binds the file, it replaces it here with a tracker that carries a `# centralized-by: HereLiesAz/workflows` header and only points at that status; the steps live centrally from then on. Do not edit the file by hand after that: the central catalog admits a workflow by its exact contents, and an edited copy blocks the repository's sync until the change is submitted there.

Until the central side has bound it, the file runs here with this repository's `GITHUB_TOKEN` and does the same, except that it refuses a `bump` (only the central run writes to `main`); change the number by hand instead.

The APK is a debug build, signed by the debug key. No release signing is configured and no keystore is read.

## What stands between this repository and Maven Central

1. **Namespace verification.** Central requires proof of ownership of the group's namespace. The group is `com.hereliesaz.conveyance`, reverse-DNS under `hereliesaz.com`, so there are two paths and they lead to different group IDs:
   - **Domain verification**: if `hereliesaz.com` is controlled and reachable, Central verifies it with a DNS TXT record and the group stays as it is.
   - **GitHub verification**: Central verifies `io.github.hereliesaz` through GitHub OAuth, with no domain. That is a different group from the one the build uses, and from the one every downstream composable set resolves through JitPack. Switching means publishing under two sets of coordinates or updating every consumer.

   Either path needs an account action (a DNS record or an OAuth grant) only the owner can perform.
2. **A Sonatype Central Portal account and a GPG signing key.** Central requires every artifact signed. Both are credentials and are not held by the build or by any agent working on it.

The licence is not a blocker: the `LICENSE` file is Apache 2.0 and the POM says so.

Once those exist, the [Vanniktech Gradle Maven Publish Plugin](https://github.com/vanniktech/gradle-maven-publish-plugin) is the usual way to do this for a Kotlin Multiplatform project: it handles signing, the multi-target publication set and the Central Portal upload. Feed it the key and the token as CI secrets, never committed. It would be added next to JitPack and GitHub Packages, not in place of them: JitPack needs no account and no signing, which is why the downstream libraries use it.

## A gotcha for consumers with more than one Kotlin target

`conveyance-core` and `conveyance-compose`, and each of the five separate composable-set repos (`conveyance-h2g2`, `conveyance-expressive`, `conveyance-liquid`, `conveyance-bacterium`, `conveyance-space`) that depend on them, publish via AGP's split-module KMP layout: JitPack resolves a root artifact (for example `conveyance-compose`) plus separate `-android` and `-desktop` coordinates, joined by Gradle Module Metadata `available-at` redirects rather than classifiers.

That layout has a real Gradle resolution problem for any consumer whose own build configures more than one Kotlin target. Gradle resolves **both** of a dependency's `available-at` targets as real graph nodes, whichever target is being compiled. On a `desktopCompileClasspath`, the `-desktop` split module resolves with a fully attribute-matched variant, but the sibling `-android` split module is also required directly by that classpath and fails, since it correctly has no JVM-platform variant to offer. This is what broke `conveyance-demo`'s own build once it depended on the five composable sets from a project that itself targets both `androidLibrary` and `jvm("desktop")` ([HereLiesAz/Conveyance#38](https://github.com/HereLiesAz/Conveyance/pull/38)), confirmed with `./gradlew :conveyance-demo:dependencyInsight --configuration desktopCompileClasspath --dependency conveyance-h2g2`.

The fix is to exclude, per source set, whichever split coordinate that target will never need:

~~~kotlin
val desktopMain by getting {
    dependencies {
        implementation("com.github.HereLiesAz:conveyance-h2g2:<tag>") {
            exclude(group = "com.github.HereLiesAz.conveyance-h2g2", module = "conveyance-h2g2-android")
        }
    }
}
val androidMain by getting {
    dependencies {
        implementation("com.github.HereLiesAz:conveyance-h2g2:<tag>") {
            exclude(group = "com.github.HereLiesAz.conveyance-h2g2", module = "conveyance-h2g2-desktop")
        }
    }
}
~~~

`conveyance-demo/build.gradle.kts` has a working, generalised version of this for all five sets at once in its `addFiveComposableSets` helper; read it as a template. It also excludes this repository's own artifacts from each set's transitive dependencies, when the project already supplies them, and names both spellings of that group because Gradle compares groups case-sensitively ([Compatibility](COMPATIBILITY.md#what-each-composable-set-was-built-against)).

Anyone consuming more than one split-published library from a project with more than one Kotlin target will hit the same failure and needs the same per-target exclude. It is a property of the split-module layout, not something a Maven Central migration would remove.

## Not verified

None of the following was run when this page was written, because the build could not resolve its dependencies in the environment that wrote it:

- the `Publish multiplatform libraries` workflow, here or centrally: the tag creation, the JitPack wait and the central version bump have not run yet;
- the CI workflow's jobs, the tag-to-release step, and the demo APK upload;
- a JitPack build of the current `main`: `jitpack.yml` is unchanged in what it builds, and the tags in [Compatibility](COMPATIBILITY.md) were seen resolving, not built from this commit.

`./gradlew help --offline`, with and without `-Pconveyance.includeDemo=true`, did configure every project, which checks the build scripts and the version catalog and nothing beyond.
