package com.mistysteps.app.maps

/** The steps shown on top of the map when the app opens, in this order. */
enum class FirstRunStage { ONBOARDING, PICKER, DONE }

object FirstRun {
    /**
     * The onboarding version the app ships. Raise it in a release to show the onboarding once more to everyone who has
     * seen an older one (testers, existing users), without touching their trails or settings.
     */
    const val ONBOARDING_VERSION = 2

    /** Saved on the phone once the onboarding was finished or skipped; holds the [ONBOARDING_VERSION] that was seen (0 = never). */
    const val ONBOARDING_VERSION_KEY = "onboarding_version"

    /**
     * The first step that is still due. The onboarding comes first until the version the person saw ([onboardingSeen]) is
     * the current one; then the province picker, for everyone who hasn't seen it.
     */
    fun stage(onboardingSeen: Int, pickerSeen: Boolean): FirstRunStage = when {
        onboardingSeen < ONBOARDING_VERSION -> FirstRunStage.ONBOARDING
        !pickerSeen -> FirstRunStage.PICKER
        else -> FirstRunStage.DONE
    }
}
