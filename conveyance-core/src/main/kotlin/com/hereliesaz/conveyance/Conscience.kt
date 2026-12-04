package com.hereliesaz.conveyance

/** Which kind of design observation a finding is about. */
enum class Audit {
    IdleWorker,
    DeadEnd,
    HeroOfTheHill,

    /** An element declared [Employment.Ambient] that nonetheless offers an act. */
    AmbientThatWorks,

    /** An act offered by an element that is not composed anywhere. */
    UnreachableAct,

    /** An element that invites but has no act behind it. */
    MuteInvitation,

    /** One address answered for by more than one composable. */
    ContestedAddress,

    /** More chrome per act than [Census.CROWDED]. */
    CrowdedSurface,

    /** A [Census] whose categories claim more elements than exist. */
    CensusMismatch,

    /** A place whose origin is not on the surface it is declared on. */
    OrphanedPlace,
}

enum class Severity { Error, Warning }

/**
 * What a finding stands on.
 *
 * An [Error] may only rest on a [Proven] fact: something the declarations or the live registry
 * establish outright, such as a gate whose resolver is not on the surface. A [Warning] may rest on
 * either. Anything an advisor merely infers from shape and proximity stays an [Inferred] warning,
 * because a build that fails on a guess teaches developers that the framework lies.
 */
enum class Evidence { Proven, Inferred }

data class RuleGuide(
    val docs: String,
)

data class Finding(
    val audit: Audit,
    val severity: Severity,
    val where: String,
    val because: String,
    val instead: String,
    val guide: RuleGuide,
    val evidence: Evidence = Evidence.Inferred,
    /**
     * The exact fact the finding stands on, printed so it can be checked: the element, the act, the
     * count. Required for every [Severity.Error].
     */
    val witness: String? = null,
) {
    init {
        require(severity != Severity.Error || (evidence == Evidence.Proven && !witness.isNullOrBlank())) {
            "An Error must be proven and must print its witness: $audit at $where"
        }
    }

    override fun toString(): String = buildString {
        append("[$severity] $audit at $where\n")
        append("Found: $because\n")
        if (witness != null) append("Witness: $witness\n")
        append("Try: $instead\n")
        append("Examples, ideas, and opt-out: ${guide.docs}")
    }
}

/**
 * The verification layer.
 *
 * Conscience reasons about Acts, elements, gates, and their relationships. Employment remains the
 * answer to "why is this element here?"; Act emphasis remains the answer to "how much functional
 * prominence does this Act deserve?" Neither is derived from the other.
 *
 * **Severity is evidence, not mood.** A finding is an [Severity.Error] only when it is [Evidence.Proven]
 * by the declarations or the registry and says so with a witness: a gate whose resolver is not on
 * the surface, an act nobody can reach, an ambient element that works, a place with no origin.
 * Findings that rest on inference (an advisor's consolidation, a crowded surface) are warnings.
 * [blocks] is true exactly when at least one Error exists.
 */
object Conscience {

    val employmentGuide = RuleGuide(
        docs = "https://github.com/HereLiesAz/Conveyance/blob/main/docs/RULES-AND-OPTOUTS.md#employment",
    )

    val gateGuide = RuleGuide(
        docs = "https://github.com/HereLiesAz/Conveyance/blob/main/docs/RULES-AND-OPTOUTS.md#gates",
    )

    val emphasisGuide = RuleGuide(
        docs = "https://github.com/HereLiesAz/Conveyance/blob/main/docs/RULES-AND-OPTOUTS.md#act-emphasis",
    )

    val placeGuide = RuleGuide(
        docs = "https://github.com/HereLiesAz/Conveyance/blob/main/docs/RULES-AND-OPTOUTS.md#continuity-of-place",
    )

    /** How many ids a witness names before it says "and N more". */
    private const val WITNESS_IDS = 8

    fun audit(product: Product): List<Finding> = product.surfaces.flatMap { audit(it) }

    /**
     * Audit what a surface declares: that every gate's resolver and every place's origin is an
     * element of the surface. Gates and places are taken from [Surface.acts] as well as from the
     * explicit lists, so declaring the acts is enough.
     */
    fun audit(surface: Surface): List<Finding> = buildList {
        addAll(deadEnds(surface))
        addAll(orphanedPlaces(surface))
    }

    fun audit(frame: AuditFrame): List<Finding> = buildList {
        addAll(idleWorkers(frame))
        addAll(ambientThatWorks(frame))
        addAll(heroOfTheHill(frame))
        addAll(deadEnds(frame))
        addAll(census(frame))
    }

    private fun idleWorkers(frame: AuditFrame): List<Finding> {
        val underEmployed = frame.elements.filter {
            it.visible && !it.ambient && it.jobs.size < Employment.MINIMUM_JOBS
        }
        if (underEmployed.isEmpty()) return emptyList()

        val byId = frame.elements.associateBy { it.id }
        val suggestions = ConsolidationAdvisor.suggest(frame)
        val covered = suggestions.flatMapTo(mutableSetOf()) { it.elements }

        val findings = suggestions.map { suggestion ->
            val because = suggestion.elements.joinToString(
                prefix = "related under-employed elements ",
                separator = ", ",
            ) { id -> "${id.value} (${byId.getValue(id).jobs.size})" }

            Finding(
                audit = Audit.IdleWorker,
                severity = Severity.Warning,
                where = frame.surface,
                because = because,
                instead = suggestion.message(),
                guide = employmentGuide,
            )
        }.toMutableList()

        underEmployed.filter { it.id !in covered }.forEach { element ->
            findings += Finding(
                audit = Audit.IdleWorker,
                severity = Severity.Warning,
                where = frame.surface,
                because = "${element.id.value} is doing ${element.jobs.size} jobs",
                instead = "Reimagine it until it honestly does four jobs. Enrich interface objects.",
                guide = employmentGuide,
            )
        }

        return findings
    }

    /**
     * Ambient is not a loophole.
     *
     * [Employment.Ambient] says an element is not pretending to work, which is what excuses it from
     * the four-job rule. An ambient element that offers an act, or that the registry derived an
     * Invite for, is pretending: it is working and has opted out of being held to it. That is a
     * contradiction between the declaration and the registry, and the registry is not the side that
     * is wrong.
     */
    private fun ambientThatWorks(frame: AuditFrame): List<Finding> =
        frame.elements
            .filter { it.ambient && (it.act != null || Job.Invite in it.jobs) }
            .map { element ->
                Finding(
                    audit = Audit.AmbientThatWorks,
                    severity = Severity.Error,
                    where = "${frame.surface}/${element.id.value}",
                    because = "${element.id.value} is declared Ambient but " +
                        if (element.act != null) "offers ${element.act.value}" else "is derived as inviting",
                    instead = "Declare it Employment.Working with four real jobs, or stop it offering the act: " +
                        "Ambient means the element is not pretending to work.",
                    guide = employmentGuide,
                    evidence = Evidence.Proven,
                    witness = "ambient=true act=${element.act?.value} jobs=${element.jobs.joinToString()}",
                )
            }

    /**
     * One screen, one hero at most.
     *
     * Heroic is the title level of the Act outline. If more than one visible Act claims that level,
     * nobody keeps the crown: every visible Act resolves one rung lower until the screen names a
     * single Heroic Act again.
     *
     * Counted by Act, not by element: one Heroic Act offered from a toolbar and from a floating
     * control is still one Act claiming the slot once. Elements that are not visible claim nothing.
     * This is the same count a binding resolves emphasis with.
     */
    private fun heroOfTheHill(frame: AuditFrame): List<Finding> {
        val claimants = frame.elements
            .filter { it.visible && it.act != null && it.emphasis == ActEmphasis.Heroic }
            .groupBy({ it.act!! }, { it.id })
        if (claimants.size < 2) return emptyList()

        val named = claimants.keys.joinToString { it.value }
        return listOf(
            Finding(
                audit = Audit.HeroOfTheHill,
                severity = Severity.Warning,
                where = frame.surface,
                because = "${claimants.size} visible Acts claim Heroic ($named); " +
                    "a screen can present only one hero moment",
                instead = "Choose one Heroic Act. Until then the screen resolves every Act one level lower: " +
                    "Heroic→Primary, Primary→Secondary, Secondary→Tertiary, Tertiary→Supporting.",
                guide = emphasisGuide,
                evidence = Evidence.Proven,
                witness = claimants.entries.joinToString("; ") { (act, elements) ->
                    "${act.value} from ${elements.joinToString { it.value }}"
                },
            ),
        )
    }

    private fun deadEnds(surface: Surface): List<Finding> {
        val present = surface.elements.map { it.id }.toSet()
        return gatesOf(surface).filter { it.livesAt !in present }.map { gate ->
            Finding(
                audit = Audit.DeadEnd,
                severity = Severity.Error,
                where = "${surface.name}/${gate.id}",
                because = "its declared resolver ${gate.livesAt.value} is not on this surface",
                instead = "Expose the resolver or rethink the blocker.",
                guide = gateGuide,
                evidence = Evidence.Proven,
                witness = "gate ${gate.id} lives at ${gate.livesAt.value}; surface ${surface.name} declares " +
                    sample(present),
            )
        }
    }

    private fun deadEnds(frame: AuditFrame): List<Finding> {
        // A resolver scrolled out of view is not a dead end: the escort brings it into view.
        val present = frame.elements.filter { it.visible || it.reachable }.map { it.id }.toSet()
        return frame.gateAddresses.filter { it !in present }.map { address ->
            Finding(
                audit = Audit.DeadEnd,
                severity = Severity.Error,
                where = "${frame.surface}/${address.value}",
                because = "its declared resolver did not compose in this frame",
                instead = "Expose the resolver or rethink the blocker.",
                guide = gateGuide,
                evidence = Evidence.Proven,
                witness = "gate address ${address.value}; reachable elements in frame: ${sample(present)}",
            )
        }
    }

    private fun orphanedPlaces(surface: Surface): List<Finding> {
        val present = surface.elements.map { it.id }.toSet()
        return placesOf(surface).filter { it.origin != null && it.origin !in present }.map { place ->
            Finding(
                audit = Audit.OrphanedPlace,
                severity = Severity.Error,
                where = "${surface.name}/${place.id.value}",
                because = "the element it grows out of, ${place.origin?.value}, is not on this surface",
                instead = "Declare the origin element, or begin there with Place.root(...) if no antecedent exists.",
                guide = placeGuide,
                evidence = Evidence.Proven,
                witness = "place ${place.id.value} origin=${place.origin?.value}; surface ${surface.name} declares " +
                    sample(present),
            )
        }
    }

    /** The census, read for the defects it can prove and the one it can only suspect. */
    private fun census(frame: AuditFrame): List<Finding> = buildList {
        val census = frame.census

        census.unreachable.forEach { act ->
            add(
                Finding(
                    audit = Audit.UnreachableAct,
                    severity = Severity.Error,
                    where = "${frame.surface}/${act.value}",
                    because = "${act.value} is offered, but no element that offers it is composed",
                    instead = "Compose the element that offers it, or stop offering the act: " +
                        "something offered that cannot be reached is not offered.",
                    guide = gateGuide,
                    evidence = Evidence.Proven,
                    witness = "census.unreachable contains ${act.value}; census counts ${census.acts} acts, " +
                        "${census.reachable} reachable",
                ),
            )
        }

        census.mute.forEach { id ->
            add(
                Finding(
                    audit = Audit.MuteInvitation,
                    severity = Severity.Warning,
                    where = "${frame.surface}/${id.value}",
                    because = "${id.value} invites, but no act is offered from it",
                    instead = "Offer the act from it, or stop it inviting: an invitation with nothing behind it " +
                        "teaches a rule that is not true.",
                    guide = employmentGuide,
                    evidence = Evidence.Proven,
                    witness = "census.mute contains ${id.value}",
                ),
            )
        }

        census.contested.forEach { id ->
            add(
                Finding(
                    audit = Audit.ContestedAddress,
                    severity = Severity.Warning,
                    where = "${frame.surface}/${id.value}",
                    because = "${id.value} is answered for by more than one composable",
                    instead = "Give each its own ElementId unless this is a place transition in flight.",
                    guide = employmentGuide,
                    evidence = Evidence.Proven,
                    witness = "census.contested contains ${id.value}",
                ),
            )
        }

        if (census.overcounted > 0) {
            add(
                Finding(
                    audit = Audit.CensusMismatch,
                    severity = Severity.Error,
                    where = frame.surface,
                    because = "the census counts ${census.overcounted} more elements than exist",
                    instead = "Count each element as one thing: inviting, content or ambient, never two.",
                    guide = employmentGuide,
                    evidence = Evidence.Proven,
                    witness = "elements=${census.elements} inviting=${census.inviting} " +
                        "content=${census.content} ambient=${census.ambient}",
                ),
            )
        }

        if (census.chromePerAct > Census.CROWDED) {
            add(
                Finding(
                    audit = Audit.CrowdedSurface,
                    severity = Severity.Warning,
                    where = frame.surface,
                    because = "${census.chrome} chrome elements for ${census.acts} acts is " +
                        "${census.chromePerAct} per act; the line is ${Census.CROWDED}",
                    instead = "Say what each piece of chrome is for, or strike it. Crossing the line " +
                        "owes an explanation, not necessarily a change.",
                    guide = employmentGuide,
                ),
            )
        }
    }

    /** Every gate the surface declares, plus every gate its acts require, each counted once. */
    private fun gatesOf(surface: Surface): List<Gate> =
        distinctByIdentity(surface.gates + surface.acts.flatMap { it.requires })

    /** Every place the surface declares, plus every place its acts enter, each counted once. */
    private fun placesOf(surface: Surface): List<Place> =
        distinctByIdentity(
            surface.places + surface.acts.mapNotNull { (it.consequence as? Consequence.Enter)?.place },
        )

    /** Gates and places have no value equality; two with one id are two things, so identity it is. */
    private fun <T : Any> distinctByIdentity(items: List<T>): List<T> {
        val out = mutableListOf<T>()
        items.forEach { item -> if (out.none { it === item }) out += item }
        return out
    }

    private fun sample(ids: Set<ElementId>): String {
        val shown = ids.take(WITNESS_IDS).joinToString { it.value }
        val more = ids.size - WITNESS_IDS
        return "[$shown${if (more > 0) ", and $more more" else ""}]"
    }

    /** Whether any finding is an Error. Warnings inform; they do not block. */
    fun blocks(findings: List<Finding>): Boolean = findings.any { it.severity == Severity.Error }
}
