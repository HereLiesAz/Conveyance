package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Place
import com.hereliesaz.conveyance.PlaceId
import com.hereliesaz.conveyance.Practice
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Weight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What a [Places] host owes the screens inside it beyond the geometry [PlacesTest] measures: that a
 * screen keeps itself across its change of role, that a covered screen claims nothing, that Back is
 * honest about an Enter still in flight, and that the stack can be saved.
 */
@OptIn(ExperimentalTestApi::class)
class PlacesBehaviourTest {

    private val card = ElementId("card")
    private val detail = Place.from("detail", origin = card, subject = SubjectId("photo.1"))

    private class Handle {
        var places: PlacesState? = null
        var scope: CoroutineScope? = null
        fun state() = requireNotNull(places) { "The host did not publish its state." }
        fun run(block: suspend () -> Unit) = requireNotNull(scope).launch { block() }
    }

    /** Runs [Places] with the content the test supplies, over a registry the test can read. */
    private fun ComposeUiTest.host(
        handle: Handle,
        reduced: Boolean = false,
        content: @Composable (Place) -> Unit,
    ): ElementRegistry {
        val registry = ElementRegistry()
        setContent {
            CompositionLocalProvider(
                LocalElements provides registry,
                LocalPractice provides Practice(),
                LocalGhosts provides Ghosts(),
                LocalReducedMotion provides reduced,
            ) {
                handle.scope = rememberCoroutineScope()
                Box(Modifier.size(400.dp)) {
                    Places(root = Place.root("home")) { place ->
                        handle.places = LocalPlaces.current
                        content(place)
                    }
                }
            }
        }
        return registry
    }

    private fun ComposeUiTest.settle() {
        repeat(300) {
            mainClock.advanceTimeBy(32)
            waitForIdle()
        }
    }

    /**
     * Compose groups by call site and keeps no state when a place moves from one site to another.
     * The screen beneath is what was current a moment ago, and what becomes current again on Back:
     * built once, it must stay built in both directions.
     */
    @Test
    fun `a place keeps its state across entering and returning`() = runComposeUiTest {
        var homeBuilt = 0
        var detailBuilt = 0
        val handle = Handle()
        host(handle) { place ->
            if (place.isRoot) {
                remember { homeBuilt++ }
                Box(Modifier.fillMaxSize()) { Box(Modifier.size(80.dp).element(card)) }
            } else {
                remember { detailBuilt++ }
                Box(Modifier.fillMaxSize())
            }
        }
        mainClock.autoAdvance = false
        waitForIdle()

        runOnUiThread { handle.run { handle.state().enter(detail, Weight.Heavy) } }
        settle()
        assertEquals(2, handle.state().depth)
        assertEquals(1, homeBuilt, "The screen that became the one beneath was rebuilt.")
        assertEquals(1, detailBuilt)

        runOnUiThread { handle.run { handle.state().back(Weight.Heavy) } }
        settle()
        assertEquals(1, handle.state().depth)
        assertEquals(1, homeBuilt, "The screen that became current again was rebuilt.")
        assertEquals(1, detailBuilt, "The place the person left was rebuilt on its way out.")
    }

    /**
     * Only the top two places are composed. A place deeper than that leaves composition while it is
     * covered twice over, and must come back with its saved state, not rebuilt from nothing.
     */
    @Test
    fun `a place three deep keeps its saved state until the person returns to it`() = runComposeUiTest {
        val thumb = ElementId("thumb")
        val first = Place.from("first", origin = card, subject = SubjectId("photo.1"))
        val second = Place.from("second", origin = thumb, subject = SubjectId("photo.2"))
        var builds = 0
        var homeBuild = -1
        val handle = Handle()
        host(handle) { place ->
            when (place.id.value) {
                "home" -> {
                    homeBuild = rememberSaveable { ++builds }
                    Box(Modifier.fillMaxSize()) { Box(Modifier.size(80.dp).element(card)) }
                }
                "first" -> Box(Modifier.fillMaxSize()) { Box(Modifier.size(80.dp).element(thumb)) }
                else -> Box(Modifier.fillMaxSize())
            }
        }
        mainClock.autoAdvance = false
        waitForIdle()
        assertEquals(1, homeBuild)

        runOnUiThread { handle.run { handle.state().enter(first, Weight.Heavy) } }
        settle()
        runOnUiThread { handle.run { handle.state().enter(second, Weight.Heavy) } }
        settle()
        assertEquals(3, handle.state().depth)

        runOnUiThread { handle.run { handle.state().back(Weight.Heavy) } }
        settle()
        runOnUiThread { handle.run { handle.state().back(Weight.Heavy) } }
        settle()

        assertEquals(1, handle.state().depth)
        assertEquals(1, homeBuild, "The root came back rebuilt: its saved state was lost below depth two.")
    }

    @Test
    fun `entering a place already on the stack does nothing`() = runComposeUiTest {
        val handle = Handle()
        host(handle) { place ->
            if (place.isRoot) Box(Modifier.size(80.dp).element(card)) else Box(Modifier.fillMaxSize())
        }
        mainClock.autoAdvance = false
        waitForIdle()

        runOnUiThread { handle.run { handle.state().enter(detail, Weight.Heavy) } }
        settle()
        runOnUiThread { handle.run { handle.state().enter(detail, Weight.Heavy) } }
        settle()

        assertEquals(2, handle.state().depth, "The same place was put on the stack twice.")
        assertEquals(
            listOf(PlaceId("home"), detail.id),
            handle.state().stack.map { it.id },
        )
    }

    /**
     * A person who presses Back while a place is still growing has abandoned that journey.
     * Finishing it first, then leaving, shows them a motion they did not ask for.
     */
    @Test
    fun `back during enter stops the growth and returns from where it got to`() = runComposeUiTest {
        val handle = Handle()
        host(handle) { place ->
            if (place.isRoot) Box(Modifier.size(80.dp).element(card)) else Box(Modifier.fillMaxSize())
        }
        mainClock.autoAdvance = false
        waitForIdle()

        runOnUiThread { handle.run { handle.state().enter(detail, Weight.Heavy) } }
        mainClock.advanceTimeBy(100)
        waitForIdle()
        val mid = handle.state().extent.value
        assertTrue(mid > 0f && mid < 0.5f, "Precondition: still growing after 100 ms ($mid).")

        runOnUiThread { handle.run { handle.state().back(Weight.Heavy) } }
        mainClock.advanceTimeBy(16)
        waitForIdle()
        assertNotNull(handle.state().receding, "Back waited for the growth to finish instead of cutting it short.")

        // Only frames drawn while the place is leaving count. Once it has left, the host resets the
        // extent to 1 for the next Enter, which is a reset and not growth.
        var peak = mid
        var last = mid
        var leavingFrames = 0
        repeat(300) {
            if (handle.state().receding == null) return@repeat
            val extent = handle.state().extent.value
            peak = maxOf(peak, extent)
            last = extent
            leavingFrames++
            mainClock.advanceTimeBy(16)
            waitForIdle()
        }
        assertNull(handle.state().receding, "The return never finished.")
        assertTrue(leavingFrames > 5, "Precondition: the return was observed ($leavingFrames frames).")
        assertTrue(
            peak <= mid,
            "The place grew after Back was pressed (peak $peak, was $mid): the growth did not stop.",
        )
        assertTrue(last < mid, "The place never shrank from where it had got to ($last, was $mid).")

        settle()
        assertEquals(1, handle.state().depth)
        assertEquals(PlaceId("home"), handle.state().current.id)
        assertNull(handle.state().receding)
        assertEquals(1f, handle.state().extent.value, "The next Enter starts from a settled state.")
    }

    @Test
    fun `under reduced motion a place appears and leaves at once`() = runComposeUiTest {
        val handle = Handle()
        val registry = host(handle, reduced = true) { place ->
            if (place.isRoot) {
                Box(Modifier.size(80.dp).element(card))
            } else {
                Box(Modifier.fillMaxSize().element(ElementId("inside")))
            }
        }
        mainClock.autoAdvance = false
        waitForIdle()
        val thumbnail = assertNotNull(registry.bounds(card))

        runOnUiThread { handle.run { handle.state().enter(detail, Weight.Heavy) } }
        mainClock.advanceTimeBy(48)
        waitForIdle()
        val arrived = assertNotNull(registry.bounds(ElementId("inside")))
        assertTrue(
            arrived.width > thumbnail.width * 3f,
            "The place was still ${arrived.width} wide after 48 ms; reduced motion keeps no journey.",
        )

        runOnUiThread { handle.run { handle.state().back(Weight.Heavy) } }
        mainClock.advanceTimeBy(48)
        waitForIdle()
        assertEquals(PlaceId("home"), handle.state().current.id, "The place was still on its way out.")
        assertEquals(1, handle.state().depth)
    }

    /** A screen another place covers is where it was and unseen, so it claims nothing. */
    @Test
    fun `a covered place's hero does not compete with the one on top`() = runComposeUiTest {
        val homeHero = Act.send("hero.home", SubjectId("a"), ElementId("sink.a"), emphasis = ActEmphasis.Heroic)
        val detailHero = Act.send("hero.detail", SubjectId("b"), ElementId("sink.b"), emphasis = ActEmphasis.Heroic)
        val homeAt = ElementId("hero.home.at")
        val detailAt = ElementId("hero.detail.at")
        val handle = Handle()
        val registry = host(handle) { place ->
            if (place.isRoot) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.size(80.dp).element(card))
                    Offer(homeHero, element = homeAt) { Box(Modifier.size(60.dp)) }
                }
            } else {
                Offer(detailHero, element = detailAt) { Box(Modifier.fillMaxSize()) }
            }
        }
        waitForIdle()
        assertEquals(ActEmphasis.Heroic, registry.resolvedEmphasis(homeHero), "Precondition: one hero is a hero.")
        assertTrue(registry.visible(homeAt))

        mainClock.autoAdvance = false
        runOnUiThread { handle.run { handle.state().enter(detail, Weight.Heavy) } }
        settle()

        assertFalse(registry.visible(homeAt), "A covered element must not read as visible.")
        assertTrue(registry.visible(detailAt))
        assertEquals(
            ActEmphasis.Heroic,
            registry.resolvedEmphasis(detailHero),
            "The covered screen's hero demoted the one the person is looking at.",
        )

        val frame = registry.auditFrame("detail")
        assertFalse(
            frame.elements.first { it.id == homeAt }.visible,
            "The audit must say what a person can see, not what is composed.",
        )
        assertEquals(0, frame.census.overcounted)
        assertEquals(1, frame.census.reachable, "Only the detail's act can be reached from here.")
    }

    @Test
    fun `the stack survives a save and restore, root and all`() {
        val root = Place.root("home")
        val second = Place.from("second", origin = ElementId("card.2"))
        val scope = CoroutineScope(Job())
        val saver = PlacesState.saver(root, scope)
        val original = PlacesState(root, scope).also {
            it.stack += detail
            it.stack += second
        }

        val restored = saver.roundTrip(original)

        assertEquals(listOf(root.id, detail.id, second.id), restored.stack.map { it.id })
        assertTrue(restored.stack.first().isRoot, "The root must come back as a root.")
        assertEquals(card, restored.stack[1].origin)
        assertEquals(SubjectId("photo.1"), restored.stack[1].subject)
        assertEquals(ElementId("card.2"), restored.stack[2].origin)
        assertNull(restored.stack[2].subject, "No subject must not come back as a blank one.")
        assertEquals(PlaceId("second"), restored.current.id)
    }

    @Test
    fun `a stack with nothing above the root saves to nothing and restores to the root`() {
        val root = Place.root("home")
        val scope = CoroutineScope(Job())
        val saver = PlacesState.saver(root, scope)

        val restored = saver.roundTrip(PlacesState(root, scope))

        assertEquals(listOf(root.id), restored.stack.map { it.id })
    }

    private fun <T, S : Any> Saver<T, S>.roundTrip(value: T): T {
        val saved = with(this) { SaverScope { true }.save(value) }
        return requireNotNull(restore(requireNotNull(saved) { "Nothing was saved." })) { "Nothing was restored." }
    }
}
