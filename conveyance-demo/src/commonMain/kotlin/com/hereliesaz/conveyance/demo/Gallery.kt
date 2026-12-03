package com.hereliesaz.conveyance.demo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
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
import com.hereliesaz.conveyance.Rank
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
import com.hereliesaz.conveyance.compose.resolvedEmphasis
import com.hereliesaz.conveyance.compose.subjectElement
import com.hereliesaz.conveyance.compose.tell
import com.hereliesaz.conveyance.compose.yielding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The collection of photographs, and what a Create or a Destroy flies to. */
internal val tray = ElementId("tray")

/** The recipients as one group: where a Send that has no recipient yet is escorted. */
internal val peopleElement = ElementId("people")

data class Person(val id: String, val initial: String) {
    val element: ElementId get() = ElementId("person:$id")
}

private val people = listOf(Person("mara", "M"), Person("ines", "I"), Person("otto", "O"))

/**
 * A tray of photographs, and three people to send them to.
 *
 * The one engineered moment is Send. Everything else on the screen where it lives is declared a
 * rung below it, and recedes while it is working, so the person's attention goes where the
 * consequence is. The photograph leaves the detail place, lands on the person it was sent to, and
 * the place folds back into the slot the photograph holds in the tray, now marked as held by that
 * person. Recalling it is the Send's inverse.
 *
 * Discarding is the other irreversible-looking act, and it is not one: it leaves a residue in the
 * tray slot that flattens over its recovery window and can be pulled back until the window closes.
 *
 * Nothing here is captioned. A control is a shape that does one thing and says so through the
 * act it offers, which the platform speaks; the framework's own audit is the test of whether that
 * is enough.
 *
 * @param reducedMotion null asks the platform; a harness passes a value to make frames deterministic.
 */
@Composable
fun Gallery(
    initial: Int = 4,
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
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Places(root = Place.root("tray")) { place ->
                val viewing = place.subject
                if (viewing == null) Tray(state) else Detail(viewing, state, leaving)
            }
        }
    }
}

@Composable
private fun Tray(state: GalleryState) {
    val ghosts = LocalGhosts.current
    val create = Act.create(
        id = "photo.new",
        subject = state.nextSubject(),
        into = tray,
        emphasis = ActEmphasis.Primary,
    ) {
        state.mint()
        Outcome.Done
    }

    Box(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 30.dp)) {
        Collection(
            items = state.shots,
            creator = create,
            key = { it.subject },
            modifier = Modifier.fillMaxSize(),
            creatorContent = { Shutter(this) },
        ) { shot ->
            TrayRow(shot, state, ghosts)
        }
    }
}

/**
 * A photograph in the tray, or, once it has left the list, the flattened shape it left.
 *
 * The collection draws a destroyed subject's residue by composing this same item again, so this is
 * also where the residue's height decays: the window is the time the person has, and the slot
 * closing in on itself is how they see it running out.
 */
@Composable
private fun TrayRow(shot: Shot, state: GalleryState, ghosts: Ghosts) {
    val present = state.shots.any { it.number == shot.number }
    if (!present) {
        // No Offer here: a residue is recovered by the collection's own layer over the slot, and an
        // open act offered at a subject that is gone would be reachable through nothing.
        PhotographFace(shot, null, Modifier.ghostDecay(ghosts[shot.subject]))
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
    Offer(open) { PhotographFace(shot, this, Modifier) }
}

@Composable
private fun PhotographFace(shot: Shot, scope: ActScope?, modifier: Modifier) {
    val touch = if (scope != null) Modifier.tell(scope.owesTell, scope.weight) else Modifier
    val press = if (scope != null) Modifier.clickable { scope.engage() } else Modifier
    Box(
        modifier = modifier
            .padding(vertical = 7.dp)
            .fillMaxWidth()
            .aspectRatio(4f)
            .then(touch)
            .clip(RoundedCornerShape(14.dp))
            .background(Look.photograph(shot.number))
            .then(press),
    ) {
        shot.holder?.let { HolderMark(it, Modifier.align(Alignment.CenterEnd).padding(end = 14.dp)) }
    }
}

/** Whose hands a photograph is in. Identity, not a caption: it is a person's initial. */
@Composable
private fun HolderMark(holder: String, modifier: Modifier) {
    val initial = people.firstOrNull { it.id == holder }?.initial ?: return
    Box(
        modifier = modifier.size(36.dp).clip(CircleShape).background(Look.ground),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = initial, color = Look.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * The height a residue still has, from 1 when it is left to [floor] when its window closes.
 *
 * Linear in elapsed time on purpose: the shape is a clock, and a clock that eased would misreport
 * how much time is left. It stops at [floor] rather than zero so the slot is still a thing to
 * grab in its last moments instead of a line.
 */
internal fun ghostHeight(elapsedMillis: Long, windowMillis: Long, floor: Float = 0.12f): Float {
    if (windowMillis <= 0L) return floor
    val spent = (elapsedMillis.toFloat() / windowMillis).coerceIn(0f, 1f)
    return 1f - (1f - floor) * spent
}

/**
 * Let [residue]'s slot shorten as its recovery window runs.
 *
 * Under reduced motion the slot holds its height: shrinking continuously is a traversal, and the
 * residue is still released when the window closes, which is the part a person relies on.
 */
@Composable
private fun Modifier.ghostDecay(residue: Residue?): Modifier {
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
    val fraction = if (residue == null) 1f else ghostHeight(elapsed, window)
    return clipToBounds().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, (placeable.height * fraction).toInt()) { placeable.place(0, 0) }
    }
}

/** What the place remembers of a photograph that has left the list while its place is still on screen. */
private class LastShot(var shot: Shot?)

/**
 * One photograph, and the one thing that matters about it.
 *
 * Not held: Send is the Heroic act and the person must be chosen first, so a Send before that
 * escorts to the people rather than refusing. Held: Recall is, and it is the same element doing the
 * inverse, so there is never a second hero on the screen.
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

    val heroWorking = remember { mutableStateOf(false) }
    val recede = animateFloatAsState(
        targetValue = if (heroWorking.value) 1f else 0f,
        animationSpec = if (LocalReducedMotion.current) snap<Float>() else Motion.spec<Float>(Weight.Medium),
        label = "recede",
    )

    Box(
        modifier = Modifier.fillMaxSize().background(Look.ground),
        contentAlignment = Alignment.Center,
    ) {
        // Scrollable rather than fixed: mid-journey this place is still growing out of the
        // thumbnail and may not yet have the room its content wants.
        Column(
            modifier = Modifier.padding(26.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth()) { ReturnControl(shot, leave, recede) }
            Hero(shot, state, leave, heroWorking)
            if (shot.holder == null) {
                PeopleRow(state, recede)
                DiscardControl(shot, state, leave, recede)
            }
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
private fun ReturnControl(shot: Shot, leave: () -> Unit, recede: State<Float>) {
    // Revealing the tray the person came from. Android's Back reaches the same place through
    // Places; this is the exit a hand can find where there is no system Back.
    val back = Act.reveal(
        id = "return.${shot.subject.value}",
        target = tray,
        emphasis = ActEmphasis.Tertiary,
    ) {
        leave()
        Outcome.Done
    }
    Offer(back, modifier = Modifier.recede(recede)) {
        Tile(this, surface = Color.Transparent) {
            val stroke = 3.dp.toPx()
            val tip = Offset(size.width * 0.25f, size.height / 2f)
            drawLine(Look.quiet, Offset(size.width * 0.7f, 0f), tip, stroke, StrokeCap.Round)
            drawLine(Look.quiet, tip, Offset(size.width * 0.7f, size.height), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun Hero(shot: Shot, state: GalleryState, leave: () -> Unit, working: MutableState<Boolean>) {
    val subject = shot.subject
    val recall = Act.send(
        id = "recall.${subject.value}",
        subject = subject,
        to = tray,
        emphasis = ActEmphasis.Heroic,
    ) {
        state.recall(shot.number)
        leave()
        Outcome.Done
    }
    val act = if (shot.holder != null) {
        recall
    } else {
        val recipient = people.firstOrNull { it.id == state.chosen } ?: people.first()
        Act.send(
            id = "send.${subject.value}",
            subject = subject,
            to = recipient.element,
            scope = Scope.Item,
            requires = listOf(
                // The resolver is the group of people, which is on screen next to the photograph, so
                // the escort ends at something the person can act on.
                Gate("recipient.chosen", livesAt = peopleElement) { state.chosen != null },
            ),
            emphasis = ActEmphasis.Heroic,
            inverse = recall,
        ) {
            val to = state.chosen
            if (to == null) {
                Outcome.Failed(Refusal.Invalid)
            } else {
                delay(240)
                // Handed over and returned from in the act itself: the detail place folds back
                // into the slot while the settle carries the photograph to the person.
                state.hand(shot.number, to)
                leave()
                Outcome.Done
            }
        }
    }
    // Takes over the subject's address from the thumbnail it grew out of, so the flight leaves from
    // the picture the person is looking at and the return still finds its slot.
    Offer(act, element = subjectElement(subject)) { Portrait(shot, this, working) }
}

@Composable
private fun Portrait(shot: Shot, scope: ActScope, working: MutableState<Boolean>) {
    val emphasis = scope.resolvedEmphasis()
    val busy = scope.state is ActState.Yielding
    SideEffect { working.value = busy }
    val shape = RoundedCornerShape(18.dp)
    val ring = if (emphasis == ActEmphasis.Heroic) {
        Modifier.border(3.dp, Look.rank(Rank.Primary), shape)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.2f)
            .yielding(scope.yielding, scope.weight)
            .tell(scope.owesTell, scope.weight)
            .clip(shape)
            .background(Look.photograph(shot.number))
            .then(ring)
            .clickable { scope.engage() },
    ) {
        shot.holder?.let { HolderMark(it, Modifier.align(Alignment.TopEnd).padding(14.dp)) }
    }
}

@Composable
private fun PeopleRow(state: GalleryState, recede: State<Float>) {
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
        people.forEach { person -> PersonFace(person, state) }
    }
}

@Composable
private fun PersonFace(person: Person, state: GalleryState) {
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
    Offer(choose, element = person.element) {
        Face(person, chosen = state.chosen == person.id, count = state.heldBy(person.id), scope = this)
    }
}

/**
 * A person, and the only destination a photograph has.
 *
 * Choosing is a shape change, because shape carries state; its warmth reports how much has already
 * gone their way. It is 58dp so a thumb finds it.
 */
@Composable
private fun Face(person: Person, chosen: Boolean, count: Int, scope: ActScope) {
    val engaged by animateFloatAsState(
        targetValue = if (chosen) 1f else 0f,
        animationSpec = if (LocalReducedMotion.current) snap<Float>() else Motion.spec<Float>(Weight.Light),
        label = "chosen",
    )
    Box(
        modifier = Modifier
            .size(58.dp)
            .tell(scope.owesTell, scope.weight)
            .clip(RoundedCornerShape(percent = (50 - engaged * 18f).toInt()))
            .background(Look.faceSurface(count))
            .clickable { scope.engage() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = person.initial,
            color = Look.faceInk(count),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun DiscardControl(shot: Shot, state: GalleryState, leave: () -> Unit, recede: State<Float>) {
    // Built before the destruction that needs it: a destruction cannot be declared without an inverse.
    val restore = Act.create(
        id = "photo.restore.${shot.subject.value}",
        subject = shot.subject,
        into = tray,
        emphasis = ActEmphasis.Supporting,
    ) {
        state.restore(shot)
        Outcome.Done
    }
    val discard = Act.destroy(
        id = "photo.discard.${shot.subject.value}",
        subject = shot.subject,
        target = tray,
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
    Offer(discard, modifier = Modifier.recede(recede)) {
        Tile(this, surface = Look.rank(Rank.Secondary)) {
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
 * It is a circle because it is an aperture, and it starts in the middle of an empty tray because
 * when there is nothing here, taking something is the only thing to do. Once there is something it
 * moves to the corner and the collection shrinks it to 0.55: 96dp is what leaves it above 48dp
 * after that.
 */
@Composable
private fun Shutter(scope: ActScope) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .tell(scope.owesTell, scope.weight)
            .clip(CircleShape)
            .background(Look.rank(Rank.Primary))
            .clickable { scope.engage() },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Look.ground.copy(alpha = 0.22f)))
    }
}
