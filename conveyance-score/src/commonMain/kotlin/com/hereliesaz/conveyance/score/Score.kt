package com.hereliesaz.conveyance.score

import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.Scope
import com.hereliesaz.conveyance.Verb

/**
 * A product, declared once: the places, what each holds, and what can be done there.
 *
 * It says nothing about position, size, colour, motion or component. It is the manifesto's "plot every
 * single user-flow, edit it down to only the necessary" written in a form that can be checked
 * ([check]) and composed into the screen a person needs at a given moment ([screen]).
 *
 * Built with [score]. Every name is validated as it is declared; everything that depends on the whole
 * is validated by [check].
 */
data class Score(
    val name: String,
    val places: List<ScorePlace>,
    /** Gates no act of the product can open, each with the element where the person meets it. */
    val outside: Map<String, String> = emptyMap(),
) {
    val acts: List<ScoreAct> get() = places.flatMap { it.acts }

    fun act(id: String): ScoreAct? = acts.firstOrNull { it.id == id }

    fun place(id: String): ScorePlace? = places.firstOrNull { it.id == id }

    /** The act that opens [gate], if the product has one. */
    fun opener(gate: String): ScoreAct? = acts.firstOrNull { gate in it.opens }

    fun placeOf(act: ScoreAct): ScorePlace = places.first { act in it.acts }
}

data class ScorePlace(
    val id: String,
    /** A genuine beginning. Every other place is reached by an act that enters it. */
    val root: Boolean,
    val subjects: List<String>,
    val acts: List<ScoreAct>,
    /**
     * Opt-out from composing by need: everything this place declares is always present.
     *
     * It says what the place is instead: a fixed instrument, learned by position.
     */
    val fixed: Boolean = false,
)

data class ScoreAct(
    /** The act's identity, and its name on screen. A name, never an instruction. */
    val id: String,
    val verb: Verb,
    /** What the act is about. Null for an act that only discloses or travels. */
    val subject: String? = null,
    /** Where a sent subject goes, a created one lands, or the place entered. */
    val to: String? = null,
    /** The property an alteration changes. */
    val property: String? = null,
    val needs: List<String> = emptyList(),
    val opens: List<String> = emptyList(),
    /** The act that takes this one back. */
    val undoneBy: String? = null,
    /** Reality offers no inverse. A declaration, not a missing [undoneBy]. */
    val irreversible: Boolean = false,
    /** What usually comes after. */
    val then: String? = null,
    /** What this makes goes on happening until taken back, so the way back stays in view. */
    val lasting: Boolean = false,
    val scope: Scope? = null,
    val emphasis: ActEmphasis = ActEmphasis.Supporting,
    val crossesNetwork: Boolean = verb == Verb.Send,
)

fun score(name: String, build: ScoreBuilder.() -> Unit): Score = ScoreBuilder(name).apply(build).build()

@DslMarker
annotation class ScoreDsl

@ScoreDsl
class ScoreBuilder internal constructor(private val name: String) {
    private val places = mutableListOf<ScorePlace>()
    private val outside = mutableMapOf<String, String>()

    /** Where a journey can begin. */
    fun root(id: String, build: PlaceBuilder.() -> Unit) {
        places += PlaceBuilder(id, root = true).apply(build).build()
    }

    /** Somewhere reached by an act that enters it. */
    fun place(id: String, build: PlaceBuilder.() -> Unit) {
        places += PlaceBuilder(id, root = false).apply(build).build()
    }

    /**
     * A condition nothing in the product can satisfy — a signal, a payment arriving.
     *
     * [at] is where the person meets it, so a blocked act still has somewhere to carry them.
     */
    fun outside(gate: String, at: String) {
        outside[gate] = at
    }

    internal fun build() = Score(name, places.toList(), outside.toMap())
}

@ScoreDsl
class PlaceBuilder internal constructor(private val id: String, private val root: Boolean) {
    private val subjects = mutableListOf<String>()
    private val acts = mutableListOf<ScoreAct>()
    private var fixed = false

    fun holds(vararg subject: String) {
        subjects += subject
    }

    /** See [ScorePlace.fixed]. */
    fun fixed() {
        fixed = true
    }

    fun reveal(id: String, build: ActBuilder.() -> Unit = {}) = add(ScoreAct(id, Verb.Reveal), build)

    fun enter(id: String, place: String, build: ActBuilder.() -> Unit = {}) =
        add(ScoreAct(id, Verb.Enter, to = place), build)

    fun create(id: String, subject: String, build: ActBuilder.() -> Unit = {}) =
        add(ScoreAct(id, Verb.Create, subject = subject), build)

    fun destroy(id: String, subject: String, build: ActBuilder.() -> Unit = {}) =
        add(ScoreAct(id, Verb.Destroy, subject = subject), build)

    fun alter(id: String, subject: String, property: String, build: ActBuilder.() -> Unit = {}) =
        add(ScoreAct(id, Verb.Alter, subject = subject, property = property), build)

    fun send(id: String, subject: String, to: String, build: ActBuilder.() -> Unit = {}) =
        add(ScoreAct(id, Verb.Send, subject = subject, to = to), build)

    private fun add(act: ScoreAct, build: ActBuilder.() -> Unit) {
        acts += ActBuilder(act).apply(build).act
    }

    internal fun build() = ScorePlace(id, root, subjects.toList(), acts.toList(), fixed)
}

@ScoreDsl
class ActBuilder internal constructor(internal var act: ScoreAct) {
    fun needs(vararg gate: String) {
        act = act.copy(needs = act.needs + gate)
    }

    fun opens(vararg gate: String) {
        act = act.copy(opens = act.opens + gate)
    }

    fun undoneBy(id: String) {
        act = act.copy(undoneBy = id)
    }

    fun irreversible() {
        act = act.copy(irreversible = true)
    }

    fun then(id: String) {
        act = act.copy(then = id)
    }

    fun lasting() {
        act = act.copy(lasting = true)
    }

    fun scope(scope: Scope) {
        act = act.copy(scope = scope)
    }

    fun emphasis(emphasis: ActEmphasis) {
        act = act.copy(emphasis = emphasis)
    }

    fun crossesNetwork(crosses: Boolean = true) {
        act = act.copy(crossesNetwork = crosses)
    }
}
