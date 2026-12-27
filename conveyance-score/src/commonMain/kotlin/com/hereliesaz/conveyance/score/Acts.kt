package com.hereliesaz.conveyance.score

import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Place
import com.hereliesaz.conveyance.Scope
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Verb

/** Where an act is offered. The same address `conveyance-compose` registers an offer at. */
fun actElement(id: String): ElementId = ElementId("act:$id")

/** Where a subject, or a collection of them, is shown. */
fun subjectElement(id: String): ElementId = ElementId("subject:$id")

/** Where the person meets [gate]: the act that opens it, or the address it was declared outside at. */
fun Score.addressOf(gate: String): ElementId? =
    opener(gate)?.let { actElement(it.id) } ?: outside[gate]?.let(::ElementId)

/**
 * The core [Act] a declared one stands for, so every rule `conveyance-core` enforces applies to a
 * score without being restated here.
 *
 * [unmet] answers whether a gate is currently shut. [perform] is the product's behaviour, bound by
 * the act's id; a score carries none of its own.
 *
 * Throws [IllegalArgumentException] where core would, for instance for an inverse that does not undo.
 */
fun Score.compile(
    id: String,
    unmet: (String) -> Boolean = { false },
    perform: suspend (String) -> Outcome = { Outcome.Done },
): Act {
    val declared = requireNotNull(act(id)) { "No act \"$id\" in $name." }
    val inverse = declared.undoneBy?.let { undo ->
        val back = requireNotNull(act(undo)) { "\"$id\" is undone by \"$undo\", which is not declared." }
        core(back, null, unmet, perform)
    }
    return core(declared, inverse, unmet, perform)
}

private fun Score.core(
    declared: ScoreAct,
    inverse: Act?,
    unmet: (String) -> Boolean,
    perform: suspend (String) -> Outcome,
): Act {
    val id = declared.id
    val gates = declared.needs.map { gate ->
        val address = requireNotNull(addressOf(gate)) { "Nothing opens \"$gate\", which \"$id\" needs." }
        Gate(gate, address) { !unmet(gate) }
    }
    val run: suspend () -> Outcome = { perform(id) }
    val subject = { SubjectId(requireNotNull(declared.subject) { "\"$id\" names no subject." }) }
    val own = { declared.subject?.let(::subjectElement) ?: actElement(id) }
    val crosses = declared.crossesNetwork
    val emphasis = declared.emphasis
    return when (declared.verb) {
        Verb.Reveal -> Act.reveal(id, own(), gates, emphasis, inverse, crosses, run)
        Verb.Enter -> Act.enter(
            id, Place.from(requireNotNull(declared.to) { "\"$id\" enters nowhere." }, actElement(id)),
            gates, emphasis, crosses, run,
        )
        Verb.Create -> Act.create(
            id, subject(), own(), declared.scope ?: Scope.Item, gates, emphasis, inverse, crosses, run,
        )
        Verb.Destroy -> if (inverse == null) {
            Act.destroyIrreversibly(
                id, subject(), own(), declared.scope ?: Scope.Item, gates, emphasis, crosses, run,
            )
        } else {
            Act.destroy(id, subject(), own(), inverse, declared.scope ?: Scope.Item, gates, emphasis, crosses, run)
        }
        Verb.Alter -> Act.alter(
            id, subject(), requireNotNull(declared.property) { "\"$id\" alters no property." }, own(),
            declared.scope ?: Scope.Detail, gates, inverse, emphasis, crosses, run,
        )
        Verb.Send -> Act.send(
            id, subject(), subjectElement(requireNotNull(declared.to) { "\"$id\" sends nowhere." }),
            declared.scope ?: Scope.Item, gates, emphasis, inverse, crosses, run,
        )
        Verb.Return, Verb.Refuse, Verb.Yield ->
            throw IllegalArgumentException("${declared.verb} is rendered by the framework, not declared: \"$id\".")
    }
}
