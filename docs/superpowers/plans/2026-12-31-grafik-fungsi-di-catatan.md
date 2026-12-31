# Grafik fungsi di catatan: rencana implementasi

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Blok catatan `GRAPH` yang menggambar sampai tiga fungsi `y = f(x)`, dan pembacaan foto papan oleh AI yang bisa membuat blok itu sendiri.

**Architecture:** Penghitung rumus (exp4j) dan logika rentang, sampel, dan skala ada di `:core` (Kotlin murni, tes JVM). Compose Canvas menggambar; rumus di `Block.text`, rentang di `Block.points`. Server menerima jenis `graph` dan prompt AI menambah field opsional `graph` per item.

**Tech Stack:** Kotlin, Compose, exp4j 0.4.8 (Apache-2.0), Node 24 TypeScript (repo backend `/Users/isal/Documents/Belajar-Yuk-Backend`).

**Spec:** `docs/superpowers/specs/2026-12-31-grafik-fungsi-di-catatan-design.md`

## Global Constraints

- Lisensi repo GPL-3.0-only; dependensi baru hanya exp4j `net.objecthunter:exp4j:0.4.8`, dengan `licenses/exp4j-LICENSE.txt` dan penyebutan di `README.md`.
- Semua angka baru di `CoreConfig`: `NOTE_GRAPH_MAX_LINES = 3`, `NOTE_GRAPH_MAX_CHARS = 200` (seluruh `text`), `NOTE_GRAPH_SAMPLES = 400`, `NOTE_GRAPH_WIDTH = 280f`, `NOTE_GRAPH_HEIGHT = 220f`, `NOTE_GRAPH_X_MIN = -10.0`, `NOTE_GRAPH_X_MAX = 10.0`, `NOTE_GRAPH_TICKS = 6` (jumlah garis skala yang dituju per sumbu).
- Format `Block.points` untuk `GRAPH`: kosong, atau `[xMin, xMax, yMin, yMax]`. `yMin == yMax` berarti y otomatis; `xMin >= xMax` berarti rentang tidak sah dan x kembali ke bawaan.
- `lock/` tidak disentuh; `LockIsolationTest` dan `NotesIsolationTest` lulus tanpa pengecualian baru.
- Teks antarmuka dua bahasa (Indonesia dan Inggris), label tanpa titik di akhir.
- Warna: hanya yang ada di `BlockStyle` (aksen `primary` untuk fungsi pertama, `outline` untuk sumbu, `ink` dengan alfa untuk dua fungsi lain). Tidak ada warna baru.
- Emulator hanya `BelajarYuk_API_35` dan `BelajarYuk_API_26`; tiap perintah adb memakai `-s emulator-5554`. Tidak ada HP asli.
- Push, PR, merge, dan deploy server adalah tindakan keluar: tunggu izin pengguna.
- Komit diakhiri `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.
- Tidak ada data pribadi di berkas repo publik.

## Review Focus

1. `0,5x` (koma desimal Indonesia) dan `2x`, `2(x+1)`, `3sin(x)` (perkalian tersirat): harus dikenali. Tes di Task 1.
2. `1/x`, `sqrt(x)` di x negatif, `tan(x)`, `exp(100*x)`: nilai tak hingga atau `NaN` memutus garis; rentang y otomatis tidak meledak. Tes di Task 1.
3. `y=3` (konstanta) dan rentang x terbalik atau sama dari kolom pengguna: rentang y melebar, rentang x kembali ke bawaan. Tes di Task 1 dan 3.
4. Rumus aneh dari AI atau pengguna (`x^2; drop`, `System.exit(0)`, teks kosong, hanya `y=`): ditolak, tidak crash. Tes di Task 1 dan 4.
5. Catatan berisi blok berjenis tidak dikenal: catatan tetap terbuka. Tes di Task 2.

---

### Task 1: Penghitung grafik di `:core`

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/Graph.kt`, `core/src/test/kotlin/app/belajaryuk/core/GraphTest.kt`, `licenses/exp4j-LICENSE.txt`
- Modify: `gradle/libs.versions.toml` (versi dan library `exp4j`), `core/build.gradle.kts` (`implementation(libs.exp4j)`), `app/build.gradle.kts` bila `isMinifyEnabled` aktif (aturan keep exp4j), `core/.../CoreConfig.kt` (konstanta di Global Constraints), `README.md` (satu kalimat lisensi, seperti JLaTeXMath)

**Interfaces:**
- Produces, di `Graph.kt`:
  - `class GraphFunction { fun at(x: Double): Double }`
  - `fun graphFunction(line: String): GraphFunction?` (null bila tidak dikenal)
  - `fun graphLines(text: String): List<String>` (baris tak kosong, paling banyak `NOTE_GRAPH_MAX_LINES`)
  - `data class GraphView(val xMin: Double, val xMax: Double, val yMin: Double, val yMax: Double)`
  - `fun graphView(points: List<Float>, functions: List<GraphFunction>): GraphView`
  - `fun sampleGraph(f: GraphFunction, xMin: Double, xMax: Double, samples: Int): List<Double>` (`NaN` untuk nilai tak hingga atau `NaN`)
  - `fun graphTicks(min: Double, max: Double): List<Double>` (langkah 1, 2, atau 5 kali pangkat sepuluh; sekitar `NOTE_GRAPH_TICKS` nilai di dalam rentang)

- [ ] **Step 1: Tulis tes yang gagal** di `GraphTest`, nama dan pernyataan:
  - `normalizes typed formulas`: `graphFunction("y = 0,5x+1")!!.at(2.0) == 2.0`; `"2(x+1)"` di 3 menghasilkan 8; `"3sin(x)"` di 0 menghasilkan 0; `"ln(x)"` di `e` menghasilkan 1 (toleransi 1e-9); `"π*x"` di 1 menghasilkan `Math.PI`.
  - `rejects what is not a formula`: `graphFunction("")`, `graphFunction("y=")`, `graphFunction("x^2; drop")`, `graphFunction("System.exit(0)")`, `graphFunction("foo(x)")` semuanya null.
  - `gaps are NaN`: `sampleGraph(graphFunction("1/x")!!, -1.0, 1.0, 5)` memuat `NaN` di titik tengah (x = 0) dan angka terbatas di titik lain; `sqrt(x)` di x = -1 menghasilkan `NaN`.
  - `view`: `graphView(emptyList(), [x^2-4])` punya `xMin == -10.0`, `xMax == 10.0`, `yMin <= -4.0`, `yMax >= 80.0`; `graphView(emptyList(), [1/x]).yMax <= 10.0`; `graphView(emptyList(), [3])` punya `yMax - yMin >= 2.0`; `graphView(listOf(5f, 5f, 0f, 1f), ...)` (x sama) kembali ke x -10..10; `graphView(listOf(-2f, 2f, -1f, 1f), ...)` dipakai apa adanya; `graphView(listOf(-2f, 2f, 0f, 0f), ...)` memakai x -2..2 dan y otomatis.
  - `ticks`: `graphTicks(-10.0, 10.0)` berisi 0 dan seluruh nilainya kelipatan 2 atau 5; `graphTicks(0.0, 1.0)` berisi 0.2 dan 0.4 (toleransi 1e-9).
  - `lines`: `graphLines("a\n\n b \nc\nd")` berisi tiga baris tak kosong pertama.
- [ ] **Step 2: Jalankan tes, harus gagal.** `./gradlew :core:test --tests '*GraphTest*'`. Diharapkan: gagal kompilasi (`Graph.kt` belum ada).
- [ ] **Step 3: Tambahkan exp4j dan implementasi `Graph.kt`.** `graphFunction` menyiapkan teks lalu memakai `ExpressionBuilder(...).variable("x").build()`; penyiapan: huruf kecil, buang spasi dan awalan `y=`, koma jadi titik, `ln` (alami) jadi `log` exp4j dan `log` (basis 10) jadi `log10` pada token, `π` jadi `pi`, sisipkan `*` untuk perkalian tersirat (angka, `)`, atau `x` diikuti `(`, huruf, atau angka diikuti huruf), tolak karakter di luar huruf, angka, `. + - * / ^ ( )` dan nama fungsi yang tidak ada di daftar yang dikenal exp4j; semua pengecualian exp4j menjadi null; satu rumus lebih panjang dari `NOTE_GRAPH_MAX_CHARS` ditolak. `graphView` mengambil y dari persentil 5 sampai 95 sampel terbatas semua fungsi, memberi bantalan 10 persen, dan melebarkan ±1 bila rentangnya nol.
- [ ] **Step 4: Jalankan tes, harus lulus.** Perintah yang sama; diharapkan semua `GraphTest` lulus.
- [ ] **Step 5: Komit.** `git add core gradle licenses README.md app/build.gradle.kts && git commit -m "feat(notes): function graph math in core"` (dengan trailer).

### Task 2: `BlockKind.GRAPH` dan pembacaan catatan yang tahan

**Files:**
- Modify: `core/.../Notes.kt` (`enum class BlockKind { TEXT, STICKY, IMAGE, STROKE, TOPIC, GRAPH }` dan KDoc: `text` rumus per baris, `points` `[xMin, xMax, yMin, yMax]`), `app/.../data/NoteJson.kt`
- Test: `core/.../NotesTest.kt`, `app/src/test/.../data/NoteJsonTest.kt`

**Interfaces:**
- Consumes: `Block`, `BlockKind`, `NoteJson.decode`.
- Produces: `NoteJson.decode` melewati blok berjenis tidak dikenal (catatan tidak jadi null); `GRAPH` bisa di-encode dan di-decode sebagai `"graph"`.

- [ ] **Step 1: Tes gagal.** `NoteJsonTest`: `graph block round trips` (blok `GRAPH` dengan `text = "x^2"` dan `points = [-5,5,0,10]` lolos `decode(encode(note))` sama); `unknown block kind is skipped`: JSON catatan dengan satu blok `"kind": "hologram"` dan satu blok `text` menghasilkan catatan dengan satu blok. `NotesTest`: `graph block merges like any block` (versi lebih baru menang; tombstone menang di seri).
- [ ] **Step 2: Jalankan, harus gagal.** `./gradlew :core:test :app:testDebugUnitTest --tests '*NoteJsonTest*' --tests '*NotesTest*'`. Diharapkan: gagal kompilasi (`GRAPH` tidak ada).
- [ ] **Step 3: Implementasi.** Tambah `GRAPH`; di `NoteJson.decode` saring objek blok yang `kind`-nya tidak ada di `BlockKind` sebelum `decodeBlock` (blok rusak lain tetap menggagalkan catatan seperti sekarang). `when (block.kind)` di `NoteCanvasScreen.kt` mendapat cabang `GRAPH` kosong sementara supaya kompilasi lolos (diisi Task 3).
- [ ] **Step 4: Tes lulus** (perintah yang sama) dan `./gradlew :app:compileDebugKotlin` bersih.
- [ ] **Step 5: Komit** `feat(notes): graph block kind, unknown kinds are skipped`.

### Task 3: Menggambar dan menyunting grafik di kanvas

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/ui/GraphDraw.kt` (`internal fun DrawScope.drawGraph(block: Block, style: BlockStyle, measurer: TextMeasurer)`; `BlockStyle` di `NoteCanvasScreen.kt` dijadikan `internal`)
- Modify: `NoteCanvasScreen.kt` (cabang `GRAPH` di `drawBlock`; `ToolButton(R.string.note_add_graph)` di bilah alat; saat blok `GRAPH` disunting, `BasicTextField` yang ada menyunting rumus (banyak baris) dan muncul bilah rentang dengan dua kolom angka berlabel `R.string.note_graph_x_from` dan `R.string.note_graph_x_to`), berkas `strings.xml` untuk dua bahasa yang memuat `note_add_sticky` (`grep -rn note_add_sticky app/src/main/res`), `docs/superpowers/uji-hp-asli.md` (satu baris `belum` untuk grafik di HP asli)
- Test: `app/src/test/.../ui/NoteCanvasTest.kt`

**Interfaces:**
- Consumes: `graphLines`, `graphFunction`, `graphView`, `sampleGraph`, `graphTicks` (Task 1); `BlockKind.GRAPH` (Task 2); `editor.note.put` dan `update` seperti blok lain.
- Produces: `internal fun graphRangeFrom(xFrom: String, xTo: String, old: List<Float>): List<Float>`: membaca kolom (koma atau titik desimal), mempertahankan y dari `old` (atau `0f, 0f` bila `old` kosong), dan mengembalikan `emptyList()` bila salah satu kolom kosong atau tidak berupa angka, atau `xFrom >= xTo`. Tombol "Grafik" memanggil `add(BlockKind.GRAPH, CoreConfig.NOTE_GRAPH_WIDTH, CoreConfig.NOTE_GRAPH_HEIGHT)` lalu mengisi `text = "x^2"` pada blok baru.

- [ ] **Step 1: Tes gagal** di `NoteCanvasTest`: `graphRangeFrom("-5", "5", emptyList()) == listOf(-5f, 5f, 0f, 0f)`; `graphRangeFrom("0,5", "2", emptyList()) == listOf(0.5f, 2f, 0f, 0f)`; `graphRangeFrom("-5", "5", listOf(-1f, 1f, -3f, 3f)) == listOf(-5f, 5f, -3f, 3f)`; `graphRangeFrom("3", "3", emptyList())`, `graphRangeFrom("5", "1", emptyList())`, `graphRangeFrom("", "5", emptyList())`, dan `graphRangeFrom("a", "5", emptyList())` semuanya `emptyList()`.
- [ ] **Step 2: Jalankan, harus gagal.** `./gradlew :app:testDebugUnitTest --tests '*NoteCanvasTest*'`. Diharapkan: gagal kompilasi.
- [ ] **Step 3: Implementasi** `graphRangeFrom`, `drawGraph`, tombol, bilah rentang, string. `drawGraph`: sumbu pada nol bila berada di dalam tampilan (kalau tidak, di tepi), garis skala dan angka dari `graphTicks` (pemisah desimal mengikuti `Locale.getDefault()`), kurva per fungsi dengan satu `Path` yang memulai subpath baru di tiap `NaN` dan melewati lompatan lebih tinggi dari blok, rumus yang `graphFunction` null menampilkan satu teks `R.string.note_graph_bad` di dalam blok (satu teks per blok, bukan per baris), teks kosong menampilkan petunjuk `R.string.note_graph_empty`. Blok tidak memakai pilihan teks atau tautan.
- [ ] **Step 4: Tes lulus, lalu gerbang penuh.** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`; diharapkan exit 0 dan lint tanpa error baru.
- [ ] **Step 5: Cek emulator `BelajarYuk_API_35`** dengan APK debug: tambah grafik (`x^2`), jadikan dua baris (`x^2-4` dan `2x`), `1/x`, `sqrt(x)`, `0,5x`, rumus salah (`foo(x)`), kolom x dari 0 sampai 5, undo, geser dan ubah ukuran, dan buka catatan di dalam sesi terkunci. Tangkap layar sebagai bukti; kegagalan dicatat sebelum komit.
- [ ] **Step 6: Komit** `feat(notes): draw and edit function graphs on the canvas`.

### Task 4: AI membuat grafik di klien

**Files:**
- Modify: `core/.../Notes.kt` (`data class ScanGraph(val functions: List<String>, val range: List<Float>?)`; `data class ScanItem(val text: String, val box: List<Float>?, val graph: ScanGraph? = null)`; `noteFromScan`), `app/.../data/NoteJson.kt` (`decodeScan` membaca `graph`)
- Test: `core/.../NotesTest.kt`, `app/src/test/.../data/NoteJsonTest.kt`

**Interfaces:**
- Consumes: `graphFunction` (Task 1); `BlockKind.GRAPH` (Task 2).
- Produces: untuk item dengan `graph`, `noteFromScan` menambahkan, berurutan di kolom topiknya: blok teks keterangan (bila `text` tak kosong); blok `GRAPH` (lebar kolom, tinggi `NOTE_GRAPH_HEIGHT`, `text` = rumus yang diterima `graphFunction` dipisah `\n` paling banyak `NOTE_GRAPH_MAX_LINES`, `points` = `[xMin, xMax, 0, 0]` bila `range` ada dan `xMin < xMax`, selain itu kosong) hanya bila ada minimal satu rumus yang diterima; satu blok teks berisi rumus yang ditolak dipisah `\n` bila ada. `imageFor` tidak dipanggil untuk item dengan `graph`.

- [ ] **Step 1: Tes gagal.** `NotesTest`: `scan graph becomes a graph block` (rumus `x^2-4`, `range [-5, 5]`: tepat satu blok `GRAPH` dengan `text == "x^2-4"` dan `points == [-5f, 5f, 0f, 0f]`, di dalam kolom topiknya); `rejected formulas never make an empty graph` (`["foo(x)", "x^2; drop"]`: tidak ada blok `GRAPH`, kedua rumus ada di satu blok teks); `valid and rejected mix` (`["x^2", "foo(x)"]`: blok `GRAPH` dengan `"x^2"` dan blok teks `"foo(x)"`); `graph item ignores box` (`imageFor` tidak dipanggil); `only 3 functions are kept`. `NoteJsonTest`: `decodeScan reads graph`; `decodeScan ignores a broken graph` (`functions` bukan array: item tetap terbaca tanpa `graph`, scan tidak null); `decodeScan range with min not below max becomes null`.
- [ ] **Step 2: Jalankan, harus gagal.** `./gradlew :core:test :app:testDebugUnitTest --tests '*NotesTest*' --tests '*NoteJsonTest*'`. Diharapkan: gagal kompilasi (`ScanGraph` tidak ada).
- [ ] **Step 3: Implementasi** sesuai Interfaces; `decodeScan` membaca `graph` dengan `runCatching` terpisah sehingga `graph` yang rusak tidak menjatuhkan scan.
- [ ] **Step 4: Tes lulus** (perintah yang sama), lalu `./gradlew :core:test :app:testDebugUnitTest` seluruhnya lulus.
- [ ] **Step 5: Komit** `feat(notes): photo scans can produce graph blocks`.

### Task 5: Server menerima grafik dan AI diminta membuatnya (repo backend)

**Files** (di `/Users/isal/Documents/Belajar-Yuk-Backend`, cabang `grafik`, bukan `main`):
- Modify: `src/sync.ts` (`BLOCK_KINDS` ditambah `'graph'`), `src/llm.ts` (`ScanItem.graph`, `PROMPT`, `FAKE_SCAN`, `parseScan`), `README.md` bila memuat daftar jenis blok
- Test: `test/sync.test.ts`, dan berkas tes yang menguji `parseScan` dan `FAKE_SCAN` (`grep -ln parseScan test/*.ts`)

**Interfaces:**
- Produces: `ScanItem` menjadi `{ text: string; box: [number, number, number, number] | null; graph?: { functions: string[]; range: [number, number] | null } }`. `parseScan` membuang `graph` yang rusak tanpa menggagalkan balasan: `functions` harus array, elemen non-string dibuang, tiap rumus di-`trim` dan dipotong 80 karakter, yang kosong dibuang, paling banyak 3; tanpa rumus tersisa berarti tanpa `graph`; `range` hanya dua angka terbatas dengan `range[0] < range[1]`, selain itu `null`. Item dipertahankan bila `text`, `box`, atau `graph` ada.
- Teks tambahan `PROMPT` (salin persis, dan tambahkan `, "graph": {"functions": [string], "range": [xMin, xMax] | null} | null` di akhir objek item pada baris bentuk JSON):
  `Use "graph" only when the board draws the graph of a function whose equation you can read, or explicitly asks to plot one (for example "Gambar grafik y = x² − 4"). Write each function in ASCII with x as the variable, for example "x^2-4", "2*x+1", "sin(x)", "sqrt(x)", "ln(x)", "pi"; at most 3 functions; "range" is the x interval the board shows, or null. Put a short caption in "text". A plain equation that is not drawn or asked to be plotted stays LaTeX text with "graph" null. If a curve is drawn but you cannot read its equation, do not invent one: use "box" instead.`
- `FAKE_SCAN` mendapat topik `Fungsi` dengan satu item `{ text: 'Grafik y = x² − 4', box: null, graph: { functions: ['x^2-4'], range: [-5, 5] } }`.

- [ ] **Step 1: Tes gagal.** `sync.test.ts`: `accepts a graph block` (POST /sync dengan blok `kind: 'graph'` diterima dan kembali utuh), `still rejects an unknown kind` (400 `invalid_note`). Tes `parseScan`: `keeps a valid graph`, `drops a graph with no usable function but keeps the item text`, `caps at 3 functions and 80 chars each`, `range reversed becomes null`, `non-string functions are dropped`, dan `FAKE_SCAN contains one graph`. Sesuaikan tes yang menghitung topik `FAKE_SCAN`.
- [ ] **Step 2: Jalankan, harus gagal.** `npm test`. Diharapkan: tes baru gagal.
- [ ] **Step 3: Implementasi** sesuai Interfaces.
- [ ] **Step 4: Tes dan tipe lulus.** `npm test && npx tsc --noEmit && npx wrangler deploy --dry-run`; diharapkan semua lulus (86 tes lama ditambah yang baru).
- [ ] **Step 5: Komit** di cabang `grafik` (`feat: graph blocks and graph reading`). Jangan push: deploy otomatis berjalan dari `main`.

### Task 6: Verifikasi nyata, docs, dan penutup

**Files:**
- Modify: `docs/gambaran-produk-dan-arsitektur.md` (fitur Catatan, model blok `GRAPH`, daftar frame Figma baru: blok grafik di kanvas, editor grafik dengan kolom x dari dan x sampai, rumus tidak dikenali, grafik kosong; AI membuat grafik), `docs/superpowers/rencana-utama.md` (tautan ke desain dan rencana ini)

- [ ] **Step 1: E2E lokal.** Server backend lokal dengan `LLM_FAKE=1` dan APK debug di emulator `BelajarYuk_API_35`: foto lalu analisis menghasilkan catatan yang memuat blok grafik `x^2-4` dari -5 sampai 5 di kolom `Fungsi`. Tangkap layar.
- [ ] **Step 2: DeepSeek asli.** Dengan `.env` lokal (kunci tidak dicetak dan tidak dikirim ke tempat lain), kirim dua foto sintetis: papan bergambar parabola dengan tulisan `y = x² − 4` (harus mengembalikan `graph` dengan rumus yang diterima `graphFunction`) dan papan berisi persamaan biasa `F = m·a` (tidak boleh mengembalikan `graph`). Catat hasil mentah. Bila model mengembalikan rumus yang tidak diterima penghitung, perbaiki teks `PROMPT` (bukan penghitung) dan ulangi.
- [ ] **Step 3: Docs** diperbarui dan dikomit; `git diff` dipindai dari data pribadi dan kunci.
- [ ] **Step 4: Gerbang akhir** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` exit 0.
- [ ] **Step 5: Lapor** ke pengguna: hasil tiap cek, yang belum diuji (HP asli, tulisan tangan, mode gelap, TalkBack), dan minta izin untuk push cabang `grafik-di-catatan` (repo aplikasi) dan `grafik` (repo backend), buat PR, merge, dan deploy server.
