// Renaming this file would rename its JVM facade class, which is public binary API.
@file:Suppress("MatchingDeclarationName")

package com.hereliesaz.conveyance.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.key as composeKey
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActState
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Route
import com.hereliesaz.conveyance.Step
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Weight
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * A place in a collection: something that is there, or the residue of something that was.
 *
 * Internal rather than private, and [resolveSlots] and [pruneLikeness] below plain functions
 * rather than `@Composable` ones, so the slot-resolution logic -- what a collection actually does
 * with a list, a set of ghosts and a remembered order -- can be tested directly, as data in and
 * data out, without composing anything or waiting on a garbage collector to prove a cache is
 * pruned correctly.
 */
internal sealed interface Slot<out T> {
    data class Present<T>(val item: T) : Slot<T>
    data class Gone(val subject: SubjectId) : Slot<Nothing>
}

/** The subject either half of a [Slot] is about, regardless of which one it is. */
internal fun <T> Slot<T>.subject(key: (T) -> SubjectId): SubjectId = when (this) {
    is Slot.Present -> key(item)
    is Slot.Gone -> subject
}

/**
 * A collection of subjects, and the control that creates them.
 *
 * The collection does four things the application no longer has to, and each one is a behaviour the
 * framework was previously only describing:
 *
 * 1. **It gives every subject an address**, so a Send can find the card it is sending and a Destroy
 *    can find the row it is destroying, with nothing wired up by hand.
 * 2. **It registers each subject's appearance**, so a verb that carries something across the window
 *    can draw the actual thing rather than an abstract marker.
 * 3. **It registers its own address**, taken from the creator's consequence, so a Create has
 *    somewhere to fly to.
 * 4. **It draws the Ghost itself.** There is no slot for the application to fill, because a residue
 *    the application draws is a residue the framework did not provide.
 *
 * Each row is composed under its subject's identity, so a row's own state stays with its subject
 * when another row is removed or reordered.
 *
 * The Migration and the Ghost both live here because both are facts about collections rather than
 * about controls: one is where new things come from, the other is that a destroyed thing's place is
 * kept for a while. The creation control sits centred while the collection is empty and moves to
 * its corner when it is not; under reduced motion it is in the right place at once.
 *
 * A residue is only drawn here once the subject has left [items], so an act that destroys a subject
 * should remove it from the list as part of performing, before it settles.
 */
@Composable
@Suppress("LongParameterList") // Each parameter is a distinct fact about the list; callers name them all.
fun <T> Collection(
    items: List<T>,
    creator: Act,
    key: (T) -> SubjectId,
    modifier: Modifier = Modifier,
    creatorContent: @Composable ActScope.() -> Unit,
    item: @Composable (T) -> Unit,
) {
    val ghosts = currentGhosts()
    val registry = LocalElements.current
    val recovery = rememberCoroutineScope()
    val suppressed = rememberEscortSuppressed(currentSuppression())
    val order = remember { mutableStateListOf<SubjectId>() }
    val slots = resolveSlots(items, key, ghosts, order)

    // What each subject looked like while it was still here.
    //
    // A residue is the subject pressed flat, so the collection has to be able to draw a thing that
    // has already left the list. Reading that back out of the element registry was working only by
    // accident -- the address is surrendered the moment the subject goes, which is correct
    // behaviour and leaves the Ghost holding nothing. The collection keeps its own likeness instead.
    //
    // Pruned to exactly what [slots] still holds, every time. A recovered or released residue's
    // slot closes -- [resolveSlots] already stops resolving it -- and a likeness this collection
    // never sheds would grow for as long as the collection stays mounted, holding a full T (with
    // whatever it references: attachments, images) for every subject that was ever Present.
    val likeness = remember { mutableMapOf<SubjectId, T>() }
    pruneLikeness(likeness, slots, key)

    // Bias runs from the centre (0) to the corner (near 1). The creation control does not jump
    // between two positions; it travels, because the travel is the part that teaches where it went.
    val settled by animateFloatAsState(
        targetValue = if (slots.isEmpty()) 0f else 1f,
        animationSpec = conveyedSpec(Weight.Medium),
        label = "migration",
    )

    // The collection answers to the address the creator's consequence names, so Create has a
    // destination without anyone declaring one twice.
    Box(modifier.element(creator.consequence.target)) {
        Column {
            slots.forEach { slot ->
                composeKey(slot.subject(key)) {
                    when (slot) {
                        is Slot.Present -> {
                            val subject = key(slot.item)
                            likeness[subject] = slot.item
                            Box(
                                Modifier.element(
                                    id = subjectElement(subject),
                                    token = { item(slot.item) },
                                    // No employment declared: registering a token is already the
                                    // evidence that this element identifies a particular subject.
                                ),
                            ) {
                                item(slot.item)
                            }
                        }

                        is Slot.Gone -> ghosts[slot.subject]?.let { residue ->
                            GhostSlot(
                                residue = residue,
                                // The restoring act is engaged here, and the residue is released
                                // only once it has settled: a recovery that is refused leaves the
                                // residue where it was, so there is something to try again. A
                                // recovery that is blocked escorts to its gate, as any other
                                // blocked act does, rather than doing nothing.
                                onRecover = { phase ->
                                    recovery.launch {
                                        recover(residue, ghosts, registry, phase, suppressed)
                                    }
                                },
                                content = { likeness[slot.subject]?.let { item(it) } },
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(BiasAlignment(horizontalBias = settled * 0.92f, verticalBias = settled * 0.92f))
                .graphicsLayer {
                    val scale = 1f - settled * 0.45f
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            Offer(creator, content = creatorContent)
        }
    }
}

/**
 * Engage [residue]'s restoring act and finish what its outcome asks for.
 *
 * Settled releases the residue. Blocked escorts along the restore's [Route] (`behavior.escort`), as
 * [Offer] does: to the first prerequisite that can be done now, skipping any that is itself blocked,
 * so a restore that cannot happen yet carries the person to what it needs instead of being dropped.
 * The escort waits while [suppressed] (`Modifier.suppressEscort`) holds, as [Offer]'s does.
 * Refused leaves the residue in place. The window is held open while the act runs
 * ([Ghosts.isRestoring]), not while an escort waits.
 */
internal suspend fun recover(
    residue: Residue,
    ghosts: Ghosts,
    registry: ElementRegistry,
    phase: (ActState) -> Unit,
    suppressed: State<Boolean> = mutableStateOf(false),
) {
    ghosts.restoring(residue.subject, running = true)
    val destination = try {
        when (val outcome = residue.inverse.engage { phase(it) }) {
            ActState.Settled -> {
                ghosts.release(residue.subject)
                null
            }
            is ActState.Blocked -> when (val step = Route.from(residue.inverse, registry::offering)) {
                is Step.Do -> step.opens.livesAt
                is Step.Stranded -> step.gate.livesAt
                Step.Ready -> outcome.gate.livesAt
            }
            else -> null
        }
    } finally {
        ghosts.restoring(residue.subject, running = false)
    }
    if (destination != null) {
        // A gesture in progress (a sheet, a drag) holds the escort back, as it does for any offer.
        snapshotFlow { suppressed.value }.first { !it }
        registry.escortTo(destination)
    }
}

/**
 * The residue, drawn by the framework, in the slot its subject held.
 *
 * It is the subject itself, compressed -- not an icon, not a bar, not a word. That is the whole
 * argument for the Ghost over an undo snackbar: the person is looking at the gap the thing left, so
 * the thing is what should be sitting in it, flattened and waiting. Pulling it back restores it.
 *
 * Geometry only. Nothing here spends a colour.
 *
 * The compressed copy is drawn but not touchable: whatever the application's own item does when
 * tapped is not what a tap on a residue means. A transparent layer over the whole slot takes the tap
 * and recovers, and tells assistive technology what it is -- a button that restores the subject,
 * announced when it appears.
 *
 * While the restoring act runs the residue is deformed like any engaged element, and a refusal is
 * spoken on it; a recovery already running ignores a second tap.
 */
@Composable
private fun GhostSlot(
    residue: Residue,
    onRecover: (phase: (ActState) -> Unit) -> Unit,
    content: @Composable () -> Unit,
) {
    var phase by remember(residue.serial) { mutableStateOf<ActState?>(null) }
    val working = phase as? ActState.Yielding
    val open by animateFloatAsState(
        targetValue = 0.34f,
        animationSpec = conveyedSpec(residue.weight),
        label = "ghost",
    )
    // Only while the restoring act runs: an indeterminate Yield pulses for as long as it is composed.
    val squeeze = if (working != null) Modifier.yielding(working.extent, residue.weight) else Modifier
    val words = LocalConveyanceWords.current
    val speech = remember(words) { ConveySpeech(words) }
    val spoken = phase?.let { speech.state(it) } ?: speech.recoverable
    Box(Modifier.element(ghostElement(residue.subject))) {
        Box(
            modifier = squeeze
                .graphicsLayer {
                    scaleY = open
                    // Held down rather than lifted: it is not gone, it is pressed flat.
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .clipToBounds(),
        ) {
            content()
        }
        Box(
            Modifier
                .matchParentSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = speech.name(residue.subject)
                    stateDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                }
                .clickable(onClickLabel = speech.restore(residue.subject), role = Role.Button) {
                    if (phase !is ActState.Yielding) onRecover { phase = it }
                },
        )
    }
}

/**
 * Merge the live items with the residues of the dead, preserving position.
 *
 * The remembered order is what makes a Ghost appear where its subject was rather than appended at
 * the end. A residue that has been recovered or released simply stops resolving and its slot closes.
 *
 * Not `@Composable`. Nothing in here reads composition-local state or calls another composable --
 * `order` arrives already remembered by the caller -- so leaving the annotation off is what makes
 * this callable directly from a test with a plain list standing in for `order`.
 */
internal fun <T> resolveSlots(
    items: List<T>,
    key: (T) -> SubjectId,
    ghosts: Ghosts,
    order: SnapshotStateList<SubjectId>,
): List<Slot<T>> {
    val byKey = items.associateBy(key)
    val slots = mutableListOf<Slot<T>>()
    val seen = mutableSetOf<SubjectId>()

    order.forEach { subject ->
        val live = byKey[subject]
        when {
            live != null -> {
                slots += Slot.Present(live)
                seen += subject
            }
            // Gone from the list but still recoverable: hold the slot open where it was.
            ghosts.holds(subject) -> {
                slots += Slot.Gone(subject)
                seen += subject
            }
            // Gone and released. The slot closes and the collection forgets it ever existed.
            else -> Unit
        }
    }
    items.forEach { candidate ->
        val subject = key(candidate)
        if (subject !in seen) {
            slots += Slot.Present(candidate)
            seen += subject
        }
    }

    val resolved = slots.map { it.subject(key) }
    if (resolved != order.toList()) {
        order.clear()
        order.addAll(resolved)
    }
    return slots
}

/**
 * Drop every entry [likeness] holds for a subject [slots] no longer accounts for.
 *
 * The whole fix, isolated to one line so it can be asserted on directly: given a map and the
 * slots that are currently true, this is what "pruned" means. No composition, no garbage
 * collector, no timing -- just whether the keys left in the map afterward are exactly the
 * subjects [slots] still names.
 */
internal fun <T> pruneLikeness(likeness: MutableMap<SubjectId, T>, slots: List<Slot<T>>, key: (T) -> SubjectId) {
    likeness.keys.retainAll(slots.mapTo(mutableSetOf()) { it.subject(key) })
}

/**
 * A residue's address.
 *
 * Derived like a subject's, so a recovery can be aimed at the gap the subject left rather than at
 * wherever a notification happened to appear.
 */
fun ghostElement(subject: SubjectId): ElementId = ElementId("ghost:${subject.value}")
