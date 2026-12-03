package com.hereliesaz.conveyance.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.hereliesaz.conveyance.SubjectId

/**
 * One photograph, and whose hands it is in.
 *
 * A sent photograph stays in the roll as a row held by its recipient rather than leaving the list.
 * That is what lets the place it was opened from shrink back into a slot that really exists, and what
 * gives the Send's inverse something to act on: a recall is only an act if there is something to
 * recall. Which picture it is follows from [number] ([Photographs.of]).
 */
data class Shot(val number: Int, val holder: String? = null) {
    val subject: SubjectId get() = SubjectId("photo.$number")
}

/**
 * Everything the gallery remembers, in one value that survives rotation and process recreation.
 *
 * It is hoisted above [Places][com.hereliesaz.conveyance.compose.Places] and saved through
 * [Saver], because state kept in a composable under the stack is rebuilt every time the platform
 * recreates the activity, and a person's photographs are not the platform's to reset.
 */
class GalleryState(initialShots: List<Shot>, initialMinted: Int, initialChosen: String?) {

    val shots: SnapshotStateList<Shot> = mutableStateListOf<Shot>().also { it.addAll(initialShots) }

    var minted: Int by mutableStateOf(initialMinted)
        private set

    /** The person the next send goes to, by [Person.id]. */
    var chosen: String? by mutableStateOf(initialChosen)

    fun find(number: Int): Shot? = shots.firstOrNull { it.number == number }

    fun nextSubject(): SubjectId = SubjectId("photo.${minted + 1}")

    fun mint() {
        minted += 1
        shots.add(Shot(minted))
    }

    fun hand(number: Int, to: String) = replace(number) { it.copy(holder = to) }

    fun recall(number: Int) = replace(number) { it.copy(holder = null) }

    /** Removed from the list before this returns: a residue is only drawn for a subject that has left it. */
    fun discard(number: Int) {
        shots.removeAll { it.number == number }
    }

    fun restore(shot: Shot) {
        if (find(shot.number) == null) shots.add(shot.copy(holder = null))
    }

    fun heldBy(person: String): Int = shots.count { it.holder == person }

    /** The last photograph in the roll that [person] holds, which is what their face shows. */
    fun latestHeldBy(person: String): Shot? = shots.lastOrNull { it.holder == person }

    private fun replace(number: Int, change: (Shot) -> Shot) {
        val at = shots.indexOfFirst { it.number == number }
        if (at >= 0) shots[at] = change(shots[at])
    }

    companion object {
        fun of(initial: Int) = GalleryState((1..initial).map { Shot(it) }, initial, null)

        fun numberOf(subject: SubjectId): Int = subject.value.substringAfterLast('.').toIntOrNull() ?: 0

        /** Minted count, chosen person (empty for none), then one `number:holder` entry per photograph. */
        val Saver: Saver<GalleryState, List<String>> = Saver(
            save = { state ->
                listOf(state.minted.toString(), state.chosen.orEmpty()) +
                    state.shots.map { "${it.number}:${it.holder.orEmpty()}" }
            },
            restore = { saved ->
                val minted = saved.getOrNull(0)?.toIntOrNull()
                if (minted == null) {
                    null
                } else {
                    GalleryState(
                        initialShots = saved.drop(2).mapNotNull { entry ->
                            val number = entry.substringBefore(':').toIntOrNull() ?: return@mapNotNull null
                            Shot(number, entry.substringAfter(':', "").ifEmpty { null })
                        },
                        initialMinted = minted,
                        initialChosen = saved.getOrNull(1)?.ifEmpty { null },
                    )
                }
            },
        )
    }
}
