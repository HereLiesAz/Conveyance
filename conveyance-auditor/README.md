# conveyance-auditor

The two rules no structural check can settle: *can a person predict what this control does before
touching it*, and *does the screen omit something they needed to know*. Both are answered by showing
the rendered surface to a viewer who has genuinely never seen it — this module is what arranges that
on demand, using an AI model instead of dragging a stranger into the room.

## The two-pass design

The viewer is kept naive **deliberately and structurally**. The first pass gets the screenshot and
nothing else — no element names, no act identifiers, no source. The moment it can read the code, it
stops predicting and starts reciting, and the measurement becomes worthless. Only on the second pass
does it see the truth — [`conveyance-compose`](../conveyance-compose/README.md)'s
`registry.auditFrame(...)` — used to grade what it already committed to, not to inform it.

~~~kotlin
val report: AuditReport = ConveyanceAuditor().audit(
    png = screenshot,
    frame = registry.auditFrame("gallery"),
)

println(report)   // "gallery [OpenAI/gpt-5]: 4 right, 0 wrong, 1 no idea; 1 omissions"
report.verdicts.filter { it.grade == Grade.Wrong }.forEach {
    println("MISLEADING ${it.element}: expected '${it.predicted}', actually '${it.actual}'")
}
report.omissions.forEach { println("OMITTED: $it") }
~~~

Whatever the judge sends back is read faithfully or refused, never defaulted:

- a reply fenced as `json`, fenced bare, wrapped in prose, or unfenced is read; a reply with no JSON object, an empty object, or a missing `verdicts` list throws `JudgeUnreadable`;
- grades are read case-insensitively (`WRONG`, `no idea`); a grade that is none of Right, Wrong or NoIdea throws instead of becoming the mildest;
- a JSON `null` is nothing, not the word `"null"`;
- every visible element that offers an act has to be spoken for. One the judge skipped is counted as `NoIdea` and listed in `report.ungraded`, so a judge that answers for one element out of ten cannot score `1.0`, and a skipped element is never mistaken for a viewer who said "no idea".

`AuditFrame.viewport`, when the binding supplies it, travels with the truth so the grading pass can place a prediction such as "top left" on an element's bounds.

**Wrong is worse than NoIdea**, and the report keeps them separate on purpose: a person with no idea
proceeds carefully; a person who is confidently wrong proceeds, and the interface put them there.
`report.predictable` is `null`, not a fabricated `1.0`, when there's nothing to compute a fraction
over — an unaudited surface and a flawless one are never allowed to look the same.

## No API key required

[`Judges.detect()`](src/main/kotlin/com/hereliesaz/conveyance/auditor/Judge.kt) — the default —
tries, in order: a key you set explicitly (`ANTHROPIC_API_KEY`, or any of `OPENAI_API_KEY`,
`GEMINI_API_KEY`, `XAI_API_KEY`, `GROQ_API_KEY`, `MISTRAL_API_KEY`, `DEEPSEEK_API_KEY`,
`OPENROUTER_API_KEY`), then a model running locally with no key and no account at all:

~~~
ollama pull llama3.2-vision
~~~

The judge's identity is recorded on every report (`report.judge`), because a verdict from a small
local model and a verdict from a frontier one are not the same evidence and should never be filed as
though they were. **In practice, a small local model is not always strong enough to do this task
well** — grading it against a busy real screen, a 7B model has been observed to degenerate into
echoing the audit frame's own field names back as "omissions" instead of reasoning about the image. A
provider key gets you a judge actually capable of the reasoning this is asking for.

Point `Judges.detect()` anywhere else with `CONVEYANCE_JUDGE_URL` (an OpenAI-compatible endpoint),
`CONVEYANCE_JUDGE_MODEL` (which also names the Claude model when an Anthropic key is found), and
optionally `CONVEYANCE_JUDGE_KEY`. A URL or `OLLAMA_HOST` without a scheme gets `http://`, and an
`OLLAMA_HOST` without a port gets Ollama's 11434, so the standard `host:port` form works.
`Judges.detect(environment)` reads its settings from a function you pass, for a host that keeps its
own configuration.

**What each model family accepts.** Chat models take `max_tokens` and `temperature: 0`, which keeps a
judge comparable against itself. OpenAI's reasoning models (the `o` series and `gpt-5`, which is the
default for an OpenAI key) reject both, so for them the request carries `max_completion_tokens` and no
temperature, and repeatability is weaker. That rule is a judgement from OpenAI's documented parameter
support and has not been exercised against the live API from this repository; pass a `Sampling` to
`OpenAiCompatibleJudge` to state a model's fields explicitly. The Claude judge sends no temperature
unless you give one, because some current Claude models do not accept it.

## When there's nothing to reach

Every failure is a `JudgeFailure`, and every one of them means the same thing: **there is no result**.
They are meant to propagate, not be swallowed — a check that silently no-ops in an environment without
a key or a local model is a check that teaches everyone to stop trusting the pipeline.

| Exception | Meaning |
|---|---|
| `JudgeUnreachable` | Nothing answered: connection refused (no local server), no route, a timeout. Carries the `IOException` as its cause. |
| `JudgeRejected` | Something answered and said no. `status` says what: 401 or 403 a key that was not accepted, 404 a model or endpoint that is not there, 429 a rate limit, 5xx the provider failing. |
| `JudgeUnreadable` | Something answered with nothing usable: no text, no JSON, a grade that is not a grade. |

Catch them explicitly and say so:

~~~kotlin
try {
    ConveyanceAuditor().audit(png, frame)
} catch (e: JudgeUnreachable) {
    println("AUDIT NOT RUN: ${e.message} — set a provider key, or `ollama pull llama3.2-vision`")
} catch (e: JudgeFailure) {
    println("AUDIT NOT RUN: ${e.message}")
}
~~~

---

## Testing

Nothing here needs a model or a network. `ConveyanceAuditor` takes any `Judge`, so its tests drive it
with one that replies from a script and records what it was shown: that the first pass carries the
picture and none of the product's names, that the truth reaches only the second pass, and how each
kind of malformed reply is handled. The HTTP judge is checked against a stub server on loopback, and
the Claude judge against a stub server through the real SDK (`AnthropicJudgeWireTest`). Whether a
given model reasons well about a screen is a separate question that no unit test settles.

---

## Using it

Not on Maven Central — see [PUBLISHING.md](../docs/PUBLISHING.md) for what still blocks that and
who has to decide it. What does resolve today is JitPack, which is how every downstream repo in
this ecosystem already consumes `conveyance-core`/`conveyance-compose`:

~~~kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// build.gradle.kts
dependencies {
    implementation("com.github.HereLiesAz.Conveyance:conveyance-auditor:main-SNAPSHOT")
}
~~~

The group is JitPack's own `com.github.<owner>.<repo>` form, not the `com.hereliesaz.conveyance`
group ID this build's POMs carry — JitPack rewrites it. `main-SNAPSHOT` tracks this repo's `main`
branch; swap it for a git tag (`0.5.2` is the latest at the time of writing) for a build that does not
move. A local build's own version is read from `version.properties`, the one place a release version
lives ([Publishing](../docs/PUBLISHING.md#versions)).

Or skip the coordinate entirely and build against source, per the
[root quickstart](../docs/GETTING-STARTED.md): `includeBuild("../Conveyance")`, or
`./gradlew publishToMavenLocal` and depend on `com.hereliesaz.conveyance:conveyance-auditor`.
