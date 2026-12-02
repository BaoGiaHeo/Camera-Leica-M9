package com.example.camui

/** Why the capture pipeline deliberately withheld a JPEG from the gallery. */
internal enum class CaptureRejectionReason {
    NIGHT_SHOT_FRAME_COUNT,
    NIGHT_SHOT_MERGE,
    ORIENTATION_VERIFICATION,
    SELECTED_MODEL,
    OUTPUT_PREFLIGHT,
    OUTPUT_PROCESSING,
    OUTPUT_PIXEL_COUNT,
    FINAL_PIXEL_COUNT
}

/** MP appears only for failures that actually violate a requested pixel budget. */
internal fun captureRejectionHeadline(reason: CaptureRejectionReason): String = when (reason) {
    CaptureRejectionReason.NIGHT_SHOT_FRAME_COUNT ->
        "Đã từ chối ảnh vì Night Shot không thu đủ số khung hợp lệ; ảnh không được lưu. Lý do:"
    CaptureRejectionReason.NIGHT_SHOT_MERGE ->
        "Đã từ chối ảnh vì ghép Night Shot không hoàn tất; ảnh không được lưu. Lý do:"
    CaptureRejectionReason.ORIENTATION_VERIFICATION ->
        "Đã từ chối ảnh vì không xác minh được hướng ảnh/EXIF; ảnh không được lưu. Lý do:"
    CaptureRejectionReason.SELECTED_MODEL ->
        "Đã từ chối ảnh vì model xử lý đã chọn không hoàn tất hoặc không hợp lệ; ảnh không được lưu. Lý do:"
    CaptureRejectionReason.OUTPUT_PREFLIGHT ->
        "Đã từ chối ảnh vì ảnh ghép chưa vượt qua xác minh bộ lọc/watermark trước khi nâng; ảnh không được lưu. Lý do:"
    CaptureRejectionReason.OUTPUT_PROCESSING ->
        "Đã từ chối ảnh vì bước nâng hoặc xuất JPEG không hoàn tất; ảnh không được lưu. Lý do:"
    CaptureRejectionReason.OUTPUT_PIXEL_COUNT ->
        "Đã hủy ảnh vì đầu ra không đạt mục tiêu MP đã chọn; không lưu ảnh sai MP. Lý do:"
    CaptureRejectionReason.FINAL_PIXEL_COUNT ->
        "Đã hủy ảnh vì số pixel cuối không nằm trong dung sai MP của model; ảnh không được lưu. Lý do:"
}
