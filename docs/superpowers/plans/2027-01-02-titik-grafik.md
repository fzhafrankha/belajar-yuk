# Koordinat titik di grafik catatan: rencana

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Mengetuk garis grafik di catatan menandai satu titik pada garis dan menampilkan koordinatnya.

**Architecture:** Pemilih titik murni di `:core` (`graphPick`), dipanggil dari `tap()` di kanvas. Hasilnya disimpan di keadaan layar bersama id, teks, dan `points` blok, lalu digambar oleh `drawGraph`. Tanpa perubahan data, server, atau `lock/`.

**Tech Stack:** Kotlin, Jetpack Compose Canvas, exp4j (sudah ada), kotlin.test.

**Spec:** `docs/superpowers/specs/2027-01-02-titik-grafik-design.md`

## Global Constraints

- Jangkauan sentuh: `CoreConfig.NOTE_TOUCH_DP / view.zoom` (24 dp dibagi zoom), dalam satuan kanvas (dp).
- Angka label: 3 angka penting, tanpa pemisah ribuan, pemisah desimal sesuai `Locale.getDefault()`; pemisah koordinat `; `; bentuk `(x; y)`; `-0` ditulis `0`.
- Tidak menyentuh `lock/`, server, `Block`, `NoteJson`, atau `Sync`. `LockIsolationTest` dan `NotesIsolationTest` tetap lulus.
- Tidak ada nilai ajaib di logika: konstanta masuk `CoreConfig` atau konstanta bernama di `GraphDraw.kt`.
- Teks buatan agen yang masuk repo publik tidak memuat data pribadi atau path rumah.
- Gerbang uji: `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` exit 0. `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`.
- Emulator hanya `BelajarYuk_API_35`, setiap perintah adb memakai `-s emulator-5554`. Tidak ada push, PR, atau merge.

## Review Focus

- Ketukan pada `1/x` dekat x = 0 (celah): tidak error, dan tidak ada titik di celah.
- Ketukan di tepi blok atau di ujung rentang x: titik tetap di dalam rentang.
- Nilai sangat kecil atau besar (`1e-9`, `1e12`, `-0.0004`): label tidak `-0`, tidak `NaN`, tidak memuat `E` yang membingungkan tanpa sebab.
- Rumus atau rentang diubah (termasuk undo) setelah titik ditandai: tanda hilang.
- Zoom kanvas berbeda: jangkauan mengikuti `24 / zoom`, ketukan di kanvas kosong tidak menandai apa pun.

## Tugas

Tugas 1, 2, dan 3 tidak saling menulis berkas yang sama dan boleh dikerjakan paralel. Tugas 2 memakai antarmuka Tugas 1 yang sudah ada di cabang (`graphPick`, `GraphPoint`); tanda tangannya tidak boleh berubah.

### Task 1: Pemilih titik di `:core`

**Files:**
- Modify: `core/src/main/kotlin/app/belajaryuk/core/Graph.kt`, `core/src/main/kotlin/app/belajaryuk/core/CoreConfig.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/GraphTest.kt`

**Interfaces:**
- Produces: `data class GraphPoint(val curve: Int, val x: Double, val y: Double)` dan `fun graphPick(functions: List<GraphFunction>, view: GraphView, width: Double, height: Double, tapX: Double, tapY: Double, reach: Double): GraphPoint?` (`tapX`, `tapY` pecahan 0..1 dari blok; `width`, `height`, `reach` satu satuan). Sudah ada sebagai draf di cabang; tugas ini memeriksa, memperbaiki, dan melengkapi tesnya.

- [ ] **Step 1: Baca draf `graphPick` dan tes baru di `GraphTest.kt` (blok di bawah `lines()`).** Perbaiki asersi `assertEquals(4.0, pick(root, 140.0, 80.0)!!.y * 0 + 4.0)` menjadi asersi yang benar-benar menguji `sqrt(x)` di x = 4 (y mendekati 2).
- [ ] **Step 2: Tambah tes:** `1/x` diketuk di sekitar x = 0 tidak melempar dan tidak mengembalikan titik dengan `x` di celah; ketukan di tepi kiri dan kanan mengembalikan `x` dalam `view.xMin..view.xMax`; tiga rumus memilih yang terdekat dan mempertahankan nomor kurva; `reach` 0 hanya menghasilkan titik bila ketukan tepat di garis.
- [ ] **Step 3: Jalankan** `./gradlew :core:test --tests "app.belajaryuk.core.GraphTest"`. Harapan: semua lulus.
- [ ] **Step 4: Commit** `feat(graph): pick the point of a line nearest to a tap`, dengan trailer `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.

### Task 2: Gambar dan sambungan ketukan di aplikasi

**Files:**
- Modify: `app/src/main/kotlin/app/belajaryuk/android/ui/GraphDraw.kt`, `app/src/main/kotlin/app/belajaryuk/android/ui/NoteCanvasScreen.kt`
- Test: `app/src/test/kotlin/app/belajaryuk/android/ui/NoteCanvasTest.kt`

**Interfaces:**
- Consumes: `graphPick` dan `GraphPoint` dari Tugas 1.
- Produces, di `GraphDraw.kt`:
  - `GraphShape` mendapat `val functions: List<GraphFunction>` (urutan sama dengan `curves`).
  - `internal class GraphProbe(val block: String, val text: String, val points: List<Float>, val point: GraphPoint)`.
  - `internal fun GraphCache.probe(block: Block, p: Offset, touch: Float): GraphProbe?` (`p` dalam satuan kanvas; null bila blok tanpa ukuran positif atau tidak ada garis dalam `touch`).
  - `internal fun GraphProbe.on(block: Block): GraphPoint?` (titik hanya bila id, teks, dan `points` sama dengan blok).
  - `internal fun formatGraphValue(value: Double, locale: Locale): String` dan `internal fun graphPointLabel(point: GraphPoint, locale: Locale): String`.
  - `drawGraph(block, style, measurer, cache, probe: GraphPoint? = null)`.

- [ ] **Step 1: Tes gagal di `NoteCanvasTest.kt`:** `graphValueKeepsThreeSignificantDigits` (`1.23456` → `1.23` di `Locale.US`, `1,23` di `Locale("id", "ID")`; `0.000123456` → `0.000123`; `123456.0` → `123456`; `-0.0` dan `1e-12` → `0`), `graphPointLabelJoinsWithSemicolon` (`GraphPoint(0, 2.0, 4.0)` → `(2; 4)`), `graphProbeFollowsTheBlockItWasMadeFor` (`GraphCache().probe` pada blok `GRAPH` berisi `x^2` di ketukan dekat `(2, 4)` bukan null; `on` mengembalikan titik untuk blok yang sama dan null setelah `text` atau `points` diubah), `graphProbeIsNullFarFromTheLine`.
- [ ] **Step 2: Jalankan** `./gradlew :app:testDebugUnitTest --tests "app.belajaryuk.android.ui.NoteCanvasTest"`. Harapan: gagal, fungsi belum ada.
- [ ] **Step 3: Implementasi di `GraphDraw.kt`:** fungsi di atas; `GraphCache.build` mengisi `functions`. `formatGraphValue` memakai `NumberFormat` tanpa pemisah ribuan dengan jumlah desimal `2 - floor(log10(|v|))` dibatasi 0..6.
- [ ] **Step 4: Gambar di `drawGraph`** (di dalam `clipRect`, setelah kurva): bulatan berwarna kurva dan label `graphPointLabel` di chip `style.placeholder` dengan teks `style.ink`, di atas-kanan titik; pindah ke bawah atau kiri bila keluar dari blok. Ukuran dan jarak sebagai konstanta bernama.
- [ ] **Step 5: Sambungkan di `NoteCanvasScreen.kt`:** keadaan `var probe by remember { mutableStateOf<GraphProbe?>(null) }`; di `tap(p)` atur `probe = hit?.takeIf { it.kind == BlockKind.GRAPH }?.let { graphs.probe(it, p, CoreConfig.NOTE_TOUCH_DP / view.zoom) }`; `drawBlock` memanggil `drawGraph(shown, style, measurer, graphs, probe?.on(shown))`. `graphs` dipindah ke atas `tap` bila perlu.
- [ ] **Step 6: Jalankan gerbang uji** dari Global Constraints. Harapan: exit 0.
- [ ] **Step 7: Emulator `BelajarYuk_API_35`:** tambah grafik `x^2`, ketuk garis di dekat x = 2 (label `(2; 4)` kira-kira), ketuk di luar garis (tanda hilang), ubah rumus (tanda hilang), dua rumus (warna bulatan mengikuti garis), tema gelap, dan di dalam sesi terkunci bila bisa dicapai. Simpan tangkapan layar di direktori scratchpad dan laporkan.
- [ ] **Step 8: Commit** `feat(graph): tap a line to read the coordinates of the point`, dengan trailer.

### Task 3: Dokumen

**Files:**
- Modify: `docs/superpowers/rencana-utama.md`, `docs/superpowers/uji-hp-asli.md`, `docs/gambaran-produk-dan-arsitektur.md`

- [ ] **Step 1: `rencana-utama.md`:** tautkan spek dan rencana ini di bagian grafik, cabang `titik-grafik`.
- [ ] **Step 2: `uji-hp-asli.md`:** satu baris baru `G-02` status `belum`: ketuk garis grafik di HP asli (Redmi Note 11, HyperOS), label terbaca dan titik mengikuti jari.
- [ ] **Step 3: `docs/gambaran-produk-dan-arsitektur.md`:** satu kalimat di bagian 2.7 tentang ketukan titik, dan satu bingkai Figma baru di kelompok "Grafik fungsi" (grafik dengan titik dan label), perbarui hitungan bingkai di kepala dokumen.
- [ ] **Step 4: Periksa** tidak ada path rumah atau data pribadi dengan `grep -rn "/Users/" docs/superpowers/plans/2027-01-02-titik-grafik.md docs/superpowers/specs/2027-01-02-titik-grafik-design.md`. Harapan: kosong.
- [ ] **Step 5: Commit** `docs: note the tap-a-point graph feature`, dengan trailer.
