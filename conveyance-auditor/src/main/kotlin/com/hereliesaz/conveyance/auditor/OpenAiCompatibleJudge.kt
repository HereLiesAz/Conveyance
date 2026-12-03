package com.hereliesaz.conveyance.auditor

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Base64

/**
 * How a request states its output limit and its randomness, which differs between model families.
 *
 * Chat models take `max_tokens` and a `temperature`; OpenAI's reasoning models (the `o` series and
 * `gpt-5`) reject both, wanting `max_completion_tokens` and the default temperature. One fixed pair
 * of fields would make either half of the market answer 400, so the pair is data.
 *
 * @param limitField the wire name of the output limit, or null to leave the limit to the provider.
 * @param temperature null to leave the temperature alone. Where it is honoured, 0 is what makes a
 *   judge comparable against itself; where it cannot be sent, that comparison is simply weaker.
 */
data class Sampling(
    val maxOutputTokens: Int = DEFAULT_MAX_OUTPUT_TOKENS,
    val limitField: String? = "max_tokens",
    val temperature: Double? = 0.0,
) {
    companion object {
        const val DEFAULT_MAX_OUTPUT_TOKENS = 4_000

        /** OpenAI's reasoning families, with or without an OpenRouter-style `vendor/` prefix. */
        private val reasoning = Regex("^(o[0-9]|gpt-5)")

        /**
         * The fields [model] is known to accept.
         *
         * A judgement about model families, not a probe: the reasoning-model rule follows OpenAI's
         * documented parameter support and has not been exercised against the live API from this
         * repository. A model it gets wrong is corrected by passing [Sampling] explicitly.
         */
        fun forModel(model: String): Sampling =
            if (reasoning.containsMatchIn(model.substringAfterLast('/').lowercase())) {
                Sampling(limitField = "max_completion_tokens", temperature = null)
            } else {
                Sampling()
            }
    }
}

/**
 * A judge reached over the chat-completions shape, which nearly everyone speaks.
 *
 * One client covers Ollama, OpenAI, Gemini, xAI, Groq, Mistral, DeepSeek and OpenRouter, because
 * they all accept the same request. That is the entire reason this class exists: supporting "any
 * major provider" turned out to be one implementation and a base URL, not eight integrations.
 *
 * It is also what makes the keyless default possible. A model running locally answers on this same
 * shape with no key at all, so the audit works on a machine that has never been given an account.
 *
 * Anthropic is deliberately not reached through here. It has a real SDK in this project, and using
 * a compatibility shim to talk to something with a first-class client would be worse code chosen
 * for symmetry.
 *
 * No dependency is added for this: the JDK's own HTTP client is enough, and a judge is not worth a
 * transitive tree.
 *
 * Failures are [JudgeFailure]s and nothing else: [JudgeUnreachable] when nothing answers,
 * [JudgeRejected] when something answers with an error status, [JudgeUnreadable] when it answers
 * with no text.
 */
class OpenAiCompatibleJudge(
    val label: String,
    val baseUrl: String,
    val model: String,
    private val apiKey: String?,
    val sampling: Sampling = Sampling.forModel(model),
) : Judge {

    override val name: String get() = "$label/$model"

    private val json = ObjectMapper()
    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(CONNECT_SECONDS))
        .build()

    private val endpoint: URI = URI.create("${baseUrl.trimEnd('/')}/chat/completions").also {
        require(it.scheme == "http" || it.scheme == "https") {
            "A judge needs an http(s) address, not \"$baseUrl\"."
        }
    }

    override fun look(png: ByteArray?, prompt: String): String {
        val content = buildList {
            if (png != null) {
                val data = Base64.getEncoder().encodeToString(png)
                add(
                    mapOf(
                        "type" to "image_url",
                        "image_url" to mapOf("url" to "data:image/png;base64,$data"),
                    ),
                )
            }
            add(mapOf("type" to "text", "text" to prompt))
        }

        val request = buildMap<String, Any> {
            put("model", model)
            put("messages", listOf(mapOf("role" to "user", "content" to content)))
            sampling.limitField?.let { put(it, sampling.maxOutputTokens) }
            // A judge that invents differently every run cannot be compared against itself.
            sampling.temperature?.let { put("temperature", it) }
        }

        val httpRequest = HttpRequest.newBuilder(endpoint)
            .timeout(Duration.ofSeconds(READ_SECONDS))
            .header("content-type", "application/json")
            .apply { apiKey?.let { header("authorization", "Bearer $it") } }
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(request)))
            .build()

        val response = send(httpRequest)
        val status = response.statusCode()
        if (status !in HTTP_SUCCESS) {
            throw JudgeRejected(status, "$name answered $status (${meaning(status)}): ${excerpt(response.body())}")
        }
        return textOf(response.body())
    }

    private fun send(request: HttpRequest): HttpResponse<String> = try {
        http.send(request, HttpResponse.BodyHandlers.ofString())
    } catch (failure: IOException) {
        throw JudgeUnreachable(
            "$name could not be reached at $baseUrl: ${failure.message ?: failure.javaClass.simpleName}",
            failure,
        )
    } catch (interrupted: InterruptedException) {
        Thread.currentThread().interrupt()
        throw JudgeUnreachable("$name was interrupted while waiting for an answer", interrupted)
    }

    /** The reply's text, or [JudgeUnreadable] when there is none: a JSON null is not the word "null". */
    private fun textOf(body: String): String {
        val tree = try {
            json.readTree(body)
        } catch (malformed: JsonProcessingException) {
            throw JudgeUnreadable("$name answered with something that is not JSON: ${excerpt(body)}", malformed)
        }
        val content = tree?.path("choices")?.path(0)?.path("message")?.path("content")
        val text = when {
            content == null || content.isMissingNode || content.isNull -> null
            content.isTextual -> content.asText()
            // Some servers send the reply as a list of typed parts rather than one string.
            content.isArray -> content.mapNotNull { part -> part.path("text").takeIf(JsonNode::isTextual)?.asText() }
                .takeIf { it.isNotEmpty() }?.joinToString("")
            else -> null
        }
        return text ?: throw JudgeUnreadable("$name answered without any text: ${excerpt(body)}")
    }

    private fun meaning(status: Int): String = when (status) {
        HTTP_UNAUTHORIZED, HTTP_FORBIDDEN -> "the key was not accepted"
        HTTP_NOT_FOUND -> "no such model or endpoint there"
        HTTP_TOO_MANY_REQUESTS -> "rate limited"
        in HTTP_SERVER_FAILURE -> "the provider failed"
        else -> "it refused the request"
    }

    private fun excerpt(text: String): String = text.take(ERROR_CHARS)

    private companion object {
        const val CONNECT_SECONDS = 5L
        const val READ_SECONDS = 300L
        const val ERROR_CHARS = 400

        val HTTP_SUCCESS = 200..299
        val HTTP_SERVER_FAILURE = 500..599
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_FORBIDDEN = 403
        const val HTTP_NOT_FOUND = 404
        const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
