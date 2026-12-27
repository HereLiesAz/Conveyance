package com.hereliesaz.conveyance.score

import com.hereliesaz.conveyance.Refusal

/**
 * What is true right now. The application reports it; nothing here is guessed.
 */
data class Moment(
    val place: String,
    /** The act or subject under the person's hand, or being read. */
    val inHand: String? = null,
    /** Acts whose work is under way. */
    val running: Set<String> = emptySet(),
    val refused: Map<String, Refusal> = emptyMap(),
    /** Gates currently shut. */
    val shut: Set<String> = emptySet(),
    /** The act the person completed last. */
    val last: String? = null,
    /** Destructions still inside their recovery window. */
    val recoverable: Set<String> = emptySet(),
    /** Lasting acts still in effect. */
    val ongoing: Set<String> = emptySet(),
    /** How many of each subject exist. A subject left out is taken to exist. */
    val counts: Map<String, Int> = emptyMap(),
    val offline: Boolean = false,
    /** What the person brought out of what was held, and has not yet used. */
    val pulled: Set<String> = emptySet(),
) {
    fun exists(subject: String): Boolean = counts[subject] != 0
}
