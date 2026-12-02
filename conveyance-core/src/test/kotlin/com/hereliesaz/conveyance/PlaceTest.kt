package com.hereliesaz.conveyance

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaceTest {

    private val thumbnail = ElementId("photo.thumbnail")

    @Test
    fun `a place reached from an element has that element as its antecedent`() {
        val detail = Place.from("photo.detail", origin = thumbnail, subject = SubjectId("photo.7"))

        assertEquals(PlaceId("photo.detail"), detail.id)
        assertEquals(thumbnail, detail.origin)
        assertEquals(SubjectId("photo.7"), detail.subject)
        assertFalse(detail.isRoot)
    }

    @Test
    fun `a root place says this journey began here`() {
        val home = Place.root("home")

        assertNull(home.origin)
        assertNull(home.subject)
        assertTrue(home.isRoot)
    }

    @Test
    fun `a place without a name cannot be returned to`() {
        assertFailsWith<IllegalArgumentException> { Place.root(" ") }
        assertFailsWith<IllegalArgumentException> { Place.from("", origin = thumbnail) }
    }

    @Test
    fun `a place describes where it grows from`() {
        assertEquals("Place(photo.detail, from photo.thumbnail)", Place.from("photo.detail", thumbnail).toString())
        assertEquals("Place(home, root)", Place.root("home").toString())
    }

    /** Places are identified by their id, which is the stable thing; two instances are not interchangeable by value. */
    @Test
    fun `a place is compared by identity because the id is what is stable`() {
        val first = Place.from("a", thumbnail)
        val second = Place.from("a", thumbnail)

        assertEquals(first.id, second.id)
        assertFalse(first == second)
    }

    @Test
    fun `entering a place is heavy and costs an item's worth`() {
        val enter = Act.enter("photo.open", Place.from("photo.detail", thumbnail))

        assertEquals(Weight.Heavy, enter.weight)
        assertEquals(Scope.Item, enter.scope)
        assertTrue(enter.reversible, "Leaving takes the person back to where they came from.")
    }
}
