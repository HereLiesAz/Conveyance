package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Form
import com.hereliesaz.conveyance.FormField
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Job
import com.hereliesaz.conveyance.Label
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Practice
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.SubjectId
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The visual surface carries no text, so the words are generated from the model for the audience
 * that cannot see the motion. These read the semantics tree, which is what a screen reader reads.
 */
@OptIn(ExperimentalTestApi::class)
class AccessibilityTest {

    private val invoice = SubjectId("invoice.41")
    private val avatar = ElementId("recipient.avatar")
    private val field = ElementId("recipient.field")

    private fun SemanticsNodeInteraction.said(): String? =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    private fun SemanticsNodeInteraction.live(): LiveRegionMode? =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)

    @Test
    fun `an offer is a button that says what it does and what state it is in`() = runComposeUiTest {
        val send = Act.send("invoice.send", invoice, avatar)
        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry(), LocalPractice provides Practice()) {
                Offer(send, Modifier.testTag("send")) { Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()

        val node = onNodeWithTag("send")
        val config = node.fetchSemanticsNode().config
        assertEquals(Role.Button, config[SemanticsProperties.Role])
        assertEquals("Ready", node.said())
        assertEquals("Send invoice.41", config[SemanticsActions.OnClick].label)
        assertNull(node.live(), "A resting state is not an event; announcing it on every recomposition is noise.")
    }

    @Test
    fun `a blocked offer says what it is waiting for`() = runComposeUiTest {
        val gate = Gate("recipient.chosen", livesAt = field) { false }
        val send = Act.send("invoice.send", invoice, avatar, requires = listOf(gate))
        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry(), LocalPractice provides Practice()) {
                Offer(send, Modifier.testTag("send")) { Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()

        assertEquals("Unavailable, needs recipient.chosen", onNodeWithTag("send").said())
    }

    @Test
    fun `a product names the model's ids and chooses the words`() = runComposeUiTest {
        val words = object : ConveyanceWords() {
            override fun name(id: String): String = when (id) {
                "invoice.41" -> "the March invoice"
                "recipient.chosen" -> "a recipient"
                else -> id
            }

            override fun blocked(gate: String): String = "Necesita $gate"
        }
        val gate = Gate("recipient.chosen", livesAt = field) { false }
        val send = Act.send("invoice.send", invoice, avatar, requires = listOf(gate))
        setContent {
            CompositionLocalProvider(
                LocalElements provides ElementRegistry(),
                LocalPractice provides Practice(),
                LocalConveyanceWords provides words,
            ) {
                Offer(send, Modifier.testTag("send")) { Box(Modifier.size(40.dp)) }
            }
        }
        waitForIdle()

        val node = onNodeWithTag("send")
        assertEquals("Necesita a recipient", node.said(), "The gate's id was spoken instead of its name.")
        assertEquals(
            "Send the March invoice",
            node.fetchSemanticsNode().config[SemanticsActions.OnClick].label,
        )
    }

    @Test
    fun `work in flight, its result and its refusal are announced`() = runComposeUiTest {
        val working = Act.send("invoice.send", invoice, avatar) { awaitCancellation() }
        val failing = Act.send("invoice.resend", invoice, avatar) { Outcome.Failed(Refusal.Unreachable) }
        val done = Act.send("invoice.archive", invoice, avatar)
        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry(), LocalPractice provides Practice()) {
                Column {
                    Offer(working, Modifier.testTag("working")) { Box(Modifier.size(40.dp)) }
                    Offer(failing, Modifier.testTag("failing")) { Box(Modifier.size(40.dp)) }
                    Offer(done, Modifier.testTag("done")) { Box(Modifier.size(40.dp)) }
                }
            }
        }
        waitForIdle()

        listOf("working", "failing", "done").forEach { tag ->
            onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        }
        waitForIdle()

        assertEquals("Working", onNodeWithTag("working").said())
        assertEquals(LiveRegionMode.Polite, onNodeWithTag("working").live())
        assertEquals("Done", onNodeWithTag("done").said())
        assertEquals(LiveRegionMode.Polite, onNodeWithTag("done").live())
        val refusal = onNodeWithTag("failing").said().orEmpty()
        assertTrue(refusal.startsWith("Failed, could not be reached"), "The refusal was not spoken: '$refusal'.")
        assertEquals(LiveRegionMode.Polite, onNodeWithTag("failing").live())
    }

    @Test
    fun `the element an escort reaches says why the person is there`() = runComposeUiTest {
        val gate = Gate("recipient.chosen", livesAt = field) { false }
        val send = Act.send("invoice.send", invoice, avatar, requires = listOf(gate))
        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry(), LocalPractice provides Practice()) {
                Column {
                    Offer(send, Modifier.testTag("send")) { Box(Modifier.size(40.dp)) }
                    Box(Modifier.size(40.dp).testTag("field").element(field))
                }
            }
        }
        waitForIdle()
        assertNull(onNodeWithTag("field").said(), "Precondition: nobody has been escorted yet.")

        onNodeWithTag("send").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()

        assertEquals(ConveySpeech.ESCORTED, onNodeWithTag("field").said())
        assertEquals(LiveRegionMode.Polite, onNodeWithTag("field").live())
    }

    @Test
    fun `a form reports its completion as a progress value`() = runComposeUiTest {
        val name = FormField(ElementId("form.name"), Label("Name"))
        val email = FormField(ElementId("form.email"), Label("Email"))
        val signup = Form(ElementId("form.signup"), listOf(name, email))
        lateinit var state: FormState

        setContent {
            CompositionLocalProvider(LocalElements provides ElementRegistry()) {
                state = rememberFormState(signup)
                Box(Modifier.size(40.dp).testTag("form").form(signup, state))
            }
        }
        waitForIdle()
        assertEquals(ProgressBarRangeInfo(0f, 0f..1f), progress())
        assertEquals("2 required left", onNodeWithTag("form").said())

        state.mark(name.id)
        waitForIdle()
        assertEquals(ProgressBarRangeInfo(0.5f, 0f..1f), progress())
        assertEquals("1 required left", onNodeWithTag("form").said())

        state.mark(email.id)
        waitForIdle()
        assertEquals("Complete", onNodeWithTag("form").said())
    }

    private fun androidx.compose.ui.test.ComposeUiTest.progress(): ProgressBarRangeInfo =
        onNodeWithTag("form").fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]

    @Test
    fun `a form of several fields is credited the jobs a group does, with nothing declared`() = runComposeUiTest {
        val registry = ElementRegistry()
        val name = FormField(ElementId("form.name"), Label("Name"))
        val email = FormField(ElementId("form.email"), Label("Email"))
        val signup = Form(ElementId("form.signup"), listOf(name, email))
        val single = Form(ElementId("form.single"), listOf(name))

        setContent {
            CompositionLocalProvider(LocalElements provides registry) {
                Column {
                    Box(Modifier.size(40.dp).form(signup, rememberFormState(signup)))
                    Box(Modifier.size(40.dp).form(single, rememberFormState(single)))
                }
            }
        }
        waitForIdle()

        assertEquals(
            setOf(Job.Report, Job.Group, Job.Progress, Job.Confirm),
            registry.jobsOf(signup.id),
        )
        assertEquals(emptySet(), registry.jobsOf(single.id), "One field is not a group.")
        assertEquals(0, registry.census().overcounted)
    }
}
