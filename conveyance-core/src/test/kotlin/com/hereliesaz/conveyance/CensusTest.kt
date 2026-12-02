package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CensusTest {

    private fun census(
        acts: Int = 0,
        reachable: Int = 0,
        elements: Int = 0,
        inviting: Int = 0,
        content: Int = 0,
        ambient: Int = 0,
        unreachable: List<ActId> = emptyList(),
        mute: List<ElementId> = emptyList(),
        contested: List<ElementId> = emptyList(),
    ) = Census(acts, reachable, elements, inviting, content, ambient, unreachable, mute, contested)

    @Test
    fun `chrome is what is neither an invitation nor content nor ornament`() {
        assertEquals(3, census(elements = 10, inviting = 2, content = 4, ambient = 1).chrome)
    }

    @Test
    fun `content does not count against the surface`() {
        val gallery = census(acts = 1, elements = 51, inviting = 1, content = 50)

        assertEquals(0, gallery.chrome)
        assertEquals(0f, gallery.chromePerAct)
    }

    @Test
    fun `chrome per act divides by acts, and by nothing on a surface with none`() {
        assertEquals(2.5f, census(acts = 2, elements = 7, inviting = 2).chromePerAct)
        assertEquals(5f, census(acts = 0, elements = 5).chromePerAct)
    }

    @Test
    fun `an element counted as two things is reported instead of hidden by the clamp`() {
        val twice = census(elements = 2, inviting = 2, content = 1)

        assertEquals(0, twice.chrome, "Chrome is never negative.")
        assertEquals(1, twice.overcounted)
        assertEquals(0, census(elements = 3, inviting = 2, content = 1).overcounted)
    }

    @Test
    fun `ornament is counted per surface as a statistic`() {
        assertEquals(0.25f, census(elements = 8, ambient = 2).ambientShare)
        assertEquals(0f, census(elements = 0).ambientShare, "An empty surface is not made of ornament.")
        assertEquals(1f, census(elements = 3, ambient = 3).ambientShare)
    }

    @Test
    fun `each defect has a flag`() {
        val clean = census()
        assertFalse(clean.hasUnreachableActs || clean.hasMuteInvitations || clean.hasContestedAddresses)

        assertTrue(census(unreachable = listOf(ActId("a"))).hasUnreachableActs)
        assertTrue(census(mute = listOf(ElementId("m"))).hasMuteInvitations)
        assertTrue(census(contested = listOf(ElementId("c"))).hasContestedAddresses)
    }

    @Test
    fun `crowded is a line the surface owes an explanation for crossing`() {
        assertEquals(4f, Census.CROWDED)
        assertTrue(census(acts = 1, elements = 6).chromePerAct > Census.CROWDED)
        assertFalse(census(acts = 1, elements = 4).chromePerAct > Census.CROWDED)
    }

    @Test
    fun `the printed form names the contested count only when there is one`() {
        assertEquals(
            "Census(acts=2 reachable=1 elements=7 content=1 chrome=3 chromePerAct=1.5)",
            census(acts = 2, reachable = 1, elements = 7, inviting = 2, content = 1, ambient = 1).toString(),
        )
        assertTrue(
            census(contested = listOf(ElementId("c"), ElementId("d"))).toString().endsWith(" contested=2)"),
        )
    }
}
