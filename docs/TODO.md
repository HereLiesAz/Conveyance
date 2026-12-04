# Conveyance TODO

This is the finite cleanup and strengthening pass that remains after the current philosophy/core-semantics work. The manifesto remains canon; this list exists to keep implementation and documentation aligned with it.

## Current principle

> An element is defined by what it does.
> An Act is ranked by what it does for the interaction.
> Neither is defined by what somebody hoped it would be.

May our elements be worthy people indeed.

## Framework completion pass

### 1. Heroic hierarchy cleanup

- [x] Replace the old `HeroicSaturation` concept with `HeroOfTheHill`.
- [x] Keep Act emphasis declarative and functional: `Heroic → Primary → Secondary → Tertiary → Supporting`.
- [x] Resolve presentation from the visible Act set without mutating the Act, Employment, or UI state.
- [x] When two or more visible Acts declare `Heroic`, demote the presented Act hierarchy one rung.
- [x] Keep the boundary explicit: this hierarchy belongs to Acts and their function in the interaction, not Employment, element rank, or screen state.

### 2. Remove stale Heroic/no-quota documentation

- [x] Update `RULES-AND-OPTOUTS.md`.
- [x] Update `CONVEYANCE-FRAMEWORK.md`.
- [x] Update `GETTING-STARTED.md`.
- [x] Update the core README.
- [x] Update the Compose README.
- [x] Use the document-outline model consistently: Heroic as the singular title, then Primary/H1, Secondary/H2, Tertiary/H3, Supporting as the floor.

### 3. Test the actual demotion ladder

- [x] One Heroic leaves the declared hierarchy unchanged.
- [x] `Heroic → Primary` under competing Heroics.
- [x] `Primary → Secondary`.
- [x] `Secondary → Tertiary`.
- [x] `Tertiary → Supporting`.
- [x] `Supporting → Supporting`.
- [x] Prove that resolution does not mutate the declared Act emphasis.

### 4. Make resolved Act emphasis usable in Compose

- [x] Expose screen-relative resolved emphasis through the Compose runtime.
- [x] Verify there is no framework styling path that reads raw `act.emphasis` directly instead of going through resolution when screen-relative presentation is required.
- [x] As shipped expressive composables/themes begin mapping emphasis to presentation, make that mapping consume resolved emphasis by construction rather than by convention. `Offer` resolves the level and hands it to the control as `ActScope.emphasis`, the only emphasis the scope carries; `declaredEmphasis` and `resolvedEmphasis()` remain only as deprecated aliases. `CensusTest` checks that a control presents the demoted level while a second Heroic is in view and the declared one once it leaves. Still reachable: `ActScope.act.emphasis`, because `act` stays public for the composable sets that read the Act; presenting it is a convention violation, not something the type prevents.

### 5. Deepen dynamic linter object mapping

- [x] Insert a semantic layer between raw jobs and SDK component names.
- [x] Derive behavioral roles such as `ActionSource`, `ProgressReporter`, `CompletionReporter`, `Interruptible`, `StatusReporter`, `IdentityCarrier`, `GateResolver`, `Destination`, `Locator`, `Navigator`, and `GroupContainer`.
- [x] Derive `Destination` from actual Act consequence targets rather than naming heuristics.
- [x] Derive `Job.Receive` when an Element is genuinely the target of an Act.
- [x] Prevent `Offer` recommendations from collapsing two distinct offered Acts into one lifecycle.
- [x] Preserve provable Act lifecycle membership in `AuditElement`.
- [x] Infer lifecycle membership automatically for named fragments composed inside an `Offer`/`ActScope`; do not add a redundant `forAct = ...` parameter.
- [x] Require proven shared lifecycle evidence before recommending fragmented progress/completion/interrupt fragments as one `Offer`.
- [ ] Learn more provable Act-to-fragment relationships for detached reporters when the runtime can genuinely observe them.
- [ ] Add stronger relational recipes beyond simple role-set matching where the graph can prove identity, target, gate, containment, or lifecycle relationships.

### 6. Build out the SDK capability catalog

`Offer`, `Form`, `Collection`, and `Places` are only the beginning. Each Conveyance construction should describe the behaviors and relations it genuinely subsumes so recommendations come from the SDK itself rather than linter folklore.

- [ ] Expand the recipe/catalog coverage to the rest of the shipped Conveyance composables.
- [ ] Keep recipes semantic: observed capabilities → behavioral pattern → available SDK construction.
- [ ] Encode relational requirements where a construction depends on one identity/lifecycle rather than merely a union of jobs.
- [ ] Keep custom/legacy raw-job recipes possible without letting them weaken the standard semantic recipes.

### 7. Final documentation audit against the manifesto

The audit was done as one pass rather than another wholesale rewrite: search for prescriptive language such as `exactly`, `only`, `never`, `must`, quotas, fixed channel meanings, and similar absolute claims, then classify each occurrence as one of:

- **generative**: a rule that provokes invention, with a named exception;
- **invariant**: a model invariant, whose violation makes the model incoherent;
- **binding**: a reference-binding choice that another binding may make differently;
- **accidental**: authoritarianism nobody chose. Delete these.

- [x] Search and classify (table below).
- [x] Delete the accidental absolutes in the documents this repository owns (README, framework, rules, getting started).
- [ ] Delete the accidental absolutes in the Kotlin sources and KDoc. Handed to the core and compose owners, listed in [`HANDOFFS-C3.md`](HANDOFFS-C3.md). Tick this when each row marked "code" below is resolved.

| Location | Absolute | Class | Status |
|---|---|---|---|
| Framework §11, Rules "Act emphasis", Appendix B | at most one Heroic | invariant | kept; the justification is now stated as an outline analogy rather than the HTML5 algorithm, and the visibility dependence is documented |
| Rules "Act emphasis" | demote the whole screen one rung | binding | kept; the floor behavior (Tertiary and Supporting both resolve to Supporting) is now documented |
| Framework §5, Rules "Employment", `Job.kt` | at least four jobs | generative | kept; documented as an underived creative constraint; the unverified-declaration gap is documented (see "Open" below) |
| Rules "Employment" | "not a quota" | accidental (it is a numeric minimum) | docs fixed |
| `Surface.kt` `Label` denylist | words rejected at construction | accidental | fixed in code: `Label` now refuses instruction forms, not words, and `Content` is the named opt-out |
| README | "A confirmation dialog is not safety" | accidental (conflicts with `destroyIrreversibly`) | docs fixed |
| `Reversal.kt` header | "there is no confirmation dialog and there cannot be one" | accidental (same conflict) | fixed in code; windows are keyed by scope and 0 when irreversible |
| README | "A grammar with exceptions is not a grammar" | accidental (Framework §9 and Rules "Consequence motion" had already walked it back) | docs fixed |
| `Grammar.kt` header | "means only its verb" | accidental (same) | code |
| README | shape focuses, tones rank | accidental | docs fixed |
| README | "You have no business handling words" | accidental (contradicted `Label` and the Twain rules) | docs fixed |
| `Gate.kt` header | "livesAt ... not optional and never will be" | invariant, phrased as prophecy | code |
| Framework §7 | no disabled look | binding | kept |
| `ActState.kt` | "Never renders as reduced opacity" | binding | code (phrase as the reference binding's choice) |
| `Channel.kt`, `Collection.kt` | twelve channels mapped one-to-one, "every channel already carries an assigned meaning" | binding, stated as a constitution, with no override hook | docs fixed; `Channel.kt` now says reference semantics; `Collection.kt:157` still says "every channel already carries an assigned meaning" (handoff). See [`channels.global-assignment`](SPEC-CLAUSES.md#channels.global-assignment) |
| `Weight.kt` | weight "derived, never chosen" | binding | code |
| `Act.kt` | factories take "exactly what its verb needs and nothing else" | accidental (`send` takes eight parameters) | code |
| `Practice.kt` | Tell owed "exactly once ... never again" | generative | kept |
| Rules "Destruction", `Act.kt` | `destroy` requires an inverse | generative, with a named opt-out | kept |
| Framework §6, Rules "Continuity of place" | no root quota | generative (an anti-absolute) | kept |
| Rules "Destruction" | "Ghost means one thing only" | invariant | kept |
| `Place.from` required for entered places | | generative, with a named opt-out (`Place.root`) | kept |

#### Open, found by the same audit

These are claims the documents used to make that the code does not back. They are now stated honestly in the documents; each stays open until the code catches up.

- [x] Declaring a job the graph derives is no longer required: `Modifier.element(id, jobs = ...)` takes only the jobs the framework cannot see, ignores derivable ones, and the registry adds the derived ones (`foundation.derive`). `Offer` is credited with Report, Progress and Confirm by construction.
- [ ] A declared job is credited without evidence. Verify declared `Progress`, `Confirm` and `Interrupt` against the rendered element, or flag them as unverified in the finding.
- [ ] Conscience gates no required build. Only `conveyance-demo`'s `DemoAudit` asserts no `Error` findings, in the opt-in, non-blocking demo job. Conscience emits proven Errors as well as Warnings, and `Conscience.blocks()` says whether any Error exists; decide whether a product or this build should fail on it and wire it (see [Framework §12](CONVEYANCE-FRAMEWORK.md#12-conscience-is-a-design-critic-with-runtime-evidence)).
- [ ] Accessibility in the Compose binding is partial. `Speech.kt` derives the words; `Offer`, `Form`, the residue and escorted elements emit semantics; an Escort moves focus; platform reduced motion is read once per composition on Android, JS and wasm (not on desktop). Focus does not follow an entered place, and a new residue is not focused. See [`access.semantic-layer`](SPEC-CLAUSES.md#access.semantic-layer).
- [ ] `Channel` is a fixed enum with no override hook, and nothing audits channel use; Rules "Visual channels" is guidance, not enforcement.
- [ ] The downstream libraries still cite the 2026-09-02 spec by Law, Part and section number and still enforce retired clauses (`ambientBudget`, Primary quota). The citation list is in [Clauses](SPEC-CLAUSES.md#citations-found-in-the-downstream-repositories).
- [ ] The `:conveyance-demo*` build is opt-in (`-Pconveyance.includeDemo=true`) and its CI job is non-blocking. The demo no longer depends on the composable-set libraries or `convey`; it uses only `:conveyance-compose`. Make the job blocking once it has compiled and its `DemoAudit` tests have run on CI. See [Compatibility](COMPATIBILITY.md).
- [x] The Compose binding's `Residue` sizes its window from the destroying act (`Reversal.windowMillis(act)` in `Ghosts.leave`), so a residue's window follows its scope.
- [ ] No Gradle task, workflow or baseline has been run against these build changes (detekt over `src/commonMain`, `dokkaGenerate`, the CI jobs). The first run is the verification.

## After this pass

When the items above are complete, treat the framework philosophy/core-semantics pass as complete and return to richer implementation work:

- [ ] richer Conscience inference;
- [ ] stronger relational findings;
- [ ] more precise composable replacement recommendations;
- [ ] runtime evidence that lets the linter learn more truth without guessing.
