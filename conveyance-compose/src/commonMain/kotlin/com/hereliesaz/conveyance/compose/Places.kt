// Renaming this file would rename its JVM facade class, which is public binary API.
@file:Suppress("MatchingDeclarationName")

package com.hereliesaz.conveyance.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Place
import com.hereliesaz.conveyance.PlaceId
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Weight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

/**
 * Where a person is, and how they got there.
 *
 * Enter and Return are the two verbs the framework declared and never rendered, which meant the
 * clause they serve ([`continuity.antecedent`](docs/SPEC-CLAUSES.md)) had no code behind it. They
 * are also the two that matter most: continuity between screens is what keeps a person's map of the
 * product, and a person who has been teleported has lost the map they were building and needs words
 * to rebuild it.
 *
 * So a place is not swapped in. It **grows out of the element that was touched**, and on the way
 * back it **shrinks into that element where it now sits** -- not where it used to be, because the
 * screen underneath may have moved while the person was away. That is why the origin is resolved
 * from the registry at the moment of return rather than captured on the way out.
 *
 * The stack is saved with the rest of the instance state, so a recreated activity or a restored tab
 * returns to the same place. Only the places themselves are saved, not an animation in progress.
 * [Places] composes only the top two places; each deeper place keeps its `rememberSaveable` state
 * while it is not composed, and gets it back on return.
 */
@Stable
class PlacesState internal constructor(root: Place, private val scope: CoroutineScope) {

    internal val stack = mutableStateListOf(root)

    /** 0 = collapsed into the origin element, 1 = filling the window. */
    internal val extent = Animatable(1f)

    /** Whether motion is reduced: a place then appears and leaves in one frame, at the same bounds. */
    internal var reduced: Boolean = false

    /** The place on its way out, still drawn until it has finished shrinking. */
    internal var receding by mutableStateOf<Place?>(null)
        private set

    val current: Place get() = receding ?: stack.last()

    val depth: Int get() = stack.size

    /**
     * The status vocabulary this stack publishes, for anything that needs to read where a person
     * is without composing this host itself.
     *
     * A [com.hereliesaz.conveyance.Gate] is just `() -> Boolean`, so a product can already write
     * `Gate("in detail", livesAt = ...) { places.isActive(detailId) }` without any new type -- the
     * whole cost of this being a real capability rather than a wish was making the read reactive,
     * which it already is: [stack] is snapshot state, so a gate whose condition reads [isActive]
     * during composition reactivates the moment the stack changes, the same way any other gate
     * reactivates when the state it reads changes.
     */
    val active: Set<PlaceId> get() = stack.mapTo(mutableSetOf()) { it.id }

    /** Whether [id] is currently on the stack -- entered, even if not the place on top. */
    fun isActive(id: PlaceId): Boolean = stack.any { it.id == id }

    /** The place underneath, which stays put while the one above it moves. */
    internal val beneath: Place?
        get() = if (receding != null) stack.lastOrNull() else stack.getOrNull(stack.lastIndex - 1)

    /**
     * Serializes [enter] and [back] so two writers never drive [stack], [extent] and [receding] at
     * once.
     *
     * Serialized is not the same as waiting: a Back that lands while an Enter is still growing does
     * not queue behind it, it stops the growth where it is and returns from there (see [back]). The
     * lock only ever makes the second of two movements start from where the first actually ended.
     */
    private val inFlight = Mutex()

    /** Whether an [enter] is currently animating, which is the only thing a Back may cut short. */
    private var growing = false

    internal suspend fun enter(place: Place, weight: Weight): Unit = inFlight.withLock {
        // Entering a place already on the stack would put the same place on it twice, and give two
        // layers one identity. The person is already there; there is nothing to grow into.
        if (stack.any { it.id == place.id }) return@withLock
        stack += place
        if (reduced) {
            extent.snapTo(1f)
            return@withLock
        }
        extent.snapTo(0f)
        growing = true
        try {
            extent.animateTo(1f, Motion.spec(weight))
        } catch (interrupted: CancellationException) {
            // A Back stopped the growth. That is a retarget, not this coroutine being cancelled;
            // if it is also cancelled, it is not ours to swallow.
            if (!currentCoroutineContext().isActive) throw interrupted
        } finally {
            growing = false
        }
    }

    /**
     * Begin entering on this state's own scope, rather than the caller's.
     *
     * The caller is the control that was just touched -- and the growth this starts is what, on
     * its very next recomposition, replaces that exact control with the place growing out of it.
     * A coroutine scoped to a composable that is about to leave composition as a direct
     * consequence of running is a coroutine scoped to be cancelled mid-flight: [enter] would push
     * the place, snap [extent] to zero, and then lose the coroutine driving it back to one before
     * a single further frame ran, leaving the arrival permanently the size of the thumbnail it
     * grew from. [Places] keeps this scope alive for exactly as long as the stack it drives does,
     * which is exactly the lifetime the animation needs and the touched control does not have.
     * [enter] itself stays a plain suspend function for anything that wants to await it directly.
     */
    internal fun enterAsync(place: Place, weight: Weight) {
        scope.launch { enter(place, weight) }
    }

    /**
     * Go back, and report whether there was anywhere to go.
     *
     * Returning false rather than throwing lets a host decide what a back gesture means at the
     * root, which is a question about the product rather than about this framework.
     *
     * A Back during an Enter is honoured at once and from where the place had got to: the growth
     * stops and the place shrinks from its current size, instead of finishing a journey the person
     * has already abandoned (`grammar.truthful-retarget`).
     */
    suspend fun back(weight: Weight = Weight.Heavy): Boolean {
        if (growing) extent.stop()
        return inFlight.withLock {
            if (stack.size <= 1) return@withLock false
            // Only a place that arrived whole starts its return at full size; one cut short keeps
            // the extent it had reached, so the return is continuous with what was on screen.
            val cutShort = extent.value < 1f
            receding = stack.removeAt(stack.lastIndex)
            if (!cutShort) extent.snapTo(1f)
            // Zero launch velocity: Back stops the growth, it does not let its momentum carry the
            // place a little further first.
            if (reduced) extent.snapTo(0f) else extent.animateTo(0f, Motion.spec(weight), initialVelocity = 0f)
            receding = null
            extent.snapTo(1f)
            true
        }
    }

    internal companion object {
        /** Id, origin, subject: the three strings a saved place is flattened to. */
        private const val PLACE_FIELDS = 3

        /**
         * Saves the places above [root], and restores a stack that starts from the same [root].
         *
         * Each place is three strings: its id, its origin and its subject, with an empty string
         * standing for none (no identity in this framework may be blank, so the two cannot be
         * confused). A root place has no origin and so is restored as a root.
         */
        fun saver(root: Place, scope: CoroutineScope): Saver<PlacesState, List<String>> = Saver(
            save = { state ->
                state.stack.drop(1).flatMap { place ->
                    listOf(place.id.value, place.origin?.value.orEmpty(), place.subject?.value.orEmpty())
                }
            },
            restore = { saved ->
                PlacesState(root, scope).also { restored ->
                    saved.chunked(PLACE_FIELDS).filter { it.size == PLACE_FIELDS }.forEach { (id, origin, subject) ->
                        restored.stack += if (origin.isEmpty()) {
                            Place.root(id)
                        } else {
                            Place.from(
                                id = id,
                                origin = ElementId(origin),
                                subject = subject.takeIf { it.isNotEmpty() }?.let(::SubjectId),
                            )
                        }
                    }
                }
            },
        )
    }
}

val LocalPlaces = staticCompositionLocalOf<PlacesState?> { null }

/**
 * Render wherever the person currently is.
 *
 * The place beneath is drawn first and stays still. The place in motion is drawn on top, laid out
 * between its origin element's bounds and the whole window, so entering and returning are the same
 * geometry run in opposite directions -- which is exactly what the grammar says they are.
 *
 * The system Back gesture steps back through the stack while there is anywhere to go, wherever the
 * platform has one to offer; at the root it is left to the host.
 */
@Composable
fun Places(
    root: Place,
    modifier: Modifier = Modifier,
    content: @Composable (Place) -> Unit,
) {
    val registry = LocalElements.current
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val saver = remember(root, scope) { PlacesState.saver(root, scope) }
    val places = rememberSaveable(root.id.value, saver = saver) { PlacesState(root, scope) }
    SideEffect { places.reduced = reduced }
    var window by remember { mutableStateOf(Rect.Zero) }

    // Only the top two places are composed. Every place deeper in the stack keeps its saved state
    // here while it is not, so returning through a stack three or more deep finds each place as it
    // was left rather than rebuilt; a place's saved state is dropped once it leaves the stack.
    val held = rememberSaveableStateHolder()
    val onStack = places.stack.mapTo(mutableSetOf()) { it.id.value }
    val remembered = remember { mutableSetOf<String>() }
    SideEffect {
        (remembered - onStack).forEach(held::removeState)
        remembered.retainAll(onStack)
        remembered.addAll(onStack)
    }

    PlatformBackHandler(enabled = places.depth > 1) {
        scope.launch { places.back() }
    }

    CompositionLocalProvider(LocalPlaces provides places) {
        Box(
            modifier
                .fillMaxSize()
                .onGloballyPositioned { window = it.boundsInRoot() },
        ) {
            val moving = places.current
            // The claim *underneath* the moving place, never the moving place's own. A detail
            // place that shows the same subject legitimately answers to the same address, and
            // asking the ordinary question would have the geometry chasing itself.
            val origin = moving.origin?.let { registry.anchor(it) }
            val extent = places.extent.value

            // The motion is a Modifier, so which one a layer receives never changes which
            // composable it calls.
            val motion = if (origin == null || extent >= 1f || window.isEmpty) {
                // Nothing to grow from, or already arrived. A root place is always simply here.
                Modifier.fillMaxSize()
            } else {
                Modifier.layout { measurable, _ ->
                    val left = lerp(origin.left, window.left, extent)
                    val top = lerp(origin.top, window.top, extent)
                    val width = lerp(origin.width, window.width, extent)
                    val height = lerp(origin.height, window.height, extent)
                    val placeable = measurable.measure(
                        Constraints.fixed(
                            width.toInt().coerceAtLeast(1),
                            height.toInt().coerceAtLeast(1),
                        ),
                    )
                    layout(placeable.width, placeable.height) {
                        // Bounds are measured in root coordinates, and this box may not sit at the
                        // root's origin: place relative to the box itself.
                        placeable.place((left - window.left).toInt(), (top - window.top).toInt())
                    }
                }
            }

            // One composition per place, for as long as the place is on the stack. A place keeps
            // its state across its change of role: the screen that was current becomes the one
            // beneath, and the one beneath becomes current again on the way back, and in neither
            // direction is it rebuilt. Compose groups by call site and does not move state between
            // sites, so the layers are not two sites with a place handed from one to the other: they
            // are one loop, keyed by the place.
            listOfNotNull(places.beneath, moving).forEach { place ->
                key(place.id) {
                    val covering = place.id == moving.id
                    CompositionLocalProvider(LocalOccluded provides !covering) {
                        Box(if (covering) motion else Modifier.fillMaxSize()) {
                            held.SaveableStateProvider(place.id.value) { content(place) }
                        }
                    }
                }
            }
        }
    }
}

private fun lerp(from: Float, to: Float, t: Float): Float = from + (to - from) * t
