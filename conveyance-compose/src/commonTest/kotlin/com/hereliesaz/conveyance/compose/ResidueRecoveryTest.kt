package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Practice
import com.hereliesaz.conveyance.Reversal
import com.hereliesaz.conveyance.SubjectId
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A recovery is an act like any other: blocked, it escorts; running, it is not cut off by the
 * window it was started inside.
 */
@OptIn(ExperimentalTestApi::class)
class ResidueRecoveryTest {

    private val list = ElementId("documents")
    private val folder = ElementId("folder.picker")
    private val doc = SubjectId("doc.2")
    private val create = Act.create("doc.new", SubjectId("doc.9"), into = list)

    @Test
    fun `a blocked recovery escorts to its gate instead of being dropped`() = runComposeUiTest {
        val registry = ElementRegistry()
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc))
        val restore = Act.create(
            "doc.restore",
            doc,
            into = list,
            requires = listOf(Gate("folder.chosen", livesAt = folder) { false }),
        )
        val delete = Act.destroy("doc.delete", doc, target = list, inverse = restore)

        setContent {
            CompositionLocalProvider(
                LocalElements provides registry,
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Column {
                    Box(Modifier.size(40.dp).element(folder))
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
        runOnUiThread { ghosts.leave(delete, at = list) }
        items.value = emptyList()
        waitForIdle()

        onNode(hasContentDescription(doc.value)).performClick()
        waitForIdle()

        assertEquals(folder, registry.articulating, "A blocked restore must carry the person to its gate.")
        assertTrue(ghosts.holds(doc), "A blocked restore must not spend the residue.")
    }

    @Test
    fun `a blocked recovery waits for a gesture in progress before it escorts`() = runComposeUiTest {
        val registry = ElementRegistry()
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc))
        val dragging = mutableStateOf(true)
        val suppression = Suppression()
        val restore = Act.create(
            "doc.restore",
            doc,
            into = list,
            requires = listOf(Gate("folder.chosen", livesAt = folder) { false }),
        )
        val delete = Act.destroy("doc.delete", doc, target = list, inverse = restore)

        setContent {
            CompositionLocalProvider(
                LocalElements provides registry,
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
                LocalSuppression provides suppression,
            ) {
                Column {
                    Box(Modifier.size(40.dp).element(folder))
                    Box(Modifier.size(40.dp).suppressEscort(settleMs = 200L) { dragging.value })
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
        runOnUiThread { ghosts.leave(delete, at = list) }
        items.value = emptyList()
        waitForIdle()

        onNode(hasContentDescription(doc.value)).performClick()
        mainClock.advanceTimeBy(100)
        waitForIdle()
        assertTrue(registry.articulating != folder, "An escort must not move the screen under a gesture in progress.")

        dragging.value = false
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        assertEquals(folder, registry.articulating, "Once the gesture settles, the escort goes ahead.")
    }

    @Test
    fun `a blocked recovery skips a prerequisite that is itself blocked`() = runComposeUiTest {
        val registry = ElementRegistry()
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc))
        val account = ElementId("account")
        val signedIn = mutableStateOf(false)
        val signIn = Act.alter("account.signIn", SubjectId("account"), "session", account) {
            signedIn.value = true
            Outcome.Done
        }
        val choose = Act.alter(
            id = "folder.choose",
            subject = SubjectId("folder"),
            property = "folder",
            target = folder,
            requires = listOf(Gate("signed in", livesAt = account) { signedIn.value }),
        )
        val restore = Act.create(
            "doc.restore",
            doc,
            into = list,
            requires = listOf(Gate("folder.chosen", livesAt = folder) { false }),
        )
        val delete = Act.destroy("doc.delete", doc, target = list, inverse = restore)

        setContent {
            CompositionLocalProvider(
                LocalElements provides registry,
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Column {
                    Offer(choose, element = folder) { Box(Modifier.size(40.dp)) }
                    Offer(signIn, element = account) { Box(Modifier.size(40.dp)) }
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
        runOnUiThread { ghosts.leave(delete, at = list) }
        items.value = emptyList()
        waitForIdle()

        onNode(hasContentDescription(doc.value)).performClick()
        waitForIdle()

        assertEquals(
            account,
            registry.articulating,
            "A restore whose prerequisite is itself blocked must carry the person to the one that can be done.",
        )
        assertTrue(ghosts.holds(doc))
    }

    @Test
    fun `the window does not close under a restore in progress`() = runComposeUiTest {
        val registry = ElementRegistry()
        val ghosts = Ghosts()
        val items = mutableStateOf(listOf(doc))
        val finish = CompletableDeferred<Unit>()
        val restore = Act.create("doc.restore", doc, into = list) {
            finish.await()
            items.value = items.value + doc
            Outcome.Done
        }
        val delete = Act.destroy("doc.delete", doc, target = list, inverse = restore)
        val window = Reversal.windowMillis(delete)

        setContent {
            CompositionLocalProvider(
                LocalElements provides registry,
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
                ResidueExpiry(ghosts)
            }
        }
        waitForIdle()
        runOnUiThread { ghosts.leave(delete, at = list) }
        items.value = emptyList()
        waitForIdle()

        onNode(hasContentDescription(doc.value)).performClick()
        waitForIdle()
        assertTrue(ghosts.isRestoring(doc), "Precondition: the restore is under way.")

        mainClock.advanceTimeBy(window + 1_000)
        waitForIdle()
        assertTrue(ghosts.holds(doc), "The window closed while the restore the person started was still running.")

        finish.complete(Unit)
        waitForIdle()
        assertFalse(ghosts.isRestoring(doc))
        assertFalse(ghosts.holds(doc), "A recovery that settled must release its residue.")
        assertTrue(items.value.contains(doc), "The restoring act must have finished.")
    }

    @Test
    fun `a window held for a refused restore closes once the restore ends`() = runComposeUiTest {
        val ghosts = Ghosts()
        val delete = Act.destroy(
            "doc.delete",
            doc,
            target = list,
            inverse = Act.create("doc.restore", doc, into = list),
        )
        setContent { ResidueExpiry(ghosts) }
        waitForIdle()
        runOnUiThread {
            ghosts.leave(delete, at = list)
            ghosts.restoring(doc, running = true)
        }
        waitForIdle()

        mainClock.advanceTimeBy(Reversal.windowMillis(delete) + 1_000)
        waitForIdle()
        assertTrue(ghosts.holds(doc))

        runOnUiThread { ghosts.restoring(doc, running = false) }
        waitForIdle()
        assertFalse(ghosts.holds(doc), "Once the restore is over, a window that has run out closes.")
    }
}
