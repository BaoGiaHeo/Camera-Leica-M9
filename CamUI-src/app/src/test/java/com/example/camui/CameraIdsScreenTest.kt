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

    @Test
    fun reportSeparatesPublicPhysicalAndDeepProbedIds() {
        val result = CameraIdScanResult(
            records = listOf(
                CameraIdRecord(
                    cameraId = "0",
                    source = "Camera ID công khai",
                    standaloneAccess = "Có trong cameraIdList"
                ),
                CameraIdRecord(
                    cameraId = "ultra-wide",
                    source = "Physical ID ẩn lấy từ Logical Camera",
                    parentId = "0",
                    standaloneAccess = "Chỉ qua logical parent"
                ),
                CameraIdRecord(
                    cameraId = "4",
                    source = "ID phát hiện bằng quét sâu OEM",
                    standaloneAccess = "Chưa xác minh mở độc lập"
                )
            ),
            publicIdCount = 1,
            physicalIdCount = 1,
            numericProbeRange = "0..511",
            numericProbeAttempts = 510,
            numericProbeFoundIds = listOf("4"),
            unreadableIds = listOf("2"),
            limitations = listOf("ID chuỗi OEM chưa thể dò hết")
        )

        val report = cameraIdScanReport(result)
        assertTrue(report.contains("Camera ID công khai: 1"))
        assertTrue(report.contains("ID duy nhất: 3"))
        assertTrue(report.contains("Physical ID phát hiện (unique): 1"))
        assertTrue(report.contains("Quét số: 0..511 · đã thử 510 · tìm thấy 1"))
        assertTrue(report.contains("ID dò sâu: 4"))
        assertTrue(report.contains("Source: Physical ID ẩn lấy từ Logical Camera"))
        assertTrue(report.contains("Logical parent: 0"))
        assertTrue(report.contains("Standalone access: Chỉ qua logical parent"))
        assertTrue(report.contains("ID đã biết nhưng không đọc được: 2"))
        assertTrue(report.contains("LIMIT: ID chuỗi OEM chưa thể dò hết"))
    }

}
