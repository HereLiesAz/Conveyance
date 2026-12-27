package com.hereliesaz.conveyance.auditor

import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.sun.net.httpserver.HttpServer
import tools.jackson.databind.ObjectMapper
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The Claude judge's request and response, through the real SDK, against a stub server.
 *
 * Proves what breaks silently: the image's media type (omitting it compiles and then answers 400),
 * the model and token limit that go out, that no temperature is sent unless asked for, and how the
 * SDK's failures are mapped onto [JudgeFailure].
 */
class AnthropicJudgeWireTest {

    private val json = ObjectMapper()

    private class Seen {
        var body = ""
        var path = ""
        var apiKey: String? = null
    }

    private fun message(text: String?): String {
        val quoted = ObjectMapper().writeValueAsString(text)
        val block = if (text == null) "" else """{"type":"text","text":$quoted,"citations":null}"""
        return """
            {"id":"msg_1","type":"message","role":"assistant","model":"claude-test",
             "content":[$block],
             "stop_reason":"end_turn","stop_sequence":null,
             "usage":{"input_tokens":1,"output_tokens":1}}
        """.trimIndent()
    }

    private fun serving(status: Int, reply: String, seen: Seen = Seen()): HttpServer =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v1/messages") { exchange ->
                seen.body = exchange.requestBody.readBytes().decodeToString()
                seen.path = exchange.requestURI.path
                // Whichever header this SDK version carries the key in.
                seen.apiKey = exchange.requestHeaders.getFirst("x-api-key")
                    ?: exchange.requestHeaders.getFirst("authorization")?.removePrefix("Bearer ")
                val bytes = reply.toByteArray()
                exchange.responseHeaders.add("content-type", "application/json")
                exchange.sendResponseHeaders(status, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }

    private fun judgeFor(server: HttpServer, temperature: Double? = null) = AnthropicJudge(
        client = AnthropicOkHttpClient.builder()
            .apiKey("test-key")
            .baseUrl("http://127.0.0.1:${server.address.port}")
            .maxRetries(0)
            .build(),
        model = "claude-test",
        maxTokens = 1234,
        temperature = temperature,
    )

    @Test
    fun `an image goes as a png block and the reply text comes back`() {
        val seen = Seen()
        val server = serving(200, message("a save button"), seen)
        try {
            val answer = judgeFor(server).look(byteArrayOf(1, 2, 3), "what is this")

            assertEquals("a save button", answer)
        } finally {
            server.stop(0)
        }

        val body = json.readTree(seen.body)
        assertEquals("claude-test", body.path("model").asString())
        assertEquals(1234, body.path("max_tokens").asInt())
        val content = body.path("messages").first().path("content")
        assertEquals("image", content[0].path("type").asString())
        assertEquals("base64", content[0].path("source").path("type").asString())
        assertEquals("image/png", content[0].path("source").path("media_type").asString())
        assertEquals("text", content[1].path("type").asString())
        assertEquals("what is this", content[1].path("text").asString())
    }

    @Test
    fun `a text only look sends no image block`() {
        val seen = Seen()
        val server = serving(200, message("ok"), seen)
        try {
            judgeFor(server).look(null, "weigh this")
        } finally {
            server.stop(0)
        }

        val content = json.readTree(seen.body).path("messages").first().path("content")
        assertEquals(1, content.size())
        assertEquals("text", content[0].path("type").asString())
    }

    /** Some current Claude models reject a temperature, so none is sent until asked for. */
    @Test
    fun `no temperature unless one is given`() {
        val without = Seen()
        val withOne = Seen()
        val first = serving(200, message("ok"), without)
        val second = serving(200, message("ok"), withOne)
        try {
            judgeFor(first).look(null, "hello")
            judgeFor(second, temperature = 0.0).look(null, "hello")
        } finally {
            first.stop(0)
            second.stop(0)
        }

        assertTrue(json.readTree(without.body).path("temperature").isMissingNode)
        assertEquals(0.0, json.readTree(withOne.body).path("temperature").asDouble(-1.0))
    }

    @Test
    fun `a rejected key is a rejection with its status`() {
        val server = serving(
            401,
            """{"type":"error","error":{"type":"authentication_error","message":"invalid x-api-key"}}""",
        )
        try {
            val failure = assertFailsWith<JudgeRejected> { judgeFor(server).look(null, "hello") }

            assertEquals(401, failure.status)
            assertTrue(failure.message!!.contains("anthropic/claude-test"), failure.message)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `nothing listening is unreachable`() {
        val judge = AnthropicJudge(
            client = AnthropicOkHttpClient.builder()
                .apiKey("test-key")
                .baseUrl("http://127.0.0.1:1")
                .maxRetries(0)
                .build(),
            model = "claude-test",
        )

        assertFailsWith<JudgeUnreachable> { judge.look(null, "hello") }
    }

    @Test
    fun `an answer with no text is unreadable, not an empty reply`() {
        val server = serving(200, message(null))
        try {
            assertFailsWith<JudgeUnreadable> { judgeFor(server).look(null, "hello") }
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `a detected judge sends the key it was handed, not the process's`() {
        val seen = Seen()
        val server = serving(200, message("ok"), seen)
        try {
            val settings = mapOf(
                "ANTHROPIC_API_KEY" to "host-supplied-key",
                "ANTHROPIC_BASE_URL" to "http://127.0.0.1:${server.address.port}",
            )
            assertEquals("ok", Judges.detect(settings::get).look(null, "anything"))
        } finally {
            server.stop(0)
        }

        assertEquals("host-supplied-key", seen.apiKey)
    }
}
