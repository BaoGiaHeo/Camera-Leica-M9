package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingModeLunaDreamVersionsTest {
    @Test
    fun onlyTwoLunaDreamModesArePersistableAndExclusive() {
        val modes = listOf(
            ProcessingPrimaryMode.LUNA_DREAM_10 to "luna10",
            ProcessingPrimaryMode.LUNA_DREAM_20 to "luna20"
        )
        modes.forEach { (primary, stored) ->
            val enabled = ProcessingModeController.transition(
                ProcessingModeSnapshot(
                    nightShotMode = "night",
                    hdrToneMappingEnabled = true,
                    livePhotoEnabled = true
                ),
                primary,
                enabled = true
            )
            assertEquals(stored, enabled.lunaDreamMode)
            assertEquals("off", enabled.nightShotMode)
            assertTrue(!enabled.hdrToneMappingEnabled)
            assertEquals(primary, enabled.activePrimaryMode())
            assertTrue(ProcessingModeController.livePhotoLocked(enabled))
            assertEquals(false, enabled.livePhotoEnabled)
            val disabled = ProcessingModeController.transition(enabled, primary, enabled = false)
            assertEquals("off", disabled.lunaDreamMode)
        }
    }

    @Test
    fun previousVersionsMigrateIntoTheTwoSupportedModes() {
        assertEquals("luna10", normalizeLunaDreamModeId("luna15"))
        assertEquals("luna10", normalizeLunaDreamModeId("luna10"))
        assertEquals("luna20", normalizeLunaDreamModeId("luna20"))
        assertEquals("luna20", normalizeLunaDreamModeId("luna25"))
        assertEquals("luna20", normalizeLunaDreamModeId("luna30"))
        assertEquals("off", normalizeLunaDreamModeId("off"))
    }
}
