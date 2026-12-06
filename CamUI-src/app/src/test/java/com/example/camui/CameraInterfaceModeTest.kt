package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CameraInterfaceModeTest {
    @Test
    fun allFourInterfacesHaveStablePreferencesAndDisplayLabels() {
        assertEquals(
            listOf("standard", "xpro3", "xhalf", "xhalf_film"),
            CameraInterfaceMode.values().map { it.preferenceValue }
        )
        assertEquals("STANDARD", CameraInterfaceMode.STANDARD.label)
        assertEquals("X-PRO 3", CameraInterfaceMode.X_PRO_3.label)
        assertEquals("Fujifilm X Half Mode", CameraInterfaceMode.X_HALF.fullLabel)
        assertEquals("Fujifilm X Half Film Mode", CameraInterfaceMode.X_HALF_FILM.fullLabel)
    }

    @Test
    fun everyInterfaceCanBeRestoredFromItsPersistedPreference() {
        CameraInterfaceMode.values().forEach { mode ->
            assertEquals(mode, CameraInterfaceMode.fromPreference(mode.preferenceValue))
        }
        assertNull(CameraInterfaceMode.fromPreference(null))
        assertNull(CameraInterfaceMode.fromPreference("unknown"))
    }

    @Test
    fun filmModeIsDistinctFromRegularXHalf() {
        assertEquals(false, CameraInterfaceMode.X_HALF == CameraInterfaceMode.X_HALF_FILM)
        assertEquals("xhalf", CameraInterfaceMode.X_HALF.preferenceValue)
        assertEquals("xhalf_film", CameraInterfaceMode.X_HALF_FILM.preferenceValue)
    }
}
