package com.example.camui

import org.junit.Assert.assertTrue
import org.junit.Test

class CameraIdsScreenTest {
    @Test
    fun preservesNonNumericCameraIds() {
        val record = CameraIdRecord(
            cameraId = "logical-back-main",
            facing = "BACK (sau)",
            physicalCameraIds = listOf("wide-sensor", "tele-sensor")
        )
        val report = cameraIdScanReport(CameraIdScanResult(listOf(record)))

        assertTrue(report.contains("Camera ID: logical-back-main"))
        assertTrue(report.contains("Physical camera IDs: wide-sensor, tele-sensor"))
    }

    @Test
    fun exportsCameraCharacteristicsWithoutInventingMissingValues() {
        val record = CameraIdRecord(cameraId = "0", facing = "BACK (sau)")
        val report = record.toReportText()

        assertTrue(report.contains("Facing: BACK (sau)"))
        assertTrue(report.contains("Focal length: Không công bố"))
        assertTrue(report.contains("RAW_SENSOR outputs: Không công bố"))
        assertTrue(report.contains("Capabilities: Không công bố"))
    }

    @Test
    fun recordsErrorsPerCameraAndStillExportsOtherIds() {
        val result = CameraIdScanResult(
            records = listOf(
                CameraIdRecord(cameraId = "0"),
                CameraIdRecord(cameraId = "2", error = "CameraAccessException")
            )
        )
        val report = cameraIdScanReport(result)

        assertTrue(report.contains("Camera ID: 0"))
        assertTrue(report.contains("Camera ID: 2"))
        assertTrue(report.contains("Read error: CameraAccessException"))
    }
}
