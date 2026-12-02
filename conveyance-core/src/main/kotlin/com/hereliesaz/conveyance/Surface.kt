package com.hereliesaz.conveyance

/**
 * How prominent an element is in the current composition.
 *
 * Rank is descriptive, not a dress code. A surface may have several prominent things, no obvious
 * primary, or a deliberately chaotic hierarchy if that better serves the product. This is separate
 * from [ActEmphasis]: element rank describes composition; act emphasis says how much expressive
 * attention a consequence is allowed to command.
 */
enum class Rank { Primary, Secondary, Tertiary }

/** Text a surface shows: either chrome the framework checks ([Label]) or [Content] it leaves alone. */
sealed interface ChromeText {
    val text: String
}

/**
 * User-facing chrome text.
 *
 * Conveyance trusts the person using the interface. Chrome should name what matters, not narrate
 * obvious mechanics, issue little commands, or compensate in prose for an affordance that ought to
 * convey itself. This is deliberately different from policing tone or style: labels may be strange,
 * funny, conversational, terse, or verbose.
 *
 * **The rule.** A label is refused when it instructs the person in operating the interface:
 *
 * - it contains a politeness or minimising word (`please`, `simply`), or
 * - it uses a gesture verb (`tap`, `click`, `press`, `swipe`, `drag`, `select`, `choose`) as an
 *   instruction: alone, pointing at something (`Tap here`, `Choose a recipient`, `Swipe left`,
 *   `Press and hold`), or governed by a word that makes it an instruction (`just tap`,
 *   `you can click`).
 *
 * Words are split on anything that is not a letter, digit or apostrophe, so a non-breaking space,
 * a hyphen or a bracket does not hide a word: `(tap)` and `Tap-to-pay` are read as `tap` and
 * `tap to pay`.
 *
 * What it does not refuse: the same words doing something else. `Press releases`, `Select all`,
 * `Just now`, `Just Eat` and `Selected` are not instructions, and a sentence is not a crime. The
 * rule is a heuristic over the unambiguous forms, not a copy editor; it cannot recognise every way
 * of telling someone how a screen works, and does not try.
 *
 * **Opt-out.** Text whose purpose is to be read, or a name that happens to look like an
 * instruction, is [Content], not a label. Say so by constructing [Content].
 */
data class Label(override val text: String) : ChromeText {
    init {
        require(text.isNotBlank()) { "A label cannot be blank." }
        val narrated = narrates(text)
        require(narrated == null) {
            "\"$text\" narrates the interface ($narrated). " +
                "Trust the user: name the thing or act, and let the interface convey how it works. " +
                "If this is text meant to be read, or a name that only looks like an instruction, " +
                "declare it as Content."
        }
    }

    override fun toString() = text

    private companion object {
        val GESTURES = setOf("tap", "click", "press", "swipe", "drag", "select", "choose")

        val POLITE = setOf("please", "simply")

        /** Words that, right after a gesture verb, point at the interface rather than at a thing. */
        val POINTERS = setOf(
            "here", "this", "that", "it", "the", "a", "an", "to", "on", "and", "or", "then",
            "again", "once", "twice", "below", "above", "down", "up", "left", "right", "anywhere",
        )

        /** Words that, right before a gesture verb, make it an instruction rather than a noun. */
        val GOVERNORS = setOf(
            "please", "simply", "just", "to", "and", "or", "then", "you", "can", "will", "should", "must",
        )

        /** What this text is narrating, or null if it narrates nothing. */
        fun narrates(text: String): String? {
            val words = words(text)
            words.firstOrNull { it in POLITE }?.let { return it }
            words.forEachIndexed { index, word ->
                if (word !in GESTURES) return@forEachIndexed
                val alone = words.size == 1
                val pointsAtInterface = words.getOrNull(index + 1) in POINTERS
                val governed = words.getOrNull(index - 1) in GOVERNORS
                if (alone || pointsAtInterface || governed) return word
            }
            return null
        }

        /** Lower-cased words, split on anything that is not a letter, digit or apostrophe. */
        fun words(text: String): List<String> {
            val out = mutableListOf<String>()
            val current = StringBuilder()
            for (character in text) {
                if (character.isLetterOrDigit() || character == '\'' || character == '’') {
                    current.append(character)
                } else if (current.isNotEmpty()) {
                    out += current.toString().lowercase()
                    current.clear()
                }
            }
            if (current.isNotEmpty()) out += current.toString().lowercase()
            return out
        }
    }
}

/**
 * Text that is there to be read, rather than chrome that names a thing or an act.
 *
 * Documentation, user-authored text, narrative copy, necessary warnings, help, prose, and a name
 * that merely resembles an instruction (`Select all`, a band called `Just Eat`) are content. This
 * is the named opt-out from [Label]'s rule: it says what the text *is instead*, and nothing checks
 * it, because there is nothing about it to check.
 */
data class Content(override val text: String) : ChromeText {
    init { require(text.isNotBlank()) { "Content cannot be blank." } }

    override fun toString() = text
}

/** An element as declared to the Conscience. */
data class DeclaredElement(
    val id: ElementId,
    val employment: Employment,
    val rank: Rank = Rank.Tertiary,
    val chrome: List<ChromeText> = emptyList(),
    val channels: Set<Channel> = emptySet(),
)

/**
 * One surface's worth of claims.
 *
 * Gates and places are derivable from [acts]: an act names the conditions it needs and, when it
 * enters a place, the place. Declare the acts and the audit derives the rest; [gates] and [places]
 * remain for conditions and places that no declared act carries.
 */
data class Surface(
    val name: String,
    val elements: List<DeclaredElement> = emptyList(),
    val gates: List<Gate> = emptyList(),
    val places: List<Place> = emptyList(),
    val acts: List<Act> = emptyList(),
)

/** Everything needed for audits that are meaningful across a whole product. */
data class Product(
    val name: String,
    val surfaces: List<Surface> = emptyList(),
)
