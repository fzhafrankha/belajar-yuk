package app.belajaryuk.android.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CaptureStepTest {
    private fun step(
        hasCamera: Boolean = true,
        granted: Boolean = false,
        requestedBefore: Boolean = false,
        shouldShowRationale: Boolean = false,
        hasPhoto: Boolean = false,
    ) = captureStep(hasCamera, granted, requestedBefore, shouldShowRationale, hasPhoto)

    @Test fun noCameraWinsOverEverything() =
        assertEquals(CaptureStep.NoCamera, step(hasCamera = false, granted = true, hasPhoto = true))

    @Test fun photoGoesToReview() =
        assertEquals(CaptureStep.Review, step(granted = true, hasPhoto = true))

    @Test fun photoGoesToReviewEvenWithoutPermission() =
        assertEquals(CaptureStep.Review, step(hasPhoto = true))

    @Test fun grantedGoesLive() = assertEquals(CaptureStep.Live, step(granted = true))

    @Test fun neverAskedAsksPermission() = assertEquals(CaptureStep.AskPermission, step())

    @Test fun deniedOnceExplains() =
        assertEquals(CaptureStep.Explain, step(requestedBefore = true, shouldShowRationale = true))

    @Test fun deniedForeverAfterRequestOpensSettings() =
        assertEquals(CaptureStep.OpenSettings, step(requestedBefore = true, shouldShowRationale = false))

    // Asking or opening settings would start another app over the lock.
    @Test fun insideTheLockItNeverAsksOrOpensSettings() {
        val asking = setOf(CaptureStep.AskPermission, CaptureStep.Explain, CaptureStep.OpenSettings)
        for (requested in listOf(false, true)) for (rationale in listOf(false, true)) {
            val s = captureStep(true, granted = false, requestedBefore = requested, shouldShowRationale = rationale, hasPhoto = false, inLock = true)
            assertEquals(CaptureStep.NotAllowedInLock, s)
            assertTrue(s !in asking)
        }
        assertEquals(CaptureStep.Live, captureStep(true, true, false, false, false, inLock = true))
        assertEquals(CaptureStep.Review, captureStep(true, false, false, false, true, inLock = true))
    }
}
