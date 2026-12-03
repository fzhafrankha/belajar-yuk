# Belajar Yuk! Tahap 1, Bagian 1: Fondasi, Uji Coba HP, Logika Inti — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Proyek Android yang bisa dibangun, jawaban lulus/gagal untuk risiko teknis di HP asli, dan logika inti (jadwal, waktu sesi, aturan izin, niat, alamat, YouTube) yang teruji.

**Architecture:** `:core` adalah modul Kotlin/JVM murni tanpa Android, berisi semua aturan, diuji di Mac tanpa emulator. `:app` adalah app Android (Compose), di bagian ini hanya rangka. `:spike` adalah app uji coba buangan, tidak pernah dipakai oleh `:app`.

**Tech Stack:** Kotlin 2.4.21, Android Gradle Plugin 9.3.3 (Kotlin bawaan AGP), Gradle wrapper 9.7.0, JDK 17, Jetpack Compose (BOM 2026.12.00), kotlin-test dengan JUnit Platform.

**Spec:** `docs/superpowers/specs/2026-12-03-belajar-yuk-android-tahap1-design.md` (disetujui 2026-12-03)

## Rencana berikutnya (belum ditulis)

Ditulis setelah hasil Task 2–4 ada, karena hasilnya bisa mengubah desain:

- Bagian 2: mesin sesi dan kunci (jadwal, izin, Jangan Ganggu, restart, berhenti lebih awal, layar, dua bahasa).
- Bagian 3: browser belajar dan YouTube.
- Bagian 4: kuis teknik belajar (termasuk penilaian kuis) dan jeda istirahat di layar.
- Bagian 5: suara.
- Bagian 6: rilis Google Play.

## Global Constraints

- `minSdk = 29` (Android 10), `targetSdk = 36`, `compileSdk = 37`, build tools `36.0.0`.
- `applicationId = "app.belajaryuk.android"`; paket core `app.belajaryuk.core`. Konfirmasi dengan pengguna sebelum rilis Play, karena tidak bisa diganti sesudahnya.
- Nama app: `Belajar Yuk!`. Bahasa bawaan `values/` = Inggris; Indonesia di `values-in/`.
- Dilarang: izin `QUERY_ALL_PACKAGES`, `USE_EXACT_ALARM`, AccessibilityService, SMS, pembaca notifikasi; server, akun, analitik.
- `:core` tidak boleh mengimpor `android.*` atau `androidx.*`.
- Angka yang bisa disetel tinggal di `core/src/main/kotlin/app/belajaryuk/core/CoreConfig.kt`.
- Semua perintah Gradle dijalankan dari akar proyek dengan `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` dan `./gradlew`, bukan `gradle` Homebrew (kecuali membuat wrapper). `java` tidak ada di PATH, dan openjdk bawaan Homebrew adalah 27.
- `adb` tidak ada di PATH: `~/Library/Android/sdk/platform-tools/adb`.
- Mac RAM 8 GB: jangan menyalakan emulator.
- Kombinasi versi: tabel kompatibilitas Kotlin mencantumkan 2.4.20–2.4.21 untuk Gradle ≤ 9.7.0 dan AGP ≤ 9.3.1; AGP 9.3.3 adalah patch di atasnya (belum tercantum). Jangan menaikkan AGP, Kotlin, atau Gradle tanpa memeriksa tabel itu.
- Commit di cabang `tahap1-fondasi`. Pesan commit diakhiri baris `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.

## Review Focus

1. Jadwal melewati tengah malam atau pergantian minggu (Minggu 23.30 selama 60 menit lawan Senin 00.00): terdeteksi bertumpuk, dan sesi tetap aktif sesudah tengah malam. Dipin di Task 5.
2. Sesi yang sudah dihentikan lewat "berhenti lebih awal" tidak boleh dinyalakan lagi oleh alarm penjaga; jadwal yang baru diaktifkan di tengah waktunya tidak boleh langsung mengunci. Task 5.
3. Zona waktu dan DST (pengguna global): jam yang hilang saat DST tidak membuat jadwal terlewat. Task 5.
4. Niat berhuruf Arab dengan harakat, aksen terurai, atau tanda arah tak terlihat: pengetikan ulang yang benar diterima. Task 8.
5. `watch?v=APA_SAJA&list=PLAYLIST_TERDAFTAR`: video sembarang tidak boleh terputar. Task 10.

## Struktur berkas

```
settings.gradle.kts, build.gradle.kts, gradle.properties, .gitignore
gradle/libs.versions.toml
core/build.gradle.kts
core/src/main/kotlin/app/belajaryuk/core/
  CoreConfig.kt  ScheduleRules.kt  SessionClock.kt  Phases.kt
  AppRules.kt    IntentionMatch.kt SiteRules.kt     YouTubeRules.kt
core/src/test/kotlin/app/belajaryuk/core/   (satu berkas tes per berkas di atas)
app/build.gradle.kts, app/src/main/...      (rangka)
spike/build.gradle.kts, spike/src/main/...  (buangan)
docs/superpowers/notes/                     (hasil uji)
```

Urutan: Task 1, lalu 2. Task 3 dan 4 butuh HP asli; kalau HP belum ada, kerjakan Task 5–9 dulu. Task 10 menunggu putusan Task 2.

---

### Task 1: Rangka proyek, toolchain, git

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

**Files:**
- Create: `.gitignore`, `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, wrapper (`gradlew`, `gradle/wrapper/*`)
- Create: `local.properties` (tidak di-commit)
- Create: `core/build.gradle.kts`, `core/src/main/kotlin/app/belajaryuk/core/CoreConfig.kt`, `core/src/test/kotlin/app/belajaryuk/core/CoreConfigTest.kt`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/app/belajaryuk/android/MainActivity.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values-in/strings.xml`

**Interfaces:**
- Produces: modul `:core` dan `:app`; `object CoreConfig { const val WARNING_MINUTES = 5; const val DEFAULT_EXIT_WAIT_SECONDS = 120; const val MIN_DURATION_MINUTES = 1; const val MAX_DURATION_MINUTES = 720 }` (batas durasi 1–720 menit adalah usul).

- [ ] **Step 1: Git dan `.gitignore`**

`.gitignore` memuat: `.superpowers/`, `local.properties`, `.gradle/`, `build/`, `.kotlin/`, `*.apk`, `*.aab`, `*.jks`, `*.keystore`, `.DS_Store`.

```bash
git init -b main
git add .gitignore docs
git commit -m "docs: add stage 1 design and plan"
git switch -c tahap1-fondasi
```

Expected: `git status --short` tidak menampilkan `.superpowers/`.

- [ ] **Step 2: Pasang platform SDK 37 dan build tools 36**

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
~/Library/Android/sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-37.0" "build-tools;36.0.0" "platform-tools"
```

Expected: selesai tanpa error; `ls ~/Library/Android/sdk/platforms` menampilkan `android-37.0`. Bila lisensi diminta, pengguna sendiri yang menyetujuinya (jalankan `sdkmanager --licenses` dengan awalan `!`).

`local.properties`: `sdk.dir=/Users/isal/Library/Android/sdk`

- [ ] **Step 3: Wrapper Gradle 9.7.0**

Buat `settings.gradle.kts` berisi `rootProject.name = "BelajarYuk"` saja, lalu:

```bash
gradle wrapper --gradle-version 9.7.0 --distribution-type bin
```

Expected: `./gradlew --version` menampilkan `Gradle 9.7.0`.

- [ ] **Step 4: Berkas build**

- `settings.gradle.kts`: repositori `google()`, `mavenCentral()`, `gradlePluginPortal()`; `include(":core", ":app")`.
- `gradle/libs.versions.toml`: `agp = "9.3.3"`, `kotlin = "2.4.21"`, `composeBom = "2026.12.00"`, `activityCompose = "1.13.0"`; plugin `com.android.application`, `org.jetbrains.kotlin.jvm`, `org.jetbrains.kotlin.plugin.compose`.
- `build.gradle.kts` akar: ketiga plugin dengan `apply false`. Jangan memakai `org.jetbrains.kotlin.android` (AGP 9 sudah membawa Kotlin).
- `core/build.gradle.kts`: plugin `kotlin.jvm`; `kotlin { jvmToolchain(17) }`; `testImplementation(kotlin("test"))`; `tasks.test { useJUnitPlatform() }`.
- `app/build.gradle.kts`: plugin application dan compose; `namespace = "app.belajaryuk.android"`; angka SDK dari Global Constraints; `buildFeatures { compose = true }`; `implementation(project(":core"))`, Compose BOM, `material3`, `activity-compose`.
- `gradle.properties`: `org.gradle.jvmargs=-Xmx2g`, `android.useAndroidX=true`.
- `MainActivity`: satu `Text(stringResource(R.string.app_name))`. `app_name` = `Belajar Yuk!` di kedua bahasa.

- [ ] **Step 5: Tes pertama (gagal dulu)**

```kotlin
class CoreConfigTest {
    @Test fun specDefaults() {
        assertEquals(5, CoreConfig.WARNING_MINUTES)
        assertEquals(120, CoreConfig.DEFAULT_EXIT_WAIT_SECONDS)
    }
}
```

Run: `./gradlew :core:test` — Expected: FAIL, `Unresolved reference 'CoreConfig'`.

- [ ] **Step 6: Buat `CoreConfig` sesuai blok Interfaces**

- [ ] **Step 7: Verifikasi build**

Run: `./gradlew :core:test :app:assembleDebug`
Expected: `BUILD SUCCESSFUL`, dan `app/build/outputs/apk/debug/app-debug.apk` ada.

- [ ] **Step 8: Commit**

```bash
git add -A && git status --short && git commit -m "chore: scaffold core and app modules"
```

Periksa `git status` sebelum commit: `local.properties` dan `build/` tidak boleh ikut.

---

### Task 2: Baca ketentuan YouTube (risiko 7) — harus sebelum kode YouTube apa pun

**Files:**
- Create: `docs/superpowers/notes/2026-12-youtube-ketentuan.md`

**Interfaces:**
- Produces: satu putusan di baris pertama catatan: `PUTUSAN: A`, `B`, atau `C` (dipakai Task 4 dan 10).
  - A: halaman youtube.com (daftar video, playlist, channel) boleh ditampilkan dan disaring di WebView.
  - B: hanya pemutar sematan resmi yang aman; daftar isi channel/playlist tidak lewat halaman youtube.com.
  - C: pemutaran sematan dengan pembatasan seperti ini pun bermasalah.

- [ ] **Step 1: Baca sumber resmi** — YouTube Terms of Service, YouTube API Services Terms dan Developer Policies, "Required Minimum Functionality" untuk pemutar sematan, parameter pemutar IFrame, dan kebijakan Google Play tentang WebView dan konten pihak ketiga.
- [ ] **Step 2: Tulis catatan** — untuk tiap pertanyaan di bawah, kutip kalimat persisnya beserta URL dan tanggal akses; tulis "tidak disebut" bila memang tidak ada:
  1. Bolehkah app menyembunyikan atau memblokir bagian youtube.com di WebView?
  2. Bolehkah kontrol, tautan, atau video terkait di pemutar sematan dicegah atau ditutupi?
  3. Apa syarat referer/identitas app untuk pemutar sematan?
  4. Apakah oEmbed boleh dipakai untuk memeriksa pemilik video, dan adakah batas permintaan (risiko 6)?
- [ ] **Step 3: Tetapkan putusan.** Bila B atau C: berhenti, sampaikan ke pengguna apa yang berubah pada spec §4.3, dan minta keputusannya sebelum Task 4 dan 10.
- [ ] **Step 4: Commit** `docs: record YouTube terms review`

---

### Task 3: Uji coba kunci di HP asli (risiko 1, 2, 3, 4)

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

Kode buangan: tanpa tes otomatis, tanpa dipakai ulang oleh `:app`.

**Prasyarat:** HP Android asli dengan USB debugging aktif; untuk risiko 1, orang atau HP kedua untuk menelepon lewat WhatsApp.

**Files:**
- Create: `spike/build.gradle.kts` (`applicationId = "app.belajaryuk.spike"`, angka SDK sama), `spike/src/main/AndroidManifest.xml`, `spike/src/main/kotlin/app/belajaryuk/spike/{SpikeActivity,LockService,AlarmReceiver}.kt`
- Modify: `settings.gradle.kts` (tambah `:spike`)
- Create: `docs/superpowers/notes/2026-12-uji-hp.md`

**Interfaces:**
- Produces: tabel hasil di catatan, satu baris per risiko: HP dan versi Android, LULUS/GAGAL, angka terukur, perubahan desain.

- [ ] **Step 1: Catat HP** — `~/Library/Android/sdk/platform-tools/adb devices` (harus ada satu `device`), lalu `adb shell getprop ro.product.manufacturer`, `ro.product.model`, `ro.build.version.release`.
- [ ] **Step 2: Bangun app uji**
  - Izin di manifest: `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `ACCESS_NOTIFICATION_POLICY`, `SCHEDULE_EXACT_ALARM`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`.
  - `LockService`: foreground service tipe `specialUse` (dengan property `android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE`); membaca `UsageStatsManager.queryEvents` tiap 500 ms; bila app depan bukan app uji, telepon, SMS, kontak, atau WhatsApp: tampilkan overlay dan buka `SpikeActivity`; log `SPIKE blocked pkg=<pkg> delayMs=<now - event.timeStamp>`.
  - `AlarmReceiver`: log `SPIKE alarm kind=<exact|clock> lateMs=<n>` lalu menyalakan `LockService`; mendaftarkan penjaga berikutnya.
  - Tombol di `SpikeActivity`: buka tiap halaman izin; "DND mulai/selesai" (simpan keadaan awal, pasang kebijakan prioritas: panggilan dari siapa pun, alarm, media, penelepon berulang; kembalikan keadaan awal; di Android 15+ pakai `AutomaticZenRule` milik app sendiri, sesuai spec §4.2, dan catat versi Android serta cara yang diuji); "alarm sesi 10 menit lagi"; "penjaga tiap 60 dtk (exact)"; "penjaga (alarm clock)"; "hentikan semua".
- [ ] **Step 3: Pasang** — `./gradlew :spike:installDebug`; pantau `adb logcat -s SPIKE` (sesudah kabel dicabut, baca dengan `adb logcat -d -s SPIKE`). Catat bila Android menolak izin karena "pengaturan terbatas" atau Play Protect (risiko 9).
- [ ] **Step 4: Jalankan uji berikut dan catat**

| Risiko | Langkah | LULUS bila | Bila GAGAL, spec berubah |
|---|---|---|---|
| 1 Panggilan WA | DND mulai, telepon lewat WhatsApp (suara dan video) | HP berdering atau layar panggilan muncul | §5 penyiapan: pandu menambah WhatsApp sebagai pengecualian; uji ulang |
| 1b DND semula | Nyalakan DND manual, lalu DND mulai dan selesai | Keadaan akhir persis seperti semula | §4.2: tulis batasnya |
| 2 Penghemat baterai | Jadwalkan alarm 10 menit, geser app dari daftar terbaru, matikan layar, cabut kabel; ulangi dengan dan tanpa pengecualian baterai | Sesi mulai, telat < 60 dtk | §5: autostart dan pengecualian jadi wajib per merek; pertimbangkan `setAlarmClock` |
| 3 Tombol Stop | Saat kunci jalan, tekan Stop di daftar app aktif; juga "Paksa berhenti" bila masih terjangkau | Kunci kembali ≤ 60 dtk | §4.2 batas: tulis jeda terukur atau bahwa tidak kembali |
| 4 Jeda deteksi | Buka 5 app terblokir, masing-masing 3 kali | Median `delayMs` ≤ 1500 dan tidak ada yang bisa dipakai | §3: tinjau ulang pendekatan bersama pengguna |
| Layar sistem | Buka Pengaturan dan dialog hapus app | Dilempar kembali ke layar kunci | §4.2: tulis layar yang lolos |

- [ ] **Step 5: Commit** `chore: add throwaway lock spike and results`, lalu `adb uninstall app.belajaryuk.spike`.
- [ ] **Step 6: Laporkan** hasil ke pengguna. Satu saja GAGAL pada 3 atau 4 berarti berhenti dan bicarakan sebelum Bagian 2.

---

### Task 4: Uji coba pemutar YouTube (risiko 5, 6, 8)

Hanya bila putusan Task 2 adalah A atau B.

**Files:**
- Create: `spike/src/main/kotlin/app/belajaryuk/spike/PlayerActivity.kt`
- Modify: `spike/src/main/AndroidManifest.xml` (izin `INTERNET`, daftarkan layar), `docs/superpowers/notes/2026-12-uji-hp.md`

- [ ] **Step 1: Buat layar uji** — WebView memuat pemutar IFrame resmi lewat `loadDataWithBaseURL` dengan base URL `https://app.belajaryuk.android`; kolom untuk menempel video ID atau playlist ID; log setiap `onStateChange` dan video ID yang sedang diputar.
- [ ] **Step 2: Uji dan catat**

| Risiko | Langkah | LULUS bila | Bila GAGAL |
|---|---|---|---|
| 5 Referer | Putar 3 video dan 1 playlist | Semua terputar tanpa error 152/153 | §4.3: cara pemutaran dibicarakan ulang |
| 5b Pindah video | Ketuk video terkait, layar akhir, judul, logo | Video ID asing terdeteksi dan dihentikan, tidak keluar ke app YouTube | §4.3: tulis batasnya |
| 6 oEmbed | `curl` endpoint oEmbed untuk 30 video berurutan, jeda 1 dtk | Semua 200 | §4.3: simpan hasil pemilik di HP (cache) |
| 8 Short | Putar ID sebuah Short lewat pemutar; bandingkan data oEmbed (`width`, `height`) dan pemutar dengan video biasa | Ada tanda yang konsisten pada 5 Short dan 5 video | §4.3: batas disampaikan kepada pengguna |

oEmbed: `https://www.youtube.com/oembed?format=json&url=https://www.youtube.com/watch?v=<ID>`

- [ ] **Step 3: Commit** `chore: record YouTube player spike results`

---

### Task 5: Aturan jadwal

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/ScheduleRules.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/ScheduleRulesTest.kt`

**Interfaces:**
- Consumes: `CoreConfig`.
- Produces:

```kotlin
data class ScheduleTime(val id: String, val days: Set<DayOfWeek>, val start: LocalTime,
                        val durationMinutes: Int, val enabled: Boolean = true)
data class Window(val start: Instant, val end: Instant)
fun isValid(s: ScheduleTime): Boolean
fun findConflict(candidate: ScheduleTime, others: List<ScheduleTime>): ScheduleTime?
fun nextStart(s: ScheduleTime, after: Instant, zone: ZoneId): Instant?
fun dueWindow(s: ScheduleTime, now: Instant, zone: ZoneId, notBefore: Instant, handledStart: Instant?): Window?
fun isFrozen(s: ScheduleTime, now: Instant, zone: ZoneId): Boolean
```

Aturan:
- `isValid`: `days` tidak kosong, durasi dalam batas `CoreConfig`.
- `findConflict`: hanya `others` yang aktif dan `id`-nya berbeda (usul: jadwal nonaktif tidak dihitung; pemanggil memeriksa lagi saat mengaktifkan). Interval setengah terbuka dalam menit-minggu (10080, melingkar).
- `nextStart`: tegas sesudah `after`; `null` bila nonaktif; waktu lokal diubah dengan `ZonedDateTime.of` (jam yang hilang karena DST digeser maju).
- `dueWindow`: kejadian dengan `start <= now < start + durasi` (durasi = waktu nyata), termasuk yang mulai kemarin; `null` bila nonaktif, `start < notBefore` (waktu jadwal disimpan atau diaktifkan), atau `start == handledStart` (sesi itu sudah selesai atau dihentikan).
- `isFrozen`: benar dari `WARNING_MINUTES` sebelum mulai sampai akhir jendela; salah bila nonaktif.

- [ ] **Step 1: Tulis tes yang gagal**

```kotlin
class ScheduleRulesTest {
    private val jkt = ZoneId.of("Asia/Jakarta")
    private fun at(s: String, z: ZoneId = jkt): Instant = LocalDateTime.parse(s).atZone(z).toInstant()
    private fun sched(day: DayOfWeek, time: String, min: Int, id: String = "a", on: Boolean = true) =
        ScheduleTime(id, setOf(day), LocalTime.parse(time), min, on)
    private val mon = sched(DayOfWeek.MONDAY, "19:30", 60)   // 2026-12-07 Senin
    private val epoch = Instant.EPOCH

    @Test fun invalidWithoutDaysOrDuration() {
        assertFalse(isValid(mon.copy(days = emptySet())))
        assertFalse(isValid(mon.copy(durationMinutes = 0)))
        assertFalse(isValid(mon.copy(durationMinutes = 721)))
        assertTrue(isValid(mon))
    }
    @Test fun overlapAndAdjacent() {
        assertNotNull(findConflict(sched(DayOfWeek.MONDAY, "20:00", 30, "b"), listOf(mon)))
        assertNull(findConflict(sched(DayOfWeek.MONDAY, "20:30", 30, "b"), listOf(mon)))
        assertNull(findConflict(sched(DayOfWeek.TUESDAY, "19:30", 60, "b"), listOf(mon)))
        assertNull(findConflict(mon, listOf(mon)))
        assertNull(findConflict(sched(DayOfWeek.MONDAY, "20:00", 30, "b"), listOf(mon.copy(enabled = false))))
    }
    @Test fun overlapAcrossWeekWrap() {
        val sun = sched(DayOfWeek.SUNDAY, "23:30", 60)
        val monMidnight = sched(DayOfWeek.MONDAY, "00:00", 30, "b")
        assertNotNull(findConflict(monMidnight, listOf(sun)))
        assertNotNull(findConflict(sun, listOf(monMidnight)))
    }
    @Test fun nextStartIsStrictlyAfter() {
        assertEquals(at("2026-12-07T19:30"), nextStart(mon, at("2026-12-03T10:00"), jkt))
        assertEquals(at("2026-12-14T19:30"), nextStart(mon, at("2026-12-07T19:30"), jkt))
        assertNull(nextStart(mon.copy(enabled = false), at("2026-12-03T10:00"), jkt))
    }
    @Test fun nextStartInDstGapMovesForward() {
        val berlin = ZoneId.of("Europe/Berlin")
        val s = sched(DayOfWeek.SUNDAY, "02:30", 30)
        assertEquals(Instant.parse("2027-03-28T01:30:00Z"), nextStart(s, at("2027-03-27T12:00", berlin), berlin))
    }
    @Test fun lateStartKeepsOriginalEnd() {
        val w = dueWindow(mon, at("2026-12-07T20:00"), jkt, epoch, null)
        assertEquals(Window(at("2026-12-07T19:30"), at("2026-12-07T20:30")), w)
        assertNull(dueWindow(mon, at("2026-12-07T20:30"), jkt, epoch, null))
        assertNull(dueWindow(mon, at("2026-12-07T19:29"), jkt, epoch, null))
    }
    @Test fun dueWindowSurvivesMidnight() {
        val sun = sched(DayOfWeek.SUNDAY, "23:30", 60)
        assertEquals(at("2026-12-06T23:30"), dueWindow(sun, at("2026-12-07T00:10"), jkt, epoch, null)?.start)
    }
    @Test fun handledOrNewlyEnabledDoesNotLock() {
        val now = at("2026-12-07T20:00")
        assertNull(dueWindow(mon, now, jkt, epoch, at("2026-12-07T19:30")))
        assertNull(dueWindow(mon, now, jkt, at("2026-12-07T19:45"), null))
    }
    @Test fun frozenFromWarningUntilEnd() {
        assertFalse(isFrozen(mon, at("2026-12-07T19:24"), jkt))
        assertTrue(isFrozen(mon, at("2026-12-07T19:25"), jkt))
        assertTrue(isFrozen(mon, at("2026-12-07T20:29"), jkt))
        assertFalse(isFrozen(mon, at("2026-12-07T20:30"), jkt))
    }
}
```

- [ ] **Step 2: Jalankan** `./gradlew :core:test` — Expected: FAIL, `Unresolved reference`.
- [ ] **Step 3: Implementasikan** `ScheduleRules.kt` sesuai Interfaces dan Aturan.
- [ ] **Step 4: Jalankan** `./gradlew :core:test` — Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `feat(core): add schedule rules`

---

### Task 6: Waktu sesi dan fase istirahat

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/SessionClock.kt`, `Phases.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/SessionClockTest.kt`, `PhasesTest.kt`

**Interfaces:**
- Produces:

```kotlin
data class ClockReading(val wall: Instant, val elapsedMillis: Long, val bootCount: Int)
data class SessionTiming(val startedAt: ClockReading, val length: Duration)
fun remaining(t: SessionTiming, now: ClockReading): Duration

data class BreakPlan(val studyMinutes: Int, val breakMinutes: Int)   // keduanya >= 1, require()
enum class PhaseKind { STUDY, BREAK }
data class Phase(val kind: PhaseKind, val remaining: Duration)
fun phaseAt(total: Duration, plan: BreakPlan?, elapsed: Duration): Phase?
```

`java.time.Duration`. `remaining`: bila `bootCount` sama, pakai selisih `elapsedMillis`; bila beda, selisih `wall`; hasil dijepit ke `0..length`. `phaseAt`: `null` bila `elapsed >= total`; bergantian belajar lalu istirahat; sisa fase dipotong di akhir sesi; `elapsed` negatif dianggap 0; `plan == null` berarti satu fase belajar.

- [ ] **Step 1: Tulis tes yang gagal**

```kotlin
class SessionClockTest {
    private val t0 = Instant.parse("2026-12-07T12:30:00Z")
    private val timing = SessionTiming(ClockReading(t0, 1_000_000, 7), Duration.ofMinutes(60))
    private fun left(wallSec: Long, elapsedSec: Long, boot: Int) =
        remaining(timing, ClockReading(t0.plusSeconds(wallSec), 1_000_000 + elapsedSec * 1000, boot))

    @Test fun sameBootIgnoresWallClockChanges() {
        assertEquals(Duration.ofMinutes(50), left(wallSec = 7200, elapsedSec = 600, boot = 7))
        assertEquals(Duration.ofMinutes(50), left(wallSec = -7200, elapsedSec = 600, boot = 7))
    }
    @Test fun afterRebootUsesWallClock() {
        assertEquals(Duration.ofMinutes(40), left(wallSec = 1200, elapsedSec = -900, boot = 8))
    }
    @Test fun clampedAtEndsAndBackwardClock() {
        assertEquals(Duration.ZERO, left(wallSec = 3600, elapsedSec = 0, boot = 8))
        assertEquals(Duration.ZERO, left(wallSec = 0, elapsedSec = 4000, boot = 7))
        assertEquals(Duration.ofMinutes(60), left(wallSec = -600, elapsedSec = 0, boot = 8))
    }
}

class PhasesTest {
    private val pomodoro = BreakPlan(25, 5)
    private fun m(n: Long) = Duration.ofMinutes(n)

    @Test fun alternatesInsideTotal() {
        assertEquals(Phase(PhaseKind.STUDY, m(25)), phaseAt(m(60), pomodoro, m(0)))
        assertEquals(Phase(PhaseKind.BREAK, m(5)), phaseAt(m(60), pomodoro, m(25)))
        assertEquals(Phase(PhaseKind.STUDY, m(25)), phaseAt(m(60), pomodoro, m(30)))
        assertEquals(Phase(PhaseKind.BREAK, m(3)), phaseAt(m(60), pomodoro, m(57)))
        assertNull(phaseAt(m(60), pomodoro, m(60)))
    }
    @Test fun truncatedAndNoPlan() {
        assertEquals(Phase(PhaseKind.STUDY, m(10)), phaseAt(m(40), pomodoro, m(30)))
        assertEquals(Phase(PhaseKind.STUDY, m(50)), phaseAt(m(60), null, m(10)))
        assertEquals(Phase(PhaseKind.STUDY, m(25)), phaseAt(m(60), pomodoro, m(-3)))
    }
    @Test fun rejectsZeroLength() {
        assertFailsWith<IllegalArgumentException> { BreakPlan(0, 5) }
        assertFailsWith<IllegalArgumentException> { BreakPlan(25, 0) }
    }
}
```

- [ ] **Step 2: Jalankan** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3: Implementasikan** kedua berkas.
- [ ] **Step 4: Jalankan** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5: Commit** `feat(core): add session clock and phases`

---

### Task 7: Aturan izin app

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/AppRules.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/AppRulesTest.kt`

**Interfaces:**
- Produces:

```kotlin
val WHATSAPP_PACKAGES: Set<String> = setOf("com.whatsapp", "com.whatsapp.w4b")
fun alwaysAllowed(dialer: String?, sms: String?, contacts: String?, messenger: String?, system: Set<String>): Set<String>
data class AllowContext(val ownPackage: String, val alwaysAllowed: Set<String>,
                        val sessionAllowed: Set<String>, val hardBlocked: Set<String>)
enum class AppDecision { ALLOW, BLOCK }
fun decideApp(pkg: String, ctx: AllowContext): AppDecision
```

`messenger == null` berarti `WHATSAPP_PACKAGES`; selain itu hanya `messenger`. `system` diisi lapisan Android (panggilan bawaan, alarm berbunyi, UI sistem). Urutan keputusan: app sendiri, selalu diizinkan, diblokir keras (Pengaturan, pemasang), daftar sesi, selain itu BLOCK.

- [ ] **Step 1: Tulis tes yang gagal**

```kotlin
class AppRulesTest {
    private val ctx = AllowContext(
        ownPackage = "me",
        alwaysAllowed = alwaysAllowed("dial", "sms", "contacts", null, setOf("incall")),
        sessionAllowed = setOf("pdf", "settings"),
        hardBlocked = setOf("settings", "installer"),
    )
    @Test fun alwaysAndSessionAllowed() {
        listOf("me", "dial", "sms", "contacts", "incall", "pdf", "com.whatsapp", "com.whatsapp.w4b")
            .forEach { assertEquals(AppDecision.ALLOW, decideApp(it, ctx), it) }
    }
    @Test fun everythingElseBlocked() {
        listOf("game", "installer", "settings", "com.whatsapp.fake")
            .forEach { assertEquals(AppDecision.BLOCK, decideApp(it, ctx), it) }
    }
    @Test fun swappedMessengerReplacesWhatsApp() {
        val set = alwaysAllowed(null, null, null, "org.signal", emptySet())
        assertEquals(setOf("org.signal"), set)
    }
}
```

- [ ] **Step 2: Jalankan** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3: Implementasikan** `AppRules.kt`.
- [ ] **Step 4: Jalankan** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5: Commit** `feat(core): add app allow rules`

---

### Task 8: Pencocokan niat

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/IntentionMatch.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/IntentionMatchTest.kt`

**Interfaces:**
- Produces: `fun intentionMatches(expected: String, typed: String): Boolean`

Keduanya dinormalkan: NFC, buang karakter format tak terlihat (kategori `Cf`), semua deret spasi Unicode (termasuk spasi tak-putus) jadi satu spasi, pangkas ujung. Banding tanpa membedakan huruf besar-kecil. Niat kosong tidak pernah cocok (lapisan UI mewajibkan niat diisi).

- [ ] **Step 1: Tulis tes yang gagal**

```kotlin
class IntentionMatchTest {
    @Test fun ignoresCaseAndExtraSpaces() {
        assertTrue(intentionMatches("Aku mau paham bab ini.", "  aku  MAU paham bab ini. "))
    }
    @Test fun differentTextFails() {
        assertFalse(intentionMatches("Aku mau paham bab ini.", "aku mau paham bab"))
        assertFalse(intentionMatches("", ""))
        assertFalse(intentionMatches("   ", ""))
    }
    @Test fun composedAndDecomposedAccents() {
        assertTrue(intentionMatches("café", "café"))
    }
    @Test fun arabicHarakatOrderAndDirectionMarks() {
        // ba + shadda + fatha, diketik dengan urutan terbalik, plus tanda arah RTL
        assertTrue(intentionMatches("بَّ", "‏بَّ"))
    }
}
```

- [ ] **Step 2: Jalankan** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3: Implementasikan** dengan `java.text.Normalizer`.
- [ ] **Step 4: Jalankan** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5: Commit** `feat(core): add intention matching`

---

### Task 9: Aturan situs dan pencarian Google

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/SiteRules.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/SiteRulesTest.kt`

**Interfaces:**
- Produces:

```kotlin
fun normalizeDomain(input: String): String?
fun hostAllowed(url: String, domains: Set<String>): Boolean
fun unwrapGoogleRedirect(url: String): String
fun isGoogleSearchPage(url: String): Boolean
fun isSiteAllowed(url: String, domains: Set<String>, googleEnabled: Boolean): Boolean
```

- `normalizeDomain`: terima domain atau URL; kembalikan host huruf kecil tanpa `www.` dan titik akhir; `null` bila tanpa titik, kosong, `youtube.com`, `youtu.be`, `youtube-nocookie.com` (dan subdomainnya), atau tepat `google.com` (Google lewat sakelar tersendiri; subdomain seperti `scholar.google.com` boleh).
- `hostAllowed`: hanya `http`/`https`; host sama persis atau subdomain. URL yang gagal diurai `java.net.URI` ditolak. Beri komentar `// shortcut: host dengan garis bawah ditolak, ganti pengurai bila ada situs nyata yang terkena`.
- `isGoogleSearchPage`: `https`, host `google.com`, `www.google.com`, atau `consent.google.com`; untuk dua yang pertama path hanya kosong, `/`, atau `/search`.
- `unwrapGoogleRedirect`: untuk `/url` di google.com kembalikan parameter `q` atau `url` (sudah di-decode); selain itu kembalikan URL apa adanya.
- `isSiteAllowed`: URL di-unwrap dulu, lalu `hostAllowed` atau (`googleEnabled` dan `isGoogleSearchPage`).

- [ ] **Step 1: Tulis tes yang gagal**

```kotlin
class SiteRulesTest {
    private val sites = setOf("example.org")

    @Test fun domainInput() {
        assertEquals("example.org", normalizeDomain(" https://WWW.Example.org./a?b=1 "))
        assertEquals("scholar.google.com", normalizeDomain("scholar.google.com"))
        listOf("", "localhost", "youtube.com", "m.youtube.com", "youtu.be", "google.com", "www.google.com")
            .forEach { assertNull(normalizeDomain(it), it) }
    }
    @Test fun hostAndSubdomain() {
        assertTrue(hostAllowed("https://example.org/x", sites))
        assertTrue(hostAllowed("http://a.b.EXAMPLE.org", sites))
    }
    @Test fun lookalikesRejected() {
        listOf("https://evilexample.org", "https://example.org.evil.com", "https://example.org@evil.com",
               "https://evil.com/?u=example.org", "intent://example.org", "file:///example.org",
               "javascript:alert(1)", "https://exa mple.org", "")
            .forEach { assertFalse(hostAllowed(it, sites), it) }
    }
    @Test fun googleOnlyWhenEnabledAndOnlySearch() {
        val q = "https://www.google.com/search?q=nahwu"
        assertTrue(isSiteAllowed(q, sites, true))
        assertFalse(isSiteAllowed(q, sites, false))
        assertFalse(isSiteAllowed("https://mail.google.com/", sites, true))
        assertFalse(isSiteAllowed("https://www.google.com/maps", sites, true))
    }
    @Test fun resultLinksFollowTheirTarget() {
        assertTrue(isSiteAllowed("https://www.google.com/url?q=https%3A%2F%2Fexample.org%2Fa", sites, true))
        assertFalse(isSiteAllowed("https://www.google.com/url?q=https%3A%2F%2Fevil.com", sites, true))
    }
}
```

- [ ] **Step 2: Jalankan** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3: Implementasikan** `SiteRules.kt`.
- [ ] **Step 4: Jalankan** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5: Commit** `feat(core): add site and Google search rules`

---

### Task 10: Aturan YouTube

> Sebelum perintah Gradle atau `sdkmanager` mana pun di task ini (shell tidak menyimpannya antar-panggilan), awali dengan: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home && …`

Sesudah Task 2. Bila putusan B, hasil `ShowPage` dihapus (jadi `Block`) beserta tesnya. Bila C, jangan kerjakan; bicarakan dengan pengguna.

**Files:**
- Create: `core/src/main/kotlin/app/belajaryuk/core/YouTubeRules.kt`
- Test: `core/src/test/kotlin/app/belajaryuk/core/YouTubeRulesTest.kt`

**Interfaces:**
- Produces:

```kotlin
sealed interface YouTubeTarget {
    data class Video(val id: String, val playlistId: String? = null, val index: Int? = null) : YouTubeTarget
    data class Playlist(val id: String) : YouTubeTarget
    data class Channel(val key: String) : YouTubeTarget
    data object Shorts : YouTubeTarget
    data object Other : YouTubeTarget
}
data class ChannelRef(val authorKey: String, val pageKey: String)
data class YouTubeAllow(val videoIds: Set<String> = emptySet(), val playlistIds: Set<String> = emptySet(),
                        val channels: Set<ChannelRef> = emptySet())
sealed interface Owner {
    data object NotChecked : Owner
    data object Unavailable : Owner
    data class Known(val authorUrl: String) : Owner
}
sealed interface YouTubeDecision {
    data class PlayVideo(val videoId: String) : YouTubeDecision
    data class PlayPlaylist(val playlistId: String, val index: Int) : YouTubeDecision
    data object ShowPage : YouTubeDecision
    data object NeedOwner : YouTubeDecision
    data object Block : YouTubeDecision
}
fun parseYouTube(url: String): YouTubeTarget?          // null = bukan YouTube
fun channelRef(channelUrl: String, authorUrl: String): ChannelRef?
fun decideYouTube(target: YouTubeTarget, allow: YouTubeAllow, owner: Owner = Owner.NotChecked): YouTubeDecision
```

Penguraian:
- Host: `youtube.com`, `www.`, `m.`, `music.` (selalu `Other`), `youtube-nocookie.com`, `youtu.be`; hanya `http`/`https`.
- Video: `/watch?v=`, `youtu.be/<id>`, `/embed/<id>`, `/live/<id>`; ID `[A-Za-z0-9_-]{11}`, selain itu `Other`. `index` = parameter `index` (mulai dari 1).
- Playlist: `/playlist?list=`.
- Channel: `/@nama`, `/channel/ID`, `/c/nama`, `/user/nama`, dengan sub-halaman kosong, `videos`, `playlists`, atau `streams`. `/shorts` di mana pun = `Shorts`; sub-halaman lain = `Other`.
- Kunci channel: segmen path di-percent-decode (UTF-8), dinormalkan NFC; lalu `@nama`, `c/nama`, `user/nama` dihuruf-kecilkan, `channel/ID` apa adanya. Handle huruf Arab harus cocok baik ditulis mentah maupun ter-encode.
- `channelRef`: `null` bila salah satu bukan alamat channel, atau keduanya `@nama` tetapi berbeda.

Keputusan:
- "Pemilik cocok" berarti kunci yang diturunkan dari `authorUrl` sama dengan `authorKey` salah satu `ChannelRef` terdaftar.
- Video: ID terdaftar → `PlayVideo`. Selain itu bila `playlistId` terdaftar → `PlayPlaylist(playlistId, max(index - 1, 0))`; **jangan pernah** memutar `v` dari alamat atas dasar playlist saja. Selain itu bila tidak ada channel terdaftar → `Block`; pemilik `NotChecked` → `NeedOwner`; `Known` yang cocok → `PlayVideo`; selain itu `Block`.
- Playlist: terdaftar → `ShowPage`; selain itu aturan pemilik yang sama, cocok → `ShowPage`.
- Channel: kunci sama dengan `pageKey` atau `authorKey` → `ShowPage`; selain itu `Block`.
- Shorts, Other → `Block`.

- [ ] **Step 1: Tulis tes yang gagal**

```kotlin
class YouTubeRulesTest {
    private val v = "jNQXAC9IVRw"
    private val other = "dQw4w9WgXcQ"
    private val ref = ChannelRef(authorKey = "@jawed", pageKey = "@jawed")
    private val allow = YouTubeAllow(videoIds = setOf(v), playlistIds = setOf("PL1"), channels = setOf(ref))
    private val jawed = Owner.Known("https://www.youtube.com/@jawed")
    private val stranger = Owner.Known("https://www.youtube.com/@other")

    @Test fun parsesForms() {
        listOf("https://www.youtube.com/watch?v=$v", "https://youtu.be/$v?t=3",
               "https://m.youtube.com/live/$v", "https://www.youtube-nocookie.com/embed/$v")
            .forEach { assertEquals(YouTubeTarget.Video(v), parseYouTube(it), it) }
        assertEquals(YouTubeTarget.Playlist("PL1"), parseYouTube("https://youtube.com/playlist?list=PL1"))
        assertEquals(YouTubeTarget.Channel("@jawed"), parseYouTube("https://www.youtube.com/@Jawed/videos"))
        assertEquals(YouTubeTarget.Channel("channel/UCabc"), parseYouTube("https://www.youtube.com/channel/UCabc"))
        assertEquals(YouTubeTarget.Shorts, parseYouTube("https://www.youtube.com/shorts/$v"))
        assertEquals(YouTubeTarget.Shorts, parseYouTube("https://www.youtube.com/@jawed/shorts"))
        assertEquals(YouTubeTarget.Other, parseYouTube("https://www.youtube.com/"))
        assertEquals(YouTubeTarget.Other, parseYouTube("https://www.youtube.com/results?search_query=x"))
        assertNull(parseYouTube("https://youtube.com.evil.com/watch?v=$v"))
    }
    @Test fun allowedVideoPlaysWithoutOwnerCheck() {
        assertEquals(YouTubeDecision.PlayVideo(v), decideYouTube(YouTubeTarget.Video(v), allow))
    }
    @Test fun unknownVideoNeedsMatchingOwner() {
        val t = YouTubeTarget.Video(other)
        assertEquals(YouTubeDecision.NeedOwner, decideYouTube(t, allow))
        assertEquals(YouTubeDecision.PlayVideo(other), decideYouTube(t, allow, jawed))
        assertEquals(YouTubeDecision.Block, decideYouTube(t, allow, stranger))
        assertEquals(YouTubeDecision.Block, decideYouTube(t, allow, Owner.Unavailable))
        assertEquals(YouTubeDecision.Block, decideYouTube(t, YouTubeAllow()))
    }
    @Test fun allowedPlaylistNeverUnlocksArbitraryVideo() {
        val t = parseYouTube("https://www.youtube.com/watch?v=$other&list=PL1&index=3")!!
        assertEquals(YouTubeDecision.PlayPlaylist("PL1", 2), decideYouTube(t, allow))
    }
    @Test fun playlistAndChannelPages() {
        assertEquals(YouTubeDecision.ShowPage, decideYouTube(YouTubeTarget.Playlist("PL1"), allow))
        assertEquals(YouTubeDecision.ShowPage, decideYouTube(YouTubeTarget.Playlist("PL2"), allow, jawed))
        assertEquals(YouTubeDecision.Block, decideYouTube(YouTubeTarget.Playlist("PL2"), allow, stranger))
        assertEquals(YouTubeDecision.ShowPage, decideYouTube(YouTubeTarget.Channel("@jawed"), allow))
        assertEquals(YouTubeDecision.Block, decideYouTube(YouTubeTarget.Channel("@other"), allow))
        assertEquals(YouTubeDecision.Block, decideYouTube(YouTubeTarget.Shorts, allow))
        assertEquals(YouTubeDecision.Block, decideYouTube(YouTubeTarget.Other, allow))
    }
    @Test fun arabicHandleRawOrEncoded() {
        val raw = "https://www.youtube.com/@\u0646\u062D\u0648"
        val enc = "https://www.youtube.com/@%D9%86%D8%AD%D9%88"
        val a = channelRef(raw, enc)!!
        assertEquals(a, channelRef(enc, raw))
        val only = YouTubeAllow(channels = setOf(a))
        assertEquals(YouTubeDecision.PlayVideo(other), decideYouTube(YouTubeTarget.Video(other), only, Owner.Known(raw)))
        assertEquals(YouTubeDecision.PlayVideo(other), decideYouTube(YouTubeTarget.Video(other), only, Owner.Known(enc)))
    }
    @Test fun channelRegistration() {
        val author = "https://www.youtube.com/@jawed"
        assertEquals(ref, channelRef("https://youtube.com/@Jawed", author))
        assertEquals(ChannelRef("@jawed", "channel/UCabc"), channelRef("https://youtube.com/channel/UCabc", author))
        assertNull(channelRef("https://youtube.com/@other", author))
        assertNull(channelRef("https://youtu.be/$v", author))
    }
}
```

- [ ] **Step 2: Jalankan** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3: Implementasikan** `YouTubeRules.kt`.
- [ ] **Step 4: Jalankan** `./gradlew :core:test :app:assembleDebug` — Expected: PASS dan `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `feat(core): add YouTube rules`
