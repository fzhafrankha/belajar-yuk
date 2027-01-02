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
    const val PHOTO_MAX_EDGE_PX = 2048 // longest side of a photo kept for a note; the size limit is not yet decided
    const val PHOTO_JPEG_QUALITY = 85

    // Notes. Proposals, not yet confirmed by the spec; sizes are canvas units.
    const val NOTE_UNDO_LIMIT = 100
    const val NOTE_TOPIC_WIDTH = 320f
    const val NOTE_TOPIC_GAP = 40f
    const val NOTE_TOPIC_HEADER = 56f
    const val NOTE_PADDING = 16f // between a topic frame and its items
    const val NOTE_ITEM_GAP = 12f
    const val NOTE_ITEM_MIN_HEIGHT = 80f
    const val NOTE_LINE_HEIGHT = 24f
    const val NOTE_MATH_LINES = 2 // an equation with a fraction or a sum is about two lines tall
    const val NOTE_MATH_MAX_CHARS = 500 // a longer line is shown as it was typed
    const val NOTE_LINE_CHARS = 30 // text that fits on one line of an item
    // Note canvas. One canvas unit is 1 dp at zoom 1; touch sizes are screen dp.
    const val NOTE_MIN_ZOOM = 0.25f
    const val NOTE_MAX_ZOOM = 4f
    const val NOTE_SAVE_DELAY_MS = 1_000L // quiet time after an edit before it is written
    const val NOTE_TEXT_WIDTH = 240f
    const val NOTE_STICKY_SIZE = 160f
    const val NOTE_MIN_BLOCK = 40f
    const val NOTE_TEXT_PADDING = 8f
    const val NOTE_STROKE_WIDTH = 3f
    const val NOTE_STROKE_STEP = 2f // points closer than this are not kept
    const val NOTE_HANDLE_RADIUS_DP = 8f
    const val NOTE_TOUCH_DP = 24f // half of the 48 dp touch target, around the handle and thin blocks

    // Function graph block. Proposals, not yet confirmed by the spec.
    const val NOTE_GRAPH_MAX_LINES = 3 // functions drawn in one graph
    const val NOTE_GRAPH_MAX_CHARS = 200 // the whole text of a graph, and so one formula
    const val NOTE_GRAPH_SAMPLES = 400
    const val NOTE_GRAPH_WIDTH = 280f
    const val NOTE_GRAPH_HEIGHT = 220f
    const val NOTE_GRAPH_X_MIN = -10.0
    const val NOTE_GRAPH_X_MAX = 10.0
    const val NOTE_GRAPH_TICKS = 6 // scale lines aimed at per axis
    const val NOTE_GRAPH_Y_LOW_PERCENTILE = 0.05 // the automatic y range ignores the extreme values beyond these
    const val NOTE_GRAPH_Y_HIGH_PERCENTILE = 0.95
    const val NOTE_GRAPH_Y_PADDING = 0.1 // share of the y range added on each side
    const val NOTE_GRAPH_FLAT_HALF_RANGE = 1.0 // y range either side of a constant
    const val NOTE_GRAPH_FIELD_HEIGHT = 96f // the formula field under a graph being edited, three lines
    const val NOTE_GRAPH_PICK_FIRST_STEPS = 200 // points tried across the touch reach in the first round, dense enough not to miss a steep or oscillating branch
    const val NOTE_GRAPH_PICK_STEPS = 24 // points tried across the narrowed range, per later round
    const val NOTE_GRAPH_PICK_ROUNDS = 6 // each round narrows the search to the best point's neighbours

    // Account and sync with the app's own server. Proposals, not yet confirmed by the spec.
    const val API_CONNECT_TIMEOUT_MS = 10_000
    const val API_READ_TIMEOUT_MS = 30_000
    const val API_MAX_JSON_BYTES = 8 * 1024 * 1024 // a /sync reply
    const val API_MAX_IMAGE_BYTES = 4 * 1024 * 1024 // the server's MAX_IMAGE_BYTES
    const val API_MAX_TOKEN_CHARS = 512
    const val PASSWORD_MIN_CHARS = 8 // the server's limits
    const val PASSWORD_MAX_CHARS = 128
    const val MAX_EMAIL_CHARS = 254
    const val GOOGLE_SIGN_IN_TTL_MS = 10 * 60_000L // a browser sign-in left longer than this is ignored on return
    // The server's limits for /sync (Belajar-Yuk-Backend src/config.ts); a note past them stays on the phone only.
    const val SYNC_MAX_NOTES = 200
    const val SYNC_MAX_BODY_BYTES = 8 * 1024 * 1024 - 64 * 1024 // the server's 8 MiB, less room for the wrapper
    const val NOTE_MAX_BLOCKS = 50_000
    const val NOTE_MAX_TITLE_CHARS = 200
    const val NOTE_MAX_TEXT_CHARS = 100_000
    const val NOTE_MAX_POINTS = 20_000 // values, so pairs are half this
    const val ANALYSIS_POLL_MS = 2_000L
    const val ANALYSIS_WAIT_MS = 90_000L // per photo and sync; a job still running is picked up by the next sync
    const val ANALYSIS_MAX_TRIES = 3 // failed analyses of one photo before it is no longer sent on its own

    const val PHASE_TONE_MS = 400
    // The tone starts late: releasing at exactly its length may clip its end.
    const val PHASE_TONE_RELEASE_MARGIN_MS = 200

    // Study sound. Proposals, not yet confirmed by the spec; volumes are 0..100.
    const val DEFAULT_FILE_VOLUME = 70
    const val DEFAULT_AMBIENCE_VOLUME = 50
    const val DEFAULT_NOISE_VOLUME = 40
    const val AMBIENCE_CACHE_BYTES = 20L * 1024 * 1024 // downloaded recordings kept on the phone
    const val MAX_AUDIO_PICKS = 20
    const val MAX_FOLDER_TRACKS = 500

    const val NOISE_SAMPLE_RATE = 44_100
    const val NOISE_CHUNK_MS = 100 // samples generated per write
    const val NOISE_BUFFER_MS = 400 // AudioTrack buffer, at least the platform minimum
    const val SOUND_WAKE_LOCK_MARGIN_MS = 60_000L
    const val SOUND_REGAIN_DELAY_MS = 500L // volumes set again this long after focus returns

    // Oldest WebView major version the YouTube player page is shown on.
    // shortcut: hanya 58 (gagal) dan 124 (jalan) yang diukur; turunkan bila versi di antaranya terbukti jalan
    const val MIN_WEBVIEW_MAJOR = 124

    // Score forecast. Proposals, not yet measured on real scores.
    const val FORECAST_MIN_SCORES = 3
    const val PRACTICE_WEIGHT = 0.15 // share of practice mastery in a forecast
    const val PRACTICE_MIN_CHAPTERS = 2 // chapters of practice before it counts
    const val FORECAST_MIN_HALF_WIDTH = 3.0 // percent, so a perfect line still shows a range
    const val GRADE_HALF_BAND = 5.0 // percent, half a grade band: the narrowest range on the grade tracks

    // School scores and practice. Proposals, not yet confirmed by the spec.
    const val MAX_COURSE_NAME = 60
    const val PRACTICE_LIMIT = 2000
    // A new subject's period is the current semester: July-December, or January-June.
    const val FIRST_SEMESTER_START_MONTH = 7
    const val SECOND_SEMESTER_START_MONTH = 1
    const val SEMESTER_START_DAY = 1
    const val SEMESTER_MONTHS = 6
    const val SCORE_DECIMALS = 2 // typed scores and targets keep this many decimals, the same as they are shown
    const val SCORE_LIMIT = 2000 // the oldest added are dropped past this, as with PRACTICE_LIMIT
    // A grading scale picked or typed for an Other subject.
    const val MAX_SCALE_DIGITS = 4 // whole-number digits of a custom scale's lowest and highest number
    const val MAX_SCALE_LABELS = 20
    const val MAX_SCALE_LABEL_CHARS = 8
    const val WHOLE_NUMBER_SPAN = 100.0 // a number scale this wide or wider shows whole numbers, as 0-100 always has

    // Practice question packs, downloaded from GitHub releases. Proposals, not yet confirmed by the spec.
    const val PRACTICE_INDEX_URL = "https://github.com/fzhafrankha/belajar-yuk/releases/download/latihan-index/index.json"
    const val PRACTICE_URL_PREFIX = "https://github.com/fzhafrankha/belajar-yuk/releases/download/"
    // Where GitHub redirects release assets; confirmed 2026-12-06 with curl -sI on the ambience-v1 asset.
    val PRACTICE_REDIRECT_HOSTS = setOf("release-assets.githubusercontent.com")
    const val PRACTICE_INDEX_MAX_BYTES = 256 * 1024
    const val PRACTICE_PACK_MAX_BYTES = 256 * 1024
    const val PRACTICE_MAX_REDIRECTS = 3
    const val PRACTICE_MIN_QUESTIONS = 5
    const val PRACTICE_MAX_QUESTIONS = 60
    const val PRACTICE_MIN_OPTIONS = 2
    const val PRACTICE_MAX_OPTIONS = 6
    const val PRACTICE_MAX_TEXT = 1500
    const val PRACTICE_CONNECT_TIMEOUT_MS = 10_000
    const val PRACTICE_READ_TIMEOUT_MS = 20_000

    // Official Pearson past papers, shown as pictures inside the lock. Proposals, not yet confirmed by the spec.
    // Fixes https, host, no port and no userinfo; every shipped link must also equal an entry of pearson.json.
    const val PEARSON_URL_PREFIX = "https://qualifications.pearson.com/content/dam/pdf/"
    const val PEARSON_PDF_MAX_BYTES = 8 * 1024 * 1024 // the 2024-2025 4MA1 papers are 0.6-1.3 MB
    const val PEARSON_MAX_PAGES = 100 // a paper has about 24-32 pages
    const val PEARSON_MAX_TITLE = 80
    const val PEARSON_RENDER_MAX_WIDTH_PX = 1080 // a page bitmap is at most 1080 x 1620 x 4 bytes, about 7 MB
    const val PEARSON_PAGE_MAX_ASPECT = 1.5 // height / width; taller pages are drawn squeezed rather than in a huge bitmap
    const val PEARSON_PLACEHOLDER_ASPECT = 1.414 // A4, until the page is drawn
    const val PEARSON_CACHED_PAGES = 4 // page bitmaps kept at once: those on screen and the next one
}

/** Two-sided 95% Student-t critical values (97.5th percentile) from the standard t table, for the forecast range. */
object TQuantiles {
    private const val LARGE_DF_VALUE = 1.96 // normal quantile, used past the last table entry
    private val TWO_SIDED_95 = doubleArrayOf(
        12.706, 4.303, 3.182, 2.776, 2.571, 2.447, 2.365, 2.306, 2.262, 2.228, // df 1..10
        2.201, 2.179, 2.160, 2.145, 2.131, 2.120, 2.110, 2.101, 2.093, 2.086, // df 11..20
        2.080, 2.074, 2.069, 2.064, 2.060, 2.056, 2.052, 2.048, 2.045, 2.042, // df 21..30
    )

    private const val FIRST_TABLE_LAST_DF = 30

    /** Coarser table for df 31..120 as (df, value); a df between entries takes the next entry up, never too narrow. */
    private val COARSE_TWO_SIDED_95 = listOf(40 to 2.021, 60 to 2.000, 120 to 1.980)

    /** Critical value for [df] degrees of freedom, which must be at least 1. */
    fun twoSided95(df: Int): Double {
        require(df >= 1) { "df must be at least 1, was $df" }
        if (df <= FIRST_TABLE_LAST_DF) return TWO_SIDED_95[df - 1]
        return COARSE_TWO_SIDED_95.firstOrNull { it.first >= df }?.second ?: LARGE_DF_VALUE
    }
}
