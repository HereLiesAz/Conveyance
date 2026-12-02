package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals

class ChannelTest {

    @Test
    fun `each channel carries a distinct meaning and each meaning has exactly one channel`() {
        val assigned = Channel.entries.map { it.carries }
        assertEquals(assigned.size, assigned.toSet().size)
        assertEquals(Meaning.entries.toSet(), assigned.toSet())
        Meaning.entries.forEach { assertEquals(it, Channel.carrying(it).carries) }
    }

    @Test
    fun `hue is available for stable visual identity`() {
        assertEquals(Channel.Hue, Channel.carrying(Meaning.VisualIdentity))
    }

    @Test
    fun `elevation carries reversibility`() {
        assertEquals(Meaning.Reversibility, Channel.Elevation.carries)
    }

    @Test
    fun `the reference haptic voices pass weight through unchanged`() {
        HapticVoice.entries.forEach { voice ->
            Weight.entries.forEach { weight -> assertEquals(weight, voice.intensity(weight), "$voice $weight") }
        }
    }

    @Test
    fun `declared channels read back as the meanings they carry`() {
        val element = DeclaredElement(
            ElementId("a"),
            Employment.Working(Job.Invite, Job.Report, Job.Progress, Job.Interrupt),
            channels = setOf(Channel.Hue, Channel.Elevation),
        )
        assertEquals(
            setOf(Meaning.VisualIdentity, Meaning.Reversibility),
            element.channels.map { it.carries }.toSet(),
        )
    }
}
