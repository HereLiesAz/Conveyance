package com.hereliesaz.conveyance.score

/**
 * What one person usually does next, counted on their device and nowhere else.
 *
 * It only ever decides which act is present. It never changes an act's emphasis or weight, never
 * fills anything in and never performs anything: showing what a thing does is design, and leaning on
 * the choice is a dark pattern.
 *
 * The thresholds are judgement: a habit counts after [enough] observations, and only while one act
 * holds more than half of them.
 */
class Habits(private val enough: Int = ENOUGH) {
    private val counts = mutableMapOf<String, MutableMap<String, Int>>()

    /**
     * The person did [act] after [last] (null on arriving) in [place].
     *
     * An act pulled out of what was held is recorded the same way: it is the clearest correction
     * there is.
     */
    fun record(place: String, last: String?, act: String) {
        val after = counts.getOrPut(key(place, last)) { mutableMapOf() }
        after[act] = (after[act] ?: 0) + 1
    }

    /** The habit at this point, or null while there is none. */
    fun usual(place: String, last: String?): String? {
        val after = counts[key(place, last)] ?: return null
        val total = after.values.sum()
        val best = after.maxByOrNull { it.value } ?: return null
        return best.key.takeIf { total >= enough && best.value * 2 > total }
    }

    private fun key(place: String, last: String?) = "$place\u0000${last.orEmpty()}"

    companion object {
        const val ENOUGH = 3
    }
}
