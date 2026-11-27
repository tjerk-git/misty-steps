package com.mistysteps.app.data

/** Values shared by the fog logic on every platform. */
object FogConstants {
    /** The radius every spot had before it became a setting; spots stored without a radius get this. */
    const val CLEAR_RADIUS_M = 50.0

    /** The biggest clearing there can be: the start of a walk at the biggest setting. */
    const val START_CLEAR_RADIUS_M = 100.0
}

/** How much mist a step clears, as picked in the settings. Platforms keep the choice and set [clearRadiusM] at start. */
object FogSettings {
    const val LITTLE_M = 10.0
    const val MEDIUM_M = 25.0
    const val LOT_M = 50.0

    /** The three choices, smallest first. */
    val LEVELS = listOf(LITTLE_M, MEDIUM_M, LOT_M)

    /** Radius of the mist cleared around each new spot. */
    var clearRadiusM = MEDIUM_M

    /** The spot where a walk starts gets a clearing twice as big. */
    val startRadiusM: Double get() = clearRadiusM * 2

    /** The slider position (0 to 2) for a stored radius; anything unknown becomes the middle. */
    fun levelOf(radiusM: Double): Int = LEVELS.indexOf(radiusM).let { if (it < 0) 1 else it }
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
