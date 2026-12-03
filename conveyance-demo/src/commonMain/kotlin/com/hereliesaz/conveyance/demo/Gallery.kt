package com.hereliesaz.conveyance.demo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hereliesaz.conveyance.Act
import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.ActState
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Employment
import com.hereliesaz.conveyance.Gate
import com.hereliesaz.conveyance.Job
import com.hereliesaz.conveyance.Outcome
import com.hereliesaz.conveyance.Place
import com.hereliesaz.conveyance.Refusal
import com.hereliesaz.conveyance.Scope
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.Weight
import com.hereliesaz.conveyance.compose.ActScope
import com.hereliesaz.conveyance.compose.Collection
import com.hereliesaz.conveyance.compose.ConveyanceHost
import com.hereliesaz.conveyance.compose.ElementRegistry
import com.hereliesaz.conveyance.compose.Ghosts
import com.hereliesaz.conveyance.compose.LocalElements
import com.hereliesaz.conveyance.compose.LocalGhosts
import com.hereliesaz.conveyance.compose.LocalPlaces
import com.hereliesaz.conveyance.compose.LocalReducedMotion
import com.hereliesaz.conveyance.compose.Motion
import com.hereliesaz.conveyance.compose.Offer
import com.hereliesaz.conveyance.compose.Places
import com.hereliesaz.conveyance.compose.Residue
import com.hereliesaz.conveyance.compose.element
import com.hereliesaz.conveyance.compose.subjectElement
import com.hereliesaz.conveyance.compose.suppressEscort
import com.hereliesaz.conveyance.compose.tell
import com.hereliesaz.conveyance.compose.yielding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs
import kotlin.math.sign

/** The camera roll: the collection of photographs, and what a Create or a Destroy flies to. */
internal val roll = ElementId("roll")

/** The recipients as one group: where a Send that has no recipient yet is escorted. */
internal val peopleElement = ElementId("people")

/** Where a photograph sits in the detail place, and where a recalled one comes back to. */
internal val frameElement = ElementId("frame")

data class Person(val id: String, val initial: String) {
    val element: ElementId get() = ElementId("person:$id")
}

internal val people = listOf(Person("mara", "M"), Person("ines", "I"), Person("otto", "O"))

/** A roll row's shape: wide enough that two and a half photographs show on a phone held upright. */
private const val ROLL_ASPECT = 1.6f

/** A face, and the smallest touch target in the demo apart from the 48dp controls. */
private val FACE = 64.dp

/** How tall a residue's slot starts. It shortens to a third of this, which is still 48dp to grab. */
private val SLIVER = 144.dp

/**
 * A camera roll, and three people to hand photographs to.
 *
 * The photographs are the whole surface: edge to edge on black, with no card around them and no
 * colour of the interface's own (see [Look]). Touching one opens it, growing out of its row.
 *
 * In the open photograph there are two things a hand can do with it, and both are the photograph
 * moving. Dragged onto a face, it is sent: the faces swell while it is carried, because they are
 * where it can land, and the one under it swells most. Thrown sideways, it is discarded, and the
 * roll keeps a sliver of it where it was, shortening as the window to take it back runs out.
 * Once a face holds it, the face is where it is: pulling it back out of the face recalls it, which
 * is the Send's inverse.
 *
 * Every drag has a path that needs no drag, because a screen reader or a keyboard cannot carry
 * anything. Each one is an [Offer] whose activation performs the same act: tap a face and then the
 * photograph to send, tap the face that holds it to recall, and the discard control to discard.
 * The words a screen reader says are the framework's, generated from the acts (`access.semantic-layer`).
 *
 * Nothing on the visual surface is captioned.
 *
 * @param reducedMotion null asks the platform; a harness passes a value to make frames deterministic.
 */
@Composable
fun Gallery(
    initial: Int = 6,
    /** Passed only by the audit harness, so a screen can be graded from outside. */
    registry: ElementRegistry? = null,
    reducedMotion: Boolean? = null,
) {
    // Above Places, so the photographs and the chosen person outlive both a place change and the
    // platform recreating the activity.
    val state = rememberSaveable(saver = GalleryState.Saver) { GalleryState.of(initial) }
    // Outside Places as well: a place that is leaving cannot own the coroutine that makes it leave.
    val leaving = rememberCoroutineScope()

    ConveyanceHost(
        modifier = Modifier.background(Look.ground),
        reducedMotion = reducedMotion,
        registry = registry,
    ) {
        Box(Modifier.fillMaxSize().background(Look.ground).safeDrawingPadding()) {
            Places(root = Place.root("roll")) { place ->
                val viewing = place.subject
                if (viewing == null) Roll(state) else Detail(viewing, state, leaving)
            }
        }
    }
}

@Composable
private fun Roll(state: GalleryState) {
    val ghosts = LocalGhosts.current
    val create = Act.create(
        id = "photo.new",
        subject = state.nextSubject(),
        into = roll,
        emphasis = ActEmphasis.Primary,
    ) {
        state.mint()
        Outcome.Done
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Look.ground)) {
        // At least a screen tall, so the shutter sits in the screen's corner while the roll is short.
        val screen = if (constraints.hasBoundedHeight) maxHeight else 0.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Collection(
                items = state.shots,
                creator = create,
                key = { it.subject },
                modifier = Modifier.fillMaxWidth().heightIn(min = screen),
                creatorContent = { Shutter(this) },
            ) { shot ->
                RollRow(shot, state, ghosts)
            }
        }
    }
}

/**
 * A photograph in the roll, or, once it has left the list, the sliver it left.
 *
 * The collection draws a destroyed subject's residue by composing this same item again, so this is
 * also where the sliver shortens: the window is the time the person has, and the slot closing in on
 * itself is how they see it running out.
 */
@Composable
private fun RollRow(shot: Shot, state: GalleryState, ghosts: Ghosts) {
    val present = state.shots.any { it.number == shot.number }
    if (!present) {
        // No Offer here: a residue is recovered by the collection's own layer over the slot, and an
        // open act offered at a subject that is gone would be reachable through nothing.
        Sliver(shot, ghosts[shot.subject])
        return
    }
    val open = Act.enter(
        id = "open.${shot.subject.value}",
        place = Place.from(
            id = shot.subject.value,
            origin = subjectElement(shot.subject),
            subject = shot.subject,
        ),
        emphasis = ActEmphasis.Secondary,
    )
    Offer(open) {
        val scope = this
        Box(
            modifier = Modifier
                // The black between rows is the ground showing through, not a border.
                .padding(bottom = 2.dp)
                .fillMaxWidth()
                .aspectRatio(ROLL_ASPECT)
                .tell(scope.owesTell, scope.weight)
                .clipToBounds()
                .clickable { scope.engage() },
        ) {
            Photograph(shot, Modifier.fillMaxSize())
            shot.holder?.let { HolderMark(it, Modifier.align(Alignment.BottomEnd).padding(12.dp)) }
        }
    }
}

/** A photograph, cropped to whatever it is given. Described by the act that offers it, never by itself. */
@Composable
internal fun Photograph(shot: Shot, modifier: Modifier, scale: ContentScale = ContentScale.Crop) {
    Image(
        painter = painterResource(Photographs.of(shot)),
        contentDescription = null,
        modifier = modifier,
        contentScale = scale,
    )
}

/** Whose hands a photograph is in. Identity, not a caption: it is a person's initial. */
@Composable
private fun HolderMark(holder: String, modifier: Modifier) {
    val initial = people.firstOrNull { it.id == holder }?.initial ?: return
    Box(
        modifier = modifier.size(40.dp).clip(CircleShape).background(Look.surface),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = initial, color = Look.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * What a discarded photograph leaves in the roll: a band of it, pressed flat, shortening.
 *
 * The collection already presses it flat and lays a restore button over the slot; this decides how
 * tall the slot is. Its floor is a third of [SLIVER], 48dp, so the last moments of the window are
 * still something a thumb can take back.
 */
@Composable
private fun Sliver(shot: Shot, residue: Residue?) {
    val fraction = residueFraction(residue)
    Box(Modifier.fillMaxWidth().height(SLIVER * fraction).clipToBounds()) {
        Photograph(shot, Modifier.fillMaxSize())
    }
}

/**
 * The height a residue still has, from 1 when it is left to [floor] when its window closes.
 *
 * Linear in elapsed time on purpose: the shape is a clock, and a clock that eased would misreport
 * how much time is left. It stops at [floor] rather than zero so the slot is still a thing to
 * grab in its last moments instead of a line.
 */
internal fun ghostHeight(elapsedMillis: Long, windowMillis: Long, floor: Float = 1f / 3f): Float {
    if (windowMillis <= 0L) return floor
    val spent = (elapsedMillis.toFloat() / windowMillis).coerceIn(0f, 1f)
    return 1f - (1f - floor) * spent
}

/**
 * How much of its slot [residue] still has, as its recovery window runs.
 *
 * Under reduced motion the slot holds its height: shrinking continuously is a traversal, and the
 * residue is still released when the window closes, which is the part a person relies on.
 */
@Composable
private fun residueFraction(residue: Residue?): Float {
    val reduced = LocalReducedMotion.current
    val serial = residue?.serial ?: -1L
    val window = residue?.windowMillis ?: 0L
    var elapsed by remember(serial) { mutableLongStateOf(0L) }
    LaunchedEffect(serial, reduced) {
        if (residue == null || reduced) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (elapsed < window) {
            withFrameMillis { elapsed = it - start }
        }
    }
    return if (residue == null) 1f else ghostHeight(elapsed, window)
}

/**
 * What the person's hand is doing in one open photograph.
 *
 * Shared between the photograph, which is what is carried, and the faces, which swell to receive it.
 * The two counters are requests made by a gesture and performed by the [Offer] that owns the act, on
 * its next composition: a gesture handler is not inside the Offer that would have to be engaged.
 */
@Stable
internal class Hand {
    /** True while a photograph is being carried. */
    var carrying by mutableStateOf(false)

    /** The person whose face the carried photograph is over, if any. */
    var over by mutableStateOf<String?>(null)

    /** Incremented by a drop on a face, once that face has been made the chosen recipient. */
    var drops by mutableIntStateOf(0)

    /** Incremented by a throw, for the discard control to perform. */
    var throws by mutableIntStateOf(0)
}

/** Where a carried photograph came down. */
internal sealed interface Landing {
    /** On a face: send it to that person. */
    data class On(val person: String) : Landing

    /** Thrown sideways, off the frame: discard it. */
    data object Away : Landing

    /** Neither: it goes back where it was and nothing happens. */
    data object Back : Landing
}

/** How far across the screen a sideways throw has to travel to count, as a fraction of its width. */
internal const val THROW_FRACTION = 0.33f

/**
 * Read where a carried photograph was let go.
 *
 * A face wins, because a drop on a face is the most specific thing a hand can say. Otherwise a
 * mostly sideways movement that went a third of the way across the screen, or was flung, is a
 * throw. Anything else was the person changing their mind.
 *
 * @param at where the pointer was released, in the same coordinates as [faces]
 * @param travel how far the photograph moved from where it was picked up
 * @param velocityX the release speed across the screen, in pixels per second
 * @param reach how far outside a face still counts as on it, and the least travel a fling needs
 */
@Suppress("LongParameterList") // Each argument is one measured fact about the release.
internal fun landing(
    at: Offset,
    travel: Offset,
    velocityX: Float,
    faces: Map<String, Rect>,
    width: Float,
    flingPx: Float,
    reach: Float,
): Landing {
    faceAt(at, faces, reach)?.let { return Landing.On(it) }
    val sideways = abs(travel.x) > abs(travel.y)
    val far = abs(travel.x) >= width * THROW_FRACTION
    val flung = abs(velocityX) >= flingPx && abs(travel.x) >= reach
    return if (sideways && (far || flung)) Landing.Away else Landing.Back
}

/** The face [at] is over, allowing [reach] of slack around each. */
internal fun faceAt(at: Offset, faces: Map<String, Rect>, reach: Float): String? =
    faces.entries.firstOrNull { (_, bounds) -> bounds.inflate(reach).contains(at) }?.key

/**
 * Whether a photograph being pulled out of the face that holds it has come out.
 *
 * It has to leave the face, with [reach] of slack, and have moved at least twice that: a nudge that
 * happens to end at the face's edge is not a pull.
 */
internal fun pulledOut(at: Offset, travel: Offset, face: Rect, reach: Float): Boolean =
    !face.inflate(reach).contains(at) && travel.getDistance() >= reach * 2f

/** What the place remembers of a photograph that has left the list while its place is still on screen. */
private class LastShot(var shot: Shot?)

/**
 * One photograph, and the one thing that matters about it.
 *
 * Not held: Send is the Heroic act, offered by the photograph itself. Held: the photograph is in the
 * face it was sent to, and Recall, offered by that face, is the Heroic act, so there is never a
 * second hero on the screen.
 */
@Composable
private fun Detail(subject: SubjectId, state: GalleryState, scope: CoroutineScope) {
    val places = LocalPlaces.current
    val leave: () -> Unit = { scope.launch { places?.back() } }

    val number = GalleryState.numberOf(subject)
    val live = state.find(number)
    // A discard removes the photograph from the list before the act has finished settling, and the
    // Offer that is settling it must stay composed until it has: the residue is left by it.
    val memory = remember(number) { LastShot(live) }
    if (live != null) memory.shot = live
    val shot = memory.shot
    if (shot == null) {
        // Restored into a place whose photograph no longer exists, so there is nothing here to show.
        LaunchedEffect(Unit) { leave() }
        return
    }

    val hand = remember(number) { Hand() }
    val heroWorking = remember { mutableStateOf(false) }
    val recede = animateFloatAsState(
        targetValue = if (heroWorking.value) 1f else 0f,
        animationSpec = if (LocalReducedMotion.current) snap<Float>() else Motion.spec<Float>(Weight.Medium),
        label = "recede",
    )
    val held = shot.holder != null

    Column(Modifier.fillMaxSize().background(Look.ground)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReturnControl(shot, leave)
            Spacer(Modifier.weight(1f))
            if (held) HolderFace(shot, state, heroWorking) else PeopleRow(state, hand, recede)
            Spacer(Modifier.width(12.dp))
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .element(
                    id = frameElement,
                    // Where the photograph is, the boundary between it and the controls, what holds
                    // it, and where a recalled photograph lands.
                    employment = Employment.Working(Job.Locate, Job.Separate, Job.Group, Job.Receive),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (!held) Hero(shot, state, hand, heroWorking)
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!held) DiscardControl(shot, state, hand, leave, recede)
        }
    }
}

/** The hero shrinks everything else a little while it works, so the eye stays on it. */
private fun Modifier.recede(amount: State<Float>): Modifier = graphicsLayer {
    val scale = 1f - 0.08f * amount.value
    scaleX = scale
    scaleY = scale
}

@Composable
private fun ReturnControl(shot: Shot, leave: () -> Unit) {
    // Revealing the roll the person came from. Android's Back reaches the same place through
    // Places; this is the exit a hand can find where there is no system Back. It does not recede
    // while the hero works: shrunk by recede's 8 percent its 48dp target fell to 44dp, under the
    // thumb-sized minimum (DemoAudit, `every act is offered by something a thumb can hit`).
    val back = Act.reveal(
        id = "return.${shot.subject.value}",
        target = roll,
        emphasis = ActEmphasis.Tertiary,
    ) {
        leave()
        Outcome.Done
    }
    Offer(back) {
        Tile(this, surface = Color.Transparent) {
            val stroke = 3.dp.toPx()
            val tip = Offset(size.width * 0.25f, size.height / 2f)
            drawLine(Look.quiet, Offset(size.width * 0.7f, 0f), tip, stroke, StrokeCap.Round)
            drawLine(Look.quiet, tip, Offset(size.width * 0.7f, size.height), stroke, StrokeCap.Round)
        }
    }
}

/** Taking a sent photograph back. It returns to the frame it was sent from. */
private fun recallAct(shot: Shot, state: GalleryState): Act = Act.send(
    id = "recall.${shot.subject.value}",
    subject = shot.subject,
    to = frameElement,
    emphasis = ActEmphasis.Heroic,
) {
    state.recall(shot.number)
    Outcome.Done
}

@Composable
private fun Hero(shot: Shot, state: GalleryState, hand: Hand, working: MutableState<Boolean>) {
    val subject = shot.subject
    val recipient = people.firstOrNull { it.id == state.chosen } ?: people.first()
    val send = Act.send(
        id = "send.${subject.value}",
        subject = subject,
        to = recipient.element,
        scope = Scope.Item,
        requires = listOf(
            // The resolver is the group of faces, which is on screen above the photograph, so the
            // escort ends at something the person can act on. A drag never meets this gate: the
            // face it is dropped on is the choice.
            Gate("recipient.chosen", livesAt = peopleElement) { state.chosen != null },
        ),
        emphasis = ActEmphasis.Heroic,
        inverse = recallAct(shot, state),
    ) {
        val to = state.chosen
        if (to == null) {
            Outcome.Failed(Refusal.Invalid)
        } else {
            delay(240)
            // The place stays open: the photograph is now in the face, and the face is where it is
            // pulled back out of if this was a mistake.
            state.hand(shot.number, to)
            Outcome.Done
        }
    }
    // Takes over the subject's address from the row it grew out of, so the flight leaves from the
    // picture the person is looking at and the return still finds its slot.
    Offer(send, element = subjectElement(subject)) { Portrait(shot, this, state, hand, working) }
}

/**
 * The photograph, offering Send, and carried by the hand.
 *
 * It is the thing that moves when dragged: there is no copy and no ghost image, so a person never
 * has to work out which of two pictures is theirs. A tap sends it to the chosen person, or escorts
 * to the faces when nobody is chosen yet.
 */
@Composable
@Suppress("LongMethod") // One gesture, read in one place.
private fun Portrait(
    shot: Shot,
    scope: ActScope,
    state: GalleryState,
    hand: Hand,
    working: MutableState<Boolean>,
) {
    val busy = scope.state is ActState.Yielding
    SideEffect { working.value = busy }

    // A drop on a face asks for a Send; it is performed here, once the act has been rebuilt with that
    // face as its destination, so the flight goes to the face the photograph was dropped on.
    // Counted from this composition's own first value, so a copy of this control drawn in flight
    // does not act on a drop it never received.
    val performed = remember { mutableIntStateOf(hand.drops) }
    LaunchedEffect(hand.drops) {
        if (hand.drops > performed.intValue) {
            performed.intValue = hand.drops
            scope.engage()
        }
    }

    val registry = LocalElements.current
    val reduced by rememberUpdatedState(LocalReducedMotion.current)
    val motion = rememberCoroutineScope()
    // Direct manipulation while the finger is down, a spring once it lets go.
    var dragged by remember { mutableStateOf(Offset.Zero) }
    val settle = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val placed = remember { arrayOfNulls<LayoutCoordinates>(1) }

    val painter = painterResource(Photographs.of(shot))
    val intrinsic = painter.intrinsicSize
    val aspect = if (intrinsic.isSpecified && intrinsic.height > 0f) intrinsic.width / intrinsic.height else ROLL_ASPECT

    fun springBack() {
        motion.launch {
            settle.snapTo(dragged)
            dragged = Offset.Zero
            if (reduced) settle.snapTo(Offset.Zero) else settle.animateTo(Offset.Zero, Motion.spec(Weight.Light))
        }
    }

    Box(
        // Not filled to the width first: the frame may be shorter than the photograph is tall at
        // full width, and then it is the height that has to give.
        modifier = Modifier
            .aspectRatio(aspect)
            .onGloballyPositioned { placed[0] = it }
            // An escort arriving mid-drag would pull the screen out from under the hand.
            .suppressEscort { hand.carrying }
            .pointerInput(shot.number) {
                val tracker = VelocityTracker()
                var last = Offset.Zero
                val reach = 24.dp.toPx()
                val flingPx = 1_000.dp.toPx()
                fun faces(): Map<String, Rect> =
                    people.mapNotNull { person -> registry.bounds(person.element)?.let { person.id to it } }.toMap()
                fun rootOf(local: Offset): Offset = placed[0]?.localToRoot(local) ?: local
                detectDragGestures(
                    onDragStart = { start ->
                        tracker.resetTracking()
                        last = start
                        hand.carrying = true
                    },
                    onDragEnd = {
                        val at = rootOf(last)
                        val width = registry.viewport?.width ?: size.width.toFloat()
                        val verdict = landing(at, dragged, tracker.calculateVelocity().x, faces(), width, flingPx, reach)
                        hand.carrying = false
                        hand.over = null
                        when (verdict) {
                            is Landing.On -> {
                                // Choosing by dropping: the face is the answer to the gate.
                                state.chosen = verdict.person
                                if (registry.articulating == peopleElement) registry.settleArticulation()
                                hand.drops += 1
                                springBack()
                            }
                            Landing.Away -> motion.launch {
                                val away = Offset(sign(dragged.x) * width * 1.2f, dragged.y)
                                settle.snapTo(dragged)
                                dragged = Offset.Zero
                                if (!reduced) settle.animateTo(away, Motion.spec(Weight.Light))
                                hand.throws += 1
                            }
                            Landing.Back -> springBack()
                        }
                    },
                    onDragCancel = {
                        hand.carrying = false
                        hand.over = null
                        springBack()
                    },
                ) { change, amount ->
                    change.consume()
                    last = change.position
                    tracker.addPosition(change.uptimeMillis, change.position)
                    dragged += amount
                    hand.over = faceAt(rootOf(change.position), faces(), reach)
                }
            }
            .graphicsLayer {
                val offset = dragged + settle.value
                translationX = offset.x
                translationY = offset.y
                // Carried, it shrinks toward the size of what it is being carried to.
                val lift = (offset.getDistance() / (size.height.coerceAtLeast(1f))).coerceIn(0f, 1f)
                val scale = 1f - 0.55f * lift
                scaleX = scale
                scaleY = scale
            }
            .yielding(scope.yielding, scope.weight)
            .tell(scope.owesTell, scope.weight)
            .clickable { scope.engage() },
    ) {
        Image(painter, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun PeopleRow(state: GalleryState, hand: Hand, recede: State<Float>) {
    // The row does four jobs of its own: it binds the faces, reports who is chosen, names who the
    // audience is, and is where a blocked Send is taken (the gate lives here).
    Row(
        modifier = Modifier
            .recede(recede)
            .element(
                id = peopleElement,
                employment = Employment.Working(Job.Group, Job.Report, Job.Identify, Job.Locate),
            ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        people.forEach { person -> PersonFace(person, state, hand) }
    }
}

@Composable
private fun PersonFace(person: Person, state: GalleryState, hand: Hand) {
    val elements = LocalElements.current
    // Choosing is an act, so the model knows about it and the census can account for the face.
    val choose = Act.alter(
        id = "recipient.choose.${person.id}",
        subject = SubjectId("recipient"),
        property = "recipient",
        target = person.element,
        scope = Scope.Detail,
        // Choosing someone else puts it back, so this costs nothing and should feel like it.
        inverse = Act.alter(
            id = "recipient.clear.${person.id}",
            subject = SubjectId("recipient"),
            property = "recipient",
            target = person.element,
        ),
        emphasis = ActEmphasis.Secondary,
    ) {
        state.chosen = person.id
        // The escort that brought the person here is over once they have chosen; left set, the row
        // would keep announcing that it had just been arrived at.
        if (elements.articulating == peopleElement) elements.settleArticulation()
        Outcome.Done
    }
    // While a photograph is carried every face swells a little, because each is somewhere it can
    // land, and the one it is over swells most, because that is where it will.
    val swell = when {
        hand.over == person.id -> 1.32f
        hand.carrying -> 1.12f
        else -> 1f
    }
    Offer(choose, element = person.element) {
        Face(
            person = person,
            chosen = state.chosen == person.id,
            holding = state.latestHeldBy(person.id),
            swell = swell,
            scope = this,
        )
    }
}

/**
 * A person, and the only destination a photograph has.
 *
 * Choosing is a shape change, because shape carries state. A face that holds photographs shows the
 * latest one under its initial, so what has gone their way is visible as itself rather than as a
 * colour standing for a count.
 */
@Composable
private fun Face(person: Person, chosen: Boolean, holding: Shot?, swell: Float, scope: ActScope) {
    val reduced = LocalReducedMotion.current
    val engaged by animateFloatAsState(
        targetValue = if (chosen) 1f else 0f,
        animationSpec = if (reduced) snap<Float>() else Motion.spec<Float>(Weight.Light),
        label = "chosen",
    )
    val grown by animateFloatAsState(
        targetValue = swell,
        animationSpec = if (reduced) snap<Float>() else Motion.spec<Float>(Weight.Light),
        label = "swell",
    )
    val shape = RoundedCornerShape(percent = (50 - engaged * 18f).toInt())
    Box(
        modifier = Modifier
            .size(FACE)
            .graphicsLayer {
                scaleX = grown
                scaleY = grown
            }
            .tell(scope.owesTell, scope.weight)
            .clip(shape)
            .background(Look.surface)
            .clickable { scope.engage() },
        contentAlignment = Alignment.Center,
    ) {
        if (holding != null) {
            Photograph(holding, Modifier.fillMaxSize())
            Box(Modifier.matchParentSize().background(Look.scrim))
        }
        Text(text = person.initial, color = Look.ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * The face that holds this photograph, offering it back.
 *
 * Recall is the Heroic act here, and the face offers it because the face is where the photograph
 * is. The photograph sits inside the face, at the subject's address, so the recall's flight leaves
 * from the face and lands in the empty frame below. Pulling it out of the face recalls it; tapping
 * the face does the same for anyone who cannot drag.
 */
@Composable
@Suppress("LongMethod") // One gesture, read in one place.
private fun HolderFace(shot: Shot, state: GalleryState, working: MutableState<Boolean>) {
    val person = people.firstOrNull { it.id == shot.holder } ?: return
    val recall = recallAct(shot, state)
    Offer(recall, element = person.element) {
        val scope = this
        val busy = scope.state is ActState.Yielding
        SideEffect { working.value = busy }

        val reduced by rememberUpdatedState(LocalReducedMotion.current)
        val motion = rememberCoroutineScope()
        var dragged by remember { mutableStateOf(Offset.Zero) }
        val settle = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        val placed = remember { arrayOfNulls<LayoutCoordinates>(1) }
        val face = remember { arrayOfNulls<LayoutCoordinates>(1) }

        Box(
            modifier = Modifier
                .size(FACE)
                .onGloballyPositioned { face[0] = it }
                // Holding something, it stays swollen: this is the face that received.
                .graphicsLayer {
                    scaleX = 1.25f
                    scaleY = 1.25f
                }
                .tell(scope.owesTell, scope.weight)
                .yielding(scope.yielding, scope.weight)
                .background(Look.surface, CircleShape)
                .clickable { scope.engage() },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .element(
                        id = subjectElement(shot.subject),
                        token = { Photograph(shot, Modifier.size(FACE).clip(CircleShape)) },
                    )
                    .onGloballyPositioned { placed[0] = it }
                    .pointerInput(shot.number) {
                        val reach = 24.dp.toPx()
                        var last = Offset.Zero
                        detectDragGestures(
                            onDragStart = { last = it },
                            onDragEnd = {
                                val at = placed[0]?.localToRoot(last) ?: last
                                val bounds = face[0]?.let { coordinates ->
                                    val origin = coordinates.localToRoot(Offset.Zero)
                                    Rect(origin, coordinates.localToRoot(Offset(FACE.toPx(), FACE.toPx())))
                                }
                                if (bounds != null && pulledOut(at, dragged, bounds, reach)) scope.engage()
                                motion.launch {
                                    settle.snapTo(dragged)
                                    dragged = Offset.Zero
                                    if (reduced) settle.snapTo(Offset.Zero) else settle.animateTo(Offset.Zero, Motion.spec(Weight.Light))
                                }
                            },
                            onDragCancel = {
                                dragged = Offset.Zero
                            },
                        ) { change, amount ->
                            change.consume()
                            last = change.position
                            dragged += amount
                        }
                    }
                    .graphicsLayer {
                        val offset = dragged + settle.value
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .clip(CircleShape),
            ) {
                Photograph(shot, Modifier.fillMaxSize())
                Box(Modifier.matchParentSize().background(Look.scrim))
            }
            Text(text = person.initial, color = Look.ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DiscardControl(shot: Shot, state: GalleryState, hand: Hand, leave: () -> Unit, recede: State<Float>) {
    // Built before the destruction that needs it: a destruction cannot be declared without an inverse.
    val restore = Act.create(
        id = "photo.restore.${shot.subject.value}",
        subject = shot.subject,
        into = roll,
        emphasis = ActEmphasis.Supporting,
    ) {
        state.restore(shot)
        Outcome.Done
    }
    val discard = Act.destroy(
        id = "photo.discard.${shot.subject.value}",
        subject = shot.subject,
        target = roll,
        inverse = restore,
        scope = Scope.Item,
        emphasis = ActEmphasis.Secondary,
    ) {
        // Out of the list before this returns, so the collection has a gap to draw the residue in.
        // The residue itself is left by the Offer once this settles.
        state.discard(shot.number)
        leave()
        Outcome.Done
    }
    // The control a person who cannot throw uses, and the one a throw engages.
    Offer(discard, modifier = Modifier.recede(recede)) {
        val scope = this
        val performed = remember { mutableIntStateOf(hand.throws) }
        LaunchedEffect(hand.throws) {
            if (hand.throws > performed.intValue) {
                performed.intValue = hand.throws
                scope.engage()
            }
        }
        Tile(scope, surface = Look.surface) {
            val stroke = 3.dp.toPx()
            drawLine(Look.ink, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
            drawLine(Look.ink, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
        }
    }
}

/** A 48dp control face: the smallest touch target the demo allows. */
@Composable
private fun Tile(scope: ActScope, surface: Color, glyph: DrawScope.() -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .tell(scope.owesTell, scope.weight)
            .clip(CircleShape)
            .background(surface)
            .clickable { scope.engage() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(20.dp)) { glyph() }
    }
}

/**
 * The way new photographs arrive.
 *
 * A shutter release: a white disc in a black ring, so it reads over any photograph it sits on. It
 * starts in the middle of an empty roll, because when there is nothing here taking something is the
 * only thing to do; once there is something it moves to the corner and the collection shrinks it to
 * 0.55, and 96dp is what leaves it above 48dp after that.
 */
@Composable
private fun Shutter(scope: ActScope) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .tell(scope.owesTell, scope.weight)
            .clip(CircleShape)
            .background(Look.ground)
            .clickable { scope.engage() },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(Look.ink))
    }
}
