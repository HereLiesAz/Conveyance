package com.hereliesaz.conveyance.auditor

import com.fasterxml.jackson.databind.ObjectMapper
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The wire, verified without a model.
 *
 * A stub server proves the request shape and the response parsing, which is the part that breaks
 * silently. Whether a given model gives a good answer is a separate question and not one a unit
 * test can settle.
 */
class JudgeTest {

    private val json = ObjectMapper()

    /** What the stub saw: the body and the authorization header, as the last request carried them. */
    private class Seen {
        var body = ""
        var authorization: String? = "unset"
    }

    private fun serving(status: Int = 200, reply: String, seen: Seen = Seen()): HttpServer =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v1/chat/completions") { exchange ->
                seen.body = exchange.requestBody.readBytes().decodeToString()
                seen.authorization = exchange.requestHeaders.getFirst("authorization")
                val bytes = reply.toByteArray()
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }

    private fun HttpServer.url() = "http://127.0.0.1:${address.port}/v1"

    private fun completion(text: String) =
        """{"choices":[{"message":{"role":"assistant","content":${json.writeValueAsString(text)}}}]}"""

    private fun <T> HttpServer.use(block: (HttpServer) -> T): T = try {
        block(this)
    } finally {
        stop(0)
    }

    @Test
    fun `an image is sent as a data url and the reply is read back`() {
        val seen = Seen()
        serving(reply = completion("looks like a button"), seen = seen).use { server ->
            val judge = OpenAiCompatibleJudge("stub", server.url(), "test-model", apiKey = null)

            assertEquals("looks like a button", judge.look(byteArrayOf(1, 2, 3), "what is this"))
        }

        val body = json.readTree(seen.body)
        assertEquals("test-model", body.path("model").asText())
        val content = body.path("messages").first().path("content")
        assertEquals("image_url", content[0].path("type").asText())
        assertTrue(
            content[0].path("image_url").path("url").asText().startsWith("data:image/png;base64,"),
            "The image must go as a data URL; a bare base64 string is silently ignored.",
        )
        assertEquals("what is this", content[1].path("text").asText())
    }

    @Test
    fun `a text only look sends no image`() {
        val seen = Seen()
        serving(reply = completion("ok"), seen = seen).use { server ->
            OpenAiCompatibleJudge("stub", server.url(), "m", null).look(null, "weigh this")
        }

        val content = json.readTree(seen.body).path("messages").first().path("content")
        assertEquals(1, content.size())
        assertEquals("text", content[0].path("type").asText())
    }

    /** The keyless case is the default, so it has to work with no header at all. */
    @Test
    fun `no key means no authorization header`() {
        val seen = Seen()
        serving(reply = completion("ok"), seen = seen).use { server ->
            OpenAiCompatibleJudge("local", server.url(), "m", null).look(null, "hello")
        }

        assertNull(seen.authorization, "A keyless judge must not send an empty bearer token.")
    }

    @Test
    fun `a key is sent as a bearer token`() {
        val seen = Seen()
        serving(reply = completion("ok"), seen = seen).use { server ->
            OpenAiCompatibleJudge("provider", server.url(), "m", "sk-test").look(null, "hello")
        }

        assertEquals("Bearer sk-test", seen.authorization)
    }

    // --- what a model family accepts ---------------------------------------------------------

    @Test
    fun `a chat model is sent max_tokens and a temperature of zero`() {
        val seen = Seen()
        serving(reply = completion("ok"), seen = seen).use { server ->
            OpenAiCompatibleJudge("local", server.url(), "llama3.2-vision", null).look(null, "hello")
        }

        val body = json.readTree(seen.body)
        assertEquals(4_000, body.path("max_tokens").asInt(-1))
        assertEquals(
            0.0,
            body.path("temperature").asDouble(-1.0),
            "A judge that invents differently every run cannot be compared against itself.",
        )
        assertTrue(body.path("max_completion_tokens").isMissingNode)
    }

    /** These models answer 400 to `max_tokens` and to any temperature but the default. */
    @Test
    fun `a reasoning model is sent max_completion_tokens and no temperature`() {
        listOf("gpt-5", "o3-mini", "openai/o1", "GPT-5-mini").forEach { model ->
            val seen = Seen()
            serving(reply = completion("ok"), seen = seen).use { server ->
                OpenAiCompatibleJudge("OpenAI", server.url(), model, "sk").look(null, "hello")
            }

            val body = json.readTree(seen.body)
            assertEquals(4_000, body.path("max_completion_tokens").asInt(-1), model)
            assertTrue(body.path("max_tokens").isMissingNode, model)
            assertTrue(body.path("temperature").isMissingNode, model)
        }
    }

    @Test
    fun `the sampling rule is a judgement by family and can be overridden`() {
        assertEquals(Sampling(), Sampling.forModel("gpt-4o"))
        assertEquals(Sampling(), Sampling.forModel("gemini-2.5-pro"))
        assertEquals(Sampling(), Sampling.forModel("anthropic/claude-opus-4.5"))
        assertEquals("max_completion_tokens", Sampling.forModel("o4-mini").limitField)

        val seen = Seen()
        serving(reply = completion("ok"), seen = seen).use { server ->
            OpenAiCompatibleJudge(
                "OpenAI", server.url(), "gpt-5", "sk",
                sampling = Sampling(maxOutputTokens = 123, limitField = "max_tokens", temperature = 0.5),
            ).look(null, "hello")
        }
        val body = json.readTree(seen.body)
        assertEquals(123, body.path("max_tokens").asInt(-1))
        assertEquals(0.5, body.path("temperature").asDouble(-1.0))
    }

    @Test
    fun `a limit that is switched off is not sent at all`() {
        val seen = Seen()
        serving(reply = completion("ok"), seen = seen).use { server ->
            OpenAiCompatibleJudge(
                "x", server.url(), "m", null,
                sampling = Sampling(limitField = null, temperature = null),
            ).look(null, "hello")
        }

        val body = json.readTree(seen.body)
        assertTrue(body.path("max_tokens").isMissingNode)
        assertTrue(body.path("temperature").isMissingNode)
    }

    // --- failure ------------------------------------------------------------------------------

    /**
     * An unreachable judge is not a clean audit.
     *
     * The distinction matters more than it looks: "nobody was there to look" and "somebody looked
     * and found nothing wrong" are opposite results, and collapsing them would let a broken setup
     * read as a passing grade.
     */
    @Test
    fun `a judge nobody is listening for fails as unreachable and keeps the cause`() {
        val judge = OpenAiCompatibleJudge("local", "http://127.0.0.1:1/v1", "m", null)

        val failure = assertFailsWith<JudgeUnreachable> { judge.look(null, "hello") }

        assertIs<IOException>(failure.cause)
        assertTrue(failure.message!!.contains("local/m"), failure.message)
        assertTrue(failure.message!!.contains("http://127.0.0.1:1/v1"), failure.message)
    }

    @Test
    fun `a refusing judge names who refused, with what status, and what it means`() {
        serving(404, """{"error":"model not found"}""").use { server ->
            val judge = OpenAiCompatibleJudge("local", server.url(), "missing-model", null)

            val failure = assertFailsWith<JudgeRejected> { judge.look(null, "hello") }

            assertEquals(404, failure.status)
            assertTrue(failure.message!!.contains("local/missing-model"), failure.message)
            assertTrue(failure.message!!.contains("404"), failure.message)
            assertTrue(failure.message!!.contains("no such model"), failure.message)
            assertTrue(failure.message!!.contains("model not found"), "The provider's own words are kept.")
        }
    }

    @Test
    fun `a rejected key is a rejection, not an unreachable server`() {
        serving(401, """{"error":"bad key"}""").use { server ->
            val failure = assertFailsWith<JudgeRejected> {
                OpenAiCompatibleJudge("OpenAI", server.url(), "gpt-5", "sk-wrong").look(null, "hello")
            }

            assertEquals(401, failure.status)
            assertTrue(failure.message!!.contains("key was not accepted"), failure.message)
            assertFalse(failure is JudgeUnreachable)
        }
    }

    @Test
    fun `a provider failing and a rate limit are rejections with their own status`() {
        listOf(429 to "rate limited", 503 to "provider failed").forEach { (status, meaning) ->
            serving(status, "{}").use { server ->
                val failure = assertFailsWith<JudgeRejected> {
                    OpenAiCompatibleJudge("p", server.url(), "m", null).look(null, "hello")
                }
                assertEquals(status, failure.status)
                assertTrue(failure.message!!.contains(meaning), failure.message)
            }
        }
    }

    /** `"null"` was what a JSON null used to become, and it parsed as a reply. */
    @Test
    fun `a null reply is an error, not the word null`() {
        listOf(
            """{"choices":[{"message":{"role":"assistant","content":null}}]}""",
            """{"choices":[{"message":{"role":"assistant"}}]}""",
            """{"choices":[]}""",
            """{}""",
            """{"choices":[{"message":{"content":{"unexpected":"object"}}}]}""",
        ).forEach { body ->
            serving(reply = body).use { server ->
                assertFailsWith<JudgeUnreadable>(body) {
                    OpenAiCompatibleJudge("p", server.url(), "m", null).look(null, "hello")
                }
            }
        }
    }

    @Test
    fun `an answer that is not json is unreadable and quotes what came back`() {
        serving(reply = "<html>gateway timeout</html>").use { server ->
            val failure = assertFailsWith<JudgeUnreadable> {
                OpenAiCompatibleJudge("p", server.url(), "m", null).look(null, "hello")
            }

            assertTrue(failure.message!!.contains("gateway timeout"), failure.message)
            assertNotNull(failure.cause)
        }
    }

    @Test
    fun `a reply sent as typed parts is joined`() {
        val parts = """{"choices":[{"message":{"content":[{"type":"text","text":"one "},{"type":"text","text":"two"}]}}]}"""
        serving(reply = parts).use { server ->
            assertEquals("one two", OpenAiCompatibleJudge("p", server.url(), "m", null).look(null, "hello"))
        }
    }

    @Test
    fun `a reply that really is empty text is returned as empty so the auditor can refuse it`() {
        serving(reply = completion("")).use { server ->
            assertEquals("", OpenAiCompatibleJudge("p", server.url(), "m", null).look(null, "hello"))
        }
    }

    @Test
    fun `an address with no scheme is refused when the judge is made, not when it first looks`() {
        assertFailsWith<IllegalArgumentException> { OpenAiCompatibleJudge("x", "127.0.0.1:11434/v1", "m", null) }
        assertFailsWith<IllegalArgumentException> { OpenAiCompatibleJudge("x", "localhost:11434/v1", "m", null) }
        assertFailsWith<IllegalArgumentException> { OpenAiCompatibleJudge("x", "ftp://host/v1", "m", null) }
    }

    @Test
    fun `a judge names itself by who and what`() {
        assertEquals("OpenAI/gpt-5", OpenAiCompatibleJudge("OpenAI", "https://api.openai.com/v1", "gpt-5", "k").name)
    }
}
