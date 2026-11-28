package com.mistysteps.app.data

import kotlin.math.roundToInt

/** Values shared by the fog logic on every platform. */
object FogConstants {
    /** The radius every spot had before it became a setting; spots stored without a radius get this. */
    const val CLEAR_RADIUS_M = 50.0

    /** The biggest radius any stored spot can have: old walk starts were stored at 100 m (twice the old fixed 50 m). Keep it, the fog painter uses it to look far enough for spots. */
    const val START_CLEAR_RADIUS_M = 100.0
}

/** How much mist a step clears, as picked in the settings. Platforms keep the choice and set [clearRadiusM] at start. */
object FogSettings {
    /** The range of the slider, in whole metres. */
    const val MIN_M = 5.0
    const val MAX_M = 25.0
    const val DEFAULT_M = 25.0

    /** Radius of the mist cleared around each new spot. */
    var clearRadiusM = DEFAULT_M

    /** The spot where a walk starts gets a clearing twice as big. */
    val startRadiusM: Double get() = clearRadiusM * 2

    /** A stored or dragged radius as a whole number of metres inside the range; an old 50 m becomes 25, NaN the default. */
    fun normalize(radiusM: Double): Double =
        if (radiusM.isNaN()) DEFAULT_M else radiusM.roundToInt().coerceIn(MIN_M.toInt(), MAX_M.toInt()).toDouble()
}

data class TrailPoint(
    val lat: Double,
    val lon: Double,
    val time: Long,
    val radius: Double = FogConstants.CLEAR_RADIUS_M,
    /** The walk this spot belongs to; null for spots from before walks were logged. */
    val sessionId: Long? = null,
    /** Set when the magic eraser cleared this spot: the stroke (its start time) it belongs to. Walked spots have null. */
    val eraseStroke: Long? = null,
)
