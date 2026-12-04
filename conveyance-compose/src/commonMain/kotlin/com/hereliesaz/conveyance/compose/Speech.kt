// The file holds the spoken layer: the vocabulary object and the semantics receiver that uses it.
@file:Suppress("MatchingDeclarationName")

package com.hereliesaz.conveyance.compose

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActState
import com.hereliesaz.conveyance.Consequence
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Verb

/**
 * What the model says, as words, for the one audience that cannot see the motion.
 *
 * The visual surface carries no text on purpose (`access.semantic-layer`): the Act already knows its
 * consequence, its gate and its state, so the words are generated from those facts and are never
 * captions the application wrote. The vocabulary is small and fixed so the same state is always said
 * the same way.
 *
 * The defaults are English and name things by their ids. A product supplies its own through
 * [ConveyanceHost]'s `words` (or [LocalConveyanceWords]): override [name] to say "the invoice"
 * where the model knows `invoice.41`, and any of the phrases to speak another language. Only the
 * words change; when something is said stays the binding's decision.
 */
@Immutable
open class ConveyanceWords {

    /** How an id from the model (a subject, a revealed element, a place, a gate) is spoken. */
    open fun name(id: String): String = id

    /** Said on an element an Escort has just carried the person to. */
    open val escorted: String get() = "Needed to continue"

    /** Said on a residue: the subject is gone from the list and the window to restore it is open. */
    open val recoverable: String get() = "Deleted, can be restored"

    /** The action a residue offers. */
    open fun restore(subject: String): String = "Restore $subject"

    /** What activating an act does, from its verb and what it is about. */
    open fun action(verb: Verb, subject: String): String = when (verb) {
        Verb.Reveal -> "Show $subject"
        Verb.Enter -> "Open $subject"
        Verb.Create -> "Create $subject"
        Verb.Destroy -> "Delete $subject"
        Verb.Alter -> "Change $subject"
        Verb.Send -> "Send $subject"
        Verb.Return -> "Back to $subject"
        Verb.Refuse, Verb.Yield -> subject
    }

    open val ready: String get() = "Ready"

    open fun blocked(gate: String): String = "Unavailable, needs $gate"

    open fun working(percent: Int?): String = percent?.let { "Working, $it percent" } ?: "Working"

    open val done: String get() = "Done"

    open fun refused(reason: String, retryable: Boolean): String =
        "Failed, $reason" + if (retryable) ", can try again" else ""

    open fun refusal(refusal: Refusal): String = when (refusal) {
        Refusal.Unreachable -> "could not be reached"
        Refusal.Denied -> "was refused"
        Refusal.Conflicted -> "conflicted with another change"
        Refusal.Expired -> "no longer holds"
        Refusal.Invalid -> "was not accepted"
        Refusal.Interrupted -> "stopped part-way"
    }

    companion object {
        /** The reference vocabulary. */
        val Default: ConveyanceWords = ConveyanceWords()
    }
}

/** The words this composition speaks in; [ConveyanceHost] provides its `words` here. */
val LocalConveyanceWords = staticCompositionLocalOf { ConveyanceWords.Default }

/** The binding's speech, in [words]. */
internal class ConveySpeech(private val words: ConveyanceWords) {

    /** What activating this act does, from its verb and what it is about. */
    fun action(act: Act): String = words.action(act.verb, words.name(subjectOf(act)))

    /** Where the act is in its life, in the words a person would use for it. */
    fun state(state: ActState): String = when (state) {
        ActState.Ready -> words.ready
        is ActState.Blocked -> words.blocked(words.name(state.gate.id))
        is ActState.Yielding -> words.working(state.extent?.let { (it * PERCENT).toInt() })
        ActState.Settled -> words.done
        is ActState.Refused -> words.refused(words.refusal(state.refusal), state.retryable)
    }

    val escorted: String get() = words.escorted
    val recoverable: String get() = words.recoverable

    fun restore(subject: SubjectId): String = words.restore(words.name(subject.value))

    fun name(subject: SubjectId): String = words.name(subject.value)

    private fun subjectOf(act: Act): String = when (val consequence = act.consequence) {
        is Consequence.Reveal -> consequence.target.value
        is Consequence.Enter -> (consequence.place.subject?.value ?: consequence.place.id.value)
        is Consequence.Create -> consequence.subject.value
        is Consequence.Destroy -> consequence.subject.value
        is Consequence.Alter -> consequence.subject.value
        is Consequence.Send -> consequence.subject.value
    }

    companion object {
        private const val PERCENT = 100
        private val Default = ConveySpeech(ConveyanceWords.Default)

        /** The default vocabulary's phrases, for tests and for code with no composition to read. */
        val ESCORTED: String get() = ConveyanceWords.Default.escorted
        val RECOVERABLE: String get() = ConveyanceWords.Default.recoverable
        fun state(state: ActState): String = Default.state(state)
        fun action(act: Act): String = Default.action(act)
    }
}

/**
 * The semantics an Offer gives the element it draws.
 *
 * [announce] marks a state the person has just caused or been carried to (a result, a refusal, an
 * Escort's arrival), as opposed to one the element merely rests in. Only those are live regions: a
 * screen reader that spoke every resting state on every recomposition would be noise, and one that
 * stayed silent about a refusal would leave the person believing nothing happened.
 */
@Suppress("LongParameterList") // Six distinct facts the semantics say; the one caller passes them all by name.
internal fun SemanticsPropertyReceiver.conveyed(
    act: Act,
    state: ActState,
    arrived: Boolean,
    announce: Boolean,
    speech: ConveySpeech,
    onEngage: () -> Unit,
) {
    role = Role.Button
    val said = speech.state(state)
    stateDescription = if (arrived) "${speech.escorted}. $said" else said
    if (announce || arrived) liveRegion = LiveRegionMode.Polite
    onClick(label = speech.action(act)) {
        onEngage()
        true
    }
}
