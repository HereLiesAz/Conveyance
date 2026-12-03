package com.hereliesaz.conveyance

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GateTest {

    private val resolver = ElementId("recipient.field")

    @Test
    fun `a gate has an identity and an address`() {
        val gate = Gate("recipient", resolver) { true }

        assertEquals("recipient", gate.id)
        assertEquals(resolver, gate.livesAt)
    }

    @Test
    fun `a gate without an identity cannot be reported or audited`() {
        assertFailsWith<IllegalArgumentException> { Gate("  ", resolver) { true } }
    }

    @Test
    fun `a gate reads the world each time it is asked`() {
        var chosen = false
        val gate = Gate("recipient", resolver) { chosen }

        assertFalse(gate.satisfied)
        chosen = true
        assertTrue(gate.satisfied)
        chosen = false
        assertFalse(gate.satisfied)
    }

    /** A world that cannot be read is not a world that is ready: the act escorts instead of failing. */
    @Test
    fun `a condition that throws is unmet rather than an error`() {
        val gate = Gate("flaky", resolver) { error("the lookup fell over") }

        assertFalse(gate.satisfied)
    }

    @Test
    fun `a condition that throws an assertion-style failure is also unmet`() {
        val gate = Gate("strict", resolver) { require(false) { "never" }; true }

        assertFalse(gate.satisfied)
    }

    /** Cancellation belongs to whoever cancelled; swallowing it would break structured concurrency. */
    @Test
    fun `cancellation is never swallowed`() {
        val gate = Gate("cancelled", resolver) { throw CancellationException("stop") }

        assertFailsWith<CancellationException> { gate.satisfied }
    }

    @Test
    fun `a gate prints where it lives and whether it is satisfied`() {
        assertEquals(
            "Gate(recipient -> recipient.field, satisfied=true)",
            Gate("recipient", resolver) { true }.toString(),
        )
        assertEquals(
            "Gate(recipient -> recipient.field, satisfied=false)",
            Gate("recipient", resolver) { false }.toString(),
        )
    }

    @Test
    fun `printing a gate whose condition throws does not throw`() {
        val text = Gate("flaky", resolver) { error("down") }.toString()

        assertTrue(text.endsWith("satisfied=false)"), text)
    }
}
