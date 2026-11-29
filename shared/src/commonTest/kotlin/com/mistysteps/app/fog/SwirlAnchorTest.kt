package com.mistysteps.app.fog

import kotlin.math.abs
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SwirlAnchorTest {
    // Mercator units of the point under the middle of the screen; k = fog pixels per mercator unit (it grows with zoom).
    private val cx = 0.5161
    private val cy = 0.3272

    @Test
    fun theFirstFrameStartsAtRest() {
        val a = SwirlAnchor()
        a.update(cx, cy, 8_000_000.0)
        assertEquals(0.0, a.x, 1e-9)
        assertEquals(0.0, a.y, 1e-9)
    }

    @Test
    fun zoomingAboutTheMiddleOfTheScreenDoesNotMoveTheSwirl() {
        val a = SwirlAnchor()
        var k = 8_000_000.0
        a.update(cx, cy, k)
        // A slow pinch: the zoom changes by 0.03 every frame while the centre point stays where it is.
        repeat(40) {
            k *= 2.0.pow(0.03)
            a.update(cx, cy, k)
        }
        assertEquals(0.0, a.x, 1e-6)
        assertEquals(0.0, a.y, 1e-6)
    }

    @Test
    fun aPanMovesTheSwirlWithTheMap() {
        val a = SwirlAnchor()
        val k = 8_000_000.0
        a.update(cx, cy, k)
        // The map slides 100 fog pixels right and 40 down: the point under the middle is now 100 px to the left and 40 up in the world.
        a.update(cx - 100.0 / k, cy - 40.0 / k, k)
        assertEquals(100.0, a.x, 1e-6)
        assertEquals(40.0, a.y, 1e-6)
    }

    @Test
    fun aPanWhileZoomingStaysSmooth() {
        val a = SwirlAnchor()
        var k = 8_000_000.0
        var x = cx
        a.update(x, cy, k)
        var biggestStep = 0.0
        var before = a.x
        repeat(30) {
            k *= 2.0.pow(0.03)
            x -= 3.0 / k // the map keeps sliding 3 fog pixels per frame to the right
            a.update(x, cy, k)
            biggestStep = maxOf(biggestStep, abs(a.x - before))
            before = a.x
        }
        assertTrue(biggestStep < 3.5, "no frame may jump: $biggestStep")
        assertEquals(90.0, a.x, 1e-3)
    }
}
