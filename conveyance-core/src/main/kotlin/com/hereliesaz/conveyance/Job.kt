package com.hereliesaz.conveyance

/**
 * What an element is for.
 *
 * Resourceful minimalism is deliberately generative here: a working element must do at least four
 * real jobs. The point is not tidiness or austerity. The constraint forces the designer to rethink
 * one-purpose chrome, combine responsibilities, and invent richer elements that teach more of the
 * interface through use.
 *
 * Some jobs are declared only when the framework cannot see them. Others are derived from the live
 * semantic graph. In particular, an Element targeted by an Act is genuinely doing the job [Receive]
 * and should get credit for it without making the developer repeat that fact.
 */
enum class Job(
    /** What doing this job means, in the words the documentation uses for it. */
    val meaning: String,
) {
    /** Offers an act. */
    Invite("Offers an act."),

    /** Shows current state. */
    Report("Shows current state."),

    /** Tells you where you are. */
    Locate("Tells you where you are."),

    /** Distinguishes one subject from another. */
    Identify("Distinguishes one subject from another."),

    /** Binds things together. */
    Group("Binds things together."),

    /** Marks a boundary. */
    Separate("Marks a boundary."),

    /** Shows work happening. */
    Progress("Shows work happening."),

    /** Shows work completed. */
    Confirm("Shows work completed."),

    /** Shows risk. */
    Warn("Shows risk."),

    /** Moves you. */
    Navigate("Moves you."),

    /** Stops what it started. */
    Interrupt("Stops what it started."),

    /** Receives the visible consequence of an Act. Derived from the Act graph when observable. */
    Receive("Receives the visible consequence of an Act.");

    companion object {
        /**
         * How many jobs there are.
         *
         * The one place the number lives. Documentation that states it should be generated from
         * [glossary] or checked against this, not retyped: a count typed by hand is how a catalogue
         * of twelve ends up described as eleven.
         */
        val count: Int get() = entries.size

        /** Every job and its meaning, in declaration order. */
        fun glossary(): List<Pair<Job, String>> = entries.map { it to it.meaning }
    }
}

/** Why an element is on screen at all. */
sealed interface Employment {

    companion object {
        /**
         * The fewest distinct jobs a [Working] element may do.
         *
         * A creative constraint, not a measurement: it is high enough that a one-purpose control has
         * to be rethought and low enough that a rich one clears it without padding.
         */
        const val MINIMUM_JOBS = 4
    }

    /**
     * Doing real work. Four distinct jobs is the minimum ([MINIMUM_JOBS]).
     *
     * This is a creative constraint, not an organizational quota. If an element cannot honestly do
     * four jobs, the intended response is to reimagine the element: merge it, transform it, let it
     * carry state or identity, make it the place a consequence lands, or otherwise give it a richer
     * role in the interface.
     */
    class Working(jobs: Set<Job>) : Employment {
        /** A private copy: the constraint was checked against these jobs, and nobody can change them after. */
        val jobs: Set<Job> = jobs.toSet()

        constructor(vararg jobs: Job) : this(jobs.toSet())

        init {
            require(this.jobs.size >= MINIMUM_JOBS) {
                "A working element needs at least $MINIMUM_JOBS distinct jobs. " +
                    "Reimagine it rather than padding the declaration: ${this.jobs}"
            }
        }

        override fun equals(other: Any?) = other is Working && other.jobs == jobs

        override fun hashCode() = jobs.hashCode()

        override fun toString() = "Working(${jobs.joinToString(", ")})"
    }

    /**
     * Deliberately not operational: ground, texture, breathing room, ornament, atmosphere, or another
     * intentionally non-working part of the composition.
     *
     * Ambient is not a loophole for weak controls; it means the thing is not pretending to be a
     * working element in the first place.
     */
    data object Ambient : Employment
}
