package com.hereliesaz.conveyance.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge

/**
 * How often a value that might be backed by something outside the snapshot system is re-read.
 *
 * A [com.hereliesaz.conveyance.Gate] condition is `() -> Boolean`, deliberately unconstrained -- it
 * can read a plain `var`, a `StateFlow.value`, anything. Most of the time it reads Compose snapshot
 * state and needs no polling at all; this exists for the minority of cases that don't, so a gate
 * never silently freezes because the world it is watching has no way to tell Compose it changed.
 */
internal const val REACTIVITY_POLL_MS = 300L

/**
 * Keeps [read] current, however the thing it reads is backed.
 *
 * Reading a value directly in a composable's body subscribes to snapshot state -- and only
 * snapshot state. A predicate backed by a plain `var` or a `StateFlow.value` changes with nothing
 * to tell Compose to look again, and this framework accepts exactly that kind of unconstrained
 * `() -> Boolean` from a caller in more than one place. With [poll] on, this merges an immediate
 * snapshot-triggered re-read with a slow poll, so both sources of truth reactivate: fast when
 * Compose can see the change, and within one poll interval when it cannot.
 *
 * [poll] is for the caller to turn off when it knows there is nothing outside the snapshot system
 * to watch -- an act with no gates, for one, has nothing that can change. Then the only wake-ups
 * are the ones snapshot state itself causes.
 *
 * [same] says when two reads are the same answer. The default is equality; a caller whose reads
 * are rebuilt as new, equal-in-meaning objects supplies its own, so a rebuild is not a change.
 */
@Composable
internal fun <T> rememberLive(
    key: Any?,
    poll: Boolean = true,
    same: (T, T) -> Boolean = { a, b -> a == b },
    read: () -> T,
): State<T> {
    val value = remember(key) { mutableStateOf(read()) }
    val current = rememberUpdatedState(read)
    LaunchedEffect(key, poll) {
        val evaluate = { current.value() }
        val observed = snapshotFlow { evaluate() }
        val source = if (poll) {
            merge(observed, flow { while (true) { emit(evaluate()); delay(REACTIVITY_POLL_MS) } })
        } else {
            observed
        }
        source.distinctUntilChanged(same).collect { value.value = it }
    }
    return value
}
