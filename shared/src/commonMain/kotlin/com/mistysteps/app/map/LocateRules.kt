package com.mistysteps.app.map

import kotlin.math.roundToInt

/** What the locate button is doing, for the spinner and the message under the mist counter. */
sealed interface LocateStatus {
    data object Idle : LocateStatus
    data object Looking : LocateStatus

    /** A fresh fix exists but it is rough; [accuracyM] is null when the platform gave none. */
    data class Improving(val accuracyM: Int?) : LocateStatus

    data object NotFound : LocateStatus
}

object LocateRules {
    const val TIMEOUT_MS = 20_000L
    const val GOOD_ACCURACY_M = 35f

    /** True when [fix] is recent enough to fly to; an old fix (the last place you were) is not. */
    fun readyToFly(fix: Fix?, now: Long): Boolean = fix != null && !FixRules.isStale(fix, now)

    /** Fly once per tap, only to a fresh fix, and only while the tap is still waiting: never minutes later. */
    fun shouldFly(fix: Fix?, now: Long, tappedAt: Long, flown: Boolean): Boolean =
        !flown && now - tappedAt < TIMEOUT_MS && readyToFly(fix, now)

    /** The state of a locate tap made at [tappedAt] (null: no tap waiting). */
    fun status(fix: Fix?, now: Long, tappedAt: Long?): LocateStatus {
        if (tappedAt == null) return LocateStatus.Idle
        val waiting = now - tappedAt < TIMEOUT_MS
        if (!readyToFly(fix, now)) return if (waiting) LocateStatus.Looking else LocateStatus.NotFound
        val accuracy = fix!!.accuracy?.takeUnless { it.isNaN() }
        if (accuracy != null && accuracy <= GOOD_ACCURACY_M) return LocateStatus.Idle
        return if (waiting) LocateStatus.Improving(accuracy?.roundToInt()) else LocateStatus.Idle
    }
}
