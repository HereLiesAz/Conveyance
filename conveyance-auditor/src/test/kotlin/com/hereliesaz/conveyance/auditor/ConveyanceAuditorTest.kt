package com.hereliesaz.conveyance.auditor

import com.hereliesaz.conveyance.ActId
import com.hereliesaz.conveyance.AuditElement
import com.hereliesaz.conveyance.AuditFrame
import com.hereliesaz.conveyance.Census
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Grade
import com.hereliesaz.conveyance.Viewport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The two-pass audit, driven by a judge that says exactly what a test tells it to.
 *
 * What is under test is everything around the model: that the first pass stays blind, that whatever
 * the model sends back is read faithfully or refused, and that an answer which skips elements does
 * not read as a better score.
 */
class ConveyanceAuditorTest {

    private val png = byteArrayOf(1, 2, 3)

    /** Replies in order, remembering what it was shown. */
    private class ScriptedJudge(private val replies: List<String>) : Judge {
        override val name = "scripted/judge"
        val calls = mutableListOf<Pair<ByteArray?, String>>()

        override fun look(png: ByteArray?, prompt: String): String {
            calls += png to prompt
            return replies.getOrElse(calls.size - 1) { error("The audit asked for a reply it should not need.") }
        }
    }

    private class FailingJudge(private val failure: JudgeFailure) : Judge {
        override val name = "failing/judge"
        override fun look(png: ByteArray?, prompt: String): String = throw failure
    }

    private fun element(id: String, act: String? = id, visible: Boolean = true, consequence: String? = null) =
        AuditElement(
            id = ElementId(id), left = 0f, top = 0f, width = 10f, height = 10f, visible = visible,
            act = act?.let(::ActId), consequence = consequence,
        )

    private fun frame(vararg elements: AuditElement, viewport: Viewport? = null) = AuditFrame(
        surface = "gallery",
        census = Census(0, 0, 0, 0, 0, 0),
        elements = elements.toList(),
        viewport = viewport,
    )

    private val predictions =
        """{"predictions":[{"where":"top left","expectation":"saves it","certain":true}],""" +
            """"missing":["is it permanent"]}"""

    private fun verdicts(vararg rows: String) = """{"verdicts":[${rows.joinToString(",")}],"omissions":[]}"""

    private fun row(element: String, grade: String) =
        """{"element":"$element","grade":"$grade","predicted":"p","actual":"a","note":"n"}"""

    private fun audit(first: String, second: String, frame: AuditFrame) =
        ConveyanceAuditor(ScriptedJudge(listOf(first, second))).audit(png, frame)

    // --- reading the reply -------------------------------------------------------------------

    /** The most common fence a model uses, and the one that used to turn every reply into `{}`. */
    @Test
    fun `a json fenced reply is read, not emptied`() {
        val report = audit(
            "```json\n$predictions\n```",
            "```json\n${verdicts(row("save", "Right"))}\n```",
            frame(element("save")),
        )

        assertEquals(1, report.verdicts.size)
        assertEquals(Grade.Right, report.verdicts.single().grade)
        assertEquals(1f, report.predictable)
    }

    @Test
    fun `a bare fence, an unfenced reply and a reply wrapped in prose are all read`() {
        val replies = listOf(
            "```\n${verdicts(row("save", "Right"))}\n```",
            verdicts(row("save", "Right")),
            "Here is my grading:\n${verdicts(row("save", "Right"))}\nHope that helps.",
            "```json\n${verdicts(row("save", "Right"))}",
        )
        replies.forEach { second ->
            val report = audit(predictions, second, frame(element("save")))
            assertEquals(1, report.right, second)
        }
    }

    @Test
    fun `a reply with nothing readable fails instead of reporting that nothing was wrong`() {
        listOf("", "   ", "I am sorry, I cannot help with that.", "{not json at all}", "[1, 2]").forEach { reply ->
            assertFailsWith<JudgeUnreadable>("first pass: \"$reply\"") {
                audit(reply, verdicts(), frame(element("save")))
            }
            assertFailsWith<JudgeUnreadable>("second pass: \"$reply\"") {
                audit(predictions, reply, frame(element("save")))
            }
        }
    }

    @Test
    fun `an empty object is not an answer`() {
        assertFailsWith<JudgeUnreadable> { audit("{}", verdicts(), frame()) }
        assertFailsWith<JudgeUnreadable> { audit(predictions, "{}", frame()) }
        assertFailsWith<JudgeUnreadable> { audit(predictions, """{"omissions":[]}""", frame()) }
    }

    @Test
    fun `a list that is not a list is refused`() {
        assertFailsWith<JudgeUnreadable> { audit(predictions, """{"verdicts":"none"}""", frame()) }
    }

    @Test
    fun `a screen with nothing on it may honestly predict and grade nothing`() {
        val report = audit("""{"predictions":[],"missing":[]}""", """{"verdicts":[],"omissions":[]}""", frame())

        assertTrue(report.verdicts.isEmpty())
        assertNull(report.predictable)
    }

    // --- grades ------------------------------------------------------------------------------

    @Test
    fun `grades are read however they are capitalised or spaced`() {
        val report = audit(
            predictions,
            verdicts(
                row("a", "WRONG"), row("b", "wrong"), row("c", "no idea"), row("d", "NO_IDEA"),
                row("e", "Right."), row("f", "Right"),
            ),
            frame(),
        )

        assertEquals(2, report.wrong)
        assertEquals(2, report.misleading, "A shouted Wrong is still wrong.")
        assertEquals(2, report.noIdea)
        assertEquals(2, report.right)
    }

    /** A grade that is not one of the three used to become the mildest, which hid a judge off format. */
    @Test
    fun `a grade that is not a grade is refused rather than softened`() {
        val failure = assertFailsWith<JudgeUnreadable> {
            audit(predictions, verdicts(row("a", "Maybe")), frame())
        }
        assertTrue(failure.message!!.contains("Maybe"), failure.message)
    }

    @Test
    fun `a json null is nothing, not the word null`() {
        val report = audit(
            predictions,
            """{"verdicts":[{"element":null,"grade":"Right","predicted":null,"actual":"a","note":null}],""" +
                """"omissions":[null,"x"]}""",
            frame(),
        )

        val verdict = report.verdicts.single()
        assertNull(verdict.element)
        assertEquals("", verdict.predicted)
        assertEquals("", verdict.note)
        assertEquals(listOf("x"), report.omissions)
    }

    @Test
    fun `omissions are carried and the judge is recorded`() {
        val report = audit(
            predictions,
            """{"verdicts":[],"omissions":["Deleting is permanent and nothing says so."]}""",
            frame(),
        )

        assertEquals(listOf("Deleting is permanent and nothing says so."), report.omissions)
        assertEquals("scripted/judge", report.judge)
        assertEquals("gallery", report.surface)
    }

    // --- coverage ----------------------------------------------------------------------------

    /** One verdict for ten elements used to score 1.0. */
    @Test
    fun `an element the judge skipped counts as unmentioned instead of vanishing`() {
        val report = audit(
            predictions,
            verdicts(row("a", "Right")),
            frame(element("a"), element("b", consequence = "deletes the album"), element("c")),
        )

        assertEquals(3, report.verdicts.size)
        assertEquals(1, report.right)
        assertEquals(2, report.noIdea)
        assertEquals(1f / 3f, report.predictable)
        assertEquals(listOf(ElementId("b"), ElementId("c")), report.ungraded)
        val skipped = report.verdicts.single { it.element == ElementId("b") }
        assertEquals(Grade.NoIdea, skipped.grade)
        assertEquals("deletes the album", skipped.actual)
        assertTrue(skipped.note.contains("no verdict"), skipped.note)
    }

    @Test
    fun `only visible elements that offer an act need a verdict`() {
        val report = audit(
            predictions,
            verdicts(row("a", "Right")),
            frame(
                element("a"),
                element("label", act = null),
                element("hidden", visible = false),
            ),
        )

        assertEquals(1, report.verdicts.size)
        assertTrue(report.ungraded.isEmpty())
    }

    @Test
    fun `a fully graded surface has nothing ungraded`() {
        val report = audit(
            predictions,
            verdicts(row("a", "Right"), row("b", "Wrong")),
            frame(element("a"), element("b")),
        )

        assertTrue(report.ungraded.isEmpty())
        assertEquals(2, report.verdicts.size)
        assertEquals("gallery [scripted/judge]: 1 right, 1 wrong, 0 no idea; 0 omissions", report.toString())
    }

    // --- the naive viewer --------------------------------------------------------------------

    @Test
    fun `the first pass sees the picture and nothing about the product`() {
        val judge = ScriptedJudge(listOf(predictions, verdicts()))
        val secret = frame(element("zz.secret.button", act = "zz.secret.act", consequence = "wires the money"))

        ConveyanceAuditor(judge).audit(png, secret)

        assertEquals(2, judge.calls.size)
        val (image, prompt) = judge.calls[0]
        assertNotNull(image)
        assertTrue(image.contentEquals(png))
        assertFalse(prompt.contains("zz.secret"), "The viewer must not be able to read the code.")
        assertFalse(prompt.contains("wires the money"))
        assertFalse(prompt.contains("WHAT IS TRUE"))
    }

    @Test
    fun `the truth arrives only on the second pass, without the picture, beside what was already said`() {
        val judge = ScriptedJudge(listOf(predictions, verdicts()))
        val secret = frame(element("zz.secret.button", act = "zz.secret.act", consequence = "wires the money"))

        ConveyanceAuditor(judge).audit(png, secret)

        val (image, prompt) = judge.calls[1]
        assertNull(image, "The grader weighs a committed answer; showing it the screen invites its own opinion.")
        assertTrue(prompt.contains("zz.secret.button"))
        assertTrue(prompt.contains("wires the money"))
        assertTrue(prompt.contains("saves it"), "What the viewer predicted travels to the grader.")
        assertTrue(prompt.contains("is it permanent"), "So does what the viewer wished they knew.")
        assertTrue(prompt.indexOf("WHAT THEY SAID") < prompt.indexOf("WHAT IS TRUE"))
    }

    @Test
    fun `the viewport travels with the truth so a position can be placed`() {
        val judge = ScriptedJudge(listOf(predictions, verdicts()))

        ConveyanceAuditor(judge).audit(png, frame(element("a"), viewport = Viewport(412f, 915f)))

        val prompt = judge.calls[1].second
        assertTrue(prompt.contains("\"viewport\":{\"width\":412.0,\"height\":915.0}"), prompt)
    }

    @Test
    fun `a frame with no viewport says so rather than inventing one`() {
        val judge = ScriptedJudge(listOf(predictions, verdicts()))

        ConveyanceAuditor(judge).audit(png, frame(element("a")))

        assertTrue(judge.calls[1].second.contains("\"viewport\":null"), judge.calls[1].second)
    }

    // --- failure -----------------------------------------------------------------------------

    @Test
    fun `an unreachable judge stops the audit`() {
        val failure = assertFailsWith<JudgeUnreachable> {
            ConveyanceAuditor(FailingJudge(JudgeUnreachable("nobody home"))).audit(png, frame())
        }
        assertEquals("nobody home", failure.message)
    }

    @Test
    fun `a rejected key stops the audit and keeps its status`() {
        val failure = assertFailsWith<JudgeRejected> {
            ConveyanceAuditor(FailingJudge(JudgeRejected(401, "key not accepted"))).audit(png, frame())
        }
        assertEquals(401, failure.status)
    }

    @Test
    fun `a judge that dies on the grading pass does not leave a half report`() {
        val judge = object : Judge {
            override val name = "dies/second"
            private var calls = 0
            override fun look(png: ByteArray?, prompt: String): String =
                if (++calls == 1) predictions else throw JudgeUnreachable("went away")
        }

        assertFailsWith<JudgeUnreachable> { ConveyanceAuditor(judge).audit(png, frame(element("a"))) }
    }
}
