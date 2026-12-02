# Conveyance clauses

**The citable form of the Conveyance spec: every rule the three repositories point at, under an id that does not move.**

[`CONVEYANCE-FRAMEWORK.md`](CONVEYANCE-FRAMEWORK.md) explains the model and is rewritten when the thinking improves. [`RULES-AND-OPTOUTS.md`](RULES-AND-OPTOUTS.md) is what Conscience links to. This file is the third thing: a ledger. Code, KDoc, TSDoc and tests cite a clause by id, the way a legal text cites an article, and a clause keeps its id for as long as it keeps its meaning. When a clause is withdrawn it stays here, marked retired, with the reason, so an old citation still lands somewhere honest.

Most of this text was restored from the 2026-09-02 spec (commit `27339e6`, `docs/CONVEYANCE-FRAMEWORK.md`, 859 lines: five Laws, Parts I to XII), which was replaced wholesale on 2026-09-07 (commit `08db421`). The downstream libraries [`convey`](https://github.com/HereLiesAz/convey) and [`convey-web`](https://github.com/HereLiesAz/convey-web) were written against the old spec and still cite it by Part and section number. Where the old spec and the current framework disagree, **the current framework wins**, and the clause says what changed.

---

## How to cite

- **By id.** `docs/SPEC-CLAUSES.md#employment.four-jobs`. Ids are lowercase `area.name`, written exactly as shown in the headings below. Cite the id, never a line number.
- **Do not cite old section numbers against the current framework.** The old spec and the rewritten [`CONVEYANCE-FRAMEWORK.md`](CONVEYANCE-FRAMEWORK.md) both number their sections, and the numbers mean different things now. "§11" was the Design Block; today it is Act emphasis. "§6" was Teaching Without Instruction; today it is Continuity. "Appendix C" was the amendments; today it is the job list. A citation of the form `Law n`, `Part N` or `§N.M` predates the rewrite and is resolved by the [citation map](#citation-map) below, not by opening the framework document.
- **Clause ids are the stable surface for tooling.** A conformance suite can attach test vectors to an id without caring where the prose lives. Ids are never reused for a different rule.

## Status vocabulary

Every clause carries exactly one status. The status is an honest claim about who is bound, not a measure of how much anyone likes the clause.

| Status | Meaning |
|---|---|
| **canon-normative** | Part of the Conveyance model. An implementation that says it implements Conveyance honours it, or says in its own documentation which clause it does not and why. Changing it is a change to canon. |
| **reference-binding** | A choice the reference implementations make (this repository's SDK, `convey`, `convey-web`), or a feature profile (typography, tooling) that they implement. Another binding may choose differently without being non-conformant, and should say so. Not a statement about nature; a statement about these libraries. |
| **retired** | Existed in the 2026-09-02 spec and is no longer canon. Kept so old citations resolve, with the reason it went and what replaced it. Code that still enforces a retired clause is carrying a rule canon withdrew. |

Each clause also has a **scope**: `model` (the Act model), `grammar` (motion), `typography`, `tooling` (Conscience, auditor, build), or `guidance`.

---

## Index

| Id | Status | Scope | Old reference | Current home, or replaced by |
|---|---|---|---|---|
| [`foundation.two-sided`](#foundation.two-sided) | canon-normative | model | §0, "The Two-Sided Rule" | Framework §1 |
| [`foundation.derive`](#foundation.derive) | canon-normative | model | §0, second half of the Two-Sided Rule | Framework §1 |
| [`foundation.affordance-premise`](#foundation.affordance-premise) | canon-normative | model | §0, "The design premise" | Framework §2 |
| [`foundation.rule-standard`](#foundation.rule-standard) | canon-normative | model | none | Framework §15, Rules "The meta-rule" |
| [`twain.mechanisms`](#twain.mechanisms) | canon-normative | guidance | Part I, "The rules are Twain's" | README, "Twain's Rules of Writing" |
| [`one-element.identity`](#one-element.identity) | canon-normative | model | Law 1 | Framework §4; Rules "One Element" |
| [`one-element.per-element`](#one-element.per-element) | canon-normative | model | Appendix C.3 | Framework §4 |
| [`one-element.durable-process`](#one-element.durable-process) | canon-normative | model | none | Framework §4, Rules "One Element" |
| [`continuity.antecedent`](#continuity.antecedent) | canon-normative | model | Law 2, §2.3 | Framework §6; Rules "Continuity of place" |
| [`continuity.root`](#continuity.root) | canon-normative | model | §2.3, `Place.Root` | Framework §6; Rules "Continuity of place" |
| [`continuity.root-budget`](#continuity.root-budget) | retired | model | §2.3 | [`continuity.root`](#continuity.root) |
| [`grammar.exclusivity`](#grammar.exclusivity) | canon-normative | grammar | Law 3, §3.1 | Framework §9; Rules "Consequence motion" |
| [`grammar.signature-structural`](#grammar.signature-structural) | canon-normative | grammar | §3 preamble, Law 3 | `Signature` in core |
| [`grammar.no-local-timing`](#grammar.no-local-timing) | reference-binding | grammar | Law 3 | `Offer` takes no animation parameter |
| [`grammar.verbs`](#grammar.verbs) | canon-normative | grammar | Part III table, "Plus one non-verb" | Framework §9; `Verb`, `Grammar` in core |
| [`grammar.truthful-retarget`](#grammar.truthful-retarget) | canon-normative | grammar | none | Framework §9 |
| [`grammar.reduced`](#grammar.reduced) | canon-normative | grammar | §3.3 | `Signature.reduced()` in core |
| [`weight.inertia`](#weight.inertia) | canon-normative | model | §2.1 | `Weight` in core |
| [`employment.four-jobs`](#employment.four-jobs) | canon-normative | model | Law 4 | Framework §5; Rules "Employment" |
| [`employment.jobs`](#employment.jobs) | canon-normative | model | §4.3 | Framework Appendix C; `Job` in core |
| [`employment.derivation`](#employment.derivation) | canon-normative | model | §7.1 | Rules "Employment" |
| [`employment.ambient`](#employment.ambient) | canon-normative | model | §4.3 | Framework §5; Rules "Employment" |
| [`employment.ambient-budget`](#employment.ambient-budget) | retired | model | §4.3 | [`employment.ambient`](#employment.ambient) |
| [`benefit.principle`](#benefit.principle) | canon-normative | model | Law 5 | Framework §§7, 8; Rules "Gates", "Destruction" |
| [`gate.gated-vs-dead`](#gate.gated-vs-dead) | canon-normative | model | Law 5 | Framework §7 |
| [`lexicon.nouns`](#lexicon.nouns) | canon-normative | model | Part II | Framework §3, Appendix A |
| [`act.states`](#act.states) | canon-normative | model | §2.1 | Framework §4; `ActState` in core |
| [`act.consequence-required`](#act.consequence-required) | canon-normative | model | §2.1, §2.4 | Framework §§2, 3; `Consequence` in core |
| [`reversibility.inverse`](#reversibility.inverse) | canon-normative | model | §2.1 | Framework §8; Rules "Destruction" |
| [`reversibility.irreversible-opt-out`](#reversibility.irreversible-opt-out) | canon-normative | model | none | Framework §8; `Act.destroyIrreversibly` |
| [`gate.address`](#gate.address) | canon-normative | model | §2.2 | Framework §7; Rules "Gates" |
| [`place.from-or-root`](#place.from-or-root) | canon-normative | model | §2.3 | Framework §6; `Place` in core |
| [`keystone.budget`](#keystone.budget) | retired | model | §2.5, §7 audit 7, Appendix A | [`emphasis.ladder`](#emphasis.ladder),... |
| [`emphasis.ladder`](#emphasis.ladder) | canon-normative | model | none | Framework §11, Appendix B |
| [`emphasis.hero-of-the-hill`](#emphasis.hero-of-the-hill) | canon-normative | model | none | Framework §11; Rules "Act emphasis" |
| [`emphasis.declared-vs-resolved`](#emphasis.declared-vs-resolved) | canon-normative | model | none | Framework §§2, 11 |
| [`emphasis.no-quota`](#emphasis.no-quota) | canon-normative | model | replaces §4.1 "one primary per surface" and audit 6 | Framework §14 |
| [`channels.learned-language`](#channels.learned-language) | canon-normative | model | none | Framework §10; Rules "Visual channels" |
| [`channels.inconsistency-doing-work`](#channels.inconsistency-doing-work) | canon-normative | model | none | Framework §10 |
| [`channels.reference-map`](#channels.reference-map) | reference-binding | model | §4.1 | `Channel`, `Meaning` in core |
| [`channels.elevation-reversibility`](#channels.elevation-reversibility) | reference-binding | model | §4.1 | `Channel.Elevation` carries `Reversibility` |
| [`channels.opacity-transition`](#channels.opacity-transition) | reference-binding | model | §4.1 | `Channel.Opacity` carries `TransitionOnly` |
| [`channels.global-assignment`](#channels.global-assignment) | retired | model | Part IV, §4.1 | [`channels.learned-language`](#channels.learned-language) |
| [`channels.hue-rank`](#channels.hue-rank) | retired | model | §4.1 | [`emphasis.ladder`](#emphasis.ladder) |
| [`text.act-decoration`](#text.act-decoration) | reference-binding | typography | §4.2 | implemented by `convey` (`ConveyActText`) and `convey-web`... |
| [`text.animation-offered`](#text.animation-offered) | reference-binding | typography | §4.2, final paragraph | `convey` `ConveyDesign` per-line `motion`; `convey-web`... |
| [`chrome.names-not-instructions`](#chrome.names-not-instructions) | reference-binding | model | §6.1 | `Label` in core; Rules "Trusting chrome" |
| [`chrome.four-word-rule`](#chrome.four-word-rule) | retired | model | §6.1 | [`chrome.names-not-instructions`](#chrome.names-not-instructions) |
| [`access.semantic-layer`](#access.semantic-layer) | canon-normative | model | §6.2 | Rules "Visual channels" ("Accessibility requirements still... |
| [`behavior.tell`](#behavior.tell) | canon-normative | model | §5.1 | `Practice.owesTell`; `Modifier.tell` in Compose |
| [`behavior.tell-budget`](#behavior.tell-budget) | retired | model | §5.1 | [`behavior.tell`](#behavior.tell) |
| [`behavior.escort`](#behavior.escort) | canon-normative | model | §5.2 | Framework §7; `Route`, `Offer` |
| [`behavior.ghost`](#behavior.ghost) | canon-normative | model | §5.3 | Rules "Destruction"; `Ghosts`, `Residue` in Compose |
| [`behavior.ghost-window`](#behavior.ghost-window) | reference-binding | model | §2.1, §5.3 | `Reversal.windowMillis`, `Reversal.Windows` |
| [`behavior.migration`](#behavior.migration) | reference-binding | model | §5.4 | `Collection` in Compose; `ConveyMigration`; `<convey-migration>` |
| [`behavior.yield`](#behavior.yield) | canon-normative | model | §5.5, Appendix C.4 | `Verb.Yield`, `Modifier.yielding` |
| [`behavior.first-move`](#behavior.first-move) | retired | model | §5.6 | none |
| [`practice.decay`](#practice.decay) | canon-normative | model | §6.3 | `Practice`, `Ceremony` in core |
| [`practice.thresholds`](#practice.thresholds) | reference-binding | model | §6.3 | core `Practice` (stepped); `convey` and `convey-web` (continuous) |
| [`conscience.tiers`](#conscience.tiers) | canon-normative | tooling | Appendix C.1 | `Severity`, `Evidence`, `Finding.witness`, `Conscience.blocks` in... |
| [`conscience.relational`](#conscience.relational) | canon-normative | tooling | none | Framework §12; Rules "Dynamic Conscience recommendations" |
| [`conscience.reasons-not-switches`](#conscience.reasons-not-switches) | canon-normative | tooling | §7 | Framework §§5, 15 |
| [`conscience.audits`](#conscience.audits) | reference-binding | tooling | §7 audit table | `Audit`, `Census`, `Label`, the auditor |
| [`conscience.primary-contention`](#conscience.primary-contention) | retired | tooling | §7 audit 6, §4.1 | [`emphasis.hero-of-the-hill`](#emphasis.hero-of-the-hill) |
| [`census.chrome-per-act`](#census.chrome-per-act) | canon-normative | tooling | §7.1 | `Census` in core |
| [`judge.naive-viewer`](#judge.naive-viewer) | reference-binding | tooling | §7.2 | `conveyance-auditor` |
| [`judge.unreachable-is-not-clean`](#judge.unreachable-is-not-clean) | canon-normative | tooling | §7.2 | `conveyance-auditor` |
| [`syllables.pronounced`](#syllables.pronounced) | reference-binding | tooling | §7.3 | `config/detekt/detekt.yml` |
| [`absent.vocabulary`](#absent.vocabulary) | reference-binding | model | Part VIII | `Offer`, `Act`, `Gate` |
| [`test.prediction`](#test.prediction) | canon-normative | guidance | §9.3 | `conveyance-auditor`; demo gallery |
| [`test.necessary-detail`](#test.necessary-detail) | canon-normative | guidance | §7 audit 11, Appendix A | `conveyance-auditor` |
| [`limits.where-hard`](#limits.where-hard) | canon-normative | guidance | Part X | none (restored) |
| [`portability.spatial-normative`](#portability.spatial-normative) | canon-normative | grammar | Part X | `Signature` in core |
| [`haptics.voices`](#haptics.voices) | reference-binding | model | Appendix C.2 | `HapticVoice` in core |
| [`design.premise`](#design.premise) | reference-binding | typography | §11.1 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.scale`](#design.scale) | reference-binding | typography | §11.2 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.ink-score`](#design.ink-score) | reference-binding | typography | §11.3 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.solve-modes`](#design.solve-modes) | reference-binding | typography | §11.4 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.column-inheritance`](#design.column-inheritance) | reference-binding | typography | §11.5 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.mirror-fallback`](#design.mirror-fallback) | reference-binding | typography | §11.6 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.cross-block`](#design.cross-block) | reference-binding | typography | §11.7 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.interactive-text`](#design.interactive-text) | reference-binding | typography | §11.8 | `convey`, `convey-web` (no SDK counterpart) |
| [`design.limits`](#design.limits) | reference-binding | typography | §11.9 | `convey`, `convey-web` (no SDK counterpart) |
| [`body.premise`](#body.premise) | reference-binding | typography | §12.1 | `convey`, `convey-web` (no SDK counterpart) |
| [`body.classification`](#body.classification) | reference-binding | typography | §12.2 | `convey`, `convey-web` (no SDK counterpart) |
| [`body.emotive-motion`](#body.emotive-motion) | reference-binding | typography | §12.3 | `convey`, `convey-web` (no SDK counterpart) |
| [`body.fluid-weight`](#body.fluid-weight) | reference-binding | typography | §12.4 | `convey`, `convey-web` (no SDK counterpart) |
| [`body.scroll-entrance`](#body.scroll-entrance) | reference-binding | typography | §12.5 | `convey`, `convey-web` (no SDK counterpart) |
| [`body.limits`](#body.limits) | reference-binding | typography | §12.6 | `convey`, `convey-web` (no SDK counterpart) |
| [`adopt.five-steps`](#adopt.five-steps) | retired | guidance | §9.1, §9.2, §9.4 | [`GETTING-STARTED.md`](GETTING-STARTED.md) |
| [`appendix.one-page`](#appendix.one-page) | retired | guidance | Appendix A | Framework Appendices A to D; the real Compose binding |

---

# Foundations

<a id="foundation.two-sided"></a>
### foundation.two-sided: the API conveys too

**Status:** canon-normative · **Scope:** model · **Old:** §0, "The Two-Sided Rule" · **Current:** Framework §1

Conveyance applies to the developer as much as to the user. If a developer needs a manual to use the framework, the framework is a construction zone. The API is a user interface and it must convey.

<a id="foundation.derive"></a>
### foundation.derive: derive what can be derived

**Status:** canon-normative · **Scope:** model · **Old:** §0, second half of the Two-Sided Rule · **Current:** Framework §1

Anything the framework can work out for itself, it must. Asking a developer for something the model already contains is a defect in the framework, not a feature of the API. A parameter answered by hand is a label; labels go stale the moment the thing they describe changes, and then the framework reasons about the label instead of the thing. A required answer with a floor invites everyone to clear the floor and stop thinking, which is how a parameter becomes a formality.

The old spec recorded three applications. They still hold, and a fourth has joined them:

| Was asked for | Is derived from |
|---|---|
| How a control should animate | The consequence's verb and the two elements' positions |
| What an element is for | Backing an Act, being a Gate's address, carrying a travelling token, being a consequence's target |
| How long an undo lasts | The scope of what was destroyed, and whether it can be undone at all (see [`behavior.ghost-window`](#behavior.ghost-window)) |
| How heavy an action feels | Consequence class, scope and reversibility (see [`weight.inertia`](#weight.inertia)) |

When adding a parameter, the first question is not "what should its default be" but "why does the framework not already know this".

<a id="foundation.affordance-premise"></a>
### foundation.affordance-premise: model affordance, render consequence

**Status:** canon-normative · **Scope:** model · **Old:** §0, "The design premise" · **Current:** Framework §2

Conventional toolkits model state and render appearance: you say what things look like and, elsewhere, what happens. The gap between the two is where instruction gets inserted to patch things up: the tooltip, the empty-state paragraph, the "Are you sure?", the snackbar that reports on something that already happened off-screen. Conveyance models affordance and renders consequence. You declare what a person can do, what stops them, and what will visibly change when they do it. Appearance is derived, so there is no gap to patch and nothing to explain.

<a id="foundation.rule-standard"></a>
### foundation.rule-standard: what earns a hard rule

**Status:** canon-normative · **Scope:** model · **Old:** none (added 2026-09-07) · **Current:** Framework §15, Rules "The meta-rule"

A hard rule earns its place by creating generative pressure toward a more self-explanatory interface, not by making the design easier to classify. Every hard requirement either has no legitimate exception because violating it makes the model incoherent, or has a named semantic opt-out documented beside it. The opt-out says what the thing is **instead**; one that only disables enforcement is a suppression switch and is treated with suspicion.

<a id="twain.mechanisms"></a>
### twain.mechanisms: the rules are Twain's

**Status:** canon-normative · **Scope:** guidance · **Old:** Part I, "The rules are Twain's" · **Current:** README, "Twain's Rules of Writing"

The manifesto carries Twain's eighteen rules recounted as design mandates, and those are the framework's rules. The mechanisms below do not add rules; they let an application obey Twain without anyone remembering to. The relationship is one-way: the rules judge, the mechanisms enforce. Reconciled with the current framework:

| Twain | Enforced by |
|---|---|
| The reader can tell beforehand what each will do | The grammar ([`grammar.exclusivity`](#grammar.exclusivity)) and the Prediction Test ([`test.prediction`](#test.prediction)) |
| The episodes shall be necessary parts, and help develop it | Employment ([`employment.four-jobs`](#employment.four-jobs)) |
| Alive, except corpses, and tell the corpses apart | Gates and the Escort ([`gate.address`](#gate.address), [`behavior.escort`](#behavior.escort), [`gate.gated-vs-dead`](#gate.gated-vs-dead)) |
| Surplusage, not surplus | Employment and the Census ([`census.chrome-per-act`](#census.chrome-per-act)) |
| Not omit necessary details | The Necessary Detail audit ([`test.necessary-detail`](#test.necessary-detail)) |
| Say what you propose to say, not merely come near it | One Element ([`one-element.identity`](#one-element.identity)), Continuity ([`continuity.antecedent`](#continuity.antecedent)) |
| A composable can have too many syllables | The syllable count ([`syllables.pronounced`](#syllables.pronounced)) |
| When they talk, it shall be for a reason, and stop | Chrome that names rather than narrates ([`chrome.names-not-instructions`](#chrome.names-not-instructions)) |
| Use the right word, not its second cousin | The absent vocabulary ([`absent.vocabulary`](#absent.vocabulary)) |

Three rows of the old table are withdrawn with their mechanisms: "Keystone budget" ([`keystone.budget`](#keystone.budget)), "Channel Economy" ([`channels.global-assignment`](#channels.global-assignment)) and the Instruction audit's four-word test ([`chrome.four-word-rule`](#chrome.four-word-rule)).

---

# The five Laws

The old spec ordered its five Laws by how much they cost to violate. The Laws are not retired; each is now a clause or a small family of clauses, and the framework's sections carry the reasoning. Law 3 and Law 4 changed in substance, and those changes are recorded where they happen.

<a id="one-element.identity"></a>
### one-element.identity: invitation, progress, result and failure are one element

**Status:** canon-normative · **Scope:** model · **Old:** Law 1 · **Current:** Framework §4; Rules "One Element"

An action's invitation, its progress, its result and its failure are the same pixels. Not a button plus a spinner plus a toast plus a red banner: one element, several states, continuous identity throughout. The person learns the mapping *action, this thing, outcome* because it never breaks. Every separate feedback surface is a second construction worker standing next to the hole.

*Consequence for the API:* an Act is a single declaration, and an offered Act renders every one of its states in one scope. There is no way to declare a control that handles only the happy path.

**Reconciliation:** the rule is about continuity of identity, not about keeping every durable process inside the original pixels forever; see [`one-element.durable-process`](#one-element.durable-process).

<a id="one-element.per-element"></a>
### one-element.per-element: state belongs on the element it is about

**Status:** canon-normative · **Scope:** model · **Old:** Appendix C.3 · **Current:** Framework §4

Any state that belongs to one element is rendered on that element, never promoted to a surface-wide or screen-wide treatment. A global loading overlay, a page-level error banner and a screen-blanking scrim are the same mistake at different scales: the state is detached from the thing it is about, and the person has to be told which thing that was.

<a id="one-element.durable-process"></a>
### one-element.durable-process: a process that outlives its control becomes a subject

**Status:** canon-normative · **Scope:** model · **Old:** none (added 2026-09-07) · **Current:** Framework §4, Rules "One Element"

Sometimes an action creates a process that genuinely outlives the originating control: a build, deployment, render, sync, import or job. That does not justify an unrelated global spinner. The process has become a Subject of its own and receives a stable identity, and the handoff from action to process is made visible. The exception is not "show a global spinner"; it says *this action created a new thing whose state now belongs to that thing.*

<a id="continuity.antecedent"></a>
### continuity.antecedent: nothing appears from nowhere and nothing goes nowhere

**Status:** canon-normative · **Scope:** model · **Old:** Law 2, §2.3 · **Current:** Framework §6; Rules "Continuity of place"

If tapping a row opens a detail view, the row *becomes* the detail view. If a menu opens from a button, the button *is* the menu, expanded. Continuity is not decoration; it is the mechanism by which a person builds a mental map of a system they have never seen. Cross-fades and teleports destroy that map and then require a breadcrumb trail to rebuild it in words.

*Consequence for the API:* a destination cannot be declared without naming the element it grows out of. There is no `navigate(route)`; there is `Place.from(id, origin)`, and entering is `Act.enter`.

**Reconciliation:** the rule is that the interface should not discard a useful relationship, not that every navigation uses one animation. A binding may render the relationship as growth, morphing, movement or shared identity.

<a id="continuity.root"></a>
### continuity.root: a real beginning is a root

**Status:** canon-normative · **Scope:** model · **Old:** §2.3, `Place.Root` · **Current:** Framework §6; Rules "Continuity of place"

`Place.root(...)` names a genuine beginning: an application entry point, a restored session, an external or deep-link entry. Root is not continuity with enforcement switched off; it says *this journey begins here*. See [`continuity.root-budget`](#continuity.root-budget) for the quota the old spec attached to it.

<a id="continuity.root-budget"></a>
### continuity.root-budget: one root per product

**Status:** retired · **Scope:** model · **Old:** §2.3 ("budgeted (default: 1)") · **Replaced by:** [`continuity.root`](#continuity.root)

Withdrawn. A product has several legitimate beginnings (startup, deep link, restored session, notification, external entry), and a quota of one punished honesty. There is no universal root budget.

<a id="grammar.exclusivity"></a>
### grammar.exclusivity: motion that teaches a consequence tells the truth

**Status:** canon-normative · **Scope:** grammar · **Old:** Law 3, §3.1 · **Current:** Framework §9; Rules "Consequence motion"

The old Law 3: *each kind of change has exactly one motion signature, used everywhere and used for nothing else.* A signature borrowed for decoration is a false statement in the language and does more damage than no motion at all, and a grammar with exceptions cannot be learned by watching.

**Reconciliation (current wins):** the claim is scoped to motion that is *speaking*. When motion is teaching a consequence, repeated use stays learnable and non-contradictory, and a learned signature is never reused to mean something contradictory. Motion also has other jobs (ambient life, stable identity, role personality, simulation, data visualization, illustration, atmosphere, play) and those are not violations merely for not being consequence grammar. They are saying something else, and the product should name what. The old "exactly one" and "for nothing else" remain true *of the consequence signatures*, not of all motion.

<a id="grammar.signature-structural"></a>
### grammar.signature-structural: a signature is a set of relationships, not timings

**Status:** canon-normative · **Scope:** grammar · **Old:** §3 preamble, Law 3 ("spatial relationships are normative and rendering details are not", Part X) · **Current:** `Signature` in core

What is normative about a verb is the relationship: what moves, from where to where, what becomes what, and what is left behind. Durations, easing curves and distances belong to the binding and the platform. A signature must be recognizably the same on a phone, a desktop and a browser, and `Enter` must always grow from its origin, however far and fast the platform does it. See also [`portability.spatial-normative`](#portability.spatial-normative).

<a id="grammar.no-local-timing"></a>
### grammar.no-local-timing: no per-call duration or easing for consequence motion

**Status:** reference-binding · **Scope:** grammar · **Old:** Law 3 ("you cannot specify a duration or an easing curve"), §3.2 · **Current:** `Offer` takes no animation parameter

In the reference Compose binding, consequence motion has no `animationSpec` parameter: a developer specifies a verb and the framework owns the rest. This is the mechanism that makes a product internally consistent by construction rather than by review.

**Reconciliation:** the universal form of the old ban ("you cannot specify a duration") is retired. A binding or product may define motion tokens (springs, duration scales, easings) for motion that is not consequence grammar, and a binding that exposes timing for consequence motion should derive it from the verb and [`weight.inertia`](#weight.inertia) rather than accept it per call. Downstream libraries that ship a duration scale are not in breach of canon by shipping one; they are in breach if their consequence motion is chosen by a free-text meaning instead of derived from a consequence.

<a id="grammar.verbs"></a>
### grammar.verbs: nine verbs, one signature each

**Status:** canon-normative · **Scope:** grammar · **Old:** Part III table, "Plus one non-verb" · **Current:** Framework §9; `Verb`, `Grammar` in core

| Verb | Occurs when | Signature | What it teaches |
|---|---|---|---|
| **Reveal** | a Reveal consequence | The container grows from the edge the person touched. Nothing translates. Nothing else moves. | "This was always here. You are in the same place." |
| **Enter** | an Enter consequence | The touched element expands to become the new place; its content is the new content, morphing. | "That thing and this screen are the same thing." |
| **Return** | back | The place contracts back into the element it came from, which is still where it was. | "You did not lose your place. It is here." |
| **Create** | a Create consequence | The subject precipitates out of the creating control, then travels to and settles into its position in the collection. | "New things come from here and live there." |
| **Destroy** | a Destroy consequence | The subject collapses in place, leaving a Ghost ([`behavior.ghost`](#behavior.ghost)) that can be pulled back. | "It is gone, and gone is not final." |
| **Alter** | an Alter consequence | Only the changed property moves. The subject does not translate, lift or flash. | "That, and only that, is different now." |
| **Send** | a Send consequence | The subject travels toward the on-screen representation of its destination and diminishes into it. | "It went *there*, to *them*." |
| **Refuse** | an Act is blocked | The element resists at the point of contact, then escorts toward its gate ([`behavior.escort`](#behavior.escort)). | "Not yet, and here is why, and it is over there." |
| **Yield** | work is in progress | The engaged element itself deforms under load; never a separate spinner ([`behavior.yield`](#behavior.yield)). | "*This* is what is busy, and it is what you touched." |

The old spec called Yield a "non-verb, always available". In the code it is a ninth `Verb` with its own signature. Return, Refuse and Yield are not consequence classes; they are what the person sees when a place is left, an Act is blocked, or work runs.

<a id="grammar.truthful-retarget"></a>
### grammar.truthful-retarget: motion survives interruption truthfully

**Status:** canon-normative · **Scope:** grammar · **Old:** none (added 2026-09-07) · **Current:** Framework §9

A canned animation that insists on finishing an obsolete state can lie. If a working Act fails halfway, a destination moves, or a person reverses direction, motion retargets toward the new truth rather than finishing the old performance first. This is why physics- and spring-oriented motion is useful here: not because it looks alive, but because it stays responsive to changing reality.

<a id="grammar.reduced"></a>
### grammar.reduced: the reduced register removes traversal, never meaning

**Status:** canon-normative · **Scope:** grammar · **Old:** §3.3 · **Current:** `Signature.reduced()` in core

Motion carries meaning here, so "disable animations" cannot mean "disable meaning". Every verb has a reduced expression that preserves **continuity and location** and removes **traversal**:

- `Enter` still morphs, instantly: the new place appears at the origin element's bounds and fills in one frame.
- `Create` still precipitates at the control's position, then is instantly at its collection position; the flight is dropped, the endpoints are kept.
- `Destroy` still leaves the Ghost.
- `Yield` still deforms the engaged element, statically.

What is removed is duration, not identity. If the reduced register loses the grammar, the grammar was carried by ornament rather than structure, and the design was wrong.

<a id="weight.inertia"></a>
### weight.inertia: weight is the inertia of an Act's motion, derived from facts

**Status:** canon-normative · **Scope:** model · **Old:** §2.1 ("`weight` is derived, never chosen"), §3.2 · **Current:** `Weight` in core

Weight is the mass the framework gives an element's motion: **Light** (responsive, slight overshoot: chips, toggles, selections, trivial alterations), **Medium** (crisp, settles clean: creation, sending) or **Heavy** (high inertia, no overshoot: places, destruction, anything with a real cost). A heavy element is slow to start under the finger and slow to stop, so it feels like it matters and gives the hand a beat in which to change its mind; that beat is the confirmation dialog replaced by physics.

It is derived from three facts: the consequence class (which sets the base), the scope (how much of the person's world is touched) and whether the Act is reversible (a thing you can take back costs less to try, so reversibility lightens by at most one step and never below the class base).

**Naming.** "Weight" means this, and only this, in canon. The Act hierarchy is **ActEmphasis** ([`emphasis.ladder`](#emphasis.ladder)). `convey` called its four-tier hierarchy `ConveyWeight` and `convey-web` called canon's emphasis "weight"; both names are being migrated. See [`COMPATIBILITY.md`](COMPATIBILITY.md#weight-and-actemphasis).

<a id="employment.four-jobs"></a>
### employment.four-jobs: a working element does at least four jobs

**Status:** canon-normative · **Scope:** model · **Old:** Law 4 · **Current:** Framework §5; Rules "Employment"

Resourceful minimalism made checkable. Jobs are enumerable ([`employment.jobs`](#employment.jobs)), and an element that cannot name four is standing around watching one guy dig. The number is a creative constraint, not a cleanliness quota: it exists to make a one-purpose fragment uncomfortable enough that the designer asks what else the thing could already be doing. Elements with fewer get merged; elements with none get deleted.

**Reconciliation (current wins):** the old Law 4 argued for *four rather than three* on the grounds that three jobs came nearly free to an element that offers an Act (Invite, Progress, Interrupt) and so a three-job minimum could be met by reflex. It then required all four to be written down, crediting nothing the type system could not see in code. The current framework keeps the four and drops the exclusion: any four distinct jobs satisfy the rule, jobs the live registry can prove are credited rather than re-typed ([`employment.derivation`](#employment.derivation)), and nothing makes Progress or Interrupt mandatory. Do not read the rule as "an Act must declare Interrupt".

The wrong response is to pad a declaration with imaginary jobs. The right response is to redesign the object.

<a id="employment.jobs"></a>
### employment.jobs: the jobs an element can do

**Status:** canon-normative · **Scope:** model · **Old:** §4.3 (inside old Part IV, "Channel Economy"); this is the section downstream code cites as "Part IV" · **Current:** Framework Appendix C; `Job` in core

| Job | Meaning |
|---|---|
| Invite | offers an Act |
| Report | shows current state |
| Locate | tells you where you are |
| Identify | distinguishes one subject from another |
| Group | binds things together |
| Separate | marks a boundary |
| Progress | shows work happening |
| Confirm | shows work completed |
| Warn | shows risk |
| Navigate | moves you |
| Interrupt | stops what it started |
| Receive | is where an Act's visible consequence lands (added since the old spec; eleven jobs became twelve; `Job.count` is the authoritative number) |

<a id="employment.derivation"></a>
### employment.derivation: jobs the graph can prove are credited, not typed

**Status:** canon-normative · **Scope:** model · **Old:** §7.1 ("jobs are derived"), contradicting §4.3 and Law 4 · **Current:** Rules "Employment"

An element is defined by what it does, not by what somebody remembered to write. Today the Compose registry derives `Invite` (the element offers an Act, or is a Gate's address), `Locate` (it is a Gate's address), `Identify` (it carries a travelling identity token) and `Receive` (an Act's consequence targets it). Declaration survives only for what the framework cannot see. An element the framework cannot account for counts as chrome ([`census.chrome-per-act`](#census.chrome-per-act)), which is the honest answer.

The old Part IV (§4.3) said the opposite ("the type never infers them") and §7.1 said jobs are derived. The current framework settled it in favour of derivation where there is evidence. Jobs that the graph cannot prove (`Progress`, `Confirm`, `Interrupt`, `Report`, `Warn`, `Navigate`, `Group`, `Separate`) are declared by the developer, and are credited as declared. The framework does not yet verify a declared job against the rendered element; that gap is tracked in [`TODO.md`](TODO.md).

<a id="employment.ambient"></a>
### employment.ambient: the named opt-out is "not operational"

**Status:** canon-normative · **Scope:** model · **Old:** §4.3 ("deliberately exempt rather than padded to fit") · **Current:** Framework §5; Rules "Employment"

`Employment.Ambient` is for things intentionally not operational: ground, texture, atmosphere, breathing room, ornament, illustration. It says *this is not a working element*, which is not the same as "ignore the four-job rule". An Ambient element does not offer an Act; one that does is contradicting its own declaration, and Conscience reports that contradiction as an error (`Audit.AmbientThatWorks`, proven from the declaration and the registry) rather than accepting the exemption. Ambient is not a loophole.

<a id="employment.ambient-budget"></a>
### employment.ambient-budget: ambient elements are budgeted per surface

**Status:** retired · **Scope:** model · **Old:** §4.3 ("budgeted per surface so it cannot quietly become the norm") · **Replaced by:** [`employment.ambient`](#employment.ambient)

Withdrawn. The current framework has no ambient quota; the safeguard against Ambient becoming the norm is that it must tell the truth (see above) and that the Census reports ambient and chrome counts. **`convey` and `convey-web` still carry a budget** (`ambientBudget = 3`), which is a retired rule living on in downstream code.

<a id="benefit.principle"></a>
### benefit.principle: never warn where you can reverse

**Status:** canon-normative · **Scope:** model · **Old:** Law 5 · **Current:** Framework §§7, 8; Rules "Gates", "Destruction"

*Never warn where you can reverse. Never instruct where you can demonstrate. Never block where you can escort.* The three most common patronizing constructs, the confirmation dialog, the tooltip and the greyed-out control, each have a compassionate mechanical replacement: the Ghost, the Tell, the Escort. They are specified in [`behavior.ghost`](#behavior.ghost), [`behavior.tell`](#behavior.tell) and [`behavior.escort`](#behavior.escort). A destructive Act will not construct without an inverse ([`reversibility.inverse`](#reversibility.inverse)); there is no tooltip primitive; there is no `enabled: Boolean`, there is `requires` with a Gate that knows where it lives ([`gate.address`](#gate.address)).

<a id="gate.gated-vs-dead"></a>
### gate.gated-vs-dead: alive-but-gated is escorted; dead is honest

**Status:** canon-normative · **Scope:** model · **Old:** Law 5 ("Corrected by Twain") · **Current:** Framework §7

Law 5 originally banned the disabled state outright, which overreached. Twain permits corpses and asks only that the reader tell them from the living. The correct division: **gated** (alive, waiting on a condition that has an address) is escorted, never greyed out; **dead** (genuinely inoperative, and honest about it) is permitted and must be unmistakable, not a translucent copy of a live control. What stays banned is the *illegible corpse*: the greyed rectangle that might be broken, might be loading, might be a label.

**Reconciliation:** the old text added that opacity is never a resting state ([`channels.opacity-transition`](#channels.opacity-transition)); that is a reference mapping, not part of this clause.

---

# The lexicon

<a id="lexicon.nouns"></a>
### lexicon.nouns: a small, fixed vocabulary

**Status:** canon-normative · **Scope:** model · **Old:** Part II ("Six nouns") · **Current:** Framework §3, Appendix A

The old spec had six nouns: Subject, Place, Act, Gate, Consequence, Keystone. Five survive. The current vocabulary adds Element (a named thing currently rendered), Employment and ActEmphasis, and Keystone is withdrawn ([`keystone.budget`](#keystone.budget)). A vocabulary you have to look up is a tooltip, so it stays small.

<a id="act.states"></a>
### act.states: one element, five states

**Status:** canon-normative · **Scope:** model · **Old:** §2.1 · **Current:** Framework §4; `ActState` in core

An Act renders itself through five states, in the same location, as the same element:

~~~text
Ready      → Blocked(gate)     the world is not ready; the element leans toward what is missing
Ready      → Yielding(extent)  the system is working; the element itself deforms under load
Yielding   → Settled           done; the element carries the result rather than announcing it
Yielding   → Refused(reason)   failed; the element holds the reason and the retry, in place
~~~

A refusal is a semantic kind (`Refusal`), not text; the element renders the kind and the accessibility layer turns it into a sentence ([`access.semantic-layer`](#access.semantic-layer)). Whether a refusal is worth retrying is derived from the kind and never declared.

<a id="act.consequence-required"></a>
### act.consequence-required: a consequence names what changes and where

**Status:** canon-normative · **Scope:** model · **Old:** §2.1, §2.4 · **Current:** Framework §§2, 3; `Consequence` in core

A consequence is required and must name a target. You cannot declare an Act whose result is invisible or unlocated; that is the hidden consequence behind every toast ever written. Naming the target is also what lets the framework animate from the control to the outcome for free, so continuity falls out of a field you were forced to fill in. There are six consequence classes, and choosing one is the only expressive decision; everything visual follows from it:

~~~text
Reveal   more of what is already here becomes visible
Enter    the person goes into a Place
Create   a new Subject exists in a named destination
Destroy  a Subject ceases
Alter    a Subject changes in place
Send     a Subject leaves toward a destination
~~~

Nobody is choosing animations; they are choosing verbs. That is what keeps a grammar consistent across a team of twelve people and four years.

<a id="reversibility.inverse"></a>
### reversibility.inverse: destruction is reversible whenever reality permits

**Status:** canon-normative · **Scope:** model · **Old:** §2.1 ("`inverse` is required for destruction"), Law 5 · **Current:** Framework §8; Rules "Destruction"

Ordinary destruction requires an inverse. The framework will not ask "Are you sure?" on the developer's behalf: reversibility is the offered safety mechanism, so the cheap patronizing option is unavailable and the respectful one is the default path. The named opt-out is [`reversibility.irreversible-opt-out`](#reversibility.irreversible-opt-out).

**Reconciliation:** the old spec said there is "no confirmation primitive" and that none "can" exist. What is true is narrower: the core offers no confirmation primitive, and `destroy` takes a required inverse. A product whose destruction has no inverse uses the named exception, and may then reach for whatever friction it judges honest; the framework does not forbid it, it just refuses to make it the default.

<a id="reversibility.irreversible-opt-out"></a>
### reversibility.irreversible-opt-out: `destroyIrreversibly` says what the exception is

**Status:** canon-normative · **Scope:** model · **Old:** none (added 2026-09-07) · **Current:** Framework §8; `Act.destroyIrreversibly`

When reality provides no inverse (a legal submission, a physical effect, an external operation the product cannot restore) the Act is declared with the separate factory. The API preserves the distinction rather than weakening `destroy` to accept `null` everywhere, and the exception stays visible to weight, audits and bindings.

<a id="gate.address"></a>
### gate.address: a resolvable blocker knows where resolution lives

**Status:** canon-normative · **Scope:** model · **Old:** §2.2 · **Current:** Framework §7; Rules "Gates"

A Gate carries `livesAt`, the element where the condition can actually be addressed. There is no disabled state in this framework: a greyed-out control is a sign nailed to a post, announcing a rule and abandoning you. A blocked Act is a live element that knows where its own precondition lives, and engaging it escorts the person there ([`behavior.escort`](#behavior.escort)). If you cannot name the place where the blocker can be resolved, you have built a dead end, and the person will need a paragraph to get out of it.

**Opt-out:** a condition with nothing the person can do about it is not a Gate; it is status, content, environment or policy. The exception is not a Gate with a fake address.

<a id="place.from-or-root"></a>
### place.from-or-root: places have an antecedent or are a beginning

**Status:** canon-normative · **Scope:** model · **Old:** §2.3 · **Current:** Framework §6; `Place` in core

A Place is made with `Place.from(id, origin)`, the element it grows out of and returns toward, or with `Place.root(id)`. See [`continuity.antecedent`](#continuity.antecedent) and [`continuity.root`](#continuity.root).

<a id="keystone.budget"></a>
### keystone.budget: between one and three Keystones per product

**Status:** retired · **Scope:** model · **Old:** §2.5, §7 audit 7, Appendix A · **Replaced by:** [`emphasis.ladder`](#emphasis.ladder), [`emphasis.hero-of-the-hill`](#emphasis.hero-of-the-hill)

The old spec let an Act be marked `Keystone` and receive the expressive motion budget (overshoot, sound, haptic), "between one and three per product, enforced", on the argument that an app where everything sings has spent its most expensive channel on decoration. The scarcity argument was kept; the mechanism was not. `ActEmphasis` replaced the binary keystone with a functional outline, and the numeric quota went with it. There is no keystone boolean and no product-level keystone list. "Sound: Keystones only" in the old channel table went with it ([`channels.global-assignment`](#channels.global-assignment)).

---

# Act emphasis

These clauses did not exist in the 2026-09-02 spec. They are listed so that downstream code, which cites emphasis constantly, has stable ids to cite. The reasoning is in Framework §11 and Rules "Act emphasis".

<a id="emphasis.ladder"></a>
### emphasis.ladder: five levels, functional, not visual

**Status:** canon-normative · **Scope:** model · **Old:** none (replaces Keystone) · **Current:** Framework §11, Appendix B

~~~text
Heroic      title-level Act; at most one visible per screen
Primary     leading Act
Secondary   next level
Tertiary    next level
Supporting  lower-level Act; the demotion floor
~~~

The levels describe **Acts**, not the Employment of the elements that render them and not their UI state. Emphasis is not color, shape, size or an animation preset: the product decides how a resolved level becomes its visual and sensory language. `Supporting` is the default declaration of every Act factory.

<a id="emphasis.hero-of-the-hill"></a>
### emphasis.hero-of-the-hill: a title is only a title when it is singular

**Status:** canon-normative · **Scope:** model · **Old:** none · **Current:** Framework §11; Rules "Act emphasis"

A screen presents at most one Heroic Act. With zero or one visible Heroic declaration, every Act keeps its declared level. With two or more, the visible outline resolves one rung lower:

~~~text
Heroic     → Primary
Primary    → Secondary
Secondary  → Tertiary
Tertiary   → Supporting
Supporting → Supporting
~~~

Conscience reports the conflict as `HeroOfTheHill`. The named opt-out is to declare the level that actually describes the Act; there is no `allowTwoHeroes`.

<a id="emphasis.declared-vs-resolved"></a>
### emphasis.declared-vs-resolved: declarations are never rewritten

**Status:** canon-normative · **Scope:** model · **Old:** none · **Current:** Framework §§2, 11

`act.emphasis` is what the developer said; `resolvedEmphasis()` is what the current visible outline can present. Anything that styles presentation from emphasis consumes the resolved level.

<a id="emphasis.no-quota"></a>
### emphasis.no-quota: no budget on any level but the top

**Status:** canon-normative · **Scope:** model · **Old:** replaces §4.1 "one primary per surface" and audit 6 · **Current:** Framework §14

There is no quota on Primary, Secondary, Tertiary or Supporting. Fifty Primaries are a design smell, not something the library is entitled to crash on. Heroic's singularity is structural, not a budget. A binding that enforces a Primary quota (`convey`'s `maxPrimary = 3`) is enforcing a retired rule ([`conscience.primary-contention`](#conscience.primary-contention)).

---

# Channels

<a id="channels.learned-language"></a>
### channels.learned-language: a channel means what a product has taught

**Status:** canon-normative · **Scope:** model · **Old:** none (replaces the Part IV constitution) · **Current:** Framework §10; Rules "Visual channels"

Position, size, shape, hue, chroma, elevation, opacity, type scale, density, motion, haptics and sound do not arrive with universal meanings. A channel acquires meaning through repeated use inside a product. The distinction that matters is between *consistent because the product has taught this relationship* and *consistent because a framework demanded visual order for its own sake*: Conveyance wants the first and has no use for the second.

<a id="channels.inconsistency-doing-work"></a>
### channels.inconsistency-doing-work: tension is allowed to work

**Status:** canon-normative · **Scope:** model · **Old:** none · **Current:** Framework §10

Irregularity, clash, density, asymmetry, frame-breaking motion and maximalism are not failures. The better question than "is this consistent?" is "is the inconsistency doing useful work?". Critical state and safety information must remain legible without colour alone.

<a id="channels.reference-map"></a>
### channels.reference-map: one coherent mapping the reference binding uses

**Status:** reference-binding · **Scope:** model · **Old:** §4.1 (the table) · **Current:** `Channel`, `Meaning` in core

The reference mapping exists because examples and audits need a vocabulary. It is not a tailoring specification and a product may replace it. As shipped:

| Channel | Carries (reference) |
|---|---|
| Position | origin and relation |
| Size | momentary importance |
| Shape | state |
| Hue | visual identity |
| Chroma | heat (how live, recent or urgent) |
| Elevation | reversibility |
| Opacity | transition only |
| TypeScale | reading order |
| Density | relatedness |
| Motion | the motion grammar |
| Haptics | consequence magnitude |
| Sound | expressive emphasis |

Two entries changed from the old table: Hue was "semantic rank" and is now identity ([`channels.hue-rank`](#channels.hue-rank)), and Sound was "Keystones only" and is now expressive emphasis. The old Decoration row is [`text.act-decoration`](#text.act-decoration); it is not a `Channel` value.

<a id="channels.elevation-reversibility"></a>
### channels.elevation-reversibility: things that float can be dismissed

**Status:** reference-binding · **Scope:** model · **Old:** §4.1 ("Elevation means reversibility") · **Current:** `Channel.Elevation` carries `Reversibility`

Once consistent, a person knows at a glance, and without being told, which things they can back out of. Shadows stop being lighting and become a safety map: the security pillar of compassionate design, delivered in a channel most systems spend on taste. `convey`'s card elevation and `convey-web`'s `<convey-card>` cite this.

<a id="channels.opacity-transition"></a>
### channels.opacity-transition: opacity is never a resting state

**Status:** reference-binding · **Scope:** model · **Old:** §4.1 · **Current:** `Channel.Opacity` carries `TransitionOnly`

Half-opacity is the universal signal for "disabled", which is the construct this framework does not have. A thing is present and live, or it is not there. See [`gate.gated-vs-dead`](#gate.gated-vs-dead) for what a genuinely dead control looks like instead.

<a id="channels.global-assignment"></a>
### channels.global-assignment: exactly one global meaning per channel

**Status:** retired · **Scope:** model · **Old:** Part IV, §4.1 ("Conveyance assigns exactly one global meaning to every channel, and anything unassigned goes unused") · **Replaced by:** [`channels.learned-language`](#channels.learned-language)

Withdrawn as a constitution. The old spec forbade brand: Shape was state and never brand personality, Hue was rank and never mood, Type scale was reading order and never personality. That made one coherent design language mandatory for every product. The idea survives in two forms: a product's own channels should mean something and not vary for nothing, and the reference mapping above shows one way to do it. Downstream code that treats the old table as law (rather than as a reference mapping) is enforcing a retired clause.

<a id="channels.hue-rank"></a>
### channels.hue-rank: hue carries semantic rank

**Status:** retired · **Scope:** model · **Old:** §4.1 ("one primary per surface, secondary alternatives, tertiary ambient"), §7 audit 6 · **Replaced by:** [`emphasis.ladder`](#emphasis.ladder)

Withdrawn. Colour does not mean rank. Rank is the Act hierarchy, and hue is free to carry identity. Note that the manifesto's own wording ("Use contrasting primary, secondary, and tertiary tones to prioritize actions") predates this and has been amended to agree.

---

# Text

<a id="text.act-decoration"></a>
### text.act-decoration: text that is an Act is persistently marked

**Status:** reference-binding · **Scope:** typography · **Old:** §4.2 ("Text as an Act", the Decoration channel) · **Current:** implemented by `convey` (`ConveyActText`) and `convey-web` (`<convey-act-text>`); not in core's `Channel`

Text is not exempt from [grammar.exclusivity](#grammar.exclusivity) just because it reads instead of clicks. Whenever a span of text **is** an Act — a link, a tappable term, an inline action — rather than merely describing one, that span carries the Decoration channel: it is persistently, visibly distinguished from the static text around it, the same way `Elevation` marks reversibility whether or not a person ever needed to know it was there. Plain text never borrows Decoration for emphasis; the moment it did, the signal would stop meaning "you can act on this" and [benefit.principle](#benefit.principle)'s ban on illegible corpses would apply to every sentence on the page.

This is one signal doing one job in two registers, not two separate mechanisms: Decoration is the *persistent* half — always present, costing nothing to notice — and the Tell ([behavior.tell](#behavior.tell)) is the *taught* half, since Tell already applies to "an element that has never been operated," text Acts included. Neither half is optional cover for the other — a Tell that fires once and leaves no lasting mark would make every link invisible again the second time the page loads. Where a text Act's Tell needs a motion at all, it draws from the kinetic-typography vocabulary already in the framework (`ConveyVerb`'s classification of the Act's own words, the same engine `ConveyKineticText`/`ConveyKineticSentence` use) rather than a separate, invented gesture — one motion grammar for text, not two. A Tell that recurs (rather than firing once per [behavior.tell](#behavior.tell)'s ordinary budget) is available where a surface calls for it, but recurrence is a choice made per surface, never a default — continuous motion is exactly the kind of decoration [grammar.exclusivity](#grammar.exclusivity) already warns a reused signature becomes a lie in the language.

**Text animation is offered, never assumed.** The kinetic-typography engine is not reserved for short kinetic phrases or interactive Acts — any text, `Body`-level `DESIGN` paragraphs included, may be animated through it. This is deliberately a menu, not a rule: resourceful minimalism ([employment.four-jobs](#employment.four-jobs)'s whole premise) means motion earns its place on a given surface the same way any element does, and static `Body` text that has nothing to teach or signal is not a gap to be filled. The framework's job is to make every one of those options actually Conveyance-adherent when a developer reaches for one, not to reach for one on their behalf.

**Reconciliation:** the original ties this to Law 3 (a reused signature becomes a false statement) and Law 5 (the illegible corpse). Both survive, as [grammar.exclusivity](#grammar.exclusivity) and [gate.gated-vs-dead](#gate.gated-vs-dead). The Tell is no longer budgeted ([behavior.tell-budget](#behavior.tell-budget)), so "ordinary budget" above means once per element. This clause is a profile of the typography binding, not part of core: `Channel` has no Decoration value.

<a id="text.animation-offered"></a>
### text.animation-offered: text animation is offered, never assumed

**Status:** reference-binding · **Scope:** typography · **Old:** §4.2, final paragraph · **Current:** `convey` `ConveyDesign` per-line `motion`; `convey-web` `<convey-design>`

The kinetic-typography engine is not reserved for short kinetic phrases or interactive Acts; any text may be animated through it. This is a menu, not a rule: resourceful minimalism means motion earns its place on a surface the way any element does, and static body text with nothing to teach or signal is not a gap to be filled. The framework's job is to make every option Conveyance-adherent when a developer reaches for one, not to reach for one on their behalf. (The Body Block, [`body.premise`](#body.premise), is the stated exception: inside it, motion is mandatory.)

<a id="chrome.names-not-instructions"></a>
### chrome.names-not-instructions: chrome names; it does not narrate mechanics

**Status:** reference-binding · **Scope:** model · **Old:** §6.1 ("Text is not banned. Instruction is.") · **Current:** `Label` in core; Rules "Trusting chrome"

Text in chrome names subjects, names Acts and shows values; user-generated content is not the framework's to police. What is absent is the sentence that describes the UI to itself ("Tap here to…"), the explanation of state, the warning before the fact where a reversal would do, the report after the fact the element could have settled into, and help text, tooltips, hints and feature tours standing in for design. In the reference binding the principle is enforced at construction: `Label` rejects the unambiguous forms of instruction, a politeness or minimising word (`please`, `simply`) or a gesture verb (`tap`, `click`, `press`, `swipe`, `drag`, `select`, `choose`) used as a command, alone, pointing at the interface (`Tap here`) or governed into one (`just tap`). The same words doing something else (`Press releases`, `Select all`, `Just now`) pass, because the rule is a heuristic and not a copy editor. The named opt-out is `Content`: documentation, user-authored text, narrative copy, necessary warnings, and a name that merely resembles an instruction are content, not chrome, and are outside the rule.

<a id="chrome.four-word-rule"></a>
### chrome.four-word-rule: chrome strings are four words or fewer

**Status:** retired · **Scope:** model · **Old:** §6.1 ("Four words is the practical threshold"), §7 audit 2 · **Replaced by:** [`chrome.names-not-instructions`](#chrome.names-not-instructions)

Withdrawn. A word count and a no-terminal-punctuation test make Conveyance a copy editor. Labels may be strange, funny, terse, verbose, conversational, profane or poetic; the question is whether the text is narrating a mechanic, not how long it is. `Label` therefore carries no length limit.

<a id="access.semantic-layer"></a>
### access.semantic-layer: text leaves the visual surface and is mandatory in the semantic layer

**Status:** canon-normative · **Scope:** model · **Old:** §6.2 ("The accessibility layer is exactly the opposite, and this is not a contradiction") · **Current:** Rules "Visual channels" ("Accessibility requirements still apply"); implementation status in [`TODO.md`](TODO.md)

A person using a screen reader cannot perceive a morph, a Ghost or an Escort, so for them the framework's whole pedagogical apparatus is invisible. Text is removed from the visual surface and is mandatory in the semantic layer. The Act model already knows an Act's identity, consequence, gate and inverse, so it can generate the accessibility tree automatically and richly:

- the consequence class becomes the action description;
- the Gate's identity becomes the reason a blocked Act is unavailable, plus a direct move to it (the Escort has a non-visual form: focus travel);
- the Ghost becomes an announced, focusable undo affordance in the collection's position;
- Yield becomes a live region tied to the engaged element;
- continuity becomes focus continuity: focus lands on the morphed element, never at the top of a new screen.

Because the framework knows what every Act means it can describe every Act in words; it simply declines to write those words on the screen. The same structure serves automated testing (stable identities, declared consequences) and any surface that genuinely needs prose.

**Honest status.** This clause is canon and is **not met by the reference bindings today**: the Compose binding emits no semantics, and `reducedMotion` is a host parameter that defaults to false and is not read from the operating system. The old Law 5 and the manifesto's "stop relying on text" both depend on this clause being true; until it is, they overreach. See [`TODO.md`](TODO.md).

---

# Behaviors

The old Part V named the framework's replacements for constructs it refuses to ship. Each is a single mechanism doing what two or three conventional constructs did badly.

<a id="behavior.tell"></a>
### behavior.tell: an unpractised element does a half-rep of itself, once

**Status:** canon-normative · **Scope:** model · **Old:** §5.1 · **Current:** `Practice.owesTell`; `Modifier.tell` in Compose

*Replaces: coach marks, tooltips, onboarding overlays, "swipe to continue" hints.*

An element that has never been operated performs, once, an abbreviated version of its own interaction: the drawer eases out twelve units and settles back; the card lifts a fraction and drops. Not an arrow, not a caption. The element does a half-rep of the thing it wants you to do, the way a poker player's hands give them away before they act. It is over in a third of a second, it never repeats after the person has done the thing once, and it teaches the gesture rather than describing it. Elements track their own practice count; there is no separate onboarding state machine and no onboarding flow to skip.

<a id="behavior.tell-budget"></a>
### behavior.tell-budget: at most one Tell per surface per session

**Status:** retired · **Scope:** model · **Old:** §5.1 ("Budget: at most one Tell per surface per session, on the surface's most consequential unpracticed act") · **Replaced by:** [`behavior.tell`](#behavior.tell)

Withdrawn. The code owes a Tell once per Act, before first use, with no per-surface cap and no notion of "most consequential". A surface with five unpractised Acts performs five Tells.

<a id="behavior.escort"></a>
### behavior.escort: a blocked Act carries the person to its gate

**Status:** canon-normative · **Scope:** model · **Old:** §5.2 · **Current:** Framework §7; `Route`, `Offer`

*Replaces: disabled states, validation error summaries, "please complete all required fields".*

Engaging a blocked Act does not do nothing and does not show a message. The element resists at the point of contact (the `Refuse` signature) and then carries the person to the gate: it travels to, scrolls to, or opens the place where the unmet condition lives, and the gate element receives focus already articulated. Three constructs collapse into one mechanism: the disabled control, the error text and the "jump to first error" affordance. A greyed-out button says *you failed to read the rules*. An escort says *come on, it's this way*. Same information, opposite treatment of the person's dignity.

<a id="behavior.ghost"></a>
### behavior.ghost: a destroyed subject leaves a recoverable residue where it was

**Status:** canon-normative · **Scope:** model · **Old:** §5.3 · **Current:** Rules "Destruction"; `Ghosts`, `Residue` in Compose

*Replaces: confirmation dialogs, undo snackbars, trash and archive round-trips.*

A destroyed subject collapses in place and leaves a Ghost: a compressed residue occupying the space the subject held, in the position it held. Pulling the Ghost restores the subject; letting it be lets it go. The undo is **where the thing was**, not in a bar at the bottom of the screen that steals the space and then leaves. There is no modal interruption before the fact and no orphaned report after it.

"Ghost", in this spec, means this and only this. It is unrelated to `convey`'s `ConveyWeight.Ghost`, a decorative tier of a four-level hierarchy. See Rules, "Destruction".

<a id="behavior.ghost-window"></a>
### behavior.ghost-window: the residue's lifetime scales with what was destroyed

**Status:** reference-binding · **Scope:** model · **Old:** §2.1, §5.3 ("for a window proportional to the act's weight") · **Current:** `Reversal.windowMillis`, `Reversal.Windows`

How long a residue stays recoverable is derived, not chosen, and it is derived from the **scope** of what was destroyed (`Detail`, `Item`, `Collection`, `Everything`) and from whether an inverse exists, not from weight: every destruction is `Heavy`, so a window keyed on weight could only ever return one value. The reference values are 4, 10, 30 and 60 seconds, strictly increasing with scope; a destruction with no inverse (`Act.destroyIrreversibly`) has no window, 0, because there is nothing to hold open. The numbers are judgement with no study behind them, and a binding may scale them (`Reversal.Windows`). What is normative is that the window grows with scope and that nothing the person can take back is released early.

<a id="behavior.migration"></a>
### behavior.migration: the empty state is the creation control, which then moves home

**Status:** reference-binding · **Scope:** model · **Old:** §5.4 · **Current:** `Collection` in Compose; `ConveyMigration`; `<convey-migration>`

*Replaces: empty-state illustrations and their explanatory paragraphs.*

An empty collection displays its creation control at full size in the centre of the space the collection will occupy. When the first subject is created, that control performs `Create`, travels to the corner where it will live from now on, and shrinks into it. In one motion, with no words, a person learns what this space is for, how to fill it, and where the button will be for the rest of their life with the product. One element, four jobs (Invite, Locate, Navigate, Identify), zero instructions.

<a id="behavior.yield"></a>
### behavior.yield: progress is a deformation of what you touched

**Status:** canon-normative · **Scope:** model · **Old:** §5.5, Appendix C.4 · **Current:** `Verb.Yield`, `Modifier.yielding`

*Replaces: spinners, progress bars, loading skeletons, "please wait".*

The engaged element deforms under load: a button being pressed into service compresses and fills; a list being fetched thickens its own rows. Progress is never a separate object, because a separate object severs the link between what you touched and what is happening. Indeterminate work deforms rhythmically; determinate work deforms proportionally.

Hiding an element's content and drawing an indicator in its place is a swap, not a Yield. The element stops being itself for the duration. The engaged element must deform **while remaining recognisably itself**, so that at every instant it is visibly the thing that was pressed.

<a id="behavior.first-move"></a>
### behavior.first-move: the zero state is arranged to teach the loop

**Status:** retired · **Scope:** model · **Old:** §5.6 ("The First Move", `Rehearsal`) · **Replaced by:** none

Not carried forward. The old spec called it "the single highest-effort thing in this framework" and proposed a `Rehearsal` state, a composed zero-data arrangement dissolving into ordinary use. No repository implements it and nothing cites it. The aspiration (a first minute that clicks buys a permanent trust that no later polish recovers) is still a good one; it has no clause because it has no mechanism.

<a id="practice.decay"></a>
### practice.decay: ceremony attenuates with familiarity; stakes do not

**Status:** canon-normative · **Scope:** model · **Old:** §6.3 ("Novices and experts want opposite things") · **Current:** `Practice`, `Ceremony` in core

Conveyance optimizes for the person who has never seen this before. The person who has seen it four thousand times wants speed, not pedagogy, and will experience the Tell as a stutter and a heavy weight as molasses. So elements track their own operation count, and ceremony attenuates with it: Tells stop, articulation shortens, weight is permitted to lighten toward a floor. The world's grammar never changes (a `Send` is always a `Send`); only the ceremony attenuates, in the way a skilled musician's motions get smaller. Practice-decay is per element and automatic. There is no "expert mode" toggle, because a toggle is a preference someone has to be told about.

**Reconciliation:** the floor is the class base of the weight: deleting stays Heavy on the ten-thousandth time, because the cost to the person did not change just because their hand got quicker. Practice earns speed, never a reduction in stakes.

<a id="practice.thresholds"></a>
### practice.thresholds: how decay is stepped

**Status:** reference-binding · **Scope:** model · **Old:** §6.3 (no numbers) · **Current:** core `Practice` (stepped); `convey` and `convey-web` (continuous)

Core steps ceremony at 3 uses (Practised) and 20 uses (Fluent) and owes a Tell at zero. `convey` and `convey-web` instead decay continuously toward a floor of 0.4 with a half-life of 5 operations. The two are different curves of one clause, neither is canonical, and none of these numbers is derived from anything.

---

# Conscience

<a id="conscience.tiers"></a>
### conscience.tiers: blocking errors and non-blocking warnings, and the report says which

**Status:** canon-normative · **Scope:** tooling · **Old:** Appendix C.1 · **Current:** `Severity`, `Evidence`, `Finding.witness`, `Conscience.blocks` in core

Audits split into blocking errors and non-blocking warnings, with machine-readable output alongside the human report. Conservative static analysis cannot see every dynamic case, but silence is the more expensive lie: a warning that cannot be proven is still worth emitting and not worth blocking on. Tier assignment is part of the audit's definition. Severity is evidence: an error rests on a fact the declarations or the live registry prove and prints the witness; a finding that rests on inference is a warning. **Honest status:** the reference Conscience emits both tiers and `Conscience.blocks()` reports whether any error exists, but nothing in the shipped build calls it; a product that wants a failing build asserts it from a test.

<a id="conscience.relational"></a>
### conscience.relational: judge the surface as a system

**Status:** canon-normative · **Scope:** tooling · **Old:** none (added 2026-09-07) · **Current:** Framework §12; Rules "Dynamic Conscience recommendations"

Many design failures are relationships between individually valid objects, so Conscience prefers relational findings (three fragments of one action lifecycle, not three IdleWorker warnings) whenever it has the evidence, and becomes smarter by learning more truth rather than by guessing more confidently.

<a id="conscience.reasons-not-switches"></a>
### conscience.reasons-not-switches: judgement audits demand a reason, not a suppression

**Status:** canon-normative · **Scope:** tooling · **Old:** §7 ("Surplusage, not surplus") · **Current:** Framework §§5, 15

No counter can tell which detail was necessary or which chrome could be struck. So the audits that remain judgements report, and accept a stated reason. A waiver is accepted when it says what the element carries; the stating is the whole cost. The absolute rule would have been "eschew surplus", which is cruder and not what Twain wrote. And Conscience never lectures: a failure names the element, names the rule, and offers the compliant construction.

<a id="conscience.audits"></a>
### conscience.audits: what each of the old eleven audits became

**Status:** reference-binding · **Scope:** tooling · **Old:** §7 audit table · **Current:** `Audit`, `Census`, `Label`, the auditor

| # | Old audit | Fate |
|---|---|---|
| 1 | Idle Worker | Kept as `Audit.IdleWorker` ([`employment.four-jobs`](#employment.four-jobs)). A judgement; reported as a warning. |
| 2 | Instruction | Became `Label` construction ([`chrome.names-not-instructions`](#chrome.names-not-instructions)); the four-word test is [retired](#chrome.four-word-rule). |
| 3 | Teleport | Structural: `Place.from` requires an origin. No separate audit. |
| 4 | Orphan Feedback | Not built. Platform Toasts, Dialogs and Spinners are not detected ([`absent.vocabulary`](#absent.vocabulary)). |
| 5 | Duration | Not built, and its premise is narrowed ([`grammar.no-local-timing`](#grammar.no-local-timing)). |
| 6 | Primary Contention | Retired ([`conscience.primary-contention`](#conscience.primary-contention)); replaced by `Audit.HeroOfTheHill`. |
| 7 | Keystone Budget | Retired ([`keystone.budget`](#keystone.budget)). |
| 8 | Reversibility | Structural: `destroy` requires an inverse ([`reversibility.inverse`](#reversibility.inverse)). |
| 9 | Channel | Retired with the constitution ([`channels.global-assignment`](#channels.global-assignment)). |
| 10 | Dead End | Kept as `Audit.DeadEnd` ([`gate.address`](#gate.address)); an error, since a gate whose resolver is not composed is proven. |
| 11 | Necessary Detail | Kept as a judgement run by the auditor ([`test.necessary-detail`](#test.necessary-detail)). |

Audits the reference Conscience has that the old table did not: `AmbientThatWorks` (error), `UnreachableAct` (error), `OrphanedPlace` (error), `CensusMismatch` (error), `MuteInvitation` (warning), `ContestedAddress` (warning), `CrowdedSurface` (warning). `HeroOfTheHill` is a warning that rests on proven evidence. The enum `Audit` is the list; this one is checked against it.

<a id="conscience.primary-contention"></a>
### conscience.primary-contention: more than one primary-rank element is live

**Status:** retired · **Scope:** tooling · **Old:** §7 audit 6, §4.1 · **Replaced by:** [`emphasis.hero-of-the-hill`](#emphasis.hero-of-the-hill)

Withdrawn with colour-as-rank ([`channels.hue-rank`](#channels.hue-rank)). The only contention canon recognizes is for the top of the Act outline.

<a id="census.chrome-per-act"></a>
### census.chrome-per-act: count chrome against acts; report, never enforce

**Status:** canon-normative · **Scope:** tooling · **Old:** §7.1 · **Current:** `Census` in core

Twain's fourth rule, that the personages shall exhibit a sufficient excuse for being there, is the only rule on his list that can be taken as a continuous measurement without a person. The naive metric, elements divided by acts, is wrong, because it punishes any screen holding content; a gallery of fifty photographs is not fifty times worse than a gallery of one. What does not scale with data, and so is worth counting, is **chrome**: the elements that are the product talking rather than its subject matter. Content earns its place by being what the person came for; chrome has to argue for itself. The number is **chrome per act**, reported rather than enforced, because no counter can tell which chrome could be struck without loss.

Two counts are not matters of taste at all, and both are defects: **unreachable acts** (offered, with nothing on screen to reach them by) and **mute invitations** (an element that invites, attached to no act, a promise with nothing behind it).

In the reference Conscience, an unreachable act is an error, because the census proves it. A mute invitation is a warning. The chrome-per-act line is `Census.CROWDED`, 4 chrome elements per act, and crossing it is a warning that asks for an explanation, never a failure; four is a judgement, nothing was fitted to produce it.

<a id="judge.naive-viewer"></a>
### judge.naive-viewer: the auditor's viewer has never seen the product

**Status:** reference-binding · **Scope:** tooling · **Old:** §7.2 · **Current:** `conveyance-auditor`

The audit needs a viewer who has never seen the product. That is a property of what it is *shown*, not of who made it: the first pass receives the rendered image and nothing else (no element names, no source, no frame), and the truth is held back and used only to grade what the first pass already committed to. The framework does not care which model answers. With nothing configured it uses a model running locally with no key and no account, because an audit you must buy before you can try is an audit most people never run; a configured key or endpoint is used when present. The report records which judge answered.

<a id="judge.unreachable-is-not-clean"></a>
### judge.unreachable-is-not-clean: nobody looking is not the same as nothing found

**Status:** canon-normative · **Scope:** tooling · **Old:** §7.2 · **Current:** `conveyance-auditor`

"Nobody was there to look" and "somebody looked and found nothing wrong" are opposite results. The harness says which one happened and never reports the first as the second. A verdict from a small local model and one from a frontier model are not the same evidence, and filing them as though they were is how a measurement decays into a number.

<a id="syllables.pronounced"></a>
### syllables.pronounced: a composable is a word, and can have too many syllables

**Status:** reference-binding · **Scope:** tooling · **Old:** §7.3 · **Current:** `config/detekt/detekt.yml`

A monosyllabic composable that does the job beats a polysyllabic one, for the reason it does in prose: it lands on more people with less effort. What counts as a syllable is what a caller pronounces, not what the signature lists: a parameter with a default is not something anyone says, so `Act.send("invoice.send", invoice, recipientAvatar) { … }` is three syllables however long its declaration reads. The reference enforcement is detekt's `LongParameterList` with `ignoreDefaultParameters`, at five for functions and six for constructors. Those thresholds are a judgement call, not derived. Composables are not exempt; the original configuration exempted them and that was the identical excuse behind the twenty-seven-parameter DSL functions the project's own review of AzNavRail complains about.

<a id="absent.vocabulary"></a>
### absent.vocabulary: what the API refuses to provide is a design decision

**Status:** reference-binding · **Scope:** model · **Old:** Part VIII · **Current:** `Offer`, `Act`, `Gate`

These do not exist in the reference API, and each replaces a construction that exists to compensate for modelling appearance and behavior separately:

~~~text
Toast · Snackbar          reports about elsewhere            → the element settles
Dialog · AlertDialog      interruption before the fact       → weight, then the Ghost
Spinner · ProgressBar     progress detached from cause       → Yield
Tooltip · coach mark      instruction attached to a thing    → the Tell
enabled: Boolean          a rule with no address             → requires(Gate)
duration · easing         local timing decisions             → the grammar
navigate(route)           teleportation                      → Place.from(origin) / Act.enter
EmptyState(text)          a paragraph where a control goes   → the Migration
onSuccess / onError       feedback in a different postcode   → Settled / Refused
~~~

**Honest status.** This is absence by omission. Nothing prevents a product from calling a platform toast or dialog directly, and no audit detects it (old audit 4 was not built). The API is small because each remaining piece does several jobs.

<a id="test.prediction"></a>
### test.prediction: the Prediction Test

**Status:** canon-normative · **Scope:** guidance · **Old:** §9.3 · **Current:** `conveyance-auditor`; demo gallery

Twain's rule that the reader can tell beforehand what each will do is the only one on his list that is a procedure, and it is the acceptance test the framework spent its first draft without. Point at a control the person has never touched. Before they touch it, ask what it will do. Score three ways: **right**, **wrong**, **no idea**. Wrong is worse than no idea, because a wrong prediction means the interface actively misled them. Nothing structural can perform this test: a product can pass every audit and still be unpredictable to a human being. Run it on the three most consequential controls of every surface, on someone who has not seen the product. It takes about four minutes and is worth more than the structural audits put together.

<a id="test.necessary-detail"></a>
### test.necessary-detail: surplusage and omission are a matched pair

**Status:** canon-normative · **Scope:** guidance · **Old:** §7 audit 11, Appendix A · **Current:** `conveyance-auditor`

This framework's most likely failure is its own. Everything pushes hard against text, instruction and explanation, and until Twain's list was applied nothing pushed back. A product can satisfy every structural rule while concealing something a person needed in order to decide. This check is the least automatable one and is **reported, never blocked**, because no tool can tell which detail was necessary. What a tool can do is notice when an Act with Heavy weight or no inverse presents no perceivable signal of either, and say so.

<a id="limits.where-hard"></a>
### limits.where-hard: where Conveyance is hard

**Status:** canon-normative · **Scope:** guidance · **Old:** Part X · **Current:** none (restored)

A framework that only lists its strengths is doing a strip tease.

- **Discoverability of rare features.** Conveyance teaches what is in front of you. A feature used twice a year has no ambient teaching surface and the Tell will never reach it. Such features belong in a deliberate, searchable index (a command surface). Some things are looked up; making that surface excellent beats sprinkling hints.
- **Density-first professional tools.** A trading terminal or a DAW is operated by experts at speed on a grid of thousands of live values. Continuity morphs cost time those users will not spend. Practice-decay ([`practice.decay`](#practice.decay)) handles part of it; the rest is a real limit. The grammar survives at high density. The ceremony does not.
- **Text-first and indexed surfaces.** Marketing pages, documentation, anything that lives or dies by search: prose is the product. The framework applies to the application, not to the essay.
- **Legacy integration.** A screen half-converted is worse than either extreme, because a grammar with holes teaches nothing and the user learns to distrust it. Convert by whole surfaces, never by individual controls.
- **The framework can be complied with and still be bad.** Every audit can pass on a product that is confusing, because audits check structure and conveyance is about whether a person's prediction matches the world. The test that matters cannot be automated: hand it to someone who has never seen it, say nothing, and watch ([`test.prediction`](#test.prediction)).

<a id="portability.spatial-normative"></a>
### portability.spatial-normative: spatial relationships are normative; rendering details are not

**Status:** canon-normative · **Scope:** grammar · **Old:** Part X ("Cross-platform grammar drift") · **Current:** `Signature` in core

A verb's signature must be recognizably the same on phone, desktop and web, while respecting each platform's conventions. This is the hardest engineering problem in the framework, and the resolution is that spatial relationships are normative and rendering details are not: `Enter` must always grow from its origin, but how far and how fast is platform-owned.

<a id="haptics.voices"></a>
### haptics.voices: two voices and no more

**Status:** reference-binding · **Scope:** model · **Old:** Appendix C.2 · **Current:** `HapticVoice` in core

Haptics carry kind as well as magnitude, in two voices: **commit** (you did a thing that took effect) and **modeChange** (the world you are operating in is now a different world). Magnitude modulates each voice's intensity. Nothing fires per drag frame; a cycler speaks once, when it commits, not on each step through its options. A product may extend the vocabulary when another distinction is genuinely learnable on the hardware.

---

# The typography profile

Everything above governs *behavior*. Parts XI and XII govern *composition*: what text looks like before anyone touches anything. They are restored here in full, because the two libraries that implement them have no other authority to cite.

**Scope of these clauses.** They describe a profile, not the core model: the Act model needs no type solver, and this repository's SDK contains none. They are implemented by [`convey`](https://github.com/HereLiesAz/convey) (`ConveyDesign`, `ConveyBody`) and [`convey-web`](https://github.com/HereLiesAz/convey-web) (`<convey-design>`, `<convey-body>`). Status is therefore **reference-binding** throughout. The old spec marked both Parts "specification only, not yet implemented" and asked that any drift between the text and the eventual implementation be treated as a bug in one of the two; both now exist, and that instruction stands.

## The Design Block

*Original framing, §11:* static typography is not exempt from the discipline of [`one-element.identity`](#one-element.identity) just because nothing is animating: a page that a person reads once and never operates still teaches, by its shape, whether the product is considered or careless.

<a id="design.premise"></a>
### design.premise: a Design block is composed, not styled

**Status:** reference-binding · **Scope:** typography · **Old:** §11.1 · **Current:** `convey`, `convey-web` (no SDK counterpart)

`DESIGN` is a container, the way `Title`, `Header 1`, `Header 2`, `Header 3`, and `Body` are semantic levels — each carrying a nominal size, weight, and alignment the way an HTML heading carries a default style. The difference is that nothing inside a `DESIGN` block keeps its nominal value unmodified. A solver adjusts kerning, leading, size, condensation, and weight across every line inside the block until the block's own outline — its silhouette, traced along the edges its lines actually occupy — reads as an intentionally composed geometric shape, not an accident of whatever the content happened to measure.

**Balance over symmetry.** The target is not a mirrored, centered block. Some of the best compositions are meant to swoop — an elongated-comma silhouette, heavy at one end and trailing to a point at the other, is a legitimate, deliberately asymmetric target shape, not a failure to center. What the solver enforces is *balance*: an asymmetric arrangement that still reads as counterweighted, the way a Swiss-style layout holds together off-center because a consistent underlying system carries it. Symmetry is one possible balanced outcome, never the goal itself.

The swoop is **emergent, not literal.** `DESIGN` never bends a baseline or sets text on a path. Every line stays straight and horizontal. The silhouette is a byproduct of stacking lines of differing width, alignment, and column placement — the same way a staircase reads as a diagonal without any single stair being anything but flat and level.

<a id="design.scale"></a>
### design.scale: one ratio produces every level

**Status:** reference-binding · **Scope:** typography · **Old:** §11.2 · **Current:** `convey`, `convey-web` (no SDK counterpart)

`Title`, `Header 1`, `Header 2`, `Header 3`, `Body` (and any level a platform wants to add between or beyond these) are not five independently tuned presets. Each level's nominal size is `base × ratio^n`, where `ratio` is a single named modular-scale constant (in the tradition of Bringhurst's modular scale — a perfect fourth, a perfect fifth, the golden ratio, whatever the design system picks) and `n` is the level's distance from `Body` in the hierarchy. One constant produces the whole scale, the same way one interval produces a musical scale — there are no five hand-picked numbers to keep in sync.

Weight and condensation follow the same hierarchy but are not required to follow the same ratio; a design system may choose to express hierarchy mostly through size, mostly through weight, or a blend, so long as the ordering is monotonic — a `Header 1` never reads lighter or smaller than a `Header 2` after the solver runs.

<a id="design.ink-score"></a>
### design.ink-score: ink score is a ratio tool

**Status:** reference-binding · **Scope:** typography · **Old:** §11.3 · **Current:** `convey`, `convey-web` (no SDK counterpart)

The solver needs a computable proxy for "how much visual weight a line carries" in order to compare lines and levels against each other. This is not a rendering-accurate ink-coverage measurement — it is a ratio tool, good enough to compare two lines against each other, not to predict printed toner:

~~~
inkScore(block) = Σ_chars advanceWidth(char, wdth) × fontSize² × strokeWeightFactor(wght)
strokeWeightFactor(wght) = wght / 400
~~~

`fontSize` is squared because visual mass scales roughly with area, not with linear height. `strokeWeightFactor` is normalized against 400 (a typeface's Regular weight) so a Regular-weight line has a factor of exactly 1.

<a id="design.solve-modes"></a>
### design.solve-modes: two solve modes, one lever order

**Status:** reference-binding · **Scope:** typography · **Old:** §11.4 · **Current:** `convey`, `convey-web` (no SDK counterpart)

Every line inside a `DESIGN` block resolves under one of two modes, chosen per line by whether it participates in a column relationship ([design.column-inheritance](#design.column-inheritance)) with another line:

- **Hierarchy-balance mode** — a freestanding line (no column relationship) solves toward an *ink-score share* of its semantic level: the ratio between its `inkScore` and the block's total `inkScore` should approximate the ratio implied by the modular scale ([design.scale](#design.scale)). This is the mode that makes a `Title` visually dominate a `Body` line even when the `Body` line has far more characters.
- **Column-fill mode** — a line with a column relationship solves toward a *rendered-width target* instead: filling its assigned column, not matching an ink-score share.

Both modes share one variable-priority order, and it does not change between them:

~~~
1. size            — the primary lever
2. weight          — second
3. condensation    — third
4. tracking/kerning — last resort, fine-tune only
~~~

The solver exhausts each lever's reasonable range before touching the next. Tracking is never the first thing that moves — a block that visibly "just kerned tighter" to hit a target has failed the same way a paragraph that visibly justifies with huge gaps has failed. Size, weight, and condensation are expected to do the real work; tracking absorbs whatever's left over.

<a id="design.column-inheritance"></a>
### design.column-inheritance: a line's natural width carves columns

**Status:** reference-binding · **Scope:** typography · **Old:** §11.5 · **Current:** `convey`, `convey-web` (no SDK counterpart)

A line's own **natural width** (its unforced, nominal rendered width) plus its alignment implicitly carves the block's full measure into columns. A left-aligned tagline whose natural width is `W`, inside a block of full width `F`, creates column 1 = `[0, W]` and column 2 = `[W, F]` — nothing renders in column 2 yet, but the grid now exists, and a later line can target it.

**Column-targeting decision tree**, evaluated in order:

1. **Explicit override always wins.** A developer-specified alignment or column target on a line is never second-guessed.
2. **If the defining line is justified (full-width),** the inheriting line also targets full width — there is no leftover column to inherit, because there was no leftover.
3. **If the defining line is left- or right-aligned** (one fitted column, one empty remainder), the inheriting line targets the *empty* column by default, resized in size/weight/condensation to fill it.
4. **If the defining line is centered** (two symmetric side margins, no single empty column), the inheriting line either splits multi-part content across both side slots, or — for single-string content — centers itself the same way the defining line does.
5. **If the target column is too narrow to hold the inheriting content reasonably even at minimum size,** apply the mirror-fallback rule ([design.mirror-fallback](#design.mirror-fallback)) instead of forcing an unreadable fit.

<a id="design.mirror-fallback"></a>
### design.mirror-fallback: when the leftover cannot hold it, mirror the shape

**Status:** reference-binding · **Scope:** typography · **Old:** §11.6 · **Current:** `convey`, `convey-web` (no SDK counterpart)

This is one rule, applied self-similarly at both the line level (within a `DESIGN` block) and the block level (across a page — [design.cross-block](#design.cross-block)):

> When a later element is meant to inherit the leftover space an earlier element carved out, but that leftover space cannot reasonably hold the later element's content even at minimum size/weight/condensation, the later element abandons the leftover-column target. Instead, it mirrors the earlier element's **entire shape**, reflected to the opposite edge of the shared measure.

Within a block, this needs no title or hierarchy line to anchor to — it applies directly between any two lines. A two-line block where line 2's content doesn't fit line 1's leftover column doesn't force an unreadable fit; line 2 mirrors line 1's whole shape from the opposite side of the block's full width. A three-line block behaves the same way between whichever pair of lines the too-narrow case actually arises.

<a id="design.cross-block"></a>
### design.cross-block: blocks on one page relate as lines do

**Status:** reference-binding · **Scope:** typography · **Old:** §11.7 · **Current:** `convey`, `convey-web` (no SDK counterpart)

`DESIGN` blocks on the same page or screen are not solved in isolation — the same relationship that holds between lines inside one block holds between blocks on one page, one level up:

- **Width.** A block that does not span the full screen width sets a measure the same way a line's natural width does. The next block treats the *entire screen width* — not its own local content — as what it needs to balance against, and the column-inheritance tree in [design.column-inheritance](#design.column-inheritance) applies one level up: block 1's alignment carves screen-width columns; block 2 inherits, fills, or ([design.mirror-fallback](#design.mirror-fallback)) mirrors.
- **Height.** If a later block has fewer lines than an earlier one it relates to (two lines against three, say), its lines resize so its total height balances against — approaches, rather than exactly matches — the earlier block's total height, the same way a shorter line's size/weight/condensation is pushed to hold its ink-score share within a block.
- **Three or more blocks.** The balancing is not a single pair repeated once; it is spread across every block on the page. The working model is that each block relates to the **accumulated shape** of every block before it — not to the immediately preceding block alone — so a third block's width and height targets already carry the balance struck between the first two. This keeps the mechanism self-similar (one rule, applied incrementally) rather than requiring a separate simultaneous-solve step across all blocks at once; a design system that finds the accumulated-shape model insufficient for a specific composition can still override any block explicitly ([design.column-inheritance](#design.column-inheritance), rule 1, promoted to block level).

<a id="design.interactive-text"></a>
### design.interactive-text: an Act inside a block gets no composition exemption

**Status:** reference-binding · **Scope:** typography · **Old:** §11.8 · **Current:** `convey`, `convey-web` (no SDK counterpart)

A line (or a run within a line) that is itself an Act does not get a composition exemption. It solves for size/weight/condensation/tracking exactly like any other line, and separately carries the Decoration channel ([text.act-decoration](#text.act-decoration)) required of any interactive text, static and persistent, with the Tell ([behavior.tell](#behavior.tell)) teaching it once on first encounter. The solver never treats Decoration as a lever — it is not something size/weight/condensation/tracking are traded against, the same way `Elevation`'s reversibility signal is never sacrificed to hit a layout target elsewhere in the framework.

**Reconciliation:** the Tell is taught once per element, with no per-surface budget ([behavior.tell-budget](#behavior.tell-budget)). Decoration is `convey`'s `ConveyActText` and `convey-web`'s `<convey-act-text>`; see [text.act-decoration](#text.act-decoration).

<a id="design.limits"></a>
### design.limits: what Design does not do

**Status:** reference-binding · **Scope:** typography · **Old:** §11.9 · **Current:** `convey`, `convey-web` (no SDK counterpart)

`DESIGN` does not lay out images, does not manage spacing between unrelated blocks, and does not choose a typeface — it operates entirely within the axes a variable font (or a family of discrete weights/widths, degraded gracefully) already exposes. It is a composition solver for text that has already been placed in blocks and given semantic levels, not a page-layout engine.


## The Body Block

*Original framing, §12:* Part XI governs headings, the small number of dominant, occasional lines a page uses to establish hierarchy. Most of what a person actually reads is prose, run at length, in the roles conventional typesetting has always given it: a paragraph, a block quote, a caption. The Body Block is the Design Block's sibling for that text, not its replacement: `CONVEY BODY` never touches what a paragraph *is* (its semantic role, its place in the accessibility tree, its place in the document); it only adds a layer of motion and weight on top of a role that was already there.

<a id="body.premise"></a>
### body.premise: inside a Body block everything is alive, uniformly

**Status:** reference-binding · **Scope:** typography · **Old:** §12.1 · **Current:** `convey`, `convey-web` (no SDK counterpart)

`CONVEY BODY` is a container, the way `DESIGN` is, but for the tier below heading hierarchy: `Paragraph`, `Quote`, and whatever other body-level role a platform needs (a caption, a list item's prose, and so on). Where `DESIGN` solves a static composition once, `CONVEY BODY` is continuously alive: the text inside it is classified, its weight is not fixed, and every line performs a mandatory entrance as it is scrolled into view. None of this is offered per line the way `DESIGN`'s `motion` field is ([text.act-decoration](#text.act-decoration)'s "offered, never assumed" governs *interactive* text specifically) — inside a `CONVEY BODY` block, it applies to everything, uniformly, because prose read at length that sometimes moves and sometimes doesn't reads as broken in a way an occasional heading does not. The uniformity is the point: a person should never wonder why this paragraph got the treatment and the next one didn't.

**Reconciliation:** "mandatory" is a property of this profile's container, not of Conveyance. A product that does not want this treatment does not use a Body block; it does not get a Body block with the treatment off. Text motion elsewhere stays [offered, never assumed](#text.animation-offered).

<a id="body.classification"></a>
### body.classification: one classification pass, two outputs

**Status:** reference-binding · **Scope:** typography · **Old:** §12.2 · **Current:** `convey`, `convey-web` (no SDK counterpart)

`CONVEY BODY` runs the same verb/noun classification already built for kinetic typography (`ConveyVerbLexicon`/`ConveyNounLexicon`, the WordNet+VerbNet engine `ConveyKineticSentence`/`ConveySvoScene` already drive from) once per block of text, and that single pass produces both of the next two sections' inputs. This is a direct instance of [text.act-decoration](#text.act-decoration)'s rule that a text Act's motion "draws from the kinetic-typography vocabulary already in the framework rather than a separate, invented gesture" — extended here from Acts to body prose generally: one classification engine, reused, not a second one built to match.

<a id="body.emotive-motion"></a>
### body.emotive-motion: classification drives idle motion

**Status:** reference-binding · **Scope:** typography · **Old:** §12.3 · **Current:** `convey`, `convey-web` (no SDK counterpart)

Each word or sentence's classification maps to an idle-motion profile the same way a verb class already reduces to one via the kinetic engine's own `toConveyLife()`-style conversion — the exact mechanism `ConveyKineticSentence` uses to give a sentence's words per-word idle motion from their verb classification today. `CONVEY BODY` is not inventing a new mapping; it is applying the existing one at paragraph scale instead of single-sentence scale.

<a id="body.fluid-weight"></a>
### body.fluid-weight: weight follows what the prose says

**Status:** reference-binding · **Scope:** typography · **Old:** §12.4 · **Current:** `convey`, `convey-web` (no SDK counterpart)

Where `DESIGN` fixes a nominal weight per semantic level (`Title` heavier than `Body`, monotonically), `CONVEY BODY` has no such fixed point — a `Paragraph`'s weight is a function of what the paragraph actually says, word by word, computed from the same classification pass as [body.emotive-motion](#body.emotive-motion). A passage animate with intense, forceful verbs should read visibly heavier than one built from mild, stative ones, the same intuition `inkScore` ([design.ink-score](#design.ink-score)) already formalizes for comparing lines — here spent as a lever the solver actively varies, not just a ratio it measures.

<a id="body.scroll-entrance"></a>
### body.scroll-entrance: every line enters on the scroll timeline, by role

**Status:** reference-binding · **Scope:** typography · **Old:** §12.5 · **Current:** `convey`, `convey-web` (no SDK counterpart)

Every line inside a `CONVEY BODY` block performs an entrance transform as it is scrolled into view, keyed to its role's assigned **direction**: a `Paragraph` enters horizontally, a `Quote` enters vertically — each role gets one direction, applied consistently, the same discipline [grammar.exclusivity](#grammar.exclusivity)'s motion grammar already requires of every other verb signature in the framework. The transform is driven by real, continuous scroll position, not fired once and forgotten: as the block's own scroll offset moves a line through the viewport, its translation resolves toward identity, the way `ConveyEnter`'s destination resolves toward its origin's bounds, except continuously re-evaluated against scroll rather than settled once at composition time.

This is the Position channel ([channels.reference-map](#channels.reference-map) — "relationship and origin, where a thing came from and belongs"), not a new channel: a `CONVEY BODY` line's position genuinely does carry where it came from, just resolved against a scroll timeline instead of a static layout pass.

`CONVEY BODY` owns its own scroll container — it does not read an externally supplied scroll state — because the entrance transform needs authoritative, unshared knowledge of exactly where every line sits relative to the viewport at every frame. A platform without a native scroll-linked-animation primitive (Compose has none today) has to build one to implement this Part; that is real, new infrastructure, not a wrapper over something that already exists.

**Reconciliation:** "the discipline Law 3's motion grammar already requires" is [grammar.exclusivity](#grammar.exclusivity), whose universal form is narrowed: this entrance is *speaking* motion (it says where a line came from), which is why one direction per role is the right discipline here. The Position channel named above is the reference mapping ([channels.reference-map](#channels.reference-map)).

<a id="body.limits"></a>
### body.limits: what Body does not do

**Status:** reference-binding · **Scope:** typography · **Old:** §12.6 · **Current:** `convey`, `convey-web` (no SDK counterpart)

`CONVEY BODY` does not choose a paragraph's semantic role, does not manage inter-block spacing, and does not replace `DESIGN` for anything that belongs at heading scale — a page composes both, `DESIGN` for its headings and `CONVEY BODY` for everything read at length beneath them, the same way a real document has always used both a heading hierarchy and body copy without one subsuming the other.


---

# Retired in bulk

These parts of the old spec have no clause of their own.

<a id="adopt.five-steps"></a>
### adopt.five-steps: the five-step adoption path and the grading scale

**Status:** retired · **Scope:** guidance · **Old:** §9.1, §9.2, §9.4 · **Replaced by:** [`GETTING-STARTED.md`](GETTING-STARTED.md)

The old Part IX told a team to inventory the verbs, assign the channels, collapse the feedback, wire continuity and name the Keystone, scored an existing product 0 to 2 on nine axes (including Channel discipline and Keystone discipline), and walked through a "Send invoice" example. Two of the five steps and two of the nine axes depend on retired clauses ([`channels.global-assignment`](#channels.global-assignment), [`keystone.budget`](#keystone.budget)), so the process is withdrawn rather than patched. The worked example survives, corrected, as the first sample in Getting started.

<a id="appendix.one-page"></a>
### appendix.one-page: the one-page summary and the Compose sketch

**Status:** retired · **Scope:** guidance · **Old:** Appendix A ("The Whole Framework, One Page"), Appendix B ("Reference Binding Sketch") · **Replaced by:** Framework Appendices A to D; the real Compose binding

Both summarized the old Laws, six nouns, eight verbs, channel assignments and eleven audits, and so were wrong in several places the moment the rewrite landed. Appendix B sketched a Compose API (`Act(identity, consequence, requires, inverse, content)`) that is not the API that shipped. Neither is kept.

---

# Citation map

Old references to the clause that now answers them. The old spec is `27339e6:docs/CONVEYANCE-FRAMEWORK.md`.

| Old reference (`27339e6`) | Clause(s) |
|---|---|
| §0 (two-sided rule, derive) | [`foundation.two-sided`](#foundation.two-sided), [`foundation.derive`](#foundation.derive), [`foundation.affordance-premise`](#foundation.affordance-premise) |
| Part I, "The rules are Twain's" | [`twain.mechanisms`](#twain.mechanisms) |
| Law 1 (One Element) | [`one-element.identity`](#one-element.identity), [`one-element.per-element`](#one-element.per-element), [`one-element.durable-process`](#one-element.durable-process) |
| Law 2 (Continuity) | [`continuity.antecedent`](#continuity.antecedent), [`continuity.root`](#continuity.root), [`place.from-or-root`](#place.from-or-root), [`continuity.root-budget`](#continuity.root-budget) (retired) |
| Law 3 (Grammar) | [`grammar.exclusivity`](#grammar.exclusivity), [`grammar.signature-structural`](#grammar.signature-structural), [`grammar.no-local-timing`](#grammar.no-local-timing) |
| Law 4 (Employment) | [`employment.four-jobs`](#employment.four-jobs), [`employment.derivation`](#employment.derivation), [`employment.ambient`](#employment.ambient), [`employment.ambient-budget`](#employment.ambient-budget) (retired) |
| Law 5 (Benefit of the Doubt) | [`benefit.principle`](#benefit.principle), [`gate.gated-vs-dead`](#gate.gated-vs-dead), [`reversibility.inverse`](#reversibility.inverse) |
| Part II (Lexicon), §2.1 to §2.4 | [`lexicon.nouns`](#lexicon.nouns), [`act.states`](#act.states), [`act.consequence-required`](#act.consequence-required), [`gate.address`](#gate.address), [`place.from-or-root`](#place.from-or-root), [`reversibility.inverse`](#reversibility.inverse) |
| §2.5 Keystone | [`keystone.budget`](#keystone.budget) (retired), [`emphasis.ladder`](#emphasis.ladder) replaces it |
| Part III (Motion Grammar), §3.1 to §3.3 | [`grammar.verbs`](#grammar.verbs), [`grammar.exclusivity`](#grammar.exclusivity), [`grammar.no-local-timing`](#grammar.no-local-timing), [`weight.inertia`](#weight.inertia), [`grammar.reduced`](#grammar.reduced) |
| Part IV (Channel Economy), §4.1 | [`channels.reference-map`](#channels.reference-map), [`channels.learned-language`](#channels.learned-language), [`channels.global-assignment`](#channels.global-assignment), [`channels.hue-rank`](#channels.hue-rank) (retired) |
| Part IV §4.2 (Text as an Act) | [`text.act-decoration`](#text.act-decoration), [`text.animation-offered`](#text.animation-offered) |
| Part IV §4.3 (Job enum). Downstream code that cites bare "Part IV" for the jobs means this. | [`employment.jobs`](#employment.jobs) |
| Part IV, bare, as used for elevation = reversibility | [`channels.elevation-reversibility`](#channels.elevation-reversibility) |
| §5.1 Tell | [`behavior.tell`](#behavior.tell), [`behavior.tell-budget`](#behavior.tell-budget) (retired) |
| §5.2 Escort | [`behavior.escort`](#behavior.escort) |
| §5.3 Ghost | [`behavior.ghost`](#behavior.ghost), [`behavior.ghost-window`](#behavior.ghost-window) |
| §5.4 Migration | [`behavior.migration`](#behavior.migration) |
| §5.5 Yield | [`behavior.yield`](#behavior.yield) |
| §5.6 First Move | [`behavior.first-move`](#behavior.first-move) (retired) |
| §6.1 Text is not banned. Instruction is. | [`chrome.names-not-instructions`](#chrome.names-not-instructions), [`chrome.four-word-rule`](#chrome.four-word-rule) (retired) |
| §6.2 Accessibility layer | [`access.semantic-layer`](#access.semantic-layer) |
| §6.3 Practice-decay | [`practice.decay`](#practice.decay), [`practice.thresholds`](#practice.thresholds) |
| Part VII Conscience, audit table | [`conscience.audits`](#conscience.audits), [`conscience.tiers`](#conscience.tiers), [`conscience.reasons-not-switches`](#conscience.reasons-not-switches), [`conscience.relational`](#conscience.relational) |
| §7.1 Census | [`census.chrome-per-act`](#census.chrome-per-act) |
| §7.2 The judge | [`judge.naive-viewer`](#judge.naive-viewer), [`judge.unreachable-is-not-clean`](#judge.unreachable-is-not-clean) |
| §7.3 Syllables | [`syllables.pronounced`](#syllables.pronounced) |
| Part VIII Absent Vocabulary | [`absent.vocabulary`](#absent.vocabulary) |
| §9.1, §9.2, §9.4 | [`adopt.five-steps`](#adopt.five-steps) (retired) |
| §9.3 Prediction Test | [`test.prediction`](#test.prediction) |
| Part X Where This Is Hard | [`limits.where-hard`](#limits.where-hard), [`portability.spatial-normative`](#portability.spatial-normative) |
| Part XI Design Block, §11.1 to §11.9 | [`design.premise`](#design.premise), [`design.scale`](#design.scale), [`design.ink-score`](#design.ink-score), [`design.solve-modes`](#design.solve-modes), [`design.column-inheritance`](#design.column-inheritance), [`design.mirror-fallback`](#design.mirror-fallback), [`design.cross-block`](#design.cross-block), [`design.interactive-text`](#design.interactive-text), [`design.limits`](#design.limits) |
| Part XII Body Block, §12.1 to §12.6 | [`body.premise`](#body.premise), [`body.classification`](#body.classification), [`body.emotive-motion`](#body.emotive-motion), [`body.fluid-weight`](#body.fluid-weight), [`body.scroll-entrance`](#body.scroll-entrance), [`body.limits`](#body.limits) |
| Appendix A, Appendix B | [`appendix.one-page`](#appendix.one-page) (retired) |
| Appendix C.1 (conscience tiers) | [`conscience.tiers`](#conscience.tiers) |
| Appendix C.2 (haptic voices) | [`haptics.voices`](#haptics.voices) |
| Appendix C.3 (per-element state) | [`one-element.per-element`](#one-element.per-element) |
| Appendix C.4 (Yield is not a swap) | [`behavior.yield`](#behavior.yield) |

---

# Citations found in the downstream repositories

Every `Law n`, `Part N` and `§N.M` reference found in `convey`, `convey-web` and this repository's own sources and docs on 2026-12-02, with the clause each should cite. **The owners of those repositories should re-point these.** A citation to the current framework by section ("`CONVEYANCE-FRAMEWORK.md` §11") is valid only when it means Act emphasis; those are listed as already correct.

### `convey`

| File | Cites | Should cite |
|---|---|---|
| `AGENTS.md`, `LIBRARY.md` | Law 2, Law 4, "Part IV", §4.2, §6.3, Part XI, §11.7, Part XII, §12.5 | [`continuity.antecedent`](#continuity.antecedent), [`employment.four-jobs`](#employment.four-jobs), [`employment.jobs`](#employment.jobs), [`text.act-decoration`](#text.act-decoration), [`practice.decay`](#practice.decay), [`design.premise`](#design.premise), [`design.cross-block`](#design.cross-block), [`body.premise`](#body.premise), [`body.scroll-entrance`](#body.scroll-entrance). Both also say "11 ConveyJobs"; there are twelve ([`employment.jobs`](#employment.jobs)). |
| `ConveyEmployment.kt` | "Part IV (Channel Economy)" for the jobs; "Law 4" with the quoted rule | [`employment.jobs`](#employment.jobs), [`employment.four-jobs`](#employment.four-jobs). Also carries `ambientBudget`, [retired](#employment.ambient-budget). |
| `ConveyPractice.kt` | §6.3 | [`practice.decay`](#practice.decay), [`practice.thresholds`](#practice.thresholds) |
| `foundation/ConveyEnter.kt` | Law 2 | [`continuity.antecedent`](#continuity.antecedent) |
| `foundation/ConveyOffer.kt` | Law 4, "the act's owed fourth job" | [`employment.four-jobs`](#employment.four-jobs). Law 4 owes no particular job; Interrupt is one of twelve ([`employment.four-jobs`](#employment.four-jobs), Reconciliation). |
| `foundation/ConveyDecoration.kt` | Part IV §4.2 | [`text.act-decoration`](#text.act-decoration) |
| `foundation/ConveyCard.kt` | "channel table (Part IV)", elevation | [`channels.elevation-reversibility`](#channels.elevation-reversibility) |
| `foundation/ConveyDesign.kt`, `ConveyDesignSolverTest.kt` | Part XI; §11.2 to §11.7; §4.2 | [`design.premise`](#design.premise) through [`design.cross-block`](#design.cross-block); [`text.act-decoration`](#text.act-decoration) |
| `foundation/ConveyBody.kt`, `dev-app/.../Dev.kt` | Part XI, Part XII; §12.2 to §12.5; §4.2 | [`body.classification`](#body.classification), [`body.emotive-motion`](#body.emotive-motion), [`body.fluid-weight`](#body.fluid-weight), [`body.scroll-entrance`](#body.scroll-entrance); [`text.animation-offered`](#text.animation-offered) |
| `foundation/ConveyScrollParallax.kt` | §12.5 | [`body.scroll-entrance`](#body.scroll-entrance) |
| `ConveyWeight.kt` and docs | four tiers, `maxPrimary` | [`emphasis.ladder`](#emphasis.ladder), [`emphasis.no-quota`](#emphasis.no-quota); naming per [`COMPATIBILITY.md`](COMPATIBILITY.md#weight-and-actemphasis) |

### `convey-web`

| File | Cites | Should cite |
|---|---|---|
| `AGENTS.md`, `README.md` | Law 2, Law 4, Part IV, XI, XII; §4.2, §6.3, §11.7, §12.5 | as for `convey`. Its "`CONVEYANCE-FRAMEWORK.md` §11 and Appendix B" is **valid**: it means Act emphasis ([`emphasis.ladder`](#emphasis.ladder)). |
| `src/weight.ts` | "`CONVEYANCE-FRAMEWORK.md` §11, Act emphasis" | valid; add [`emphasis.hero-of-the-hill`](#emphasis.hero-of-the-hill) |
| `src/employment.ts` | "Channel Economy", Law 4, Part IV | [`employment.jobs`](#employment.jobs), [`employment.four-jobs`](#employment.four-jobs); carries [retired](#employment.ambient-budget) `ambientBudget` |
| `src/enter.ts` | Law 2 | [`continuity.antecedent`](#continuity.antecedent) |
| `src/offer.ts` | Law 4, "owed fourth job" | [`employment.four-jobs`](#employment.four-jobs) |
| `src/practice.ts` | §6.3 | [`practice.decay`](#practice.decay), [`practice.thresholds`](#practice.thresholds) |
| `src/decoration.ts` | Part IV §4.2 | [`text.act-decoration`](#text.act-decoration) |
| `src/components/card.ts` | Part IV, elevation | [`channels.elevation-reversibility`](#channels.elevation-reversibility) |
| `src/components/design.ts` | Part XI; §11.2 to §11.7; §4.2 | [`design.premise`](#design.premise) through [`design.cross-block`](#design.cross-block); [`text.act-decoration`](#text.act-decoration) |
| `src/kinetic/body.ts` | Part XI, XII; §12.2 to §12.5; §4.2 | [`body.classification`](#body.classification) through [`body.scroll-entrance`](#body.scroll-entrance); [`text.animation-offered`](#text.animation-offered) |
| `src/scroll-parallax.ts` | §12.5 | [`body.scroll-entrance`](#body.scroll-entrance) |
| `dist/*.d.ts` | all of the above | generated from the sources; regenerate, do not edit |

### This repository

| File | Cites | Should cite |
|---|---|---|
| `conveyance-core/.../ActState.kt` | Law 1 | [`one-element.identity`](#one-element.identity), [`act.states`](#act.states) |
| `conveyance-core/.../Gate.kt:29` | "framework spec, §6.2" | [`access.semantic-layer`](#access.semantic-layer). Section 6 of the *current* framework is Continuity, so this citation points at the wrong text. |
| `conveyance-compose/.../Offer.kt` | Law 1; Law 4 ("the one Law 4 already requires of any element that can start something") | [`one-element.identity`](#one-element.identity); [`employment.four-jobs`](#employment.four-jobs). The second claim is wrong: Law 4 requires four jobs of any kind, not Interrupt. |
| `conveyance-compose/.../Places.kt`, `PlacesTest.kt` | Law 2 | [`continuity.antecedent`](#continuity.antecedent) |
| `conveyance-demo/.../Gallery.kt` | "the Prediction Test" | [`test.prediction`](#test.prediction) |


---

# Clauses downstream code still carries that canon retired

For convenience; each is a retired clause with live enforcement elsewhere.

| Retired clause | Where it lives on |
|---|---|
| [`employment.ambient-budget`](#employment.ambient-budget) | `convey` and `convey-web` (`ambientBudget = 3`) |
| [`emphasis.no-quota`](#emphasis.no-quota) / [`conscience.primary-contention`](#conscience.primary-contention) | `convey` `ConveyWeight` (`maxPrimary = 3`); `convey` docs (`LIBRARY.md`, `AGENTS.md`) still describe four tiers and the quota |
| [`channels.hue-rank`](#channels.hue-rank) | Anywhere hue is wired to priority |
| [`behavior.tell-budget`](#behavior.tell-budget) | Any per-surface Tell cap |
| [`grammar.no-local-timing`](#grammar.no-local-timing) (universal form) | `convey` and `convey-web` expose duration scales and free-string motion meanings, which is allowed for non-consequence motion and is a breach for consequence motion |
