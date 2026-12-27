package com.hereliesaz.conveyance.score

import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.Label
import com.hereliesaz.conveyance.Route
import com.hereliesaz.conveyance.Step
import com.hereliesaz.conveyance.Verb

/** Something the score leaves unanswered, where, and what answers it. */
data class Hole(val at: String, val problem: String) {
    override fun toString() = "$at: $problem"
}

/**
 * Every hole in the plan, found before anything is drawn. An empty list is a score that can be run.
 */
fun Score.check(): List<Hole> {
    val holes = duplicates() + beginnings() + references() + names() + gates() + leads() + reversals()
    // Compiling reports what core refuses; it is only meaningful once every reference resolves.
    return if (holes.isEmpty()) compiles() else holes
}

private fun Score.duplicates(): List<Hole> =
    places.map { it.id }.repeated().map { Hole(it, "two places share this name") } +
        acts.map { it.id }.repeated().map { Hole(it, "two acts share this name; an act is one thing everywhere") }

private fun List<String>.repeated(): List<String> = groupingBy { it }.eachCount().filterValues { it > 1 }.keys.toList()

/** A tale arrives somewhere: there is a beginning, and every other place can be reached from one. */
private fun Score.beginnings(): List<Hole> {
    val reached = places.filter { it.root }.map { it.id }.toMutableSet()
    if (reached.isEmpty()) return listOf(Hole(name, "no root: nowhere for a person to begin"))
    var grew = true
    while (grew) {
        grew = false
        for (place in places.filter { it.id in reached }) {
            for (act in place.acts) {
                if (act.verb == Verb.Enter && act.to != null && reached.add(act.to)) grew = true
            }
        }
    }
    val lost = places.filter { it.id !in reached }.map { Hole(it.id, "no act leads here from a root") }
    val empty = places.filter { it.acts.isEmpty() && it.subjects.isEmpty() }
        .map { Hole(it.id, "a place that holds nothing and offers nothing") }
    return lost + empty
}

private fun Score.references(): List<Hole> {
    val subjects = places.flatMap { it.subjects }.toSet()
    return acts.flatMap { act ->
        buildList {
            if (act.verb == Verb.Enter && places.none { it.id == act.to }) add("enters \"${act.to}\", not a place")
            act.subject?.takeIf { it !in subjects }?.let { add("is about \"$it\", which no place holds") }
            act.to?.takeIf { act.verb == Verb.Send && it !in subjects }
                ?.let { add("sends to \"$it\", which no place holds") }
            act.then?.takeIf { next -> placeOf(act).acts.none { it.id == next } }
                ?.let { add("is followed by \"$it\", which is not offered in the same place") }
            act.undoneBy?.takeIf { act(it) == null }?.let { add("is undone by \"$it\", which is not declared") }
        }.map { Hole(act.id, it) }
    }
}

/** Names, labels and values are fine; a name that explains the interface is not. */
private fun Score.names(): List<Hole> = acts.mapNotNull { act ->
    try {
        Label(act.id)
        null
    } catch (refused: IllegalArgumentException) {
        Hole(act.id, refused.message ?: "narrates the interface")
    }
}

/** Gates have addresses, and behind each address something can be done. */
private fun Score.gates(): List<Hole> {
    val needed = acts.flatMap { it.needs }.distinct()
    val unaddressed = needed.filter { addressOf(it) == null }
        .map { Hole(it, "nothing opens this gate: give an act opens(\"$it\"), or declare it outside(\"$it\", at)") }
    if (unaddressed.isNotEmpty() || acts.any { act -> act.undoneBy != null && act(act.undoneBy) == null }) {
        return unaddressed
    }
    val everythingShut = acts.mapNotNull { runCatching { compile(it.id, unmet = { true }) }.getOrNull() }
    val byElement = everythingShut.associateBy { actElement(it.id.value) }
    return everythingShut.mapNotNull { goal ->
        val step = Route.from(goal) { byElement[it] }
        val stranded = (step as? Step.Stranded)?.gate?.id ?: return@mapNotNull null
        if (stranded in outside) null else Hole(goal.id.value, "can never be done: \"$stranded\" leads nowhere")
    }
}

/**
 * Where a place offers several acts, the plan has to say which is needed first: nothing has been
 * learned about a person on their first visit.
 */
private fun Score.leads(): List<Hole> = places.flatMap { place ->
    val openers = place.acts.filter { it.opens.isNotEmpty() }.map { it.id }.toSet()
    // Nobody arrives to destroy something, or to open a gate they have not met.
    val firsts = place.acts.filter { it.id !in openers && it.verb != Verb.Destroy }
    val strongest = firsts.minByOrNull { it.emphasis.ordinal }?.emphasis
    val heroes = place.acts.count { it.emphasis == ActEmphasis.Heroic }
    buildList {
        if (!place.fixed && firsts.count { it.emphasis == strongest } > 1) {
            add(Hole(place.id, "cannot tell which act is needed first; give one of them more emphasis"))
        }
        if (heroes > 1) add(Hole(place.id, "$heroes Heroic acts: a screen has one title"))
    }
}

/** Undo before confirmation. */
private fun Score.reversals(): List<Hole> = acts.mapNotNull { act ->
    when {
        act.verb == Verb.Destroy && act.undoneBy == null && !act.irreversible ->
            Hole(act.id, "destroys without a way back: declare undoneBy(...), or irreversible() if none exists")
        act.irreversible && act.undoneBy != null -> Hole(act.id, "is declared both irreversible and undone")
        act.lasting && act.undoneBy == null -> Hole(act.id, "goes on happening with no way to end it")
        else -> null
    }
}

private fun Score.compiles(): List<Hole> = acts.mapNotNull { act ->
    try {
        compile(act.id)
        null
    } catch (refused: IllegalArgumentException) {
        Hole(act.id, refused.message ?: "refused by the core")
    }
}
