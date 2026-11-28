package com.mistysteps.app.fog

/**
 * The clearing that opens around you when the app has your position, before you start wandering. It is only drawn:
 * nothing is saved to the trail, the mist count or a backup. Once the walk has recorded its first spot, the real spots are what you see.
 */
object OpeningClearing {
    /** How long the clearing takes to open. */
    const val FADE_MS = 1_500L

    /**
     * The least it is drawn, in dp (points on the iPhone), whatever the zoom: a real start clearing is only a few metres,
     * which is smaller than the character on screen and would look like nothing happened. Like a lantern around you.
     */
    const val MIN_RADIUS_DP = 40f

    /** A position rougher than this (a coarse network fix) does not open the mist: it would open it in the wrong place. */
    const val MAX_ACCURACY_M = 150f

    /** Whether a position with this accuracy (null: unknown) is good enough to show the clearing. */
    fun accurateEnough(accuracyM: Float?): Boolean = accuracyM == null || accuracyM <= MAX_ACCURACY_M

    /** The radius to draw: the real start radius in pixels, but never less than [minPx] (the minimum in pixels). */
    fun radiusPx(realPx: Float, minPx: Float): Float = if (realPx > minPx) realPx else minPx

    /**
     * Whether to draw it: there is a position, you are not already on cleared ground, and the walk (if any) has not
     * recorded its first spot yet (after that the real spots are what you see).
     */
    fun visible(hasPosition: Boolean, recording: Boolean, sessionHasSpots: Boolean, clearedHere: Boolean): Boolean =
        hasPosition && !clearedHere && !(recording && sessionHasSpots)

    /** How far open it is after [elapsedMs]: 0 to 1, fast at first and settling (ease-out). */
    fun progress(elapsedMs: Long): Float {
        val t = (elapsedMs.toFloat() / FADE_MS).coerceIn(0f, 1f)
        val left = 1f - t
        return 1f - left * left * left
    }
}
