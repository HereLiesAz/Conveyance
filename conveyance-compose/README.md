# conveyance-compose

The Compose Multiplatform binding for [`conveyance-core`](../conveyance-core/README.md).

Core models what the interface means. This module turns those relationships into geometry, motion, routing, and live audit evidence.

For a first screen, start with [Getting started](../docs/GETTING-STARTED.md). For the full model, read the [framework spec](../docs/CONVEYANCE-FRAMEWORK.md).

---

## ConveyanceHost

A surface lives inside `ConveyanceHost`:

~~~kotlin
ConveyanceHost {
    // application UI
}
~~~

The host owns cross-surface machinery such as the Element registry, practice state, Ghosts, and the Stage used to render consequence motion beyond an individual composable's clip bounds.

What survives what:

- **Practice** is saved with the instance state, so familiarity returns after a configuration change or process recreation.
- **The place stack** of a `Places` host is saved the same way.
- **Ghosts are not saved.** A residue holds the Act that undoes it, which is a closure and cannot be serialized, and a recovery window that outlived the process would be a promise nothing could keep.

`reducedMotion` is read from the platform when you do not pass it: Android's animator-duration scale (a scale of zero), the browser's `prefers-reduced-motion`. Desktop has no such setting to read and reports false. Pass a value to override.

Outside a host nothing is shared. `LocalElements` has no default and fails loudly; practice, Ghosts, the Stage and suppression fall back to one instance per composable that reads them, not one for the process. Provide the locals you want shared.

---

## Offer

`Offer` makes an Act available to the person.

~~~kotlin
Offer(send) {
    Box(
        Modifier
            .tell(owesTell, weight)
            .yielding(yielding, weight)
            .clickable { engage() },
    ) {
        Text("Send")
    }
}
~~~

`ActScope` keeps the action lifecycle together:

~~~text
Ready
Blocked
Yielding
Settled
Refused
~~~

The application does not need a separate spinner, snackbar, or detached success object just to report the lifecycle of this Act.

Behaviour the binding guarantees around that lifecycle:

- **One run at a time.** Engaging an Act that is already running does nothing. Once it has settled or been refused it can be engaged again.
- **A result is held until the world changes.** `Settled` and `Refused` stay until a Gate opens or closes, then the element returns to resting. They are not stale readings that the next poll erases.
- **Interruption is reported.** `ActScope.interrupt()` cancels the running work and the element shows `Refused(Interrupted)`.
- **The registry sees the Act on screen now.** Callers rebuild Acts as their state changes; the registry, the audit frame and the emphasis resolver follow the latest one.
- **A destruction leaves its own residue** when it settles. An Act declared with `destroyIrreversibly` leaves none, because there is nothing to restore.
- **Restoring a residue is an Act like any other.** A restore that is blocked escorts to its Gate; one that is refused leaves the residue to try again; and the residue's window does not close while a restore the person started is still running.
- **The offered element is credited with what its scope makes it do.** Every state reaches the control through one `ActScope`, so an `Offer`'s element reports, shows progress and confirms by construction; with the Invite and Identify the registry derives, that is five jobs, and a bare `Offer` is not an idle worker. Interrupt is not credited, because nothing proves the control offers it.
- **Polling is for Gates only.** An Act with no Gates never polls. Gates read on a slow clock as well as when snapshot state changes, because a Gate condition is an unconstrained `() -> Boolean`; pass `pollGates = false` when every Gate reads snapshot state and nothing else.
- **`tell` is performed once** when it becomes owed, then returns to rest.

### Lifecycle evidence is inferred

`Offer` also establishes a semantic lifecycle scope for its rendered content. A named Element composed inside that scope is known to belong to that Act lifecycle without an extra `forAct = ...` declaration.

~~~kotlin
Offer(save) {
    Box(
        Modifier.element(saveProgress),
    )
}
~~~

The live `AuditFrame` can therefore record:

~~~text
saveProgress.lifecycleAct == save.id
~~~

That relationship is evidence, not a naming convention. An arbitrary nearby progress element outside the `Offer` scope is **not** guessed to belong to Save merely because its ID contains `save` or because it performs `Job.Progress`.

Nested `Offer`s remain unambiguous: an Element may be compositionally inside a parent lifecycle while offering another Act of its own. Its own `act` identity remains the authoritative identity for the Act it offers.

### Act emphasis in Compose

The core Act declares functional emphasis:

~~~kotlin
ActEmphasis.Heroic
ActEmphasis.Primary
ActEmphasis.Secondary
ActEmphasis.Tertiary
ActEmphasis.Supporting
~~~

This hierarchy belongs to Acts, not Employment and not UI state.

`act.emphasis` is the Act's own declaration. The scope an `Offer` hands its control carries `emphasis`, the level the current screen can actually present, already resolved; it carries no declared level, so a control styled from its scope follows a demotion and the restoration after it:

~~~kotlin
Offer(publish) {
    val treatment = MyTheme.actTreatment(emphasis)
    PublishControl(treatment)
}
~~~

Think of the visible Acts as a document outline: Heroic is the title-level Act, then Primary, Secondary, Tertiary, and Supporting. A screen may present at most one Heroic Act.

If two or more visible Acts claim Heroic, the declarations are not mutated. The registry simply resolves every visible Act one rung lower:

~~~text
Heroic     → Primary
Primary    → Secondary
Secondary  → Tertiary
Tertiary   → Supporting
Supporting → Supporting
~~~

Conscience names that conflict `HeroOfTheHill`.

Conveyance intentionally does not create a parallel styling system. Compose already has themes, CompositionLocals, design tokens, and product-specific component tokens. Conveyance supplies the functional hierarchy; the product's theme decides how a resolved level becomes shape, type, color, motion, space, haptics, sound, or surrounding response.

A Heroic Act is therefore not a special Conveyance component. It is the single title-level Act whose theme is allowed to engineer the screen's hero moment.

---

## Gates and Escort

A blocked Act carries a `Gate` that already names where resolution lives.

The binding can therefore:

1. respond at the point of contact;
2. route through prerequisite Gates;
3. bring the useful resolver into view;
4. articulate it;
5. give it focus: its first focusable descendant (the field or button that resolves the Gate), or the element itself when it holds nothing focusable. An element adds no tab stop of its own; it can take focus only for an escort, until focus leaves it.

That is the Escort. When nothing is composed at the Gate's address there is nothing to carry the person to; the address is recorded in `ElementRegistry.missedEscorts`, and the audit frame carries it to Conscience as a dead end.

The important semantic distinction is that Gates are **resolvable** blockers. An unavailable fact with no action behind it should not be modelled as a fake Gate with a fake destination.

---

## ElementRegistry

`ElementRegistry` turns semantic addresses into current geometry.

It knows:

- which Elements are composed;
- current bounds and visibility;
- which Act is offered at which Element;
- which named Elements are rendered inside which Act lifecycle;
- which Elements resolve Gates;
- which Elements are actual consequence destinations;
- which Elements carry travelling identity tokens;
- declared Employment where the framework cannot infer it.

From those facts it derives observed jobs, live audit evidence, and screen-relative Act emphasis.

An element covered by another place is where it was and cannot be seen: it keeps its bounds and reports `visible = false`. Heroic claims are counted by Act, from visible elements only, which is the count Conscience's `HeroOfTheHill` uses, so what the binding resolves and what the audit says agree. An Offer registers after its first composition, so two Heroic Acts composed in the same first pass both read Heroic for that one frame; a lone hero is right from the start.

### Census

~~~kotlin
registry.census()
~~~

reports what is present and what can be done there. Inviting, content and ambient partition the composed elements (an element offering an Act is inviting and nothing else), so `Census.overcounted` is zero.

### AuditFrame

~~~kotlin
registry.auditFrame("invoice")
~~~

captures the semantic truth of a running surface:

- geometry;
- offered Acts;
- Act lifecycle membership where Compose can prove it;
- consequence verbs and targets;
- reversibility;
- Gates;
- jobs;
- declared Act emphasis;
- Ambient declarations;
- the surface's `viewport`, once anything has been laid out.

That frame is what lets Conscience reason about relationships instead of only source declarations.

---

## Dynamic consolidation

Conscience uses `AuditFrame` together with `ConsolidationAdvisor` to find under-employed clusters.

Instead of:

~~~text
button: 2 jobs
spinner: 1 job
success badge: 1 job
~~~

becoming three unrelated warnings, the advisor can recognize a fragmented action lifecycle and recommend one richer construction.

For `Offer`, compatible jobs are no longer enough. The runtime must also have evidence that the lifecycle fragments belong to the same Act:

~~~text
Action source for Save
+ progress reporter inside Save's lifecycle
+ completion reporter inside Save's lifecycle
→ Offer
~~~

But:

~~~text
Save action source
+ unrelated nearby progress
+ unrelated nearby completion
↛ Offer
~~~

Conscience does not invent a relationship merely because the geometry and job set look convenient.

When a cluster matches a known SDK recipe, the recommendation can name it directly. The catalog grows from actual SDK capability and observable relations, not from names like `Button` or `Spinner` alone.

---

## Collection

`Collection` is a behavioral construction for repeating identified Subjects with creation and recovery behavior.

It is not merely a styled list.

Because the binding knows the collection, its Subjects, and the Acts affecting them, it can render creation travel, destruction residue, restoration, and live audit evidence from semantic facts rather than application-authored animation wiring.

Specifics:

- Each row is composed under its Subject's identity, so a row's state stays with its Subject when another row goes.
- A destroyed Subject's residue is drawn in its slot once the Subject has left `items`. The Act that destroys it should remove it from the list as part of performing, before it settles; the residue itself is left by `Offer`.
- A residue's window comes from `Reversal.windowMillis(act)`: it grows with the scope of what was destroyed, and `ConveyanceHost` closes it when it ends. A composition that provides its own `Ghosts` without a host must compose `ResidueExpiry` itself, or its residues never expire.
- Recovering engages the restoring Act. The residue is released when that Act settles; if it is refused, the residue stays so the person can try again. While it runs the residue is deformed like any engaged element.
- A tap on a residue always means recover: the compressed copy of the application's own item is not touchable.
- The creation control moves to its corner at once under reduced motion.

---

## Form

`Form` groups related fields and completion behavior into one coherent structure.

This matters to resourceful minimalism: several weak field/status/validation fragments are often better understood as one form object doing several jobs.

`Modifier.form(form, state)` registers the element under the form's address and credits it the jobs that are true of a group the moment it has more than one field: `Report`, `Group`, `Progress` and `Confirm`. Nothing is declared by hand to reach the four-job minimum, and a one-field form is credited nothing. Completion is exposed to assistive technology as a progress value, with what remains stated in words. `rememberFormState` keeps which fields are filled (never their values) across recreation.

The recommendation engine can eventually use this same capability signature to suggest `Form` when a live surface has recreated that structure by hand.

---

## Places

`Places` hosts continuity between a Place and the Element it came from.

~~~kotlin
Places(root = Place.root("tray")) { place ->
    if (place.isRoot) Tray() else Detail(place.subject!!)
}
~~~

`Place.from(...)` gives an entered Place an antecedent. `Place.root(...)` names a genuine beginning.

The binding can use that relationship for Enter and Return without requiring the application to describe a separate animation graph.

What the host guarantees:

- **Every place keeps its state across its change of role.** The screen that was current becomes the one beneath, and returns to current on Back, without being rebuilt: each place is one keyed composition for as long as it is one of the top two. A place deeper than that leaves composition and keeps its `rememberSaveable` state until the person returns to it (plain `remember` state is rebuilt, as it is for any screen that leaves composition).
- **The host may sit anywhere.** Places and flights are positioned from root coordinates relative to their own host, so a `Places` or `ConveyanceHost` inside padding or a pane grows from, and flies to, where the elements actually are.
- **A covered place claims nothing.** Elements of a place with another place on top of it are not visible to the registry, so they are not counted as reachable and a covered Heroic Act does not compete with the one on top.
- **Entering a place already on the stack does nothing.**
- **Back during Enter is honoured at once.** The growth stops where it is and the place shrinks from there, rather than finishing a journey the person abandoned.
- **System Back steps back** through the stack where the platform has one (Android). At the root it is left to the host.
- **The stack is saved** with the instance state. An animation in progress is not.
- Under reduced motion a place appears and leaves in one frame, at the same bounds.

---

## Motion

Consequence motion comes from the Act's semantic `Signature`.

The binding owns reference motion because application-supplied durations and easing would let the same consequence teach contradictory physics across call sites.

That does **not** mean all motion in a Compose product must be consequence grammar. Ambient motion, identity motion, role personality, data animation, simulation, and visual atmosphere may coexist with it because they are saying something else.

The useful rule is semantic: motion used to teach a consequence should remain learnable and truthful when retargeted or interrupted.

Where this binding meets that rule:

- A flight is aimed at its destination's live address and follows it if it moves; concurrent flights keep their own progress when another lands.
- Back during Enter retargets (see Places). A determinate `Yielding` extent is not reachable: `Act.engage` reports `Yielding` without one, so work shows the rhythmic deformation.

### Reduced motion

The reduced register removes traversal and keeps meaning. Under reduced motion this binding: skips the refusal's lean and Tell, skips flights, snaps places, the creation control and the residue into position, and shows `Yielding` as a held compression instead of a pulse. The escort itself still happens. `Signature.reduced()` is the model's statement of this; the binding follows it.

---

## Employment

Most jobs should be derived from behavior where the registry can see them.

Declare only the jobs the framework genuinely cannot infer, and let the registry add the ones it can (`foundation.derive`): Invite from offering an Act or holding its Gate, Locate from holding a Gate, Identify from a token, Receive from being an Act's target. Conscience counts the union against the four-job minimum.

~~~kotlin
// A gate's resolver: Invite and Locate are derived from the Gate living here.
Modifier.element(recipientField, jobs = setOf(Job.Report, Job.Warn))
~~~

A derivable job listed in `jobs` credits nothing. `Employment.Working` still takes a full declaration of four, for an element whose jobs are all invisible to the graph.

~~~kotlin
Modifier.element(
    id = backgroundTexture,
    employment = Employment.Ambient,
)
~~~

`Ambient` is the explicit opt-out for intentionally non-operational composition.

Employment answers why an Element is here. Act emphasis answers what an Act does for the interaction. The screen-relative emphasis resolver never changes Employment.

---

## Accessibility

The visual surface carries no text on purpose, so the words live in the semantic layer ([`access.semantic-layer`](../docs/SPEC-CLAUSES.md#access.semantic-layer)). This binding gives a minimal, derived foundation; it is not the whole of the clause.

What exists:

- `Offer` is a button. Its action label comes from the verb and its subject ("Send invoice.41"), its state description from the state ("Ready", "Unavailable, needs recipient chosen", "Working", "Done", "Failed, could not be reached, can try again").
- Results, refusals, and the in-flight state are live regions, so a screen reader announces them. A resting state is not announced.
- An element an Escort has just reached says so ("Needed to continue"), and receives focus.
- A residue is a focusable button that restores its Subject, announced when it appears.
- The words are a vocabulary the product can replace: `ConveyanceHost(words = ...)` takes a `ConveyanceWords`, whose `name(id)` turns the model's ids into names ("the March invoice" for `invoice.41`) and whose phrases can be overridden to speak another language.
- A form exposes its completion as a progress value.
- System Back is wired to the place stack on Android.
- Reduced motion is read from the platform.

What does not exist, stated plainly: focus does not move onto a morphed place; an element focused only for an escort (one with nothing focusable inside it) is a plain focus target with no semantics of its own, so what a screen reader hears there is the element's own semantics; a second Escort to the same element is not re-announced; there are no haptics; by default the spoken words name things by their identifiers, so they are only as readable as the ids you choose until a `ConveyanceWords` names them; no screen reader has been run against any of it.

---

## Suppression

`Modifier.suppressEscort` temporarily holds Escort travel while another gesture or transition is actively occupying the person's hand.

It does not suppress the semantic Gate, disable the Act, or turn off Conveyance. It only prevents a relocation from occurring underneath an active gesture.

---

## What this binding does not decide

`conveyance-compose` does not prescribe:

- one Material component set;
- one palette;
- one corner-radius system;
- one density;
- one amount of visual chaos;
- one visual treatment for Heroic;
- monochrome hierarchy;
- hue-as-rank;
- a ban on decorative/personality motion.

Those belong to product themes and companion design systems.

The binding's job is to preserve semantic relationships strongly enough that whatever aesthetic you choose can still teach through use.

---

## Related docs

- [Manifesto](../README.md)
- [Framework spec](../docs/CONVEYANCE-FRAMEWORK.md)
- [Rules and opt-outs](../docs/RULES-AND-OPTOUTS.md)
- [Core module](../conveyance-core/README.md)
