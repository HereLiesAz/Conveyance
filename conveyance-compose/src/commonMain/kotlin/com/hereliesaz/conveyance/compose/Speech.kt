// The file holds the spoken layer: the vocabulary object and the semantics receiver that uses it.
@file:Suppress("MatchingDeclarationName")

package com.hereliesaz.conveyance.compose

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

/**
 * What the model says, as words, for the one audience that cannot see the motion.
 *
 * The visual surface carries no text on purpose (`access.semantic-layer`): the Act already knows its
 * consequence, its gate and its state, so the words are generated here from those facts and are never
 * written by the application. Everything is derived from the model; nothing is a caption.
 *
 * The vocabulary is small and fixed so that the same state is always said the same way.
 */
internal object ConveySpeech {

    private const val PERCENT = 100

    /** Said on an element an Escort has just carried the person to. */
    const val ESCORTED = "Needed to continue"

    /** Said on a residue: the subject is gone from the list and the window to restore it is open. */
    const val RECOVERABLE = "Deleted, can be restored"

    /** What activating this act does, from its verb and what it is about. */
    fun action(act: Act): String {
        val subject = subjectOf(act)
        return when (act.consequence) {
            is Consequence.Reveal -> "Show $subject"
            is Consequence.Enter -> "Open $subject"
            is Consequence.Create -> "Create $subject"
            is Consequence.Destroy -> "Delete $subject"
            is Consequence.Alter -> "Change $subject"
            is Consequence.Send -> "Send $subject"
        }
    }

    /** Where the act is in its life, in the words a person would use for it. */
    fun state(state: ActState): String = when (state) {
        ActState.Ready -> "Ready"
        is ActState.Blocked -> "Unavailable, needs ${state.gate.id}"
        is ActState.Yielding -> state.extent
            ?.let { "Working, ${(it * PERCENT).toInt()} percent" }
            ?: "Working"
        ActState.Settled -> "Done"
        is ActState.Refused -> "Failed, ${refusal(state.refusal)}" +
            if (state.retryable) ", can try again" else ""
    }

    private fun refusal(refusal: Refusal): String = when (refusal) {
        Refusal.Unreachable -> "could not be reached"
        Refusal.Denied -> "was refused"
        Refusal.Conflicted -> "conflicted with another change"
        Refusal.Expired -> "no longer holds"
        Refusal.Invalid -> "was not accepted"
        Refusal.Interrupted -> "stopped part-way"
    }

    private fun subjectOf(act: Act): String = when (val consequence = act.consequence) {
        is Consequence.Reveal -> consequence.target.value
        is Consequence.Enter -> (consequence.place.subject?.value ?: consequence.place.id.value)
        is Consequence.Create -> consequence.subject.value
        is Consequence.Destroy -> consequence.subject.value
        is Consequence.Alter -> consequence.subject.value
        is Consequence.Send -> consequence.subject.value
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
@Suppress("LongParameterList") // Five distinct facts the semantics say; the one caller passes them all by name.
internal fun SemanticsPropertyReceiver.conveyed(
    act: Act,
    state: ActState,
    arrived: Boolean,
    announce: Boolean,
    onEngage: () -> Unit,
) {
    role = Role.Button
    val said = ConveySpeech.state(state)
    stateDescription = if (arrived) "${ConveySpeech.ESCORTED}. $said" else said
    if (announce || arrived) liveRegion = LiveRegionMode.Polite
    onClick(label = ConveySpeech.action(act)) {
        onEngage()
        true
    }
}
