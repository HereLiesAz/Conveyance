package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConscienceTest {

    private val send = ElementId("invoice.send")
    private val field = ElementId("recipient.field")

    private fun element(id: ElementId) = DeclaredElement(
        id = id,
        employment = Employment.Working(Job.Invite, Job.Report, Job.Progress, Job.Interrupt),
    )

    private fun auditElement(
        id: ElementId,
        jobs: Set<Job> = setOf(Job.Invite, Job.Report, Job.Progress, Job.Interrupt),
        ambient: Boolean = false,
        left: Float = 0f,
        top: Float = 0f,
        width: Float = 20f,
        height: Float = 20f,
        act: ActId? = null,
        emphasis: ActEmphasis? = null,
        visible: Boolean = true,
        lifecycleAct: ActId? = null,
        reachable: Boolean = visible,
    ) = AuditElement(
        id = id,
        left = left,
        top = top,
        width = width,
        height = height,
        visible = visible,
        act = act,
        lifecycleAct = lifecycleAct,
        jobs = jobs,
        emphasis = emphasis,
        ambient = ambient,
        reachable = reachable,
    )

    private val emptyCensus = Census(0, 0, 0, 0, 0, 0)

    private fun frameOf(vararg elements: AuditElement, census: Census = emptyCensus) =
        AuditFrame(surface = "s", census = census, elements = elements.toList())

    @Test
    fun `a gate whose resolver is absent is reported`() {
        val gate = Gate("recipient", livesAt = ElementId("nowhere")) { false }
        val findings = Conscience.audit(
            Surface("s", elements = listOf(element(send)), gates = listOf(gate)),
        )
        assertEquals(1, findings.count { it.audit == Audit.DeadEnd })
    }

    @Test
    fun `a reachable gate produces no finding`() {
        val gate = Gate("recipient", livesAt = field) { true }
        val findings = Conscience.audit(
            Surface(
                "invoice",
                elements = listOf(element(send), element(field)),
                gates = listOf(gate),
                places = listOf(Place.from("invoice.detail", origin = send)),
            ),
        )
        assertTrue(findings.isEmpty(), "A coherent surface should produce nothing to read: $findings")
    }

    @Test
    fun `a live working element doing fewer than four jobs is an idle worker`() {
        val frame = frameOf(auditElement(send, jobs = setOf(Job.Invite, Job.Report)))
        assertEquals(1, Conscience.audit(frame).count { it.audit == Audit.IdleWorker })
    }

    @Test
    fun `ambient explicitly opts out of the four job rule`() {
        val frame = frameOf(auditElement(send, jobs = emptySet(), ambient = true))
        assertTrue(Conscience.audit(frame).none { it.audit == Audit.IdleWorker })
    }

    @Test
    fun `related idle workers are consolidated into one surface-level recommendation`() {
        val frame = frameOf(
            auditElement(ElementId("invoice.button"), jobs = setOf(Job.Invite, Job.Interrupt), left = 0f),
            auditElement(ElementId("invoice.status"), jobs = setOf(Job.Report, Job.Progress), left = 24f),
            auditElement(ElementId("invoice.identity"), jobs = setOf(Job.Identify, Job.Confirm), left = 48f),
        )

        // Any pair already reaches four jobs, so the advisor combines no more than it needs: the
        // nearest pair becomes one recommendation and the third fragment is reported on its own.
        val findings = Conscience.audit(frame).filter { it.audit == Audit.IdleWorker }
        assertEquals(2, findings.size, findings.joinToString("\n\n"))
        val combined = findings.single { it.instead.startsWith("Combine") }.toString()
        assertTrue(combined.contains("invoice.button"), combined)
        assertTrue(combined.contains("invoice.status"), combined)
        assertFalse(combined.contains("invoice.identity"), combined)
        val alone = findings.single { !it.instead.startsWith("Combine") }
        assertEquals("invoice.identity is doing 2 jobs", alone.because)
    }

    @Test
    fun `fragmented action feedback maps directly to the SDK Offer composable`() {
        val save = ActId("save")
        val frame = AuditFrame(
            surface = "editor",
            census = emptyCensus,
            elements = listOf(
                auditElement(
                    ElementId("save.button"),
                    jobs = setOf(Job.Invite, Job.Interrupt),
                    left = 0f,
                    act = save,
                ),
                auditElement(
                    ElementId("save.spinner"),
                    jobs = setOf(Job.Progress),
                    left = 24f,
                    lifecycleAct = save,
                ),
                auditElement(
                    ElementId("save.success"),
                    jobs = setOf(Job.Confirm),
                    left = 48f,
                    lifecycleAct = save,
                ),
            ),
        )

        val log = Conscience.audit(frame).single { it.audit == Audit.IdleWorker }.toString()
        assertTrue(log.contains("Replace"), log)
        assertTrue(log.contains("save.button"), log)
        assertTrue(log.contains("save.spinner"), log)
        assertTrue(log.contains("save.success"), log)
        assertTrue(log.contains("Conveyance Offer"), log)
    }

    @Test
    fun `two visible heroic acts trigger HeroOfTheHill`() {
        val frame = AuditFrame(
            surface = "release",
            census = emptyCensus,
            elements = listOf(
                auditElement(ElementId("publish"), act = ActId("publish"), emphasis = ActEmphasis.Heroic),
                auditElement(
                    ElementId("share"), act = ActId("share"), emphasis = ActEmphasis.Heroic, left = 24f,
                ),
                auditElement(
                    ElementId("preview"), act = ActId("preview"), emphasis = ActEmphasis.Primary, left = 48f,
                ),
            ),
        )

        val finding = Conscience.audit(frame).single { it.audit == Audit.HeroOfTheHill }
        val log = finding.toString()
        assertTrue(log.startsWith("[Warning] HeroOfTheHill at release"), log)
        assertTrue(log.contains("2 visible Acts claim Heroic"), log)
        assertTrue(log.contains("Heroic→Primary"), log)
        assertTrue(log.contains("Primary→Secondary"), log)
        assertTrue(log.contains("RULES-AND-OPTOUTS.md#act-emphasis"), log)
    }

    @Test
    fun `one visible heroic act owns the hill`() {
        val frame = AuditFrame(
            surface = "release",
            census = emptyCensus,
            elements = listOf(
                auditElement(ElementId("publish"), act = ActId("publish"), emphasis = ActEmphasis.Heroic),
                auditElement(
                    ElementId("share"), act = ActId("share"), emphasis = ActEmphasis.Primary, left = 24f,
                ),
            ),
        )

        assertTrue(Conscience.audit(frame).none { it.audit == Audit.HeroOfTheHill })
    }

    @Test
    fun `one heroic act offered from two elements is one hero not two`() {
        val publish = ActId("publish")
        val frame = frameOf(
            auditElement(ElementId("toolbar.publish"), act = publish, emphasis = ActEmphasis.Heroic),
            auditElement(ElementId("fab.publish"), act = publish, emphasis = ActEmphasis.Heroic, left = 24f),
        )
        assertTrue(Conscience.audit(frame).none { it.audit == Audit.HeroOfTheHill })
    }

    @Test
    fun `hero of the hill names the contested acts and where each is offered`() {
        val frame = frameOf(
            auditElement(ElementId("a.toolbar"), act = ActId("publish"), emphasis = ActEmphasis.Heroic),
            auditElement(
                ElementId("a.fab"), act = ActId("publish"), emphasis = ActEmphasis.Heroic, left = 24f,
            ),
            auditElement(
                ElementId("b.button"), act = ActId("share"), emphasis = ActEmphasis.Heroic, left = 48f,
            ),
        )
        val finding = Conscience.audit(frame).single { it.audit == Audit.HeroOfTheHill }
        assertTrue(finding.because.contains("2 visible Acts claim Heroic (publish, share)"), finding.because)
        assertEquals("publish from a.toolbar, a.fab; share from b.button", finding.witness)
    }

    @Test
    fun `an invisible heroic act claims nothing`() {
        val frame = frameOf(
            auditElement(ElementId("publish"), act = ActId("publish"), emphasis = ActEmphasis.Heroic),
            auditElement(
                ElementId("share"), act = ActId("share"), emphasis = ActEmphasis.Heroic,
                left = 24f, visible = false,
            ),
        )
        assertTrue(Conscience.audit(frame).none { it.audit == Audit.HeroOfTheHill })
    }

    @Test
    fun `act emphasis demotes one rung when hero claims compete`() {
        assertEquals(ActEmphasis.Heroic, ActEmphasis.Heroic.resolve(heroicClaims = 1))
        assertEquals(ActEmphasis.Primary, ActEmphasis.Heroic.resolve(heroicClaims = 2))
        assertEquals(ActEmphasis.Secondary, ActEmphasis.Primary.resolve(heroicClaims = 2))
        assertEquals(ActEmphasis.Tertiary, ActEmphasis.Secondary.resolve(heroicClaims = 2))
        assertEquals(ActEmphasis.Supporting, ActEmphasis.Tertiary.resolve(heroicClaims = 2))
        assertEquals(ActEmphasis.Supporting, ActEmphasis.Supporting.resolve(heroicClaims = 2))
    }

    @Test
    fun `a live gate resolver that did not compose is reported`() {
        val frame = AuditFrame(
            surface = "invoice",
            census = emptyCensus,
            elements = listOf(auditElement(send)),
            gateAddresses = setOf(ElementId("nowhere")),
        )
        assertEquals(1, Conscience.audit(frame).count { it.audit == Audit.DeadEnd })
    }

    @Test
    fun `an invisible resolver is a dead end even though its element exists`() {
        val resolver = ElementId("recipient.field")
        val frame = AuditFrame(
            surface = "invoice",
            census = emptyCensus,
            elements = listOf(
                auditElement(send),
                auditElement(resolver, visible = false, left = 24f),
            ),
            gateAddresses = setOf(resolver),
        )
        assertEquals(1, Conscience.audit(frame).count { it.audit == Audit.DeadEnd })
    }

    @Test
    fun `a resolver scrolled out of view is not a dead end`() {
        val resolver = ElementId("recipient.field")
        val frame = AuditFrame(
            surface = "invoice",
            census = emptyCensus,
            elements = listOf(
                auditElement(send),
                auditElement(resolver, visible = false, reachable = true, top = 480f),
            ),
            gateAddresses = setOf(resolver),
        )
        assertEquals(0, Conscience.audit(frame).count { it.audit == Audit.DeadEnd })
    }

    @Test
    fun `an invisible fragment is neither an idle worker nor consolidated`() {
        val frame = frameOf(
            auditElement(ElementId("ghost.a"), jobs = setOf(Job.Invite, Job.Interrupt), visible = false),
            auditElement(
                ElementId("ghost.b"), jobs = setOf(Job.Report, Job.Progress), left = 24f, visible = false,
            ),
        )
        assertTrue(Conscience.audit(frame).none { it.audit == Audit.IdleWorker })
    }

    @Test
    fun `ambient is not a loophole for an element that offers an act`() {
        val frame = frameOf(
            auditElement(
                ElementId("decor"), jobs = emptySet(), ambient = true,
                act = ActId("secretly.works"), emphasis = ActEmphasis.Heroic,
            ),
        )
        val finding = Conscience.audit(frame).single { it.audit == Audit.AmbientThatWorks }
        assertEquals(Severity.Error, finding.severity)
        assertEquals(Evidence.Proven, finding.evidence)
        assertTrue(finding.because.contains("offers secretly.works"), finding.because)
        assertTrue(finding.toString().contains("Witness: ambient=true act=secretly.works"), finding.toString())
        assertTrue(Conscience.blocks(listOf(finding)))
    }

    @Test
    fun `ambient is not a loophole for a derived invitation either`() {
        val frame = frameOf(auditElement(ElementId("decor"), jobs = setOf(Job.Invite, Job.Locate), ambient = true))
        assertEquals(1, Conscience.audit(frame).count { it.audit == Audit.AmbientThatWorks })
    }

    @Test
    fun `a genuinely ambient element produces nothing`() {
        val frame = frameOf(auditElement(ElementId("texture"), jobs = emptySet(), ambient = true))
        assertTrue(Conscience.audit(frame).isEmpty())
    }

    @Test
    fun `a frame refuses to list one address twice`() {
        val failure = assertFailsWith<IllegalArgumentException> {
            frameOf(auditElement(ElementId("dup")), auditElement(ElementId("dup"), left = 24f))
        }
        assertTrue(failure.message!!.contains("dup"), failure.message)
    }

    @Test
    fun `each fragment of a consolidation reports its own job count`() {
        val frame = frameOf(
            auditElement(ElementId("one"), jobs = setOf(Job.Invite)),
            auditElement(ElementId("three"), jobs = setOf(Job.Report, Job.Progress, Job.Confirm), left = 24f),
        )
        val because = Conscience.audit(frame).single { it.audit == Audit.IdleWorker }.because
        assertEquals("related under-employed elements one (1), three (3)", because)
    }

    @Test
    fun `an unreachable act is a proven error with its witness`() {
        val frame = frameOf(
            auditElement(send),
            census = Census(
                acts = 2, reachable = 1, elements = 1, inviting = 1, content = 0, ambient = 0,
                unreachable = listOf(ActId("orphan")),
            ),
        )
        val finding = Conscience.audit(frame).single { it.audit == Audit.UnreachableAct }
        assertEquals(Severity.Error, finding.severity)
        assertTrue(finding.witness!!.contains("census.unreachable contains orphan"), finding.witness)
        assertTrue(Conscience.blocks(listOf(finding)))
    }

    @Test
    fun `mute and contested addresses are warnings that do not block`() {
        val frame = frameOf(
            auditElement(send),
            census = Census(
                acts = 0, reachable = 0, elements = 1, inviting = 0, content = 0, ambient = 0,
                mute = listOf(send), contested = listOf(send),
            ),
        )
        val findings = Conscience.audit(frame)
        val mute = findings.single { it.audit == Audit.MuteInvitation }
        val contested = findings.single { it.audit == Audit.ContestedAddress }
        assertEquals(Severity.Warning, mute.severity)
        assertEquals(Severity.Warning, contested.severity)
        assertFalse(Conscience.blocks(listOf(mute, contested)))
    }

    @Test
    fun `a crowded surface is an inferred warning`() {
        val frame = frameOf(
            auditElement(send),
            census = Census(acts = 1, reachable = 1, elements = 10, inviting = 1, content = 0, ambient = 0),
        )
        val finding = Conscience.audit(frame).single { it.audit == Audit.CrowdedSurface }
        assertEquals(Severity.Warning, finding.severity)
        assertEquals(Evidence.Inferred, finding.evidence)
        assertTrue(finding.because.contains("9 chrome elements for 1 acts"), finding.because)
    }

    @Test
    fun `a surface exactly at the crowding line is not crowded`() {
        val frame = frameOf(
            auditElement(send),
            census = Census(acts = 1, reachable = 1, elements = 5, inviting = 1, content = 0, ambient = 0),
        )
        assertTrue(Conscience.audit(frame).none { it.audit == Audit.CrowdedSurface })
    }

    @Test
    fun `a census that counts an element twice is a proven error`() {
        val census = Census(acts = 1, reachable = 1, elements = 2, inviting = 2, content = 1, ambient = 0)
        assertEquals(1, census.overcounted)
        val finding = Conscience.audit(frameOf(auditElement(send), census = census))
            .single { it.audit == Audit.CensusMismatch }
        assertEquals(Severity.Error, finding.severity)
        assertEquals("elements=2 inviting=2 content=1 ambient=0", finding.witness)
    }

    @Test
    fun `an error must be proven and must carry its witness`() {
        fun finding(evidence: Evidence, witness: String?) = Finding(
            audit = Audit.DeadEnd, severity = Severity.Error, where = "s", because = "b", instead = "i",
            guide = Conscience.gateGuide, evidence = evidence, witness = witness,
        )
        assertFailsWith<IllegalArgumentException> { finding(Evidence.Inferred, "w") }
        assertFailsWith<IllegalArgumentException> { finding(Evidence.Proven, null) }
        assertFailsWith<IllegalArgumentException> { finding(Evidence.Proven, "  ") }
        val printed = finding(Evidence.Proven, "gate g lives at nowhere").toString()
        assertTrue(printed.contains("Witness: gate g lives at nowhere"), printed)
    }

    @Test
    fun `surface gates are derived from the acts that require them`() {
        val missing = Gate("recipient.chosen", livesAt = ElementId("nowhere")) { false }
        val act = Act.send("invoice.send", SubjectId("invoice.1"), send, requires = listOf(missing))
        val surface = Surface("invoice", elements = listOf(element(send)), acts = listOf(act))

        val finding = Conscience.audit(surface).single()
        assertEquals(Audit.DeadEnd, finding.audit)
        assertEquals(Severity.Error, finding.severity)
        assertTrue(finding.witness!!.contains("gate recipient.chosen lives at nowhere"), finding.witness)
    }

    @Test
    fun `a gate declared and required is reported once`() {
        val missing = Gate("recipient.chosen", livesAt = ElementId("nowhere")) { false }
        val act = Act.send("invoice.send", SubjectId("invoice.1"), send, requires = listOf(missing))
        val surface = Surface("invoice", elements = listOf(element(send)), gates = listOf(missing), acts = listOf(act))
        assertEquals(1, Conscience.audit(surface).size)
    }

    @Test
    fun `two different gates that share an id are both reported`() {
        val first = Gate("same", livesAt = ElementId("nowhere.a")) { false }
        val second = Gate("same", livesAt = ElementId("nowhere.b")) { false }
        val surface = Surface("s", elements = listOf(element(send)), gates = listOf(first, second))
        assertEquals(2, Conscience.audit(surface).size)
    }

    @Test
    fun `a place whose origin is not on the surface is an orphan`() {
        val surface = Surface(
            "invoice",
            elements = listOf(element(send)),
            places = listOf(Place.from("invoice.detail", origin = ElementId("vanished"))),
        )
        val finding = Conscience.audit(surface).single()
        assertEquals(Audit.OrphanedPlace, finding.audit)
        assertEquals(Severity.Error, finding.severity)
        assertTrue(finding.because.contains("vanished"), finding.because)
        assertTrue(finding.guide.docs.endsWith("#continuity-of-place"), finding.guide.docs)
    }

    @Test
    fun `a place entered by an act is checked without being declared twice`() {
        val enter = Act.enter("invoice.open", Place.from("invoice.detail", origin = ElementId("vanished")))
        val surface = Surface("invoice", elements = listOf(element(send)), acts = listOf(enter))
        assertEquals(Audit.OrphanedPlace, Conscience.audit(surface).single().audit)
    }

    @Test
    fun `a root place has no origin to be missing`() {
        val surface = Surface("s", elements = listOf(element(send)), places = listOf(Place.root("home")))
        assertTrue(Conscience.audit(surface).isEmpty())
    }

    @Test
    fun `idle worker lint uses the compact four line format`() {
        val frame = frameOf(auditElement(send, jobs = setOf(Job.Invite, Job.Report)))

        val log = Conscience.audit(frame).single { it.audit == Audit.IdleWorker }.toString()

        assertEquals(
            "[Warning] IdleWorker at s\n" +
                "Found: invoice.send is doing 2 jobs\n" +
                "Try: Reimagine it until it honestly does four jobs. Enrich interface objects.\n" +
                "Examples, ideas, and opt-out: " +
                "https://github.com/HereLiesAz/Conveyance/blob/main/docs/RULES-AND-OPTOUTS.md#employment",
            log,
        )
    }

    @Test
    fun `gate lint prints its witness and links to examples ideas and opt-out`() {
        val gate = Gate("recipient", livesAt = ElementId("nowhere")) { false }
        val log = Conscience.audit(
            Surface("s", elements = listOf(element(send)), gates = listOf(gate)),
        ).single().toString()

        assertTrue(log.contains("Found:"), log)
        assertTrue(log.contains("Witness: gate recipient lives at nowhere"), log)
        assertTrue(log.contains("Try:"), log)
        assertTrue(log.contains("Examples, ideas, and opt-out:"), log)
        assertTrue(log.contains("RULES-AND-OPTOUTS.md#gates"), log)
        assertFalse(log.contains("Rule:"), log)
        assertFalse(log.contains("Why:"), log)
    }

    @Test
    fun `warnings inform but do not block`() {
        val warningOnly = listOf(
            Finding(
                audit = Audit.DeadEnd,
                severity = Severity.Warning,
                where = "s",
                because = "because",
                instead = "instead",
                guide = Conscience.gateGuide,
            ),
        )
        assertFalse(Conscience.blocks(warningOnly))
    }

    @Test
    fun `a real dead end blocks`() {
        val gate = Gate("recipient", livesAt = ElementId("nowhere")) { false }
        val findings = Conscience.audit(Surface("s", elements = listOf(element(send)), gates = listOf(gate)))
        assertTrue(Conscience.blocks(findings), "A gate with no resolver is proven, so it is an Error: $findings")
    }

    @Test
    fun `a surface with only advisories does not block`() {
        val frame = frameOf(auditElement(send, jobs = setOf(Job.Invite, Job.Report)))
        val findings = Conscience.audit(frame)
        assertTrue(findings.isNotEmpty())
        assertFalse(Conscience.blocks(findings), findings.joinToString("\n\n"))
    }
}
