package com.hereliesaz.conveyance.auditor

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What can be settled about the Claude judge without a connection.
 *
 * The wire is checked in [AnthropicJudgeWireTest] against a stub server through the real SDK.
 */
class AnthropicJudgeTest {

    @Test
    fun `it names itself by its model`() {
        assertEquals("anthropic/claude-test", AnthropicJudge(model = "claude-test").name)
        assertEquals("anthropic/${AnthropicJudge.DEFAULT_MODEL}", AnthropicJudge().name)
    }

    /** Naming the judge must not require the key that only using it needs. */
    @Test
    fun `making a judge needs no key, only looking does`() {
        AnthropicJudge(model = "claude-test")
        AnthropicJudge()
    }
}
