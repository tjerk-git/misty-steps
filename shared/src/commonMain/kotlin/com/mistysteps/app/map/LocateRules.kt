package com.mistysteps.app.map

import kotlin.math.roundToInt

/** What the locate button is doing, for the spinner and the message under the mist counter. */
sealed interface LocateStatus {
    data object Idle : LocateStatus
    data object Looking : LocateStatus

    /** A fresh fix exists but it is rough; [accuracyM] is null when the platform gave none. */
    data class Improving(val accuracyM: Int?) : LocateStatus

    /** No fresh GPS yet, but a rough network position is on the map; [accuracyM] is null when unknown. */
    data class Approximate(val accuracyM: Int?) : LocateStatus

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

    /** Fly to the rough network position once per tap, while the tap is waiting and GPS has nothing fresh. */
    fun shouldFlyApprox(gps: Fix?, approx: Fix?, now: Long, tappedAt: Long, flown: Boolean): Boolean =
        !flown && now - tappedAt < TIMEOUT_MS && !readyToFly(gps, now) && readyToFly(approx, now)

    /** Where the map looks: a fresh GPS fix, else a fresh network fix, else the old GPS fix (the last place you were). */
    fun pickTarget(gps: Fix?, approx: Fix?, now: Long): Fix? = when {
        readyToFly(gps, now) -> gps
        readyToFly(approx, now) -> approx
        else -> gps
    }

    /** The state of a locate tap made at [tappedAt] (null: no tap waiting); [approx] is the network fix, if any. */
    fun status(fix: Fix?, now: Long, tappedAt: Long?, approx: Fix? = null): LocateStatus {
        if (tappedAt == null) return LocateStatus.Idle
        val waiting = now - tappedAt < TIMEOUT_MS
        if (!readyToFly(fix, now)) {
            if (readyToFly(approx, now)) {
                return if (waiting) LocateStatus.Approximate(approx!!.accuracy?.takeUnless { it.isNaN() }?.roundToInt()) else LocateStatus.Idle
            }
            return if (waiting) LocateStatus.Looking else LocateStatus.NotFound
        }
        val accuracy = fix!!.accuracy?.takeUnless { it.isNaN() }
        if (accuracy != null && accuracy <= GOOD_ACCURACY_M) return LocateStatus.Idle
        return if (waiting) LocateStatus.Improving(accuracy?.roundToInt()) else LocateStatus.Idle
    }
}
