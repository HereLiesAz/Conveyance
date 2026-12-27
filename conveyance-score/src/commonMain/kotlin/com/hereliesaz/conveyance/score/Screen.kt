package com.hereliesaz.conveyance.score

import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.Verb
import com.hereliesaz.conveyance.Weight

/** Why something is on screen. Nothing is there without one. It is for the builder, never printed. */
enum class Why {
    /** Under the person's hand: nothing leaves from there. */
    InHand,

    /** Its work is under way. */
    Running,

    /** It was refused and is holding the reason. */
    Refused,

    /** What was destroyed can still be brought back. */
    TakeBack,

    /** The person brought it out. */
    Pulled,

    /** Something lasting is in effect and this ends it. */
    Ongoing,

    /** What the person most plausibly does now. */
    Next,

    /** The thing to do first, so that the next act can be done. */
    Opens,

    /** What a present act is about or goes to. */
    Subject,

    /** The place is always shown whole. */
    Fixed,
}

/**
 * One thing on screen, with what a person needs to know before touching it.
 *
 * Guarding the other edge: showing only what is needed must not hide what will happen. So a present
 * act always carries whether it can be taken back, what it costs, and what stands in its way.
 */
data class Present(
    val id: String,
    val why: Why,
    /** Null for a subject. */
    val act: ActFacts? = null,
)

data class ActFacts(
    val verb: Verb,
    val weight: Weight,
    val reversible: Boolean,
    /** The shut gate, if any. Touching a blocked act carries the person to [Score.addressOf] it. */
    val blockedBy: String? = null,
    /** It needs a connection there is not one of; it waits on the line until there is. */
    val hangs: Boolean = false,
    val running: Boolean = false,
    val refusal: Refusal? = null,
)

/** The screen at one moment: what is there, and what the place holds that is not. */
data class Screen(
    val place: String,
    val present: List<Present>,
    /** Declared here and not needed now. Not dimmed and not moved down: not there. One gesture away. */
    val held: List<String>,
) {
    fun shows(id: String): Boolean = present.any { it.id == id }

    /** What the one gesture brings out, narrowed by [query] against names. */
    fun recall(query: String = ""): List<String> = held.filter { it.contains(query.trim(), ignoreCase = true) }
}

/**
 * Compose the screen this moment needs.
 *
 * [before] is what was there a moment ago: what stays keeps its place in the order, and what is under
 * the person's hand does not leave.
 */
fun Score.screen(moment: Moment, habits: Habits = Habits(), before: Screen? = null): Screen {
    val place = requireNotNull(place(moment.place)) { "No place \"${moment.place}\" in $name." }
    val needed = LinkedHashMap<String, Why>()
    fun need(id: String, why: Why) {
        if (id !in needed) needed[id] = why
    }

    moment.inHand?.takeIf { before?.shows(it) == true }?.let { need(it, Why.InHand) }
    place.acts.filter { it.id in moment.running }.forEach { need(it.id, Why.Running) }
    place.acts.filter { it.id in moment.refused }.forEach { need(it.id, Why.Refused) }
    place.acts.filter { it.id in moment.recoverable }.mapNotNull { it.undoneBy }.forEach { need(it, Why.TakeBack) }
    acts.filter { it.lasting && it.id in moment.ongoing }.mapNotNull { it.undoneBy }
        .forEach { need(it, Why.Ongoing) }

    moment.pulled.filter { id -> place.acts.any { it.id == id } || id in place.subjects }
        .forEach { need(it, Why.Pulled) }

    // While work is under way or an answer is waiting, that is what the person is doing.
    val occupied = needed.values.any { it == Why.Running || it == Why.Refused }
    if (!occupied) next(place, moment, habits)?.let { need(it.id, Why.Next) }
    if (place.fixed) {
        place.acts.forEach { need(it.id, Why.Fixed) }
        place.subjects.forEach { need(it, Why.Fixed) }
    }
    openers(needed.keys.toList(), moment).forEach { need(it, Why.Opens) }
    needed.keys.toList().mapNotNull(::act)
        .flatMap { listOfNotNull(it.subject, it.to.takeIf { _ -> it.verb == Verb.Send }) }
        .filter { moment.exists(it) }
        .forEach { need(it, Why.Subject) }
    // A place with things in it and nothing to do is there to be read.
    if (needed.isEmpty()) place.subjects.filter { moment.exists(it) }.forEach { need(it, Why.Subject) }

    val kept = before?.takeIf { it.place == place.id }?.present?.map { it.id }.orEmpty()
    val order = kept.filter { it in needed } + needed.keys.filter { it !in kept }
    val present = order.map { id -> Present(id, needed.getValue(id), act(id)?.let { facts(it, moment) }) }
    val held = (place.acts.map { it.id } + place.subjects).distinct().filter { it !in needed }
    return Screen(place.id, present, held)
}

/** Never offer what cannot be done: an act on something that does not exist is not available. */
private fun ScoreAct.possible(moment: Moment): Boolean {
    val about = subject
    if (verb != Verb.Create && about != null && !moment.exists(about)) return false
    return verb != Verb.Send || to == null || moment.exists(to)
}

/**
 * The one act needed now: the person's habit, else what the plan says follows the last act, else the
 * strongest declared act that is neither a destruction nor a way through a gate. An empty collection asks to be filled first.
 */
private fun Score.next(place: ScorePlace, moment: Moment, habits: Habits): ScoreAct? {
    val open = place.acts.filter { it.possible(moment) && it.id !in moment.recoverable }
    val missing = place.subjects.filter { !moment.exists(it) }
    val fill = open.firstOrNull { it.verb == Verb.Create && it.subject in missing }
    val usual = habits.usual(place.id, moment.last)?.let { id -> open.firstOrNull { it.id == id } }
    val planned = moment.last?.let(::act)?.then?.let { id -> open.firstOrNull { it.id == id } }
    val lead = open.filter { it.opens.isEmpty() && it.verb != Verb.Destroy }.minByOrNull { it.emphasis.ordinal }
    return fill ?: usual ?: planned ?: lead ?: open.firstOrNull()
}

/** For each blocked act among [ids], the first thing along its gates that can be done now. */
private fun Score.openers(ids: List<String>, moment: Moment): List<String> = ids.mapNotNull { id ->
    var at = act(id) ?: return@mapNotNull null
    val seen = mutableSetOf(at.id)
    while (true) {
        val gate = at.needs.firstOrNull { it in moment.shut } ?: break
        val opener = opener(gate)?.takeIf { seen.add(it.id) } ?: break
        at = opener
    }
    at.id.takeIf { it != id && at in (place(moment.place)?.acts.orEmpty()) }
}

private fun Score.facts(act: ScoreAct, moment: Moment): ActFacts {
    val compiled = compile(act.id, unmet = { it in moment.shut })
    return ActFacts(
        verb = act.verb,
        weight = compiled.weight,
        reversible = compiled.reversible,
        blockedBy = compiled.blockingGate()?.id,
        hangs = moment.offline && act.crossesNetwork,
        running = act.id in moment.running,
        refusal = moment.refused[act.id],
    )
}
