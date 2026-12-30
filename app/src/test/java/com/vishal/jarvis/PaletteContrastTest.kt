package com.vishal.jarvis

import com.vishal.jarvis.util.Contrast
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the Obsidian Aurora Glass palette tokens against Background 0 (#050812). */
class PaletteContrastTest {
    private val bg = 0x050812

    @Test
    fun primaryTextPassesAAA() {
        assertTrue(Contrast.ratio(0xF3F7FC, bg) >= 7.0)
    }

    @Test
    fun secondaryTextPassesAA() {
        assertTrue(Contrast.ratio(0xA8B8CC, bg) >= 4.5)
    }

    @Test
    fun mutedTextPassesAA() {
        assertTrue(Contrast.ratio(0x71849D, bg) >= 4.5)
    }

    @Test
    fun accentsPassAA() {
        listOf(0x8DEBFF, 0x6D9DFF, 0xA995FF, 0x6DDBB1, 0xF5C779, 0xFF7E91).forEach { token ->
            assertTrue("token " + Integer.toHexString(token), Contrast.ratio(token, bg) >= 4.5)
        }
    }

    @Test
    fun ratioIsSymmetricAndBounded() {
        val a = Contrast.ratio(0xF3F7FC, bg)
        val b = Contrast.ratio(bg, 0xF3F7FC)
        assertTrue(Math.abs(a - b) < 0.0001)
        assertTrue(a >= 1.0 && a <= 21.0)
    }
}
