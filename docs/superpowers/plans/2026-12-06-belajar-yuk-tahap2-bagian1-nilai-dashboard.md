# Belajar Yuk! Tahap 2, Bagian 1: Nilai, target, dashboard — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Pengguna memasukkan pelajaran, nilai sekolah, dan target; layar Beranda menampilkan ringkasan, daftar pelajaran dengan perkiraan SAS, dan detail satu pelajaran dengan grafik.

**Architecture:** Hitungan murni (skala nilai, perkiraan) ada di `:core` dengan tes. Model data baru disimpan di `Store` lewat `Codec`, mengikuti pola yang ada. Satu fungsi murni `buildDashboard` di `app/.../ui/Dashboard.kt` menyusun semua angka dari data mentah, supaya layar hanya menggambar. Layar baru dipasang di `MainActivity` sebagai `Screen` baru; dashboard ada di `HomeScreen` (Beranda), tidak pernah di `LockActivity`.

**Tech Stack:** Kotlin, Compose (`Canvas` untuk grafik), `kotlin-test`. Tanpa dependensi baru, tanpa jaringan.

**Spec:** `docs/superpowers/specs/2026-12-06-belajar-yuk-tahap2-nilai-dashboard-latihan-design.md` (bagian 5 dan 8b; 6.0 hanya untuk menjaga agar tidak ada nilai di layar kunci). Baca juga `docs/figma-prompt.md` untuk aturan warna.

**Di luar rencana ini:** latihan soal, paket soal, tautan Pearson (sub-proyek 2, rencana tersendiri). `PracticeResult` dibuat di sini hanya sebagai model dan penyimpanan supaya perkiraan bisa memakainya; belum ada layar yang mengisinya.

**Paralel:** Task 1 dan 2 tidak saling bergantung dan boleh jalan bersamaan (maks. 2 pengerjaan, maks. 2 Gradle sekaligus di Mac 8 GB). Task selanjutnya berurutan.

## Global Constraints

- Dashboard hanya di layar **Beranda** (`MainActivity`/`HomeScreen`); `LockActivity` dan semua berkas di `lock/` tidak boleh membaca nilai, target, atau perkiraan.
- Perkiraan butuh **minimal 3 nilai sekolah**; nilai latihan saja tidak membuka perkiraan.
- Bobot latihan **15%**: `perkiraan = 0,85 × tren + 0,15 × penguasaan bab`; penguasaan hanya dipakai bila ada hasil di **minimal 2 bab**; tanpa itu 100% tren. Bobot adalah satu konstanta bernama.
- "Diperkirakan mencapai target" memakai **batas bawah** rentang. Perkiraan selalu tampil dengan rentang dan berlabel "perkiraan".
- UH, Tugas, PTS, SAS sama bobotnya di garis tren; bila SAS asli ada di periode itu, dashboard menampilkan hasil nyata, bukan perkiraan.
- Semua nilai disimpan sebagai persen 0–100; skala jalur (Merdeka 0–100, IGCSE 9–1, A Level A*–E) hanya untuk input dan tampilan.
- Warna: amber untuk garis target dan perkiraan; hijau (`doneGreen`) hanya saat target tercapai; merah hanya galat; tidak ada gamifikasi; angka tabular; label ID bisa 30% lebih panjang dari EN.
- minSdk 26. Semua teks lewat `strings.xml` dan `values-in/strings.xml`. Data tetap lokal; tidak ada lalu lintas jaringan baru.
- Nilai di `Codec` dibaca tanpa pernah melempar; entri rusak dilewati.

## Review Focus

Tiap baris punya tes di task yang memilikinya.

1. Semua nilai bertanggal sama, atau dua nilai di hari yang sama: tidak error, titik perkiraan = rata-rata (Task 2).
2. Input nilai kosong, "abc", "-3", "101", "85,5" (koma desimal): yang tak valid ditolak dengan pesan dan tidak tersimpan; "85,5" diterima (Task 1, 6).
3. Nol pelajaran, pelajaran tanpa target, pelajaran tanpa nilai: tampilan kosong yang jelas, tanpa pembagian nol; ringkasan "n dari m" tersembunyi bila tak ada pelajaran bertarget (Task 4, 5).
4. Tanggal periode terbalik ditolak; nilai di luar periode tetap tersimpan tetapi tak ikut perkiraan (Task 3, 4, 6).
5. Data lama atau rusak (kunci tak ada, tipe salah, `NaN`, persen di luar 0–100): daftar kosong atau entri dilewati, tidak pernah crash (Task 3).

---

### Task 1: Skala nilai per jalur

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/GradeScale.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/GradeScaleTest.kt`

**Interfaces:**
- Produces: `enum class Track { MERDEKA, IGCSE, ALEVEL }`; `object GradeScale { fun labels(track: Track): List<String>; fun toPercent(track: Track, input: String): Double?; fun toLabel(track: Track, percent: Double): String }`

- [ ] **Step 1: Tulis tes yang gagal** di `GradeScaleTest`: `igcseGradeIsBandMidpoint` (`toPercent(IGCSE,"9") == 95.0`, `"1" == 15.0`), `aLevelGradeIsBandMidpoint` (`"A*" == 95.0`, `"E" == 45.0`), `merdekaAcceptsDecimalComma` (`"85,5" == 85.5`, `"85.5" == 85.5`, `" 70 " == 70.0`), `rejectsOutOfRangeAndJunk` (Merdeka `"101"`, `"-1"`, `""`, `"abc"`, `"NaN"` semuanya `null`; IGCSE `"10"` dan `"0"` `null`; A Level `"F"` `null`), `labelPicksNearestBand` (`toLabel(IGCSE,71.0)=="7"`, `toLabel(ALEVEL,10.0)=="E"`, `toLabel(MERDEKA,84.6)=="85"`), `tieGoesToTheHigherGrade` (`toLabel(IGCSE,70.0)=="7"`), `labelsAreBestFirst` (IGCSE `["9",…,"1"]`, A Level `["A*","A","B","C","D","E"]`, Merdeka kosong).
- [ ] **Step 2: Jalankan dan pastikan gagal**: `./gradlew --max-workers=2 :core:test --tests '*GradeScaleTest'` → gagal kompilasi (`GradeScale` belum ada).
- [ ] **Step 3: Implementasi `GradeScale`** di berkas di atas. Pita nilai adalah satu tabel bernama `GRADE_BANDS` (IGCSE 9→95, 8→85, …, 1→15; A Level A*→95, A→85, B→75, C→65, D→55, E→45), dengan komentar bahwa ini perkiraan tetap, bukan batas resmi Pearson. Parsing Merdeka: potong spasi, ganti koma dengan titik, `toDoubleOrNull`, tolak non-finite dan di luar 0–100.
- [ ] **Step 4: Jalankan tes**, semua lulus.
- [ ] **Step 5: Commit** `feat(core): grade scales for the Merdeka, IGCSE and A Level tracks`.

### Task 2: Perkiraan nilai

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/Forecast.kt`
- Modify: `core/src/main/kotlin/app/belajaryuk/core/CoreConfig.kt` (tambah konstanta di bawah)
- Test: `core/src/test/kotlin/app/belajaryuk/core/ForecastTest.kt`

**Interfaces:**
- Produces: `data class ScorePoint(val epochDay: Long, val percent: Double)`; `data class Mastery(val percent: Double, val chapters: Int)`; `data class Forecast(val point: Double, val low: Double, val high: Double)`; `fun forecastAt(scores: List<ScorePoint>, targetDay: Long, mastery: Mastery? = null): Forecast?`; `fun gainSinceStart(scores: List<ScorePoint>): Double?`; `fun Forecast.reaches(target: Double): Boolean`.
- Konstanta `CoreConfig`: `FORECAST_MIN_SCORES = 3`, `PRACTICE_WEIGHT = 0.15`, `PRACTICE_MIN_CHAPTERS = 2`, `FORECAST_MIN_HALF_WIDTH = 3.0`, `FORECAST_SIGMAS = 2.0` (usulan, belum diukur pada nilai nyata; beri komentar seperti konstanta lain).

- [ ] **Step 1: Tulis tes yang gagal**: `fewerThanThreeScoresGiveNothing`; `perfectLineExtrapolates` (titik (0,60),(10,70),(20,80), `targetDay=30` → `point` 90.0 dalam 1e-9, `low ≤ point ≤ high`, setengah lebar = `FORECAST_MIN_HALF_WIDTH`); `resultIsClampedTo0And100` ((0,80),(10,90),(20,100), hari 40 → `high == 100.0`, dan garis turun curam → `low == 0.0`); `fewerScoresGiveWiderRange` (data yang sama polanya dengan galat ±2 selang-seling, 3 titik vs 8 titik: lebar rentang 3 titik > 8 titik); `sameDayScoresUseTheMean` ((5,60),(5,70),(5,80) → `point == 70.0`, tidak error); `practiceBlendsAt15Percent` (garis ke 90, `Mastery(50.0, 2)` → `point == 84.0`; `low` dan `high` ikut dicampur dengan bobot sama); `masteryFromOneChapterIsIgnored` (`Mastery(50.0, 1)` → `point == 90.0`); `gainIsLastMinusFirstByDate` (masukan tak berurutan; `null` bila < 2 nilai); `reachesUsesTheLowerBound` (`Forecast(85,78,92).reaches(80)==false`, `.reaches(78)==true`).
- [ ] **Step 2: Jalankan dan pastikan gagal.**
- [ ] **Step 3: Implementasi** sesuai tanda tangan di atas. Regresi linear kuadrat terkecil pada hari; rentang = interval prediksi `FORECAST_SIGMAS × s × √(1 + 1/n + (x0−x̄)²/Sxx)` dengan `s = √(SSE/(n−2))`, minimal `FORECAST_MIN_HALF_WIDTH`; bila `Sxx == 0` (semua hari sama) titik = rata-rata dan `s` = simpangan baku sampel. Semua dijepit ke 0–100. Campuran 15% berlaku untuk `point`, `low`, dan `high`.
- [ ] **Step 4: Jalankan tes**, semua lulus.
- [ ] **Step 5: Commit** `feat(core): trend forecast with a prediction range and the 15% practice blend`.

### Task 3: Model data, Codec, Store

**Files:**
- Modify: `app/src/main/kotlin/app/belajaryuk/android/data/Models.kt`, `Codec.kt`, `Store.kt`; `core/.../CoreConfig.kt` (`MAX_COURSE_NAME = 60`, `PRACTICE_LIMIT = 2000`, `SCORE_LIMIT = 2000`)
- Test: `app/src/test/kotlin/app/belajaryuk/android/data/CodecTest.kt` (tambah)

**Interfaces:**
- Consumes: `Track` (Task 1).
- Produces (Models.kt): `enum class ScoreKind { UH, TUGAS, PTS, SAS }`; `enum class PracticeSource { APP, MANUAL }`; `data class Course(val id: String, val name: String, val track: Track, val grade: Int?, val periodStart: LocalDate, val periodEnd: LocalDate, val examDate: LocalDate?, val target: Double?)`; `data class SchoolScore(val id: String, val courseId: String, val kind: ScoreKind, val percent: Double, val date: LocalDate)`; `data class PracticeResult(val courseId: String, val chapter: String, val percent: Double, val at: Instant, val source: PracticeSource)`.
- Produces (Codec/Store): `Codec.encodeCourses/decodeCourses`, `encodeScores/decodeScores`, `encodePractice/decodePractice` (pola seperti `encodeSchedules`); `Store.courses`, `Store.scores`, `Store.practice` (var, `apply()`), dan `Store.addPractice(r)` yang memotong ke `PRACTICE_LIMIT` seperti `addHistory`.

- [ ] **Step 1: Tulis tes yang gagal** di `CodecTest`: `coursesRoundTrip` (dua pelajaran, satu `examDate`/`target`/`grade` null), `scoresRoundTrip`, `practiceRoundTrip`, `brokenCourseIsSkippedNotFatal` (satu entri tanpa `name`, satu `periodEnd` sebelum `periodStart`, satu nama kosong atau > `MAX_COURSE_NAME`: yang sah tetap terbaca), `invalidPercentIsSkipped` (`-1`, `101`, `NaN`, string), `unknownTrackOrKindIsSkipped`, `garbageOrMissingJsonDecodesEmpty` (`null`, `""`, `"{"`, `"[1,2]"` → daftar kosong untuk ketiganya).
- [ ] **Step 2: Jalankan dan pastikan gagal**: `./gradlew --max-workers=2 :app:testDebugUnitTest --tests '*CodecTest'`.
- [ ] **Step 3: Implementasi** model, fungsi `Codec`, dan properti `Store` dengan kunci `"courses"`, `"scores"`, `"practice"`. Tanggal disimpan `LocalDate.toString()`; waktu `toEpochMilli()`. Baca skalar dengan `string`/`number` yang sudah ada, bukan `getString`.
- [ ] **Step 4: Jalankan tes**, semua lulus; jalankan juga seluruh `:app:testDebugUnitTest` untuk memastikan data lama tidak rusak.
- [ ] **Step 5: Commit** `feat(data): store courses, school scores and practice results`.

### Task 4: Penyusun dashboard

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/ui/Dashboard.kt`
- Test: `app/src/test/kotlin/app/belajaryuk/android/ui/DashboardTest.kt`

**Interfaces:**
- Consumes: `Course`, `SchoolScore`, `PracticeResult`, `HistoryEntry`, `forecastAt`, `gainSinceStart`, `Forecast.reaches`, `Mastery`.
- Produces: `sealed interface Outlook { data class Actual(val percent: Double); data class Estimate(val forecast: Forecast, val scoreCount: Int); data object NotEnough }`; `data class CourseRow(val course: Course, val outlook: Outlook, val gain: Double?, val gap: Double?, val reaches: Boolean?, val weeklyMinutes: List<Int>, val mastery: Mastery?, val scores: List<SchoolScore>)`; `data class Dashboard(val rows: List<CourseRow>, val reaching: Int, val withTarget: Int, val averageGain: Double?)`; `fun buildDashboard(courses: List<Course>, scores: List<SchoolScore>, practice: List<PracticeResult>, history: List<HistoryEntry>, today: LocalDate, zone: ZoneId): Dashboard`; `fun sameSubject(a: String, b: String): Boolean` (potong spasi, abaikan huruf besar kecil).

- [ ] **Step 1: Tulis tes yang gagal**: `scoresOutsideThePeriodAreKeptOutOfTheForecast`; `threeScoresGiveAnEstimateAtTheExamDate` (titik perkiraan di `examDate`, atau `periodEnd` bila kosong); `twoScoresGiveNotEnough`; `aSasScoreInThePeriodShowsTheActualResult` (`Outlook.Actual`, `reaches` dari nilai nyata ≥ target); `gapIsTargetMinusPointAndNullWithoutTarget`; `rowsAreSortedByLargestGapFirstThenNoGapThenName`; `summaryCountsOnlyCoursesWithATarget` (`withTarget`, `reaching`); `noCoursesGivesAnEmptyDashboard` (`averageGain == null`); `weeklyMinutesMatchHistoryBySubjectName` (5 minggu, terlama dulu, minggu mulai Senin, `"matematika "` cocok dengan `"Matematika"`, entri nama lain diabaikan); `masteryUsesTheLatestResultPerChapter` (dua hasil di bab yang sama → yang terbaru; `null` bila tak ada hasil); `practiceMovesTheForecastByThe15PercentBlend` (dua bab dengan penguasaan lain dari tren menggeser `point`).
- [ ] **Step 2: Jalankan dan pastikan gagal.**
- [ ] **Step 3: Implementasi** fungsi di atas. Nilai periode = tanggal dalam `[periodStart, periodEnd]`. Bila ada nilai `SAS` di periode, ambil yang terbaru sebagai `Actual`. Menit belajar dihitung dari `end − start` tiap `HistoryEntry` (semua hasil), dikelompokkan per minggu menurut `start` di `zone`.
- [ ] **Step 4: Jalankan tes**, semua lulus.
- [ ] **Step 5: Commit** `feat(ui): build the dashboard numbers from courses, scores, practice and history`.

### Task 5: Beranda: ringkasan dan daftar pelajaran

**Files:**
- Modify: `app/.../ui/HomeScreen.kt` (tambah dua lapis di atas daftar jadwal), `app/src/main/res/values/strings.xml`, `values-in/strings.xml`
- Create: `app/.../ui/DashboardCards.kt` (composable `SummaryCard`, `CourseCard`)

**Interfaces:**
- Consumes: `buildDashboard`, `Dashboard`, `CourseRow`.
- Produces: `HomeScreen` mendapat parameter `onCourse: (String) -> Unit` dan `onNewCourse: () -> Unit`.

- [ ] **Step 1:** `HomeState` ditambah `dashboard: Dashboard`, dibaca lewat `rememberPolled` yang sama (`buildDashboard(store.courses, store.scores, store.practice, store.history, LocalDate.now(), ZoneId.systemDefault())`).
- [ ] **Step 2: `SummaryCard`**: "n dari m pelajaran diperkirakan mencapai target" dan rata-rata kenaikan; disembunyikan bila `withTarget == 0`; angka `fontFeatureSettings = "tnum"`.
- [ ] **Step 3: `CourseCard`** per baris, urutan dari `Dashboard.rows`: nama, garis nilai kecil (`Canvas`), perkiraan `titik (rendah–tinggi)` berlabel "perkiraan" atau nilai nyata, "target N · kurang X" atau "tercapai" (hijau `doneGreen` hanya untuk tercapai), "baru n nilai" bila `NotEnough`. Ketuk memanggil `onCourse(id)`.
- [ ] **Step 4:** Keadaan kosong: tanpa pelajaran, satu kalimat dan tombol "Tambah pelajaran" (`onNewCourse`). Tombol itu juga ada di bawah daftar.
- [ ] **Step 5:** Semua teks ke `strings.xml` (EN) dan `values-in/strings.xml` (ID); teks panjang boleh membungkus, tidak dipotong.
- [ ] **Step 6:** `./gradlew --max-workers=2 :app:assembleDebug :app:lintDebug` lulus.
- [ ] **Step 7: Commit** `feat(ui): show the dashboard summary and course list on Home`.

### Task 6: Pelajaran dan nilai: formulir

**Files:**
- Create: `app/.../ui/CourseEditScreen.kt`, `app/.../ui/ScoreEntryScreen.kt`, `app/.../ui/CourseForm.kt` (logika validasi murni)
- Modify: `app/.../MainActivity.kt` (`Screen.CourseEdit(id: String?)`, `Screen.Course(id: String)`, `Screen.ScoreEntry(courseId: String)`; `toSaved`/`screenFromSaved` seperti `Edit`), strings
- Test: `app/src/test/kotlin/app/belajaryuk/android/ui/CourseFormTest.kt`, `ScreenSaveTest.kt` (tambah)

**Interfaces:**
- Produces (CourseForm.kt): fungsi validasi murni `validateCourse(...)` dan `validateScore(track: Track, input: String, date: LocalDate, today: LocalDate)` yang mengembalikan nilai valid atau satu `FormError` (sealed interface); bentuk pasti diserahkan ke pembangun, dengan tes di bawah sebagai kontraknya.

- [ ] **Step 1: Tulis tes yang gagal** (`CourseFormTest`): `blankOrTooLongNameIsRejected`, `periodEndBeforeStartIsRejected`, `examDateOutsidePeriodIsRejected`, `targetFollowsTheTrackScale` (IGCSE `"7"` → 75.0; `"11"` ditolak; kosong = tanpa target), `scoreInputUsesTheTrackScale` (`"85,5"` Merdeka diterima, `"abc"` ditolak), `futureScoreDateIsRejected`; `ScreenSaveTest`: `courseScreensSurviveRecreation` (`Screen.Course("x")`, `CourseEdit(null)`, `CourseEdit("x")`, `ScoreEntry("x")` bolak-balik lewat `toSaved`/`screenFromSaved`).
- [ ] **Step 2: Jalankan dan pastikan gagal.**
- [ ] **Step 3: Implementasi** `CourseForm.kt` (murni) dan dua layar. **Alur tambah pelajaran (spec 5.4, tambahan pemilik):** layar pilih kurikulum (Merdeka, IGCSE, A Level, "Lainnya") lalu layar pilih pelajaran (kotak centang dari daftar kurikulum itu, isinya sesuai spec 5.4 (Merdeka: Matematika, Fisika, Kimia, Biologi, Geografi, Sejarah, Ekonomi, Sosiologi, Informatika, Bahasa Indonesia, Bahasa Inggris, PPKn, Pendidikan Agama; IGCSE dan A Level: Mathematics, Physics, Chemistry, Biology, Geography, History, Economics, Business, Computer Science, English Language, English Literature; tiap butir punya penanda `punyaLatihan`, benar hanya untuk empat pelajaran inti); ditambah kolom "Pelajaran lain" untuk mengetik sendiri; untuk "Lainnya" hanya kolom ketik). Daftar pelajaran per kurikulum ada di satu berkas data (mis. `app/src/main/assets/subjects.json` atau objek konstan bernama), nama tampil lewat `strings.xml`. Pilihan membuat satu `Course` per pelajaran dengan periode bawaan, lalu membuka formulir pelajaran. Tambahkan `Track.OTHER` di `GradeScale.kt` (skala 0–100 seperti Merdeka, `labels` kosong) dan perbarui semua `when (track)` yang sudah ada (termasuk di `DashboardCards.kt` dari Task 5) dengan tes untuk OTHER. Formulir pelajaran: nama, jalur (empat pilihan), kelas (hanya Merdeka: 10/11/12), tanggal mulai dan akhir periode (bawaan: hari ini dan hari ini + `DEFAULT_PERIOD_MONTHS = 6`, konstanta di `CoreConfig`), tanggal ujian akhir (opsional), target (skala jalur). Label "SAS" untuk Merdeka, "Ujian akhir" untuk Edexcel. Formulir nilai: jenis, nilai (skala jalur; IGCSE dan A Level memakai pilihan dari `GradeScale.labels`), tanggal (bawaan hari ini). Hapus pelajaran dan hapus nilai tersedia dengan konfirmasi; hapus pelajaran ikut menghapus nilai dan hasil latihannya.
- [ ] **Step 4:** `MainActivity.when(screen)` memasang `CourseEdit`, `ScoreEntry`, `Course` (layar detail dibuat di Task 7; sementara arahkan ke Home).
- [ ] **Step 5: Jalankan tes** + `:app:assembleDebug`.
- [ ] **Step 6: Commit** `feat(ui): add and edit courses and school scores`.

### Task 7: Detail satu pelajaran

**Files:**
- Create: `app/.../ui/CourseScreen.kt`, `app/.../ui/ScoreChart.kt`
- Modify: `MainActivity.kt` (pasang `Screen.Course`), strings

**Interfaces:**
- Consumes: `CourseRow`, `Outlook`.
- Produces: `@Composable fun CourseScreen(courseId: String, onBack: () -> Unit, onEditCourse: () -> Unit, onAddScore: () -> Unit)`; `@Composable fun ScoreChart(scores: List<SchoolScore>, outlook: Outlook, target: Double?, periodStart: LocalDate, periodEnd: LocalDate)`.

- [ ] **Step 1: `ScoreChart`**: titik dan garis nilai per tanggal (indigo), garis putus-putus ke titik perkiraan (amber) dengan pita rentang transparan, garis target (amber putus-putus) dengan label. Sumbu X tanggal periode, Y 0–100. Semua warna dari tema, bukan literal. Deskripsi aksesibilitas ringkas ("nilai terakhir N, perkiraan M, target T").
- [ ] **Step 2: `CourseScreen`**: kepala (nama, jalur), `ScoreChart`, kalimat perkiraan + rentang, jarak ke target, batang jam belajar 5 minggu (`weeklyMinutes`), daftar nilai (ketuk untuk hapus), baris "Penguasaan bab" hanya bila `mastery != null`, tombol "Tambah nilai" dan "Ubah pelajaran".
- [ ] **Step 3:** Pasang di `MainActivity`; `HomeScreen.onCourse` membuka `Screen.Course(id)`.
- [ ] **Step 4:** `:app:assembleDebug :app:lintDebug` lulus. Pemeriksaan visual di emulator ada di Task 9.
- [ ] **Step 5: Commit** `feat(ui): course detail with the score chart and weekly study hours`.

### Task 8: Pemilih pelajaran di jadwal dan sesi

**Files:**
- Modify: `app/.../ui/ScheduleScreen.kt`, `app/.../ui/StartNowScreen.kt`, strings
- Test: `sameSubject` sudah diuji di Task 4 (`DashboardTest`).

**Interfaces:**
- Consumes: `Store.courses`, `sameSubject`.

- [ ] **Step 1:** Di bawah kolom "Pelajaran" pada `ScheduleScreen` dan `StartNowScreen`, tampilkan satu baris pilihan (chip) nama pelajaran dari `Store.courses`; mengetuk mengisi kolom dengan nama itu. Kolom tetap teks bebas. `Schedule.subject`, `ActiveSession.subject`, dan `HistoryEntry.subject` tidak berubah, dan tidak ada migrasi: jam belajar dicocokkan lewat nama saat dibaca (`sameSubject`).
- [ ] **Step 2:** Tanpa pelajaran terdaftar, baris pilihan tidak tampil. Chip yang panjang membungkus.
- [ ] **Step 3:** `:app:testDebugUnitTest :app:assembleDebug` lulus.
- [ ] **Step 4: Commit** `feat(ui): suggest course names when naming a schedule or session`.

### Task 9: Verifikasi, uji emulator, catatan

**Files:**
- Modify: `docs/superpowers/uji-hp-asli.md` (bagian baru "Tahap 2: nilai dan dashboard", ID `N-01` dst., sesuai "Cara menambah baris"), `docs/superpowers/rencana-utama.md`
- Create: `docs/superpowers/notes/2026-12-uji-tahap2-bagian1.md`

- [ ] **Step 1: Gerbang penuh**: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && ./gradlew --max-workers=2 --rerun-tasks :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` → BUILD SUCCESSFUL.
- [ ] **Step 2: Periksa lock tak membaca nilai**: `grep -rn "scores\|courses\|forecast\|Dashboard" app/src/main/kotlin/app/belajaryuk/android/lock/` tidak menemukan apa pun.
- [ ] **Step 3: Jalan di emulator** (hanya `BelajarYuk_API_35`, lalu `BelajarYuk_API_26`, satu per satu; perintah dengan `-s emulator-…`): tambah dua pelajaran (satu Merdeka, satu IGCSE), masukkan 2 lalu 3 nilai (perkiraan baru muncul di nilai ke-3), isi nilai SAS (berganti ke hasil nyata), ubah ke bahasa Inggris, bahasa Indonesia, tema gelap dan terang, tutup-buka app; ambil satu tangkapan layar tiap layar. Catat hasilnya di berkas catatan.
- [ ] **Step 4: Tambah baris uji HP asli**: ukuran huruf sistem terbesar (tak terpotong), kontras grafik di layar nyata, TalkBack membaca kartu pelajaran dan grafik.
- [ ] **Step 5:** `rencana-utama.md`: tandai sub-proyek 1 tahap 2 selesai dan tautkan rencana ini.
- [ ] **Step 6: Commit** `docs: record the stage 2 part 1 results and phone checks`.
