package com.hereliesaz.conveyance.auditor

import com.anthropic.client.okhttp.AnthropicOkHttpClient
import java.net.URI
import java.net.URISyntaxException

/**
 * Something that can look at a screen and say what it thinks.
 *
 * The framework does not care which model this is, and deliberately so. What the audit needs is a
 * viewer that has never seen the product — that is a property of what it is *shown*, not of who
 * made it. Any model that can look at an image and answer in words can do this job, and pinning the
 * framework to one vendor would have been a decision with no design behind it.
 */
interface Judge {

    /** A name for the record, because which judge answered changes what the answer is worth. */
    val name: String

    /**
     * @param png the rendered surface, or null when only text is being weighed.
     * @param prompt what to consider.
     * @throws JudgeFailure when there is no usable answer. Never returns a placeholder instead.
     */
    fun look(png: ByteArray?, prompt: String): String
}

/**
 * Finding a judge without being told where to look.
 *
 * The order matters and is not about quality. A key that has been deliberately provided is a
 * statement of intent and is used first; the local model is what runs when nobody has said
 * anything, so that the audit works out of the box rather than being a feature you have to go and
 * buy before you can try it.
 */
object Judges {

    /**
     * Providers that speak the OpenAI chat-completions shape, which is most of them.
     *
     * Anthropic is absent on purpose: it has a real SDK in this project and using a compatibility
     * shim to reach it would be worse code for no reason.
     */
    private val compatible = listOf(
        Provider("OPENAI_API_KEY", "OpenAI", "https://api.openai.com/v1", "gpt-5"),
        Provider(
            "GEMINI_API_KEY",
            "Gemini",
            "https://generativelanguage.googleapis.com/v1beta/openai",
            "gemini-2.5-pro",
        ),
        Provider("XAI_API_KEY", "xAI", "https://api.x.ai/v1", "grok-4"),
        Provider("GROQ_API_KEY", "Groq", "https://api.groq.com/openai/v1", "llama-4-scout-17b-16e-instruct"),
        Provider("MISTRAL_API_KEY", "Mistral", "https://api.mistral.ai/v1", "pixtral-large-latest"),
        Provider("DEEPSEEK_API_KEY", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
        Provider("OPENROUTER_API_KEY", "OpenRouter", "https://openrouter.ai/api/v1", "anthropic/claude-opus-4.5"),
    )

    private data class Provider(
        val key: String,
        val label: String,
        val baseUrl: String,
        val model: String,
    )

    /**
     * Whichever judge this machine can actually reach.
     *
     * Every choice is overridable: `CONVEYANCE_JUDGE_URL` and `CONVEYANCE_JUDGE_MODEL` point the
     * compatible client anywhere at all, including a provider not listed here and a local server on
     * a different port, and `CONVEYANCE_JUDGE_MODEL` also names the Claude model when an Anthropic
     * key is what was found.
     *
     * [environment] is where settings are read from; it is the process environment unless a caller
     * (a test, a host that keeps its own configuration) says otherwise. Every setting is read through
     * it, including the Anthropic key and `ANTHROPIC_BASE_URL`.
     */
    fun detect(environment: (String) -> String? = { System.getenv(it) }): Judge {
        fun env(name: String): String? = environment(name)?.takeIf { it.isNotBlank() }
        val modelOverride = env("CONVEYANCE_JUDGE_MODEL")

        // Each source is tried in order of intent and the first that applies wins; the last always does.
        return env("CONVEYANCE_JUDGE_URL")?.let { url ->
            OpenAiCompatibleJudge(
                label = "custom",
                baseUrl = withScheme(url),
                model = modelOverride ?: DEFAULT_LOCAL_MODEL,
                apiKey = env("CONVEYANCE_JUDGE_KEY"),
            )
        } ?: env("ANTHROPIC_API_KEY")?.let { key ->
            // The key (and base URL) come from [environment], not the process: a host that hands
            // its own settings in must not have them swapped for whatever the process happens to hold.
            AnthropicJudge(
                client = AnthropicOkHttpClient.builder()
                    .apiKey(key)
                    .apply { env("ANTHROPIC_BASE_URL")?.let { baseUrl(it) } }
                    .build(),
                model = modelOverride ?: AnthropicJudge.DEFAULT_MODEL,
            )
        } ?: compatible.firstNotNullOfOrNull { provider ->
            env(provider.key)?.let { key ->
                OpenAiCompatibleJudge(
                    label = provider.label,
                    baseUrl = provider.baseUrl,
                    model = modelOverride ?: provider.model,
                    apiKey = key,
                )
            }
        } ?: OpenAiCompatibleJudge(
            // Nobody said anything, so look for a model running on this machine. No key, no account,
            // no bill -- the audit should be something you can try, not something you have to buy.
            label = "local",
            baseUrl = ollamaUrl(env("OLLAMA_HOST")),
            model = modelOverride ?: DEFAULT_LOCAL_MODEL,
            apiKey = null,
        )
    }

    /**
     * The OpenAI-compatible endpoint of the Ollama that `OLLAMA_HOST` points at.
     *
     * Ollama documents that variable as `host`, `host:port` or a URL, not as one always carrying a
     * scheme, and `0.0.0.0` as the address a server listens on rather than one a client can dial
     * everywhere. So a missing scheme becomes `http`, a missing port Ollama's own 11434, and a
     * wildcard address the loopback one.
     */
    internal fun ollamaUrl(host: String?): String {
        val raw = host?.trim()?.takeIf { it.isNotEmpty() } ?: return DEFAULT_LOCAL_URL
        val uri = parse(withScheme(raw), "OLLAMA_HOST")
        val hostName = uri.host ?: throw IllegalArgumentException(
            "OLLAMA_HOST must be host, host:port or a URL; got \"$raw\".",
        )
        val port = if (uri.port == -1 && uri.scheme == "http") OLLAMA_PORT else uri.port
        val authority = (if (hostName == "0.0.0.0") "127.0.0.1" else hostName) +
            if (port == -1) "" else ":$port"
        val path = uri.rawPath.orEmpty().trimEnd('/')
        return "${uri.scheme}://$authority${if (path.endsWith("/v1")) path else "$path/v1"}"
    }

    /** [url] with `http://` in front of it when it names no scheme, since a bare `host:port` is not a URI. */
    internal fun withScheme(url: String): String =
        url.trim().let { if ("://" in it) it else "http://$it" }

    private fun parse(url: String, source: String): URI = try {
        URI(url)
    } catch (invalid: URISyntaxException) {
        throw IllegalArgumentException("$source is not a usable address: \"$url\" (${invalid.reason}).", invalid)
    }

    const val DEFAULT_LOCAL_URL = "http://localhost:11434/v1"

    /** A small vision model, because the judge has to be able to see the screen. */
    const val DEFAULT_LOCAL_MODEL = "llama3.2-vision"

    private const val OLLAMA_PORT = 11434
}
