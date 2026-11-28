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
}
