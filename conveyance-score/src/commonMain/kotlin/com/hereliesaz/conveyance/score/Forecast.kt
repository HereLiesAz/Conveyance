package com.hereliesaz.conveyance.score

import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.Verb

/** A moment the product will meet, named. */
data class Situation(val title: String, val moment: Moment)

/**
 * Every situation the declaration implies: arriving, each collection empty, each gate shut, each act
 * running, refused, offline, taken back or still in effect. They are derived, so none is forgotten.
 */
fun Score.situations(): List<Situation> = places.flatMap { place ->
    val here = Moment(place.id)
    fun of(title: String, moment: Moment) = Situation("${place.id}: $title", moment)
    buildList {
        add(of("on arriving", here))
        place.subjects.forEach { add(of("no $it", here.copy(counts = mapOf(it to 0)))) }
        place.acts.flatMap { it.needs }.distinct()
            .forEach { add(of("$it shut", here.copy(shut = setOf(it)))) }
        place.acts.forEach { act ->
            val id = act.id
            add(of("$id running", here.copy(running = setOf(id))))
            add(of("$id refused", here.copy(refused = mapOf(id to Refusal.Unreachable))))
            add(of("after $id", here.copy(last = id)))
            if (act.crossesNetwork) add(of("offline before $id", here.copy(offline = true)))
            if (act.verb == Verb.Destroy && !act.irreversible) {
                add(of("$id can be taken back", here.copy(last = id, recoverable = setOf(id))))
            }
            if (act.lasting) add(of("$id in effect", here.copy(last = id, ongoing = setOf(id))))
        }
    }
}

/**
 * The screen in words, for a builder that cannot see it: what is there and why, and what is held.
 */
fun Screen.narrate(): String {
    val there = present.joinToString("; ") { item ->
        val facts = item.act ?: return@joinToString "${item.id} (${item.why})"
        val notes = listOfNotNull(
            facts.verb.name,
            facts.weight.name,
            if (facts.reversible) null else "cannot be taken back",
            facts.blockedBy?.let { "blocked by $it" },
            if (facts.hangs) "waits for a connection" else null,
            facts.refusal?.let { "refused: $it" },
        )
        "${item.id} (${item.why}: ${notes.joinToString()})"
    }
    val rest = if (held.isEmpty()) "nothing" else held.joinToString()
    return "there: ${there.ifEmpty { "nothing" }}. held: $rest."
}

/** Every situation and its screen, as text. */
fun Score.forecast(): String = situations().joinToString("\n") { "${it.title} — ${screen(it.moment).narrate()}" }
