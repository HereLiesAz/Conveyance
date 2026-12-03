package com.hereliesaz.conveyance.demo

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.hereliesaz.conveyance.ActEmphasis
import com.hereliesaz.conveyance.AuditFrame
import com.hereliesaz.conveyance.Conscience
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.Severity
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.compose.ElementRegistry
import com.hereliesaz.conveyance.compose.ghostElement
import com.hereliesaz.conveyance.compose.subjectElement
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Runs the framework's own census and Conscience audit over the surfaces this demo shows, and
 * drives the flows its claims rest on, by hand where a hand is meant and by the accessible path
 * where one is promised.
 *
 * Nothing here looks at pixels. It cannot say the demo looks right, only that what the registry
 * knows about it is free of provable defects: a gate nobody can answer, an act nobody can reach, a
 * second hero. Reduced motion is on so every frame is the settled one, which is also what makes the
 * flows repeatable.
 */
class DemoAudit {

    private class Harness(initial: Int = 4) {
        val registry = ElementRegistry()
        private val scene = ImageComposeScene(width = 900, height = 1300, density = Density(DENSITY)) {
            Gallery(initial = initial, registry = registry, reducedMotion = true)
        }
        private var nanos = 0L

        fun frames(count: Int = 8) {
            repeat(count) {
                nanos += 33_000_000L
                scene.render(nanos)
            }
        }

        fun centre(id: ElementId): Offset {
            val where = assertNotNull(registry.bounds(id), "Nothing at $id.")
            return Offset(where.center.x, where.center.y)
        }

        fun tap(id: ElementId) {
            val at = centre(id)
            scene.sendPointerEvent(PointerEventType.Press, at)
            scene.sendPointerEvent(PointerEventType.Release, at)
            frames()
        }

        /** Press at [from], move there to [to] in [steps] frames, and let go: what a finger does. */
        fun drag(from: Offset, to: Offset, steps: Int = 10) {
            scene.sendPointerEvent(PointerEventType.Press, from)
            frames(1)
            (1..steps).forEach { step ->
                val t = step / steps.toFloat()
                scene.sendPointerEvent(PointerEventType.Move, from + (to - from) * t)
                frames(1)
            }
            scene.sendPointerEvent(PointerEventType.Release, to)
            frames()
        }

        /** Keep rendering until [condition] holds: some acts take real time (a delay), so frames alone are not enough. */
        fun until(what: String, timeoutMillis: Long = 5_000, condition: () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMillis
            while (!condition()) {
                check(System.currentTimeMillis() < deadline) { "Timed out waiting for: $what" }
                frames(2)
                Thread.sleep(20)
            }
        }

        /** The id of the act offered at [id], if any. */
        fun offered(id: ElementId): String? = registry.offering(id)?.id?.value

        fun close() = scene.close()
    }

    private fun <T> harness(initial: Int = 4, body: Harness.() -> T): T {
        val h = Harness(initial)
        return try {
            h.frames()
            h.body()
        } finally {
            h.close()
        }
    }

    private fun errorsIn(frame: AuditFrame): List<String> =
        Conscience.audit(frame).filter { it.severity == Severity.Error }.map { it.toString() }

    private fun heroicActs(frame: AuditFrame): Set<String> = frame.elements
        .filter { it.visible && it.emphasis == ActEmphasis.Heroic }
        .mapNotNull { it.act?.value }
        .toSet()

    private fun report(name: String, frame: AuditFrame) {
        val warnings = Conscience.audit(frame).filter { it.severity == Severity.Warning }
        println("AUDIT $name: ${frame.census}; ${warnings.size} warnings")
        warnings.forEach { println("  [${it.audit}] ${it.where}: ${it.because}") }
    }

    private val photo2 = SubjectId("photo.2")
    private val photo2Element = subjectElement(photo2)
    private val open2 = ElementId("act:open.photo.2")
    private val discard2 = ElementId("act:photo.discard.photo.2")
    private val ines = ElementId("person:ines")
    private val otto = ElementId("person:otto")

    private fun Harness.openPhoto2() {
        tap(open2)
        until("the detail to be on screen") { registry.visible(peopleElement) }
    }

    /** The detail is showing photograph 2 unsent: the photograph offers Send. */
    private fun Harness.unsent(): Boolean = offered(photo2Element) == "send.photo.2"

    /** Photograph 2 is held by [person]: that face offers Recall. */
    private fun Harness.heldBy(person: ElementId): Boolean = offered(person) == "recall.photo.2"

    private fun Harness.dragOnto(person: ElementId) = drag(centre(photo2Element), centre(person))

    // ---- The audit, on every surface the demo shows ----

    @Test
    fun `the roll has no proven defect and claims no hero`() = harness {
        val frame = registry.auditFrame("roll")
        report("roll", frame)
        assertEquals(emptyList(), errorsIn(frame))
        assertEquals(emptySet(), heroicActs(frame), "The roll is not where the engineered moment lives.")
    }

    @Test
    fun `an unsent photograph has no proven defect and exactly one hero, Send`() = harness {
        openPhoto2()
        val frame = registry.auditFrame("detail")
        report("detail", frame)
        assertEquals(emptyList(), errorsIn(frame))
        assertEquals(setOf("send.photo.2"), heroicActs(frame))
    }

    @Test
    fun `a sent photograph has no proven defect and exactly one hero, Recall`() = harness {
        openPhoto2()
        dragOnto(otto)
        until("the face to hold the photograph") { heldBy(otto) }
        val frame = registry.auditFrame("held")
        report("held", frame)
        assertEquals(emptyList(), errorsIn(frame))
        assertEquals(setOf("recall.photo.2"), heroicActs(frame))
    }

    @Test
    fun `every act is offered by something a thumb can hit`() = harness {
        val minimum = 48f * DENSITY - 1f
        fun grade(name: String, frame: AuditFrame) {
            val small = frame.elements.filter { it.visible && it.act != null && min(it.width, it.height) < minimum }
            assertTrue(small.isEmpty(), "$name: touch targets under 48dp: ${small.map { "${it.id.value} ${it.width}x${it.height}" }}")
        }
        grade("roll", registry.auditFrame("roll"))
        openPhoto2()
        grade("detail", registry.auditFrame("detail"))
        dragOnto(ines)
        until("the face to hold the photograph") { heldBy(ines) }
        grade("held", registry.auditFrame("held"))
    }

    // ---- Send and Recall, by hand ----

    @Test
    fun `dragging a photograph onto a face sends it to that person`() = harness {
        openPhoto2()
        assertTrue(unsent())
        dragOnto(otto)
        until("the photograph to be with Otto") { heldBy(otto) }
        // The place stays open, so the mistake can be undone where it was made.
        assertTrue(registry.visible(frameElement), "Sending should leave the person in the photograph's place.")
        assertTrue(offered(ines) == null, "Only the face that holds it is offered while it is held.")
    }

    @Test
    fun `pulling a photograph back out of the face recalls it`() = harness {
        openPhoto2()
        dragOnto(otto)
        until("the photograph to be with Otto") { heldBy(otto) }

        drag(centre(otto), centre(frameElement))
        until("the photograph to come back") { unsent() }
        assertTrue(registry.visible(peopleElement), "Recalled, all three faces are offered again.")
    }

    @Test
    fun `a nudge on the face is not a pull`() = harness {
        openPhoto2()
        dragOnto(otto)
        until("the photograph to be with Otto") { heldBy(otto) }

        val face = centre(otto)
        drag(face, face + Offset(0f, 50f), steps = 4)
        frames()
        assertTrue(heldBy(otto), "A short drag that ends on the face should leave it there.")
    }

    @Test
    fun `a photograph let go where nothing receives it goes back`() = harness {
        openPhoto2()
        val from = centre(photo2Element)
        drag(from, from + Offset(0f, 160f))
        frames()
        assertTrue(unsent(), "Nothing should have happened.")
        assertTrue(!registry.resolves(ghostElement(photo2)), "Nothing should have been discarded.")
    }

    // ---- Send and Recall, without a drag ----

    @Test
    fun `sending by tap escorts to the faces first, then sends to the one chosen`() = harness {
        openPhoto2()

        tap(photo2Element)
        until("the escort to arrive at the faces") { registry.articulating == peopleElement }

        tap(ines)
        tap(photo2Element)
        until("the photograph to be with Ines") { heldBy(ines) }
    }

    @Test
    fun `recalling by tapping the face that holds it`() = harness {
        openPhoto2()
        dragOnto(ines)
        until("the photograph to be with Ines") { heldBy(ines) }

        tap(ines)
        until("the photograph to come back") { unsent() }
    }

    // ---- Discard, by throw and by control ----

    @Test
    fun `throwing a photograph aside discards it and leaves a sliver in the roll`() = harness {
        openPhoto2()
        val from = centre(photo2Element)
        drag(from, Offset(880f, from.y + 20f))
        until("the residue to appear in the roll") { registry.resolves(ghostElement(photo2)) }

        assertTrue(!registry.resolves(peopleElement), "The discard should have returned to the roll.")
        assertTrue(!registry.resolves(open2), "A discarded photograph's slot must not still offer to open it.")

        val sliver = assertNotNull(registry.bounds(ghostElement(photo2)))
        assertTrue(sliver.height <= 144f * DENSITY + 1f, "The residue should be a sliver, not the row: ${sliver.height}")
        assertTrue(sliver.height >= 48f * DENSITY - 1f, "The residue should still be something to grab: ${sliver.height}")

        tap(ghostElement(photo2))
        until("the photograph to be restored") { registry.resolves(open2) }
    }

    @Test
    fun `the discard control does the same for anyone who cannot throw`() = harness {
        openPhoto2()
        tap(discard2)
        until("the residue to appear in the roll") { registry.resolves(ghostElement(photo2)) }
        assertTrue(!registry.resolves(peopleElement), "The discard should have returned to the roll.")
    }

    // ---- The rules, as plain functions ----

    @Test
    fun `where a carried photograph lands`() {
        val faces = mapOf("mara" to Rect(500f, 50f, 600f, 150f), "ines" to Rect(650f, 50f, 750f, 150f))
        val width = 900f
        val fling = 2_000f
        val reach = 40f
        fun at(x: Float, y: Float, travel: Offset, velocity: Float = 0f) =
            landing(Offset(x, y), travel, velocity, faces, width, fling, reach)

        assertEquals(Landing.On("ines"), at(700f, 100f, Offset(250f, -500f)))
        assertEquals(Landing.On("mara"), at(470f, 100f, Offset(20f, -500f)), "A little outside a face still lands on it.")
        assertEquals(Landing.Away, at(850f, 700f, Offset(400f, 10f)), "Far enough sideways is a throw.")
        assertEquals(Landing.Away, at(560f, 700f, Offset(-110f, 5f), velocity = -3_000f), "Flung is a throw.")
        assertEquals(Landing.Back, at(450f, 900f, Offset(0f, 200f)), "Mostly down is not a throw.")
        assertEquals(Landing.Back, at(520f, 700f, Offset(70f, 0f)), "A short slow nudge is nothing.")
        assertEquals(Landing.Back, at(450f, 300f, Offset(10f, -400f), velocity = 5_000f), "Missing the faces is not a throw.")
    }

    @Test
    fun `what counts as pulling a photograph out of a face`() {
        val face = Rect(600f, 50f, 728f, 178f)
        val reach = 48f
        assertTrue(pulledOut(Offset(664f, 500f), Offset(0f, 386f), face, reach))
        assertTrue(!pulledOut(Offset(664f, 190f), Offset(0f, 76f), face, reach), "Still at the face's edge.")
        assertTrue(!pulledOut(Offset(664f, 120f), Offset(0f, 6f), face, reach), "Not moved.")
    }

    @Test
    fun `a residue's height runs down over its window and never below a thumb`() {
        val window = 10_000L
        assertEquals(1f, ghostHeight(0, window))
        val midway = ghostHeight(window / 2, window)
        assertTrue(midway < 1f && midway > ghostHeight(window, window), "Midway should sit between the ends: $midway")
        assertEquals(ghostHeight(window, window), ghostHeight(window * 3, window), "Past the window it stays at the floor.")
        assertTrue(144f * ghostHeight(window, window) >= 48f - 0.01f, "The last of the sliver is still 48dp.")
    }

    // ---- What does not move ----

    @Test
    fun `the gallery's state survives being saved and restored`() {
        val state = GalleryState.of(3).apply {
            hand(2, "ines")
            chosen = "otto"
            mint()
            discard(1)
        }
        val saved = with(GalleryState.Saver) { SaverScope { true }.save(state) }
        val restored = assertNotNull(saved?.let { GalleryState.Saver.restore(it) })

        assertEquals(state.shots.toList(), restored.shots.toList())
        assertEquals(state.minted, restored.minted)
        assertEquals("otto", restored.chosen)
        assertEquals("ines", restored.find(2)?.holder)
        assertEquals(null, restored.find(1))
    }

    @Test
    fun `no text or glyph falls below 4_5 to 1 against what it sits on`() {
        fun ratio(ink: Color, surface: Color): Float {
            val a = ink.compositeOver(surface).luminance()
            val b = surface.luminance()
            return (max(a, b) + 0.05f) / (min(a, b) + 0.05f)
        }
        val ground = Look.ground
        assertTrue(ratio(Look.ink, ground) >= 4.5f, "ink on ground")
        assertTrue(ratio(Look.quiet, ground) >= 4.5f, "quiet on ground")
        assertTrue(ratio(Look.ink, Look.surface) >= 4.5f, "ink on a face")
        // A face holding a photograph: the initial sits on the scrim over the picture. The worst
        // picture for white ink is a white one.
        listOf(Color.White, Color(0xFF808080), Color.Black).forEach { picture ->
            val got = ratio(Look.ink, Look.scrim.compositeOver(picture))
            assertTrue(got >= 4.5f, "ink on the scrim over $picture: $got")
        }
    }

    @Test
    fun `the interface spends no colour, so colour carries no rank`() {
        Look.palette.forEach { colour ->
            assertTrue(
                colour.red == colour.green && colour.green == colour.blue,
                "The interface draws only in neutrals; the photographs are the colour. Found $colour.",
            )
        }
    }

    @Test
    fun `every photograph is bundled`() {
        assertEquals(7, Photographs.all.size)
        assertEquals(Photographs.all.size, Photographs.all.toSet().size, "Each photograph once.")
        // Shots past the last picture come round again rather than failing.
        assertEquals(Photographs.all[0], Photographs.of(Shot(Photographs.all.size + 1)))
    }

    private companion object {
        const val DENSITY = 2f
    }
}
