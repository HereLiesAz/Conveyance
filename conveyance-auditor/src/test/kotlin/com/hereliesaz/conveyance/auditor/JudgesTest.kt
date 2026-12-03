package com.hereliesaz.conveyance.auditor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

/** Choosing a judge from settings, with the settings handed in so no test depends on this machine. */
class JudgesTest {

    private fun detect(vararg settings: Pair<String, String>): Judge =
        Judges.detect(mapOf(*settings)::get)

    private fun compatible(judge: Judge): OpenAiCompatibleJudge = assertIs<OpenAiCompatibleJudge>(judge)

    @Test
    fun `with nothing set the judge is the local model and needs no key`() {
        val judge = compatible(detect())

        assertEquals("local/llama3.2-vision", judge.name)
        assertEquals(Judges.DEFAULT_LOCAL_URL, judge.baseUrl)
    }

    @Test
    fun `blank settings are not settings`() {
        val judge = compatible(detect("OPENAI_API_KEY" to "  ", "OLLAMA_HOST" to "", "CONVEYANCE_JUDGE_MODEL" to " "))

        assertEquals("local/llama3.2-vision", judge.name)
    }

    @Test
    fun `a provider key picks that provider and its default model`() {
        val judge = compatible(detect("OPENAI_API_KEY" to "sk-1"))

        assertEquals("OpenAI/gpt-5", judge.name)
        assertEquals("https://api.openai.com/v1", judge.baseUrl)
    }

    @Test
    fun `the first provider in the list wins when several keys are set`() {
        val judge = compatible(detect("GROQ_API_KEY" to "g", "GEMINI_API_KEY" to "m", "DEEPSEEK_API_KEY" to "d"))

        assertEquals("Gemini", judge.label)
    }

    @Test
    fun `an anthropic key outranks the compatible providers`() {
        val judge = detect("ANTHROPIC_API_KEY" to "a", "OPENAI_API_KEY" to "o")

        assertIs<AnthropicJudge>(judge)
        assertEquals("anthropic/${AnthropicJudge.DEFAULT_MODEL}", judge.name)
    }

    @Test
    fun `a custom url outranks every key`() {
        val judge = compatible(
            detect(
                "CONVEYANCE_JUDGE_URL" to "http://gpu-box:8000/v1",
                "ANTHROPIC_API_KEY" to "a",
                "OPENAI_API_KEY" to "o",
            ),
        )

        assertEquals("custom/llama3.2-vision", judge.name)
        assertEquals("http://gpu-box:8000/v1", judge.baseUrl)
    }

    @Test
    fun `a custom url without a scheme is given one rather than crashing`() {
        val judge = compatible(detect("CONVEYANCE_JUDGE_URL" to "gpu-box:8000/v1"))

        assertEquals("http://gpu-box:8000/v1", judge.baseUrl)
    }

    @Test
    fun `a custom judge may carry a key`() {
        // The key is private to the judge; what can be seen is that building it with one is accepted.
        compatible(detect("CONVEYANCE_JUDGE_URL" to "http://x/v1", "CONVEYANCE_JUDGE_KEY" to "sk-custom"))
    }

    // --- every choice is overridable ---------------------------------------------------------

    @Test
    fun `the model override applies on every path`() {
        val override = "CONVEYANCE_JUDGE_MODEL" to "my-model"

        assertEquals("local/my-model", detect(override).name)
        assertEquals("OpenAI/my-model", detect(override, "OPENAI_API_KEY" to "o").name)
        assertEquals("custom/my-model", detect(override, "CONVEYANCE_JUDGE_URL" to "http://x/v1").name)
    }

    /** `Every choice is overridable` was documented, and was not true of the Anthropic path. */
    @Test
    fun `the model override reaches the anthropic path too`() {
        val judge = detect("ANTHROPIC_API_KEY" to "a", "CONVEYANCE_JUDGE_MODEL" to "claude-haiku-9")

        assertEquals("anthropic/claude-haiku-9", judge.name)
    }

    @Test
    fun `a reasoning model chosen by the override is sampled the way it accepts`() {
        val judge = compatible(detect("OPENAI_API_KEY" to "o", "CONVEYANCE_JUDGE_MODEL" to "o3"))

        assertEquals("max_completion_tokens", judge.sampling.limitField)
    }

    // --- OLLAMA_HOST -------------------------------------------------------------------------

    /** Ollama documents the variable as `host:port`, which is not a URI and used to crash detection. */
    @Test
    fun `ollama host without a scheme is read as host and port`() {
        assertEquals("http://127.0.0.1:11434/v1", compatible(detect("OLLAMA_HOST" to "127.0.0.1:11434")).baseUrl)
        assertEquals("http://gpu-box:9999/v1", compatible(detect("OLLAMA_HOST" to "gpu-box:9999")).baseUrl)
    }

    @Test
    fun `ollama host forms all end at the same endpoint`() {
        assertEquals("http://gpu-box:11434/v1", Judges.ollamaUrl("gpu-box"))
        assertEquals("http://gpu-box:11434/v1", Judges.ollamaUrl("http://gpu-box"))
        assertEquals("http://gpu-box:11434/v1", Judges.ollamaUrl("http://gpu-box:11434/"))
        assertEquals("http://gpu-box:11434/v1", Judges.ollamaUrl("  gpu-box:11434  "))
        assertEquals("https://ollama.example.com/v1", Judges.ollamaUrl("https://ollama.example.com"))
        assertEquals("https://ollama.example.com:8443/v1", Judges.ollamaUrl("https://ollama.example.com:8443/v1"))
        assertEquals("http://[::1]:11434/v1", Judges.ollamaUrl("[::1]:11434"))
    }

    @Test
    fun `a wildcard listen address is dialled as loopback`() {
        assertEquals("http://127.0.0.1:11434/v1", Judges.ollamaUrl("0.0.0.0"))
        assertEquals("http://127.0.0.1:8080/v1", Judges.ollamaUrl("0.0.0.0:8080"))
    }

    @Test
    fun `no ollama host is the default local url`() {
        assertEquals(Judges.DEFAULT_LOCAL_URL, Judges.ollamaUrl(null))
        assertEquals(Judges.DEFAULT_LOCAL_URL, Judges.ollamaUrl("   "))
    }

    @Test
    fun `an ollama host that is nothing like an address says so`() {
        val failure = assertFailsWith<IllegalArgumentException> { Judges.ollamaUrl("not a host") }

        assertEquals(true, failure.message!!.contains("OLLAMA_HOST"), failure.message)
    }
}
