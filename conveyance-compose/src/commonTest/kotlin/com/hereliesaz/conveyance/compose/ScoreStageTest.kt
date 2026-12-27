package com.hereliesaz.conveyance.compose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.score.score
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ScoreStageTest {

    private val notes = score("notes") {
        root("Here") {
            holds("note")
            create("Write", "note")
            destroy("Bin", "note") { undoneBy("Write") }
        }
    }

    @Test
    fun `only the needed act is on screen and a held one is one gesture away`() = runComposeUiTest {
        var performed = 0
        val session = ScoreSession(notes) {
            performed++
            Outcome.Done
        }
        setContent { ConveyanceHost { ScoreStage(session, World()) } }

        onNodeWithTag("Write").assertExists()
        onNodeWithTag("Bin").assertDoesNotExist()

        onNodeWithTag(GROUND).performTouchInput { longClick(topLeft) }
        onNodeWithTag(held("Bin")).performClick()

        onNodeWithTag("Bin").assertExists()
        assertEquals(0, performed)
    }

    @Test
    fun `a refusal stays on the act that was refused`() = runComposeUiTest {
        val session = ScoreSession(notes) { Outcome.Failed(Refusal.Unreachable) }
        setContent { ConveyanceHost { ScoreStage(session, World()) } }

        onNodeWithTag("Write").performClick()
        waitForIdle()

        assertEquals(Refusal.Unreachable, session.moment().refused["Write"])
        onNodeWithTag("Write").assertExists()
    }

    @Test
    fun `a destruction keeps its way back until the window closes`() = runComposeUiTest {
        val session = ScoreSession(notes)
        mainClock.autoAdvance = false
        setContent { ConveyanceHost { ScoreStage(session, World()) } }
        session.pull("Bin")
        mainClock.advanceTimeBy(100)

        onNodeWithTag("Bin").performClick()
        mainClock.advanceTimeBy(100)

        assertTrue("Bin" in session.recoverable)
        onNodeWithTag("Write").assertExists()
        mainClock.advanceTimeBy(20_000)
        assertTrue("Bin" !in session.recoverable)
    }
}
