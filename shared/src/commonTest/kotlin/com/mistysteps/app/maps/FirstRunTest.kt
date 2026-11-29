package com.mistysteps.app.maps

import kotlin.test.assertEquals
import kotlin.test.Test

class FirstRunTest {
    private val current = FirstRun.ONBOARDING_VERSION

    @Test
    fun aNewInstallGoesThroughOnboardingThenThePicker() {
        assertEquals(FirstRunStage.ONBOARDING, FirstRun.stage(0, false))
        assertEquals(FirstRunStage.PICKER, FirstRun.stage(current, false))
        assertEquals(FirstRunStage.DONE, FirstRun.stage(current, true))
    }

    @Test
    fun anExistingUserWhoSawAnOlderOnboardingSeesTheNewOneOnce() {
        assertEquals(FirstRunStage.ONBOARDING, FirstRun.stage(current - 1, true))
        assertEquals(FirstRunStage.DONE, FirstRun.stage(current, true))
    }

    @Test
    fun onboardingIsNotShownAgainOnceDone() {
        assertEquals(FirstRunStage.PICKER, FirstRun.stage(current, false))
    }

    @Test
    fun aNewerSavedVersionShowsNothingExtra() {
        assertEquals(FirstRunStage.DONE, FirstRun.stage(current + 1, true))
    }
}
