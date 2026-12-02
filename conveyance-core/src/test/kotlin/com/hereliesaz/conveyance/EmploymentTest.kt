package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class EmploymentTest {

    private val four = setOf(Job.Invite, Job.Progress, Job.Interrupt, Job.Report)

    @Test
    fun `working elements need four distinct jobs`() {
        assertFailsWith<IllegalArgumentException> { Employment.Working(Job.Report) }
        assertFailsWith<IllegalArgumentException> {
            Employment.Working(Job.Invite, Job.Progress, Job.Interrupt)
        }
        assertEquals(four, Employment.Working(Job.Invite, Job.Progress, Job.Interrupt, Job.Report).jobs)
    }

    @Test
    fun `the minimum is the number the rule enforces`() {
        assertEquals(4, Employment.MINIMUM_JOBS)
        val atMinimum = Job.entries.take(Employment.MINIMUM_JOBS).toSet()
        Employment.Working(atMinimum)
        assertFailsWith<IllegalArgumentException> {
            Employment.Working(Job.entries.take(Employment.MINIMUM_JOBS - 1).toSet())
        }
    }

    @Test
    fun `duplicate declarations do not fake the four-job constraint`() {
        assertFailsWith<IllegalArgumentException> {
            Employment.Working(Job.Invite, Job.Invite, Job.Invite, Job.Invite)
        }
    }

    /** The constraint is checked once, at construction, so the set it checked must not move afterwards. */
    @Test
    fun `emptying the caller's set afterwards does not unemploy the element`() {
        val callers = four.toMutableSet()
        val working = Employment.Working(callers)

        callers.clear()

        assertEquals(four, working.jobs)
        assertTrue(working.jobs.size >= Employment.MINIMUM_JOBS)
    }

    @Test
    fun `adding to the caller's set afterwards does not change what was declared`() {
        val callers = four.toMutableSet()
        val working = Employment.Working(callers)

        callers.add(Job.Warn)

        assertEquals(four, working.jobs)
    }

    @Test
    fun `working employment compares by its jobs`() {
        assertEquals(Employment.Working(four), Employment.Working(four.toSet()))
        assertEquals(Employment.Working(four).hashCode(), Employment.Working(four).hashCode())
        assertNotEquals<Employment>(Employment.Working(four), Employment.Working(four + Job.Warn))
        assertNotEquals<Employment>(Employment.Working(four), Employment.Ambient)
    }

    @Test
    fun `working employment prints its jobs`() {
        val text = Employment.Working(four).toString()
        assertTrue(text.startsWith("Working("), text)
        four.forEach { assertTrue(it.name in text, "$it missing from $text") }
    }

    @Test
    fun `ambient is not a working declaration`() {
        assertNotEquals<Employment>(Employment.Ambient, Employment.Working(four))
    }

    @Test
    fun `the job count is the number of jobs there are`() {
        assertEquals(Job.entries.size, Job.count)
        assertEquals(12, Job.count)
    }

    @Test
    fun `the glossary lists every job once, in order, with a meaning`() {
        val glossary = Job.glossary()
        assertEquals(Job.entries, glossary.map { it.first })
        assertTrue(glossary.all { (_, meaning) -> meaning.isNotBlank() && meaning.endsWith(".") })
        assertEquals(glossary.size, glossary.map { it.second }.toSet().size, "Two jobs cannot share a meaning.")
    }
}
