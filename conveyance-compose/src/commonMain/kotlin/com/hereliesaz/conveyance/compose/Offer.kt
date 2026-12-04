package com.hereliesaz.conveyance.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.ActState
import com.hereliesaz.conveyance.Consequence
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.Route
import com.hereliesaz.conveyance.Signature
import com.hereliesaz.conveyance.Step
import com.hereliesaz.conveyance.Weight
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Every act is addressable, because a refusal has to start somewhere and a result has to land. */
val Act.elementId: ElementId get() = ElementId("act:${id.value}")

/**
 * What a control knows about the act it is offering.
 *
 * All five states arrive through one scope, so it is not possible to write a control that paints
 * only the happy one. That is the shape `one-element.identity` asks for, enforced by the API rather
 * than by review: the separate spinner, the separate snackbar and the separate error banner have
 * nowhere to attach.
 *
 * Emphasis arrives the same way: [emphasis] is the level this screen can present, already resolved
 * against every other visible Act (`emphasis.declared-vs-resolved`). The scope offers no declared
 * level, so a control styled from its scope presents the demotion when a second Heroic arrives and
 * the restoration when it leaves, without the control having to remember to ask.
 */
@Immutable
class ActScope internal constructor(
    /**
     * The Act being offered.
     *
     * Its [Act.emphasis] is the developer's declaration, kept as said. Do not present it: present
     * [emphasis], which is what the screen's outline allows.
     */
    val act: Act,
    val state: ActState,
    /** Practice-adjusted. Familiarity buys speed, never a reduction in stakes. */
    val weight: Weight,
    /**
     * The emphasis level to present: the Act's declaration resolved against the other visible Acts
     * (`emphasis.hero-of-the-hill`). With a second visible Heroic on screen every level is one rung
     * lower; when the contender leaves, it is the declaration again. This is the only emphasis the
     * scope carries, and the one anything drawn from emphasis (size, type, shape, motion, space)
     * reads.
     */
    val emphasis: ActEmphasis,
    /** True from first composition until the act has been performed once: this control owes its half-rep. */
    val owesTell: Boolean,
    private val onEngage: () -> Unit,
    private val onInterrupt: () -> Unit = {},
) {
    val signature: Signature get() = act.signature

    /** Whether the person is being told to wait, and how far along if it is known. */
    val yielding: Float? get() = (state as? ActState.Yielding)?.extent

    fun engage() = onEngage()

    /**
     * Stop this act's own in-flight work, which is what [com.hereliesaz.conveyance.Job.Interrupt]
     * names.
     *
     * A no-op when there is nothing running: cancelling a coroutine that has already finished, or
     * was never started, does nothing. Where it does apply, this cancels the coroutine carrying out
     * [Act.engage]. [Act.engage] lets cancellation propagate and reports no state for it, because
     * cancellation is the caller leaving rather than the work failing, so the [Offer] reports the
     * stop itself: the element settles as [com.hereliesaz.conveyance.ActState.Refused] carrying
     * [com.hereliesaz.conveyance.Refusal.Interrupted], "it stopped part-way, through no decision of
     * anyone's", in the same vocabulary any other failure uses.
     */
    fun interrupt() = onInterrupt()

    companion object {
        /**
         * An [ActScope] pinned to one state, for previews and for rendering a control's states side
         * by side.
         *
         * This is not a way around `one-element.identity`. A control still has to handle all five
         * states: this hands it one of them so a person can look at it, which is the opposite of
         * letting a developer ship only the happy path.
         */
        fun pinned(
            act: Act,
            state: ActState,
            weight: Weight = act.weight,
            owesTell: Boolean = false,
            /**
             * The level to present. Defaults to the declaration, which is what an Act resolves to
             * when it is the only one in view, as it is in a preview. Pass the resolved level to
             * show the Act as it presents beside a contender.
             */
            emphasis: ActEmphasis = act.emphasis,
        ) = ActScope(act, state, weight, emphasis, owesTell, onEngage = {})
    }
}

/**
 * Offer an act to the person.
 *
 * The control renders whichever of the five states the act is currently in, in one place, as one
 * element. Engaging a blocked act does not refuse in place and does not do nothing: it escorts, so
 * the person ends up at the thing they were missing rather than in front of a rule: the gate is
 * brought into view, emphasised and given focus ([ElementRegistry.escortTo]).
 *
 * The element is also described to the platform's accessibility services, from the act and never
 * from text the application wrote: a button whose action says what it does, whose state says where
 * it is in its life, and whose results, refusals and escorts are announced.
 *
 * Engaging while the act is already running does nothing: one run at a time. Once it has settled or
 * been refused it can be engaged again, and it holds that result until the world it was acted in
 * changes (a gate opens or closes), when it returns to resting.
 *
 * A destruction that settles leaves its residue itself ([Ghosts.leave]); the application does not
 * have to remember to.
 *
 * Note what this function does not take. There is no `enabled`, because unavailability has an
 * address. There is no `onSuccess` or `onError`, because a result is a state of this element rather
 * than an event to be reported somewhere else. There is no `animationSpec`, because motion is the
 * grammar's business. What is absent here is as deliberate as what is present.
 */
@Composable
@Suppress("LongParameterList", "LongMethod", "CyclomaticComplexMethod") // The Act's five states read best in one place.
fun Offer(
    act: Act,
    modifier: Modifier = Modifier,
    /**
     * The address this act is offered at.
     *
     * Defaults to the act's own, which is right when the control is whatever this composable draws.
     * Pass the visible element's address when the act is offered *by* something that already has
     * one -- a row, a face, a card. Otherwise the act registers at a wrapper nobody can see, the
     * thing a person actually touches is accounted for by nothing, and the census reports an
     * invitation with no act behind it. The refusal's lean and a flight's origin start from this
     * address too.
     */
    element: ElementId = act.elementId,
    /**
     * Whether to keep re-reading this act's gates on a slow clock as well as when snapshot state
     * changes.
     *
     * A gate is an unconstrained `() -> Boolean`: it may read something Compose cannot observe, and
     * then only polling notices it change. An act with no gates never polls. Pass false when every
     * gate reads snapshot state and nothing else, and the control wakes only when something it
     * reads has changed.
     */
    pollGates: Boolean = true,
    content: @Composable ActScope.() -> Unit,
) {
    val registry = LocalElements.current
    val practice = currentPractice()
    val ledger = LocalPracticeLedger.current
    val stage = currentStage()
    val ghosts = currentGhosts()
    val places = LocalPlaces.current
    val reduced = LocalReducedMotion.current
    val suppressed = rememberEscortSuppressed(currentSuppression())
    val words = LocalConveyanceWords.current
    val speech = remember(words) { ConveySpeech(words) }
    val coroutineScope = rememberCoroutineScope()

    // The act as of the latest composition. Callers rebuild their acts as their own state changes,
    // so anything that outlives a composition reads it from here rather than closing over one.
    val latest = rememberUpdatedState(act)

    var state by remember(act.id) { mutableStateOf<ActState>(act.state()) }
    var announce by remember(act.id) { mutableStateOf(false) }
    val run = remember(act.id) { Run() }
    val claim = remember(act.id) { Any() }

    DisposableEffect(registry, act.id, element) {
        onDispose { registry.withdraw(act.id, claim) }
    }
    // After every composition, so the registry sees the act the screen is showing now.
    SideEffect { registry.offer(act, element, claim) }

    val resist = remember(act.id) { Animatable(Offset.Zero, Offset.VectorConverter) }

    val live by rememberLive(
        key = act.id,
        poll = pollGates && act.requires.isNotEmpty(),
        same = { a, b -> a.kind() == b.kind() },
    ) { latest.value.state() }

    // Resting states follow the world. A result (Settled, Refused) is held until the world it was
    // reached in changes; before that it is the answer to what the person did, not a stale reading.
    LaunchedEffect(state, live) {
        val shown = state
        val atRest = shown is ActState.Ready || shown is ActState.Blocked
        val holdsResult = shown is ActState.Settled || shown is ActState.Refused
        val restingWorldChanged = atRest && shown.kind() != live.kind()
        val resultWorldChanged = holdsResult && live.kind() != run.world
        if (restingWorldChanged || resultWorldChanged) {
            state = live
            announce = false
        }
    }

    // Resolved, never declared: the registry's outline is snapshot state, so a contender arriving
    // or leaving recomposes this Offer and its control with the new level.
    val emphasis = registry.resolvedEmphasis(act)

    val scope = ActScope(
        act = act,
        state = state,
        weight = practice.weightFor(act),
        emphasis = emphasis,
        owesTell = practice.owesTell(act.id),
        onEngage = {
            // One run at a time. Without this a second tap performs the act twice and orphans the
            // first run, which can then no longer be interrupted.
            if (!run.busy) {
                run.busy = true
                announce = true
                run.job = coroutineScope.launch {
                    val engaged = latest.value
                    try {
                        val terminal = engaged.engage {
                            state = it
                            if (it is ActState.Settled || it is ActState.Refused) {
                                run.world = latest.value.state().kind()
                            }
                        }
                        when (terminal) {
                            is ActState.Blocked -> {
                                val destination = when (val step = Route.from(engaged, registry::offering)) {
                                    is Step.Do -> step.opens.livesAt
                                    is Step.Stranded -> step.gate.livesAt
                                    Step.Ready -> terminal.gate.livesAt
                                }
                                if (!reduced) registry.lean(resist, element, destination)
                                snapshotFlow { suppressed.value }.first { !it }
                                registry.escortTo(destination)
                            }
                            ActState.Settled -> {
                                practice.record(engaged.id)
                                ledger?.record(engaged.id)
                                if (registry.articulating == element) registry.settleArticulation()
                                when (val consequence = engaged.consequence) {
                                    is Consequence.Enter -> places?.enterAsync(consequence.place, engaged.weight)
                                    is Consequence.Destroy -> {
                                        ghosts.leave(engaged, consequence.target)
                                        registry.carry(stage, engaged, reduced, element)
                                    }
                                    else -> registry.carry(stage, engaged, reduced, element)
                                }
                            }
                            else -> Unit
                        }
                    } catch (stopped: CancellationException) {
                        // Act.engage propagates cancellation and emits nothing, so the element
                        // reports the stop itself. Only work actually under way was interrupted:
                        // a cancel during an escort's wait stopped nothing the act had started.
                        if (state is ActState.Yielding) {
                            state = ActState.Refused(Refusal.Interrupted)
                            run.world = latest.value.state().kind()
                        }
                        throw stopped
                    } finally {
                        run.busy = false
                    }
                }
            }
        },
        onInterrupt = {
            run.job?.cancel()
        },
    )

    val arrived = registry.articulating == element

    Box(
        modifier
            .graphicsLayer {
                translationX = resist.value.x
                translationY = resist.value.y
            }
            .registered(
                id = element,
                token = { ActScope.pinned(act, ActState.Ready, emphasis = emphasis).content() },
                employment = null,
                // The scope hands the control every state of the act, so this element reports where
                // the act is, shows its work and shows its result by construction
                // (`one-element.identity`). Invite and Identify are derived by the registry from the
                // offer and the token; Interrupt is credited only when the control can prove it.
                derivedJobs = OfferJobs,
                // This element says its own arrival, through the semantics just below.
                announce = false,
            )
            .semantics(mergeDescendants = true) {
                conveyed(act, state, arrived, announce, speech) { scope.engage() }
            },
    ) {
        CompositionLocalProvider(LocalActLifecycle provides act.id) {
            scope.content()
        }
    }
}

/**
 * The jobs an [Offer] does by construction, beyond the Invite and Identify the registry derives.
 *
 * Every state reaches the control through one [ActScope], so the offered element is where the act's
 * state is reported, where its work is shown and where its result lands. Interrupt is not here:
 * whether the control offers [ActScope.interrupt] is the control's choice, and nothing proves it.
 */
internal val OfferJobs: Set<com.hereliesaz.conveyance.Job> = setOf(
    com.hereliesaz.conveyance.Job.Report,
    com.hereliesaz.conveyance.Job.Progress,
    com.hereliesaz.conveyance.Job.Confirm,
)

/** One engagement's bookkeeping, outside composition so that changing it never recomposes anything. */
private class Run {
    var job: Job? = null
    var busy: Boolean = false

    /** What the world looked like (see [kind]) when the last result was reached. */
    var world: String? = null
}

/**
 * What a state says, without the identity of the objects that carry it.
 *
 * Callers rebuild their gates as they recompose, so two reads of the same blocker are different
 * objects. Whether the person's situation changed is a question about the blocker's name, not its
 * address in memory.
 */
private fun ActState.kind(): String = when (this) {
    ActState.Ready -> "ready"
    is ActState.Blocked -> "blocked:${gate.id}"
    is ActState.Yielding -> "yielding"
    ActState.Settled -> "settled"
    is ActState.Refused -> "refused:$refusal"
}

/**
 * Carry the act's subject across the window, if its verb travels.
 *
 * [offeredAt] is where the act was offered, which is also where a flight starts when the subject
 * has no address of its own. The flight ends at the live address of the consequence's target, not a
 * snapshot of it, so a destination that moves while the flight is in the air is flown to where it
 * now is.
 */
@Suppress("ReturnCount") // Each return is a distinct absent fact: no travel, no origin, no target, no token.
internal fun ElementRegistry.carry(
    stage: Stage,
    act: Act,
    reduced: Boolean,
    offeredAt: ElementId = act.elementId,
) {
    val signature = act.signature.let { if (reduced) it.reduced() else it }
    if (!signature.translates) return

    val origin: ElementId = when (val consequence = act.consequence) {
        is Consequence.Enter -> return
        is Consequence.Send -> subjectElement(consequence.subject)
        is Consequence.Destroy -> subjectElement(consequence.subject)
        is Consequence.Alter -> subjectElement(consequence.subject)
        else -> offeredAt
    }

    val from: Rect = bounds(origin) ?: bounds(offeredAt) ?: return
    val target = act.consequence.target
    val to: Rect = bounds(target) ?: return
    val token = token(origin) ?: token(offeredAt) ?: return

    stage.launch(signature, from, to, act.weight, token, toElement = target)
}

/** How far, in pixels, a refused act leans toward its gate. */
private const val LEAN_REACH = 26f

/**
 * Resist toward the gate, then settle: the refusal's half of an escort.
 *
 * [from] is the element the act was offered at, which is not always the act's own address. When
 * either end is not composed there is no direction to lean in, so this does nothing; the escort
 * that follows records the missing gate ([ElementRegistry.missedEscorts]) for Conscience.
 */
internal suspend fun ElementRegistry.lean(
    resist: Animatable<Offset, *>,
    from: ElementId,
    gate: ElementId,
) {
    val here = bounds(from)?.center
    val there = bounds(gate)?.center
    if (here == null || there == null) return
    val delta = there - here
    val distance = kotlin.math.hypot(delta.x, delta.y)
    if (distance < 1f) return

    val toward = Offset(delta.x / distance * LEAN_REACH, delta.y / distance * LEAN_REACH)
    resist.animateTo(toward, Motion.spec(Weight.Light))
    resist.animateTo(Offset.Zero, Motion.spec(Weight.Medium))
}
