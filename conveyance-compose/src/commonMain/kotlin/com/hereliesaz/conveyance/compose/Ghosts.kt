package com.hereliesaz.conveyance.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.Consequence
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Reversal
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Weight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * What a destroyed subject leaves behind, in the place it was.
 *
 * The location is the whole point. An undo bar at the bottom of the screen takes the person's
 * attention somewhere else, occupies space it then gives back, and expires while they are still
 * looking at the row that vanished. A residue sits in the slot the subject held, which is exactly
 * where the hand already is and where the eye already went.
 */
@Immutable
data class Residue(
    val subject: SubjectId,
    /** The act that brings it back. Guaranteed to exist: a residue is only left for a reversible destruction. */
    val inverse: Act,
    val at: ElementId,
    val weight: Weight,
    /**
     * How long this stays recoverable, from [Reversal.windowMillis] for the act that left it.
     *
     * It grows with the scope of what was destroyed, not with weight: every destruction is Heavy, so
     * weight could only ever give one answer.
     */
    val windowMillis: Long = Reversal.Windows.Default.item,
    /** Distinguishes two residues for one subject, so a stale timer cannot close a fresh window. */
    val serial: Long = 0L,
)

/**
 * The residues currently recoverable.
 *
 * This is the framework's safety mechanism for destruction, and the reason no confirmation dialog is
 * needed or offered. Nothing here asks the person whether they are sure; it keeps the door open
 * behind them for a while proportional to how much they destroyed, and then, on its own, closes it
 * ([ResidueExpiry]).
 */
@Stable
class Ghosts {

    private val held = mutableStateMapOf<SubjectId, Residue>()
    private val restoring = mutableStateMapOf<SubjectId, Unit>()
    private var serials = 0L

    val all: List<Residue> get() = held.values.toList()

    operator fun get(subject: SubjectId): Residue? = held[subject]

    fun holds(subject: SubjectId): Boolean = held.containsKey(subject)

    /**
     * Record what a destruction left behind, and return it.
     *
     * Refuses anything that is not a destruction. A residue left by a send or an alter would be an
     * undo affordance for something that was never destroyed, which teaches the person a rule that
     * is not true.
     *
     * A destruction declared with [Act.destroyIrreversibly] leaves nothing: it has no inverse and
     * [Reversal.windowMillis] gives it no window, so a residue would offer an undo that cannot be
     * performed. Returns null for it.
     *
     * [Offer] calls this itself when a destruction settles. Calling it again for the same subject
     * replaces the residue and restarts its window.
     */
    fun leave(act: Act, at: ElementId): Residue? {
        val consequence = act.consequence
        require(consequence is Consequence.Destroy) {
            "Only a destruction leaves a residue: ${act.id} is a ${act.verb}."
        }
        val inverse = act.inverse ?: return null
        val residue = Residue(
            subject = consequence.subject,
            inverse = inverse,
            at = at,
            weight = act.weight,
            windowMillis = Reversal.windowMillis(act),
            serial = ++serials,
        )
        held[consequence.subject] = residue
        return residue
    }

    /**
     * Take it back.
     *
     * Returns the act that restores the subject, or null if the window has already closed. The
     * caller engages it like any other act, so a recovery moves through the same states as
     * everything else: being undone is not a special case of being done.
     *
     * This removes the residue before the act has run. [Collection] does not use it for that
     * reason: it keeps the residue until the restoring act has settled, so a recovery that is
     * refused leaves something to try again.
     */
    fun recover(subject: SubjectId): Act? = held.remove(subject)?.inverse

    /** The window closed. The subject is gone for good, and quietly. */
    fun release(subject: SubjectId) {
        held.remove(subject)
    }

    /** Close [residue]'s window, unless the subject has since been given a newer one. */
    internal fun expire(residue: Residue) {
        if (held[residue.subject]?.serial == residue.serial) held.remove(residue.subject)
    }

    /**
     * Whether the act restoring [subject] is running now.
     *
     * The window does not close under a restore in progress ([ResidueExpiry] waits for it): a
     * person who reached the residue in time is not refused because the work took a moment, and a
     * restore that is then refused still leaves something to try again.
     */
    fun isRestoring(subject: SubjectId): Boolean = restoring.containsKey(subject)

    /** Mark the act restoring [subject] as running, or as finished. [Collection] calls this around a recovery. */
    internal fun restoring(subject: SubjectId, running: Boolean) {
        if (running) restoring[subject] = Unit else restoring.remove(subject)
    }
}

/** What a composition outside any host reads; [currentGhosts] swaps it for its own. */
private val UnhostedGhosts = Ghosts()

val LocalGhosts = staticCompositionLocalOf { UnhostedGhosts }

/**
 * The residues this composition shares, or its own when there is no host.
 *
 * A default instance for the whole process would let one surface's deletions show up as recoverable
 * on another.
 */
@Composable
internal fun currentGhosts(): Ghosts = hostedOrOwn(LocalGhosts.current, UnhostedGhosts) { Ghosts() }

/**
 * The clock on every residue's window.
 *
 * Each residue gets one timer, keyed by its [Residue.serial], so a subject destroyed, recovered and
 * destroyed again is given a full new window rather than inheriting what was left of the old one.
 * A window that runs out while the residue is being restored closes only once the restore has
 * finished (see [Ghosts.isRestoring]). [ConveyanceHost] composes this; a composition that provides its own [Ghosts] without a host
 * composes it too, or its residues never expire.
 */
@Composable
internal fun ResidueExpiry(ghosts: Ghosts) {
    ghosts.all.forEach { residue ->
        key(residue.subject, residue.serial) {
            LaunchedEffect(Unit) {
                delay(residue.windowMillis)
                // A restore the person started inside the window finishes before the window shuts.
                snapshotFlow { ghosts.isRestoring(residue.subject) }.first { !it }
                ghosts.expire(residue)
            }
        }
    }
}
