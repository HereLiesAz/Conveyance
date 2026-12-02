package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class RecommendationTest {

    private fun element(
        id: String,
        jobs: Set<Job>,
        left: Float,
        act: ActId? = null,
        lifecycleAct: ActId? = null,
        verb: Verb? = null,
        target: ElementId? = null,
    ) = AuditElement(
        id = ElementId(id),
        left = left,
        top = 0f,
        width = 20f,
        height = 20f,
        visible = true,
        act = act,
        lifecycleAct = lifecycleAct,
        verb = verb,
        target = target,
        jobs = jobs,
    )

    @Test
    fun `observed facts derive behavioral roles without component names`() {
        val source = element(
            id = "anything",
            jobs = setOf(Job.Invite, Job.Interrupt),
            left = 0f,
            act = ActId("save"),
        )

        val roles = source.behavioralRoles()

        assertTrue(BehavioralRole.ActionSource in roles)
        assertTrue(BehavioralRole.Interruptible in roles)
    }

    @Test
    fun `gate address derives gate resolver role`() {
        val id = ElementId("recipient")
        val resolver = element(
            id = id.value,
            jobs = setOf(Job.Locate),
            left = 0f,
        )

        val roles = resolver.behavioralRoles(setOf(id))

        assertTrue(BehavioralRole.GateResolver in roles)
        assertTrue(BehavioralRole.Locator in roles)
    }

    @Test
    fun `consequence target derives destination role from the graph`() {
        val destinationId = ElementId("wherever")
        val source = element(
            id = "source.with.no.naming.clue",
            jobs = setOf(Job.Invite),
            left = 0f,
            act = ActId("move"),
            target = destinationId,
        )
        val destination = element(
            id = destinationId.value,
            jobs = setOf(Job.Identify),
            left = 24f,
        )
        val targets = listOf(source, destination).mapNotNullTo(mutableSetOf()) { it.target }

        val roles = destination.behavioralRoles(targets = targets)

        assertTrue(BehavioralRole.Destination in roles)
    }

    @Test
    fun `proven fragmented action lifecycle maps through roles to Offer`() {
        val save = ActId("save")
        val source = element(
            id = "save.source",
            jobs = setOf(Job.Invite, Job.Interrupt),
            left = 0f,
            act = save,
        )
        val progress = element(
            id = "save.progress",
            jobs = setOf(Job.Progress),
            left = 24f,
            lifecycleAct = save,
        )
        val completion = element(
            id = "save.complete",
            jobs = setOf(Job.Confirm),
            left = 48f,
            lifecycleAct = save,
        )
        val frame = AuditFrame(
            surface = "editor",
            census = Census(0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()),
            elements = listOf(source, progress, completion),
        )

        val suggestion = ConsolidationAdvisor.suggest(frame).single()

        assertEquals(ConveyanceRecipes.Offer, suggestion.replacement)
        assertTrue(BehavioralRole.ActionSource in suggestion.combinedRoles)
        assertTrue(BehavioralRole.ProgressReporter in suggestion.combinedRoles)
        assertTrue(BehavioralRole.CompletionReporter in suggestion.combinedRoles)
        assertTrue(suggestion.message().contains("Conveyance Offer"))
    }

    @Test
    fun `nearby lifecycle shaped fragments are not guessed to belong to an Offer`() {
        val source = element(
            id = "save.source",
            jobs = setOf(Job.Invite, Job.Interrupt),
            left = 0f,
            act = ActId("save"),
        )
        val progress = element(
            id = "mystery.progress",
            jobs = setOf(Job.Progress),
            left = 24f,
        )
        val completion = element(
            id = "mystery.complete",
            jobs = setOf(Job.Confirm),
            left = 48f,
        )
        val frame = AuditFrame(
            surface = "editor",
            census = Census(0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()),
            elements = listOf(source, progress, completion),
        )

        val suggestion = ConsolidationAdvisor.suggest(frame).single()

        assertNull(suggestion.replacement)
        assertTrue(suggestion.message().startsWith("Combine"))
    }

    @Test
    fun `Offer never absorbs two distinct offered Acts into one lifecycle`() {
        val firstAct = element(
            id = "first.source",
            jobs = setOf(Job.Invite, Job.Progress),
            left = 0f,
            act = ActId("first"),
        )
        val secondAct = element(
            id = "second.source",
            jobs = setOf(Job.Interrupt),
            left = 24f,
            act = ActId("second"),
        )
        val completion = element(
            id = "completion",
            jobs = setOf(Job.Confirm),
            left = 48f,
        )
        val frame = AuditFrame(
            surface = "editor",
            census = Census(0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()),
            elements = listOf(firstAct, secondAct, completion),
        )

        val suggestion = ConsolidationAdvisor.suggest(frame).single()

        assertNull(suggestion.replacement)
        assertTrue(suggestion.message().startsWith("Combine"))
    }

    @Test
    fun `custom legacy recipe can still match raw jobs`() {
        val legacy = ComposableRecipe(
            name = "LegacyThing",
            absorbs = setOf(Job.Invite, Job.Report, Job.Progress, Job.Interrupt),
            docsAnchor = "legacy",
        )
        val first = element(
            id = "a",
            jobs = setOf(Job.Invite, Job.Report),
            left = 0f,
        )
        val second = element(
            id = "b",
            jobs = setOf(Job.Progress, Job.Interrupt),
            left = 24f,
        )
        val frame = AuditFrame(
            surface = "legacy",
            census = Census(0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()),
            elements = listOf(first, second),
        )

        assertEquals(legacy, ConsolidationAdvisor.suggest(frame, recipes = listOf(legacy)).single().replacement)
    }

    private fun row(count: Int, spacing: Float, jobs: (Int) -> Set<Job>) =
        (0 until count).map { element("e$it", jobs(it), left = it * spacing) }

    private fun frameOf(elements: List<AuditElement>) =
        AuditFrame(surface = "s", census = Census(0, 0, 0, 0, 0, 0), elements = elements)

    @Test
    fun `a disclosure is not a navigator`() {
        val reveal = element("triangle", setOf(Job.Invite), left = 0f, verb = Verb.Reveal)
        val enter = element("link", setOf(Job.Invite), left = 0f, verb = Verb.Enter)

        assertTrue(BehavioralRole.Navigator !in reveal.behavioralRoles())
        assertTrue(BehavioralRole.Navigator in enter.behavioralRoles())
    }

    /**
     * Four jobs spread over two places on a screen are not one missing object, however well the
     * jobs complement each other.
     */
    @Test
    fun `two related pairs far apart are not merged into one group`() {
        val frame = frameOf(
            listOf(
                element("a", setOf(Job.Invite), left = 0f),
                element("b", setOf(Job.Report), left = 24f),
                element("c", setOf(Job.Progress), left = 5000f),
                element("d", setOf(Job.Confirm), left = 5024f),
            ),
        )

        assertTrue(ConsolidationAdvisor.suggest(frame).isEmpty())
    }

    @Test
    fun `a chain of near neighbours is one group even when its ends are far apart`() {
        val frame = frameOf(
            listOf(
                element("a", setOf(Job.Invite), left = 0f),
                element("b", setOf(Job.Report), left = 150f),
                element("c", setOf(Job.Progress, Job.Confirm), left = 300f),
            ),
        )

        val suggestion = ConsolidationAdvisor.suggest(frame).single()

        assertEquals(listOf("a", "b", "c"), suggestion.elements.map { it.value })
    }

    @Test
    fun `reach decides how near is near`() {
        val frame = frameOf(
            listOf(
                element("a", setOf(Job.Invite, Job.Report), left = 0f),
                element("b", setOf(Job.Progress, Job.Interrupt), left = 24f),
            ),
        )

        assertEquals(1, ConsolidationAdvisor.suggest(frame).size)
        assertTrue(ConsolidationAdvisor.suggest(frame, reach = 0.5f).isEmpty())
        assertFailsWith<IllegalArgumentException> { ConsolidationAdvisor.suggest(frame, reach = 0f) }
    }

    @Test
    fun `fragments that are not visible are never consolidated`() {
        val hidden = listOf(
            element("a", setOf(Job.Invite, Job.Report), left = 0f),
            element("b", setOf(Job.Progress, Job.Interrupt), left = 24f),
        ).map { it.copy(visible = false) }

        assertTrue(ConsolidationAdvisor.suggest(frameOf(hidden)).isEmpty())
    }

    @Test
    fun `fragments declared ambient are never consolidated`() {
        val ornament = listOf(
            element("a", setOf(Job.Invite, Job.Report), left = 0f),
            element("b", setOf(Job.Progress, Job.Interrupt), left = 24f),
        ).map { it.copy(ambient = true) }

        assertTrue(ConsolidationAdvisor.suggest(frameOf(ornament)).isEmpty())
    }

    /** The old enumeration cost O(n^4) whatever the layout; a hundred fragments took seconds. */
    @Test
    fun `a screen of scattered fragments is searched in a blink`() {
        val frame = frameOf(row(count = 150, spacing = 10_000f) { setOf(Job.Invite) })
        val started = TimeSource.Monotonic.markNow()

        val suggestions = ConsolidationAdvisor.suggest(frame)

        assertTrue(suggestions.isEmpty())
        assertTrue(started.elapsedNow() < 2.seconds, "took ${started.elapsedNow()}")
    }

    @Test
    fun `a dense screen is bounded and its suggestions never share an element`() {
        val frame = frameOf(
            row(count = 150, spacing = 10f) { index ->
                if (index % 2 == 0) setOf(Job.Invite, Job.Report) else setOf(Job.Progress, Job.Interrupt)
            },
        )
        val started = TimeSource.Monotonic.markNow()

        val suggestions = ConsolidationAdvisor.suggest(frame)

        assertTrue(started.elapsedNow() < 2.seconds, "took ${started.elapsedNow()}")
        assertTrue(suggestions.isNotEmpty())
        val used = suggestions.flatMap { it.elements }
        assertEquals(used.size, used.toSet().size, "Each element belongs to at most one suggestion.")
        assertTrue(suggestions.all { it.elements.size in 2..4 })
        assertTrue(suggestions.all { it.combinedJobs.size >= Employment.MINIMUM_JOBS })
    }

    @Test
    fun `the smallest group that does enough wins`() {
        val frame = frameOf(
            listOf(
                element("a", setOf(Job.Invite, Job.Report), left = 0f),
                element("b", setOf(Job.Progress, Job.Interrupt), left = 24f),
                element("c", setOf(Job.Confirm), left = 48f),
            ),
        )

        val suggestion = ConsolidationAdvisor.suggest(frame).single()

        assertEquals(listOf("a", "b"), suggestion.elements.map { it.value })
    }
}
