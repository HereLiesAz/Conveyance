package com.hereliesaz.conveyance.score

import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun quicloc(permission: Boolean = true) = score("quicloc") {
    root("Here") {
        holds("friend", "loan")
        create("Add friend", "friend")
        create("Lend", "loan") {
            needs("fix")
            undoneBy("Revoke")
            emphasis(ActEmphasis.Heroic)
            crossesNetwork()
            lasting()
        }
        destroy("Revoke", "loan") {
            undoneBy("Lend")
            then("Lend")
        }
        if (permission) reveal("Location") { opens("fix") }
        destroy("Remove friend", "friend") { undoneBy("Add friend") }
    }
}

private fun Screen.ids() = present.map { it.id }

class ScoreTest {

    @Test
    fun `a complete score has no holes`() {
        assertEquals(emptyList(), quicloc().check())
    }

    @Test
    fun `a gate nothing opens is a hole`() {
        assertTrue(quicloc(permission = false).check().any { it.at == "fix" })
    }

    @Test
    fun `destruction needs a way back or an honest declaration that there is none`() {
        fun wipe(honest: Boolean) = score("s") {
            root("Here") {
                holds("note")
                destroy("Wipe", "note") { if (honest) irreversible() }
            }
        }
        assertTrue(wipe(honest = false).check().any { it.at == "Wipe" })
        assertEquals(emptyList(), wipe(honest = true).check())
    }

    @Test
    fun `a name that instructs, a lost place and an undecided lead are holes`() {
        val bad = score("s") {
            root("Here") {
                reveal("Tap here")
                reveal("Other")
            }
            place("Nowhere") { reveal("Lost") }
        }
        val at = bad.check().map { it.at }
        assertTrue("Tap here" in at)
        assertTrue("Nowhere" in at)
        assertTrue("Here" in at)
    }

    @Test
    fun `only what is needed is on screen and the rest is one gesture away`() {
        val screen = quicloc().screen(Moment("Here"))

        assertEquals(listOf("Lend", "loan"), screen.ids())
        assertEquals(listOf("Add friend", "Revoke", "Location", "Remove friend", "friend"), screen.held)
        assertEquals(listOf("Add friend", "Remove friend", "friend"), screen.recall("friend"))
    }

    @Test
    fun `a shut gate brings out the act that opens it, and only then`() {
        val screen = quicloc().screen(Moment("Here", shut = setOf("fix")))

        assertEquals("fix", screen.present.first { it.id == "Lend" }.act?.blockedBy)
        assertEquals(Why.Opens, screen.present.first { it.id == "Location" }.why)
        assertFalse(quicloc().screen(Moment("Here")).shows("Location"))
    }

    @Test
    fun `an empty collection asks to be filled and nothing offers to destroy what is not there`() {
        val screen = quicloc().screen(Moment("Here", counts = mapOf("friend" to 0, "loan" to 0)))

        assertEquals(listOf("Add friend"), screen.ids())
    }

    @Test
    fun `what is in effect or still recoverable keeps its way back in view`() {
        val lent = quicloc().screen(Moment("Here", last = "Lend", ongoing = setOf("Lend")))
        assertEquals(Why.Ongoing, lent.present.first { it.id == "Revoke" }.why)

        val removed = quicloc().screen(Moment("Here", recoverable = setOf("Remove friend")))
        assertEquals(Why.TakeBack, removed.present.first { it.id == "Add friend" }.why)
    }

    @Test
    fun `running and refused work is the screen`() {
        val running = quicloc().screen(Moment("Here", running = setOf("Lend")))
        assertEquals(listOf("Lend", "loan"), running.ids())

        val refused = quicloc().screen(Moment("Here", refused = mapOf("Add friend" to Refusal.Unreachable)))
        assertEquals("Add friend", refused.ids().first())
        assertFalse(refused.shows("Lend"))
    }

    @Test
    fun `habit changes what is there and never how loudly`() {
        val habits = Habits()
        val score = quicloc()
        repeat(2) { habits.record("Here", null, "Add friend") }
        assertNull(habits.usual("Here", null))
        habits.record("Here", null, "Add friend")

        val screen = score.screen(Moment("Here"), habits)

        assertEquals("Add friend", screen.ids().first())
        assertFalse(screen.shows("Lend"))
        assertEquals(ActEmphasis.Supporting, score.act("Add friend")?.emphasis)
    }

    @Test
    fun `nothing leaves from under a hand and what stays keeps its place`() {
        val score = quicloc()
        val before = score.screen(Moment("Here"))
        val habits = Habits().also { h -> repeat(3) { h.record("Here", null, "Add friend") } }

        val after = score.screen(Moment("Here", inHand = "Lend"), habits, before)

        assertEquals(listOf("Lend", "loan"), after.ids().take(2))
        assertTrue(after.shows("Add friend"))
    }

    @Test
    fun `a present act says what a person needs before touching it`() {
        val offline = quicloc().screen(Moment("Here", offline = true))

        assertEquals(true, offline.present.first { it.id == "Lend" }.act?.hangs)
        assertTrue("waits for a connection" in offline.narrate())
    }

    @Test
    fun `a fixed place is shown whole`() {
        val fixed = score("s") {
            root("Here") {
                fixed()
                reveal("One")
                reveal("Two")
            }
        }
        assertEquals(emptyList(), fixed.check())
        assertEquals(listOf("One", "Two"), fixed.screen(Moment("Here")).ids())
    }

    @Test
    fun `every derived situation composes and none leaves the screen empty`() {
        val score = quicloc()

        score.situations().forEach { situation ->
            assertTrue(score.screen(situation.moment).present.isNotEmpty(), situation.title)
        }
        assertTrue("Here: fix shut" in score.forecast())
    }
}
