package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Weight
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Motion that has to stay truthful while things change under it: a Tell that ends, work that does
 * not pulse when the person asked for stillness, flights that do not restart each other, and
 * re-reads that happen only when something could have changed.
 */
@OptIn(ExperimentalTestApi::class)
class MotionBehaviourTest {

    @Test
    fun `a tell performs once and returns to rest`() = runComposeUiTest {
        // Stopped before composing: under auto-advance the clock may run the whole half-rep during
        // setup, and the loop below would then be watching an element that had already finished.
        mainClock.autoAdvance = false
        lateinit var progress: State<Float>
        setContent { progress = tellProgress(owed = true, weight = Weight.Light) }
        waitForIdle()

        var peak = 0f
        repeat(40) {
            mainClock.advanceTimeBy(16)
            waitForIdle()
            peak = maxOf(peak, progress.value)
        }
        assertTrue(peak > 0.5f, "The half-rep never happened (peak $peak).")

        repeat(400) {
            mainClock.advanceTimeBy(16)
            waitForIdle()
        }
        assertTrue(progress.value < 0.001f, "The Tell stayed on after its one repetition (${progress.value}).")
    }

    @Test
    fun `a tell that is not owed, or is reduced, never moves`() = runComposeUiTest {
        mainClock.autoAdvance = false
        lateinit var notOwed: State<Float>
        lateinit var reduced: State<Float>
        setContent {
            notOwed = tellProgress(owed = false, weight = Weight.Light)
            CompositionLocalProvider(LocalReducedMotion provides true) {
                reduced = tellProgress(owed = true, weight = Weight.Light)
            }
        }
        waitForIdle()

        repeat(40) {
            mainClock.advanceTimeBy(16)
            waitForIdle()
            assertEquals(0f, notOwed.value)
            assertEquals(0f, reduced.value, "A reduced-motion Tell must not move at all.")
        }
    }

    @Test
    fun `work with no known end pulses normally and holds still when motion is reduced`() = runComposeUiTest {
        // Stopped before composing: the test harness cancels an infinite animation that starts while
        // the clock is auto-advancing, so a pulse started any later than this would never run.
        mainClock.autoAdvance = false
        lateinit var normal: State<Float>
        lateinit var still: State<Float>
        setContent {
            normal = yieldingScale(extent = null, weight = Weight.Medium)
            CompositionLocalProvider(LocalReducedMotion provides true) {
                still = yieldingScale(extent = null, weight = Weight.Medium)
            }
        }
        waitForIdle()

        val normalSeen = mutableListOf<Float>()
        val stillSeen = mutableListOf<Float>()
        repeat(120) {
            mainClock.advanceTimeBy(16)
            waitForIdle()
            normalSeen += normal.value
            stillSeen += still.value
        }

        assertTrue(
            normalSeen.max() - normalSeen.min() > 0.05f,
            "Control: ordinary work should pulse across most of its 0.06 travel, or this test proves nothing " +
                "(saw ${normalSeen.min()}..${normalSeen.max()}).",
        )
        assertTrue(
            stillSeen.max() - stillSeen.min() < 0.005f,
            "Reduced motion still pulsed: ${stillSeen.min()}..${stillSeen.max()}.",
        )
        assertTrue(stillSeen.last() < 1f, "Held still means held compressed, so the work is still readable.")
    }

    /**
     * Each flight is its own journey. When one lands the others are the same journeys they were,
     * not newcomers that inherit its slot and start over.
     */
    @Test
    fun `a flight does not restart when another lands`() = runComposeUiTest {
        var stage: Stage? = null
        setContent { ConveyanceHost { stage = LocalStage.current; Box(Modifier.fillMaxSize()) } }
        mainClock.autoAdvance = false
        waitForIdle()

        val signature = Act.reveal("reveal", ElementId("target")).signature
        val lefts = mutableListOf<Float>()
        runOnUiThread {
            requireNotNull(stage).launch(
                signature, Rect(0f, 0f, 20f, 20f), Rect(300f, 0f, 320f, 20f), Weight.Heavy,
                token = { Box(Modifier.size(1.dp)) },
            )
        }
        repeat(30) { mainClock.advanceTimeBy(16); waitForIdle() }
        runOnUiThread {
            requireNotNull(stage).launch(
                signature, Rect(0f, 100f, 20f, 120f), Rect(300f, 100f, 320f, 120f), Weight.Heavy,
                token = {
                    Box(Modifier.fillMaxSize().onGloballyPositioned { lefts += it.positionInRoot().x })
                },
            )
        }

        var firstLanded = false
        repeat(900) {
            mainClock.advanceTimeBy(16)
            waitForIdle()
            if (requireNotNull(stage).flights.size == 1) firstLanded = true
        }
        assertTrue(firstLanded, "Precondition: the first flight landed while the second was in the air.")
        assertTrue(lefts.size > 10, "Precondition: the second flight was observed (${lefts.size} samples).")
        lefts.zipWithNext().forEach { (before, after) ->
            assertTrue(
                after >= before - 0.5f,
                "The second flight went backwards ($before to $after): it restarted when the first landed.",
            )
        }
    }

    /** A destination that moves while the flight is in the air is flown to where it now is. */
    @Test
    fun `a flight ends at its destination's current address`() = runComposeUiTest {
        val registry = ElementRegistry()
        val destination = ElementId("destination")
        var shift by mutableStateOf(0.dp)
        var stage: Stage? = null
        setContent {
            ConveyanceHost(registry = registry) {
                stage = LocalStage.current
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(x = shift).size(40.dp).element(destination))
                }
            }
        }
        mainClock.autoAdvance = false
        waitForIdle()
        val original = requireNotNull(registry.bounds(destination))

        var lastLeft = Float.NaN
        runOnUiThread {
            requireNotNull(stage).launch(
                Act.reveal("reveal", destination).signature,
                Rect(0f, 300f, 40f, 340f), original, Weight.Heavy,
                token = { Box(Modifier.fillMaxSize().onGloballyPositioned { lastLeft = it.positionInRoot().x }) },
                toElement = destination,
            )
        }
        repeat(20) { mainClock.advanceTimeBy(16); waitForIdle() }

        shift = 300.dp
        mainClock.advanceTimeBy(16)
        waitForIdle()
        val moved = requireNotNull(registry.bounds(destination))
        assertTrue(moved.left > original.left + 100f, "Precondition: the destination moved.")

        repeat(900) {
            mainClock.advanceTimeBy(16)
            waitForIdle()
        }

        assertTrue(
            abs(lastLeft - moved.left) < abs(lastLeft - original.left),
            "The flight landed at $lastLeft: nearer where its destination was (${original.left}) " +
                "than where it is (${moved.left}).",
        )
    }

    @Test
    fun `a value with nothing outside the snapshot system to watch is not polled`() = runComposeUiTest {
        var reads = 0
        setContent {
            rememberLive(key = "k", poll = false) { reads++ }
        }
        mainClock.autoAdvance = false
        waitForIdle()
        // Let the effect that does the reading start before counting what it reads.
        mainClock.advanceTimeBy(100)
        waitForIdle()
        val settled = reads

        repeat(20) { mainClock.advanceTimeBy(REACTIVITY_POLL_MS); waitForIdle() }

        assertEquals(settled, reads, "Re-read ${reads - settled} times with nothing that could have changed.")
    }

    @Test
    fun `a polled value is re-read on the poll interval`() = runComposeUiTest {
        var reads = 0
        setContent {
            rememberLive(key = "k", poll = true) { reads++ }
        }
        mainClock.autoAdvance = false
        waitForIdle()
        // Let the effect that does the reading start before counting what it reads.
        mainClock.advanceTimeBy(100)
        waitForIdle()
        val settled = reads

        repeat(20) { mainClock.advanceTimeBy(REACTIVITY_POLL_MS); waitForIdle() }

        assertTrue(reads >= settled + 10, "Control: polling should have re-read many times (${reads - settled}).")
    }

    /** The poll that [rememberEscortSuppressed] keeps for predicates reading something Compose cannot see. */
    @Test
    fun `a registered hold is polled for changes outside the snapshot system`() = runComposeUiTest {
        val suppression = Suppression()
        var reads = 0
        setContent { rememberEscortSuppressed(suppression) }
        mainClock.autoAdvance = false
        waitForIdle()

        runOnUiThread { suppression.register(Any(), 0L) { reads++; false } }
        mainClock.advanceTimeBy(100)
        waitForIdle()
        val afterRegistering = reads
        repeat(10) { mainClock.advanceTimeBy(REACTIVITY_POLL_MS); waitForIdle() }

        assertTrue(
            reads >= afterRegistering + 5,
            "With a hold registered its predicate must be polled (${reads - afterRegistering} reads).",
        )
    }
}
