package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SurfaceTest {

    private fun working() = Employment.Working(
        Job.Invite,
        Job.Report,
        Job.Progress,
        Job.Interrupt,
    )

    private fun element(id: String, rank: Rank = Rank.Tertiary, chrome: List<ChromeText> = emptyList()) =
        DeclaredElement(ElementId(id), working(), rank = rank, chrome = chrome)

    private fun deadEndSurface(name: String, rank: Rank) = Surface(
        name,
        elements = listOf(element("send", rank)),
        gates = listOf(Gate("recipient", livesAt = ElementId("nowhere")) { false }),
    )

    /**
     * Rank describes composition; it is not a rule. A surface with two primaries, or none, or a
     * deliberately chaotic hierarchy, gets exactly the findings its structure earns.
     */
    @Test
    fun `rank never changes what the audit finds`() {
        fun findings(rank: Rank) = Conscience.audit(deadEndSurface("s", rank)).map { it.toString() }

        val tertiary = findings(Rank.Tertiary)
        assertEquals(1, tertiary.size)
        assertEquals(tertiary, findings(Rank.Primary))
        assertEquals(tertiary, findings(Rank.Secondary))
    }

    @Test
    fun `a product is audited surface by surface`() {
        val product = Product(
            "p",
            listOf(deadEndSurface("first", Rank.Primary), deadEndSurface("second", Rank.Primary)),
        )

        val findings = Conscience.audit(product)

        assertEquals(listOf("first/recipient", "second/recipient"), findings.map { it.where })
    }

    @Test
    fun `chrome is declared as typed text and a narrating label cannot be declared`() {
        val declared = element("a", chrome = listOf(Label("Invoices"), Content("Select all")))
        assertIs<Label>(declared.chrome[0])
        assertIs<Content>(declared.chrome[1])

        assertFailsWith<IllegalArgumentException> { Label("Tap here") }
    }

    @Test
    fun `act emphasis is semantic and defaults to supporting`() {
        val supporting = Act.reveal("details", ElementId("details"))
        val heroic = Act.reveal(
            "reveal.world",
            ElementId("world"),
            emphasis = ActEmphasis.Heroic,
        )

        assertEquals(ActEmphasis.Supporting, supporting.emphasis)
        assertEquals(ActEmphasis.Heroic, heroic.emphasis)
    }

    @Test
    fun `a surface declares nothing until told to`() {
        val surface = Surface("empty")
        assertTrue(
            surface.elements.isEmpty() && surface.gates.isEmpty() && surface.places.isEmpty() && surface.acts.isEmpty(),
        )
        assertTrue(Conscience.audit(surface).isEmpty())
    }
}
