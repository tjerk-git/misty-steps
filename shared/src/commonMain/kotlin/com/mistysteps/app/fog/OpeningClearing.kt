package com.mistysteps.app.fog

/**
 * The clearing that opens around you when the app has your position, before you start wandering. It is only drawn:
 * nothing is saved to the trail, the mist count or a backup. When a walk starts, the real start spot (same size) takes over.
 */
object OpeningClearing {
    /** How long the clearing takes to open. */
    const val FADE_MS = 1_500L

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
