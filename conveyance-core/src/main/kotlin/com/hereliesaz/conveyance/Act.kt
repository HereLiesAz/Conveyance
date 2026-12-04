package com.hereliesaz.conveyance

import kotlin.coroutines.cancellation.CancellationException

/**
 * Something a person can do.
 *
 * An act is not a button. A button is an appearance with a callback attached, and the gap between
 * that appearance and what actually happens is exactly where instruction has to be inserted to patch
 * things up — the tooltip, the "Are you sure?", the toast reporting on something that happened
 * somewhere off-screen. An act closes that gap by carrying its own consequence, its own conditions
 * and, where reality permits it, its own reversal.
 *
 * [emphasis] is deliberately semantic rather than visual. The act says how much expressive attention
 * it deserves; the binding and product theme decide what Heroic, Primary, Secondary, and Supporting
 * look and feel like in that product.
 *
 * There is no public constructor. Acts are made through verb factories, each of which takes exactly
 * what its verb needs and nothing else. A strong rule is paired with a named semantic opt-out when
 * that rule genuinely does not describe reality; the opt-out says what the act is instead of merely
 * suppressing a check.
 */
class Act private constructor(
    val id: ActId,
    val consequence: Consequence,
    val scope: Scope,
    val requires: List<Gate>,
    /** The act that undoes this one, when one exists in the world being modelled. */
    val inverse: Act?,
    /** Semantic expressive importance. The binding decides how this token is rendered. */
    val emphasis: ActEmphasis,
    /**
     * Whether the act is only complete once a remote party has it.
     *
     * A fact about the world, like [inverse], not about appearance: a binding that holds an act
     * while the connection is gone (convey-web's `<convey-tether>`) reads it, and refuses an act
     * that does not cross. Every factory takes it; [send] defaults it to true, because a subject
     * leaving the person's control toward someone else usually leaves the device too, and every
     * other verb defaults it to false. Declare it where reality differs: a send to a local outbox
     * does not cross, a pin saved to a server does.
     */
    val crossesNetwork: Boolean,
    private val perform: suspend () -> Outcome,
) {
    /** Which verb this act speaks. Derived; there is no routing decision to make. */
    val verb: Verb get() = Verb.of(consequence)

    /** The consequence-motion grammar this act will produce. Derived. */
    val signature: Signature get() = Grammar.of(consequence)

    /**
     * Whether this can be taken back.
     *
     * Entering is always reversible and needs no declared inverse, because the framework renders
     * Return itself. So is revealing: what was disclosed can be put away again, and nothing is lost
     * by it. Everything else is reversible exactly when it declares an [inverse]. A reversible
     * destruction declares one through [destroy]; a destruction that truly cannot be reversed must
     * opt out explicitly through [destroyIrreversibly].
     */
    val reversible: Boolean
        get() = inverse != null || consequence is Consequence.Enter || consequence is Consequence.Reveal

    /**
     * The inertia this act's motion carries, and therefore how costly it feels in the hand.
     * Derived from consequence, scope and reversibility — never chosen as decoration.
     */
    val weight: Weight get() = Weight.of(consequence, scope, reversible)

    /**
     * The first unmet condition, or null when the world is ready.
     *
     * A condition that cannot be evaluated counts as unmet (see [Gate.satisfied]).
     */
    fun blockingGate(): Gate? = requires.firstOrNull { !it.satisfied }

    /** [ActState.Ready], or [ActState.Blocked] naming the gate and therefore its address. */
    fun state(): ActState = blockingGate()?.let(ActState::Blocked) ?: ActState.Ready

    /**
     * Engage the act, reporting each state to [emit] as the same element passes through them.
     *
     * A blocked act does **not** fail and does not do nothing: it returns [ActState.Blocked], which
     * is the binding's cue to escort the person to the gate's address. That includes a gate whose
     * condition throws.
     *
     * Work that throws is [Refusal.Interrupted]. Cancellation is not work failing, it is the caller
     * leaving: [CancellationException] propagates, emits no terminal state, and leaves the
     * coroutine free to end.
     *
     * @return the terminal state — Blocked, Settled, or Refused.
     */
    suspend fun engage(emit: (ActState) -> Unit = {}): ActState {
        blockingGate()?.let { gate ->
            val blocked = ActState.Blocked(gate)
            emit(blocked)
            return blocked
        }
        emit(ActState.Yielding())
        val outcome = try {
            perform()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Outcome.Failed(Refusal.Interrupted)
        }
        val terminal = when (outcome) {
            Outcome.Done -> ActState.Settled
            is Outcome.Failed -> ActState.Refused(outcome.refusal)
        }
        emit(terminal)
        return terminal
    }

    override fun toString() = "Act($id, $verb, $weight, $emphasis)"

    companion object {

        /**
         * More of what is already here becomes visible.
         *
         * Reveal is reversible without declaring anything ([Act.reversible]); [inverse] is for the
         * case where putting it away is itself an act the person can take, and the binding should
         * offer it. It has to act where this one did ([target]): putting away something else is not
         * an undo of this.
         */
        fun reveal(
            id: String,
            target: ElementId,
            requires: List<Gate> = emptyList(),
            emphasis: ActEmphasis = ActEmphasis.Supporting,
            inverse: Act? = null,
            crossesNetwork: Boolean = false,
            perform: suspend () -> Outcome = { Outcome.Done },
        ): Act {
            if (inverse != null) {
                require(inverse.consequence.target == target) {
                    "The inverse of revealing $target must act on $target; " +
                        "${inverse.id} acts on ${inverse.consequence.target}."
                }
            }
            return Act(
                ActId(id), Consequence.Reveal(target), Scope.Detail, requires,
                inverse = inverse, emphasis = emphasis, crossesNetwork = crossesNetwork, perform = perform,
            )
        }

        /**
         * The person goes somewhere, and the place already knows the element that becomes it.
         *
         * Rule: entered places have a visual antecedent.
         * Opt-out: [Place.root] names a genuine entry point where no antecedent exists; root places
         * are beginnings, not destinations for this factory.
         */
        fun enter(
            id: String,
            place: Place,
            requires: List<Gate> = emptyList(),
            emphasis: ActEmphasis = ActEmphasis.Supporting,
            crossesNetwork: Boolean = false,
            perform: suspend () -> Outcome = { Outcome.Done },
        ) = Act(
            ActId(id), Consequence.Enter(place), Scope.Item, requires,
            inverse = null, emphasis = emphasis, crossesNetwork = crossesNetwork, perform = perform,
        )

        /**
         * A new subject exists, in a named collection, having come out of this control.
         *
         * [inverse], when the world can take the creation back, must be a [destroy] of the same
         * subject: anything else is not an undo of this.
         */
        fun create(
            id: String,
            subject: SubjectId,
            into: ElementId,
            scope: Scope = Scope.Item,
            requires: List<Gate> = emptyList(),
            emphasis: ActEmphasis = ActEmphasis.Supporting,
            inverse: Act? = null,
            crossesNetwork: Boolean = false,
            perform: suspend () -> Outcome = { Outcome.Done },
        ): Act {
            if (inverse != null) {
                val undoes = inverse.consequence
                require(undoes is Consequence.Destroy && undoes.subject == subject) {
                    "The inverse of creating $subject must destroy $subject; " +
                        "${inverse.id} is a ${inverse.verb} of ${subjectOf(undoes) ?: "nothing"}."
                }
            }
            return Act(
                ActId(id), Consequence.Create(subject, into), scope, requires,
                inverse = inverse, emphasis = emphasis, crossesNetwork = crossesNetwork, perform = perform,
            )
        }

        /**
         * Rule: destruction is reversible whenever the world provides an inverse.
         *
         * [inverse] is deliberately required here. The framework should force the designer to find
         * the respectful reversible construction instead of reaching for confirmation out of habit.
         * It has to actually undo the destruction: a [create] or [alter] of the same [subject]
         * (bringing it back, or restoring what changed), and not another destruction, which would
         * make the act look reversible while moving further from the subject.
         *
         * Opt-out: when destruction is **actually irreversible**, use [destroyIrreversibly]. That is
         * not `inverse = null`; it is a separate declaration saying the stronger rule does not match
         * reality in this case.
         */
        fun destroy(
            id: String,
            subject: SubjectId,
            target: ElementId,
            inverse: Act,
            scope: Scope = Scope.Item,
            requires: List<Gate> = emptyList(),
            emphasis: ActEmphasis = ActEmphasis.Supporting,
            crossesNetwork: Boolean = false,
            perform: suspend () -> Outcome = { Outcome.Done },
        ): Act {
            val restores = inverse.consequence
            require(restores is Consequence.Create || restores is Consequence.Alter) {
                "The inverse of destroying $subject must bring it back (create) or restore what " +
                    "changed (alter); ${inverse.id} is a ${inverse.verb}."
            }
            require(subjectOf(restores) == subject) {
                "The inverse of destroying $subject must act on $subject; " +
                    "${inverse.id} acts on ${subjectOf(restores)}."
            }
            return Act(
                ActId(id), Consequence.Destroy(subject, target), scope, requires,
                inverse = inverse, emphasis = emphasis, crossesNetwork = crossesNetwork, perform = perform,
            )
        }

        /**
         * Explicit opt-out from reversible destruction.
         *
         * Use only when the world being modelled offers no meaningful inverse: a remote irreversible
         * side effect, a legal submission, a physical action, or another consequence that cannot be
         * restored by the product. The explicit factory keeps irreversibility visible to weight,
         * audits and bindings instead of weakening [destroy] for every ordinary deletion.
         */
        fun destroyIrreversibly(
            id: String,
            subject: SubjectId,
            target: ElementId,
            scope: Scope = Scope.Item,
            requires: List<Gate> = emptyList(),
            emphasis: ActEmphasis = ActEmphasis.Supporting,
            crossesNetwork: Boolean = false,
            perform: suspend () -> Outcome = { Outcome.Done },
        ) = Act(
            ActId(id), Consequence.Destroy(subject, target), scope, requires,
            inverse = null, emphasis = emphasis, crossesNetwork = crossesNetwork, perform = perform,
        )

        /**
         * A subject changes in place. Only the changed property moves.
         *
         * [inverse], when the change can be taken back, must be an [alter] of the same [subject]
         * and [property]: changing something else is not an undo of this, and accepting it would
         * make the act read as reversible, and so lighter, than it is.
         */
        fun alter(
            id: String,
            subject: SubjectId,
            property: String,
            target: ElementId,
            scope: Scope = Scope.Detail,
            requires: List<Gate> = emptyList(),
            inverse: Act? = null,
            emphasis: ActEmphasis = ActEmphasis.Supporting,
            crossesNetwork: Boolean = false,
            perform: suspend () -> Outcome = { Outcome.Done },
        ): Act {
            if (inverse != null) {
                val undoes = inverse.consequence
                require(undoes is Consequence.Alter && undoes.subject == subject && undoes.property == property) {
                    "The inverse of altering $subject's $property must alter $subject's $property; " +
                        "${inverse.id} is a ${inverse.verb} of ${subjectOf(undoes) ?: "nothing"}."
                }
            }
            return Act(
                ActId(id), Consequence.Alter(subject, property, target), scope, requires,
                inverse = inverse, emphasis = emphasis, crossesNetwork = crossesNetwork, perform = perform,
            )
        }

        /**
         * A subject leaves the person's control, toward something they can see.
         *
         * [inverse], when the send can be recalled, must act on the same [subject]: recalling
         * something else is not an undo of this.
         */
        fun send(
            id: String,
            subject: SubjectId,
            to: ElementId,
            scope: Scope = Scope.Item,
            requires: List<Gate> = emptyList(),
            emphasis: ActEmphasis = ActEmphasis.Supporting,
            inverse: Act? = null,
            crossesNetwork: Boolean = true,
            perform: suspend () -> Outcome = { Outcome.Done },
        ): Act {
            if (inverse != null) {
                require(subjectOf(inverse.consequence) == subject) {
                    "The inverse of sending $subject must act on $subject; " +
                        "${inverse.id} acts on ${subjectOf(inverse.consequence) ?: "nothing"}."
                }
            }
            return Act(
                ActId(id), Consequence.Send(subject, to), scope, requires,
                inverse = inverse, emphasis = emphasis, crossesNetwork = crossesNetwork, perform = perform,
            )
        }

        /** The subject a consequence is about, where it names one. */
        private fun subjectOf(consequence: Consequence): SubjectId? = when (consequence) {
            is Consequence.Create -> consequence.subject
            is Consequence.Destroy -> consequence.subject
            is Consequence.Alter -> consequence.subject
            is Consequence.Send -> consequence.subject
            is Consequence.Reveal, is Consequence.Enter -> null
        }
    }
}
