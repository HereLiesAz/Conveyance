package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ReversalTest {

    private val list = ElementId("documents")
    private val doc = SubjectId("doc.7")

    private fun reversibleDestroy(scope: Scope): Act {
        val restore = Act.create("restore", doc, into = list)
        return Act.destroy("delete", doc, target = list, inverse = restore, scope = scope)
    }

    /**
     * Every destruction is Heavy whatever its scope, so a window keyed on weight could only ever
     * return one value for them. The scope is what has to differ.
     */
    @Test
    fun `every reversible destruction is heavy, yet each scope gets its own window`() {
        val windows = Scope.entries.map { scope ->
            val act = reversibleDestroy(scope)
            assertEquals(Weight.Heavy, act.weight, "$scope")
            Reversal.windowMillis(act)
        }
        assertEquals(windows.distinct(), windows, "Four scopes must not collapse onto fewer windows.")
        assertEquals(windows.sorted(), windows, "A larger scope must be recoverable for longer.")
    }

    @Test
    fun `a detail is recoverable briefly and everything for a minute`() {
        assertEquals(4_000L, Reversal.windowMillis(reversibleDestroy(Scope.Detail)))
        assertEquals(60_000L, Reversal.windowMillis(reversibleDestroy(Scope.Everything)))
    }

    /**
     * The window is doing the work a confirmation dialog would otherwise do, so a destruction that
     * matters has to get meaningfully longer than one that does not.
     */
    @Test
    fun `destroying a whole collection is recoverable for far longer than a detail`() {
        val detail = Reversal.windowMillis(reversibleDestroy(Scope.Detail))
        val collection = Reversal.windowMillis(reversibleDestroy(Scope.Collection))
        assertTrue(collection >= 5 * detail, "$collection ms against $detail ms")
    }

    @Test
    fun `a destruction with no inverse has nothing to recover and so no window`() {
        val gone = Act.destroyIrreversibly("purge", doc, target = list, scope = Scope.Everything)
        assertEquals(0L, Reversal.windowMillis(gone))
    }

    @Test
    fun `windows are tunable but must still grow with scope`() {
        val tuned = Reversal.Windows(detail = 1_000, item = 2_000, collection = 3_000, everything = 4_000)
        assertEquals(3_000L, Reversal.windowMillis(reversibleDestroy(Scope.Collection), tuned))
        assertEquals(2_000L, Reversal.windowMillis(Scope.Item, tuned))

        assertFailsWith<IllegalArgumentException> { Reversal.Windows(5_000, 5_000, 6_000, 7_000) }
        assertFailsWith<IllegalArgumentException> { Reversal.Windows(5_000, 4_000, 6_000, 7_000) }
        assertFailsWith<IllegalArgumentException> { Reversal.Windows(0, 1_000, 2_000, 3_000) }
    }

    @Test
    fun `nothing but a destruction can leave a residue`() {
        val send = Act.send("send", doc, to = ElementId("outbox"))
        assertFailsWith<IllegalArgumentException> { Reversal.windowMillis(send) }
    }

    @Suppress("DEPRECATION")
    @Test
    fun `the weight overload still returns the figures it always did`() {
        assertEquals(4_000L, Reversal.windowMillis(Weight.Light))
        assertEquals(10_000L, Reversal.windowMillis(Weight.Medium))
        assertEquals(30_000L, Reversal.windowMillis(Weight.Heavy))
    }
}
