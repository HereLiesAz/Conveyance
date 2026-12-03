package com.hereliesaz.conveyance.auditor

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.hereliesaz.conveyance.AuditFrame
import com.hereliesaz.conveyance.AuditReport
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Grade
import com.hereliesaz.conveyance.Prediction
import com.hereliesaz.conveyance.Verdict

/**
 * Runs the two rules no structural check can settle.
 *
 * *The reader can tell beforehand what each will do* needs a reader, and *not omit necessary
 * details* needs someone to notice what is missing. Both were written off as human-only work. They
 * are not — they are work for a viewer who has never seen the product, and that is something this
 * framework can arrange on demand.
 *
 * **The viewer is kept naive, deliberately and structurally.** The first pass receives the rendered
 * image and nothing else: no element names, no act identifiers, no source, no [AuditFrame]. The
 * moment it can read the code it stops predicting and starts reciting, and the measurement becomes
 * worthless. The truth is held back and used only in the second pass, to grade what the first pass
 * already committed to.
 *
 * That separation is the whole design. Everything else here is plumbing.
 */
class ConveyanceAuditor(
    /**
     * Who does the looking.
     *
     * Defaults to whatever this machine can reach, which with nothing configured is a model running
     * locally and no key at all. The judge's identity is recorded on the report, because a verdict
     * from a small local model and a verdict from a frontier one are not the same evidence and
     * should never be filed as though they were.
     */
    private val judge: Judge = Judges.detect(),
) {
    private val json = ObjectMapper().registerKotlinModule()

    /**
     * Show [png] to a viewer who has never seen it, then grade what they said against [frame].
     *
     * @param png the rendered surface, exactly as a person would see it.
     * @param frame what is actually true, which the viewer never sees.
     */
    fun audit(png: ByteArray, frame: AuditFrame): AuditReport {
        val naive = predict(png)
        return grade(naive, frame)
    }

    /**
     * What the naive viewer said, in their own words, before the truth arrives: what they expect
     * ([Naive.predictions]) and what they'd want to know before touching anything
     * ([Naive.missing]). Kept as one pass-one result rather than two calls, since both come out of
     * the same single, truth-blind look at [png].
     */
    private data class Naive(val predictions: List<Prediction>, val missing: List<String>)

    /** Pass one. Pixels in, expectations out. Nothing else crosses this boundary. */
    private fun predict(png: ByteArray): Naive {
        val node = readObject(judge.look(png, PREDICT), "the prediction pass")
        val predictions = listAt(node, "predictions", "the prediction pass", required = true).map { prediction ->
            Prediction(
                where = text(prediction, "where"),
                expectation = text(prediction, "expectation"),
                certain = prediction.path("certain").asBoolean(false),
            )
        }
        val missing = listAt(node, "missing", "the prediction pass", required = false).map { text(it) }
        return Naive(predictions, missing)
    }

    /** Pass two. The truth arrives only now, and only to judge an answer already given. */
    private fun grade(naive: Naive, frame: AuditFrame): AuditReport {
        val truth = json.writeValueAsString(frame)
        val guesses = json.writeValueAsString(naive.predictions)
        val wished = json.writeValueAsString(naive.missing)
        // No image on this pass. The grader is weighing an answer already committed to, and showing
        // it the screen would only invite it to form its own opinion and mark against that.
        val reply = judge.look(
            null,
            "$GRADE\n\nWHAT THEY SAID:\n$guesses\n\n" +
                "WHAT THEY SAID THEY WISHED THEY KNEW:\n$wished\n\nWHAT IS TRUE:\n$truth",
        )
        val parsed = readObject(reply, "the grading pass")
        val graded = listAt(parsed, "verdicts", "the grading pass", required = true).map { node ->
            Verdict(
                element = text(node, "element").takeIf { it.isNotBlank() }?.let(::ElementId),
                grade = gradeOf(text(node, "grade")),
                predicted = text(node, "predicted"),
                actual = text(node, "actual"),
                note = text(node, "note"),
            )
        }
        val omissions = listAt(parsed, "omissions", "the grading pass", required = false)
            .map { text(it) }
            .filter { it.isNotBlank() }

        // The grading prompt tells the judge to give an element nobody mentioned a NoIdea verdict.
        // A prompt is a request, so the same rule is enforced here: an element offering an act that
        // the judge skipped is counted as unmentioned instead of vanishing from the denominator,
        // and is listed apart so a skipped element is not mistaken for a viewer who said "no idea".
        val spokenFor = graded.mapNotNull { it.element }.toSet()
        val skipped = frame.elements.filter { it.visible && it.act != null && it.id !in spokenFor }
        val verdicts = graded + skipped.map { element ->
            Verdict(
                element = element.id,
                grade = Grade.NoIdea,
                predicted = "",
                actual = element.consequence ?: "offers ${element.act?.value}",
                note = "The judge returned no verdict for this element, so it counts as unmentioned.",
            )
        }
        return AuditReport(frame.surface, verdicts, omissions, judge.name, skipped.map { it.id })
    }

    /**
     * The JSON object in a judge's reply.
     *
     * Models fence their JSON more often than not, and put a sentence before or after it often
     * enough, so a fenced block is taken when there is one and the outermost braces otherwise.
     * Whatever cannot be read as an object is a [JudgeUnreadable], never an empty one: an empty
     * object here would read as "the judge found nothing", which is the opposite of "the judge said
     * nothing usable".
     */
    private fun readObject(reply: String, pass: String): JsonNode {
        val fenced = FENCE.find(reply)?.groupValues?.get(1)
        var failure: JsonProcessingException? = null
        for (candidate in listOfNotNull(fenced, reply)) {
            val start = candidate.indexOf('{')
            val end = candidate.lastIndexOf('}')
            if (start < 0 || end <= start) continue
            try {
                val node = json.readTree(candidate.substring(start, end + 1))
                if (node.isObject) return node
            } catch (malformed: JsonProcessingException) {
                failure = malformed
            }
        }
        throw JudgeUnreadable(
            "${judge.name} sent no JSON object in $pass: \"${reply.trim().take(SAMPLE_CHARS)}\"",
            failure,
        )
    }

    /** The list under [field], which must be there if [required]; anything else is a [JudgeUnreadable]. */
    private fun listAt(node: JsonNode, field: String, pass: String, required: Boolean): List<JsonNode> {
        val list = node.path(field)
        return when {
            list.isArray -> list.toList()
            list.isMissingNode || list.isNull -> if (required) {
                throw JudgeUnreadable("${judge.name} left \"$field\" out of $pass: $node")
            } else {
                emptyList()
            }
            else -> throw JudgeUnreadable(
                "${judge.name} sent \"$field\" in $pass as something other than a list: $node",
            )
        }
    }

    /** A field's text, with a JSON null or an absent field read as nothing rather than as the word "null". */
    private fun text(node: JsonNode, field: String): String = text(node.path(field))

    private fun text(node: JsonNode): String = if (node.isMissingNode || node.isNull) "" else node.asText()

    /**
     * A grade, however it was capitalised or spaced. Anything that is not one of the three is not
     * quietly turned into the mildest: that would hide a judge that is not following the format.
     */
    private fun gradeOf(raw: String): Grade {
        val squashed = raw.filter { it.isLetter() }
        return Grade.entries.firstOrNull { it.name.equals(squashed, ignoreCase = true) }
            ?: throw JudgeUnreadable(
                "${judge.name} graded with \"$raw\", which is none of ${Grade.entries.joinToString("/")}",
            )
    }

    private companion object {
        /** A fenced block, with or without a language tag; lazy so it ends at the first closing fence. */
        val FENCE = Regex("```[A-Za-z0-9_-]*[ \\t]*\\r?\\n?(.*?)```", RegexOption.DOT_MATCHES_ALL)

        const val SAMPLE_CHARS = 200

        val PREDICT = """
            You have never seen this application before. You are looking at one screen of it.

            Point at everything you believe you can interact with. For each one, say where it is in
            your own words, what you expect will happen if you touch it, and whether you are
            actually sure or just guessing.

            Then, separately: is there anything you would want to know before touching any of these
            that this screen does not tell you? Cost, permanence, whether it can be undone, what it
            will affect. Only list what is genuinely missing from what you can see.

            Guess honestly. If you cannot tell what something does, say so -- that is a useful
            answer and pretending otherwise is not.

            Reply with JSON only:
            {"predictions":[{"where":"...","expectation":"...","certain":true|false}],
             "missing":["..."]}
        """.trimIndent()

        val GRADE = """
            Below are one person's predictions about a screen they had never seen, and then the
            truth about what that screen actually does. They did not have the truth when they
            answered.

            Grade each prediction against the truth:
              Right  - they expected substantially what actually happens.
              Wrong  - they expected something that does not happen. Confident and wrong is the
                       worst case: the interface actively misled them.
              NoIdea - they said they could not tell.

            Match predictions to elements by position and description. If the truth gives a
            viewport, every element's left, top, width and height are in its units, so a
            description such as "top left" can be placed on the element it points at. An element in the truth that
            nobody predicted at all is a Verdict with grade NoIdea and a note saying it went
            unmentioned.

            Then list omissions: anything in the truth that a person would need before acting and
            that the screen does not convey. An act that is Heavy or not reversible, where nothing
            visible says so, is always an omission. You will also see what they said, unprompted
            and before seeing any of this, that they wished they'd known -- fold whichever of
            those turn out to genuinely be true, per what is actually true, into the omissions
            list too; discard the rest.

            Reply with JSON only:
            {"verdicts":[{"element":"...","grade":"Right|Wrong|NoIdea","predicted":"...",
                          "actual":"...","note":"..."}],
             "omissions":["..."]}
        """.trimIndent()
    }
}
