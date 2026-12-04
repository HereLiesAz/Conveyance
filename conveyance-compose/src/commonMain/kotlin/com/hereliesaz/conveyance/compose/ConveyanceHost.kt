package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.hereliesaz.conveyance.ActId
import com.hereliesaz.conveyance.Practice

/**
 * The root every Conveyance surface sits inside.
 *
 * It holds what must be shared across an entire product rather than per screen: the element
 * registry, because a verb may need to travel somewhere the current screen has never heard of;
 * practice counts, because familiarity belongs to the person and not to a composition that is
 * thrown away; the residues of what was destroyed, with the clock that closes their windows; and the
 * stage, because anything clipped to one element cannot make the journey between two.
 *
 * Practice is saved with the rest of the instance state, so it comes back after a configuration
 * change and after the platform recreates the process. Residues do not: each holds the act that
 * undoes it, which is a closure and cannot be saved, and a window that outlived the process would
 * only be a promise nothing could keep.
 *
 * The stage is drawn above the content and is not optional: a framework that leaves its own motion
 * to the application has described a style, not provided one.
 *
 * @param reducedMotion whether motion is reduced. Null, the default, asks the platform: the
 *   system's animation-scale or reduced-motion setting where one is readable. Pass a value to
 *   override it, for a product-level setting or a test.
 */
@Composable
fun ConveyanceHost(
    modifier: Modifier = Modifier,
    reducedMotion: Boolean? = null,
    /**
     * Supply a registry to observe the surface from outside.
     *
     * Applications leave this null. An audit harness passes one in, because grading a screen needs
     * the truth about it and the truth lives here.
     */
    registry: ElementRegistry? = null,
    /**
     * The words the accessibility layer speaks: how the model's ids are named, and the phrases for
     * each state. Defaults to [ConveyanceWords.Default], English that names things by their ids.
     */
    words: ConveyanceWords = ConveyanceWords.Default,
    content: @Composable () -> Unit,
) {
    val elements = registry ?: remember { ElementRegistry() }
    val ledger = rememberSaveable(saver = PracticeLedger.Saver) { PracticeLedger() }
    val practice = remember(ledger) { ledger.restore() }
    val ghosts = remember { Ghosts() }
    val stage = remember { Stage() }
    val suppression = remember { Suppression() }
    val reduced = reducedMotion ?: platformPrefersReducedMotion()

    CompositionLocalProvider(
        LocalElements provides elements,
        LocalPractice provides practice,
        LocalPracticeLedger provides ledger,
        LocalGhosts provides ghosts,
        LocalStage provides stage,
        LocalReducedMotion provides reduced,
        LocalSuppression provides suppression,
        LocalConveyanceWords provides words,
    ) {
        Box(
            modifier
                .fillMaxSize()
                // Flights are measured in root coordinates; the host need not sit at the root's origin.
                .onGloballyPositioned { stage.origin = it.positionInRoot() },
        ) {
            content()
            stage.flights.forEach { flight ->
                // Keyed by the flight, not by its slot: when one lands the others keep their own
                // progress instead of inheriting the slot's and restarting.
                key(flight.key) { FlightLayer(stage, flight) }
            }
        }
        ResidueExpiry(ghosts)
    }
}

/** What a composition outside any host reads; the `current...` accessors swap it for their own. */
private val UnhostedPractice = Practice()
private val UnhostedStage = Stage()

val LocalPractice = staticCompositionLocalOf { UnhostedPractice }

val LocalStage = staticCompositionLocalOf { UnhostedStage }

/** The ledger that mirrors [LocalPractice] for saving, when a [ConveyanceHost] provides one. */
internal val LocalPracticeLedger = compositionLocalOf<PracticeLedger?> { null }

/**
 * Whether the person has asked for reduced motion.
 *
 * Read to pick a verb's reduced register, which drops traversal and keeps identity
 * (`grammar.reduced`). It is never read to decide *whether* to convey, only how.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * The practice this composition shares, or its own when there is no host.
 *
 * Without a host there is nothing to share with, and a default instance for the whole process would
 * let counts leak between unrelated compositions.
 */
@Composable
internal fun currentPractice(): Practice =
    hostedOrOwn(LocalPractice.current, UnhostedPractice) { Practice() }

@Composable
internal fun currentStage(): Stage =
    hostedOrOwn(LocalStage.current, UnhostedStage) { Stage() }

/** [provided], unless it is the process-wide placeholder, in which case one of this composition's own. */
@Composable
internal fun <T : Any> hostedOrOwn(provided: T, placeholder: T, create: () -> T): T {
    val own = remember { create() }
    return if (provided === placeholder) own else provided
}

/**
 * What [Practice] has been told, in a form that can be saved.
 *
 * [Practice] keeps its counts private and offers no way to enumerate them, so the host mirrors every
 * recorded use here. The saved form is a flat list of alternating act id and count, which every
 * platform's saved-state mechanism can hold.
 */
internal class PracticeLedger(counts: Map<String, Int> = emptyMap()) {
    private val counts = counts.toMutableMap()

    fun record(act: ActId) {
        counts[act.value] = (counts[act.value] ?: 0) + 1
    }

    fun count(act: ActId): Int = counts[act.value] ?: 0

    /** A [Practice] that already knows everything this ledger does. */
    fun restore(): Practice = Practice().also { practice ->
        counts.forEach { (id, count) -> repeat(count) { practice.record(ActId(id)) } }
    }

    fun flatten(): List<String> = counts.flatMap { (id, count) -> listOf(id, count.toString()) }

    companion object {
        val Saver: Saver<PracticeLedger, List<String>> = Saver(
            save = { it.flatten() },
            restore = { saved ->
                PracticeLedger(
                    saved.chunked(2)
                        .filter { it.size == 2 && it[1].toIntOrNull() != null }
                        .associate { (id, count) -> id to count.toInt() },
                )
            },
        )
    }
}
