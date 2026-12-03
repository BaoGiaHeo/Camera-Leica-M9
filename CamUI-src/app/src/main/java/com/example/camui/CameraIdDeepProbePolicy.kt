package com.example.camui

/**
 * Bounded, read-only OEM camera-ID discovery heuristics.
 *
 * Android does not guarantee that numeric IDs outside cameraIdList exist. A candidate is
 * considered discovered only after CameraManager.getCameraCharacteristics() returns metadata.
 */
internal object CameraIdDeepProbePolicy {
    const val DEFAULT_FIRST_ID = 0
    const val DEFAULT_LAST_ID = 511
    private const val MAX_PROBE_COUNT = 4096

    val DEFAULT_RANGE: IntRange
        get() = DEFAULT_FIRST_ID..DEFAULT_LAST_ID

    fun sanitizeRange(range: IntRange): IntRange {
        if (range.isEmpty()) return IntRange.EMPTY
        val first = range.first.coerceAtLeast(0)
        val last = minOf(range.last, first + MAX_PROBE_COUNT - 1)
        return if (last < first) IntRange.EMPTY else first..last
    }

    fun shouldProbe(
        candidateId: String,
        publicIds: Set<String>,
        discoveredPhysicalIds: Set<String>,
        alreadyProbedIds: Set<String>
    ): Boolean {
        val numericId = candidateId.toIntOrNull() ?: return false
        if (numericId < 0) return false
        return candidateId !in publicIds &&
            candidateId !in discoveredPhysicalIds &&
            candidateId !in alreadyProbedIds
    }

    fun accessDescription(
        id: String,
        source: String,
        parentId: String?,
        publicIds: Set<String>
    ): String = when {
        id in publicIds ->
            "Có trong CameraManager.cameraIdList · ID độc lập được hệ thống công bố; chưa thử mở"
        parentId != null ->
            "Physical ID ẩn · đọc metadata qua logical parent $parentId; không mở độc lập trên API 29+"
        source.contains("quét sâu", ignoreCase = true) ->
            "ID OEM tìm thấy bằng probe · không có trong cameraIdList; khả năng mở độc lập chưa xác minh"
        else ->
            "Chưa xác định quyền mở độc lập · không tự mở camera trong lúc quét"
    }
}
