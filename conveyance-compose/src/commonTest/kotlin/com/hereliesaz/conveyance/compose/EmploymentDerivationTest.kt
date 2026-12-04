package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.Audit
import com.hereliesaz.conveyance.Conscience
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Job
import com.hereliesaz.conveyance.Practice
import com.hereliesaz.conveyance.SubjectId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * `foundation.derive`: a job the framework can see is credited without being typed, and the
 * developer declares only the rest.
 */
@OptIn(ExperimentalTestApi::class)
class EmploymentDerivationTest {

    private val invoice = SubjectId("invoice.41")
    private val avatar = ElementId("recipient.avatar")
    private val field = ElementId("recipient.field")
    private val button = ElementId("invoice.send.button")

    private fun ElementRegistry.idle(id: ElementId): Boolean =
        Conscience.audit(auditFrame("test")).any { it.audit == Audit.IdleWorker && id.value in it.because }

    @Test
    fun `an offer is credited with the jobs its scope makes it do`() = runComposeUiTest {
        val registry = ElementRegistry()
        val send = Act.send("invoice.send", invoice, avatar)
        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                Offer(send, element = button) { Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()

        assertEquals(
            setOf(Job.Invite, Job.Identify, Job.Report, Job.Progress, Job.Confirm),
            registry.jobsOf(button),
        )
        assertFalse(registry.idle(button), "A bare Offer does five jobs and is not idle.")
    }

    @Test
    fun `an element declares only what the graph cannot see`() = runComposeUiTest {
        val registry = ElementRegistry()
        val gate = Gate("recipient.chosen", livesAt = field) { false }
        val send = Act.send("invoice.send", invoice, avatar, requires = listOf(gate))
        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                Column {
                    Offer(send, element = button) { Box(Modifier.size(40.dp)) }
                    // Invite and Locate are derived from the gate living here; two more are declared.
                    Box(Modifier.size(40.dp).element(field, jobs = setOf(Job.Report, Job.Warn)))
                }
            }
        }
        waitForIdle()

        assertEquals(setOf(Job.Invite, Job.Locate, Job.Report, Job.Warn), registry.jobsOf(field))
        assertFalse(registry.idle(field), "Two declared and two derived jobs are four.")
    }

    @Test
    fun `declaring a derivable job credits nothing`() = runComposeUiTest {
        val registry = ElementRegistry()
        setContent {
            CompositionLocalProvider(LocalElements provides registry, LocalPractice provides Practice()) {
                Box(
                    Modifier.size(40.dp).element(
                        field,
                        jobs = setOf(Job.Invite, Job.Locate, Job.Identify, Job.Receive, Job.Report),
                    ),
                )
            }
        }
        waitForIdle()

        assertEquals(setOf(Job.Report), registry.jobsOf(field))
        assertTrue(registry.idle(field), "Typing the derivable jobs must not pass the four-job check.")
    }
}
