package com.hereliesaz.conveyance.demo

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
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
 * drives the flows its claims rest on.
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

        fun tap(id: ElementId) {
            val where = assertNotNull(registry.bounds(id), "Nothing to touch at $id.")
            scene.sendPointerEvent(PointerEventType.Press, Offset(where.center.x, where.center.y))
            scene.sendPointerEvent(PointerEventType.Release, Offset(where.center.x, where.center.y))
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
    private val open2 = ElementId("act:open.photo.2")

    @Test
    fun `the tray has no proven defect and claims no hero`() = harness {
        val frame = registry.auditFrame("tray")
        report("tray", frame)
        assertEquals(emptyList(), errorsIn(frame))
        assertEquals(emptySet(), heroicActs(frame), "The tray is not where the engineered moment lives.")
    }

    @Test
    fun `the detail has no proven defect and exactly one hero`() = harness {
        tap(open2)
        until("the detail to be on screen") { registry.visible(peopleElement) }
        val frame = registry.auditFrame("detail")
        report("detail", frame)
        assertEquals(emptyList(), errorsIn(frame))
        assertEquals(setOf("send.photo.2"), heroicActs(frame))
    }

    @Test
    fun `every act is offered by something a thumb can hit`() = harness {
        val minimum = 48f * DENSITY - 1f
        fun grade(name: String, frame: AuditFrame) {
            val small = frame.elements.filter { it.visible && it.act != null && min(it.width, it.height) < minimum }
            assertTrue(small.isEmpty(), "$name: touch targets under 48dp: ${small.map { "${it.id.value} ${it.width}x${it.height}" }}")
        }
        grade("tray", registry.auditFrame("tray"))
        tap(open2)
        until("the detail to be on screen") { registry.visible(peopleElement) }
        grade("detail", registry.auditFrame("detail"))
    }

    @Test
    fun `sending before choosing escorts to the people, then a send returns to the tray`() = harness {
        tap(open2)
        until("the detail to be on screen") { registry.visible(peopleElement) }

        tap(subjectElement(photo2))
        until("the escort to arrive at the people") { registry.articulating == peopleElement }

        tap(ElementId("person:ines"))
        tap(subjectElement(photo2))
        until("the send to fold the place back into the tray") { !registry.resolves(peopleElement) }

        // Held by the person it went to rather than removed: the slot the place returned into is real.
        assertTrue(registry.resolves(subjectElement(photo2)), "The sent photograph's slot should still exist.")
    }

    @Test
    fun `a discard leaves a residue in the tray and returns there`() = harness {
        tap(open2)
        until("the detail to be on screen") { registry.visible(peopleElement) }

        tap(ElementId("act:photo.discard.photo.2"))
        until("the residue to appear in the tray") { registry.resolves(ghostElement(photo2)) }

        assertTrue(!registry.resolves(peopleElement), "The discard should have returned to the tray.")
        assertTrue(!registry.resolves(open2), "A discarded photograph's slot must not still offer to open it.")
    }

    @Test
    fun `a residue's height runs down over its window and never reaches nothing`() {
        val window = 10_000L
        assertEquals(1f, ghostHeight(0, window))
        val midway = ghostHeight(window / 2, window)
        assertTrue(midway < 1f && midway > ghostHeight(window, window), "Midway should sit between the ends: $midway")
        assertTrue(ghostHeight(window, window) > 0f)
        assertEquals(ghostHeight(window, window), ghostHeight(window * 3, window), "Past the window it stays at the floor.")
    }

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
        assertTrue(ratio(Look.ink, Look.rank(com.hereliesaz.conveyance.Rank.Secondary).compositeOver(ground)) >= 4.5f, "ink on the secondary surface")
        (0..6).forEach { count ->
            val surface = Look.faceSurface(count).compositeOver(ground)
            val got = ratio(Look.faceInk(count), surface)
            assertTrue(got >= 4.5f, "face with $count received: $got")
        }
    }

    private companion object {
        const val DENSITY = 2f
    }
}
