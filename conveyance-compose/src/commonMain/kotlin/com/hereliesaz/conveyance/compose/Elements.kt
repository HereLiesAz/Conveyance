package com.hereliesaz.conveyance.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.ActId
import com.hereliesaz.conveyance.ActState
import com.hereliesaz.conveyance.AuditElement
import com.hereliesaz.conveyance.AuditFrame
import com.hereliesaz.conveyance.Census
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Employment
import com.hereliesaz.conveyance.Job
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Viewport
import com.hereliesaz.conveyance.Weight

/**
 * Where a named element is, and whether the person can currently see it.
 *
 * Visible means on screen and not underneath the place that has the person's attention.
 * [scrollable] means the element sits in content larger than the viewport that clips it, the shape a
 * scroll container lays out, so bringing it into view can reveal it when it is clipped out of sight.
 * An element clipped by a container that does not scroll (an offset child of a fixed, clipped box) is
 * not: no escort can reveal it.
 */
@Immutable
data class Placement(
    val bounds: Rect,
    val visible: Boolean,
    val scrollable: Boolean = false,
)

/**
 * Where every named element currently is.
 *
 * The registry resolves relationships the model already contains instead of making application code
 * restate them. That includes screen-relative Act emphasis, consequence destinations, and lifecycle
 * membership that Compose can prove from an Element being rendered inside an [ActScope].
 */
@Stable
class ElementRegistry {

    private val tenancy = mutableStateMapOf<ElementId, List<Tenant>>()

    private class Tenant(val owner: Any) {
        var placement: Placement? by mutableStateOf(null)
        var employment: Employment? by mutableStateOf(null)
        var lifecycleAct: ActId? by mutableStateOf(null)
        var derivedJobs: Set<Job> by mutableStateOf(emptySet())
        var declaredJobs: Set<Job> by mutableStateOf(emptySet())
        var occluded: Boolean by mutableStateOf(false)
        var tokened: Boolean by mutableStateOf(false)
        var token: (@Composable () -> Unit)? = null

        @OptIn(ExperimentalFoundationApi::class)
        var requester: BringIntoViewRequester? = null

        var focus: EscortFocus? = null

        /** What a person can see of this element: a covered element is where it was, and unseen. */
        val seen: Placement?
            get() = placement?.let { if (occluded && it.visible) it.copy(visible = false) else it }
    }

    private fun tenant(id: ElementId): Tenant? = tenancy[id]?.lastOrNull()

    private fun claim(id: ElementId, owner: Any): Tenant {
        val held = tenancy[id].orEmpty()
        held.firstOrNull { it.owner === owner }?.let { return it }
        val fresh = Tenant(owner)
        tenancy[id] = held + fresh
        return fresh
    }

    private fun composed(): Set<ElementId> =
        tenancy.keys.filterTo(mutableSetOf()) { tenant(it)?.placement != null }

    /**
     * One offering of an Act at an element.
     *
     * The Act is whatever instance the caller composed with most recently: callers rebuild their Acts
     * as their state changes, and a registry that kept the first instance would report a gate that
     * has since opened, or a destination the Act has since left. What readers react to (emphasis,
     * target, the gates' addresses) is held as state so an unchanged value does not invalidate them.
     */
    private class OfferClaim(val owner: Any, val at: ElementId, first: Act) {
        val id: ActId = first.id
        var act: Act = first
            private set
        var emphasis: ActEmphasis by mutableStateOf(first.emphasis)
            private set
        var target: ElementId by mutableStateOf(first.consequence.target)
            private set
        var gates: Set<ElementId> by mutableStateOf(first.requires.mapTo(mutableSetOf()) { it.livesAt })
            private set

        fun refresh(next: Act) {
            act = next
            emphasis = next.emphasis
            target = next.consequence.target
            gates = next.requires.mapTo(mutableSetOf()) { it.livesAt }
        }
    }

    private val offered = mutableStateMapOf<ActId, List<OfferClaim>>()

    /**
     * Every live offering: one per element that offers an Act, so one Act offered from two
     * elements (a list row and the detail place growing out of it) appears twice.
     *
     * Each element that offers an Act invites, and each is somewhere a [com.hereliesaz.conveyance.Route]
     * can find it, so nothing here keeps only the newest claim. What counts Acts rather than elements
     * ([census], [resolvedEmphasis]) counts the distinct [OfferClaim.id]s.
     */
    private val currentClaims: List<OfferClaim>
        get() = offered.values.flatten()

    /** Every address currently a gate's own, derived from the Acts now offered. */
    val gateAddresses: Set<ElementId>
        get() = currentClaims.flatMapTo(mutableSetOf()) { it.gates }

    var articulating: ElementId? by mutableStateOf(null)
        private set

    /** Counts escorts, so a second arrival at the element already articulating is a new event. */
    internal var articulationTick: Int by mutableIntStateOf(0)
        private set

    /**
     * Addresses an escort was sent to while nothing was composed there.
     *
     * An escort to an address with no element cannot bring anything into view or give anything
     * focus, so it is recorded here rather than dropped, and [auditFrame] lists these with the
     * gate addresses, where Conscience's dead-end rule reports each one that is still not on
     * screen. An address leaves this set when an element is laid out there.
     */
    var missedEscorts: Set<ElementId> by mutableStateOf(emptySet())
        private set

    /** The extent of the surface bounds are measured in, once any element has been laid out. */
    var viewport: Viewport? by mutableStateOf(null)
        private set

    operator fun get(id: ElementId): Placement? = tenant(id)?.seen

    fun bounds(id: ElementId): Rect? = tenant(id)?.placement?.bounds

    fun resolves(id: ElementId): Boolean = tenant(id)?.placement != null

    fun visible(id: ElementId): Boolean = tenant(id)?.seen?.visible == true

    internal fun anchor(id: ElementId): Rect? {
        val held = tenancy[id].orEmpty()
        val below = held.getOrNull(held.lastIndex - 1) ?: held.lastOrNull()
        return below?.placement?.bounds
    }

    @Suppress("LongParameterList") // Placement and surface size are measured together and arrive together.
    internal fun place(
        id: ElementId,
        owner: Any,
        placement: Placement,
        surfaceWidth: Float,
        surfaceHeight: Float,
    ) {
        claim(id, owner).placement = placement
        if (id in missedEscorts) missedEscorts = missedEscorts - id
        if (surfaceWidth > 0f && surfaceHeight > 0f) {
            val extent = Viewport(surfaceWidth, surfaceHeight)
            if (viewport != extent) viewport = extent
        }
    }

    internal fun token(id: ElementId): (@Composable () -> Unit)? = tenant(id)?.token

    /**
     * Bring an element's claim up to date in place.
     *
     * Updated rather than forgotten and re-registered: a tenant that is removed loses its placement,
     * and a placement is only rewritten by a layout pass that a plain recomposition never triggers.
     */
    @Suppress("LongParameterList") // One tenant's whole claim, rewritten as one step so it is never half-updated.
    internal fun update(
        id: ElementId,
        owner: Any,
        token: (@Composable () -> Unit)?,
        employment: Employment?,
        lifecycleAct: ActId?,
        derivedJobs: Set<Job>,
        occluded: Boolean,
        declaredJobs: Set<Job> = emptySet(),
    ) {
        val tenant = claim(id, owner)
        tenant.declaredJobs = declaredJobs
        tenant.token = token
        tenant.tokened = token != null
        tenant.employment = employment
        tenant.lifecycleAct = lifecycleAct
        tenant.derivedJobs = derivedJobs
        tenant.occluded = occluded
    }

    internal fun offer(act: Act, at: ElementId, owner: Any) {
        val held = offered[act.id].orEmpty()
        val mine = held.firstOrNull { it.owner === owner }
        if (mine != null && mine.at == at) {
            mine.refresh(act)
            return
        }
        offered[act.id] = held.filterNot { it.owner === owner } + OfferClaim(owner, at, act)
    }

    /**
     * Resolve an Act's declared emphasis against the other visible Acts on this screen.
     *
     * This follows the document-outline model: Heroic is the page title; Primary, Secondary and
     * Tertiary are progressively lower headings. Two visible title claims invalidate the unique
     * title slot, so every level drops once. Supporting is the floor.
     *
     * Claims are counted by Act, as Conscience counts them, and only from elements the person can
     * see: a Heroic Act on a screen another place now covers claims nothing.
     */
    fun resolvedEmphasis(act: Act): ActEmphasis {
        val heroic = currentClaims
            .asSequence()
            .filter { it.emphasis == ActEmphasis.Heroic && visible(it.at) }
            .map { it.id }
            .toMutableSet()

        // An Offer registers after its first composition, so two Heroic Acts composed in the same
        // pass each see only themselves until the next frame; the demotion lands then. A lone hero
        // is right from the start because it counts itself while it is not yet registered.
        if (act.emphasis == ActEmphasis.Heroic && offered[act.id].isNullOrEmpty()) heroic += act.id

        return act.emphasis.resolve(heroic.size)
    }

    /** What this Element is actually doing, deriving every job the live semantic graph can prove. */
    fun jobsOf(id: ElementId): Set<Job> = buildSet {
        val claims = currentClaims
        if (claims.any { it.at == id }) add(Job.Invite)
        if (claims.any { it.target == id }) add(Job.Receive)
        if (claims.any { id in it.gates }) {
            add(Job.Invite)
            add(Job.Locate)
        }
        val tenant = tenant(id)
        if (tenant?.tokened == true) add(Job.Identify)
        when (val declared = tenant?.employment) {
            is Employment.Working -> addAll(declared.jobs)
            else -> Unit
        }
        tenant?.let {
            addAll(it.derivedJobs)
            addAll(it.declaredJobs)
        }
    }

    internal fun withdraw(id: ActId, owner: Any) {
        val remaining = offered[id].orEmpty().filterNot { it.owner === owner }
        if (remaining.isEmpty()) offered.remove(id) else offered[id] = remaining
    }

    /**
     * The Act offered at [id], from whichever element there offers one.
     *
     * An Act offered from two elements is found at both. When two different Acts are offered at
     * one address, one of them answers, the same one [auditFrame] reports there: one address
     * offering two Acts is ambiguous to a [com.hereliesaz.conveyance.Route] whichever is chosen.
     */
    fun offering(id: ElementId): Act? = currentClaims.firstOrNull { it.at == id }?.act

    /**
     * What is present and what can be done there.
     *
     * Inviting, content and ambient partition the composed elements: an element offering an Act is
     * inviting and nothing else, an Ambient element is ambient and nothing else, and only what is
     * left can be content. That is what keeps [Census.overcounted] at zero.
     *
     * Acts are counted once however many elements offer them; every element that offers one is
     * inviting. An Act is reachable when any of its elements is visible, and unreachable only when
     * none of them is composed.
     */
    fun census(): Census {
        val composed = composed()
        val claims = currentClaims
        val offering = claims.filter { it.at in composed }
        val invitingIds = offering.mapTo(mutableSetOf()) { it.at }
        val acts = claims.mapTo(mutableSetOf()) { it.id }
        val composedActs = offering.mapTo(mutableSetOf()) { it.id }

        var content = 0
        var ambient = 0
        composed.forEach { id ->
            if (id in invitingIds) return@forEach
            if (tenant(id)?.employment == Employment.Ambient) {
                ambient++
                return@forEach
            }
            val jobs = jobsOf(id)
            if (jobs.any { it == Job.Identify || it == Job.Report }) content++
        }

        return Census(
            acts = acts.size,
            reachable = offering.filter { visible(it.at) }.mapTo(mutableSetOf()) { it.id }.size,
            elements = composed.size,
            inviting = invitingIds.size,
            content = content,
            ambient = ambient,
            unreachable = acts.filter { it !in composedActs },
            mute = composed.filter { id ->
                id !in invitingIds && Job.Invite in jobsOf(id)
            },
            contested = composed.filter { id -> (tenancy[id]?.size ?: 0) > 1 },
        )
    }

    /**
     * Everything the framework knows about this live surface.
     *
     * An Act offered from two elements is reported on both: each is an element a person can reach
     * it by. The frame's gate addresses include [missedEscorts], so an escort that found nothing at
     * its gate is reported by Conscience as a dead end even after the Act that sent it is gone.
     */
    fun auditFrame(surface: String): AuditFrame {
        val byElement = mutableMapOf<ElementId, OfferClaim>()
        currentClaims.forEach { claim -> byElement.getOrPut(claim.at) { claim } }
        val elements = composed().mapNotNull { id ->
            val tenant = tenant(id) ?: return@mapNotNull null
            val placement = tenant.seen ?: return@mapNotNull null
            val act = byElement[id]?.act
            AuditElement(
                id = id,
                left = placement.bounds.left,
                top = placement.bounds.top,
                width = placement.bounds.width,
                height = placement.bounds.height,
                visible = placement.visible,
                act = act?.id,
                lifecycleAct = tenant.lifecycleAct,
                verb = act?.verb,
                consequence = act?.consequence?.let { "${act.verb} -> ${it.target}" },
                target = act?.consequence?.target,
                weight = act?.weight,
                reversible = act?.reversible == true,
                blocked = act?.state() is ActState.Blocked,
                jobs = jobsOf(id),
                emphasis = act?.emphasis,
                ambient = tenant.employment == Employment.Ambient,
                // Clipped out of view inside a scrolling ancestor, uncovered and with an extent:
                // [escortTo] scrolls it in. A clip that does not scroll hides it from every escort.
                reachable = placement.visible ||
                    (placement.scrollable && !tenant.occluded && !placement.bounds.isEmpty),
            )
        }
        return AuditFrame(
            surface = surface,
            census = census(),
            elements = elements,
            gateAddresses = gateAddresses + missedEscorts,
            viewport = viewport,
        )
    }

    internal fun forget(id: ElementId, owner: Any) {
        val remaining = tenancy[id].orEmpty().filterNot { it.owner === owner }
        if (remaining.isEmpty()) {
            tenancy.remove(id)
            if (articulating == id) articulating = null
        } else {
            tenancy[id] = remaining
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    internal fun attach(id: ElementId, owner: Any, requester: BringIntoViewRequester, focus: EscortFocus) {
        val tenant = claim(id, owner)
        tenant.requester = requester
        tenant.focus = focus
    }

    /**
     * Carry the person to [id]: bring it into view, emphasise it, and give it focus.
     *
     * Focus is what makes the escort reach a person who is not looking (`behavior.escort`,
     * `access.semantic-layer`): a keyboard user lands on the gate, and a screen reader's focus can
     * follow. It goes to the element's first focusable descendant (a field, a button), or to the
     * element itself when it has none; see [EscortFocus].
     *
     * When nothing is composed at [id] there is nothing to bring into view or focus. That is not
     * dropped in silence and not thrown: the address is added to [missedEscorts], which
     * [auditFrame] carries to Conscience as a dead end. The element is still marked as
     * [articulating], so it is emphasised if it composes later.
     */
    @OptIn(ExperimentalFoundationApi::class)
    suspend fun escortTo(id: ElementId) {
        val composed = tenant(id)?.placement != null
        if (composed) {
            tenant(id)?.requester?.bringIntoView()
        } else {
            missedEscorts = missedEscorts + id
        }
        articulating = id
        articulationTick += 1
        // Read again: bringing the element into view suspends, and the tenant may have changed.
        tenant(id)?.takeIf { it.placement != null }?.focus?.take()
    }

    fun settleArticulation() {
        articulating = null
    }

    val placed: Set<ElementId> get() = composed()
}

/**
 * The registry of the nearest [ConveyanceHost], or of whatever a test or harness provides.
 *
 * There is no default. A registry shared by every composition that forgot its host would let
 * unrelated screens see each other's elements, Acts and escorts, and report a surface that is
 * not the one being looked at.
 */
val LocalElements = staticCompositionLocalOf<ElementRegistry> {
    error("No ElementRegistry in this composition: wrap the surface in ConveyanceHost, or provide LocalElements.")
}

/** The Act whose rendered lifecycle currently contains this composition, when there is one. */
internal val LocalActLifecycle = staticCompositionLocalOf<ActId?> { null }

/**
 * Whether another place now covers the one being composed.
 *
 * Not static: only the elements that read it recompose when a place is covered or uncovered, not
 * the whole screen underneath.
 */
internal val LocalOccluded = compositionLocalOf { false }

/**
 * Register this element at [id], so acts, gates, escorts and the audit can find it.
 *
 * The element is measured where it is laid out, emphasised when an escort arrives at it, and
 * given focus by that escort: its first focusable descendant, or, when it contains nothing
 * focusable, the element itself for as long as the escort's focus stays there. It adds no tab
 * stop of its own (see [EscortFocus]).
 */
@Composable
fun Modifier.element(
    id: ElementId,
    token: (@Composable () -> Unit)? = null,
    employment: Employment? = null,
): Modifier = registered(id, token, employment, derivedJobs = emptySet(), announce = true)

/**
 * Register this element at [id], declaring only the [jobs] the framework cannot see.
 *
 * [Employment.Working] asks for four jobs in one declaration, which would make a developer retype
 * jobs the registry already derives (Invite from an offer or a gate, Locate from a gate, Identify
 * from a token, Receive from being an Act's target) (`foundation.derive`). Declare the rest here
 * instead; a derivable job listed in [jobs] is ignored, because only the graph may credit it: [ElementRegistry.jobsOf] adds them to the derived ones, and Conscience counts the
 * union against [Employment.MINIMUM_JOBS], so an element that truly does four jobs passes and one
 * that does not is reported, without anything being typed twice.
 */
@Composable
fun Modifier.element(
    id: ElementId,
    jobs: Set<Job>,
    token: (@Composable () -> Unit)? = null,
): Modifier = registered(
    id,
    token,
    employment = null,
    derivedJobs = emptySet(),
    announce = true,
    declaredJobs = jobs - DerivedOnlyJobs,
)

/**
 * The jobs only the live graph may credit: declaring one in [element]'s `jobs` credits nothing, the
 * same rule convey applies (`foundation.derive`). Invite comes from offering an Act or holding its
 * gate, Locate from holding a gate, Identify from a token, Receive from being an Act's target.
 */
internal val DerivedOnlyJobs: Set<Job> = setOf(Job.Invite, Job.Locate, Job.Identify, Job.Receive)

/**
 * [element], with the jobs the caller can prove and the announcement the caller will make itself.
 *
 * [announce] false is for an element whose own semantics already speak for it (an [Offer]), so the
 * escort's arrival is not stated twice on one node.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
@Suppress("LongParameterList") // The registration an element makes in one call; splitting it would split the claim.
internal fun Modifier.registered(
    id: ElementId,
    token: (@Composable () -> Unit)?,
    employment: Employment?,
    derivedJobs: Set<Job>,
    announce: Boolean,
    declaredJobs: Set<Job> = emptySet(),
): Modifier {
    val registry = LocalElements.current
    val lifecycleAct = LocalActLifecycle.current
    val occluded = LocalOccluded.current
    val reduced = LocalReducedMotion.current
    val words = LocalConveyanceWords.current
    val requester = remember(id) { BringIntoViewRequester() }
    val focus = remember(id) { EscortFocus() }
    val claim = remember(id) { Any() }
    DisposableEffect(registry, id) {
        registry.attach(id, claim, requester, focus)
        onDispose { registry.forget(id, claim) }
    }
    // Everything that can change without the element changing address is written in place.
    SideEffect {
        registry.update(id, claim, token, employment, lifecycleAct, derivedJobs, occluded, declaredJobs)
    }

    val arriving = registry.articulating == id
    // Read only while arriving, so an escort elsewhere does not recompose every element.
    val arrival = if (arriving) registry.articulationTick else 0
    val settle = remember(id) { Animatable(0f) }
    LaunchedEffect(arriving, arrival, reduced) {
        if (arriving && !reduced) settle.animateTo(1f, Motion.spec(Weight.Light))
        settle.animateTo(0f, Motion.spec(Weight.Medium))
    }

    val placed = bringIntoViewRequester(requester)
        .graphicsLayer {
            val lift = settle.value
            scaleX = 1f + lift * 0.12f
            scaleY = 1f + lift * 0.12f
        }
        .onGloballyPositioned { coordinates ->
            val size = coordinates.size
            val surface = coordinates.findRootCoordinates().size
            registry.place(
                id,
                claim,
                Placement(
                    bounds = Rect(
                        coordinates.localToRoot(Offset.Zero),
                        coordinates.localToRoot(Offset(size.width.toFloat(), size.height.toFloat())),
                    ),
                    visible = !coordinates.boundsInRoot().isEmpty,
                    scrollable = coordinates.insideScrollingContent(),
                ),
                surface.width.toFloat(),
                surface.height.toFloat(),
            )
        }
        .escortFocus(focus)
    return if (announce && arriving) {
        placed.semantics {
            liveRegion = LiveRegionMode.Polite
            stateDescription = words.escorted
        }
    } else {
        placed
    }
}

/**
 * Whether some ancestor of this element lays out content larger than itself along an axis.
 *
 * That is what a scroll container is (`verticalScroll`, `horizontalScroll`, a pager): a viewport
 * placing taller or wider content at an offset. Compose exposes no public scroll-ancestor lookup, so
 * the layout shape is the evidence. It is read from the element's ancestors only, not the element
 * itself, so an oversized element in a fixed clip is not mistaken for scrolling content. A lazy list
 * places only what it shows (plus its beyond-bounds items, which this does not count as scrollable).
 */
internal fun LayoutCoordinates.insideScrollingContent(): Boolean {
    var inner = parentCoordinates ?: return false
    var outer = inner.parentCoordinates
    while (outer != null) {
        if (inner.size.width > outer.size.width || inner.size.height > outer.size.height) return true
        inner = outer
        outer = outer.parentCoordinates
    }
    return false
}

fun subjectElement(subject: SubjectId): ElementId = ElementId("subject:${subject.value}")

/**
 * Where an escort puts focus on arrival at an element.
 *
 * Every registered element carries one focus target that cannot itself take focus: the same shape
 * as a focus group, so Tab and arrow-key traversal pass through it into whatever the element
 * contains and the element adds no tab stop of its own. Requesting focus on such a target enters
 * its first focusable descendant, so an escort to a gate that holds a field or a button focuses
 * that field or button.
 *
 * An element with nothing focusable inside it (a plain [Offer], a bare marker) would leave the
 * request with nowhere to go. Only for that case, and only for the escort, the element is allowed
 * to take focus itself ([holdsItself]); the permission is withdrawn as soon as focus leaves it, so
 * it is never a stop a person tabs onto by accident. The target is the low-level `focusTarget`,
 * which carries no semantics of its own: what a screen reader hears on arrival is the element's
 * own semantics and the escort's announcement.
 */
internal class EscortFocus {
    val requester = FocusRequester()

    /** True only while an escort has given focus to the element itself. Read on every request. */
    var holdsItself: Boolean = false

    /** Focus the first focusable descendant, else the element itself. Whether focus moved. */
    fun take(): Boolean {
        if (requester.requestFocus()) return true
        holdsItself = true
        val taken = requester.requestFocus()
        if (!taken) holdsItself = false
        return taken
    }
}

private fun Modifier.escortFocus(focus: EscortFocus): Modifier =
    onFocusChanged { if (!it.isFocused) focus.holdsItself = false }
        .focusRequester(focus.requester)
        .focusProperties { canFocus = focus.holdsItself }
        .focusTarget()
