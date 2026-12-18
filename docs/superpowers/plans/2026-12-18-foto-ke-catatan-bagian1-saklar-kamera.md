# Foto ke catatan, bagian 1: saklar fitur, izin kamera, layar tangkap foto: Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Suara dan Latihan soal (termasuk Pearson) hilang dari Beranda, layar kunci, dan detail pelajaran lewat satu saklar fitur; app punya izin kamera opsional dan layar tangkap foto (CameraX) di luar sesi yang menyimpan foto kecil di penyimpanan app.

**Architecture:** `FeatureFlags` di `core` dibaca oleh fungsi murni yang memutuskan item menu dan pintasan, sehingga bisa diuji tanpa Android. Kode Suara dan Latihan tidak dihapus. Layar tangkap foto mengikuti mesin langkah murni (`captureStep`) yang menentukan apa yang tampil menurut izin dan keberadaan kamera. Tidak ada unggahan di bagian ini.

**Tech Stack:** Kotlin, Jetpack Compose (Material3), CameraX (`camera-camera2`, `camera-lifecycle`, `camera-compose`, Apache 2.0, kompatibel dengan GPL-3.0), `android.media.ExifInterface`, uji unit `kotlin-test` di `:core` dan `:app`.

**Spec:** `docs/superpowers/specs/2026-12-18-foto-ke-catatan-design.md` (bagian "Menonaktifkan Suara dan Latihan soal", "Di sesi terkunci", "Pembagian proyek" nomor 1).

## Global Constraints

- Android 8.0 (API 26) ke atas, Kotlin, Jetpack Compose. Kode bergaris GPL-3.0-only dan publik; tidak ada rahasia di repo.
- Nilai yang bisa diubah tinggal di satu tempat (`CoreConfig` / `FeatureFlags`), bukan angka di dalam logika.
- "Satu saklar fitur di config (`FeatureFlags`) mematikan panel Suara dan Latihan serta Pearson di layar kunci dan Beranda, juga pemuatan paket soal. Kode tetap disimpan; tidak dihapus."
- Izin kamera diminta di luar sesi, bukan di tengah sesi terkunci. Layar kamera di bagian ini hanya bisa dibuka dari Beranda; pintu dari layar kunci dibuat di bagian 4.
- Kamera adalah perangkat keras opsional (`uses-feature ... android:required="false"`).
- Aturan isolasi layar kunci tetap berlaku; `LockIsolationTest` harus tetap lulus tanpa dilonggarkan.
- Semua teks dua bahasa (`values/` dan `values-in/`); tanpa emoji; gaya soft yang ada (`HairlineRow`, `ScreenWithBottomBar`, `PrimaryLabel`, `SoftTextField`); satu tombol terisi per layar; sasaran sentuh minimal 48 dp.
- Perintah uji: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17; ./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug -q` harus keluar 0, lint 0 error.

## Review Focus

1. Izin kamera ditolak sekali, lalu ditolak permanen ("jangan tanya lagi"): layar menjelaskan dan menawarkan buka pengaturan, tidak crash dan tidak menampilkan layar kamera hitam. Diuji di Task 5 (`captureStep`).
2. HP tanpa kamera (atau emulator tanpa kamera): pintu Beranda tidak membuat crash; layar menampilkan pesan. Diuji di Task 5.
3. Foto raksasa atau ukuran nol dari kamera: `fitWithin` tidak membagi dengan nol dan tidak memperbesar. Diuji di Task 1.
4. Dua foto di milidetik yang sama, atau app mati sesudah foto diambil: nama berkas tidak bertabrakan dan berkas yang sudah tersimpan tidak hilang. Diuji di Task 5 (`PendingPhotos`).
5. Sesi lama yang tersimpan (`practicing` bernilai di `rememberSaveable`) saat saklar Latihan mati: layar Latihan tidak boleh terbuka. Diuji di Task 3 (`LockFlagsTest`).

---

### Task 1: `FeatureFlags`, aturan foto, konstanta (core)

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/FeatureFlags.kt`
- Create: `core/src/main/kotlin/app/belajaryuk/core/PhotoRules.kt`
- Modify: `core/src/main/kotlin/app/belajaryuk/core/CoreConfig.kt` (tambah dua konstanta di bawah komentar "Proposals, not yet confirmed by the spec.")
- Test: `core/src/test/kotlin/app/belajaryuk/core/FeatureFlagsTest.kt`, `core/src/test/kotlin/app/belajaryuk/core/PhotoRulesTest.kt`

**Interfaces:**
- Produces:
  - `data class FeatureFlags(val sound: Boolean, val practiceQuestions: Boolean, val pictureNote: Boolean)` dengan `companion object { val CURRENT: FeatureFlags }` bernilai `FeatureFlags(sound = false, practiceQuestions = false, pictureNote = true)`
  - `data class PhotoSize(val width: Int, val height: Int)`
  - `fun fitWithin(width: Int, height: Int, maxEdge: Int): PhotoSize`
  - `fun pendingPhotoName(takenAtMillis: Long, taken: Set<String>): String`
  - `CoreConfig.PHOTO_MAX_EDGE_PX = 2048` dan `CoreConfig.PHOTO_JPEG_QUALITY = 85` (usulan, belum dikonfirmasi pemilik; komentari sebagai usulan karena "batas ukuran foto" belum diputuskan)

- [ ] **Step 1: Tulis uji yang gagal**
  - `FeatureFlagsTest.currentTurnsSoundAndPracticeOff`: `FeatureFlags.CURRENT.sound == false`, `.practiceQuestions == false`, `.pictureNote == true`.
  - `PhotoRulesTest`:
    - `fitWithinKeepsSmallPhotosAsIs`: `fitWithin(800, 600, 2048) == PhotoSize(800, 600)`.
    - `fitWithinScalesLongEdgeAndKeepsRatio`: `fitWithin(4000, 3000, 2048) == PhotoSize(2048, 1536)`; `fitWithin(3000, 4000, 2048) == PhotoSize(1536, 2048)`.
    - `fitWithinNeverReturnsZeroForTinyRatio`: `fitWithin(10000, 1, 2048) == PhotoSize(2048, 1)`.
    - `fitWithinZeroOrNegativeSizeGivesZero`: `fitWithin(0, 100, 2048) == PhotoSize(0, 0)`, `fitWithin(-5, -5, 2048) == PhotoSize(0, 0)`.
    - `pendingPhotoNameIsMillisJpg`: `pendingPhotoName(1700000000000L, emptySet()) == "1700000000000.jpg"`.
    - `pendingPhotoNameAvoidsCollision`: dengan `taken = setOf("1700000000000.jpg", "1700000000000-1.jpg")` hasilnya `"1700000000000-2.jpg"`.
- [ ] **Step 2: Jalankan dan lihat gagal**
  Run: `./gradlew :core:test -q`
  Expected: gagal kompilasi (simbol belum ada).
- [ ] **Step 3: Implementasi** `FeatureFlags`, `PhotoSize`, `fitWithin`, `pendingPhotoName` sesuai tanda tangan di atas. `fitWithin`: bila sisi terpanjang ≤ `maxEdge` kembalikan ukuran asli; selain itu skala kedua sisi dengan rasio `maxEdge / sisiTerpanjang`, dibulatkan, minimal 1; sisi ≤ 0 mengembalikan `PhotoSize(0, 0)`.
- [ ] **Step 4: Jalankan dan lihat lulus**
  Run: `./gradlew :core:test -q`
  Expected: exit 0.
- [ ] **Step 5: Commit**
  `git add core && git commit -m "feat(core): feature flags and photo rules"`

### Task 2: Menu Beranda dan pintasan layar kunci lewat saklar

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/ui/FeatureMenus.kt`
- Modify: `app/src/main/kotlin/app/belajaryuk/android/ui/HomeScreen.kt` (parameter dan `OverflowMenu`, sekitar baris 63-65, 103, 174-195)
- Modify: `app/src/main/kotlin/app/belajaryuk/android/MainActivity.kt` (`Screen`, `screenFromSaved`, pemanggilan `HomeScreen` sekitar baris 56-90 dan 234-247)
- Test: `app/src/test/kotlin/app/belajaryuk/android/ui/FeatureMenusTest.kt`

**Interfaces:**
- Consumes: `FeatureFlags` (Task 1).
- Produces:
  - `enum class HomeMenuItem { Quiz, Sound, PictureNote, Settings }`
  - `fun homeMenuItems(flags: FeatureFlags): List<HomeMenuItem>`: urutan tetap Quiz, Sound, PictureNote, Settings; Sound hanya bila `flags.sound`, PictureNote hanya bila `flags.pictureNote`.
  - `enum class LockShortcut { Sound, Practice }`
  - `fun lockShortcuts(flags: FeatureFlags, hasPracticeCourses: Boolean): List<LockShortcut>`: Sound bila `flags.sound`; Practice bila `flags.practiceQuestions && hasPracticeCourses`.
  - `Screen.CapturePhoto` (`data object`) di `MainActivity.kt`, termasuk dalam daftar `screenFromSaved`; `HomeScreen` mendapat parameter `onPictureNote: () -> Unit` dan tetap menerima `onSound`.

- [ ] **Step 1: Tulis uji yang gagal** (`FeatureMenusTest`):
  - `homeMenuWithCurrentFlagsHasNoSound`: `homeMenuItems(FeatureFlags.CURRENT) == listOf(Quiz, PictureNote, Settings)`.
  - `homeMenuWithAllOnKeepsOrder`: `homeMenuItems(FeatureFlags(true, true, true)) == listOf(Quiz, Sound, PictureNote, Settings)`.
  - `homeMenuWithPictureNoteOffHidesIt`: `FeatureFlags(false, false, false)` memberi `listOf(Quiz, Settings)`.
  - `lockShortcutsWithCurrentFlagsAreEmpty`: `lockShortcuts(FeatureFlags.CURRENT, hasPracticeCourses = true).isEmpty()`.
  - `lockShortcutsPracticeNeedsCourses`: `lockShortcuts(FeatureFlags(true, true, false), false) == listOf(Sound)` dan dengan `true` menjadi `listOf(Sound, Practice)`.
  - `screenSaverRestoresCapturePhoto`: `screenFromSaved(Screen.CapturePhoto.toSaved()) == Screen.CapturePhoto`.
- [ ] **Step 2: Jalankan dan lihat gagal**
  Run: `./gradlew :app:testDebugUnitTest --tests '*FeatureMenusTest' -q`
  Expected: gagal kompilasi.
- [ ] **Step 3: Implementasi** `FeatureMenus.kt` sesuai tanda tangan. Ubah `OverflowMenu` agar daftarnya dibangun dari `homeMenuItems(FeatureFlags.CURRENT)` (pemetaan `HomeMenuItem` ke string `R.string.quiz_title`, `R.string.sound_files_title`, `R.string.picture_note_menu`, `R.string.home_settings`). Tambah `Screen.CapturePhoto` dan rutenya ke `PhotoCaptureScreen` (dibuat di Task 6; sampai itu selesai, rute memakai layar kosong sementara dan tidak di-commit sebagai selesai).
- [ ] **Step 4: Jalankan dan lihat lulus**
  Run: `./gradlew :app:testDebugUnitTest --tests '*FeatureMenusTest' -q`
  Expected: exit 0.
- [ ] **Step 5: Commit**
  `git add app && git commit -m "feat(ui): home menu and lock shortcuts follow feature flags"`

### Task 3: Layar kunci dan detail pelajaran mengikuti saklar

**Files:**
- Modify: `app/src/main/kotlin/app/belajaryuk/android/lock/LockActivity.kt` (blok `sounding`/`practicing`, sekitar baris 213-217, 272-290, 345-352)
- Modify: `app/src/main/kotlin/app/belajaryuk/android/ui/CourseScreen.kt` (bagian "Chapter mastery" dan `PearsonScoreRow`, sekitar baris 170-181)
- Test: `app/src/test/kotlin/app/belajaryuk/android/lock/LockFlagsTest.kt`

**Interfaces:**
- Consumes: `lockShortcuts`, `LockShortcut`, `FeatureFlags.CURRENT` (Task 1-2).
- Produces: tidak ada tanda tangan baru.

- [ ] **Step 1: Tulis uji yang gagal** (`LockFlagsTest`, membaca `src/main/kotlin/app/belajaryuk/android/lock/LockActivity.kt` seperti pola `LockIsolationTest`):
  - `soundPanelIsOnlyComposedBehindTheSoundFlag`: setiap kemunculan `SoundPanel(` di berkas berada tepat setelah `if (FeatureFlags.CURRENT.sound && `.
  - `practiceScreenIsOnlyComposedBehindThePracticeFlag`: sama untuk `PracticeScreen(` dengan `if (FeatureFlags.CURRENT.practiceQuestions && `. Uji ini menjaga Review Focus 5 (keadaan `practicing` yang tersimpan tidak membuka layar saat saklar mati).
  - `shortcutsComeFromLockShortcuts`: berkas memuat `lockShortcuts(` dan tidak lagi memuat baris `if (practiceList.isNotEmpty())` yang lama.
- [ ] **Step 2: Jalankan dan lihat gagal**
  Run: `./gradlew :app:testDebugUnitTest --tests '*LockFlagsTest' -q`
  Expected: FAIL.
- [ ] **Step 3: Implementasi.** Di `LockActivity`: bungkus pemanggilan `SoundPanel` dan `PracticeScreen` dengan kondisi flag di atas; bangun baris Sound dan Latihan dari `lockShortcuts(FeatureFlags.CURRENT, practiceList.isNotEmpty())`; hitung `practiceList` hanya bila `FeatureFlags.CURRENT.practiceQuestions` (tidak memuat mata pelajaran dan katalog saat mati). Di `CourseScreen`: tampilkan judul "Chapter mastery", `MasteryText`, dan `PearsonScoreRow` hanya bila `FeatureFlags.CURRENT.practiceQuestions`.
- [ ] **Step 4: Jalankan dan lihat lulus**
  Run: `./gradlew :app:testDebugUnitTest -q`
  Expected: exit 0 (termasuk `LockIsolationTest`, `PracticeFlowTest`, `PearsonFlowTest`).
- [ ] **Step 5: Commit**
  `git add app && git commit -m "feat(lock): sound and practice entries follow feature flags"`

### Task 4: Izin kamera, dependensi CameraX, teks

**Files:**
- Modify: `app/src/main/AndroidManifest.xml` (tambah `CAMERA` dan `uses-feature android.hardware.camera required=false`)
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts` (CameraX)
- Create: `app/src/main/res/values/strings_picture_note.xml`, `app/src/main/res/values-in/strings_picture_note.xml`
- Test: `app/src/test/kotlin/app/belajaryuk/android/ManifestTest.kt` (tambah satu uji)

**Interfaces:**
- Produces string resource: `picture_note_menu`, `capture_title`, `capture_shoot`, `capture_retake`, `capture_use`, `capture_ask_permission`, `capture_explain_permission`, `capture_open_settings`, `capture_no_camera` (teks Inggris dan Indonesia sama jumlahnya).

- [ ] **Step 1: Tulis uji yang gagal.** Di `ManifestTest`: `cameraIsAnOptionalFeature`: manifest memuat `android.permission.CAMERA` dan `android.hardware.camera"` bersama `android:required="false"`; uji lama `soundAddsOnlyTheWakeLock` tidak diubah.
- [ ] **Step 2: Jalankan dan lihat gagal**
  Run: `./gradlew :app:testDebugUnitTest --tests '*ManifestTest' -q`
  Expected: FAIL.
- [ ] **Step 3: Implementasi.** Tambah izin dan `uses-feature`. Tambah `camera-camera2`, `camera-lifecycle`, `camera-compose` ke katalog versi dengan versi stabil terbaru di Google Maven saat dikerjakan (satu entri `camerax = "..."` dipakai ketiganya) dan ke `dependencies` modul app; pastikan resolusi dengan `./gradlew :app:dependencies --configuration debugRuntimeClasspath -q | grep camera`. Tulis string Inggris dan Indonesia yang singkat, huruf kecil kalimat, tanpa titik di label dan tombol.
- [ ] **Step 4: Jalankan dan lihat lulus**
  Run: `./gradlew :app:testDebugUnitTest :app:assembleDebug -q`
  Expected: exit 0.
- [ ] **Step 5: Commit**
  `git add app gradle && git commit -m "feat(app): optional camera permission, CameraX, strings"`

### Task 5: Mesin langkah tangkap foto dan penyimpanan foto tertahan

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/ui/CaptureStep.kt`
- Create: `app/src/main/kotlin/app/belajaryuk/android/data/PendingPhotos.kt`
- Test: `app/src/test/kotlin/app/belajaryuk/android/ui/CaptureStepTest.kt`, `app/src/test/kotlin/app/belajaryuk/android/data/PendingPhotosTest.kt`

**Interfaces:**
- Consumes: `pendingPhotoName` (Task 1).
- Produces:
  - `enum class CaptureStep { NoCamera, AskPermission, Explain, OpenSettings, Live, Review }`
  - `fun captureStep(hasCamera: Boolean, granted: Boolean, requestedBefore: Boolean, shouldShowRationale: Boolean, hasPhoto: Boolean): CaptureStep`, urutan keputusan: tanpa kamera → `NoCamera`; ada foto → `Review`; izin ada → `Live`; belum pernah diminta → `AskPermission`; bisa ditanya lagi (`shouldShowRationale`) → `Explain`; selain itu → `OpenSettings`.
  - `class PendingPhotos(private val dir: File)` dengan `fun newFile(nowMillis: Long): File` (membuat folder bila belum ada, nama dari `pendingPhotoName` terhadap isi folder), `fun list(): List<File>` (urut nama), `fun delete(file: File): Boolean`.

- [ ] **Step 1: Tulis uji yang gagal.**
  - `CaptureStepTest`: satu uji per cabang keputusan di atas, termasuk `noCameraWinsOverEverything` (`hasCamera=false`, `granted=true`, `hasPhoto=true` memberi `NoCamera`) dan `deniedForeverAfterRequestOpensSettings` (`requestedBefore=true`, `granted=false`, `shouldShowRationale=false` memberi `OpenSettings`).
  - `PendingPhotosTest` (folder sementara dari `kotlin.io.path.createTempDirectory`): `newFileCreatesFolderAndUsesMillisName`; `twoShotsInTheSameMillisecondGetDifferentNames` (buat berkas pertama dengan `createNewFile()` lalu `newFile` lagi pada milidetik yang sama; namanya berbeda); `listIsSortedAndSurvivesANewInstance` (instance baru pada folder yang sama melihat berkas lama); `deleteRemovesTheFile`.
- [ ] **Step 2: Jalankan dan lihat gagal**
  Run: `./gradlew :app:testDebugUnitTest --tests '*CaptureStepTest' --tests '*PendingPhotosTest' -q`
  Expected: gagal kompilasi.
- [ ] **Step 3: Implementasi** sesuai tanda tangan di atas.
- [ ] **Step 4: Jalankan dan lihat lulus**
  Run: sama dengan Step 2.
  Expected: exit 0.
- [ ] **Step 5: Commit**
  `git add app && git commit -m "feat(app): capture step machine and pending photo store"`

### Task 6: Layar tangkap foto (CameraX) dan pintu dari Beranda

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/ui/PhotoCaptureScreen.kt`
- Create: `app/src/main/kotlin/app/belajaryuk/android/data/PhotoDownscaler.kt`
- Modify: `app/src/main/kotlin/app/belajaryuk/android/MainActivity.kt` (rute `Screen.CapturePhoto` mengganti layar kosong sementara dari Task 2)

**Interfaces:**
- Consumes: `captureStep`, `CaptureStep`, `PendingPhotos` (Task 5), `fitWithin`, `CoreConfig.PHOTO_MAX_EDGE_PX`, `CoreConfig.PHOTO_JPEG_QUALITY` (Task 1), string dari Task 4.
- Produces:
  - `@Composable fun PhotoCaptureScreen(onSaved: () -> Unit, onBack: () -> Unit)`
  - `fun downscaleJpeg(source: File, target: File)` di `PhotoDownscaler.kt`: membaca orientasi EXIF dengan `android.media.ExifInterface`, memutar piksel sesuai orientasi, memperkecil ke `fitWithin(...)` dengan `BitmapFactory` (pakai `inSampleSize` agar tidak memuat foto penuh ke memori), menulis JPEG dengan `CoreConfig.PHOTO_JPEG_QUALITY`, lalu menghapus `source`. Tidak bisa diuji unit tanpa Robolectric; diverifikasi di emulator (Step 3).

- [ ] **Step 1: Implementasi `PhotoCaptureScreen`.** Layar memakai `ScreenWithBottomBar`. Isi mengikuti `captureStep(...)`:
  - `NoCamera`: teks `capture_no_camera` dan tombol teks kembali.
  - `AskPermission`: tombol terisi `capture_ask_permission` yang meluncurkan `ActivityResultContracts.RequestPermission` untuk `Manifest.permission.CAMERA`; ingat `requestedBefore` dengan `rememberSaveable`.
  - `Explain`: `capture_explain_permission` dan tombol terisi untuk meminta lagi.
  - `OpenSettings`: `capture_explain_permission` dan tombol terisi `capture_open_settings` yang membuka `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` paket app (ini di luar sesi, jadi `Intent` boleh).
  - `Live`: tampilan kamera `CameraXViewfinder` dari `camera-compose` dengan `ImageCapture` (mode `CAPTURE_MODE_MINIMIZE_LATENCY`), tombol terisi `capture_shoot` di bilah bawah. Foto ditulis ke berkas sementara di `cacheDir`, lalu `downscaleJpeg(temp, pending.newFile(now))`.
  - `Review`: pratinjau foto yang sudah diperkecil, tombol terisi `capture_use` (memanggil `onSaved`), tombol teks `capture_retake` (menghapus berkas dari `PendingPhotos` dan kembali ke `Live`).
  - `hasCamera` dari `PackageManager.hasSystemFeature(FEATURE_CAMERA_ANY)`; `shouldShowRationale` dari `Activity.shouldShowRequestPermissionRationale`. Foto yang sudah tersimpan sebelum `Review` tidak hilang bila layar diputar atau proses mati (berkas ada di `PendingPhotos`; state `photoPath` disimpan dengan `rememberSaveable`).
  - Hubungkan di `MainActivity`: `Screen.CapturePhoto -> PhotoCaptureScreen(onSaved = { screen = Screen.Home }, onBack = { screen = Screen.Home })`.
- [ ] **Step 2: Bangun dan jalankan seluruh uji**
  Run: `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug -q`
  Expected: exit 0, lint 0 error.
- [ ] **Step 3: Cek di emulator `BelajarYuk_API_35`** (hanya emulator itu; kamera virtual di Extended controls, scene bawaan): pasang APK, izinkan kamera, Beranda → menu ⋮ → "Foto ke catatan"; ambil foto, cek pratinjau, "Ulangi", lalu "Pakai foto"; cek `adb -s emulator-5554 shell run-as app.belajaryuk.android ls files/pending_photos` berisi satu berkas `.jpg` yang sisi terpanjangnya tidak lebih dari 2048 px. Tolak izin dua kali dan cek layar penjelasan lalu "Buka pengaturan". Putar layar saat `Review`. Ambil tangkapan layar tiap langkah.
- [ ] **Step 4: Commit**
  `git add app && git commit -m "feat(app): photo capture screen with CameraX, reachable from Home"`

### Task 7: Dokumen dan gerbang akhir

**Files:**
- Modify: `docs/superpowers/rencana-utama.md` (tambah bagian pendek "Foto ke catatan" yang menaut spek dan rencana ini, dan menyatakan Suara dan Latihan dimatikan lewat `FeatureFlags`)
- Modify: `docs/superpowers/uji-hp-asli.md` (bagian baru "Foto ke catatan" dengan awalan ID `F-`)

**Interfaces:** tidak ada.

- [ ] **Step 1: Tambah baris `uji-hp-asli.md`** (status `belum`, sumber menaut rencana ini): `F-01` izin kamera dan penolakan permanen di HyperOS (alur Explain dan buka pengaturan); `F-02` kamera belakang di Redmi Note 11: pratinjau tidak terbalik, foto jadi tegak setelah `downscaleJpeg` (EXIF), ukuran berkas wajar; `F-03` foto tidak hilang bila app dimatikan sesudah "Pakai foto"; `F-04` Beranda tanpa Suara, layar kunci tanpa baris Suara dan Latihan, detail pelajaran tanpa "Chapter mastery" dan Pearson.
- [ ] **Step 2: Jalankan gerbang penuh**
  Run: `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug -q`
  Expected: exit 0; `app/build/reports/lint-results-debug.txt` menutup dengan "0 errors".
- [ ] **Step 3: Commit**
  `git add docs && git commit -m "docs: record picture-to-note part 1 and real-phone checks"`
