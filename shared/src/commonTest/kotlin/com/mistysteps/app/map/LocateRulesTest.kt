package com.mistysteps.app.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocateRulesTest {
    private val now = 100_000L

    private fun fix(time: Long, accuracy: Float? = 10f) =
        Fix(53.2, 5.8, bearing = null, speed = null, accuracy = accuracy, time = time)

    @Test
    fun noTapIsIdle() {
        assertEquals(LocateStatus.Idle, LocateRules.status(null, now, tappedAt = null))
    }

    @Test
    fun noFixWithinTimeoutIsLooking() {
        assertEquals(LocateStatus.Looking, LocateRules.status(null, now, tappedAt = now - 5_000))
    }

    @Test
    fun noFixAfterTimeoutIsNotFound() {
        assertEquals(LocateStatus.NotFound, LocateRules.status(null, now, tappedAt = now - LocateRules.TIMEOUT_MS))
    }

    @Test
    fun staleFixIsLooking() {
        assertEquals(LocateStatus.Looking, LocateRules.status(fix(now - 60_000), now, tappedAt = now - 1_000))
    }

    @Test
    fun freshGoodFixIsIdle() {
        assertEquals(LocateStatus.Idle, LocateRules.status(fix(now - 1_000, accuracy = 12f), now, tappedAt = now - 1_000))
    }

    @Test
    fun freshPoorFixIsImprovingWithAccuracy() {
        assertEquals(LocateStatus.Improving(42), LocateRules.status(fix(now - 1_000, accuracy = 41.6f), now, tappedAt = now - 1_000))
    }

    @Test
    fun freshFixWithNullAccuracyIsImprovingNull() {
        assertEquals(LocateStatus.Improving(null), LocateRules.status(fix(now - 1_000, accuracy = null), now, tappedAt = now - 1_000))
    }

    @Test
    fun poorFixAfterTimeoutIsIdle() {
        assertEquals(LocateStatus.Idle, LocateRules.status(fix(now - 1_000, accuracy = 80f), now, tappedAt = now - LocateRules.TIMEOUT_MS))
    }

    @Test
    fun fixExactlyTenSecondsOldIsReadyToFly() {
        assertTrue(LocateRules.readyToFly(fix(now - FixRules.MAX_AGE_MS), now))
    }

    @Test
    fun futureFixIsReadyToFly() {
        assertTrue(LocateRules.readyToFly(fix(now + 3_000), now))
    }

    @Test
    fun nullFixIsNotReadyToFly() {
        assertFalse(LocateRules.readyToFly(null, now))
    }

    @Test
    fun nanAccuracyIsImprovingNull() {
        assertEquals(LocateStatus.Improving(null), LocateRules.status(fix(now - 1_000, accuracy = Float.NaN), now, tappedAt = now - 1_000))
    }

    @Test
    fun flyesOnceWhenAFreshFixArrivesInTime() {
        assertTrue(LocateRules.shouldFly(fix(now - 1_000), now, tappedAt = now - 5_000, flown = false))
        assertFalse(LocateRules.shouldFly(fix(now - 1_000), now, tappedAt = now - 5_000, flown = true))
    }

    @Test
    fun neverFliesAfterTheTimeout() {
        assertFalse(LocateRules.shouldFly(fix(now - 1_000), now, tappedAt = now - LocateRules.TIMEOUT_MS, flown = false))
    }

    @Test
    fun doesNotFlyToAStaleFix() {
        assertFalse(LocateRules.shouldFly(fix(now - 60_000), now, tappedAt = now - 1_000, flown = false))
    }

    // --- network approximation: shown first, GPS takes over ---

    private fun approx(age: Long = 1_000, accuracy: Float? = 116.3f) = fix(now - age, accuracy)
    private val tappedNow = now - 1_000

    @Test
    fun freshApproxWithoutGpsIsApproximate() {
        assertEquals(LocateStatus.Approximate(116), LocateRules.status(null, now, tappedNow, approx()))
    }

    @Test
    fun approxWithNullAccuracyIsApproximateNull() {
        assertEquals(LocateStatus.Approximate(null), LocateRules.status(null, now, tappedNow, approx(accuracy = null)))
    }

    @Test
    fun staleApproxIsStillLooking() {
        assertEquals(LocateStatus.Looking, LocateRules.status(null, now, tappedNow, approx(age = 60_000)))
    }

    @Test
    fun freshGpsBeatsApprox() {
        assertEquals(LocateStatus.Idle, LocateRules.status(fix(now - 1_000, accuracy = 12f), now, tappedNow, approx()))
    }

    @Test
    fun approxAfterTimeoutEndsQuietly() {
        assertEquals(LocateStatus.Idle, LocateRules.status(null, now, now - LocateRules.TIMEOUT_MS, approx()))
    }

    @Test
    fun noApproxAfterTimeoutIsNotFound() {
        assertEquals(LocateStatus.NotFound, LocateRules.status(null, now, now - LocateRules.TIMEOUT_MS, null))
    }

    @Test
    fun shouldFlyApproxWhenOnlyApproxIsFresh() {
        assertTrue(LocateRules.shouldFlyApprox(null, approx(), now, tappedNow, flown = false))
    }

    @Test
    fun shouldNotFlyApproxWhenGpsIsFresh() {
        assertFalse(LocateRules.shouldFlyApprox(fix(now - 1_000), approx(), now, tappedNow, flown = false))
    }

    @Test
    fun shouldNotFlyApproxTwice() {
        assertFalse(LocateRules.shouldFlyApprox(null, approx(), now, tappedNow, flown = true))
    }

    @Test
    fun shouldNotFlyApproxAfterTimeout() {
        assertFalse(LocateRules.shouldFlyApprox(null, approx(), now, now - LocateRules.TIMEOUT_MS, flown = false))
    }

    @Test
    fun shouldNotFlyApproxToAStaleApprox() {
        assertFalse(LocateRules.shouldFlyApprox(null, approx(age = 60_000), now, tappedNow, flown = false))
    }

    @Test
    fun pickTargetPrefersFreshGps() {
        val gps = fix(now - 1_000, accuracy = 8f)
        assertEquals(gps, LocateRules.pickTarget(gps, approx(), now))
    }

    @Test
    fun pickTargetUsesFreshApproxWhenGpsIsStale() {
        val a = approx()
        assertEquals(a, LocateRules.pickTarget(fix(now - 60_000), a, now))
        assertEquals(a, LocateRules.pickTarget(null, a, now))
    }

    @Test
    fun pickTargetFallsBackToStaleGps() {
        val old = fix(now - 60_000)
        assertEquals(old, LocateRules.pickTarget(old, approx(age = 60_000), now))
    }

    @Test
    fun pickTargetNullWhenNothing() {
        assertEquals(null, LocateRules.pickTarget(null, null, now))
    }

    @Test
    fun aRoughButFreshGpsFixBeatsAnApprox() {
        assertEquals(LocateStatus.Improving(183), LocateRules.status(fix(now - 1_000, accuracy = 182.65f), now, tappedNow, approx()))
    }

    @Test
    fun pickTargetKeepsAGpsFixThatIsTwentySecondsOld() {
        val gps = fix(now - 20_000)
        assertEquals(gps, LocateRules.pickTarget(gps, approx(), now))
    }

    @Test
    fun pickTargetSwitchesToApproxAfterTheGpsGrace() {
        val a = approx()
        assertEquals(a, LocateRules.pickTarget(fix(now - LocateRules.GPS_GRACE_MS - 1), a, now))
    }

    @Test
    fun pickTargetKeepsGpsExactlyAtTheGraceLimit() {
        val gps = fix(now - LocateRules.GPS_GRACE_MS)
        assertEquals(gps, LocateRules.pickTarget(gps, approx(), now))
    }

    @Test
    fun usablePositionIsAGpsFixInsideTheGrace() {
        val gps = fix(now - 20_000)
        assertEquals(gps, LocateRules.usablePosition(gps, approx(), now))
    }

    @Test
    fun usablePositionFallsBackToAFreshApprox() {
        val a = approx()
        assertEquals(a, LocateRules.usablePosition(fix(now - 60_000), a, now))
    }

    @Test
    fun usablePositionIsNullWhenEverythingIsOld() {
        assertEquals(null, LocateRules.usablePosition(fix(now - 60_000), approx(age = 60_000), now))
        assertEquals(null, LocateRules.usablePosition(null, null, now))
    }
}
