package com.mistysteps.app.fog

/**
 * Where the drifting swirl texture of the mist sits, so that it follows the map when you pan but does not jump when you zoom.
 *
 * The texture used to be placed from the map's world position in pixels. That number changes by millions of pixels per zoom
 * step, and the texture repeats every few hundred, so during a pinch the swirl landed somewhere new every frame. Here the
 * position is a running total instead: each frame it moves by how far the point under the middle of the screen moved on
 * screen since the last frame. A pan carries it along, zooming about the middle leaves it alone, and a pinch about another
 * point moves it smoothly.
 *
 * [x] and [y] are in the same pixels as [update]'s `k` (fog pixels).
 */
class SwirlAnchor {
    var x = 0.0
        private set
    var y = 0.0
        private set

    private var hasLast = false
    private var lastX = 0.0
    private var lastY = 0.0

    /** [mercX]/[mercY]: the point under the middle of the screen, in mercator units. [k]: pixels per mercator unit now. */
    fun update(mercX: Double, mercY: Double, k: Double) {
        if (hasLast) {
            // Where the old middle point is on screen now, relative to the middle: it moved by this many pixels.
            x += (lastX - mercX) * k
            y += (lastY - mercY) * k
        }
        lastX = mercX
        lastY = mercY
        hasLast = true
    }
}
