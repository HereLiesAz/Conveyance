package com.hereliesaz.conveyance

/**
 * How much is on screen, against how much can be done there.
 *
 * This is Twain's fourth rule made arithmetic — *the personages shall exhibit a sufficient excuse
 * for being there* — and it is the one measurement in the framework that can be taken continuously,
 * without a person, while an application is simply being used.
 *
 * **The naive version of this metric is wrong and worth naming.** Dividing elements by acts punishes
 * any screen holding content, because content is not an affordance: a gallery of fifty photographs
 * is not fifty times worse than a gallery of one. What does not scale with data, and therefore what
 * is worth counting, is **chrome** — the elements that are the product talking rather than the
 * product's subject matter. Content earns its place by being what the person came for. Chrome has to
 * argue for itself.
 *
 * So the number that matters is [chromePerAct]. Two other counts matter more, because they are not
 * matters of taste at all but straightforward defects: an act nobody can reach, and an invitation
 * that leads nowhere.
 */
data class Census(
    /** Acts currently offered on this surface. */
    val acts: Int,
    /** Acts whose element is composed and actually visible. */
    val reachable: Int,
    /** Addressed elements currently composed. */
    val elements: Int,
    /** Elements that offer an act. */
    val inviting: Int,
    /** Elements carrying the subject matter: identifying, reporting, showing a value. */
    val content: Int,
    /**
     * Elements declared [Employment.Ambient]: deliberately not working.
     *
     * Counted per surface so that a screen made mostly of ornament says so ([ambientShare]). There is
     * no quota behind the number and none is implied: how much ground and texture a composition
     * wants is not a count's to judge. What Ambient may not do is work, and an ambient element that
     * offers an act is reported by Conscience as `AmbientThatWorks`, not counted here as ornament.
     */
    val ambient: Int,
    /** Offered, but with nothing on screen to reach it by. */
    val unreachable: List<ActId> = emptyList(),
    /** On screen and inviting, but attached to no act. A promise with nothing behind it. */
    val mute: List<ElementId> = emptyList(),
    /**
     * One address, answered for by more than one composable at once.
     *
     * A deliberate, load-bearing case while a place transition is in flight -- a detail place
     * legitimately shares its subject's address with the thumbnail it grew out of, so the binding
     * has something to resolve underneath it. Outside of that, it is almost always the other thing:
     * two unrelated elements that happen to have picked the same [ElementId], one of them silently
     * shadowing the other in every count and in the audit itself. Reported rather than picked apart,
     * because telling the two cases apart is a judgement this measurement cannot make on its own.
     */
    val contested: List<ElementId> = emptyList(),
) {
    /**
     * Elements that are neither an invitation nor the subject matter nor ornament.
     *
     * Borders, labels about labels, decorative rules, status text nothing acts on. Not automatically
     * wrong — some of it is legitimately load-bearing — but every one of them owes an answer.
     *
     * Never negative. A census whose categories add up to more than [elements] has counted an
     * element twice, and that is reported through [overcounted], not hidden by the clamp here.
     */
    val chrome: Int get() = (elements - inviting - content - ambient).coerceAtLeast(0)

    /**
     * How many more elements the categories claim than there are.
     *
     * Inviting, content and ambient are meant to partition the elements, with chrome the rest. When
     * they do not, some element was counted as two things — typically both inviting and content —
     * and every ratio derived from the census is wrong by that much. 0 for a coherent census.
     */
    val overcounted: Int get() = (inviting + content + ambient - elements).coerceAtLeast(0)

    /** The fraction of the surface that is ornament, or 0 on an empty surface. A statistic, not a limit. */
    val ambientShare: Float get() = if (elements == 0) 0f else ambient.toFloat() / elements

    /**
     * The ratio worth watching.
     *
     * Content is excluded because it scales with data and chrome should not. A screen where this
     * number climbs as the product grows is a screen accreting scaffolding around a fixed set of
     * things a person can actually do — which is the construction zone, arriving one sign at a time.
     */
    val chromePerAct: Float
        get() = if (acts == 0) chrome.toFloat() else chrome.toFloat() / acts

    /** Something offered that cannot be reached is not offered. */
    val hasUnreachableActs: Boolean get() = unreachable.isNotEmpty()

    /** An invitation with no act behind it teaches a rule that is not true. */
    val hasMuteInvitations: Boolean get() = mute.isNotEmpty()

    /** Two elements answering to one address is worth a look, whether or not it turns out to be a bug. */
    val hasContestedAddresses: Boolean get() = contested.isNotEmpty()

    override fun toString(): String =
        "Census(acts=$acts reachable=$reachable elements=$elements " +
            "content=$content chrome=$chrome chromePerAct=$chromePerAct" +
            if (contested.isEmpty()) ")" else " contested=${contested.size})"

    companion object {
        /**
         * Where chrome stops being scaffolding and starts being a construction site.
         *
         * Deliberately generous, and deliberately not a hard limit. Surplusage is matter that can be
         * struck without loss, and no counter can tell which of these could be struck — only a
         * person can. Crossing this line means the surface owes an explanation, not that it is
         * wrong.
         *
         * Four is a judgement, not a measurement: nothing was fitted to produce it. It reads as
         * "more than four scaffolding elements for every thing a person can do".
         */
        const val CROWDED = 4f
    }
}
