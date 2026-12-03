package com.hereliesaz.conveyance

import kotlin.math.hypot

/**
 * A behavioral role inferred from what an element actually does on the live surface.
 *
 * These are deliberately not component classes and not Employment categories. They are the middle
 * vocabulary between raw observations (`Job`, offered Act, Gate address, consequence target) and an
 * SDK construction. That keeps the recommendation engine from becoming a lookup table of visual
 * object names.
 */
enum class BehavioralRole {
    ActionSource,
    ProgressReporter,
    CompletionReporter,
    Interruptible,
    StatusReporter,
    IdentityCarrier,
    GateResolver,
    Destination,
    Locator,
    Navigator,
    GroupContainer,
}

/** Infer behavioral roles from facts already present in an [AuditFrame]. */
fun AuditElement.behavioralRoles(
    gateAddresses: Set<ElementId> = emptySet(),
    targets: Set<ElementId> = emptySet(),
): Set<BehavioralRole> = buildSet {
    if (act != null || Job.Invite in jobs) add(BehavioralRole.ActionSource)
    if (Job.Progress in jobs) add(BehavioralRole.ProgressReporter)
    if (Job.Confirm in jobs) add(BehavioralRole.CompletionReporter)
    if (Job.Interrupt in jobs) add(BehavioralRole.Interruptible)
    if (Job.Report in jobs) add(BehavioralRole.StatusReporter)
    if (Job.Identify in jobs) add(BehavioralRole.IdentityCarrier)
    if (id in gateAddresses) add(BehavioralRole.GateResolver)
    if (Job.Receive in jobs || id in targets) add(BehavioralRole.Destination)
    if (Job.Locate in jobs) add(BehavioralRole.Locator)
    // Reveal is not here: it takes the person nowhere, and counting it would pull every disclosure
    // triangle into Places.
    if (Job.Navigate in jobs || verb == Verb.Enter) add(BehavioralRole.Navigator)
    if (Job.Group in jobs) add(BehavioralRole.GroupContainer)
}

/**
 * A composable-shaped replacement the linter knows how to recommend.
 *
 * Core knows only the behavior a shipped SDK primitive absorbs; it does not depend on Compose.
 * [absorbs] remains useful evidence and compatibility vocabulary, while [roles] is the semantic
 * matching layer used by the standard recipes. Relational constraints are explicit as well: some
 * constructions are not just a bag of behaviors, but behaviors that must belong to one identity.
 */
data class ComposableRecipe(
    val name: String,
    val absorbs: Set<Job>,
    val minFragments: Int = 2,
    val maxFragments: Int = 4,
    val docsAnchor: String,
    val roles: Set<BehavioralRole> = emptySet(),
    val maxOfferedActs: Int? = null,
    val requiresSharedLifecycle: Boolean = false,
) {
    /** Direct documentation for the SDK construction the recommendation names. */
    val docsUrl: String
        get() = "https://github.com/HereLiesAz/Conveyance/blob/main/conveyance-compose/README.md#$docsAnchor"
}

/** The standard replacement vocabulary shipped by the Conveyance SDK. */
object ConveyanceRecipes {
    val Offer = ComposableRecipe(
        name = "Offer",
        absorbs = setOf(Job.Invite, Job.Progress, Job.Confirm, Job.Interrupt),
        docsAnchor = "offer",
        roles = setOf(
            BehavioralRole.ActionSource,
            BehavioralRole.ProgressReporter,
            BehavioralRole.CompletionReporter,
            BehavioralRole.Interruptible,
        ),
        maxOfferedActs = 1,
        requiresSharedLifecycle = true,
    )

    val Form = ComposableRecipe(
        name = "Form",
        absorbs = setOf(Job.Group, Job.Report, Job.Progress, Job.Confirm),
        docsAnchor = "form",
        roles = setOf(
            BehavioralRole.GroupContainer,
            BehavioralRole.StatusReporter,
            BehavioralRole.ProgressReporter,
            BehavioralRole.CompletionReporter,
        ),
    )

    val Collection = ComposableRecipe(
        name = "Collection",
        absorbs = setOf(Job.Group, Job.Identify, Job.Locate, Job.Report),
        docsAnchor = "collection",
        roles = setOf(
            BehavioralRole.GroupContainer,
            BehavioralRole.IdentityCarrier,
            BehavioralRole.Locator,
            BehavioralRole.StatusReporter,
        ),
    )

    val Places = ComposableRecipe(
        name = "Places",
        absorbs = setOf(Job.Locate, Job.Navigate, Job.Group, Job.Identify),
        docsAnchor = "places",
        roles = setOf(
            BehavioralRole.Navigator,
            BehavioralRole.Locator,
            BehavioralRole.GroupContainer,
            BehavioralRole.IdentityCarrier,
        ),
    )

    val all: List<ComposableRecipe> = listOf(Offer, Form, Collection, Places)
}

/** A surface-level suggestion derived from several elements together. */
data class ConsolidationSuggestion(
    val elements: List<ElementId>,
    val combinedJobs: Set<Job>,
    val replacement: ComposableRecipe? = null,
    val combinedRoles: Set<BehavioralRole> = emptySet(),
) {
    fun message(): String = if (replacement != null) {
        val behavior = if (combinedRoles.isNotEmpty()) {
            combinedRoles.joinToString()
        } else {
            combinedJobs.joinToString()
        }
        "Replace ${elements.joinToString { it.value }} with a single Conveyance ${replacement.name}; " +
            "together they already behave as $behavior. ${replacement.docsUrl}"
    } else {
        "Combine ${elements.joinToString { it.value }} into one richer interface object; together they already do " +
            "${combinedJobs.size} jobs: ${combinedJobs.joinToString()}."
    }
}

/**
 * Looks across the whole surface instead of ticketing each under-employed element in isolation.
 *
 * The pipeline is intentionally three-stage:
 *
 * observed facts -> behavioral roles and relations -> SDK construction
 *
 * **Which fragments belong together.** Candidates are visible, non-ambient elements doing fewer than
 * [Employment.MINIMUM_JOBS] jobs. Two candidates are *near* when their centres are within [reach]
 * element-spans of each other. A group is only ever a set of candidates that is *connected* through
 * nearness: two pairs on opposite sides of a screen are two pairs, not one group of four, however
 * well their jobs complement each other. Connected groups of two to four are enumerated with the
 * ESU algorithm, which visits each connected subset exactly once and never looks at a subset that
 * is not connected, so the cost follows the number of genuinely related groups rather than the
 * number of ways to choose four of n.
 *
 * Groups whose jobs together reach four are then chosen greedily and disjointly: a role-based
 * recipe match wins over a raw-job fallback, then the smaller group (do not combine more than
 * needed), then the earlier one. Relations already present in the graph constrain matches too: an
 * `Offer` recommendation requires its lifecycle fragments to be proven members of the same Act
 * lifecycle.
 *
 * **Bounded.** The search examines at most [MAX_GROUPS_EXAMINED] groups, smallest sizes first. A
 * surface so dense that it exceeds that gets suggestions from the groups examined; every candidate
 * left out is still reported on its own by Conscience, so nothing is silently dropped.
 */
object ConsolidationAdvisor {

    /**
     * How near two fragments must be to be considered related, in units of the larger of their two
     * extents averaged. Eight is a judgement: far enough to join a control to the progress and
     * result fragments laid out around it, near enough that a toolbar and a footer are strangers.
     */
    const val DEFAULT_REACH = 8f

    /** The most groups one call will examine, so a screen of a hundred fragments costs milliseconds. */
    const val MAX_GROUPS_EXAMINED = 20_000

    private const val SMALLEST_GROUP = 2
    private const val LARGEST_GROUP = 4

    private val lifecycleJobs = setOf(Job.Progress, Job.Confirm, Job.Report, Job.Interrupt)

    fun suggest(
        frame: AuditFrame,
        recipes: List<ComposableRecipe> = ConveyanceRecipes.all,
        reach: Float = DEFAULT_REACH,
    ): List<ConsolidationSuggestion> {
        require(reach > 0f) { "Nearness needs a positive reach: $reach" }
        val candidates = frame.elements.filter {
            it.visible && !it.ambient && it.jobs.isNotEmpty() && it.jobs.size < Employment.MINIMUM_JOBS
        }
        if (candidates.size < SMALLEST_GROUP) return emptyList()

        val targets = frame.elements.mapNotNullTo(mutableSetOf()) { it.target }
        val roles = candidates.map { it.behavioralRoles(frame.gateAddresses, targets) }
        val neighbours = neighbourhoods(candidates, reach)

        val found = mutableListOf<Group>()
        val work = intArrayOf(0)
        for (size in SMALLEST_GROUP..minOf(LARGEST_GROUP, candidates.size)) {
            enumerateConnected(neighbours, size, work) { members ->
                val jobs = members.flatMapTo(mutableSetOf<Job>()) { candidates[it].jobs }
                if (jobs.size >= Employment.MINIMUM_JOBS) {
                    val group = members.map { candidates[it] }
                    val groupRoles = members.flatMapTo(mutableSetOf<BehavioralRole>()) { roles[it] }
                    found += Group(members, jobs, groupRoles, recipeFor(group, jobs, groupRoles, recipes))
                }
            }
        }

        val ordered = found.sortedWith(
            compareByDescending<Group> { it.recipe != null }
                .thenBy { it.members.size }
                .thenComparator { a, b -> compareLexicographically(a.members, b.members) },
        )

        val used = BooleanArray(candidates.size)
        return buildList {
            ordered.forEach { group ->
                if (group.members.none { used[it] }) {
                    group.members.forEach { used[it] = true }
                    add(
                        ConsolidationSuggestion(
                            elements = group.members.map { candidates[it].id },
                            combinedJobs = group.jobs,
                            replacement = group.recipe,
                            combinedRoles = group.roles,
                        ),
                    )
                }
            }
        }
    }

    /** One connected set of candidates (by index into the candidate list) that together do enough. */
    private class Group(
        val members: IntArray,
        val jobs: Set<Job>,
        val roles: Set<BehavioralRole>,
        val recipe: ComposableRecipe?,
    )

    private fun recipeFor(
        group: List<AuditElement>,
        jobs: Set<Job>,
        roles: Set<BehavioralRole>,
        recipes: List<ComposableRecipe>,
    ): ComposableRecipe? {
        val offeredActs = group.mapNotNullTo(mutableSetOf()) { it.act }
        return recipes
            .filter { group.size in it.minFragments..it.maxFragments }
            .filter { candidate ->
                candidate.maxOfferedActs == null || offeredActs.size <= candidate.maxOfferedActs
            }
            .filter { candidate -> !candidate.requiresSharedLifecycle || sharesOneLifecycle(group) }
            .filter { candidate ->
                if (candidate.roles.isNotEmpty()) {
                    roles.containsAll(candidate.roles)
                } else {
                    jobs.containsAll(candidate.absorbs)
                }
            }
            .maxWithOrNull(
                compareBy<ComposableRecipe> { it.roles.size }
                    .thenBy { it.absorbs.size },
            )
    }

    private fun sharesOneLifecycle(elements: List<AuditElement>): Boolean {
        val offeredActs = elements.mapNotNullTo(mutableSetOf()) { it.act }
        if (offeredActs.size != 1) return false
        val lifecycle = offeredActs.single()

        return elements
            .filter { element -> element.jobs.any { it in lifecycleJobs } }
            .all { element -> element.act == lifecycle || element.lifecycleAct == lifecycle }
    }

    /**
     * For each candidate, the sorted indices of the others it is near.
     *
     * Two candidates are near when their centres are within [reach] times the mean of their own
     * larger extents. Pairwise, so nearness does not depend on who else is in the group.
     */
    private fun neighbourhoods(candidates: List<AuditElement>, reach: Float): Array<IntArray> {
        val cx = DoubleArray(candidates.size) { (candidates[it].left + candidates[it].width / 2f).toDouble() }
        val cy = DoubleArray(candidates.size) { (candidates[it].top + candidates[it].height / 2f).toDouble() }
        val span = DoubleArray(candidates.size) {
            maxOf(candidates[it].width, candidates[it].height, 1f).toDouble()
        }
        val near = Array(candidates.size) { mutableListOf<Int>() }
        for (a in candidates.indices) {
            for (b in a + 1 until candidates.size) {
                val limit = reach * (span[a] + span[b]) / 2.0
                if (hypot(cx[a] - cx[b], cy[a] - cy[b]) <= limit) {
                    near[a] += b
                    near[b] += a
                }
            }
        }
        return Array(candidates.size) { near[it].toIntArray() }
    }

    /**
     * Whether the ascending [sorted] array holds [value]. A hand-rolled search because the stdlib's
     * `IntArray.binarySearch` does not resolve in common code on the JS and wasm targets.
     */
    private fun containsSorted(sorted: IntArray, value: Int): Boolean {
        var low = 0
        var high = sorted.size - 1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val probe = sorted[mid]
            if (probe < value) low = mid + 1 else if (probe > value) high = mid - 1 else return true
        }
        return false
    }

    /**
     * Calls [visit] with every connected subset of exactly [size] vertices (sorted), each once,
     * stopping once [work] (a shared counter) reaches [MAX_GROUPS_EXAMINED].
     *
     * ESU (Wernicke 2006): grow a subset from its smallest vertex, extending only with vertices
     * that are larger than the root and adjacent to the newest member but to no earlier one, so no
     * subset is produced twice and no disconnected subset is ever formed.
     */
    private fun enumerateConnected(
        neighbours: Array<IntArray>,
        size: Int,
        work: IntArray,
        visit: (IntArray) -> Unit,
    ) {
        fun adjacent(a: Int, b: Int) = containsSorted(neighbours[a], b)

        fun extend(subset: IntArray, extension: List<Int>, root: Int) {
            work[0]++
            if (subset.size == size) {
                visit(subset.sortedArray())
                return
            }
            val pending = extension.toMutableList()
            while (pending.isNotEmpty() && work[0] < MAX_GROUPS_EXAMINED) {
                val next = pending.removeAt(pending.lastIndex)
                val grown = subset + next
                val widened = pending.toMutableList()
                for (candidate in neighbours[next]) {
                    if (candidate > root && grown.none { it == candidate || adjacent(it, candidate) && it != next }) {
                        widened += candidate
                    }
                }
                extend(grown, widened, root)
            }
        }

        for (root in neighbours.indices) {
            if (work[0] >= MAX_GROUPS_EXAMINED) return
            extend(intArrayOf(root), neighbours[root].filter { it > root }, root)
        }
    }

    private fun compareLexicographically(a: IntArray, b: IntArray): Int {
        for (i in 0 until minOf(a.size, b.size)) {
            if (a[i] != b[i]) return a[i].compareTo(b[i])
        }
        return a.size.compareTo(b.size)
    }
}
