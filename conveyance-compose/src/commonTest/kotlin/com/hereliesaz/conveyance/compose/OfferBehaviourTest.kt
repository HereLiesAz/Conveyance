package com.hereliesaz.conveyance.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActState
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Practice
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.Reversal
import com.hereliesaz.conveyance.Scope
import com.hereliesaz.conveyance.SubjectId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * What an [Offer] does around the act it carries, beyond the happy path [OfferTest] covers: one run
 * at a time, results that outlive a recomposition but not the world they were reached in, and the
 * residue a destruction leaves for itself.
 */
@OptIn(ExperimentalTestApi::class)
class OfferBehaviourTest {

    private val invoice = SubjectId("invoice.41")
    private val doc = SubjectId("doc.2")
    private val avatar = ElementId("recipient.avatar")
    private val field = ElementId("recipient.field")
    private val list = ElementId("documents")

    @Test
    fun `a second engage while the first is running does not perform the act again`() = runComposeUiTest {
        val practice = Practice()
        val release = CompletableDeferred<Unit>()
        var performed = 0
        val send = Act.send("invoice.send", invoice, avatar) {
            performed++
            release.await()
            Outcome.Done
        }
        var scope: ActScope? = null

        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry(), LocalPractice provides practice) {
                Offer(send) { scope = this; Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()

        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()
        assertIs<ActState.Yielding>(requireNotNull(scope).state, "Precondition: the first run is in flight.")

        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()
        assertEquals(1, performed, "A second tap on a running act started the work a second time.")

        release.complete(Unit)
        waitForIdle()
        assertEquals(ActState.Settled, requireNotNull(scope).state)
        assertEquals(1, practice.count(send.id), "One performance is one repetition, however often it was tapped.")

        // Finished is not busy: the same control can be engaged again.
        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()
        assertEquals(2, performed, "A finished act must be engageable again.")
        assertEquals(2, practice.count(send.id))
    }

    @Test
    fun `a settled result is held while the world is unchanged and dropped when it changes`() = runComposeUiTest {
        val open = mutableStateOf(true)
        val gate = Gate("recipient.chosen", livesAt = field) { open.value }
        val send = Act.send("invoice.send", invoice, avatar, requires = listOf(gate))
        var scope: ActScope? = null

        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry(), LocalPractice provides Practice()) {
                Offer(send) { scope = this; Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()
        assertEquals(ActState.Settled, requireNotNull(scope).state)

        // Well past several polls: nothing about the world has changed, so the answer still stands.
        mainClock.advanceTimeBy(REACTIVITY_POLL_MS * 6)
        waitForIdle()
        assertEquals(
            ActState.Settled,
            requireNotNull(scope).state,
            "A result is the answer to what the person did, not a reading the next poll may erase.",
        )

        open.value = false
        waitForIdle()
        assertIs<ActState.Blocked>(
            requireNotNull(scope).state,
            "The gate closed, so the world the result was reached in is gone and the element rests again.",
        )
    }

    @Test
    fun `a refusal is held until the world changes`() = runComposeUiTest {
        val open = mutableStateOf(true)
        val gate = Gate("recipient.chosen", livesAt = field) { open.value }
        val send = Act.send("invoice.send", invoice, avatar, requires = listOf(gate)) {
            Outcome.Failed(Refusal.Unreachable)
        }
        var scope: ActScope? = null

        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry(), LocalPractice provides Practice()) {
                Offer(send) { scope = this; Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()
        assertIs<ActState.Refused>(requireNotNull(scope).state)

        mainClock.advanceTimeBy(REACTIVITY_POLL_MS * 6)
        waitForIdle()
        assertIs<ActState.Refused>(requireNotNull(scope).state, "The reason must not vanish while it still applies.")

        open.value = false
        waitForIdle()
        assertIs<ActState.Blocked>(requireNotNull(scope).state)
    }

    @Test
    fun `a settled destruction leaves its own residue, sized by what it destroyed`() = runComposeUiTest {
        val ghosts = Ghosts()
        val restore = Act.create("doc.restore", doc, into = list)
        val delete = Act.destroy("doc.delete", doc, target = list, inverse = restore)
        var scope: ActScope? = null

        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Offer(delete) { scope = this; Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        assertFalse(ghosts.holds(doc), "Precondition: nothing destroyed yet.")

        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()

        val residue = assertNotNull(ghosts[doc], "The Offer must leave the residue itself; nobody else will.")
        assertEquals(restore, residue.inverse)
        assertEquals(list, residue.at)
        assertEquals(Reversal.windowMillis(delete), residue.windowMillis)
    }

    @Test
    fun `a larger scope is recoverable for longer`() = runComposeUiTest {
        val ghosts = Ghosts()
        val other = SubjectId("doc.3")
        val item = Act.destroy(
            "doc.delete", doc, target = list,
            inverse = Act.create("doc.restore", doc, into = list),
        )
        val everything = Act.destroy(
            "doc.wipe", other, target = list,
            inverse = Act.create("doc.unwipe", other, into = list),
            scope = Scope.Everything,
        )
        var itemScope: ActScope? = null
        var wipeScope: ActScope? = null

        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Column {
                    Offer(item) { itemScope = this; Box(Modifier.size(40.dp)) }
                    Offer(everything) { wipeScope = this; Box(Modifier.size(40.dp)) }
                }
            }
        }
        waitForIdle()
        runOnUiThread { requireNotNull(itemScope).engage(); requireNotNull(wipeScope).engage() }
        waitForIdle()

        val short = assertNotNull(ghosts[doc]).windowMillis
        val long = assertNotNull(ghosts[other]).windowMillis
        assertTrue(long > short, "Wiping everything must stay recoverable longer than one item ($long vs $short).")
    }

    @Test
    fun `an irreversible destruction leaves nothing to recover`() = runComposeUiTest {
        val ghosts = Ghosts()
        val purge = Act.destroyIrreversibly("doc.purge", doc, target = list)
        var scope: ActScope? = null

        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalGhosts provides ghosts,
            ) {
                Offer(purge) { scope = this; Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()

        assertEquals(ActState.Settled, requireNotNull(scope).state)
        assertFalse(ghosts.holds(doc), "A residue here would offer an undo that cannot be performed.")
    }

    /**
     * The lean starts from the address the act was offered at. The act's own address is only right
     * when the Offer draws the control itself; a row or card offering the act is somewhere else.
     */
    @Test
    fun `the refusal leans from the element the act was offered at`() = runComposeUiTest {
        val registry = ElementRegistry()
        val card = ElementId("card.41")
        val resist = Animatable(Offset.Zero, Offset.VectorConverter)
        var coroutines: CoroutineScope? = null

        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                coroutines = rememberCoroutineScope()
                Column {
                    Box(Modifier.size(40.dp).element(card))
                    Spacer(Modifier.height(200.dp))
                    Box(Modifier.size(40.dp).element(field))
                }
            }
        }
        mainClock.autoAdvance = false
        waitForIdle()

        runOnUiThread { requireNotNull(coroutines).launch { registry.lean(resist, card, field) } }
        var peak = Offset.Zero
        repeat(40) {
            mainClock.advanceTimeBy(16)
            waitForIdle()
            if (resist.value.getDistance() > peak.getDistance()) peak = resist.value
        }

        assertTrue(peak.getDistance() > 5f, "The control never leaned; it was looked up at the wrong address.")
        assertTrue(peak.y > 0f, "The gate is below the card, so the lean must be downward ($peak).")
    }
}
