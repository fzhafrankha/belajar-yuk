# Belajar Yuk! Tahap 2, Bagian 2: Latihan soal — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Di dalam sesi terkunci, pengguna memilih pelajaran dan bab, mengerjakan soal pilihan ganda yang diunduh hanya saat bab diketuk, dan skornya masuk dashboard serta bobot 15% perkiraan SAS; past paper Pearson dibuka lewat tautan resmi di browser app dan skornya diketik manual.

**Architecture:** Model dan pemeriksa paket soal (pure) ada di `:core` dengan tes, mengikuti pola `Quiz`. Parser JSON, pengunduh, dan penyimpanan paket ada di `app/.../practice/`. Layar latihan menjadi bagian `LockActivity` (`lock/PracticeScreen.kt`), tanpa WebView dan tanpa HTML. Hasil ditulis ke `PracticeResult` (sudah ada dari sub-proyek 1). Pearson dikerjakan terakhir dan menunggu hasil spike PDF dan jawaban pemilik.

**Tech Stack:** Kotlin, Compose, `HttpURLConnection` (tanpa dependensi baru), `org.json`, `kotlin-test`, skrip Python (`python3 -I`) hanya untuk memeriksa kunci jawaban dan menyusun indeks.

**Spec:** `docs/superpowers/specs/2026-12-06-belajar-yuk-tahap2-nilai-dashboard-latihan-design.md` bagian 6, 7, 8, 8b, 9. Baca juga `docs/figma-prompt.md` (warna) dan `docs/superpowers/notes/2026-12-bawaan-bagian-5.md` (butir cache ambience).

**Di luar rencana ini:** analisis AI, soal selain pilihan ganda, bobot yang bisa diubah pengguna, soal di luar empat pelajaran inti, perubahan 2-sigma ke kuantil-t (tetap butir terbuka sebelum rilis), latihan di luar sesi.

**Urutan dan paralel:** maks. 2 pengerjaan dan 2 Gradle sekaligus (Mac 8 GB). Gelombang 1: Task 1 dan 2 (berkas terpisah). Gelombang 2: Task 3 dan Task 4 (Task 4 hanya menyentuh `ui/Dashboard.kt`, `HomeScreen.kt`, `CourseScreen.kt`, `Store.kt`). Gelombang 3: Task 5, lalu Task 6. Gelombang 4: Task 7 dan Task 8 (Task 8 hampir tanpa Gradle). Task 9 (konten, dua pekerjaan) menunggu Task 3 dan 8. Task 10 (Pearson) menunggu hasil spike (Task 11) dan jawaban pemilik; spike boleh jalan kapan saja di emulator dan tidak memblokir task lain. Task 12 terakhir.

## Global Constraints

- **Unduhan hanya saat diketuk.** Indeks bab diambil saat layar Latihan dibuka; paket bab hanya saat bab diketuk. Tanpa prefetch, tanpa latar belakang, tanpa jadwal, tanpa unduhan lain apa pun. Satu-satunya lalu lintas jaringan baru: indeks, paket bab, dan halaman Pearson yang dibuka pengguna.
- **Latihan di dalam sesi terkunci** (spec 6.0): layar latihan bagian `LockActivity`, dihitung sebagai waktu belajar, menampilkan sisa waktu dan tombol kembali ke kunci. Dashboard dan input nilai tetap di luar sesi.
- **Berkas di `lock/` tidak boleh membaca nilai sekolah, target, perkiraan, atau hasil latihan lama.** Layar latihan boleh membaca `Course` (nama, track, kelas, `catalogId`) dan hanya **menulis** `PracticeResult`.
- **Teks soal dan pembahasan hanya `Text` polos:** tanpa HTML, tanpa autolink, tanpa WebView, tanpa rumus gambar. Rumus pakai Unicode (x², √). Pemeriksa menolak teks yang memuat `<`, `http`, atau `www.`.
- Paket diganti = **alamat baru** (nama berkas memuat 8 hex pertama SHA-256); salinan yang tersimpan tidak pernah diminta ulang.
- Paket disimpan di `filesDir/latihan/` (spec 8b menggantikan `cacheDir` di 6.2), divalidasi seperti `ambience.json`: versi, bentuk, batas ukuran, host yang diizinkan, SHA-256 dari indeks.
- Hasil latihan: persen benar, sumber `PracticeSource.APP`; hanya **latihan yang selesai** disimpan. Soal yang belum dijawab dihitung salah.
- Soal berlabel "belum ditinjau guru" selama `ditinjau_guru` bernilai `false`.
- Skala awal: SMA kelas 10 Kurikulum Merdeka dan Edexcel IGCSE; rilis pertama hanya Matematika Merdeka kelas 10 dan IGCSE Mathematics (spec 6.4).
- Palet dan aturan visual: gelap bawaan; indigo aksi utama; kuning timer/progres, bukan tombol; hijau hanya target tercapai atau sesi selesai; merah hanya galat; angka tabular; label ID bisa 30% lebih panjang dari EN; tanpa gamifikasi.
- minSdk 26. Semua teks lewat `strings_practice.xml` di `values` dan `values-in`. `Codec` dan parser tidak pernah melempar pada data rusak.
- Repo publik: tidak ada jalur rumah, nama akun, email, atau nomor di berkas yang di-commit. Tidak ada jalan pintas yang melewati pemeriksaan host (tes memakai transport palsu).

## Review Focus

Tiap baris punya tes di task yang memilikinya.

1. **Berkas jaringan itu musuh:** indeks atau paket terlalu besar (diukur saat mengalir, bukan dari `Content-Length`), host lain setelah pengalihan, SHA-256 salah, JSON rusak, kunci di luar rentang: tidak crash, tidak disimpan, paket dianggap tidak ada (Task 2, 3, 5).
2. **Offline:** indeks pertama kali tanpa internet, bab belum tersimpan, paket tersimpan rusak di disk: pesan jelas, tidak crash; paket sah yang tersimpan dipakai tanpa internet (Task 5, 6).
3. **Latihan jadi jalan keluar kunci:** teks soal bertautan, indeks yang menunjuk alamat di luar daftar, tautan Pearson di luar daftar tetap (Task 2, 7, 10).
4. **Sesi berakhir atau layar diputar di tengah latihan:** unduhan dibatalkan dan berkas sementara hilang; jawaban selamat dari rotasi; tidak ada hasil separuh jalan yang tersimpan; hasil tidak tersimpan dua kali (Task 5, 6, 7).
5. **Hasil lama menggelembungkan penguasaan:** latihan semester lalu atau bab yang sama berkali-kali: hanya hasil terbaru per bab dan hanya dalam periode pelajaran yang dihitung (Task 4).

---

## Pilihan Claude (tandai bila tidak setuju; dicatat sebagai `Ruling:` di ledger saat eksekusi)

- **Pelajaran perlu tautan ke katalog:** `Course` mendapat `catalogId: String?`; entri lama dicocokkan lewat nama (dua bahasa, tanpa beda huruf besar kecil). Tanpa itu bab tak bisa dicari.
- **ID bab stabil** (`merdeka-mathematics-10-eksponen`) dipakai sebagai `PracticeResult.chapter`, bukan teks tampilan. Hasil dihitung hanya bila `at` jatuh dalam periode pelajaran (seperti nilai sekolah).
- **Indeks** ada di alamat tetap yang dipaku di `CoreConfig`, diambil ulang tiap layar Latihan dibuka, jatuh ke salinan tersimpan bila offline atau tidak sah. Paket tak berubah (kunci: alamat + hash).
- **Skor Pearson diketik di layar pelajaran (di luar sesi)**, bukan di dalam kunci.
- **Hanya latihan selesai disimpan**; waktu habis di tengah latihan = tidak ada yang tersimpan.
- Pelajaran tanpa kelas (`grade == null`) melihat semua kelas pelajaran itu; bab IGCSE tak punya kelas dan selalu tampil untuk track-nya.

---

### Task 1: Pelajaran terhubung ke katalog (`Course.catalogId`)

**Files:**
- Modify: `app/src/main/kotlin/app/belajaryuk/android/data/Models.kt` (`Course`), `data/Codec.kt` (`encodeCourses`/`decodeCourses`), `data/Store.kt`, `ui/CourseForm.kt` (`pickedCourses`), `ui/AddCourseScreen.kt`, `ui/CourseEditScreen.kt`
- Test: `data/CodecTest.kt`, `data/StoreTest.kt`, `ui/CourseFormTest.kt`

**Interfaces:**
- Consumes: `Subject(id, name: Bilingual, hasPractice)`, `Curriculum(track, subjects)`, `loadSubjects(context)` dari `data/SubjectData.kt`.
- Produces: `Course(…, val catalogId: String? = null)` (parameter terakhir, bawaan `null`); `data class PickedSubject(val name: String, val catalogId: String?)`; `pickedCourses(picks: List<PickedSubject>, track: Track, existing: List<Course>, today: LocalDate, newId: () -> String): List<Course>`; `Codec.decodeCourses(json: String?, curricula: List<Curriculum> = emptyList()): List<Course>`.

- [ ] **Step 1: Tes gagal.** `CodecTest`: round-trip `Course` dengan `catalogId = "mathematics"`; JSON lama tanpa kunci `catalog` dengan nama `"matematika"`, `" Mathematics "`, `"FISIKA"` di track MERDEKA memberi `catalogId` `"mathematics"`, `"mathematics"`, `"physics"`; nama bebas `"Seni Rupa"` memberi `null`; `catalog` bertipe salah (angka) memberi `null` tanpa lempar. `CourseFormTest`: `pickedCourses` mengisi `catalogId` dari `PickedSubject`; pelajaran ketik sendiri memberi `null`. `StoreTest`: `Store.courses` memberi `catalogId` hasil pencocokan untuk data lama.
- [ ] **Step 2: Jalankan, pastikan gagal** (`./gradlew --max-workers=2 :app:testDebugUnitTest --tests '*CodecTest' --tests '*CourseFormTest' --tests '*StoreTest'`).
- [ ] **Step 3: Implementasi.** `catalogId` ditulis di kunci `catalog` hanya bila tidak `null`. Pencocokan lama hanya dalam kurikulum track pelajaran itu, membandingkan `trim().lowercase()` dengan kedua nama. `Store` meneruskan `loadSubjects(context)` ke `decodeCourses`. `AddCourseScreen` membuat `PickedSubject` dari daftar katalog (`catalogId = subject.id`) dan dari kolom ketik sendiri (`null`). `CourseEditScreen`: mengubah nama tidak mengubah `catalogId`; mengganti track menghapus `catalogId` kecuali id itu ada di daftar track baru.
- [ ] **Step 4: Jalankan tes** di atas dan `:app:testDebugUnitTest` penuh: lulus.
- [ ] **Step 5: Commit** `feat(data): link a course to its catalog subject`.

---

### Task 2: Model paket soal dan pemeriksanya di `:core`

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/Practice.kt`
- Modify: `core/src/main/kotlin/app/belajaryuk/core/CoreConfig.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/PracticeTest.kt`

**Interfaces:**
- Consumes: `Bilingual`, `Track` (dari `GradeScale.kt`), `CoreConfig.SCORE_DECIMALS`.
- Produces (semua di paket `app.belajaryuk.core`):
  - `data class PracticeQuestion(val id: String, val text: String, val options: List<String>, val key: Int, val explanation: String, val reviewed: Boolean)`
  - `data class PracticePack(val chapter: String, val language: String, val questions: List<PracticeQuestion>)` (`language` = `"id"` atau `"en"`)
  - `data class PracticeChapter(val id: String, val track: Track, val subject: String, val grade: Int?, val title: Bilingual, val url: String, val bytes: Int, val sha256: String)`
  - `data class PracticeIndex(val chapters: List<PracticeChapter>)`
  - `fun packProblems(pack: PracticePack): List<String>`, `fun indexProblems(index: PracticeIndex): List<String>` (kosong = sah)
  - `fun isAllowedPackUrl(url: String): Boolean`, `fun isAllowedRedirect(url: String): Boolean`
  - `fun chaptersFor(index: PracticeIndex, track: Track, subjectId: String, grade: Int?): List<PracticeChapter>`
  - `fun practicePercent(pack: PracticePack, choices: Map<String, Int>): Double` (kunci peta = id soal)
  - Konstanta `CoreConfig`: `PRACTICE_INDEX_URL = "https://github.com/fzhafrankha/belajar-yuk/releases/download/latihan-index/index.json"`, `PRACTICE_URL_PREFIX = "https://github.com/fzhafrankha/belajar-yuk/releases/download/"`, `PRACTICE_REDIRECT_HOSTS = setOf("release-assets.githubusercontent.com")` (host pengalihan aset rilis, dikonfirmasi 2026-12-06 dengan `curl -sI` pada aset `ambience-v1`), `PRACTICE_INDEX_MAX_BYTES = 256 * 1024`, `PRACTICE_PACK_MAX_BYTES = 256 * 1024`, `PRACTICE_MAX_REDIRECTS = 3`, `PRACTICE_MIN_QUESTIONS = 5`, `PRACTICE_MAX_QUESTIONS = 60`, `PRACTICE_MIN_OPTIONS = 2`, `PRACTICE_MAX_OPTIONS = 6`, `PRACTICE_MAX_TEXT = 1500`, `PRACTICE_CONNECT_TIMEOUT_MS = 10_000`, `PRACTICE_READ_TIMEOUT_MS = 20_000`.

- [ ] **Step 1: Tes gagal.** Pada `PracticeTest`: paket sah memberi `packProblems == emptyList()`. Masing-masing memberi masalah: `key = -1`, `key = options.size`, satu pilihan, tujuh pilihan, dua pilihan sama persis, id soal ganda, kurang dari 5 soal, lebih dari 60, teks kosong, teks 1501 karakter, teks memuat `"<b>"`, `"http://x"`, `"WWW.x.com"` (di `text`, `options`, atau `explanation`), `language = "fr"`, `chapter` tidak cocok pola `[a-z0-9-]{3,60}`. `indexProblems`: id ganda, `sha256` bukan 64 hex huruf kecil, `bytes <= 0` atau `> PRACTICE_PACK_MAX_BYTES`, `url` di luar `PRACTICE_URL_PREFIX`. `isAllowedPackUrl`: lolos `…/releases/download/latihan-v1/a.1b2c3d4.json`; ditolak `http://…`, host `evil.github.com`, `https://github.com.evil.com/…`, `https://github.com/lain/repo/releases/download/x/a.json`, URL dengan `@`, kosong. `isAllowedRedirect`: lolos github.com di prefiks tersebut dan `https://release-assets.githubusercontent.com/apa-saja?x=1`; ditolak `http://release-assets…`, `https://githubusercontent.com/…`, `https://release-assets.githubusercontent.com.evil.com/…`. `chaptersFor`: Merdeka kelas 10 hanya bab kelas 10; `grade = null` semua kelas; bab IGCSE (`grade == null`) tampil untuk kelas apa pun; subjek lain tidak. `practicePercent`: 3 dari 4 benar = 75,0; soal tak dijawab dihitung salah; 1 dari 3 = 33,33 (dibulatkan `SCORE_DECIMALS`); jawaban untuk id tak dikenal diabaikan.
- [ ] **Step 2: Jalankan, pastikan gagal** (`./gradlew --max-workers=2 :core:test --tests '*PracticeTest'`).
- [ ] **Step 3: Implementasi** semua fungsi di atas di `Practice.kt` dan konstanta di `CoreConfig.kt`. Host dibandingkan dari `URI(url).host` setelah memastikan skema `https` dan `rawUserInfo == null`; pemeriksa teks memakai pencarian tanpa beda huruf besar kecil.
- [ ] **Step 4: Jalankan** `:core:test`: lulus.
- [ ] **Step 5: Commit** `feat(core): practice pack model, validators and scoring`.

---

### Task 3: Parser indeks dan paket di app

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/data/JsonTyped.kt`, `app/src/main/kotlin/app/belajaryuk/android/practice/PracticeData.kt`
- Modify: `sound/AmbienceData.kt` (pakai `typed` bersama)
- Test: `app/src/test/kotlin/app/belajaryuk/android/practice/PracticeDataTest.kt`

**Interfaces:**
- Consumes: tipe dan `packProblems`/`indexProblems` dari Task 2.
- Produces: `internal inline fun <reified T> typed(o: JSONObject, key: String): T` (pindahan dari `AmbienceData.kt`, perilaku sama); `fun parsePracticeIndex(json: String): PracticeIndex` dan `fun parsePracticePack(json: String): PracticePack` (melempar `IllegalArgumentException` berisi daftar masalah, termasuk hasil `…Problems`); `fun practiceIndexOrNull(bytes: ByteArray): PracticeIndex?` dan `fun practicePackOrNull(bytes: ByteArray): PracticePack?` (tidak pernah melempar; UTF-8 tak sah = `null`).

Format indeks: `{"version":1,"chapters":[{"id","track":"MERDEKA|IGCSE|ALEVEL","subject","grade":10|null,"title":{"id","en"},"url","bytes","sha256"}]}`. Format paket: `{"version":1,"chapter","language","questions":[{"id","kind":"mcq","text","options":[…],"key":0,"explanation","ditinjau_guru":false}]}`. `kind` selain `"mcq"` ditolak; `version` selain 1 ditolak; nilai bertipe salah adalah masalah, bukan nilai bawaan.

- [ ] **Step 1: Tes gagal.** Indeks dan paket contoh sah terbaca ke nilai yang tepat; `version = 2`, `key` berupa string `"1"`, `bytes` berupa desimal, `track = "OTHER"`, elemen ke-2 rusak (masalah menyebut `chapters[1]`), JSON bukan objek, biner acak, bytes UTF-8 tak sah: `parse…` melempar dan `…OrNull` memberi `null`. Tes `AmbienceDataTest` yang ada tetap lulus.
- [ ] **Step 2: Jalankan, pastikan gagal.**
- [ ] **Step 3: Implementasi** mengikuti pola `parseAmbience` (kumpulkan masalah per elemen, lanjutkan ke elemen berikut) dan memanggil `…Problems` dari core hanya setelah semua nilai terbaca.
- [ ] **Step 4: Jalankan** `*PracticeDataTest *AmbienceDataTest`: lulus.
- [ ] **Step 5: Commit** `feat(practice): parse the chapter index and question packs`.

---

### Task 4: Dashboard: penguasaan hanya dari periode dan bab stabil; hitung ulang hanya saat data berubah

**Files:**
- Modify: `app/src/main/kotlin/app/belajaryuk/android/ui/Dashboard.kt` (`buildRow`), `ui/HomeScreen.kt`, `ui/CourseScreen.kt`, `data/Store.kt`
- Create: `app/src/main/kotlin/app/belajaryuk/android/ui/Memo.kt`
- Test: `ui/DashboardTest.kt`, `ui/MemoTest.kt`

**Interfaces:**
- Consumes: `PracticeResult(courseId, chapter, percent, at, source)`, `Mastery`, `buildDashboard(...)` yang ada.
- Produces: `fun <K, V> memoizeLast(compute: (K) -> V): (K) -> V` (menghitung ulang hanya bila kunci berbeda menurut `==`); `Store.rawKey(): List<String?>` (string mentah pref pelajaran, nilai, latihan, riwayat; tanpa mengurai).

- [ ] **Step 1: Tes gagal.** `DashboardTest`: hasil latihan dengan `at` sebelum `periodStart` atau sesudah `periodEnd` pelajaran tidak ikut `Mastery`; dua hasil untuk bab `"merdeka-mathematics-10-eksponen"` memakai yang terbaru saja; bab `"pearson:ial-maths-p1"` dan satu bab lain di periode menghasilkan `Mastery(chapters = 2)`; satu bab saja tetap `Mastery(chapters = 1)` (core yang menahan bobot, perilaku lama). `MemoTest`: kunci sama dua kali = satu panggilan `compute`; kunci berubah = panggilan baru; kembali ke kunci lama menghitung ulang (hanya satu nilai diingat).
- [ ] **Step 2: Jalankan, pastikan gagal.**
- [ ] **Step 3: Implementasi.** `buildRow` menyaring `allPractice` dengan tanggal `at` di zona yang diberikan dalam `periodStart..periodEnd`. `HomeScreen.kt:74` dan `CourseScreen.kt:82`: kunci memoisasi = `Store.rawKey()` + tanggal hari ini + id zona; `rememberPolled` tetap membaca tiap detik tetapi `buildDashboard` hanya dijalankan saat kunci berubah.
- [ ] **Step 4: Jalankan** `*DashboardTest *MemoTest *StoreTest`, lalu `:app:testDebugUnitTest`: lulus.
- [ ] **Step 5: Commit** `fix(ui): count only in-period practice and rebuild the dashboard only on change`.

---

### Task 5: Pengunduh aman dan penyimpanan paket

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/practice/PackFetcher.kt`, `practice/PackStore.kt`, `practice/UrlTransport.kt`
- Test: `app/src/test/kotlin/app/belajaryuk/android/practice/PackFetcherTest.kt`, `PackStoreTest.kt`

**Interfaces:**
- Consumes: `isAllowedPackUrl`, `isAllowedRedirect`, `CoreConfig.PRACTICE_*`, `PracticeChapter`.
- Produces:
  - `interface PackTransport { fun get(url: String): TransportResponse }` dan `class TransportResponse(val code: Int, val location: String?, val body: InputStream?)` (tidak mengikuti pengalihan).
  - `class UrlTransport : PackTransport` — `HttpURLConnection`, `instanceFollowRedirects = false`, batas waktu dari `CoreConfig`, tanpa cookie, tanpa header yang memuat data pengguna (`User-Agent` generik `BelajarYuk`).
  - `sealed interface FetchResult { class Ok(val bytes: ByteArray); data object Offline; class Failed(val reason: FetchFailure) }` dan `enum class FetchFailure { BLOCKED_HOST, TOO_LARGE, TOO_MANY_REDIRECTS, HTTP_ERROR }`.
  - `class PackFetcher(private val transport: PackTransport)` dengan `fun fetch(url: String, maxBytes: Int, isFirstHopAllowed: (String) -> Boolean, cancelled: () -> Boolean): FetchResult` (dijalankan di thread pemanggil; `cancelled` dipanggil tiap potongan baca).
  - `class PackStore(private val dir: File)` dengan `fun readIndex(): ByteArray?`, `fun writeIndex(bytes: ByteArray)`, `fun readPack(chapter: PracticeChapter): ByteArray?` (mengembalikan `null` bila berkas tak ada, ukurannya bukan `chapter.bytes`, atau SHA-256-nya tak cocok), `fun writePack(chapter: PracticeChapter, bytes: ByteArray)` (berkas sementara lalu `rename`; nama akhir `<id>.<8 hex sha>.json`; versi lama bab yang sama dihapus), `fun clearTemp()`.
- Sebelum menulis kode, jalankan lagi `curl -sI https://github.com/fzhafrankha/belajar-yuk/releases/download/ambience-v1/rain.ogg`; bila host pengalihan bukan `release-assets.githubusercontent.com`, perbarui `PRACTICE_REDIRECT_HOSTS` dan tes Task 2.

- [ ] **Step 1: Tes gagal** (transport palsu): jalur sah `github.com` → 302 → `release-assets…` → 200 mengembalikan `Ok`; pengalihan ke `http://`, ke `https://evil.example/`, ke host mirip (`release-assets.githubusercontent.com.evil.com`), lima pengalihan beruntun, kode 404/500: `Failed` dengan alasan yang tepat dan tanpa membaca badan; `IOException` (`UnknownHostException`, `SocketTimeoutException`) = `Offline`; badan yang mengalir melebihi `maxBytes` (tanpa `Content-Length`, atau `Content-Length` berbohong kecil) berhenti dan memberi `TOO_LARGE`; `cancelled()` menjadi `true` setelah potongan pertama: berkas sementara tidak ada dan tidak ada yang tersimpan. `PackStoreTest`: tulis lalu baca; berkas diubah satu byte = `null`; ukuran beda = `null`; penulisan yang gagal di tengah tidak meninggalkan berkas akhir; versi lama dihapus; `readIndex` tanpa berkas = `null`.
- [ ] **Step 2: Jalankan, pastikan gagal.**
- [ ] **Step 3: Implementasi.** Setiap hop diperiksa sebelum `get`: hop pertama lewat `isFirstHopAllowed`, hop berikutnya lewat `isAllowedRedirect`. Baca badan per potongan 8 KiB dan hentikan saat total melewati `maxBytes`. `UrlTransport` tidak dites di unit (hanya lewat emulator, Task 12).
- [ ] **Step 4: Jalankan** `*PackFetcherTest *PackStoreTest`: lulus.
- [ ] **Step 5: Commit** `feat(practice): safe downloader and verified pack storage`.

---

### Task 6: Repositori latihan (indeks, bab, keadaan)

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/practice/PracticeRepository.kt`
- Test: `app/src/test/kotlin/app/belajaryuk/android/practice/PracticeRepositoryTest.kt`

**Interfaces:**
- Consumes: `PackFetcher`, `PackStore`, `practiceIndexOrNull`/`practicePackOrNull`, `isAllowedPackUrl`, `CoreConfig.PRACTICE_INDEX_URL`.
- Produces:
  - `sealed interface IndexResult { class Fresh(val index: PracticeIndex); class Stored(val index: PracticeIndex, val offline: Boolean); class Unavailable(val offline: Boolean) }`
  - `sealed interface ChapterResult { class Ready(val pack: PracticePack); data object Offline; data object Failed; data object Blocked }`
  - `class PracticeRepository(fetcher: PackFetcher, store: PackStore)` dengan `suspend fun loadIndex(): IndexResult` dan `suspend fun openChapter(chapter: PracticeChapter): ChapterResult`. Kerja jaringan di `Dispatchers.IO`; batal coroutine meneruskan `cancelled()` ke `PackFetcher`.

- [ ] **Step 1: Tes gagal** (transport palsu yang mencatat setiap URL yang diminta):
  - `loadIndex` sukses: `Fresh`, indeks tersimpan; hanya `PRACTICE_INDEX_URL` diminta.
  - Offline dengan indeks tersimpan: `Stored(offline = true)`; offline tanpa tersimpan: `Unavailable(offline = true)`.
  - Respons sah tetapi isi rusak atau `indexProblems` tak kosong: indeks lama tetap, hasil `Stored(offline = false)` bila ada, tidak menimpa berkas.
  - `openChapter` dengan paket tersimpan sah: `Ready` dan **nol** permintaan jaringan.
  - Paket tersimpan rusak (hash salah): diperlakukan tak ada, diunduh ulang.
  - Unduh sukses: `Ready`, tersimpan; `bytes` atau `sha256` indeks tak cocok dengan isi: `Failed` dan tidak tersimpan; `pack.chapter != chapter.id`: `Failed`; `packProblems` tak kosong: `Failed`; `chapter.url` di luar daftar: `Blocked` tanpa permintaan; offline: `Offline`.
  - Hanya satu bab yang diminta saat satu bab diketuk: daftar URL yang diminta selama seluruh tes tidak pernah memuat bab lain (tanpa prefetch).
  - Coroutine dibatalkan di tengah unduhan: tidak ada berkas sementara, tidak ada yang tersimpan.
- [ ] **Step 2: Jalankan, pastikan gagal.**
- [ ] **Step 3: Implementasi** sesuai Interfaces; ukuran maksimum unduhan = `min(chapter.bytes, PRACTICE_PACK_MAX_BYTES)`; verifikasi hash sebelum `writePack`; `fetch(..., isFirstHopAllowed = ::isAllowedPackUrl)` untuk bab dan pemeriksa yang hanya meloloskan `PRACTICE_INDEX_URL` untuk indeks.
- [ ] **Step 4: Jalankan** `*PracticeRepositoryTest`: lulus.
- [ ] **Step 5: Commit** `feat(practice): repository with stored fallback and no prefetch`.

---

### Task 7: Layar latihan di dalam sesi terkunci

**Files:**
- Create: `app/src/main/kotlin/app/belajaryuk/android/lock/PracticeScreen.kt`, `lock/PracticeFlow.kt`, `app/src/main/res/values/strings_practice.xml`, `app/src/main/res/values-in/strings_practice.xml`
- Modify: `lock/LockActivity.kt` (state `practicing` seperti `sounding`, tombol "Latihan"), `data/Store.kt` (bila `addPractice` belum cukup)
- Test: `app/src/test/kotlin/app/belajaryuk/android/lock/PracticeFlowTest.kt`; tes isolasi di `lock/` (cari dulu tes isolasi nilai dari sub-proyek 1 dan perluas; bila tidak ada, buat `LockIsolationTest` yang membaca teks sumber `src/main/kotlin/app/belajaryuk/android/lock/*.kt`)

**Interfaces:**
- Consumes: `PracticeRepository`, `chaptersFor`, `practicePercent`, `Course`, `Store.addPractice(PracticeResult)`, `rememberPolled`, `formatRemaining`, `DarkAmber`.
- Produces: `@Composable fun PracticeScreen(courses: List<Course>, repository: PracticeRepository, remaining: Duration, onSave: (PracticeResult) -> Unit, onClose: () -> Unit)`; di `PracticeFlow.kt` (murni, dites): `fun practiceCourses(courses: List<Course>, curricula: List<Curriculum>): List<Course>` (pelajaran dengan `catalogId` yang `hasPractice`), `data class PracticeProgress(val chapterId: String?, val choices: Map<String, Int>, val finished: Boolean, val saved: Boolean)` dengan `fun answer(questionId: String, option: Int): PracticeProgress`, `fun finish(): PracticeProgress`, dan `fun markSaved(): PracticeProgress`, serta `PracticeProgress.toSaved(): String` / `practiceProgressFromSaved(text: String): PracticeProgress` untuk `rememberSaveable`.

Alur layar: pilih pelajaran (bila lebih dari satu) → daftar bab (`chaptersFor`) → ketuk bab → keadaan memuat/offline/gagal/siap → satu soal per layar dengan tombol pilihan, indikator "n dari N", penanda "belum ditinjau guru" bila `reviewed == false` → "Selesai" → ringkasan: persen benar, pembahasan tiap soal salah → `onSave` tepat sekali → "Kembali ke kunci". Sisa waktu tampil di bagian atas. Tombol Kembali sistem: dari soal ke daftar bab (jawaban dibuang, tidak ada yang disimpan), dari daftar bab ke kunci.

- [ ] **Step 1: Tes gagal.** `PracticeFlowTest`: `practiceCourses` menyaring pelajaran tanpa `catalogId`, pelajaran `hasPractice = false`, dan `catalogId` yang tak ada di katalog; `answer` menimpa jawaban yang sama; `finish` tanpa jawaban memberi `finished = true`; `markSaved` hanya sekali berpengaruh (pemanggil menyimpan hanya bila `saved` masih `false`); `toSaved`/`fromSaved` bolak-balik, dan teks rusak memberi progres kosong tanpa lempar. Tes isolasi: tidak ada berkas di `lock/` yang menyebut `store.scores`, `.target`, `forecast`, `buildDashboard`, atau membaca `store.practice`.
- [ ] **Step 2: Jalankan, pastikan gagal.**
- [ ] **Step 3: Implementasi.** `Text` polos untuk soal, pilihan, dan pembahasan; tanpa `AndroidView`, `WebView`, atau `ClickableText`. Keadaan unduhan lewat `produceState`/`LaunchedEffect` yang terikat komposisi (keluar dari layar membatalkan). Tombol "Latihan" di `LockScreen` hanya tampil bila `practiceCourses(...)` tak kosong. Teks ID dan EN di kedua `strings_practice.xml`, termasuk pesan offline, gagal, dan "belum ditinjau guru". Hasil disimpan sebagai `PracticeResult(course.id, chapter.id, practicePercent(pack, choices), Instant.now(), PracticeSource.APP)`.
- [ ] **Step 4: Jalankan** `*PracticeFlowTest` dan tes isolasi, lalu `:app:assembleDebug :app:lintDebug`: lulus, tanpa galat lint baru.
- [ ] **Step 5: Commit** `feat(lock): practice screen inside the locked session`.

---

### Task 8: Alat konten: verifikasi kunci, penyusun indeks, tes konten

**Files:**
- Create: `tools/latihan/verify_keys.py`, `tools/latihan/test_verify_keys.py`, `tools/latihan/build_index.py`, `content/latihan/chapters.json`, `content/latihan/README.md`, `app/src/test/kotlin/app/belajaryuk/android/practice/ContentPacksTest.kt`

**Interfaces:**
- Produces: tata letak `content/latihan/packs/<chapterId>.json` (paket sesuai Task 3), `content/latihan/checks/<chapterId>.json` (tidak diterbitkan: `[{"id":"<questionId>","expr":"<ekspresi>"|null,"note":"<alasan bila expr null>"}]`), `content/latihan/chapters.json` (`[{"id","track","subject","grade","title":{"id","en"},"syllabus":"<sumber silabus resmi>"}]`).
- `verify_keys.py` mengevaluasi `expr` hanya dengan daftar putih `ast` (angka, `+ - * / ** %`, tanda kurung, `Fraction`, `sqrt`, `pi`), membandingkan nilainya dengan angka pada pilihan yang ditunjuk `key`, dan keluar `1` bila ada yang tak cocok atau soal berisi angka tanpa baris `checks`. `build_index.py` menulis `build/latihan/index.json` dan menyalin paket ke `build/latihan/release/<id>.<8hex>.json`; `url` = `PRACTICE_URL_PREFIX + "latihan-v1/" + nama`; `bytes` dan `sha256` dihitung dari berkas yang disalin. Pastikan `build/` di-ignore git.
- Python selalu `python3 -I tools/latihan/<skrip>`; berkas konten dibaca sebagai JSON (data tak tepercaya), tidak pernah dieksekusi.

- [ ] **Step 1: Tes gagal.** `test_verify_keys.py`: ekspresi cocok (`2**3` untuk pilihan "8"), ekspresi tak cocok keluar `1`, `__import__('os').system('x')` ditolak, soal berangka tanpa `checks` keluar `1`. `ContentPacksTest` (baca `../content/latihan` dari direktori kerja `app/`): setiap `packs/*.json` lolos `practicePackOrNull`; setiap id di `chapters.json` punya paket dan sebaliknya; `pack.chapter` sama dengan nama berkas; `language` sesuai track (`MERDEKA` = `id`, `IGCSE`/`ALEVEL` = `en`); setiap bab punya minimal 10 soal; tidak ada `ditinjau_guru: true`. Dengan folder konten kosong tes lulus (belum ada bab).
- [ ] **Step 2: Jalankan, pastikan gagal** (`python3 -I -m unittest tools/latihan/test_verify_keys.py`; `*ContentPacksTest`).
- [ ] **Step 3: Implementasi** skrip dan tes sesuai Interfaces.
- [ ] **Step 4: Jalankan** kedua tes: lulus.
- [ ] **Step 5: Commit** `feat(content): tooling to verify answer keys and build the release index`.

---

### Task 9: Soal asli, rilis pertama (dua pekerjaan terpisah, boleh paralel)

**Files (9a):** `content/latihan/packs/merdeka-mathematics-10-*.json`, `content/latihan/checks/merdeka-mathematics-10-*.json`, baris di `content/latihan/chapters.json`.
**Files (9b):** `content/latihan/packs/igcse-mathematics-*.json`, `content/latihan/checks/igcse-mathematics-*.json`, baris di `chapters.json`.
(Kedua pekerjaan menyunting `chapters.json`: bila bentrok, 9b menunggu 9a dan menambah barisnya sesudahnya.)

**Interfaces:** format Task 8. Konsumen: `ContentPacksTest`, `verify_keys.py`, `build_index.py`.

- [ ] **Step 1: Daftar bab.** 9a: 4 bab Matematika kelas 10 dari Capaian Pembelajaran Fase E (Kemendikdasmen) yang berlaku; 9b: 4 bab dari silabus resmi Edexcel International GCSE Mathematics A (4MA1). Catat sumber tiap bab di `chapters.json` (`syllabus`).
- [ ] **Step 2: Tulis soal.** Tiap bab 10 soal pilihan ganda asli (kata dan angka bukan salinan soal Pearson, buku, atau situs lain), 4 pilihan, satu pembahasan singkat, `ditinjau_guru: false`. 9a berbahasa Indonesia, 9b berbahasa Inggris. Teks polos: tanpa `<`, `http`, `www.`; rumus Unicode.
- [ ] **Step 3: Sidecar kunci.** Setiap soal hitungan punya baris `checks` dengan `expr` yang menghasilkan jawaban; soal konsep dicatat dengan `"expr": null` dan alasan di `note`.
- [ ] **Step 4: Jalankan** `python3 -I tools/latihan/verify_keys.py` dan `*ContentPacksTest`: lulus.
- [ ] **Step 5: Pemeriksa silang.** Satu agen lain (model berbeda dari penulis) menyelesaikan setiap soal tanpa melihat kunci, lalu membandingkan; selisih dicatat di `docs/superpowers/notes/2026-12-kunci-latihan-bagian2.md` dan diperbaiki sebelum commit.
- [ ] **Step 6: Commit** `feat(content): first practice packs (Merdeka maths grade 10, IGCSE Mathematics)`.

---

### Task 10: Past paper Pearson (menunggu spike dan jawaban pemilik)

**Prasyarat:** catatan spike (Task 11) ada dan pemilik sudah memilih jalur tampilan PDF. Tanpa itu task ini tidak dimulai.

**Files:**
- Create: `app/src/main/assets/pearson.json`, `app/src/main/kotlin/app/belajaryuk/android/practice/PearsonData.kt`, `core/src/main/kotlin/app/belajaryuk/core/PearsonLinks.kt`
- Modify: `core/.../WebRules.kt` (`WebAllow.pages`), `lock/WebGate.kt` bila perlu, `lock/BrowserScreen.kt` (`allowTyping: Boolean = true`), `lock/PracticeScreen.kt` (daftar tautan), `ui/CourseScreen.kt` (baris skor Pearson), layar input skor
- Test: `core/.../PearsonLinksTest.kt`, `core/.../WebRulesTest.kt` (tambahan), `app/.../practice/PearsonDataTest.kt`, `app/.../ui/PearsonScoreTest.kt`

**Interfaces:**
- Produces: `data class PearsonLink(val id: String, val track: Track, val subject: String, val title: Bilingual, val url: String)`; `fun pearsonProblems(links: List<PearsonLink>): List<String>` (https, host sesuai hasil spike, tanpa `@`, id `[a-z0-9-]+` unik, tanpa fragmen); `WebAllow(…, val pages: Set<String> = emptySet())` dengan `decidePage` memuat **hanya** bila URL setelah `asHttps` sama persis dengan salah satu `pages`; `fun loadPearson(context): List<PearsonLink>` (aset dikirim bersama app, **bukan** dari indeks unduhan). `PracticeResult.chapter` untuk skor manual = `"pearson:" + link.id`, `source = PracticeSource.MANUAL`.

- [ ] **Step 1: Tes gagal.** `WebRulesTest`: URL persis di `pages` dimuat; URL sama dengan `?x=1`, subdomain, `http://`, dan alamat lain di host Pearson yang sama diblokir; pengalihan ke alamat luar `pages` diblokir; `pages` kosong tidak mengubah perilaku lama. `PearsonLinksTest`: host salah, `http`, `@`, id ganda ditolak. `PearsonScoreTest`: skor manual `"85,5"` diterima; `"abc"`, `"101"`, kosong ditolak; tersimpan sebagai `MANUAL` dengan bab `pearson:<id>`.
- [ ] **Step 2: Jalankan, pastikan gagal.**
- [ ] **Step 3: Implementasi** sesuai keputusan pemilik di catatan spike (jalur penampil PDF); `BrowserScreen` dipakai dengan `allowTyping = false` (tanpa kolom alamat); skor diketik di layar pelajaran (di luar sesi) lewat baris "Skor past paper Pearson" yang memilih tautan lalu memakai parser persen yang sama dengan input nilai sekolah.
- [ ] **Step 4: Jalankan** tes di atas dan `:core:test :app:testDebugUnitTest :app:lintDebug`: lulus.
- [ ] **Step 5: Commit** `feat(practice): official Pearson past-paper links and manual scores`.

---

### Task 11: Spike: PDF Pearson di `WebView` (emulator; hanya catatan, tanpa kode produk)

**Files:**
- Create: `docs/superpowers/notes/2026-12-spike-pdf-pearson.md`

- [ ] **Step 1:** Di `BelajarYuk_API_35` (satu emulator, perintah disematkan `-s emulator-…`; jangan `Pixel_API_35`), jalankan build debug dengan `BrowserScreen` yang untuk sementara mengizinkan situs Pearson di sesi uji (perubahan tidak di-commit) dan buka satu halaman past paper resmi dari `https://qualifications.pearson.com/`, lalu ketuk satu berkas PDF.
- [ ] **Step 2:** Catat: apakah PDF tampil di `WebView`, jatuh ke `DownloadListener` ("unduhan dimatikan"), atau meminta aplikasi luar; alamat PDF sebenarnya (apakah berbeda dari halaman daftar, apakah stabil); host yang dilewati. Kumpulkan 3–6 tautan resmi untuk IGCSE Mathematics sebagai calon isi `pearson.json` (alamat saja, tidak ada isi yang disalin). Tidak ada data pribadi dikirim ke situs mana pun.
- [ ] **Step 3:** Tulis catatan dan **pertanyaan untuk pemilik** bila PDF gagal: Chrome Custom Tabs atau penampil luar membuka jalan keluar dari kunci (spec 6.0); `PdfRenderer` butuh berkas di disk (bertentangan dengan "tidak menyimpan"); pilihan lain: izinkan tautan keluar tanpa kunci hanya untuk Pearson, izinkan awalan jalur PDF resmi (bukan hanya alamat persis), atau tunda past paper. Rekomendasi Claude ditulis di catatan.
- [ ] **Step 4: Commit** `docs: spike result for Pearson PDFs in the study browser`. Jangan lanjut ke Task 10 sebelum pemilik menjawab.

---

### Task 12: Penerbitan, uji emulator, catatan, dokumen

**Files:**
- Create: `docs/superpowers/notes/2026-12-uji-tahap2-bagian2.md`
- Modify: `docs/superpowers/uji-hp-asli.md` (bagian baru "Tahap 2: latihan soal", awalan ID `L-`), `docs/superpowers/rencana-utama.md` (baris 7: sub-proyek 1 sudah digabung lewat PR #8, sub-proyek 2 status baru; tautan ke rencana ini), memori `belajar-yuk-keputusan-desain.md` (baris status tahap 2)

- [ ] **Step 1: Gerbang penuh:** `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` lalu `./gradlew --max-workers=2 --rerun-tasks :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`: lulus; catat jumlah tes.
- [ ] **Step 2: Susun indeks:** `python3 -I tools/latihan/verify_keys.py`, `python3 -I tools/latihan/build_index.py`; periksa `build/latihan/index.json` (url, bytes, sha256).
- [ ] **Step 3: BERHENTI dan tanya pemilik** sebelum menerbitkan: membuat rilis GitHub publik `latihan-v1` (paket) dan `latihan-index` (indeks) di repo publik adalah tindakan keluar yang tak mudah dibatalkan. Hanya setelah persetujuan eksplisit: `gh release create` untuk keduanya dan unggah berkas; periksa unduhan dengan `curl -sI`. GitHub bisa gagal sesaat: cek status lewat REST sebelum mengulang pembuatan.
- [ ] **Step 4: Jalan di emulator** `BelajarYuk_API_35` lalu `BelajarYuk_API_26` (satu per satu, perintah disematkan serial): (a) buka Latihan tanpa internet (mode pesawat emulator): pesan offline, tanpa crash; (b) dengan internet: daftar bab muncul, bab yang diketuk diunduh sekali, bab lain tidak diminta (jumlah berkas di `filesDir/latihan`); (c) matikan internet lalu buka bab itu lagi: jalan dari simpanan; (d) kerjakan sampai selesai: persen tampil, hasil muncul di detail pelajaran di Beranda dan ikut `Mastery` bila ≥ 2 bab; (e) putar layar di tengah soal: jawaban selamat; (f) Back/Home/Recents dari layar latihan tidak keluar dari kunci; (g) sesi habis di tengah unduhan: tidak ada hasil tersimpan, tidak ada berkas sementara. Catat hasil di `notes/2026-12-uji-tahap2-bagian2.md` (tanpa jalur rumah atau serial perangkat).
- [ ] **Step 5: Baris HP asli** di `uji-hp-asli.md` (semua `belum`): L-01 unduh bab di data seluler dan Wi-Fi lambat; L-02 mode pesawat saat bab sudah tersimpan; L-03 TalkBack membaca soal, pilihan, ringkasan; L-04 huruf sistem terbesar di layar soal; L-05 Back/Home/Recents dari layar latihan di HP asli (HyperOS); L-06 PDF past paper di WebView HP asli (isi hanya setelah Task 10); L-07 keterbacaan teks soal di bawah cahaya terang. Ikuti "Cara menambah baris" di berkas itu.
- [ ] **Step 6: Perbarui `rencana-utama.md` dan memori**, lalu commit `docs: stage 2 part 2 test notes and phone checks`. Jangan push, buat PR, atau merge tanpa permintaan pemilik.

---

## Self-review

- **Cakupan spec.** 6.1 paket (Task 2, 3, 8, 9); 6.2 alur (Task 5, 6, 7; hasil `APP`, label "belum ditinjau"); 6.0 dalam sesi + penjaga (Global Constraints, Task 7 tes isolasi dan teks polos, Task 10 tautan persis); 6.3 Pearson (Task 10, 11); 6.4 membuat soal (Task 8, 9); 7 privasi/uji (tiap task, Task 12); 8b indeks, `filesDir`, hubungan pelajaran (Task 1, 5, 6). Butir terbuka 9: spike dan tautan resmi (Task 11), syarat Pearson (keputusan menaut di Task 11), kunci A Level (di luar rilis pertama), bobot (di luar rencana).
- **Konsistensi tipe.** `PracticeChapter`/`PracticeIndex`/`PracticePack` dari Task 2 dipakai Task 3, 5, 6, 7; `PackFetcher.fetch` Task 5 dipanggil Task 6 dengan `isFirstHopAllowed` dan `cancelled`; `PracticeResult.chapter` = id bab dari indeks (Task 4, 7) atau `pearson:<id>` (Task 10); `PickedSubject` Task 1 hanya dipakai `AddCourseScreen`.
- **Risiko tersisa yang tak diuji otomatis:** `UrlTransport` nyata (emulator, Task 12); kebenaran kunci konten (skrip dan pemeriksa silang, bukan guru); PDF di WebView (Task 11).
