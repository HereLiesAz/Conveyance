package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Practice
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.Reversal
import com.hereliesaz.conveyance.Scope
import com.hereliesaz.conveyance.SubjectId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The residue's whole life: left by the destruction itself, sized by what was destroyed, closed by
 * the host's clock, and recoverable by a tap that means exactly one thing.
 */
@OptIn(ExperimentalTestApi::class)
class GhostLifecycleTest {

    private val list = ElementId("documents")
    private fun doc(n: Int) = SubjectId("doc.$n")

    private fun deletion(n: Int, scope: Scope = Scope.Item): Act = Act.destroy(
        "doc.delete.$n",
        doc(n),
        target = list,
        inverse = Act.create("doc.restore.$n", doc(n), into = list),
        scope = scope,
    )

    @Test
    fun `a residue carries the window its act was given`() {
        val ghosts = Ghosts()
        val act = deletion(2, Scope.Collection)

        val residue = assertNotNull(ghosts.leave(act, at = list))

        assertEquals(Reversal.windowMillis(act), residue.windowMillis)
        assertEquals(Reversal.Windows.Default.collection, residue.windowMillis)
    }

    @Test
    fun `leaving a residue for an irreversible destruction leaves none`() {
        val ghosts = Ghosts()
        val purge = Act.destroyIrreversibly("doc.purge", doc(2), target = list)

        assertNull(ghosts.leave(purge, at = list))
        assertFalse(ghosts.holds(doc(2)))
    }

    @Test
    fun `only a destruction may leave a residue`() {
        val ghosts = Ghosts()
        val send = Act.send("doc.send", doc(2), list)

        assertFailsWith<IllegalArgumentException> { ghosts.leave(send, at = list) }
        assertFalse(ghosts.holds(doc(2)))
    }

    @Test
    fun `a stale timer cannot close a fresh window`() {
        val ghosts = Ghosts()
        val first = assertNotNull(ghosts.leave(deletion(2), at = list))
        val second = assertNotNull(ghosts.leave(deletion(2), at = list))

        ghosts.expire(first)
        assertTrue(ghosts.holds(doc(2)), "The first window's timer closed the second window.")

        ghosts.expire(second)
        assertFalse(ghosts.holds(doc(2)))
    }

    @Test
    fun `the host's clock closes a residue after its window and not before`() = runComposeUiTest {
        val ghosts = Ghosts()
        val act = deletion(2)
        val window = Reversal.windowMillis(act)
        setContent { ResidueExpiry(ghosts) }
        waitForIdle()

        runOnUiThread { ghosts.leave(act, at = list) }
        waitForIdle()
        assertTrue(ghosts.holds(doc(2)))

        mainClock.advanceTimeBy(window - 1_000)
        waitForIdle()
        assertTrue(ghosts.holds(doc(2)), "The window closed early.")

        mainClock.advanceTimeBy(2_000)
        waitForIdle()
        assertFalse(ghosts.holds(doc(2)), "A residue nothing closes is a promise that never ends.")
    }

    @Test
    fun `a residue for a larger scope outlives one for a smaller scope`() = runComposeUiTest {
        val ghosts = Ghosts()
        val small = deletion(2, Scope.Item)
        val large = deletion(3, Scope.Collection)
        setContent { ResidueExpiry(ghosts) }
        waitForIdle()

        runOnUiThread {
            ghosts.leave(small, at = list)
            ghosts.leave(large, at = list)
        }
        waitForIdle()

        mainClock.advanceTimeBy(Reversal.windowMillis(small) + 1_000)
        waitForIdle()

        assertFalse(ghosts.holds(doc(2)), "The item's window had passed.")
        assertTrue(ghosts.holds(doc(3)), "The collection's window had not.")
    }

    @Test
    fun `destroying the same subject again opens a full new window`() = runComposeUiTest {
        val ghosts = Ghosts()
        val act = deletion(2)
        val window = Reversal.windowMillis(act)
        setContent { ResidueExpiry(ghosts) }
        waitForIdle()

        runOnUiThread { ghosts.leave(act, at = list) }
        waitForIdle()
        mainClock.advanceTimeBy(window / 2 + 1_000)
        waitForIdle()

        runOnUiThread { ghosts.leave(act, at = list) }
        waitForIdle()
        mainClock.advanceTimeBy(window / 2 + 1_000)
        waitForIdle()
        assertTrue(
            ghosts.holds(doc(2)),
            "More than a window has passed since the first destruction, but not since the second.",
        )

        mainClock.advanceTimeBy(window)
        waitForIdle()
        assertFalse(ghosts.holds(doc(2)))
    }

    @Test
    fun `a host closes the residues its offers leave`() = runComposeUiTest {
        val delete = deletion(2)
        var scope: ActScope? = null
        var ghosts: Ghosts? = null

        setContent {
            ConveyanceHost {
                ghosts = LocalGhosts.current
                Offer(delete) { scope = this; Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()
        assertTrue(requireNotNull(ghosts).holds(doc(2)), "Precondition: the destruction left a residue.")

        mainClock.advanceTimeBy(Reversal.windowMillis(delete) + 1_000)
        waitForIdle()
        assertFalse(requireNotNull(ghosts).holds(doc(2)), "The host never closed the window.")
    }

    /** The reason the Offer leaves the residue: an act that removes its subject needs no other wiring. */
    @Test
    fun `a destruction performed through an offer is drawn as a residue in its slot`() = runComposeUiTest {
        val registry = ElementRegistry()
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc(1), doc(2), doc(3)))
        val restore = Act.create("doc.restore.2", doc(2), into = list)
        val delete = Act.destroy("doc.delete.2", doc(2), target = list, inverse = restore) {
            items.value = items.value - doc(2)
            Outcome.Done
        }
        val create = Act.create("doc.new", doc(9), into = list)
        var scope: ActScope? = null

        setContent {
            CompositionLocalProvider(
                LocalElements provides registry,
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Column {
                    Offer(delete) { scope = this; Box(Modifier.size(20.dp)) }
                    Collection(
                        items = items.value,
                        creator = create,
                        key = { it },
                        modifier = Modifier.size(400.dp),
                        creatorContent = { Box(Modifier.size(48.dp)) },
                        item = { Box(Modifier.width(200.dp).height(40.dp)) },
                    )
                }
            }
        }
        waitForIdle()
        assertFalse(registry.resolves(ghostElement(doc(2))))

        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()

        assertTrue(
            registry.resolves(ghostElement(doc(2))),
            "The subject left the list and nothing drew what it left behind.",
        )
    }

    @Test
    fun `tapping a residue recovers the subject and does not reach the item underneath`() = runComposeUiTest {
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc(1), doc(2)))
        val restore = Act.create("doc.restore.2", doc(2), into = list) {
            items.value = items.value + doc(2)
            Outcome.Done
        }
        val delete = Act.destroy("doc.delete.2", doc(2), target = list, inverse = restore)
        val create = Act.create("doc.new", doc(9), into = list)
        var underneath = 0

        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Collection(
                    items = items.value,
                    creator = create,
                    key = { it },
                    modifier = Modifier.size(400.dp),
                    creatorContent = { Box(Modifier.size(48.dp)) },
                    item = { Box(Modifier.width(200.dp).height(40.dp).clickable { underneath++ }) },
                )
            }
        }
        waitForIdle()
        runOnUiThread { ghosts.leave(delete, at = list) }
        items.value = listOf(doc(1))
        waitForIdle()
        assertTrue(ghosts.holds(doc(2)), "Precondition: the residue is there to be tapped.")

        onNode(hasContentDescription(doc(2).value)).performClick()
        waitForIdle()

        assertEquals(0, underneath, "The tap fell through the residue to the application's own item.")
        assertFalse(ghosts.holds(doc(2)), "A recovery that settled must release its residue.")
        assertTrue(items.value.contains(doc(2)), "The restoring act must have run.")
    }

    @Test
    fun `a refused recovery leaves the residue to try again`() = runComposeUiTest {
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc(1)))
        val restore = Act.create("doc.restore.2", doc(2), into = list) { Outcome.Failed(Refusal.Unreachable) }
        val delete = Act.destroy("doc.delete.2", doc(2), target = list, inverse = restore)
        val create = Act.create("doc.new", doc(9), into = list)

        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Collection(
                    items = items.value,
                    creator = create,
                    key = { it },
                    modifier = Modifier.size(400.dp),
                    creatorContent = { Box(Modifier.size(48.dp)) },
                    item = { Box(Modifier.width(200.dp).height(40.dp)) },
                )
            }
        }
        waitForIdle()
        // The subject was Present once, so the collection has its slot to hold open.
        items.value = listOf(doc(1), doc(2))
        waitForIdle()
        runOnUiThread { ghosts.leave(delete, at = list) }
        items.value = listOf(doc(1))
        waitForIdle()

        onNode(hasContentDescription(doc(2).value)).performClick()
        waitForIdle()

        assertTrue(ghosts.holds(doc(2)), "A refused recovery must not spend the residue.")
        val said = onNode(hasContentDescription(doc(2).value))
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertTrue(said.startsWith("Failed"), "The refusal must be spoken on the residue, not swallowed ($said).")
    }

    @Test
    fun `a residue says what it is to assistive technology`() = runComposeUiTest {
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc(1), doc(2)))
        val delete = deletion(2)
        val create = Act.create("doc.new", doc(9), into = list)

        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Collection(
                    items = items.value,
                    creator = create,
                    key = { it },
                    modifier = Modifier.size(400.dp),
                    creatorContent = { Box(Modifier.size(48.dp)) },
                    item = { Box(Modifier.width(200.dp).height(40.dp)) },
                )
            }
        }
        waitForIdle()
        runOnUiThread { ghosts.leave(delete, at = list) }
        items.value = listOf(doc(1))
        waitForIdle()

        val config = onNode(hasContentDescription(doc(2).value)).fetchSemanticsNode().config
        assertEquals(ConveySpeech.RECOVERABLE, config[SemanticsProperties.StateDescription])
        assertTrue(SemanticsProperties.LiveRegion in config, "Its appearance must be announced.")
    }

    /**
     * A row's own state belongs to its subject. Composed by position, removing the first row hands
     * its remembered state to the row that slides up into its place.
     */
    @Test
    fun `removing a row does not hand its state to the next one`() = runComposeUiTest {
        val items = mutableStateOf(listOf(doc(1), doc(2), doc(3)))
        val create = Act.create("doc.new", doc(9), into = list)
        val firstSeen = mutableMapOf<SubjectId, SubjectId>()

        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalGhosts provides Ghosts(),
            ) {
                Collection(
                    items = items.value,
                    creator = create,
                    key = { it },
                    modifier = Modifier.size(400.dp),
                    creatorContent = { Box(Modifier.size(48.dp)) },
                    item = { subject ->
                        val born = remember { subject }
                        SideEffect { firstSeen[subject] = born }
                        Box(Modifier.width(200.dp).height(40.dp))
                    },
                )
            }
        }
        waitForIdle()

        items.value = listOf(doc(2), doc(3))
        waitForIdle()

        assertEquals(doc(2), firstSeen[doc(2)], "doc.2 is showing the state doc.1 left behind.")
        assertEquals(doc(3), firstSeen[doc(3)], "doc.3 is showing the state of another row.")
    }

    @Test
    fun `under reduced motion the creation control is home in the first frames`() = runComposeUiTest {
        val registry = ElementRegistry()
        val items = mutableStateOf(emptyList<SubjectId>())
        val create = Act.create("doc.new", doc(1), into = list)

        setContent {
            CompositionLocalProvider(
                LocalElements provides registry,
                LocalPractice provides Practice(),
                LocalGhosts provides Ghosts(),
                LocalReducedMotion provides true,
            ) {
                Collection(
                    items = items.value,
                    creator = create,
                    key = { it },
                    modifier = Modifier.size(400.dp),
                    creatorContent = { Box(Modifier.size(64.dp)) },
                    item = { Box(Modifier.width(200.dp).height(40.dp)) },
                )
            }
        }
        mainClock.autoAdvance = false
        waitForIdle()

        items.value = listOf(doc(1))
        mainClock.advanceTimeBy(64)
        waitForIdle()
        val early = assertNotNull(registry.bounds(create.elementId))
        mainClock.advanceTimeBy(4_000)
        waitForIdle()
        val settled = assertNotNull(registry.bounds(create.elementId))

        assertEquals(settled.left, early.left, 1f, "The control was still travelling after 64 ms.")
        assertEquals(settled.top, early.top, 1f)
        assertEquals(settled.width, early.width, 1f, "The control was still shrinking after 64 ms.")
    }
}
