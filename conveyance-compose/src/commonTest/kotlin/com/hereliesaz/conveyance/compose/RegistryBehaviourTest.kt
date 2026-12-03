package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Employment
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Job
import com.hereliesaz.conveyance.Practice
import com.hereliesaz.conveyance.SubjectId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * What the registry reports once callers start rebuilding their Acts, tokens and declarations as
 * their own state changes, which is every real screen.
 */
@OptIn(ExperimentalTestApi::class)
class RegistryBehaviourTest {

    private val invoice = SubjectId("invoice.41")
    private val button = ElementId("send.button")
    private val field = ElementId("recipient.field")
    private val avatar = ElementId("recipient.avatar")

    /** Callers rebuild their Acts; a registry that kept the first one would report a screen that no longer exists. */
    @Test
    fun `the registry reports the act the screen is showing now`() = runComposeUiTest {
        val registry = ElementRegistry()
        val elsewhere = ElementId("sink.b")
        var retargeted by mutableStateOf(false)

        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                val send = Act.send(
                    "invoice.send", invoice, if (retargeted) elsewhere else avatar,
                    requires = listOf(Gate("g", livesAt = if (retargeted) avatar else field) { true }),
                )
                Offer(send, element = button) { Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        assertEquals(avatar, registry.offering(button)?.consequence?.target)
        assertEquals(setOf(field), registry.gateAddresses)

        retargeted = true
        waitForIdle()

        assertEquals(elsewhere, registry.offering(button)?.consequence?.target, "The registry kept the first Act.")
        assertEquals(setOf(avatar), registry.gateAddresses, "The gate's address is the one the screen now has.")
        assertEquals(elsewhere, registry.auditFrame("s").elements.first { it.id == button }.target)
    }

    @Test
    fun `a gate that has opened is no longer reported as blocking`() = runComposeUiTest {
        val registry = ElementRegistry()
        var chosen by mutableStateOf(false)

        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                // Captured by value, as callers commonly do: only a rebuilt Act sees the change.
                val open = chosen
                val send = Act.send(
                    "invoice.send", invoice, avatar,
                    requires = listOf(Gate("recipient.chosen", livesAt = field) { open }),
                )
                Offer(send, element = button) { Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()
        assertTrue(registry.auditFrame("s").elements.first { it.id == button }.blocked)

        chosen = true
        waitForIdle()

        assertFalse(
            registry.auditFrame("s").elements.first { it.id == button }.blocked,
            "The audit reported a blocker that opened.",
        )
    }

    /** Declarations change without the element moving; its placement must not be thrown away for it. */
    @Test
    fun `changing an element's declaration keeps its placement`() = runComposeUiTest {
        val registry = ElementRegistry()
        val id = ElementId("ornament")
        var ornamental by mutableStateOf(false)

        setContent {
            CompositionLocalProvider(LocalElements provides registry) {
                Box(
                    Modifier.size(40.dp).element(
                        id,
                        employment = if (ornamental) Employment.Ambient else null,
                    ),
                )
            }
        }
        waitForIdle()
        val before = assertNotNull(registry.bounds(id))
        assertEquals(0, registry.census().ambient)

        ornamental = true
        waitForIdle()

        assertTrue(registry.resolves(id), "The element lost its address when only its declaration changed.")
        assertEquals(before, registry.bounds(id))
        assertEquals(1, registry.census().ambient, "The new declaration was not seen.")
    }

    @Test
    fun `an element that offers an act is counted once`() = runComposeUiTest {
        val registry = ElementRegistry()
        val title = ElementId("title")
        val send = Act.send("invoice.send", invoice, avatar)

        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                Column {
                    // Offers an act and also identifies itself through a token: two true things, one element.
                    Offer(send, element = button) { Box(Modifier.size(40.dp)) }
                    Box(
                        Modifier.size(40.dp).element(
                            title,
                            employment = Employment.Working(Job.Report, Job.Identify, Job.Locate, Job.Group),
                        ),
                    )
                }
            }
        }
        waitForIdle()

        val census = registry.census()
        assertEquals(0, census.overcounted, "An element was counted as two things: $census")
        assertEquals(1, census.inviting)
        assertEquals(1, census.content)
        assertEquals(2, census.elements)
    }

    @Test
    fun `the frame says how large the surface is`() = runComposeUiTest {
        val registry = ElementRegistry()
        setContent {
            CompositionLocalProvider(LocalElements provides registry) {
                Box(Modifier.size(40.dp).element(field))
            }
        }
        waitForIdle()

        val viewport = assertNotNull(registry.auditFrame("s").viewport, "Bounds without a surface cannot be placed.")
        assertTrue(viewport.width >= 40f && viewport.height >= 40f)
        assertEquals(registry.viewport, viewport)
    }

    @Test
    fun `a second escort to the same element is a new arrival`() = runComposeUiTest {
        val registry = ElementRegistry()
        var coroutines: CoroutineScope? = null
        setContent {
            CompositionLocalProvider(LocalElements provides registry) {
                coroutines = rememberCoroutineScope()
                Box(Modifier.size(40.dp).element(field))
            }
        }
        waitForIdle()

        runOnUiThread { requireNotNull(coroutines).launch { registry.escortTo(field) } }
        waitForIdle()
        val first = registry.articulationTick
        runOnUiThread { requireNotNull(coroutines).launch { registry.escortTo(field) } }
        waitForIdle()

        assertEquals(field, registry.articulating)
        assertTrue(
            registry.articulationTick > first,
            "The second arrival was indistinguishable from the first, so nothing could say it again.",
        )
    }

    @Test
    fun `an element another act points at receives, and one a gate lives at locates`() = runComposeUiTest {
        val registry = ElementRegistry()
        val gate = Gate("recipient.chosen", livesAt = field) { false }
        val send = Act.send("invoice.send", invoice, avatar, requires = listOf(gate))

        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                Column {
                    Offer(send, element = button) { Box(Modifier.size(40.dp)) }
                    Box(Modifier.size(40.dp).element(field))
                    Box(Modifier.size(40.dp).element(avatar))
                }
            }
        }
        waitForIdle()

        assertTrue(Job.Locate in registry.jobsOf(field))
        assertTrue(Job.Receive in registry.jobsOf(avatar))
        assertTrue(Job.Invite in registry.jobsOf(button))
    }
}
