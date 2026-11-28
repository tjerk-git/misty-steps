package com.mistysteps.app.data

import kotlin.test.Test
import kotlin.test.assertEquals

class FogSettingsTest {
    @Test fun fiftyBecomesTwentyFive() = assertEquals(25.0, FogSettings.normalize(50.0))

    @Test fun tenStaysTen() = assertEquals(10.0, FogSettings.normalize(10.0))

    @Test fun belowMinimumBecomesFive() {
        assertEquals(5.0, FogSettings.normalize(3.0))
        assertEquals(5.0, FogSettings.normalize(-4.0))
        assertEquals(5.0, FogSettings.normalize(0.0))
    }

    @Test fun fractionsRoundToWholeMetres() {
        assertEquals(12.0, FogSettings.normalize(12.4))
        assertEquals(13.0, FogSettings.normalize(12.6))
    }

    @Test fun nanBecomesDefault() = assertEquals(FogSettings.DEFAULT_M, FogSettings.normalize(Double.NaN))

    @Test fun defaultIsTwentyFive() = assertEquals(25.0, FogSettings.DEFAULT_M)
}
