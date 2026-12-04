package com.hereliesaz.conveyance

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActTest {

    private val list = ElementId("invoices")
    private val recipientField = ElementId("recipient.field")
    private val recipientAvatar = ElementId("recipient.avatar")
    private val invoice = SubjectId("invoice.41")

    @Test
    fun `an act with no unmet gate is ready`() {
        val act = Act.send("invoice.send", invoice, recipientAvatar)
        assertEquals(ActState.Ready, act.state())
        assertEquals(null, act.blockingGate())
    }

    @Test
    fun `a gate names the element where it is resolved`() {
        var recipient: String? = null
        val gate = Gate("recipient.chosen", livesAt = recipientField) { recipient != null }
        val act = Act.send("invoice.send", invoice, recipientAvatar, requires = listOf(gate))

        val blocked = assertIs<ActState.Blocked>(act.state())
        assertEquals(recipientField, blocked.gate.livesAt)

        recipient = "someone"
        assertEquals(ActState.Ready, act.state())
    }

    @Test
    fun `a blocked act escorts instead of performing`() = runTest {
        var performed = false
        val gate = Gate("never", livesAt = recipientField) { false }
        val act = Act.send("invoice.send", invoice, recipientAvatar, requires = listOf(gate)) {
            performed = true
            Outcome.Done
        }

        val seen = mutableListOf<ActState>()
        val terminal = act.engage(seen::add)

        assertIs<ActState.Blocked>(terminal)
        assertFalse(performed, "A blocked act must not run its work.")
        assertEquals(1, seen.size, "A blocked act does not pass through Yielding.")
    }

    @Test
    fun `an engaged act yields then settles`() = runTest {
        val act = Act.create("invoice.new", invoice, into = list)
        val seen = mutableListOf<ActState>()

        assertEquals(ActState.Settled, act.engage(seen::add))
        assertContentEquals(listOf(ActState.Yielding(), ActState.Settled), seen)
    }

    @Test
    fun `failure becomes a state of the element carrying a derived retry`() = runTest {
        val act = Act.send("invoice.send", invoice, recipientAvatar) { Outcome.Failed(Refusal.Unreachable) }
        val refused = assertIs<ActState.Refused>(act.engage())
        assertEquals(Refusal.Unreachable, refused.refusal)
        assertTrue(refused.retryable)

        val denied = Act.send("x", invoice, recipientAvatar) { Outcome.Failed(Refusal.Denied) }
        assertFalse(assertIs<ActState.Refused>(denied.engage()).retryable)
    }

    @Test
    fun `work that dies part-way is interrupted`() = runTest {
        val act = Act.create("boom", invoice, into = list) { error("connection dropped") }
        assertEquals(ActState.Refused(Refusal.Interrupted), act.engage())
    }

    @Test
    fun `ordinary destruction stays reversible by construction`() {
        val restore = Act.create("invoice.restore", invoice, into = list)
        val delete = Act.destroy("invoice.delete", invoice, target = list, inverse = restore)

        assertTrue(delete.reversible)
        assertEquals(restore, delete.inverse)
        assertTrue(delete.signature.leavesResidue)
    }

    @Test
    fun `irreversible destruction is a named opt-out not a nullable inverse`() {
        val destroy = Act.destroyIrreversibly(
            id = "invoice.submit.final",
            subject = invoice,
            target = list,
            scope = Scope.Everything,
        )

        assertFalse(destroy.reversible)
        assertEquals(null, destroy.inverse)
        assertEquals(Verb.Destroy, destroy.verb)
    }

    @Test
    fun `an act cannot be declared without a consequence that names its target`() {
        val send = Act.send("invoice.send", invoice, recipientAvatar)
        assertEquals(recipientAvatar, send.consequence.target)

        val create = Act.create("invoice.new", invoice, into = list)
        assertEquals(list, create.consequence.target)

        val enter = Act.enter("invoice.open", Place.from("invoice.detail", origin = list))
        assertEquals(list, enter.consequence.target)
    }

    @Test
    fun `entering a root place is refused where the act is made`() {
        assertFailsWith<IllegalArgumentException> { Act.enter("go.home", Place.root("home")) }
        assertFailsWith<IllegalArgumentException> { Consequence.Enter(Place.root("home")) }
    }

    /**
     * Cancellation is the caller leaving, not the work failing. Reporting it as a refusal would
     * show a "refused" state on a screen that has already gone, and leave the coroutine running.
     */
    @Test
    fun `cancelling an engagement cancels it instead of refusing it`() = runTest {
        val release = CompletableDeferred<Unit>()
        var returned: ActState? = null
        val act = Act.create("slow", invoice, into = list) {
            release.await()
            Outcome.Done
        }

        val engagement = launch { returned = act.engage() }
        yield()
        engagement.cancelAndJoin()

        assertTrue(engagement.isCancelled, "The coroutine must end as cancelled.")
        assertNull(returned, "A cancelled engagement has no terminal state to report.")
    }

    @Test
    fun `a gate whose condition throws blocks instead of crashing the act`() = runTest {
        val flaky = Gate("backend.reachable", livesAt = recipientField) { error("backend down") }
        val act = Act.send("invoice.send", invoice, recipientAvatar, requires = listOf(flaky))

        val state = assertIs<ActState.Blocked>(act.state())
        assertEquals(recipientField, state.gate.livesAt)

        val terminal = assertIs<ActState.Blocked>(act.engage())
        assertEquals(recipientField, terminal.gate.livesAt, "The person is still escorted to the gate.")
    }

    @Test
    fun `a gate that throws cancellation lets the cancellation through`() {
        val gate = Gate("c", livesAt = recipientField) { throw CancellationException("cancelled") }
        assertFailsWith<CancellationException> { gate.satisfied }
    }

    @Test
    fun `the inverse of a destruction must act on the same subject`() {
        val someoneElses = Act.create("other.restore", SubjectId("invoice.99"), into = list)
        assertFailsWith<IllegalArgumentException> {
            Act.destroy("invoice.delete", invoice, target = list, inverse = someoneElses)
        }
    }

    @Test
    fun `a destruction cannot be undone by another destruction`() {
        val destroyAgain = Act.destroyIrreversibly("invoice.shred", invoice, target = list)
        val failure = assertFailsWith<IllegalArgumentException> {
            Act.destroy("invoice.delete", invoice, target = list, inverse = destroyAgain)
        }
        assertTrue(failure.message!!.contains("Destroy"), failure.message)
    }

    @Test
    fun `a destruction cannot be undone by a send`() {
        val send = Act.send("invoice.send", invoice, recipientAvatar)
        assertFailsWith<IllegalArgumentException> {
            Act.destroy("invoice.delete", invoice, target = list, inverse = send)
        }
    }

    @Test
    fun `restoring what changed is a valid inverse of a destruction`() {
        val unarchive = Act.alter("invoice.unarchive", invoice, "archived", target = list)
        val archive = Act.destroy("invoice.archive", invoice, target = list, inverse = unarchive)
        assertTrue(archive.reversible)
        assertEquals(unarchive, archive.inverse)
    }

    @Test
    fun `an alteration is undone only by altering the same property of the same subject`() {
        val unarchive = Act.alter("invoice.unarchive", invoice, "archived", target = list)
        val archive = Act.alter("invoice.archive", invoice, "archived", target = list, inverse = unarchive)
        assertTrue(archive.reversible)
        assertFailsWith<IllegalArgumentException> {
            Act.alter("invoice.rename", invoice, "title", target = list, inverse = unarchive)
        }
        val otherSubject = Act.alter("other.unarchive", SubjectId("invoice.99"), "archived", target = list)
        assertFailsWith<IllegalArgumentException> {
            Act.alter("invoice.archive", invoice, "archived", target = list, inverse = otherSubject)
        }
        val restore = Act.create("invoice.restore", invoice, into = list)
        assertFailsWith<IllegalArgumentException> {
            Act.alter("invoice.archive", invoice, "archived", target = list, inverse = restore)
        }
    }

    @Test
    fun `a send is recalled only by an act on the same subject`() {
        val recall = Act.send("invoice.recall", invoice, list)
        val send = Act.send("invoice.send", invoice, recipientAvatar, inverse = recall)
        assertTrue(send.reversible)
        val someoneElses = Act.send("other.recall", SubjectId("invoice.99"), list)
        assertFailsWith<IllegalArgumentException> {
            Act.send("invoice.send", invoice, recipientAvatar, inverse = someoneElses)
        }
        assertFailsWith<IllegalArgumentException> {
            Act.send("invoice.send", invoice, recipientAvatar, inverse = Act.reveal("details.show", list))
        }
    }

    @Test
    fun `a reveal is put away only by an act on what it revealed`() {
        val details = ElementId("details")
        val hide = Act.reveal("details.hide", details)
        assertEquals(hide, Act.reveal("details.show", details, inverse = hide).inverse)
        assertFailsWith<IllegalArgumentException> {
            Act.reveal("details.show", details, inverse = Act.reveal("other.hide", ElementId("other")))
        }
    }

    @Test
    fun `a creation can declare the destruction that takes it back`() {
        val remove = Act.destroyIrreversibly("invoice.remove", invoice, target = list)
        val create = Act.create("invoice.new", invoice, into = list, inverse = remove)
        assertTrue(create.reversible)
        assertEquals(remove, create.inverse)
    }

    @Test
    fun `a creation cannot be undone by anything but a destruction of the same subject`() {
        val restore = Act.create("invoice.restore", invoice, into = list)
        assertFailsWith<IllegalArgumentException> {
            Act.create("invoice.new", invoice, into = list, inverse = restore)
        }
        val otherDestroy = Act.destroyIrreversibly("other.remove", SubjectId("invoice.99"), target = list)
        assertFailsWith<IllegalArgumentException> {
            Act.create("invoice.new", invoice, into = list, inverse = otherDestroy)
        }
    }

    @Test
    fun `revealing is reversible without declaring anything`() {
        val reveal = Act.reveal("details.show", ElementId("details"))
        assertTrue(reveal.reversible)
        assertNull(reveal.inverse)
    }

    @Test
    fun `a creation or a send with no inverse is not reversible`() {
        assertFalse(Act.create("invoice.new", invoice, into = list).reversible)
        assertFalse(Act.send("invoice.send", invoice, recipientAvatar).reversible)
    }

    @Test
    fun `a revealing act is not staked by the audit`() {
        val reveal = Act.reveal("details.show", ElementId("details"))
        val element = AuditElement(
            id = ElementId("details.toggle"), left = 0f, top = 0f, width = 10f, height = 10f,
            visible = true, act = reveal.id, reversible = reveal.reversible,
        )
        assertFalse(element.staked)
    }

    @Test
    fun `only a send crosses the network unless declared`() {
        assertTrue(Act.send("invoice.send", invoice, recipientAvatar).crossesNetwork)
        assertFalse(Act.reveal("details.show", ElementId("details")).crossesNetwork)
        assertFalse(Act.enter("invoice.open", Place.from("invoice", ElementId("invoice.row"))).crossesNetwork)
        assertFalse(Act.create("invoice.new", invoice, into = list).crossesNetwork)
        assertFalse(Act.alter("invoice.pin", invoice, "pinned", list).crossesNetwork)
        assertFalse(Act.destroyIrreversibly("invoice.void", invoice, list).crossesNetwork)
        val restore = Act.create("invoice.restore", invoice, into = list)
        assertFalse(Act.destroy("invoice.delete", invoice, list, inverse = restore).crossesNetwork)
    }

    @Test
    fun `crossing the network is declared where reality differs`() {
        assertFalse(Act.send("invoice.queue", invoice, ElementId("outbox"), crossesNetwork = false).crossesNetwork)
        assertTrue(Act.alter("invoice.pin", invoice, "pinned", list, crossesNetwork = true).crossesNetwork)
        val restore = Act.create("invoice.restore", invoice, into = list)
        assertTrue(Act.destroy("invoice.delete", invoice, list, inverse = restore, crossesNetwork = true).crossesNetwork)
    }
}
