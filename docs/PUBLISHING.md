# Publishing

Where the artifacts go today, how a release is made, and what stands between this repository and Maven Central. What was not run is named at the end.

## What is published

Three modules are published, all under group `com.hereliesaz.conveyance` in the build (JitPack rewrites the group, below):

| Module | Kind | Targets |
|---|---|---|
| `conveyance-core` | Kotlin Multiplatform | Android, desktop JVM, JS, wasmJs |
| `conveyance-compose` | Compose Multiplatform | Android, desktop JVM, JS, wasmJs |
| `conveyance-auditor` | Plain JVM | JVM |

`conveyance-demo` and `conveyance-demo-android` are applications that show the framework. They are not published and are not part of the default build ([Compatibility](COMPATIBILITY.md#the-demo-and-why-it-is-pinned-to-tags)).

Every publication carries the same POM metadata, supplied once by the root `build.gradle.kts`: `url`, `licenses` (Apache License 2.0, matching the [`LICENSE`](../LICENSE) file), `developers` and `scm`, plus each module's own `name` and `description`.

## Where they are published

| Channel | What triggers it | Account, signing | State |
|---|---|---|---|
| JitPack | Any git tag, or `main-SNAPSHOT` for the tip of `main`. `jitpack.yml` builds the three modules with `publishToMavenLocal`, tests excluded. | None | Working; the tags in [Compatibility](COMPATIBILITY.md) resolve. |
| GitHub Packages | The `Publish multiplatform libraries` workflow, run by hand from `main` or from a release tag | The workflow's own `GITHUB_TOKEN`; consumers need a token with `read:packages` | Defined; this page does not record a run of it. |
| Maven Central | Nothing | Needs everything below | Not set up. |

JitPack coordinates take the tag as the version: `com.github.HereLiesAz.Conveyance:conveyance-core:<tag>`, and likewise `conveyance-compose` and `conveyance-auditor`. Because JitPack replaces the group and version with the repository and tag it built, the build's own group and version only show up in a local `publishToMavenLocal` and on GitHub Packages.

The GitHub Packages repository is `https://maven.pkg.github.com/HereLiesAz/Conveyance`. The build only declares it when `-PpublicationVersion` is given, which the workflow does, so a plain local build never sees credentials.

## Versions

`version.properties` is the one place a version lives:

~~~text
version=0.5.4
~~~

The root build reads it for every published module. `conveyance-demo-android` takes its `versionName` from the same value and packs `major.minor.patch` into `versionCode` as `major * 10000 + minor * 100 + patch`. `-PpublicationVersion=` overrides it for one publish run. Nothing rewrites the file: a release is a commit that changes that line, so the number is a decision a person made.

A release tag is exactly the version, with no prefix: `0.5.4`. CI refuses a tag that does not match `version.properties`, and so does the publish workflow.

## Making a release

1. Change `version=` in `version.properties` and merge it to `main`.
2. Tag that commit with the same value, for example `git tag 0.5.4 && git push origin 0.5.4`. JitPack builds on first request for the tag.
3. The CI run for the tag runs the tests, checks the tag against `version.properties`, and, when the demo builds, attaches `conveyance-demo-<version>-debug.apk` to the GitHub release for that tag, creating the release if there is none. Tags are never moved and there is no rolling "latest" release.
4. To publish to GitHub Packages as well, run `Publish multiplatform libraries` from the tag. Leave `version` empty to publish the file's value. A published Maven version is not to be overwritten; if an upload was bad, publish a new number.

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

- the `Publish multiplatform libraries` workflow, including the new `conveyance-auditor` publish task and the tag and version check;
- the CI workflow's jobs, the tag-to-release step, and the demo APK upload;
- a JitPack build of the current `main`: `jitpack.yml` is unchanged in what it builds, and the tags in [Compatibility](COMPATIBILITY.md) were seen resolving, not built from this commit.

`./gradlew help --offline`, with and without `-Pconveyance.includeDemo=true`, did configure every project, which checks the build scripts and the version catalog and nothing beyond.
