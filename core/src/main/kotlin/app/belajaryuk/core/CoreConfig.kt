package app.belajaryuk.core

object CoreConfig {
    const val WARNING_MINUTES = 5
    const val DEFAULT_EXIT_WAIT_SECONDS = 120

    // Duration bounds are a proposal, not yet confirmed by the spec.
    const val MIN_DURATION_MINUTES = 1
    const val MAX_DURATION_MINUTES = 720

    // Provisional until measured on a device (Task 13).
    const val GUARD_SECONDS = 45

    const val HEARTBEAT_SECONDS = 30
    const val LOCK_POLL_MS = 500L
    const val USAGE_WINDOW_MS = 10_000L
    const val USAGE_SKEW_MS = 5_000L
    const val FIRST_USAGE_WINDOW_MS = 3_600_000L

    // Off readings in a row, LOCK_POLL_MS apart (5 s), before a permission counts as lost:
    // Android 8 briefly reads the overlay permission as off around system pages.
    const val PERMISSION_OFF_READINGS = 10

    // Polls (10 s) a blocked app may stay covered without the lock screen coming in front;
    // Android 8 delays the lock about 5 s after Home.
    const val LOCK_START_LIMIT_POLLS = 20
    const val DEFAULT_NOW_MINUTES = 25
    const val MIN_EXIT_WAIT_SECONDS = 30
    const val EXIT_WAIT_STEP_SECONDS = 30

    // How often a visible screen rereads permissions and which schedules are locked.
    const val SCREEN_REFRESH_MS = 1_000L

    // What a new schedule starts with in the editor.
    const val DEFAULT_SCHEDULE_START_MINUTE = 19 * 60 + 30
    const val DEFAULT_SCHEDULE_MINUTES = 60

    // Proposals, not yet confirmed by the spec.
    const val INTERRUPTED_AFTER_SECONDS = 120
    const val MAX_EXIT_WAIT_SECONDS = 600
    const val HISTORY_LIMIT = 200
    const val MIN_PHASE_MINUTES = 1
    const val MAX_PHASE_MINUTES = 120
    const val PHASE_TONE_VOLUME = 80 // 0..100 of the media volume

    const val PHASE_TONE_MS = 400
    // The tone starts late: releasing at exactly its length may clip its end.
    const val PHASE_TONE_RELEASE_MARGIN_MS = 200

    // Oldest WebView major version the YouTube player page is shown on.
    // shortcut: hanya 58 (gagal) dan 124 (jalan) yang diukur; turunkan bila versi di antaranya terbukti jalan
    const val MIN_WEBVIEW_MAJOR = 124
}
