# Code changes the documentation audit found but does not own

The documentation and build files in this repository were audited against the manifesto and corrected. These items are in Kotlin sources, which the documentation pass does not edit. Each says what is wrong, where, and what the replacement should say. Line numbers are as of the commit that introduced this file and will drift; search for the quoted text.

The classification (generative, invariant, binding, accidental) is explained in [TODO item 7](TODO.md#7-final-documentation-audit-against-the-manifesto).

## Accidental absolutes still in KDoc

| Where | Text | Why it is wrong | Replace with |
|---|---|---|---|
| `conveyance-core/.../Grammar.kt:4`, `:10-12` | "Each has exactly one signature. Each signature means only its verb." and "A grammar with exceptions is not a grammar." | Framework §9 and Rules "Consequence motion" already allow motion that is not a consequence's grammar (ambient drift, identity motion, simulation). The KDoc contradicts the documents it implements. | A statement that each verb has one signature in the reference binding, that borrowing a signature for decoration teaches a false rule, and that motion which describes no consequence is outside the grammar. |
| `conveyance-core/.../Gate.kt:12` | "`livesAt` is not optional and never will be." | The invariant is real (a gate without an address is a dead end) but phrased as prophecy. | "`livesAt` is required: a gate that cannot name where it is resolved is a dead end." |
| `conveyance-core/.../Gate.kt:46` | "see the framework spec, §6.2" | That number is the retired 2026-09-02 numbering. The clause is [`access.semantic-layer`](SPEC-CLAUSES.md#access.semantic-layer). | Cite the clause id. |
| `conveyance-core/.../Act.kt:18-19` | factories take "exactly what its verb needs and nothing else" | `Act.send` takes eight parameters. | "Acts are made through verb factories; each takes what its verb needs." |
| `conveyance-core/.../ActState.kt:18` | "Never renders as reduced opacity." | A binding choice stated as a law. Framework §7 forbids a disabled look in the reference binding, which another binding may handle differently. | "The reference binding does not render it with reduced opacity." |
| `conveyance-core/.../Weight.kt:11` | "Weight is derived, never chosen." | A binding choice (no styling parameter is exposed here). | "Weight is derived in the reference binding and is not exposed as a styling parameter." |
| `conveyance-compose/.../Collection.kt:157` | "every channel already carries an assigned meaning" | `Channel.kt` now says its meanings are reference semantics, so this contradicts it. See [`channels.global-assignment`](SPEC-CLAUSES.md#channels.global-assignment). | "Geometry only. Nothing here spends a colour." |

## Retired numbering in KDoc

Cite clause ids from [Clauses](SPEC-CLAUSES.md), not Law numbers.

| Where | Cites | Clause |
|---|---|---|
| `ActState.kt:6`, `Offer.kt:40`, `Offer.kt:80` | Law 1 | [`one-element.identity`](SPEC-CLAUSES.md#one-element.identity) |
| `Places.kt:35`, `Places.kt:172`, `PlacesTest.kt:225` | Law 2 | [`continuity.antecedent`](SPEC-CLAUSES.md#continuity.antecedent) |
| `Offer.kt:63` | "the one Law 4 already requires of any element that can start something" | Wrong as well as retired: no rule requires `Job.Interrupt` of an element that starts something. State only that `Job.Interrupt` names stopping an act's own in-flight work. |

## Behavior

- `conveyance-compose/.../Ghosts.kt:31`: `Residue.windowMillis` calls the deprecated `Reversal.windowMillis(weight)`. Every destruction is `Heavy`, so every residue gets the 30 s window whatever its scope, and an irreversible destruction is not distinguished. `Residue` needs the destroying act (or its scope and inverse) and should call `Reversal.windowMillis(act)`. The core side is done.
- `conveyance-compose/build.gradle.kts:42-45`: the `androidMain` dependency on `androidx.compose.material3` has no import in any Kotlin source (searched `conveyance-compose/src`). Remove it with the `androidx-material3` and `androidxMaterial3` entries in `gradle/libs.versions.toml`, which nothing else uses.

## Build

- A detekt baseline cannot be generated without running Gradle. When `./gradlew detektBaseline` has been run per module, commit the results as `config/detekt/baseline-<module>.xml`; the root build already picks them up.
