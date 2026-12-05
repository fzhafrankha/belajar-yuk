# Belajar Yuk! Tahap 1, Bagian 5: Suara — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Selama sesi, pengguna bisa memutar tiga sumber suara dari layar kunci, sendiri-sendiri atau bersamaan, masing-masing dengan volume sendiri: file audio miliknya (dipilih di luar sesi), ambience online (hujan, hutan, kafe), dan noise (brown, pink, white) yang dibuat di HP. Suara tetap jalan saat layar mati, berhenti saat sesi berakhir, dan tidak pernah mulai sendiri.

**Architecture:** Logika murni (generator noise, aturan fokus audio, kurva volume, langkah sesudah error) ada di `:core` dengan tes. Pemutar hidup di dalam `LockService` yang sudah ada, lewat satu pemilik `Sound` di paket baru `app/.../sound/`: dua `ExoPlayer` (file, ambience) dan satu `AudioTrack` (noise) di thread sendiri, dengan satu pemilik fokus audio. Pilihan file memakai pemilih sistem di layar baru app utama, hanya di luar sesi; izin baca URI disimpan dengan `takePersistableUriPermission`. Daftar ambience ada di file data `app/src/main/assets/ambience.json`. Pilihan dan volume disimpan di `Store`; status "sedang diputar" tidak pernah disimpan.

**Tech Stack:** seperti bagian 4, ditambah `androidx.media3:media3-exoplayer` 1.11.1. `android.media.AudioTrack` (PCM float, mono) untuk noise. Pemilih dokumen sistem lewat `ActivityResultContracts.OpenMultipleDocuments` dan `OpenDocumentTree` (sudah ada di `activity-compose`).

**Spec:** `docs/superpowers/specs/2026-12-03-belajar-yuk-android-tahap1-design.md` (§4.6; juga §4.2, §5, §7, §8)

**Baca juga:** `docs/superpowers/notes/2026-12-bawaan-bagian-4-5.md`, `docs/superpowers/notes/2026-12-uji-bagian4.md` (cara memeriksa bunyi dengan `dumpsys media.audio_flinger`).

**Di luar bagian ini:** pemutaran di luar sesi (pratinjau), kontrol suara di notifikasi, MediaSession, cache ambience, fade in/out noise, rilis Google Play.

## Keputusan bagian ini

Keputusan pemilik 2026-12-05:

- Izin `WAKE_LOCK` ditambahkan, hanya untuk memutar suara, dan hanya dipegang selama sesuatu benar-benar diputar. Bunyi pergantian fase tidak pernah memegang wake lock.
- Ambience: rekaman CC0 (hujan, hutan, kafe), diunggah ke GitHub Releases repo publik ini, lisensi tiap rekaman diperiksa. Rekaman dicari agen lain dan diunggah pengendali; rencana ini hanya menetapkan file datanya.
- Uji di HP asli sebelum merge. Pengendali mengerjakan pemeriksaan lewat `adb` (Task 8 bagian A), lalu berhenti dan menunggu pemilik untuk pemeriksaan yang butuh tangan, telinga, atau HP kedua (bagian B). **Merge menunggu bagian B.**

Yang saya periksa dari kode dan pustaka saat menulis rencana ini:

- **Jangan Ganggu sudah meloloskan suara media; `Zen.kt` tidak diubah.** Android 8 (API 26-27): `startGlobal` memakai mode prioritas, yang di bawah API 28 tidak punya kategori media dan hanya membisukan media pada "senyap total". Android 9-14: `PRIORITY_CATEGORY_MEDIA` ditambahkan. Android 15+: aturan app memakai `allowMedia(true)`. Batasnya: di Android 15+, bila Jangan Ganggu milik pengguna sendiri yang lebih ketat (senyap total) sedang menyala, aturan yang paling ketat menang dan suara belajar ikut bisu.
- **Manifest gabungan:** `media3-common` dan `media3-exoplayer` 1.11.1 sudah membawa `ACCESS_NETWORK_STATE`, dan `media3-exoplayer` juga membawa `WAKE_LOCK` (dibaca dari `AndroidManifest.xml` di AAR-nya). App tidak menulis `ACCESS_NETWORK_STATE` sendiri. `WAKE_LOCK` tetap ditulis di manifest app supaya keputusan pemilik terlihat.
- **Tanpa jenis service `mediaPlayback`:** `BOOT_COMPLETED` tidak boleh memulai jenis itu di Android 15, dan halaman resmi tidak mewajibkannya untuk fokus audio atau audio latar di service `specialUse`. Perilaku Android 17 dan review Play belum diperiksa (lihat Risiko).
- **YouTube di layar kunci:** `PlayerScreen.kt` tidak meminta fokus audio, dan WebView tidak bisa diandalkan memintanya sendiri. Karena itu membuka pemutar menjeda semua suara sebagai kehilangan fokus permanen (Task 7).

Keputusan saya, semuanya **(usul)** dan bisa dibatalkan pemilik:

1. Suara hanya diputar selama sesi, dari layar kunci. Layar "Suara belajar" di app utama hanya mengatur daftar file; tidak ada pratinjau di luar sesi.
2. Tombol "Suara" di layar kunci membuka panel di dalam layar kunci, seperti browser belajar, dengan tombol "Kembali ke kunci".
3. Folder dibaca tidak rekursif: hanya file `audio/*` langsung di dalamnya, urut nama tanpa membedakan huruf besar, paling banyak `CoreConfig.MAX_FOLDER_TRACKS` = 500. Daftar putar mengikuti urutan pilihan; folder diganti isinya di tempatnya.
4. Paling banyak `CoreConfig.MAX_AUDIO_PICKS` = 20 pilihan (file atau folder). Izin URI yang tidak ada lagi di daftar dilepas saat dihapus dan setiap kali layar "Suara belajar" dibuka.
5. Tombol pemilih nonaktif sejak peringatan 5 menit sampai sesi selesai (`SessionController.lockSettled()`), supaya pengguna tidak dilempar keluar di tengah memilih.
6. "Ulang" berputar Mati → Semua → Satu; bawaannya Semua.
7. Volume awal: file 70, ambience 50, noise 40 (dari 100). Kurva volume kuadrat: `gain = (v/100)²`.
8. Noise bawaan brown; ambience bawaan item pertama di file data.
9. Tiap item ambience juga memuat `license` (harus `CC0-1.0`) dan `source` (halaman asal, `https`). Alamat harus `https`; host tidak dibatasi ke GitHub.
10. Daftar ambience kosong: bagian ambience di panel hanya berisi "Ambience belum tersedia.", tanpa tombol. File `ambience.json` yang rusak dibaca sebagai daftar kosong, tidak membuat crash.
11. Ambience di-stream setiap kali, tanpa cache. Pengulangan membuka file lagi, jadi tiap putaran memakai data lagi, dan bila internet putus di tengah sesi, putaran berikutnya gagal. Gagal memuat → sumber itu dijeda dengan keterangan; mengetuk Putar mencoba lagi. Panel menulis "Memakai internet."
12. `ACCESS_NETWORK_STATE` dari manifest media3 dibiarkan (izin normal, tanpa dialog); kode app tidak memakainya.
13. Ducking diserahkan ke sistem (Android 8+ mengecilkan sendiri); `AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK` tidak menjeda.
14. Fokus ditolak (misalnya saat panggilan) → tidak ada yang diputar, dengan keterangan.
15. Wake lock: `ExoPlayer` dengan `C.WAKE_MODE_LOCAL` untuk file dan `C.WAKE_MODE_NETWORK` untuk ambience (dipegang pustaka hanya saat memutar). Noise memegang `PARTIAL_WAKE_LOCK` sendiri selama diputar, dengan batas waktu = sisa sesi + `CoreConfig.SOUND_WAKE_LOCK_MARGIN_MS`. Selama noise diputar CPU tetap bangun, sehingga bunyi fase ikut tepat waktu; itu efek samping, bukan wake lock untuk bunyi.
16. Suara milik satu sesi (jendela). Sesi yang langsung disusul sesi lain tidak membawa suaranya.
17. Volume disimpan saat slider dilepas; pilihan ambience, noise, dan ulang disimpan saat dipilih.
18. Masalah suara hanya ditulis di panel, tidak di notifikasi. Tidak ada notifikasi kedua.
19. Noise tanpa fade in/out; jeda bisa terdengar "klik".
20. Pengguna yang menjeda satu sumber saat fokus hilang sementara tidak ikut dilanjutkan saat fokus kembali.

## Global Constraints

- `minSdk = 26`, `targetSdk = 36`, `compileSdk` 37.1; `applicationId = "app.belajaryuk.android"`.
- Dependensi baru hanya `androidx.media3:media3-exoplayer:1.11.1`. Izin baru di manifest app hanya `WAKE_LOCK`. Dilarang: jenis service `mediaPlayback`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `MediaSessionService`, service atau notifikasi kedua, izin penyimpanan (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_AUDIO`, `MANAGE_EXTERNAL_STORAGE`), `ACCESS_NETWORK_STATE` yang ditulis sendiri, dan larangan lama (`QUERY_ALL_PACKAGES`, `USE_EXACT_ALARM`, AccessibilityService, SMS, pembaca notifikasi, server, akun, analitik).
- Pemilih file tidak pernah dibuka dari layar kunci, browser, atau pemutar.
- Kode suara ada di `app/src/main/kotlin/app/belajaryuk/android/sound/` dan `lock/SoundPanel.kt`. `LockService` hanya membuat, memeriksa, dan melepas `Sound`. Kegagalan suara tidak boleh melemahkan atau mematikan kunci: setiap error pemutar, `AudioTrack`, query dokumen, dan callback pustaka ditangkap dan hanya menonaktifkan sumber itu. Tidak ada exception yang lolos dari thread noise, tugas executor daftar folder, atau callback listener `ExoPlayer`. Tidak ada panggilan yang memblokir di thread utama (thread itu juga menjalankan `poll()` kunci).
- Tidak ada autoplay: status diputar hanya di memori `Sound`, dan `Sound` hanya dibuat saat pengguna mengetuk kontrol suara.
- Fokus audio dipegang satu `SoundFocus`. `ExoPlayer` dibuat dengan `handleAudioFocus = false` dan `setHandleAudioBecomingNoisy(false)`.
- `:core` tidak mengimpor `android.*`, `androidx.*`, atau pustaka JSON.
- Angka yang bisa disetel ada di `CoreConfig.kt` (hanya Task 1 yang mengubahnya) atau `ambience.json`. Konstanta algoritme noise diberi nama di `Noise.kt`.
- Bahasa: setiap string di `values/` (Inggris) dan `values-in/` (Indonesia); lint gagal bila terjemahan hilang. File string per task: `strings_sound_files.xml` (Task 6), `strings_sound.xml` (Task 7). Nama ambience ada di `ambience.json` dengan kunci `id` dan `en`.
- Layar kunci dan panel suara selalu gelap (`BelajarTheme(dark = true)`). Setiap slider dan tombol punya label untuk TalkBack.
- Penyimpanan: kunci baru `sound` di SharedPreferences `belajaryuk`, dibaca dengan `opt*`; tiap kolom yang hilang atau rusak memakai bawaannya sendiri. Data bagian 4 tetap terbaca. `org.json` hanya `put`, `get*`, `opt*`, `has`, `isNull`, `length`, `keys`.
- Gradle: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && ./gradlew --max-workers=2 ...`. `adb`: `~/Library/Android/sdk/platform-tools/adb`.
- Emulator: hanya `BelajarYuk_API_35` dan `BelajarYuk_API_26`, satu pada satu waktu, `./gradlew --stop` dulu, matikan sesudahnya. **Jangan pernah menyalakan `Pixel_API_35`.** HP asli tersambung: setiap `adb` memakai `-s <serial>`, dan setiap Gradle yang menyentuh perangkat memakai `ANDROID_SERIAL=<serial emulator>`.
- Repo publik: berkas yang di-commit tidak memuat path rumah, nama pengguna, email, nomor seri, nama perangkat, kontak, nomor, akun, nama app terpasang, atau keberadaan pemilik. Tentang HP asli hanya boleh ditulis merek dan versi Android.
- Cabang `tahap1-bagian5`. Pesan commit diakhiri `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Jangan push tanpa diminta.

## Kerja paralel

| Gelombang | Task | Butuh |
|---|---|---|
| 1 | 1, 2 | — |
| 2 | 3, 4 | 3 butuh 1; 4 butuh 1 dan 2 |
| 3 | 5, 6 | 5 butuh 1-4; 6 butuh 1, 3, 4 |
| 4 | 7 | 5 (boleh bersamaan dengan 6) |
| 5 | 8 | semua |

- Pasangan yang boleh paralel: (1,2), (3,4), (5,6), (6,7). File yang disentuh tiap pasangan tidak bertumpuk.
- Tiap agen paralel bekerja di worktree sendiri (superpowers:using-git-worktrees) dan digabung ke `tahap1-bagian5` menurut nomor task.
- RAM 8 GB: paling banyak dua implementer dan dua Gradle bersamaan, masing-masing `--max-workers=2`.
- Task 1-7 hanya menjalankan tes JVM, lint, dan build. Semua langkah perangkat ada di Task 8, berurutan.

## Review Focus

1. **Error di kode suara mematikan proses, dan kunci ikut mati.** Exception di thread noise, di tugas executor daftar folder, di listener `ExoPlayer`, atau dari konstruktor `AudioTrack` harus tertangkap; sumber itu saja yang berhenti dengan keterangan. Task 4 (`brokenFolderGivesNoTracks`, `noiseBufferNeverBelowMinimum`), Task 5 (aturan "tidak pernah melempar"), Task 8 (file dihapus di tengah putar, lalu Berikutnya: tidak crash).
2. **Suara terus jalan sesudah sesi berakhir, sesudah berhenti lebih awal, saat sesi berikutnya langsung mulai, atau mulai sendiri sesudah restart.** Task 1 (`freshBoardPlaysNothing`), Task 3 (`storedSoundNeverPlays`), Task 5 (`SoundLifeTest`, pemeriksaan di awal `heartbeat()` dan di `onStartCommand`), Task 8 (reboot, akhir sesi, wake lock).
3. **File atau folder yang dihapus, dipindah, atau izinnya dicabut.** Tidak crash; file rusak dilewati, semua rusak → keterangan. Task 1 (`skipAfterErrorStopsOnceAllFailed`), Task 4 (`folderTracksKeepsOnlyAudio`), Task 6 (`grantsToReleaseDropsOldOnes`), Task 8.
4. **Panggilan masuk, video YouTube di layar kunci, earphone dicabut.** Jeda; lanjut hanya sesudah kehilangan fokus sementara. Task 1 (`transientLossResumes`, `permanentLossNeverResumes`, `noisyPausesWithoutResume`), Task 4 (`focusCodesMap`), Task 7 (pemutar menjeda semua), Task 8.
5. **Offline, daftar ambience kosong, atau `ambience.json` rusak.** Tidak crash, keterangan jelas. Task 2 (`brokenFileGivesEmptyList`, `shippedAmbienceIsValid`), Task 8 (mode pesawat).

## Struktur berkas

```
core/src/main/kotlin/app/belajaryuk/core/
  Noise.kt  SoundRules.kt  (baru)   CoreConfig.kt (diubah)                    Task 1
app/src/main/assets/ambience.json   (baru)                                    Task 2
gradle/libs.versions.toml  app/build.gradle.kts  app/src/main/AndroidManifest.xml   Task 2
app/src/main/kotlin/app/belajaryuk/android/
  sound/    AmbienceData.kt (baru)                                            Task 2
  data/     Models.kt  Codec.kt  Store.kt                                     Task 3
  sound/    SoundFocus.kt  NoisePlayer.kt  StreamPlayer.kt  Documents.kt (baru)   Task 4
  sound/    Sound.kt (baru);  lock/LockService.kt                             Task 5
  sound/    Picks.kt (baru);  ui/SoundScreen.kt (baru), ui/HomeScreen.kt, MainActivity.kt   Task 6
  lock/     SoundPanel.kt (baru), LockActivity.kt                             Task 7
app/src/main/res/values{,-in}/  strings_sound_files.xml (6)  strings_sound.xml (7)
```

---

### Task 1: Core: noise, aturan suara, angka konfigurasi

**Files:** Create `core/src/main/kotlin/app/belajaryuk/core/Noise.kt`, `core/.../SoundRules.kt`; Modify `core/.../CoreConfig.kt`; Test `core/src/test/kotlin/app/belajaryuk/core/NoiseTest.kt`, `core/.../SoundRulesTest.kt`

**Interfaces:**
- Consumes: —
- Produces:

```kotlin
// Noise.kt
enum class NoiseColor { BROWN, PINK, WHITE }
/** Mono samples in -1..1 at about the same loudness for every color; the same seed gives the same samples. */
class NoiseGenerator(val color: NoiseColor, seed: Long) {
    fun fill(out: FloatArray)                       // fills every slot
}
// SoundRules.kt
enum class SoundSource { FILES, AMBIENCE, NOISE }
enum class RepeatMode { OFF, ALL, ONE }
enum class FocusChange { GAIN, LOSS, LOSS_TRANSIENT, BECOMING_NOISY }
data class AudioPick(val uri: String, val folder: Boolean)
data class SoundBoard(val playing: Set<SoundSource> = emptySet(), val resumeOnGain: Set<SoundSource> = emptySet()) {
    fun play(source: SoundSource): SoundBoard
    fun pause(source: SoundSource): SoundBoard      // also leaves resumeOnGain
    fun on(change: FocusChange): SoundBoard
    val holdsFocus: Boolean                         // playing or resumeOnGain not empty
}
fun volumeGain(volume: Int): Float                  // (volume.coerceIn(0, 100) / 100f)²
fun RepeatMode.next(): RepeatMode                   // OFF → ALL → ONE → OFF
/** [failuresInRow] counts this failure; true = try the next track, false = give up on files. */
fun skipAfterError(failuresInRow: Int, tracks: Int): Boolean   // failuresInRow < tracks
CoreConfig.DEFAULT_FILE_VOLUME = 70          // usul
CoreConfig.DEFAULT_AMBIENCE_VOLUME = 50      // usul
CoreConfig.DEFAULT_NOISE_VOLUME = 40         // usul
CoreConfig.NOISE_SAMPLE_RATE = 44_100
CoreConfig.NOISE_CHUNK_MS = 100              // samples generated per write
CoreConfig.NOISE_BUFFER_MS = 400             // AudioTrack buffer, at least the platform minimum
CoreConfig.SOUND_WAKE_LOCK_MARGIN_MS = 60_000L
CoreConfig.MAX_AUDIO_PICKS = 20              // usul
CoreConfig.MAX_FOLDER_TRACKS = 500           // usul
```

`SoundBoard.on`: `GAIN` → `playing + resumeOnGain`, `resumeOnGain` kosong; `LOSS_TRANSIENT` → `resumeOnGain + playing`, `playing` kosong; `LOSS` dan `BECOMING_NOISY` → keduanya kosong.

Generator (bukan nilai yang bisa disetel; konstanta bernama di `Noise.kt`). `w` = `random.nextFloat() * 2 - 1` dari `kotlin.random.Random(seed)`; hasil akhir di-*clamp* ke -1..1:

```text
WHITE:  w * 0.35
PINK:   (Paul Kellet) b0..b5 dengan kutub 0.99886, 0.99332, 0.96900, 0.86650, 0.55000, -0.7616
        dan bobot 0.0555179, 0.0750759, 0.1538520, 0.3104856, 0.5329522, -0.0168980:
        bi = kutub_i * bi + w * bobot_i;  out = (b0+..+b5 + b6 + w * 0.5362) * 0.11;  b6 = w * 0.115926
BROWN:  b = (b + 0.02 * w) / 1.02;  out = b * 3.5        (integrator bocor: tidak bisa melayang)
```

Dengan skala ini RMS ketiga warna sekitar 0,2 (diukur pada 120 detik: white 0,202, pink 0,194, brown 0,201; brown sesekali sampai 1,06 sebelum clamp).

- [ ] **Step 1: Tulis tes.** `NoiseTest` menjalankan tiap warna 10 menit pada `NOISE_SAMPLE_RATE` dalam potongan `FloatArray(4410)`, seed 1.

```kotlin
@Test fun everyColorStaysInRangeForTenMinutes()   // semua |x| <= 1f; porsi |x| == 1f < 1e-4
@Test fun noColorDrifts()                          // rata-rata tiap blok 1 detik: |mean| < 0.1
@Test fun colorsAreAboutEquallyLoud()              // RMS keseluruhan tiap warna di 0.15..0.25
@Test fun colorsHaveTheirShape() {
    // korelasi lag-1: white |r1| < 0.02; pink 0.7..0.9; brown > 0.95
}
@Test fun sameSeedSameSamples()                    // dua generator BROWN seed 7 → isi sama; seed 8 → beda
```

`SoundRulesTest`:

```kotlin
@Test fun freshBoardPlaysNothing() = assertEquals(emptySet(), SoundBoard().playing)   // tanpa autoplay
@Test fun transientLossResumes() {
    val b = SoundBoard().play(FILES).play(NOISE).on(LOSS_TRANSIENT)
    assertEquals(emptySet(), b.playing); assertTrue(b.holdsFocus)
    assertEquals(setOf(FILES, NOISE), b.on(GAIN).playing)
}
@Test fun permanentLossNeverResumes()   // play(FILES).on(LOSS).on(GAIN).playing kosong; holdsFocus false
@Test fun noisyPausesWithoutResume()    // play(AMBIENCE).on(BECOMING_NOISY).on(GAIN).playing kosong
@Test fun pauseDuringTransientLossIsKept()  // play(FILES).play(NOISE).on(LOSS_TRANSIENT).pause(NOISE).on(GAIN).playing == {FILES}
@Test fun volumeCurve()                 // 0 → 0f, 50 → 0.25f, 100 → 1f, 150 → 1f, -5 → 0f
@Test fun repeatCycles()                // OFF.next() == ALL, ALL.next() == ONE, ONE.next() == OFF
@Test fun skipAfterErrorStopsOnceAllFailed() {
    assertTrue(skipAfterError(1, 3)); assertTrue(skipAfterError(2, 3))
    assertFalse(skipAfterError(3, 3)); assertFalse(skipAfterError(1, 1)); assertFalse(skipAfterError(1, 0))
}
```

- [ ] **Step 2:** `./gradlew --max-workers=2 :core:test` — Expected: FAIL (kompilasi).
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew --max-workers=2 :core:test` — Expected: PASS, tes lama tetap lulus.
- [ ] **Step 5:** Commit `feat(core): noise generators and sound rules`

---

### Task 2: Data ambience, Media3, dan manifest

**Files:** Create `app/src/main/assets/ambience.json`, `app/src/main/kotlin/app/belajaryuk/android/sound/AmbienceData.kt`; Modify `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`; Test `app/src/test/kotlin/app/belajaryuk/android/sound/AmbienceDataTest.kt`, `app/src/test/kotlin/app/belajaryuk/android/ManifestTest.kt`

**Interfaces:**
- Consumes: `Bilingual` (core, sudah ada).
- Produces:

```kotlin
data class Ambience(val id: String, val name: Bilingual, val url: String, val license: String, val source: String)
fun parseAmbience(json: String): List<Ambience>      // IllegalArgumentException berisi semua masalah
/** Never throws: a broken file is an empty list, so sound trouble never reaches the lock. */
fun ambienceOrEmpty(json: String?): List<Ambience>
fun loadAmbience(context: Context): List<Ambience>   // aset "ambience.json", dibaca sekali per proses
// libs.versions.toml: media3 = "1.11.1"; media3-exoplayer = androidx.media3:media3-exoplayer
```

Bentuk file. Pengendali mengisi `items` sesudah rekaman diunggah; sampai itu file dikirim dengan `"items": []`:

```json
{ "version": 1,
  "items": [ { "id": "rain", "name": { "id": "Hujan", "en": "Rain" },
               "url": "https://github.com/<pemilik>/<repo>/releases/download/<tag>/rain.ogg",
               "license": "CC0-1.0", "source": "https://<halaman asal rekaman>" } ] }
```

Aturan `parseAmbience` (tipe dibaca ketat seperti `Codec`): `version == 1`; `items` larik; id tidak kosong, hanya `[a-z_]`, tidak ganda; nama tidak kosong di kedua bahasa; `url` dan `source` diawali `https://` dan punya host (`java.net.URI`); `license == "CC0-1.0"`. Id yang dipakai: `rain`, `forest`, `cafe`.

Manifest: tambahkan `<uses-permission android:name="android.permission.WAKE_LOCK" />` dengan komentar "Only while study sound plays; never for the phase tone." `LockService` tetap `specialUse` saja.

- [ ] **Step 1: Tulis tes.** `AmbienceDataTest` membaca `File("src/main/assets/ambience.json")`.

```kotlin
@Test fun shippedAmbienceIsValid()     // parseAmbience lolos; boleh kosong; bila ada isi: id unik dari {rain, forest, cafe}
@Test fun goodItemParses()             // satu item lengkap → Ambience(...) dengan nama id/en yang benar
@Test fun brokenAmbienceIsRefused() {
    // masing-masing → IllegalArgumentException: "{}", version 2, url "http://…", url "https://",
    // nama "en" hilang, license "CC-BY-4.0", id ganda, id "Rain", "url": 5
}
@Test fun brokenFileGivesEmptyList()   // ambienceOrEmpty(null), ("x"), (version 2) → emptyList(), tidak melempar
```

`ManifestTest` membaca `File("src/main/AndroidManifest.xml").readText()`:

```kotlin
@Test fun soundAddsOnlyTheWakeLock() {
    assertTrue("android.permission.WAKE_LOCK" in manifest)
    for (banned in listOf("mediaPlayback", "FOREGROUND_SERVICE_MEDIA_PLAYBACK", "ACCESS_NETWORK_STATE",
        "READ_EXTERNAL_STORAGE", "READ_MEDIA_AUDIO", "MANAGE_EXTERNAL_STORAGE", "MediaSessionService"))
        assertFalse(banned in manifest, banned)
}
```

- [ ] **Step 2:** `./gradlew --max-workers=2 :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi, dependensi, manifest.
- [ ] **Step 4:** `./gradlew --max-workers=2 :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 5: Izin gabungan.** `~/Library/Android/sdk/build-tools/36.0.0/aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk` — Expected tepat 13 baris sesudah `package:`: sembilan izin lama (`PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `ACCESS_NOTIFICATION_POLICY`, `SCHEDULE_EXACT_ALARM`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `INTERNET`), `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, serta `permission:` dan `uses-permission:` `app.belajaryuk.android.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. Izin lain muncul → berhenti dan laporkan ke pengendali. Daftar ini disalin ke hasil uji di Task 8.
- [ ] **Step 6:** Commit `feat(app): ambience data file and Media3`

---

### Task 3: Simpan pilihan suara

**Files:** Modify `app/.../data/Models.kt`, `data/Codec.kt`, `data/Store.kt`; Test `app/src/test/.../data/CodecTest.kt`

**Interfaces:**
- Consumes: `NoiseColor`, `RepeatMode`, `AudioPick`, `CoreConfig.DEFAULT_*_VOLUME`, `MAX_AUDIO_PICKS` (Task 1).
- Produces:

```kotlin
data class SoundSettings(
    val fileVolume: Int = CoreConfig.DEFAULT_FILE_VOLUME,
    val ambienceVolume: Int = CoreConfig.DEFAULT_AMBIENCE_VOLUME,
    val noiseVolume: Int = CoreConfig.DEFAULT_NOISE_VOLUME,
    val ambience: String? = null,                  // id di ambience.json; null = item pertama
    val noise: NoiseColor = NoiseColor.BROWN,
    val repeat: RepeatMode = RepeatMode.ALL,
    val picks: List<AudioPick> = emptyList(),
)
Codec.encodeSound(s: SoundSettings): String
Codec.decodeSound(json: String?): SoundSettings      // tiap kolom hilang atau rusak → bawaannya sendiri; tidak pernah melempar
Store.sound: SoundSettings                            // kunci "sound", apply()
```

JSON: `{"fileVolume":70,"ambienceVolume":50,"noiseVolume":40,"ambience":"rain","noise":"BROWN","repeat":"ALL","picks":[{"uri":"content://…","folder":true}]}`. Volume dipaksa ke 0..100. Pilihan tanpa `uri` teks atau tanpa `folder` boolean dilewati sendiri; `uri` ganda disimpan sekali (yang pertama); lebih dari `MAX_AUDIO_PICKS` dipotong.

- [ ] **Step 1: Tulis tes**

```kotlin
@Test fun soundRoundTrip()                 // semua kolom bukan bawaan, dua pilihan (file dan folder)
@Test fun brokenSoundFieldsTakeDefaults() {
    // "fileVolume":"x" → 70; 150 → 100; -5 → 0; "noise":"PURPLE" → BROWN; "repeat":3 → ALL;
    // picks: [{"folder":true}, {"uri":"a","folder":false}, {"uri":"a","folder":true}, 5] → [AudioPick("a", false)]
    // 25 pilihan berbeda → 20 pertama; decodeSound(null) dan ("x") == SoundSettings()
}
@Test fun storedSoundNeverPlays() {
    // Kunci JSON hasil encodeSound tepat {fileVolume, ambienceVolume, noiseVolume, ambience, noise, repeat, picks}
    // (ambience ditiadakan bila null). decodeSound dengan tambahan "playing":["NOISE"] == tanpa kunci itu.
}
@Test fun part4DataStillDecodes()          // JSON jadwal, sesi, pengaturan bagian 4 tetap terbaca sama
```

- [ ] **Step 2:** `./gradlew --max-workers=2 :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew --max-workers=2 :core:test :app:testDebugUnitTest :app:assembleDebug` — Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): store sound choices, never what is playing`

---

### Task 4: Pemutar, fokus audio, dan pembaca dokumen

**Files:** Create `app/.../sound/SoundFocus.kt`, `sound/NoisePlayer.kt`, `sound/StreamPlayer.kt`, `sound/Documents.kt`; Test `app/src/test/.../sound/SoundFocusTest.kt`, `sound/NoiseBufferTest.kt`, `sound/DocumentsTest.kt`

**Interfaces:**
- Consumes: Task 1 (`NoiseGenerator`, `NoiseColor`, `FocusChange`, `RepeatMode`, `AudioPick`, `CoreConfig.NOISE_*`, `MAX_FOLDER_TRACKS`, `SOUND_WAKE_LOCK_MARGIN_MS`); Task 2 (Media3).
- Produces:

```kotlin
// SoundFocus.kt — the one owner of audio focus and of the "becoming noisy" receiver
internal fun focusChangeOf(code: Int): FocusChange?   // GAIN, LOSS, LOSS_TRANSIENT; CAN_DUCK dan lainnya → null
class SoundFocus(context: Context, handler: Handler, onChange: (FocusChange) -> Unit) {
    fun request(): Boolean      // true bila diberikan; mendaftarkan penerima ACTION_AUDIO_BECOMING_NOISY
    val granted: Boolean        // fokus sedang dipegang (lihat Task 5)
    fun abandon()               // melepas fokus dan penerima; aman dipanggil berulang
}
// NoisePlayer.kt
internal fun noiseBufferBytes(minBufferBytes: Int, sampleRate: Int, bufferMs: Int): Int  // max(min, rate*ms/1000*4)
class NoisePlayer(context: Context, onFailure: () -> Unit) {
    fun play(color: NoiseColor, gain: Float, wakeFor: Duration)
    fun setGain(gain: Float)
    fun pause()
    fun release()
}
// StreamPlayer.kt — one ExoPlayer, no focus, no noisy handling
class StreamPlayer(context: Context, wakeMode: Int, onError: () -> Unit, onPlaying: () -> Unit) {
    fun setItems(uris: List<String>, repeat: RepeatMode)
    fun play(); fun pause(); fun next(); fun retryNext()
    fun setRepeat(mode: RepeatMode); fun setGain(gain: Float)
    val index: Int
    fun release()
}
// Documents.kt — shared by Sound (Task 5) and the sound screen (Task 6)
data class DocEntry(val uri: String, val name: String, val mime: String?)
data class Track(val uri: String, val title: String)
internal fun folderTracks(entries: List<DocEntry>, limit: Int): List<Track>
fun displayName(context: Context, uri: String): String?          // null bila tidak terbaca; tidak pernah melempar
fun folderEntries(context: Context, treeUri: String): List<DocEntry>?  // null bila tidak terbaca; tidak pernah melempar
fun playlist(context: Context, picks: List<AudioPick>): List<Track>   // urutan pilihan; yang tidak terbaca dilewati; tidak pernah melempar
```

- `SoundFocus`: satu `AudioFocusRequest` (`AUDIOFOCUS_GAIN`, `USAGE_MEDIA`, `CONTENT_TYPE_MUSIC`, `setWillPauseWhenDucked(false)`, `setAcceptsDelayedFocusGain(false)`, listener di `handler`). Penerima noisy didaftarkan seperti penerima paket di `LockService` (`RECEIVER_NOT_EXPORTED` di API 33+). `onChange` dibungkus `try/catch (RuntimeException)`.
- `NoisePlayer`: `AudioTrack.Builder` dengan atribut yang sama, `ENCODING_PCM_FLOAT`, mono, `NOISE_SAMPLE_RATE`, `MODE_STREAM`, buffer `noiseBufferBytes(getMinBufferSize(...), ...)`; `getMinBufferSize` negatif atau `state != STATE_INITIALIZED` → `onFailure`. Satu thread daemon memiliki `AudioTrack`: membuat, mengisi potongan `NOISE_CHUNK_MS` dengan `NoiseGenerator(color, System.nanoTime())`, `write(..., WRITE_BLOCKING)`, dan melepasnya di `finally`. Seluruh isi thread dibungkus `try/catch (Exception)`; error → `onFailure` di-*post* ke thread utama. `pause()` dan `release()` hanya menyetel penanda `@Volatile` dan memanggil `pause()`/`stop()` track supaya `write` berhenti; thread utama tidak pernah `join`. Ganti warna = thread lama berhenti, thread baru mulai. Wake lock `PARTIAL_WAKE_LOCK` tag `belajaryuk:noise`, `setReferenceCounted(false)`, `acquire(wakeFor.toMillis() + SOUND_WAKE_LOCK_MARGIN_MS)` saat `play`, dilepas saat `pause`, `release`, dan gagal.
- `StreamPlayer`: `ExoPlayer.Builder(context).setAudioAttributes(attrs, false).setHandleAudioBecomingNoisy(false).setWakeMode(wakeMode)`. `RepeatMode` dipetakan ke `Player.REPEAT_MODE_*`. Listener: `onPlayerError` → `onError`; `onIsPlayingChanged(true)` → `onPlaying`; keduanya dibungkus `try/catch (RuntimeException)`. `retryNext()` pindah ke butir berikutnya (melingkar), `prepare()`, `play()`. API Media3 yang bertanda `@UnstableApi` diberi `@OptIn(UnstableApi::class)` sesempit mungkin; lint tetap 0 error. Semua dipanggil di thread utama.
- `Documents`: query `OpenableColumns.DISPLAY_NAME`; URI folder (tree) lebih dulu diubah dengan `DocumentsContract.buildDocumentUriUsingTree(tree, getTreeDocumentId(tree))`; folder lewat `DocumentsContract.buildChildDocumentsUriUsingTree(tree, getTreeDocumentId(tree))` dengan kolom `COLUMN_DOCUMENT_ID`, `COLUMN_DISPLAY_NAME`, `COLUMN_MIME_TYPE`. `SecurityException`, `IllegalArgumentException`, `IllegalStateException`, dan `FileNotFoundException` ditangkap. `folderTracks`: hanya MIME `audio/*`, urut nama tanpa membedakan huruf besar, paling banyak `limit`. `playlist` memakai `MAX_FOLDER_TRACKS` per folder dan nama tampilan file (atau segmen terakhir URI bila nama tidak terbaca). Fungsi ini membaca disk: hanya dipanggil di luar thread utama.

- [ ] **Step 1: Tulis tes**

```kotlin
@Test fun focusCodesMap() {
    assertEquals(GAIN, focusChangeOf(AudioManager.AUDIOFOCUS_GAIN))
    assertEquals(LOSS, focusChangeOf(AudioManager.AUDIOFOCUS_LOSS))
    assertEquals(LOSS_TRANSIENT, focusChangeOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT))
    assertNull(focusChangeOf(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)); assertNull(focusChangeOf(99))
}
@Test fun noiseBufferNeverBelowMinimum() {
    assertEquals(70_560, noiseBufferBytes(1_000, 44_100, 400))
    assertEquals(100_000, noiseBufferBytes(100_000, 44_100, 400))
}
@Test fun folderTracksKeepsOnlyAudio() {
    // entri: "b.mp3" audio/mpeg, "A.ogg" audio/ogg, "c.jpg" image/jpeg, "d" null, "sub" vnd.android.document/directory
    // → [A.ogg, b.mp3]; dengan limit 1 → [A.ogg]
}
@Test fun brokenFolderGivesNoTracks() = assertEquals(emptyList(), folderTracks(emptyList(), 500))
```

- [ ] **Step 2:** `./gradlew --max-workers=2 :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew --max-workers=2 :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 5:** Commit `feat(app): sound players, audio focus and document reading`

---

### Task 5: Pemilik suara di dalam `LockService`

**Files:** Create `app/.../sound/Sound.kt`; Modify `app/.../lock/LockService.kt`; Test `app/src/test/.../sound/SoundLifeTest.kt`

**Interfaces:**
- Consumes: Task 1 (`SoundBoard`, `SoundSource`, `FocusChange`, `volumeGain`, `RepeatMode.next`, `skipAfterError`); Task 2 (`Ambience`, `loadAmbience`); Task 3 (`SoundSettings`, `Store.sound`); Task 4 (semua); `remaining`, `readClock`, `Window` (sudah ada).
- Produces:

```kotlin
enum class SoundTrouble { NO_FILES, FILES_UNREADABLE, AMBIENCE_FAILED, NOISE_FAILED, FOCUS_REFUSED }
data class SoundView(
    val board: SoundBoard, val settings: SoundSettings, val ambience: List<Ambience>,
    val track: String?, val loadingFiles: Boolean, val trouble: Map<SoundSource, SoundTrouble>,
)
/** Sound belongs to one session window; anything else, no session included, means release. */
internal fun keepSound(owner: Window?, session: Window?): Boolean
/** All public methods run on the main thread and never throw. */
class Sound(context: Context, val window: Window) {
    fun view(): SoundView
    fun play(source: SoundSource)
    fun pause(source: SoundSource)
    fun pauseAll()                                   // seperti FocusChange.LOSS: tidak dilanjutkan
    fun next()
    fun cycleRepeat()
    fun setVolume(source: SoundSource, volume: Int, save: Boolean)
    fun chooseAmbience(id: String)
    fun chooseNoise(color: NoiseColor)
    fun release()                                    // semua pemutar, wake lock, fokus, penerima, executor
}
LockService.sound(): Sound?     // untuk perintah: dibuat untuk sesi yang berjalan pada panggilan pertama; null tanpa service atau sesi
LockService.soundView(): SoundView?  // untuk tampilan: view() bila Sound ada, atau tampilan diam dari Store.sound; tidak pernah membuat Sound
LockService.pauseSound()        // pauseAll() bila ada; tidak pernah membuat Sound
```

Aturan `Sound`:
- Pemutar dibuat malas saat sumbernya pertama kali diputar. `play` membersihkan `trouble` sumber itu. `SoundFocus` mencatat apakah fokus sedang dipegang (`val granted: Boolean`, benar sesudah `request()` berhasil atau `GAIN`, salah sesudah `LOSS`, `LOSS_TRANSIENT`, atau `abandon()`). Setiap `play` saat `!granted` memanggil `request()`, juga selama kehilangan sementara (misalnya HP berdering); ditolak → `FOCUS_REFUSED`, tidak memutar. Diberikan → `board = board.on(GAIN).play(source)`. Sesudah setiap perubahan `board`, pemutar disamakan dengan `board.playing`; `!board.holdsFocus` → `abandon()`.
- Perubahan fokus dan noisy → `board.on(change)` lalu disamakan.
- FILES: daftar dibangun sekali per `Sound` dengan `playlist(...)` di executor satu thread (`loadingFiles = true`), hasilnya di-*post* ke thread utama; tugas executor dibungkus `try/catch (Exception)`. Tanpa pilihan → `NO_FILES`; pilihan ada tetapi daftar kosong → `FILES_UNREADABLE`. Error putar: `failuresInRow++`; `skipAfterError` benar → `retryNext()`, salah → `FILES_UNREADABLE` dan jeda. `onPlaying` mengembalikan `failuresInRow` ke 0. `track` = judul butir `index`.
- AMBIENCE: item `settings.ambience`, atau item pertama bila null atau id tidak dikenal; daftar kosong → tidak ada yang diputar. Error → `AMBIENCE_FAILED` dan jeda. Ganti pilihan saat diputar → pindah stream.
- NOISE: `wakeFor` = `remaining(session.running.timing, readClock(context))` dari sesi tersimpan. Gagal → `NOISE_FAILED` dan jeda.
- Gain tiap sumber = `volumeGain(volume)`. `save = true` dan setiap pilihan menulis `Store.sound`.
- Setiap metode publik dibungkus `try/catch (RuntimeException)`; error → sumber yang bersangkutan dijeda dengan `trouble`, atau, di `release`, diabaikan.

`LockService`: `private var sound: Sound?`. `checkSound()` membaca `Store(this).session` dan memanggil `sound?.release(); sound = null` bila `!keepSound(sound?.window, session?.running?.window)`. Dipanggil **di baris pertama `heartbeat()`, sebelum `return` saat sesi tidak ada**, dan di `onStartCommand` tepat sesudah `SessionController(this).sync()`, karena `stop()` tidak berbuat apa-apa bila ada start lain yang tertunda, sehingga `onDestroy` tidak bisa diandalkan sendiri. `onDestroy` juga melepasnya, paling awal. `onStartCommand` tidak pernah membuat `Sound` (tanpa autoplay sesudah restart atau sticky restart). Bunyi fase (`playTone`) tidak diubah dan tidak memegang wake lock.

- [ ] **Step 1: Tulis tes**

```kotlin
@Test fun sameSessionKeepsSound() = assertTrue(keepSound(w1, w1))
@Test fun nextSessionDropsSound() = assertFalse(keepSound(w1, w2))
@Test fun sessionEndDropsSound() = assertFalse(keepSound(w1, null))
@Test fun noSoundNothingToKeep() = assertFalse(keepSound(null, w1))
```

- [ ] **Step 2:** `./gradlew --max-workers=2 :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew --max-workers=2 :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 5:** Commit `feat(app): play study sound inside the lock service`

---

### Task 6: Layar "Suara belajar" di app utama

**Files:** Create `app/.../sound/Picks.kt`, `app/.../ui/SoundScreen.kt`, `app/src/main/res/values/strings_sound_files.xml`, `values-in/strings_sound_files.xml`; Modify `MainActivity.kt`, `ui/HomeScreen.kt`; Test `app/src/test/.../sound/PicksTest.kt`, `app/src/test/.../ScreenSaveTest.kt`

**Interfaces:**
- Consumes: `AudioPick`, `CoreConfig.MAX_AUDIO_PICKS` (Task 1); `Store.sound` (Task 3); `displayName`, `folderEntries` (Task 4); `SessionController.lockSettled()` (sudah ada).
- Produces:

```kotlin
internal data class PickChange(val picks: List<AudioPick>, val refused: List<AudioPick>)
/** Keeps order; a uri already there is not added again; past [limit] goes to refused. */
internal fun addPicks(current: List<AudioPick>, added: List<AudioPick>, limit: Int): PickChange
/** Persisted grants that no pick uses any more. */
internal fun grantsToRelease(persisted: List<String>, picks: List<AudioPick>): List<String>
Screen.Sound (data object, disimpan sebagai "Sound")
@Composable fun SoundScreen(onBack: () -> Unit)
HomeScreen(..., onSound: () -> Unit)
```

- Peluncur `OpenMultipleDocuments` dengan `arrayOf("audio/*")` dan `OpenDocumentTree`. Hasil: `addPicks` dulu, lalu `takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION)` hanya untuk yang diterima; `SecurityException` → pilihan itu ikut ditolak. Simpan ke `Store.sound`. Ada yang ditolak → pesan jumlahnya, dan bila karena batas, pesan batas.
- Saat layar dibuka (`LaunchedEffect`): `releasePersistableUriPermission` untuk setiap `grantsToRelease(contentResolver.persistedUriPermissions.map { it.uri.toString() }, picks)`. Hapus pilihan → lepas izinnya dan simpan.
- Tiap pilihan: nama (`displayName`, atau `folderEntries` != null untuk folder) dibaca di luar thread utama (`produceState` + `Dispatchers.IO`), awalan "Folder:" untuk folder, dan "Tidak bisa dibuka lagi" bila nama tidak terbaca atau URI tidak ada di `persistedUriPermissions`. Tombol hapus per pilihan dengan `contentDescription` "Hapus %1$s".
- Kedua tombol pemilih `enabled = !lockSettled` (dibaca ulang tiap `SCREEN_REFRESH_MS` seperti `rememberPolled` di Beranda) dengan keterangan bila nonaktif.
- Teks (EN / ID): judul `sound_files_title` "Study sound" / "Suara belajar" (`heading()`); `sound_files_intro` "Choose audio files or a folder here. During a session, play them from the lock screen." / "Pilih file audio atau folder di sini. Saat sesi, putar dari layar kunci."; `sound_pick_files` "Choose files" / "Pilih file"; `sound_pick_folder` "Choose a folder" / "Pilih folder"; `sound_pick_locked` "Files can be chosen again after the session." / "File bisa dipilih lagi sesudah sesi."; `sound_pick_full` "Up to %1$d items. Remove one first." / "Paling banyak %1$d. Hapus satu dulu."; `sound_pick_refused` "%1$d could not be added." / "%1$d tidak bisa ditambahkan."; `sound_pick_unreadable` "Cannot be opened any more" / "Tidak bisa dibuka lagi"; `sound_files_empty` "No files chosen." / "Belum ada file dipilih."
- `MainActivity`: `screenFromSaved` mengenal `Screen.Sound`; `SoundScreen(onBack = { screen = Screen.Home })`. Beranda: `OutlinedButton` "Suara belajar" di bawah tombol kuis.

- [ ] **Step 1: Tulis tes.** `ScreenSaveTest`: tambahkan `Screen.Sound` ke `everyScreenButDoneComesBack`. `PicksTest`:

```kotlin
@Test fun addPicksKeepsOrderAndSkipsDuplicates()  // [a] + [b, a, c] → [a, b, c], refused kosong
@Test fun addPicksRefusesPastTheLimit()           // limit 2: [a] + [b, c] → picks [a, b], refused [c]
@Test fun grantsToReleaseDropsOldOnes()           // persisted [a, x, b], picks [a, b] → [x]
```

- [ ] **Step 2:** `./gradlew --max-workers=2 :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi. Setiap tombol terbaca TalkBack.
- [ ] **Step 4:** `./gradlew --max-workers=2 :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 5:** Commit `feat(app): choose study sound files outside sessions`

---

### Task 7: Panel suara di layar kunci

**Files:** Create `app/.../lock/SoundPanel.kt`, `app/src/main/res/values/strings_sound.xml`, `values-in/strings_sound.xml`; Modify `app/.../lock/LockActivity.kt`

**Interfaces:**
- Consumes: `LockService.sound()`, `LockService.soundView()`, `LockService.pauseSound()`, `Sound`, `SoundView`, `SoundTrouble` (Task 5); `SoundSource`, `NoiseColor`, `RepeatMode` (Task 1); `Ambience`, `Bilingual.pick`, `quiz_content_language` (pilih bahasa nama ambience seperti kuis).
- Produces: `@Composable fun SoundPanel(onClose: () -> Unit)`.

- `LockScreen`: state `sounding: Window?` seperti `browsing`; tombol `FilledTonalButton` "Suara" di atas tombol panggilan darurat; panel menggantikan isi layar kunci selama `sounding == s.running.window`. Back tetap tidak meninggalkan kunci; panel punya tombol "Kembali ke kunci".
- Saat `playing` (pemutar YouTube) diisi: `LockService.pauseSound()` (WebView tidak bisa diandalkan meminta fokus; video menang, suara tidak dilanjutkan).
- Panel membaca `LockService.soundView()` di ticker 1 detik dan langsung sesudah setiap perintah; perintah memakai `LockService.sound()`, jadi `Sound` baru dibuat saat kontrol diketuk. `null` → hanya "Suara belum siap. Coba lagi sebentar." dan tombol kembali.
- Tiga bagian dengan judul `heading()`:
  - **File sendiri:** judul trek ("Diputar: %1$s") atau "Memuat file…"; tombol Putar/Jeda, Berikutnya, Ulang (teks "Ulang: mati/semua/satu").
  - **Ambience:** pilihan per item (`selectable`, `Role.RadioButton`), Putar/Jeda, "Memakai internet."; daftar kosong → "Ambience belum tersedia." saja.
  - **Noise:** pilihan Brown, Pink, White (`Role.RadioButton`), Putar/Jeda.
  - Tiap bagian: `Slider` 0..100 dengan `contentDescription` "Volume %1$s" dan `stateDescription` "%1$d%%"; `onValueChange` → `setVolume(..., save = false)`, `onValueChangeFinished` → `save = true`. Tombol Putar/Jeda punya `contentDescription` "Putar %1$s"/"Jeda %1$s". Keterangan `trouble` dengan `liveRegion = Polite`.
- Teks `trouble` (EN / ID): `NO_FILES` "No files yet. Choose them in the app under Study sound, outside a session." / "Belum ada file. Pilih di app, menu Suara belajar, di luar sesi."; `FILES_UNREADABLE` "The chosen files cannot be opened. Choose them again outside a session." / "File yang dipilih tidak bisa dibuka. Pilih lagi di luar sesi."; `AMBIENCE_FAILED` "Ambience could not load. Check the internet, then try again." / "Ambience tidak bisa dimuat. Periksa internet, lalu coba lagi."; `NOISE_FAILED` "Noise could not start." / "Noise tidak bisa diputar."; `FOCUS_REFUSED` "Another sound is playing, for example a call. Try again later." / "Suara lain sedang diputar, misalnya panggilan. Coba lagi nanti."
- Warna dari `Theme.kt`; tidak ada warna baru.

- [ ] **Step 1:** Tidak ada logika baru yang bisa dites JVM (aturan ada di Task 1 dan 5). Tulis panel dan string.
- [ ] **Step 2:** `./gradlew --max-workers=2 :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error (termasuk `MissingTranslation`).
- [ ] **Step 3:** Commit `feat(app): study sound controls on the lock screen`

---

### Task 8: Verifikasi: build, emulator, HP asli, dan dokumen

**Files:** Create `docs/superpowers/notes/2026-12-uji-bagian5.md`; Modify spec §4.6, `docs/superpowers/rencana-utama.md`

`SERIAL` = serial emulator dari `adb devices`. Setiap `adb` memakai `-s`. Setiap Gradle yang menyentuh perangkat memakai `ANDROID_SERIAL=<serial emulator>`. Nada uji: tiga file WAV 20 detik (440, 550, 660 Hz) yang dibuat dengan modul `wave` Python di scratchpad, di-*push* ke satu folder `Music/belajaryuk-uji/`. Pengecekan bunyi seperti `2026-12-uji-bagian4.md`: `dumpsys media.audio_flinger` (trek milik proses app, aliran 3), `dumpsys audio` (pemain dan tumpukan fokus), `dumpsys power | grep -i belajaryuk` (wake lock), `settings get global zen_mode`.

- [ ] **Step 1:** `./gradlew --max-workers=2 :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` — Expected: BUILD SUCCESSFUL, 0 tes gagal, lint 0 error. Ulangi Step 5 Task 2 (izin gabungan) dan salin daftarnya.
- [ ] **Step 2:** `ANDROID_SERIAL=$SERIAL ./gradlew --max-workers=2 :app:connectedDebugAndroidTest` di `BelajarYuk_API_35`, lalu `BelajarYuk_API_26` — Expected: PASS. **Tidak pernah di HP asli.**
- [ ] **Step 3: Pembaruan di atas data lama** (API 35): APK `main` dari worktree sementara di luar repo, pasang, buat jadwal, mulai sesi; lalu `adb -s $SERIAL install -r` APK cabang. Expected: jadwal dan sesi tetap, kunci jalan, tidak ada trek app, layar "Suara belajar" kosong.
- [ ] **Step 4: Uji jalan API 35** (LULUS/GAGAL/TIDAK DIUJI per butir):
  - Pilih dua file dan folder uji di luar sesi; nama tampil; hapus satu → izinnya hilang dari `persistedUriPermissions` (`dumpsys activity permissions` atau baca ulang layar). Selama peringatan dan sesi, tombol pemilih nonaktif. Layar kunci tidak punya jalan ke pemilih.
  - "Mulai sekarang" 5 menit, Pomodoro 2/1. Panel: file Putar, Berikutnya, Ulang, Jeda; ambience (bila `items` sudah diisi); noise tiap warna; ketiganya bersamaan → tiga trek app, volume berbeda tiap slider.
  - Bunyi fase tetap diputar saat noise jalan.
  - Layar mati (`input keyevent KEYCODE_SLEEP`) 2 menit: trek tetap; wake lock app hanya ada selama sesuatu diputar, hilang sesudah semua dijeda.
  - Jangan Ganggu: `zen_mode` 1, pemain app di `dumpsys audio` tidak dibisukan.
  - Panggilan emulator (`adb emu gsm call <nomor uji>` lalu `gsm cancel`): jeda saat berdering, lanjut sesudahnya. Pemutar YouTube di kunci: semua jeda, tidak lanjut sesudah pemutar ditutup.
  - Ambience dengan mode pesawat: keterangan, tidak crash; pesawat dimatikan, Putar lagi jalan. Byte diterima app (`dumpsys netstats detail`, uid app) sebelum dan sesudah dua putaran: catat apakah file diunduh ulang tiap putaran.
  - File uji dihapus (`adb shell rm`) di tengah putar, lalu Berikutnya: dilewati, lalu keterangan "tidak bisa dibuka"; proses app tetap hidup (`pidof` sama), kunci jalan.
  - Sesi selesai sendiri, dan sesi lain dihentikan lebih awal: tidak ada trek app, tidak ada wake lock app, app tidak ada di tumpukan fokus.
  - `adb reboot` saat noise dan file diputar: kunci kembali, tidak ada trek app sampai Putar diketuk.
  - Sesi berikutnya: volume, pilihan noise dan ambience, dan ulang tetap; tidak ada yang diputar.
  - Bahasa EN dan ID: teks panel; label slider dan tombol di `uiautomator dump` (`content-desc`).
- [ ] **Step 5: Uji jalan API 26:** file, noise, ketiganya bersamaan, Jangan Ganggu (prioritas global) dengan trek tetap jalan, panggilan emulator, akhir sesi melepas semuanya.
- [ ] **Step 6: Dokumen dan commit.** Tulis `2026-12-uji-bagian5.md` (hasil, izin gabungan, ukuran data ambience). Di spec §4.6 tambahkan "Yang diputuskan atau baru diketahui saat bagian 5 dibangun" berisi keputusan pemilik, temuan (Jangan Ganggu, manifest gabungan, YouTube), keputusan 1-20 (tetap bertanda usul), dan batas. Di `rencana-utama.md` tandai bagian 5 "diuji di emulator, menunggu HP asli", dan salin daftar bagian B. Commit `docs: record stage 1 part 5 emulator verification`. Matikan emulator. **Berhenti dan lapor ke pengendali.**
- [ ] **Step 7: HP asli, bagian A: lewat `adb`.** Aturan keras:
  - Hanya `adb -s <serial HP> install -r`. Tidak boleh uninstall, `pm clear`, `connectedDebugAndroidTest`, atau `force-stop` saat sesi pemilik berjalan.
  - Setiap pengaturan dibaca dulu lalu dikembalikan persis: volume media, `zen_mode`, `dumpsys battery unplug`/`reset`, `dumpsys deviceidle force-idle`/`unforce`. Penghemat baterai tidak diubah. Pemilih file sistem tidak dioperasikan lewat `adb` dan tidak pernah difoto atau di-dump (isinya file pribadi): memutar file sendiri di HP asli masuk bagian B. File uji di-*push* ke satu folder dan dihapus sesudahnya.
  - Periksa kunci layar dulu (`dumpsys window | grep -i keyguard`, `dumpsys trust`). Bila HP butuh PIN, bagian A hanya: pasang, lalu bacaan pasif (`audio_flinger`, `dumpsys audio`, `dumpsys power`, `zen_mode`). Memulai sesi, layar mati, pelepasan di akhir sesi, dan reboot pindah ke bagian B (sesudah reboot app baru jalan setelah HP dibuka).
  - Sebelum memulai sesi manual: pastikan tidak ada jadwal pemilik yang mulai dalam lama sesi + 5 menit peringatan. Sesi uji paling lama 5 menit, volume media dikecilkan selama uji.
  - Catatan hanya boleh menyebut merek dan versi Android. Tanpa nomor seri, nama perangkat, akun, atau app terpasang.
  - Bila HP tidak terkunci PIN: data pemilik tetap sesudah `install -r`; sesi 5 menit dengan noise dan ambience; layar mati 3 menit, trek tetap jalan; wake lock app hanya saat diputar; `zen_mode` dan pemain tidak dibisukan; akhir sesi melepas trek, wake lock, dan fokus. Bunyi fase bagian 4 dengan layar mati: `dumpsys battery unplug`, catat jarak jam trek nada dari batas fase, lalu dengan `deviceidle force-idle`; kembalikan keduanya.
  - Tulis hasil ke `2026-12-uji-bagian5.md`, commit `docs: part 5 phone checks over adb`. **Berhenti dan tunggu pemilik.**
- [ ] **Step 8: HP asli, bagian B: dengan pemilik** (telinga atau HP kedua). Merge menunggu bagian ini:
  - [ ] File, ambience, dan tiap warna noise terdengar; keras pelan tiga warna terasa setara; slider mengubah volume; gabungan tidak pecah.
  - [ ] Layar mati 10 menit tanpa charger: suara tidak terputus.
  - [ ] Jangan Ganggu app menyala, juga Jangan Ganggu pabrikan: suara belajar dan bunyi fase terdengar.
  - [ ] Panggilan telepon dan WhatsApp dari HP kedua: suara jeda saat berdering dan lanjut sesudahnya; panggilan terdengar.
  - [ ] Earphone dicabut: suara jeda dan tidak lanjut sendiri.
  - [ ] Video YouTube di layar kunci: suara jeda.
  - [ ] Penghemat baterai pabrikan: suara dan bunyi fase tetap jalan.
  - [ ] Restart HP di tengah sesi (dengan PIN): tidak ada suara sampai Putar diketuk.
  - [ ] TalkBack: label slider, tombol, dan pilihan terbaca.
  - [ ] Bagian 4 yang masih terbuka: bunyi fase terdengar dan ujungnya tidak terpotong; bila tidak terdengar, putuskan pindah ke `STREAM_ALARM`.
  - Hasil ditulis ke `2026-12-uji-bagian5.md` dan `rencana-utama.md`, commit `docs: part 5 phone checks with the owner`. Push dan Pull Request sudah diminta pemilik; merge sesudah bagian ini.

---

## Risiko yang belum terjawab

- Android 17 dan review Google Play untuk audio di service `specialUse` tanpa jenis `mediaPlayback` belum diperiksa. Bila Play menolak, perlu service kedua berjenis `mediaPlayback` yang tidak boleh dimulai dari `BOOT_COMPLETED`.
- Di Android 15+, Jangan Ganggu milik pengguna yang lebih ketat (senyap total) membisukan suara belajar; app tidak bisa mengubahnya.
- Ambience tanpa cache: tiap putaran mengunduh ulang (diukur di Task 8), memakan kuota pelajar, dan putus bila internet hilang di tengah sesi.
- Pemutaran di browser belajar (bukan pemutar YouTube) tidak menjeda suara app bila WebView tidak meminta fokus; dua suara bisa bertumpuk.
- Noise memegang wake lock selama diputar: baterai lebih boros pada sesi panjang.
- Kuota izin URI tersimpan sistem (128 di bawah Android 11, 512 sesudahnya) dibagi dengan semua pilihan; app membatasi 20 dan membersihkan yang yatim.
- Pabrikan yang membatasi audio latar atau mematikan service tetap bisa menghentikan suara; hanya HP asli yang bisa menunjukkan.

## Ditunda (tidak dikerjakan di bagian ini)

- Pratinjau di luar sesi, kontrol di notifikasi, MediaSession, cache ambience, fade noise, folder rekursif.
- Semua butir `2026-12-bawaan-bagian-4-5.md`, kecuali bunyi fase di HP asli (Task 8 bagian B).
