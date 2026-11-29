package com.mistysteps.app.ui

import com.mistysteps.app.character.PixelArt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SightTeaserTest {
    @Test
    fun theTeaserHasFiveValidIcons() {
        val icons = SightTeaser.icons
        assertEquals(5, icons.size)
        for (px in icons) {
            assertEquals(PixelArt.SIZE * PixelArt.SIZE, px.size)
            assertTrue(px.any { it ushr 24 != 0 }, "an icon is empty")
        }
    }
}
