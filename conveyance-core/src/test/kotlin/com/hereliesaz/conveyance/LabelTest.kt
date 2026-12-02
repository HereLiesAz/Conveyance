package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * A [Label] refuses text that instructs the person in operating the interface, and nothing else.
 * Length, punctuation and tone are not its business; the same words doing some other job are not
 * its business either.
 */
class LabelTest {

    private fun refused(text: String): String =
        assertFailsWith<IllegalArgumentException>("\"$text\" should be refused") { Label(text) }.message!!

    private fun accepted(text: String) = assertEquals(text, Label(text).text)

    @Test
    fun `a gesture verb pointing at the interface is refused`() {
        refused("Tap here to send your invoice.")
        refused("Choose a recipient")
        refused("Swipe left")
        refused("Press and hold")
    }

    @Test
    fun `a gesture verb standing alone is refused`() {
        refused("Tap")
        refused("select")
        refused("CLICK")
    }

    @Test
    fun `a gesture verb governed by a word that makes it an instruction is refused`() {
        refused("Just tap to continue")
        refused("You can click anywhere")
        refused("Then drag it")
    }

    @Test
    fun `politeness and minimising words are refused`() {
        refused("Please wait")
        refused("Simply save")
    }

    /**
     * Words are split on anything that is not a letter, digit or apostrophe, so punctuation and a
     * non-breaking space cannot fuse or hide a word.
     */
    @Test
    fun `punctuation and non-breaking spaces do not hide a gesture`() {
        refused("(tap)")
        refused("Tap-to-pay")
        refused("Tap here")
        refused("Tap here")
        refused("Save.Please")
    }

    @Test
    fun `the refusal names the word and the way out`() {
        val message = refused("Tap here")
        assertTrue(message.contains("(tap)"), message)
        assertTrue(message.contains("Content"), message)
    }

    /** The same words doing something else are not instructions. */
    @Test
    fun `gesture words that name things or states are accepted`() {
        accepted("Press releases")
        accepted("Select all")
        accepted("Selected")
        accepted("Click-through rate")
        accepted("Drag race")
    }

    @Test
    fun `a sentence is not a crime`() {
        accepted("Your file is being uploaded")
        accepted("Save. Exit")
        accepted("Wait! Continue")
        accepted("Delete account now")
    }

    @Test
    fun `a verb is an invitation and a noun names a thing`() {
        accepted("Send")
        accepted("Invoices")
        accepted("Overdue invoices")
        accepted("Just now")
        accepted("Just Eat")
    }

    @Test
    fun `a blank label cannot be constructed`() {
        assertFailsWith<IllegalArgumentException> { Label("   ") }
        assertFailsWith<IllegalArgumentException> { Label(" ") }
    }

    /** The opt-out is typed, so a name that merely looks like an instruction has somewhere to go. */
    @Test
    fun `content may say anything and is never checked`() {
        val name: ChromeText = Content("Tap here")
        assertEquals("Tap here", name.text)
        assertEquals("Please", Content("Please").toString())
        assertFailsWith<IllegalArgumentException> { Content("  ") }
    }

    @Test
    fun `a label reads back as its own text`() {
        assertEquals("Send", Label("Send").toString())
        assertEquals("Send", Label("Send").text)
    }
}
