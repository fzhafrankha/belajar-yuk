package app.belajaryuk.android.ui

/** [NotAllowedInLock]: no permission inside a session, where asking or opening settings would leave the lock. */
enum class CaptureStep { NoCamera, AskPermission, Explain, OpenSettings, NotAllowedInLock, Live, Review }

fun captureStep(
    hasCamera: Boolean,
    granted: Boolean,
    requestedBefore: Boolean,
    shouldShowRationale: Boolean,
    hasPhoto: Boolean,
    inLock: Boolean = false,
): CaptureStep = when {
    !hasCamera -> CaptureStep.NoCamera
    hasPhoto -> CaptureStep.Review
    granted -> CaptureStep.Live
    inLock -> CaptureStep.NotAllowedInLock
    !requestedBefore -> CaptureStep.AskPermission
    shouldShowRationale -> CaptureStep.Explain
    else -> CaptureStep.OpenSettings
}
