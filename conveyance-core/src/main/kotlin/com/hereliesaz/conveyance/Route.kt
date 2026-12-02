package com.hereliesaz.conveyance

/**
 * What to do next, on the way to what a person actually reached for.
 *
 * Not an instruction. The framework does not have a sentence for this and never will; a [Step] is
 * consumed by the Escort, which carries the person to the thing rather than describing it.
 */
sealed interface Step {

    /** Nothing is in the way. What was reached for can simply happen. */
    data object Ready : Step

    /**
     * Do this one first, and [opens] is the condition it satisfies.
     *
     * This is the answer to a question a disabled control cannot answer and a tooltip answers
     * badly: not *why* you cannot do that, but *what to do instead, right now*.
     */
    data class Do(val act: Act, val opens: Gate) : Step

    /**
     * Nothing anywhere can open [gate], and the goal cannot be completed while it stays shut.
     *
     * Reported rather than hidden. A person is still carried to the gate's address, because that is
     * the best available answer, but the product has a hole in it and the framework knows it. Also
     * the answer when the goal's prerequisites only lead back to one another.
     */
    data class Stranded(val gate: Gate) : Step
}

/**
 * The graph a set of acts already is.
 *
 * Nothing here is authored. An act names the conditions it needs, and each of those names the
 * element where it is resolved; an element that offers an act is the act that resolves it. Those two
 * facts, both already required for other reasons, are the edges — so the flowchart of a product's
 * prerequisites exists the moment the acts do, and cannot drift out of step with them the way a
 * hand-written one does.
 *
 * What it buys is the difference between an escort that dumps a person at the first thing that is
 * missing and one that carries them to the first thing they can actually *do*. When the missing
 * thing is itself unavailable, the first is a dead end wearing a helpful expression.
 *
 * **A goal needs all of its gates.** So does each act that opens one. The search therefore
 * explores every gate the goal transitively depends on: if any of them has nothing behind it, the
 * goal cannot be done however many of the others can, and the answer is [Step.Stranded], not a
 * confident escort toward something that will not finish the job.
 */
object Route {

    /**
     * The nearest act that gets [goal] moving, searched breadth-first so it is the nearest one.
     *
     * [offering] answers "what act lives at this address", which is the registry's job — the search
     * itself has no idea what a screen is, and is therefore testable without one.
     *
     * Gates are told apart by identity, never by [Gate.id]: nothing makes ids unique, and two
     * different gates that share a name are two different conditions.
     */
    fun from(goal: Act, offering: (ElementId) -> Act?): Step {
        val unmetAtStart = goal.requires.filterNot { it.satisfied }
        if (unmetAtStart.isEmpty()) return Step.Ready

        val seen = mutableListOf<Gate>()
        var stranded: Gate? = null
        var nearest: Step.Do? = null
        var frontier = unmetAtStart

        while (frontier.isNotEmpty()) {
            val next = mutableListOf<Gate>()
            for (gate in frontier) {
                if (seen.any { it === gate }) continue
                seen += gate
                val opener = offering(gate.livesAt)
                if (opener == null) {
                    if (stranded == null) stranded = gate
                    continue
                }
                val unmet = opener.requires.filterNot { it.satisfied }
                if (unmet.isEmpty()) {
                    if (nearest == null) nearest = Step.Do(opener, gate)
                } else {
                    next += unmet
                }
            }
            frontier = next
        }

        stranded?.let { return Step.Stranded(it) }
        // Nothing stranded and nothing doable: the prerequisites only ever lead back to each other.
        return nearest ?: Step.Stranded(unmetAtStart.first())
    }
}
