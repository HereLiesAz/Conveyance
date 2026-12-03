package com.hereliesaz.conveyance.demo

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import java.io.File
import javax.imageio.ImageIO
import javax.imageio.IIOImage
import javax.imageio.metadata.IIOMetadataNode
import javax.imageio.stream.FileImageOutputStream
import java.awt.image.BufferedImage
import kotlin.test.Test
import com.hereliesaz.conveyance.ElementId
import com.hereliesaz.conveyance.SubjectId
import com.hereliesaz.conveyance.compose.ElementRegistry
import com.hereliesaz.conveyance.compose.subjectElement
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Renders the framework's verbs as motion.
 *
 * Stills were the wrong medium and produced the wrong impression: a grammar's whole argument is what
 * happens between two states, so a photograph of the endpoints shows the one thing conveyance is not
 * about. These are driven by real pointer events against the real application, and every frame comes
 * from the framework's own animation rather than from anything staged here.
 */
class RenderMotion {

    private val out = File("build/motion").apply { mkdirs() }
    private val width = 900
    private val height = 1300
    private val density = 2f

    /**
     * Drive the app and capture every frame.
     *
     * [script] is given the frame index and may send pointer events; the scene advances by one
     * display frame each step, so what is recorded is exactly what a person would have seen.
     */
    private fun film(
        name: String,
        frames: Int = 40,
        initial: Int = 4,
        script: Camera.(Int) -> Unit,
    ) {
        // The films tap named elements rather than coordinates, so they are driven by the same
        // registry the framework navigates by. A hard-coded pixel is a second, silent description
        // of the layout, and the two descriptions drift the first time a margin changes.
        val registry = ElementRegistry()
        val scene = ImageComposeScene(width = width, height = height, density = Density(density)) {
            Gallery(initial = initial, registry = registry)
        }
        val camera = Camera(scene, registry, width, height)
        val captured = mutableListOf<BufferedImage>()
        try {
            var nanos = 0L
            repeat(frames) { frame ->
                camera.script(frame)
                nanos += 33_000_000L
                val skia = scene.render(nanos)
                captured += ImageIO.read(skia.encodeToData()!!.bytes.inputStream())
            }
        } finally {
            scene.close()
        }
        writeGif(File(out, "$name.gif"), captured, delayMs = 33)
        // One still per film as well, from two thirds of the way through, for a page that cannot
        // play a GIF.
        ImageIO.write(captured[captured.size * 2 / 3], "png", File(out, "$name.png"))
        assertTrue(File(out, "$name.gif").length() > 0, "$name produced no film")
    }

    /** A hand over the running application, which can only touch things that are actually there. */
    private class Camera(
        val scene: ImageComposeScene,
        val registry: ElementRegistry,
        val sceneWidth: Int,
        val sceneHeight: Int,
    ) {

        fun tap(x: Float, y: Float) {
            scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
            scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
        }

        /**
         * The middle of the part of [id] that is on screen. A row of the roll can run past the
         * bottom of the frame, and its own centre is then a point no finger can reach: tapping
         * there touches nothing (CI run 47030613305, `returning`, on photo.3).
         */
        fun centre(id: ElementId): Offset {
            val where = assertNotNull(registry.bounds(id), "Nothing at $id.")
            val left = maxOf(where.left, 0f)
            val top = maxOf(where.top, 0f)
            val right = minOf(where.right, sceneWidth.toFloat())
            val bottom = minOf(where.bottom, sceneHeight.toFloat())
            assertTrue(right > left && bottom > top, "$id is entirely off screen at $where.")
            return Offset((left + right) / 2f, (top + bottom) / 2f)
        }

        /** Touch a named element where it currently is, and say so if it is not on screen. */
        fun touch(id: ElementId) {
            val at = centre(id)
            tap(at.x, at.y)
        }

        fun touch(subject: SubjectId) = touch(subjectElement(subject))

        private var from = Offset.Zero
        private var to = Offset.Zero

        /**
         * One frame of a drag that starts at [start] and takes [length] frames.
         *
         * The endpoints are read from the registry on the first frame, where the elements are then,
         * and the finger moves in a straight line between them one frame at a time.
         */
        fun glide(frame: Int, start: Int, length: Int, from: () -> Offset, to: () -> Offset) {
            when (frame) {
                start -> {
                    this.from = from()
                    this.to = to()
                    scene.sendPointerEvent(PointerEventType.Press, this.from)
                }
                in (start + 1) until (start + length) -> {
                    val t = (frame - start) / length.toFloat()
                    scene.sendPointerEvent(PointerEventType.Move, this.from + (this.to - this.from) * t)
                }
                start + length -> scene.sendPointerEvent(PointerEventType.Release, this.to)
            }
        }
    }

    private val photo2 = SubjectId("photo.2")
    private val ines = ElementId("person:ines")

    /** The Migration: an empty roll is its own invitation, and the shutter moves in once used. */
    @Test
    fun `the migration`() = film("01-migration", frames = 55, initial = 0) { frame ->
        // An empty roll is the only state in which the Migration exists. The shutter sits in the
        // middle of the space it is inviting you to fill; taking one photograph sends it home.
        if (frame == 8) touch(ElementId("act:photo.new"))
        if (frame == 26) touch(ElementId("act:photo.new"))
    }

    /**
     * Enter and Return: the thing you touched becomes the place you are in, and gives it back.
     *
     * The photograph does not disappear and get replaced by a screen; it grows into one, and on the
     * way out it shrinks into the row it holds in the roll.
     */
    @Test
    fun `entering and returning`() = film("02-enter", frames = 70) { frame ->
        if (frame == 6) touch(photo2)
        if (frame == 38) touch(ElementId("act:return.photo.2"))
    }

    /**
     * The Escort: tapping to send before choosing anyone does not refuse you in place.
     *
     * The photograph leans toward the faces, and then the faces settle under your attention.
     */
    @Test
    fun `the escort`() = film("03-escort", frames = 60) { frame ->
        if (frame == 5) touch(photo2)
        if (frame == 30) touch(photo2)
    }

    /**
     * Send, by hand: the photograph is carried to a face, the faces swell to receive it, and the one
     * it is dropped on takes it.
     */
    @Test
    fun `sending by dragging onto a face`() = film("04-send", frames = 80) { frame ->
        if (frame == 5) touch(photo2)
        glide(frame, start = 28, length = 14, from = { centre(subjectElement(photo2)) }, to = { centre(ines) })
    }

    /** Recall, by hand: the photograph is pulled back out of the face that holds it. */
    @Test
    fun `recalling by pulling out of the face`() = film("05-recall", frames = 110) { frame ->
        if (frame == 5) touch(photo2)
        glide(frame, start = 28, length = 14, from = { centre(subjectElement(photo2)) }, to = { centre(ines) })
        glide(frame, start = 70, length = 14, from = { centre(ines) }, to = { centre(frameElement) })
    }

    /**
     * Discard, by throwing the photograph aside: the roll keeps a sliver of it where it was, and
     * the sliver shortens as the time to take it back runs out. Tapping the sliver restores it.
     */
    @Test
    fun `discarding and recovering`() = film("06-discard", frames = 120) { frame ->
        if (frame == 5) touch(photo2)
        glide(
            frame,
            start = 28,
            length = 8,
            from = { centre(subjectElement(photo2)) },
            to = { centre(subjectElement(photo2)) + Offset(width * 0.55f, 0f) },
        )
        if (frame == 95) touch(ElementId("ghost:photo.2"))
    }

    /** Return: the exit a hand can find, which folds the place back into the row it grew out of. */
    @Test
    fun `returning`() = film("07-return", frames = 70) { frame ->
        if (frame == 6) touch(SubjectId("photo.3"))
        // The same timing as `entering and returning`, which returns on frame 38.
        if (frame == 38) touch(ElementId("act:return.photo.3"))
    }

    private fun writeGif(target: File, frames: List<BufferedImage>, delayMs: Int) {
        require(frames.isNotEmpty()) { "nothing to write" }
        val writer = ImageIO.getImageWritersByFormatName("gif").next()
        FileImageOutputStream(target).use { output ->
            writer.output = output
            val params = writer.defaultWriteParam
            val type = javax.imageio.ImageTypeSpecifier.createFromBufferedImageType(BufferedImage.TYPE_INT_RGB)
            val metadata = writer.getDefaultImageMetadata(type, params)
            val format = metadata.nativeMetadataFormatName

            val root = metadata.getAsTree(format) as IIOMetadataNode
            val control = IIOMetadataNode("GraphicControlExtension").apply {
                setAttribute("disposalMethod", "none")
                setAttribute("userInputFlag", "FALSE")
                setAttribute("transparentColorFlag", "FALSE")
                setAttribute("delayTime", (delayMs / 10).toString())
                setAttribute("transparentColorIndex", "0")
            }
            root.appendChild(control)
            val extensions = IIOMetadataNode("ApplicationExtensions")
            extensions.appendChild(
                IIOMetadataNode("ApplicationExtension").apply {
                    setAttribute("applicationID", "NETSCAPE")
                    setAttribute("authenticationCode", "2.0")
                    // Loop forever: a grammar is learned by seeing the same motion more than once.
                    userObject = byteArrayOf(0x1, 0x0, 0x0)
                },
            )
            root.appendChild(extensions)
            metadata.setFromTree(format, root)

            writer.prepareWriteSequence(null)
            frames.forEach { frame ->
                val rgb = BufferedImage(frame.width, frame.height, BufferedImage.TYPE_INT_RGB)
                rgb.createGraphics().apply { drawImage(frame, 0, 0, null); dispose() }
                writer.writeToSequence(IIOImage(rgb, null, metadata), params)
            }
            writer.endWriteSequence()
        }
        writer.dispose()
    }
}
