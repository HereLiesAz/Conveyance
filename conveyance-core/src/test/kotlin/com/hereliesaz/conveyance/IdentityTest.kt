package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class IdentityTest {

    @Test
    fun `every identity refuses a blank value`() {
        assertFailsWith<IllegalArgumentException> { ActId("") }
        assertFailsWith<IllegalArgumentException> { PlaceId("  ") }
        assertFailsWith<IllegalArgumentException> { SubjectId("\t") }
        assertFailsWith<IllegalArgumentException> { ElementId("\n") }
    }

    @Test
    fun `identities of one kind compare by value`() {
        assertEquals(ActId("save"), ActId("save"))
        assertEquals(ElementId("a").hashCode(), ElementId("a").hashCode())
        assertNotEquals(SubjectId("a"), SubjectId("b"))
    }

    @Test
    fun `identities of different kinds with one name are different things`() {
        assertNotEquals<Any>(ActId("x"), ElementId("x"))
        assertNotEquals<Any>(PlaceId("x"), SubjectId("x"))
    }

    @Test
    fun `an identity prints as its bare value`() {
        assertEquals("save", ActId("save").toString())
        assertEquals("detail", PlaceId("detail").toString())
        assertEquals("doc.7", SubjectId("doc.7").toString())
        assertEquals("a.b", ElementId("a.b").toString())
    }
}
