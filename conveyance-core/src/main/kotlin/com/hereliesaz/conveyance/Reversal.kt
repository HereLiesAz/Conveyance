package com.hereliesaz.conveyance

/**
 * How long a destroyed subject stays recoverable, and why that is not one constant.
 *
 * Reversibility comes before confirmation in this framework: a destruction that has an inverse
 * ([Act.destroy]) leaves a residue in place and keeps the door open behind the person, instead of
 * interrupting them first to ask whether they are sure. The window is the other half of that
 * bargain, so it has to be sized like it means it.
 *
 * **What drives it.** [Scope] — how much of the person's world the act touched — and whether an
 * inverse exists at all. [Weight] cannot drive it: every destruction is [Weight.Heavy] whatever its
 * scope (a destruction never sinks below its class base), so a window keyed on weight could only
 * ever return one value. Renaming a document's colour and wiping an account are the same weight
 * and must not get the same few seconds.
 *
 * An irreversible destruction ([Act.destroyIrreversibly]) has nothing to recover, so it has no
 * window: 0. The stakes of such an act are carried by its weight and by what the screen says, never
 * by a residue that could not restore anything.
 *
 * **Where the numbers come from.** They are judgement, not measurement: no study sits behind four,
 * ten, thirty or sixty seconds. They are ordered (strictly longer as more is at stake) and
 * generous at the top, because a person who has just destroyed something significant often does
 * not notice immediately and the cost of holding a residue longer is a little screen space, while
 * the cost of releasing it early is their work. A product that knows better tunes them through
 * [Windows]; the defaults are [Windows.Default].
 */
object Reversal {

    /** The recovery window for each [Scope], in milliseconds. Strictly increasing with scope. */
    data class Windows(
        val detail: Long,
        val item: Long,
        val collection: Long,
        val everything: Long,
    ) {
        init {
            require(detail > 0) { "A window of $detail ms leaves nothing to recover: $this" }
            require(detail < item && item < collection && collection < everything) {
                "A larger scope must be recoverable for longer than a smaller one: $this"
            }
        }

        /** The window for a reversible destruction of this [scope]. */
        fun of(scope: Scope): Long = when (scope) {
            Scope.Detail -> detail
            Scope.Item -> item
            Scope.Collection -> collection
            Scope.Everything -> everything
        }

        companion object {
            /** Judgement values: 4 s, 10 s, 30 s, 60 s. See [Reversal]. */
            val Default = Windows(detail = 4_000, item = 10_000, collection = 30_000, everything = 60_000)
        }
    }

    /** The window for a reversible destruction of [scope], in milliseconds. */
    fun windowMillis(scope: Scope, windows: Windows = Windows.Default): Long = windows.of(scope)

    /**
     * The window for a specific destruction, which knows its own scope and whether it can be undone.
     *
     * 0 for a destruction with no inverse: there is nothing to hold open.
     */
    fun windowMillis(act: Act, windows: Windows = Windows.Default): Long {
        require(act.consequence is Consequence.Destroy) {
            "Only a destruction leaves a residue: ${act.id} is a ${act.verb}."
        }
        return if (act.inverse == null) 0L else windows.of(act.scope)
    }

    /**
     * The window for a [weight], as the single value it used to carry.
     *
     * Maps Light, Medium and Heavy onto the Detail, Item and Collection windows, which reproduces
     * the figures this overload always returned. It cannot tell a collection from the whole account
     * or an irreversible destruction from a reversible one.
     */
    @Deprecated(
        "Weight cannot see a destruction's scope or whether it has an inverse; " +
            "use windowMillis(act) or windowMillis(scope).",
        ReplaceWith("Reversal.windowMillis(act)"),
    )
    fun windowMillis(weight: Weight): Long = when (weight) {
        Weight.Light -> Windows.Default.detail
        Weight.Medium -> Windows.Default.item
        Weight.Heavy -> Windows.Default.collection
    }
}
