package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Consequence
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Grammar
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Weight
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** Flights are measured in root coordinates; a host that is not at the root's origin must not shift them. */
@OptIn(ExperimentalTestApi::class)
class StageOffsetTest {

    @Test
    fun `a flight in an offset host is drawn where its endpoints are`() = runComposeUiTest {
        var stage: Stage? = null
        setContent {
            Box(Modifier.size(600.dp)) {
                ConveyanceHost(Modifier.padding(start = 120.dp, top = 90.dp), reducedMotion = false) {
                    stage = LocalStage.current
                    Box(Modifier.size(10.dp))
                }
            }
        }
        mainClock.autoAdvance = false
        waitForIdle()

        val at = Rect(300f, 260f, 360f, 320f)
        runOnUiThread {
            requireNotNull(stage).launch(
                signature = Grammar.of(Consequence.Send(SubjectId("doc"), ElementId("tray"))),
                from = at,
                to = at,
                weight = Weight.Medium,
                token = { Box(Modifier.fillMaxSize().testTag("token")) },
            )
        }
        mainClock.advanceTimeBy(16)
        waitForIdle()

        val drawn = onNodeWithTag("token").fetchSemanticsNode().boundsInRoot
        assertTrue(
            abs(drawn.left - at.left) < 2f && abs(drawn.top - at.top) < 2f,
            "The flight was drawn at $drawn, not at its endpoints $at: the host's offset was added twice.",
        )
    }
}
