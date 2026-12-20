# Foto ke catatan, bagian 2 sampai 4: Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Kanvas catatan yang bisa diedit, server akun dan analisis foto, sambungan app ke server, dan catatan serta kamera di sesi terkunci.

**Architecture:** Model catatan dan aturan gabung (yang terbaru menang per blok, hapus sebagai tombstone) ada di `core` dan ditiru persis di server. App menyimpan catatan sebagai berkas JSON dan menyinkron lewat satu endpoint `/sync`. Server TypeScript di repo terpisah hampir tanpa dependensi (`node:http`, `node:sqlite`, `crypto.argon2`), memanggil model visi lewat API yang kompatibel dengan OpenAI.

**Tech Stack:** App: Kotlin, Compose, `HttpURLConnection`, `org.json`. Server: Node 24, TypeScript (dijalankan langsung, `tsc` hanya untuk cek tipe), `node:test`, `nodemailer`.

**Spec:** `docs/superpowers/specs/2026-12-18-foto-ke-catatan-design.md`

## Keputusan pemilik (2026-12-20)

- Server dijalankan lokal dulu; Dockerfile disiapkan.
- Model lewat API kompatibel OpenAI seperti DeepSeek. Bawaan: `LLM_BASE_URL=https://api.deepseek.com`, `LLM_MODEL=deepseek-flash` (menerima gambar; gambar diperkecil model ke sekitar 1300 px, maksimal 1024 token per gambar).
- Server: repo terpisah `Belajar-Yuk-Backend` (GitHub tidak menerima `!` pada nama repo), TypeScript.
- Email lewat SMTP dari variabel lingkungan; tanpa SMTP, tautan ditulis ke log.

## Global Constraints

- Android 8.0 (API 26) ke atas. Kode app GPL-3.0-only dan publik; tidak ada rahasia di repo mana pun.
- Tidak ada pustaka Google tertutup di app (tidak kompatibel dengan GPL). Masuk dengan Google lewat alur web yang dijalankan server, dibuka di browser, kembali lewat `belajaryuk://auth`.
- Dependensi baru hanya bila benar-benar perlu.
- Nilai yang bisa diubah ada di satu tempat (`CoreConfig` di app, `config.ts` di server).
- Teks app dua bahasa; tanpa emoji; gaya soft yang ada; sasaran sentuh 48 dp.
- Layar masuk, daftar, dan hapus akun tidak pernah muncul di sesi terkunci. `LockIsolationTest` tidak dilonggarkan.
- Foto asli tidak pernah ditulis ke disk server.
- Kunci API model hanya di server.

## Review Focus

1. Dua perangkat mengedit blok yang sama offline: hasil gabung sama di app dan server, blok yang dihapus tidak hidup lagi.
2. Model mengembalikan JSON rusak, kosong, atau kotak di luar 0..1: pekerjaan gagal rapi, tidak ada catatan setengah jadi, server tidak mati.
3. Akun A tidak bisa membaca catatan, gambar, atau pekerjaan milik akun B.
4. Token refresh dipakai dua kali (dicuri): seluruh keluarga token dicabut.
5. Tanpa internet atau server mati: kanvas tetap bisa dipakai, foto tetap tersimpan sampai berhasil.

## Kontrak bersama

### Catatan (JSON di disk dan di jaringan)

```json
{"id":"uuid","title":"…","updatedAt":1700000000000,"deleted":false,
 "blocks":[{"id":"uuid","kind":"text|sticky|image|stroke|topic","x":0,"y":0,"w":200,"h":80,
            "text":"","image":null,"points":[],"updatedAt":1700000000000,"deleted":false}]}
```

`id` dan `image` cocok dengan `[A-Za-z0-9-]{1,64}`; `points` adalah `[x0,y0,x1,y1,…]` relatif terhadap `x,y` blok.

**Aturan gabung** (app dan server sama): blok dicocokkan lewat `id`; `updatedAt` lebih besar menang; bila sama, yang `deleted` menang, lalu versi yang datang (remote). `title` dan `deleted` catatan mengikuti `updatedAt` catatan dengan aturan seri yang sama. Blok yang hanya ada di satu sisi dipertahankan. `updatedAt` catatan hasil gabung adalah yang terbesar.

### API server (JSON; galat `{"error":"kode"}`)

| Metode dan jalur | Badan | Jawaban |
| --- | --- | --- |
| `GET /config` | | `{"google":bool}` |
| `POST /auth/register` | `{email,password,adult:true}` | 201 `{}` selalu sama, juga bila email sudah terpakai (kirim email pemberitahuan) |
| `GET /auth/verify?token=` | | halaman HTML singkat |
| `POST /auth/login` | `{email,password}` | `{userId,accessToken,refreshToken}`; galat `invalid_credentials` 401, `unverified` 403, `locked` 429 |
| `POST /auth/refresh` | `{refreshToken}` | `{userId,accessToken,refreshToken}`; token lama dipakai lagi → cabut keluarga, 401 |
| `POST /auth/logout` | `{refreshToken}` | 204 |
| `POST /auth/forgot` | `{email}` | 200 `{}` selalu |
| `GET /auth/reset?token=`, `POST /auth/reset` | form `token,password` | halaman HTML |
| `GET /auth/google/start?challenge=&adult=1` | | 302 ke Google |
| `GET /auth/google/callback` | | 302 `belajaryuk://auth?code=` |
| `POST /auth/google/exchange` | `{code,verifier}` (`challenge` = base64url SHA-256 `verifier`, tanpa padding) | token |
| `DELETE /account` | `{password}` untuk akun email, `{}` untuk akun Google | 204; hapus semua data |
| `POST /sync` | `{since:int, notes:[Note]}` | `{seq:int, notes:[Note]}` yang berubah setelah `since`, sudah digabung |
| `PUT /images/{id}`, `GET /images/{id}` | `image/jpeg` | 204 / JPEG |
| `POST /analyses` | `image/jpeg` | 202 `{jobId}`; `quota_exceeded` 429, `too_large` 413 |
| `GET /analyses/{id}` | | `{status:"queued"\|"running"\|"done"\|"failed", scan?, error?}` |

`scan = {"title":str,"topics":[{"name":str,"items":[{"text":str,"box":[x,y,w,h]|null}]}]}`, `box` dalam 0..1 dari ukuran foto; `box` diisi untuk diagram atau gambar yang perlu dipotong.

Semua jalur selain `/config` dan `/auth/*` butuh `Authorization: Bearer <accessToken>`; tanpa atau kedaluwarsa → 401 `unauthorized`.

---

### Task 1: Model catatan dan penyimpanan (app repo)

**Files:** Create `core/src/main/kotlin/app/belajaryuk/core/Notes.kt`, `app/src/main/kotlin/app/belajaryuk/android/data/NoteStore.kt`, `NoteJson.kt`; tests di `core` dan `app`.

**Interfaces (Produces):**
- `enum class BlockKind { TEXT, STICKY, IMAGE, STROKE, TOPIC }`
- `data class Block(id: String, kind: BlockKind, x: Float, y: Float, w: Float, h: Float, text: String = "", image: String? = null, points: List<Float> = emptyList(), updatedAt: Long, deleted: Boolean = false)`
- `data class Note(id: String, title: String, updatedAt: Long, blocks: List<Block>, deleted: Boolean = false)`
- `fun mergeNote(local: Note, remote: Note): Note`
- `fun Note.put(block: Block, now: Long): Note`, `fun Note.remove(blockId: String, now: Long): Note`
- `class NoteHistory(initial: Note) { val current: Note; fun apply(next: Note); fun undo(now: Long): Note; fun redo(now: Long): Note; val canUndo: Boolean; val canRedo: Boolean }`. Undo dan redo menaikkan `updatedAt` blok yang berubah (blok yang baru ditambah menjadi tombstone) supaya sinkron ikut.
- `data class ScanItem(text: String, box: List<Float>?)`, `ScanTopic(name: String, items: List<ScanItem>)`, `Scan(title: String, topics: List<ScanTopic>)`
- `fun noteFromScan(scan: Scan, noteId: String, now: Long, newId: () -> String, imageFor: (List<Float>) -> String?): Note`: tiap topik satu bingkai `TOPIC` (teksnya nama topik), kolom berdampingan tanpa tumpang tindih; item berteks jadi blok `TEXT`, item berkotak jadi blok `IMAGE` bila `imageFor` memberi id.
- `object NoteJson { fun encode(note: Note): JSONObject; fun decode(json: JSONObject): Note?; fun decodeScan(json: JSONObject): Scan? }` (data rusak memberi `null`, bukan crash)
- `data class StoredNote(note: Note, ownerId: String?, dirty: Boolean)`
- `class NoteStore(dir: File) { fun list(ownerId: String?): List<StoredNote>; fun dirty(ownerId: String): List<StoredNote>; fun get(id: String): StoredNote?; fun save(note: Note, ownerId: String?, dirty: Boolean = true); fun adopt(ownerId: String); fun wipe(ownerId: String); val imageDir: File }`: tulis ke `.part` lalu rename. `list` menyertakan catatan milik `ownerId` dan yang tanpa pemilik, menyembunyikan yang `deleted`; `dirty` menyertakan yang `deleted`.

- [ ] Uji gagal dulu: gabung (dua sisi, seri, tombstone tidak hidup lagi), put/remove, undo/redo (termasuk tombstone untuk blok baru), `noteFromScan` (kolom tidak tumpang tindih, topik kosong, `imageFor` null), JSON bolak-balik dan data rusak, `NoteStore` (simpan, baca instance baru, adopt, wipe, berkas rusak dilewati).
- [ ] Implementasi, jalankan `./gradlew :core:test :app:testDebugUnitTest -q`, commit.

### Task 2: Server (repo `Belajar-Yuk-Backend`)

**Files:** `package.json`, `tsconfig.json`, `src/{config,db,http,auth,google,mail,sync,images,analyses,llm,server}.ts`, `test/*.test.ts`, `Dockerfile`, `.env.example`, `.gitignore`, `README.md`, `LICENSE` (GPL-3.0-only).

**Interfaces (Produces):** API di bagian Kontrak. Env: `PORT` (8080), `PUBLIC_URL` (`http://localhost:8080`), `DATA_DIR` (`./data`), `LLM_BASE_URL`, `LLM_MODEL`, `LLM_API_KEY`, `LLM_FAKE` (1 → scan tetap tanpa memanggil model), `SMTP_URL`, `MAIL_FROM`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `QUOTA_PER_DAY` (20), `MAX_IMAGE_BYTES` (4194304).

- Kata sandi: `crypto.argon2` varian argon2id, 8 sampai 128 karakter; 5 gagal per email → kunci 15 menit; batas per IP pada `/auth/*`.
- Token buram acak 32 byte, disimpan sebagai SHA-256; akses 15 menit, refresh 30 hari, diganti tiap dipakai.
- Tautan verifikasi 24 jam, reset 30 menit, sekali pakai.
- Analisis: foto hanya di memori; antrean di proses; pekerjaan yang tertinggal saat server mati ditandai `failed` saat start. Keluaran model divalidasi ketat.
- [ ] Uji gagal dulu (`node --test`): daftar→verifikasi→masuk; refresh ganda mencabut; isolasi antar-akun (catatan, gambar, pekerjaan); aturan gabung sama dengan app; kuota; foto terlalu besar; model yang mengembalikan JSON rusak → `failed`; hapus akun menghapus baris dan berkas; Google dengan endpoint palsu.
- [ ] Implementasi, `npm test` dan `npx tsc --noEmit`, commit.

### Task 3: Kanvas catatan (bagian 2)

**Files:** Create `ui/NotesScreen.kt`, `ui/NoteCanvasScreen.kt`; Modify `ui/FeatureMenus.kt` (`HomeMenuItem.Notes`, ikut flag `pictureNote`), `ui/HomeScreen.kt`, `MainActivity.kt` (`Screen.Notes`, `Screen.Note(id)` tersimpan dan dipulihkan), `strings_notes.xml` dua bahasa.

**Interfaces:** Consumes Task 1. Produces `@Composable fun NotesScreen(ownerId: String?, onOpen: (String) -> Unit, onBack: () -> Unit, inLock: Boolean = false)`, `@Composable fun NoteCanvasScreen(noteId: String, ownerId: String?, onBack: () -> Unit, inLock: Boolean = false)`.

- Geser dan zoom dua jari; pindah dan ubah ukuran blok; ketuk blok teks untuk mengedit; tambah teks dan sticky note; mode coret; hapus blok terpilih; undo, redo; simpan otomatis; daftar catatan: baru, buka, hapus (hapus tidak ada saat `inLock`).
- `inLock = true`: menu pilih-teks dimatikan (`LocalTextToolbar` kosong), tidak ada `Intent`, tautan, `SelectionContainer`, bagikan, atau ekspor.
- [ ] Uji unit untuk logika murni (transformasi layar↔kanvas, hit test) dan menu; bangun; cek di emulator; commit.

### Task 4: Akun, unggah, dan sinkron di app (bagian 3, sisi app)

**Files:** Create `data/ApiClient.kt`, `data/AuthStore.kt`, `data/Sync.kt`, `ui/AccountScreen.kt`; Modify `MainActivity.kt`, `ui/FeatureMenus.kt` (`HomeMenuItem.Account`), `build.gradle.kts` (`BuildConfig.SERVER_URL` dari properti `belajarYuk.serverUrl`; debug bawaan `http://localhost:8080`, release kosong = fitur akun tersembunyi), manifest debug untuk HTTP ke localhost, intent filter `belajaryuk://auth`.

**Interfaces:** Consumes Task 1 dan kontrak. Produces `class Sync(context) { suspend fun run(): SyncResult }` (unggah gambar, `/sync`, unduh gambar; proses foto tertahan: analisis, potong gambar dari `box`, `noteFromScan`, simpan, hapus foto) dan `class AuthStore(context) { val userId: String? }`.

- Daftar (pernyataan 18+, persetujuan bahwa foto dikirim ke server ini dan ke penyedia model AI yang dikonfigurasi, bawaannya DeepSeek di Tiongkok), masuk, lupa kata sandi, Google (hanya bila `/config` `google=true`), keluar (sinkron dulu, lalu hapus salinan lokal akun; peringatkan bila masih ada yang belum tersinkron), hapus akun.
- Tanpa internet: tidak crash, foto dan perubahan menunggu; dicoba lagi saat layar catatan dibuka.
- [ ] Uji unit dengan `com.sun.net.httpserver.HttpServer` lokal: refresh otomatis sekali pada 401, refresh gagal → keluar, sinkron menggabung, analisis gagal mempertahankan foto. Commit.

### Task 5: Catatan dan kamera di sesi terkunci (bagian 4)

**Files:** Modify `lock/LockActivity.kt`, `ui/FeatureMenus.kt` (`LockShortcut.Notes`), `ui/PhotoCaptureScreen.kt` (parameter `inLock`); Create `app/src/test/kotlin/app/belajaryuk/android/lock/NotesIsolationTest.kt`.

- Baris "Catatan" di layar kunci; di dalamnya daftar, kanvas (`inLock = true`), dan "Foto papan".
- `inLock` kamera: tidak pernah meminta izin atau membuka pengaturan; tanpa izin hanya pesan.
- Sinkron jalan bila sudah masuk akun; tanpa akun semua tetap lokal; layar akun tidak bisa dicapai.
- [ ] Uji gagal dulu (pintasan; pemindaian sumber `NotesScreen.kt` dan `NoteCanvasScreen.kt`: tanpa `Intent`, `startActivity`, `openUri`, `LinkAnnotation`, `SelectionContainer`), implementasi, emulator, commit.

### Task 6: Dokumen dan uji ujung ke ujung

- [ ] Server lokal `LLM_FAKE=1`, `adb reverse tcp:8080 tcp:8080`, emulator `BelajarYuk_API_35`: daftar, verifikasi dari log, masuk, foto, catatan muncul, edit, sinkron, sesi terkunci.
- [ ] `uji-hp-asli.md` (baris `F-10` dan seterusnya, `belum`), `rencana-utama.md`, gerbang penuh.
