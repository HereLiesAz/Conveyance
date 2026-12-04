# conveyance-core

Kotlin Multiplatform, common code only: no UI toolkit, no platform API, no runtime dependency. It compiles for Android, desktop JVM, JS, wasmJs and iOS (`iosArm64`, `iosSimulatorArm64`; built only on a macOS host, so the GitHub Packages release runs on macOS and the JitPack build, on Linux, carries no iOS klibs). This module is the semantic model that a rendered interface agrees with.

If you want Compose components, see [`conveyance-compose`](../conveyance-compose/README.md). If you want the philosophy, read the [manifesto](../README.md). The [framework spec](../docs/CONVEYANCE-FRAMEWORK.md) explains how the SDK translates that philosophy into code.

---

## Act

Everything a person can do is an `Act`, made through one of the consequence factories:

~~~kotlin
val send = Act.send(
    id = "invoice.send",
    subject = SubjectId("invoice.41"),
    to = recipientAvatar,
    requires = listOf(
        Gate(
            id = "recipient.chosen",
            livesAt = recipientField,
        ) { recipient != null },
    ),
    emphasis = ActEmphasis.Primary,
)
~~~

An Act carries facts the framework can reason from:

- consequence;
- target;
- scope;
- Gates;
- inverse where one exists, checked at construction to undo this Act (same subject, and for an alteration the same property; for a reveal, the same element);
- functional emphasis;
- `crossesNetwork`: whether the act is only complete once a remote party has it. Every factory takes it; `Act.send` defaults it to `true`, every other verb to `false`. A send to a local outbox declares `false`, a pin saved to a server declares `true`. A binding that holds an act while the connection is gone (convey-web's `<convey-tether>`) reads it. Since 0.5.6.

The framework derives:

- `act.verb`;
- `act.signature`;
- `act.weight`;
- `act.reversible`: true when the Act has an inverse, or when its consequence is `Enter` (the framework renders Return itself) or `Reveal` (what was disclosed can be put away again);
- `act.state()`.

`Act.engage` is a suspending call and cooperates with cancellation: a cancelled caller sees the cancellation, not a `Refused(Interrupted)` outcome. A `perform` that throws is reported as `Refused(Interrupted)`.

The rule is simple: if the model already knows the answer, do not make the developer type it again.

---

## Act emphasis

Every Act declares an `ActEmphasis` token:

~~~text
Heroic
Primary
Secondary
Tertiary
Supporting
~~~

This is an **Act hierarchy**. It describes how important the Act's function is relative to the other Acts on the screen. It is not Employment, element rank, or UI state.

The hierarchy is analogous to a document outline: Heroic is the title-level Act, then Primary, Secondary, Tertiary, and Supporting descend through the outline.

A screen may present at most one Heroic Act. If two or more visible Acts claim Heroic, the declarations remain intact but the presented hierarchy resolves one rung lower:

~~~text
Heroic     → Primary
Primary    → Secondary
Secondary  → Tertiary
Tertiary   → Supporting
Supporting → Supporting
~~~

Conscience reports that conflict as `HeroOfTheHill`.

The token does not prescribe appearance. A binding or product theme decides how resolved emphasis becomes shape, typography, color, motion, space, haptics, sound, or surrounding response.

There is no keystone boolean and no product-level keystone list.

---

## Gates

A `Gate` is a resolvable blocker, not just a boolean.

~~~kotlin
Gate(
    id = "recipient.chosen",
    livesAt = recipientField,
) { recipient != null }
~~~

`livesAt` is required because a blocked Act should be able to lead toward something useful.

A condition that throws is unmet, not an error: a world that cannot be read is not a world that is ready, so the Act escorts the person to `livesAt` instead of failing. Cancellation is the one exception and is rethrown.

If no action currently available to the person can resolve the condition, it is not a Gate. Model it as status, content, environmental fact, or another non-inviting thing instead.

---

## Places

A Place reached from an Element preserves its antecedent:

~~~kotlin
Place.from("invoice.detail", origin = invoiceRow)
~~~

A real beginning is explicit:

~~~kotlin
Place.root("home")
~~~

There is no universal root budget.

`Conscience.audit(surface)` reports a Place whose origin is not an element of the surface as `OrphanedPlace`; a root Place has no origin to be missing.

---

## Destruction and reversibility

Ordinary destruction requires an inverse:

~~~kotlin
Act.destroy(
    id = "document.delete",
    subject = document,
    target = collection,
    inverse = restore,
)
~~~

If the world genuinely provides no inverse, use the named semantic exception:

~~~kotlin
Act.destroyIrreversibly(
    id = "submission.finalise",
    subject = submission,
    target = authority,
)
~~~

The exception is separate so ordinary deletion stays strongly reversible by default.

An inverse has to undo the thing it is the inverse of. `Act.destroy` accepts only a `create` or `alter` of the same subject; anything else throws at construction. `Act.create` and `Act.reveal` take an optional `inverse` too (a `create` is undone by a `destroy` of the same subject).

### How long a destroyed thing stays recoverable

`Reversal.windowMillis(act)` is decided by the Act's `Scope` and by whether it has an inverse, because weight cannot tell them apart: every destruction is `Heavy`. Renaming a colour and wiping an account are the same weight and must not get the same few seconds.

~~~text
Scope        Window
Detail        4 s
Item         10 s
Collection   30 s
Everything   60 s
no inverse    0   nothing to recover, so no residue
~~~

Those figures are judgement, not measurement: no study sits behind them. They are strictly increasing with scope, generous at the top, and a product that knows better passes its own `Reversal.Windows`. `windowMillis(weight)` is deprecated; it cannot see scope or reversibility.

---

## Employment

`Employment.Working` requires at least four distinct `Job`s.

That is a generative constraint. Do not pad the declaration. Reimagine the object until the jobs are real.

~~~kotlin
Employment.Working(
    Job.Invite,
    Job.Report,
    Job.Progress,
    Job.Interrupt,
)
~~~

For intentionally non-operational composition:

~~~kotlin
Employment.Ambient
~~~

`Ambient` is a semantic opt-out: it says the thing is not trying to be a working element. It is not a loophole: an ambient element that offers an Act, or is derived as inviting, is reported by Conscience as `AmbientThatWorks`, an error, because it is working and has declined to be held to it.

`Employment.Working` keeps its own copy of the jobs it was checked against, so changing the caller's set afterwards cannot unemploy it. `Job.count` and `Job.glossary()` are the one source for how many jobs there are and what each means; documentation that states the number should be generated from them.

Employment answers **why an element is here**. Act emphasis answers **what an Act does for the interaction**. Neither is derived from the other.

---

## Channels

`Channel` and `Meaning` provide a reference visual-language vocabulary for examples and analysis.

They are not a universal aesthetic constitution.

The reference mapping currently allows hue to carry stable visual identity rather than semantic rank. Products may establish another coherent grammar. The important property is learnability: repeated semantic use should not casually contradict itself.

See [Rules and their opt-outs](../docs/RULES-AND-OPTOUTS.md#visual-channels).

---

## Conscience

`Conscience` is the design-analysis layer.

It returns `Finding`s rather than throwing for judgments that require context across a surface. The linter output is intentionally compact and links directly to the relevant rule documentation.

**Severity is evidence, not mood.** A finding is an `Error` only when it is `Evidence.Proven` by the declarations or the live registry, and then it prints its `witness`: the element, the act, the count it stands on. A `Finding` cannot be constructed as an `Error` without both. Anything an advisor merely infers from shape and proximity is a `Warning`. `Conscience.blocks(findings)` is true exactly when an `Error` exists.

| Audit | Severity | What it says |
|---|---|---|
| `DeadEnd` | Error | A gate's resolver is not on the surface, or did not compose, or is neither visible nor reachable by an escort (`AuditElement.reachable`: a resolver scrolled out of view inside a scrolling container still counts; a covered one, or one clipped by a container that does not scroll, does not) |
| `OrphanedPlace` | Error | A place's origin is not on the surface |
| `UnreachableAct` | Error | An act is offered but no composed element offers it |
| `AmbientThatWorks` | Error | An element declared `Ambient` offers an act |
| `CensusMismatch` | Error | The census counts an element as two things |
| `HeroOfTheHill` | Warning | More than one visible Act claims Heroic (counted by Act, not by element) |
| `IdleWorker` | Warning | An element does fewer than four jobs, or related fragments should be one object |
| `MuteInvitation` | Warning | An element invites with no act behind it |
| `ContestedAddress` | Warning | One address answered for by more than one composable |
| `CrowdedSurface` | Warning | More chrome per act than `Census.CROWDED` |

`audit(Surface)` takes gates from `Surface.acts` as well as `Surface.gates`, so declaring the Acts is enough. `audit(AuditFrame)` ignores elements that are not visible: an invisible resolver is not a resolver and an invisible fragment is not an idle worker. A frame lists each element once; a duplicate address fails at construction.

The important shift is relational: Conscience prefers "these three fragments are really one missing object" over three independent warnings whenever it has enough evidence.

---

## Label and Content

Chrome text is typed. `Label` is chrome the framework checks; `Content` is text left alone.

A `Label` is refused when it instructs the person in operating the interface: a politeness or minimising word (`please`, `simply`), or a gesture verb (`tap`, `click`, `press`, `swipe`, `drag`, `select`, `choose`) used as an instruction. It does not police length, punctuation or tone, and it does not refuse the same words doing something else: `Press releases`, `Select all`, `Just now` and `Selected` are fine. Words are split on anything that is not a letter, digit or apostrophe, so `(tap)`, `Tap-to-pay` and a non-breaking space cannot hide a word.

The rule is a heuristic over the unambiguous forms, not a copy editor. A name that merely looks like an instruction, or text meant to be read, is declared `Content("Select all")`; that is the typed opt-out, and `FormField.label` accepts either.

---

## Construction-time invariants

Some rules do not need a linter because the type system can state them completely:

| Rule | Representation |
|---|---|
| Working elements do at least four jobs | `Employment.Working` constructor |
| A resolvable Gate has an address | `Gate.livesAt` |
| Entered Places have antecedents | `Place.from(...)`; root Places cannot be entered |
| Ordinary destruction has an inverse | `Act.destroy(...)` requires `inverse` |
| Truly irreversible destruction is explicit | `Act.destroyIrreversibly(...)` |
| Chrome does not narrate obvious mechanics | `Label` constructor (opt out with `Content`) |
| An inverse undoes what it inverts | `Act.destroy` / `Act.create` validate the inverse's subject and kind |
| A form's fields cannot change after validation | `Form` keeps its own copy |
| A frame names each element once | `AuditFrame` constructor |

Rules whose correctness depends on relationships belong in Conscience rather than arbitrary constructor counts.

---

## Also here

- `Weight` — derives felt consequence magnitude.
- `Grammar` / `Signature` — reference consequence-motion grammar.
- `Route` — finds useful Gate-resolution paths from the semantic graph. A goal needs all of its gates, so one gate with nothing behind it makes the answer `Stranded`, not an escort toward work that cannot finish; gates are told apart by identity, never by id.
- `Practice` — tracks familiarity with Acts. Practised after 3 uses and Fluent after 20 by default; those are judgement, and `Practice(practisedAt, fluentAt)` takes a product's own.
- `Reversal` — recovery timing and residue behaviour, above.
- `AuditFrame` / `AuditElement` / `Census` — semantic evidence for runtime analysis. `AuditFrame.viewport` is the extent the element bounds are measured in, null when the binding cannot say. `Census` separates content (scales with data) from chrome (has to argue for itself), counts `ambient` per surface as a statistic with no quota, and reports a category total that exceeds the element count through `overcounted` rather than hiding it behind the clamp on `chrome`. `Census.CROWDED` (4 chrome per act) is judgement and owes an explanation, not a change.
- `ConsolidationAdvisor` — whole-surface recommendation layer for under-employed clusters. Candidates are visible, non-ambient elements doing fewer than four jobs; two are near when their centres are within `reach` (default 8) element-spans, and a group is a set of candidates connected through nearness, enumerated with a bounded ESU search, so a hundred fragments cost milliseconds and two pairs on opposite sides of a screen are never merged. `Reveal` is not a `Navigator`: it takes the person nowhere. The 8 is judgement.

---

## Testing

Tests are plain common Kotlin under `src/test/kotlin`, compiled for every target that can run them. `./gradlew :conveyance-core:desktopTest` is the gate and runs anywhere. `jsBrowserTest` and `wasmJsBrowserTest` additionally need a Chrome binary (`CHROME_BIN`); the Android target has no host test configured. The module compiles with `allWarningsAsErrors`, tests included.

---

## Rules and opt-outs

Every strong framework rule should either have no coherent exception or place its named semantic opt-out directly beside it.

See [Rules and their opt-outs](../docs/RULES-AND-OPTOUTS.md).
