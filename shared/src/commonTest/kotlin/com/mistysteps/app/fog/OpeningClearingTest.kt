package com.mistysteps.app.fog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OpeningClearingTest {
    @Test
    fun noPositionHidesIt() {
        assertFalse(OpeningClearing.visible(hasPosition = false, recording = false, sessionHasSpots = false, clearedHere = false))
    }

    @Test
    fun clearedGroundHidesIt() {
        assertFalse(OpeningClearing.visible(hasPosition = true, recording = false, sessionHasSpots = false, clearedHere = true))
    }

    @Test
    fun idleOnFogShowsIt() {
        assertTrue(OpeningClearing.visible(hasPosition = true, recording = false, sessionHasSpots = false, clearedHere = false))
    }

    @Test
    fun recordingWithoutASpotShowsIt() {
        assertTrue(OpeningClearing.visible(hasPosition = true, recording = true, sessionHasSpots = false, clearedHere = false))
    }

    @Test
    fun recordingWithASpotHidesIt() {
        assertFalse(OpeningClearing.visible(hasPosition = true, recording = true, sessionHasSpots = true, clearedHere = false))
    }

    @Test
    fun progressStartsAtZero() {
        assertEquals(0f, OpeningClearing.progress(0))
        assertEquals(0f, OpeningClearing.progress(-300))
    }

    @Test
    fun progressIsWellUnderwayHalfwayThrough() {
        val p = OpeningClearing.progress(OpeningClearing.FADE_MS / 2)
        assertTrue(p > 0.5f && p < 1f, "was $p")
    }

    @Test
    fun progressEndsAtOne() {
        assertEquals(1f, OpeningClearing.progress(OpeningClearing.FADE_MS))
        assertEquals(1f, OpeningClearing.progress(9_000))
    }

    @Test
    fun progressNeverDecreases() {
        var last = -1f
        var t = 0L
        while (t <= 2_000) {
            val p = OpeningClearing.progress(t)
            assertTrue(p >= last, "went down at $t")
            last = p
            t += 50
        }
    }

    @Test
    fun radiusIsAtLeastTheMinimumSoItIsSeen() {
        assertEquals(40f, OpeningClearing.radiusPx(realPx = 12f, minPx = 40f))
    }

    @Test
    fun aBiggerRealRadiusIsKept() {
        assertEquals(90f, OpeningClearing.radiusPx(realPx = 90f, minPx = 40f))
    }

    @Test
    fun minimumIsAFewFingerWidthsOfLantern() {
        assertTrue(OpeningClearing.MIN_RADIUS_DP in 30f..60f)
    }

    @Test
    fun aRoughPositionDoesNotOpenTheMist() {
        assertFalse(OpeningClearing.accurateEnough(OpeningClearing.MAX_ACCURACY_M + 1f))
    }

    @Test
    fun aGoodOrUnknownAccuracyDoes() {
        assertTrue(OpeningClearing.accurateEnough(OpeningClearing.MAX_ACCURACY_M))
        assertTrue(OpeningClearing.accurateEnough(12f))
        assertTrue(OpeningClearing.accurateEnough(null))
    }
}
