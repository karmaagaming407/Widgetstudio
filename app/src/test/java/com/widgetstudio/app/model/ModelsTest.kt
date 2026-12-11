package com.widgetstudio.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    @Test
    fun sizeClassFollowsRealWidgetSize() {
        assertEquals(SizeClass.SMALL, SizeClass.forDp(180f, 200f))
        assertEquals(SizeClass.COMPACT, SizeClass.forDp(180f, 100f))
        assertEquals(SizeClass.TALL, SizeClass.forDp(86f, 208f))
        assertEquals(SizeClass.WIDE, SizeClass.forDp(368f, 100f))
        assertEquals(SizeClass.MEDIUM, SizeClass.forDp(368f, 208f))
        assertEquals(SizeClass.LARGE, SizeClass.forDp(368f, 424f))
    }

    @Test
    fun compactAndTallFallBackToExistingLayouts() {
        val d = Templates.create(Templates.all.first())
        assertEquals(d.layout(SizeClass.WIDE), d.layout(SizeClass.COMPACT))
        assertEquals(d.layout(SizeClass.SMALL), d.layout(SizeClass.TALL))
    }

    @Test
    fun designSurvivesJsonRoundTrip() {
        val original = Templates.create(Templates.byId("glass_dash")!!).copy(note = "hello", place = "Amsterdam", lat = 52.37, lon = 4.89)
        val back = decodeDesigns(encodeDesigns(listOf(original))).single()
        assertEquals(original.id, back.id)
        assertEquals(original.name, back.name)
        assertEquals(original.bgType, back.bgType)
        assertEquals(original.color1, back.color1)
        assertEquals(original.note, back.note)
        assertEquals(original.place, back.place)
        assertEquals(original.lat, back.lat, 1e-9)
        assertEquals(original.layouts.keys, back.layouts.keys)
        SizeClass.values().forEach { c ->
            assertEquals(original.layout(c).size, back.layout(c).size)
            original.layout(c).zip(back.layout(c)).forEach { (a, b) ->
                assertEquals(a.type, b.type)
                assertEquals(a.x, b.x, 1e-5f)
                assertEquals(a.color, b.color)
            }
        }
    }

    @Test
    fun brokenJsonDoesNotCrash() {
        assertTrue(decodeDesigns("not json").isEmpty())
        assertTrue(decodeDesigns(null).isEmpty())
    }

    @Test
    fun templatesAreWellFormed() {
        val ids = Templates.all.map { it.id }
        assertEquals("duplicate template ids", ids.size, ids.toSet().size)
        Templates.all.forEach { t ->
            assertTrue("${t.id}: unknown category ${t.category}", t.category in Templates.categories)
            listOf(SizeClass.SMALL, SizeClass.MEDIUM, SizeClass.WIDE, SizeClass.LARGE).forEach { c ->
                val l = t.base.layout(c)
                assertTrue("${t.id}: empty layout for $c", l.isNotEmpty())
                l.forEach { e ->
                    assertTrue("${t.id}/$c: ${e.type} outside the widget", e.x >= 0f && e.y >= 0f && e.x + e.w <= 1.0001f && e.y + e.h <= 1.0001f)
                }
            }
        }
    }

    @Test
    fun newWidgetAndPlaceholderHaveContent() {
        val d = Templates.newBlank()
        assertNotNull(d.id)
        assertEquals(BgType.SOLID, d.bgType)
        assertEquals(0xFF000000.toInt(), d.color1)
        SizeClass.values().forEach { assertTrue("new widget must start empty", d.layout(it).isEmpty()) }
        SizeClass.values().forEach { assertTrue(Templates.placeholder().layout(it).isNotEmpty()) }
    }
}
