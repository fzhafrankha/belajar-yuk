package app.belajaryuk.android.ui

enum class CaptureStep { NoCamera, AskPermission, Explain, OpenSettings, Live, Review }

fun captureStep(
    hasCamera: Boolean,
    granted: Boolean,
    requestedBefore: Boolean,
    shouldShowRationale: Boolean,
    hasPhoto: Boolean,
): CaptureStep = when {
    !hasCamera -> CaptureStep.NoCamera
    hasPhoto -> CaptureStep.Review
    granted -> CaptureStep.Live
    !requestedBefore -> CaptureStep.AskPermission
    shouldShowRationale -> CaptureStep.Explain
    else -> CaptureStep.OpenSettings
}
