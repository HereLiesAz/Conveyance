package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActId
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.SubjectId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

/** What a host keeps, what it deliberately does not, and what a composition with no host shares. */
@OptIn(ExperimentalTestApi::class)
class HostBehaviourTest {

    private val invoice = SubjectId("invoice.41")
    private val avatar = ElementId("recipient.avatar")

    private fun <T, S : Any> Saver<T, S>.roundTrip(value: T): T {
        val saved = with(this) { SaverScope { true }.save(value) }
        return requireNotNull(restore(requireNotNull(saved) { "Nothing was saved." })) { "Nothing was restored." }
    }

    @Test
    fun `practice survives a save and restore`() {
        val ledger = PracticeLedger()
        ledger.record(ActId("invoice.send"))
        ledger.record(ActId("invoice.send"))
        ledger.record(ActId("doc.delete"))

        val restored = PracticeLedger.Saver.roundTrip(ledger)

        assertEquals(2, restored.count(ActId("invoice.send")))
        assertEquals(1, restored.count(ActId("doc.delete")))
        assertEquals(0, restored.count(ActId("never.done")))
    }

    @Test
    fun `a restored ledger rebuilds the practice the person had`() {
        val ledger = PracticeLedger(mapOf("invoice.send" to 3))

        val practice = ledger.restore()

        assertEquals(3, practice.count(ActId("invoice.send")))
        assertFalse(practice.owesTell(ActId("invoice.send")), "A practised act owes no Tell.")
        assertTrue(practice.owesTell(ActId("never.done")))
    }

    @Test
    fun `a damaged saved ledger restores what it can and ignores the rest`() {
        val restored = PracticeLedger.Saver.restore(listOf("a", "2", "b", "not-a-number", "dangling"))

        assertEquals(2, restored?.count(ActId("a")))
        assertEquals(0, restored?.count(ActId("b")))
    }

    @Test
    fun `an act performed under a host is written to the ledger that is saved`() = runComposeUiTest {
        val send = Act.send("invoice.send", invoice, avatar)
        var scope: ActScope? = null
        var ledger: PracticeLedger? = null
        var practice: com.hereliesaz.conveyance.Practice? = null

        setContent {
            ConveyanceHost {
                ledger = LocalPracticeLedger.current
                practice = LocalPractice.current
                Offer(send) { scope = this; Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        runOnUiThread { requireNotNull(scope).engage() }
        waitForIdle()

        assertEquals(1, requireNotNull(practice).count(send.id))
        assertEquals(1, requireNotNull(ledger).count(send.id), "The saved copy missed what the live one learned.")
    }

    @Test
    fun `reduced motion given to the host is what its descendants read`() = runComposeUiTest {
        var seen: Boolean? = null
        setContent { ConveyanceHost(reducedMotion = true) { seen = LocalReducedMotion.current } }
        waitForIdle()

        assertEquals(true, seen)
    }

    /**
     * With no host there is nothing to share with. A process-wide default would let one screen's
     * practice, residues and gestures show up on another's.
     */
    @Test
    fun `two compositions with no host do not share practice`() = runComposeUiTest {
        val send = Act.send("invoice.send", invoice, avatar)
        var first: ActScope? = null
        var second: ActScope? = null

        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry()) {
                Column {
                    Offer(send) { first = this; Box(Modifier.size(40.dp)) }
                    Offer(send, element = ElementId("other")) { second = this; Box(Modifier.size(40.dp)) }
                }
            }
        }
        waitForIdle()
        runOnUiThread { requireNotNull(first).engage() }
        waitForIdle()

        assertFalse(requireNotNull(first).owesTell, "Precondition: the first has now been practised.")
        assertTrue(
            requireNotNull(second).owesTell,
            "Practice leaked between two offers that share nothing but the absence of a host.",
        )
    }

    @Test
    fun `hostless residues are not shared either`() = runComposeUiTest {
        var one: Ghosts? = null
        var two: Ghosts? = null
        setContent {
            one = currentGhosts()
            Box { two = currentGhosts() }
        }
        waitForIdle()

        assertNotSame(requireNotNull(one), requireNotNull(two))
    }
}
