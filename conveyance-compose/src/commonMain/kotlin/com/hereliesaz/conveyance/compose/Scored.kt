package com.hereliesaz.conveyance.compose

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.Reversal
import com.hereliesaz.conveyance.Verb
import com.hereliesaz.conveyance.score.Habits
import com.hereliesaz.conveyance.score.Moment
import com.hereliesaz.conveyance.score.Present
import com.hereliesaz.conveyance.score.Score
import com.hereliesaz.conveyance.score.Screen
import com.hereliesaz.conveyance.score.compile
import com.hereliesaz.conveyance.score.screen
import com.hereliesaz.conveyance.score.subjectElement
import kotlinx.coroutines.delay

/** What only the application knows: which gates are shut, how much there is, whether it is connected. */
data class World(
    val shut: Set<String> = emptySet(),
    val counts: Map<String, Int> = emptyMap(),
    val offline: Boolean = false,
)

/**
 * A person's way through a [score]: where they are, what is under way, what can still be taken back.
 *
 * [behaviour] is the product's own work, bound by act name.
 */
@Stable
class ScoreSession(
    val score: Score,
    val habits: Habits = Habits(),
    private val behaviour: suspend (String) -> Outcome = { Outcome.Done },
) {
    private var path by mutableStateOf(listOf(score.places.first { it.root }.id))
    private var running by mutableStateOf(emptySet<String>())
    private var refused by mutableStateOf(emptyMap<String, Refusal>())
    private var last by mutableStateOf<String?>(null)
    private var ongoing by mutableStateOf(emptySet<String>())
    private var pulled by mutableStateOf(emptySet<String>())
    private var inHand by mutableStateOf<String?>(null)

    /** Destructions still inside their window. */
    var recoverable by mutableStateOf(emptySet<String>())
        private set

    val place: String get() = path.last()

    val canReturn: Boolean get() = path.size > 1

    fun moment(world: World = World()) = Moment(
        place = place,
        inHand = inHand,
        running = running,
        refused = refused,
        shut = world.shut,
        last = last,
        recoverable = recoverable,
        ongoing = ongoing,
        counts = world.counts,
        offline = world.offline,
        pulled = pulled,
    )

    fun back() {
        if (canReturn) path = path.dropLast(1)
    }

    /** Bring something held onto the screen. It is never performed for the person. */
    fun pull(id: String) {
        pulled = pulled + id
    }

    fun hold(id: String?) {
        inHand = id
    }

    fun lapse(act: String) {
        recoverable = recoverable - act
    }

    suspend fun perform(id: String): Outcome {
        running = running + id
        refused = refused - id
        val outcome = try {
            behaviour(id)
        } finally {
            running = running - id
        }
        when (outcome) {
            Outcome.Done -> done(id)
            is Outcome.Failed -> refused = refused + (id to outcome.refusal)
        }
        return outcome
    }

    private fun done(id: String) {
        val act = score.act(id) ?: return
        habits.record(place, last, id)
        val undone = score.acts.filter { it.undoneBy == id }.map { it.id }.toSet()
        recoverable = recoverable - undone
        ongoing = ongoing - undone
        if (act.verb == Verb.Destroy && act.undoneBy != null) recoverable = recoverable + id
        if (act.lasting) ongoing = ongoing + id
        pulled = pulled - id
        last = id
        val entered = act.to
        if (act.verb == Verb.Enter && entered != null) {
            path = path + entered
            last = null
        }
    }
}

/**
 * The screen a [ScoreSession] needs right now, and nothing else.
 *
 * What the place holds beyond that comes out by one gesture, the same everywhere: a long press on
 * open ground, or `/`. Choosing something there puts it on the screen; it does not run it.
 *
 * [control] draws an act inside its [Offer], so all of its states are the product's to render.
 * Must sit inside a [ConveyanceHost].
 */
@Composable
@Suppress("LongParameterList")
fun ScoreStage(
    session: ScoreSession,
    world: World,
    modifier: Modifier = Modifier,
    subject: @Composable (String) -> Unit = { BasicText(it) },
    control: @Composable ActScope.(Present) -> Unit = { PlainControl(it) },
) {
    val before = remember(session) { Before() }
    val screen = session.score.screen(session.moment(world), session.habits, before.screen)
    SideEffect { before.screen = screen }
    var recalling by remember(session, session.place) { mutableStateOf(false) }

    PlatformBackHandler(enabled = recalling || session.canReturn) {
        if (recalling) recalling = false else session.back()
    }
    session.recoverable.forEach { id ->
        key(id) {
            LaunchedEffect(id) {
                delay(Reversal.windowMillis(session.score.compile(id)))
                session.lapse(id)
            }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .testTag(GROUND)
            .pointerInput(session) { detectTapGestures(onLongPress = { recalling = !recalling }) }
            .semantics {
                onLongClick("Everything here") {
                    recalling = !recalling
                    true
                }
            }
            .onKeyEvent {
                val asked = it.type == KeyEventType.KeyUp && it.key == Key.Slash
                if (asked) recalling = true
                asked
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            screen.present.forEach { item ->
                key(screen.place, item.id) { Item(session, world, item, subject, control) }
            }
            if (recalling) {
                Held(screen) {
                    session.pull(it)
                    recalling = false
                }
            }
        }
    }
}

@Composable
@Suppress("LongParameterList")
private fun Item(
    session: ScoreSession,
    world: World,
    item: Present,
    subject: @Composable (String) -> Unit,
    control: @Composable ActScope.(Present) -> Unit,
) {
    // Nothing leaves from under a hand: a press is reported without being consumed.
    val touched = Modifier.pointerInput(item.id) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            session.hold(item.id)
            waitForUpOrCancellation(PointerEventPass.Initial)
            session.hold(null)
        }
    }.testTag(item.id)

    if (item.act == null) {
        Box(touched.element(subjectElement(item.id))) { subject(item.id) }
    } else {
        val act = session.score.compile(item.id, unmet = { it in world.shut }, perform = session::perform)
        Offer(act, touched) {
            Box(Modifier.clickable { engage() }) { control(item) }
        }
    }
}

/** The default control: a name, a heavier edge for a heavier act, and the refusal it is holding. */
@Composable
private fun ActScope.PlainControl(item: Present) {
    val facts = item.act ?: return
    val edge = if (facts.reversible) Color.Gray else Color.Black
    val refusal = facts.refusal?.let { " · $it" }.orEmpty()
    BasicText(
        item.id + refusal,
        Modifier.border((weight.ordinal + 1).dp, edge).padding(12.dp),
    )
}

/** Everything the place holds that is not on the screen, narrowed by typing. Names only. */
@Composable
private fun Held(screen: Screen, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicTextField(query, { query = it }, Modifier.testTag(SEARCH).border(1.dp, Color.Gray).padding(8.dp))
        screen.recall(query).forEach { id ->
            BasicText(id, Modifier.testTag(held(id)).clickable { onPick(id) }.padding(8.dp))
        }
    }
}

private class Before {
    var screen: Screen? = null
}

internal const val GROUND = "score.ground"
internal const val SEARCH = "score.search"
internal fun held(id: String) = "score.held:$id"
