package com.hereliesaz.conveyance.auditor

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.models.messages.Base64ImageSource
import com.anthropic.models.messages.ContentBlockParam
import com.anthropic.models.messages.ImageBlockParam
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.Model
import com.anthropic.models.messages.TextBlockParam
import java.util.Base64

/**
 * Claude, through its own SDK.
 *
 * Anthropic gets a native client rather than being reached through the compatible shape, because it
 * has one and using a shim would be worse code chosen for tidiness.
 *
 * The client is built on first use, from the environment, so constructing a judge needs no key and
 * a missing one surfaces where the audit runs rather than where the judge is named.
 *
 * Temperature is left to the model unless [temperature] is given: some current Claude models do not
 * accept one, and a request they reject is worse than a judge that is a little less repeatable.
 *
 * Failures are [JudgeFailure]s: [JudgeUnreachable] when the network fails, [JudgeRejected] when the
 * API answers with an error status, [JudgeUnreadable] when it answers with no text.
 */
class AnthropicJudge(
    client: AnthropicClient? = null,
    private val model: String = DEFAULT_MODEL,
    private val maxTokens: Long = MAX_TOKENS,
    private val temperature: Double? = null,
) : Judge {

    /** For callers that already hold a [Model]. */
    constructor(client: AnthropicClient, model: Model) : this(client, model.asString())

    private val sdk: AnthropicClient by lazy { client ?: AnthropicOkHttpClient.fromEnv() }

    override val name: String get() = "anthropic/$model"

    override fun look(png: ByteArray?, prompt: String): String {
        val blocks = buildList {
            if (png != null) {
                add(
                    ContentBlockParam.ofImage(
                        ImageBlockParam.builder()
                            .source(
                                Base64ImageSource.builder()
                                    .data(Base64.getEncoder().encodeToString(png))
                                    // Required on the wire. The builder accepts its absence and the
                                    // API rejects it, so omitting this compiles and then 400s.
                                    .mediaType(Base64ImageSource.MediaType.IMAGE_PNG)
                                    .build(),
                            )
                            .build(),
                    ),
                )
            }
            add(ContentBlockParam.ofText(TextBlockParam.builder().text(prompt).build()))
        }

        val params = MessageCreateParams.builder()
            .model(Model.of(model))
            .maxTokens(maxTokens)
            .addUserMessageOfContentBlockParams(blocks)
        // anthropic-java 3.15 has no typed temperature setter, so it goes as a raw body property.
        temperature?.let { params.putAdditionalBodyProperty("temperature", JsonValue.from(it)) }

        val response = try {
            sdk.messages().create(params.build())
        } catch (refused: AnthropicServiceException) {
            val status = refused.statusCode()
            throw JudgeRejected(status, "$name answered $status: ${refused.message}", refused)
        } catch (offline: AnthropicIoException) {
            val reason = offline.message ?: offline.javaClass.simpleName
            throw JudgeUnreachable("$name could not be reached: $reason", offline)
        }

        val text = response.content()
            .mapNotNull { it.text().orElse(null) }
            .joinToString("\n") { it.text() }
        if (text.isBlank()) throw JudgeUnreadable("$name answered without any text")
        return text
    }

    companion object {
        const val DEFAULT_MODEL = "claude-opus-5"
        private const val MAX_TOKENS = 8_000L
    }
}
