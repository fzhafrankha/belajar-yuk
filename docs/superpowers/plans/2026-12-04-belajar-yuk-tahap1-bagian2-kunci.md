# Belajar Yuk! Tahap 1, Bagian 2: Mesin Sesi dan Kunci — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** App yang benar-benar mengunci HP pada jadwal atau lewat "Mulai sekarang", dengan daftar app yang diizinkan, Jangan Ganggu, berhenti lebih awal, pemulihan setelah restart atau mati paksa, dan layar dua bahasa.

**Architecture:** Semua keputusan berisiko (mulai, lanjut, selesai, abaikan, blokir atau tidak) adalah fungsi murni di `:core` dengan tes JVM. `:app` hanya penyambung ke Android: penyimpanan, alarm, Jangan Ganggu, service, dan layar Compose. Satu pintu, `SessionController.sync()`, dipanggil dari alarm, boot, perubahan jam, service, dan saat app dibuka.

**Tech Stack:** seperti bagian 1 (Kotlin 2.4.21, AGP 9.3.3, Gradle 9.7.0, JDK 17, Compose BOM 2026.12.00). Tidak ada dependensi runtime baru.

**Spec:** `docs/superpowers/specs/2026-12-03-belajar-yuk-android-tahap1-design.md`

**Baca juga:** `docs/superpowers/notes/2026-12-bawaan-bagian-2-3.md` dan `2026-12-uji-emulator.md`. Kode di `spike/` hanya bahan bacaan (UsageStats, overlay, Jangan Ganggu, alarm sudah dicoba di sana).

**Di luar bagian ini:** daftar izin hanya berisi app. Tab Situs dan YouTube (bagian 3), kuis dan fase istirahat (bagian 4), panel suara (bagian 5), rilis (bagian 6). Karena itu layar sambutan belum punya tautan "Lewati kuis".

## Global Constraints

- `minSdk = 26`, `targetSdk = 36`, `compileSdk` 37.1, build tools `36.0.0`; `applicationId = "app.belajaryuk.android"`.
- Dilarang: `QUERY_ALL_PACKAGES`, `USE_EXACT_ALARM`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, AccessibilityService, SMS, pembaca notifikasi, `INTERNET` (belum dibutuhkan), server, akun, analitik.
- `:core` tidak boleh mengimpor `android.*` atau `androidx.*`. `:app` tidak boleh bergantung pada `:spike`.
- Semua angka yang bisa disetel tinggal di `core/src/main/kotlin/app/belajaryuk/core/CoreConfig.kt`.
- Dependensi baru hanya untuk tes `:app`: `testImplementation` `org.jetbrains.kotlin:kotlin-test-junit:2.4.21` dan `org.json:json:20260814`. `org.json` **tidak boleh** jadi `implementation` (Android memakai salinannya sendiri), dan kode hanya memakai `JSONObject`/`JSONArray` dengan `put`, `get*`, `opt*`, `has`, `isNull`, `length`.
- Penyimpanan: `SharedPreferences` berisi JSON; sesi berjalan dan keadaan Jangan Ganggu ditulis dengan `commit()`. Navigasi: `when` atas keadaan layar, tanpa pustaka navigasi. `android:allowBackup="false"` **(usul)**. Nama berkas preferensi `belajaryuk`; di build debug isinya (termasuk riwayat) dibaca dengan `adb shell run-as app.belajaryuk.android cat shared_prefs/belajaryuk.xml`.
- Bahasa: `values/` Inggris, `values-in/` Indonesia; setiap string ada di keduanya (`lint { error += "MissingTranslation" }`). Jam dan tanggal ditampilkan memakai zona perangkat.
- Teks antarmuka tidak boleh menjanjikan panggilan selalu berdering (spec §4.2).
- Perilaku kunci yang disengaja, jangan "diperbaiki": Home dan daftar terbaru dilempar kembali; overlay tetap sampai layar kunci benar-benar di depan (Android 8 menunda sekitar 5 dtk); dialog izin ikut terblokir, jadi semua izin diminta saat penyiapan.
- Warna: palet di `docs/figma-prompt.md`; satu tombol utama indigo per layar; layar kunci selalu gelap; amber bukan warna tombol; merah hanya teks atau ikon kecil.
- Gradle: dari akar proyek, `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` lalu `./gradlew`. `adb`: `~/Library/Android/sdk/platform-tools/adb`.
- **Emulator boleh dipakai** (larangan di bagian 1 tidak berlaku lagi): satu AVD pada satu waktu, jalankan `./gradlew --stop` dulu, matikan setelah selesai.
  `~/Library/Android/sdk/emulator/emulator -avd Pixel_API_35 -no-snapshot-load -no-snapshot-save -no-boot-anim -memory 2048` (juga `BelajarYuk_API_26`).
- Izin untuk uji di emulator API 35: `adb shell appops set app.belajaryuk.android GET_USAGE_STATS allow`, sama untuk `SYSTEM_ALERT_WINDOW` dan `SCHEDULE_EXACT_ALARM`; `adb shell cmd notification allow_dnd app.belajaryuk.android`; `adb shell pm grant app.belajaryuk.android android.permission.POST_NOTIFICATIONS`. Di API 26 akses Jangan Ganggu diberikan lewat layar Pengaturan (perintah `cmd` tidak ada).
- Cabang `tahap1-bagian2`. Pesan commit diakhiri `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Jangan push tanpa diminta.

## Review Focus

1. App dibuka lagi setelah dimatikan paksa di tengah sesi: sesi dilanjutkan sekali, dan keadaan Jangan Ganggu semula tidak tertimpa. Task 3 (`runningSessionIsKeptNotRestarted`), Task 8 langkah 6.
2. Alarm penjaga setelah berhenti lebih awal tidak boleh mengunci lagi. Task 3 (`stoppedWindowStaysStopped`), Task 10.
3. Restart di tengah sesi saat jam HP sudah diubah: sisa waktu tetap masuk akal. Task 3 (`rebootReanchorsToTheNewElapsedClock`), Task 13.
4. Dua jadwal jatuh tempo bersamaan (lompatan DST). Task 3 (`earliestThenIdWins`).
5. Izin dicabut di tengah sesi: ada peringatan dan sesi tercatat terputus. Task 3 (`outcome`), Task 9, Task 13.

## Struktur berkas

```
core/src/main/kotlin/app/belajaryuk/core/
  CoreConfig.kt  IntentionMatch.kt  ScheduleRules.kt  AppRules.kt   (diubah)
  SessionEngine.kt                                                  (baru)
app/src/main/kotlin/app/belajaryuk/android/
  MainActivity.kt
  data/     Models.kt  Codec.kt  Store.kt
  system/   Clock.kt  Permissions.kt  AllowedApps.kt  Zen.kt
  session/  SessionController.kt  Alarms.kt  Receivers.kt  Notifications.kt
  lock/     LockService.kt  LockActivity.kt  ExitScreen.kt
  ui/       Theme.kt  AppLocale.kt  WelcomeScreen.kt  SetupScreen.kt  HomeScreen.kt
            StartNowScreen.kt  ScheduleScreen.kt  AppPicker.kt  SettingsScreen.kt
app/src/test/kotlin/app/belajaryuk/android/data/CodecTest.kt
```

---

### Task 1: Pencocokan niat yang memaafkan apostrof, titik akhir, dan harakat

**Files:** Modify `core/.../IntentionMatch.kt`; Test `core/.../IntentionMatchTest.kt`

**Interfaces:** `fun intentionMatches(expected: String, typed: String): Boolean` (tanda tangan tetap).

Sesudah normalisasi yang sudah ada (buang `Cf`, NFC, rapatkan spasi): samakan `'` U+2018, U+2019, dan U+02BC menjadi `'` (disamakan, bukan dihapus); buang harakat Arab **hanya** U+064B–U+0652 dan U+0670 (jangan semua `\p{Mn}`); buang **satu** titik `.` di akhir, lalu pangkas lagi. U+02BE/U+02BF, backtick, dan titik Arab U+06D4 tidak disamakan.

- [ ] **Step 1: Tambahkan tes** (tes lama tetap ada):

```kotlin
@Test fun apostropheShapesAreTheSame() {
    for (a in listOf("'", "‘", "’", "ʼ"))
        assertTrue(intentionMatches("hafal Al-Qur'an", "hafal al-qur${a}an"), a)
    assertFalse(intentionMatches("don't", "dont"))
}
@Test fun oneTrailingPeriodIsForgiven() {
    assertTrue(intentionMatches("paham bab ini.", "paham bab ini"))
    assertTrue(intentionMatches("paham bab ini", "paham bab ini ."))
    assertFalse(intentionMatches("paham bab ini", "paham bab ini.."))
    assertFalse(intentionMatches("paham bab 1.5", "paham bab 15"))
    assertFalse(intentionMatches(".", "."))
}
@Test fun arabicHarakatAreOptionalButLettersAreNot() {
    assertTrue(intentionMatches("قَرَأَ", "قرأ"))
    assertTrue(intentionMatches("هٰذا", "هذا"))
    assertFalse(intentionMatches("أكل", "اكل")) // hamza bagian dari huruf
    assertFalse(intentionMatches("قرأ", "كرأ"))
    assertFalse(intentionMatches("café", "cafe"))
}
```

- [ ] **Step 2:** `./gradlew :core:test` — Expected: tiga tes baru FAIL.
- [ ] **Step 3:** Ubah `normalize` sesuai aturan di atas.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5:** Commit `feat(core): forgive apostrophes, final period and harakat in intentions`

---

### Task 2: Jendela yang sudah ditangani dan jadwal beku

**Files:** Modify `core/.../ScheduleRules.kt`; Test `core/.../ScheduleRulesTest.kt`

**Interfaces (menggantikan yang lama):**

```kotlin
fun dueWindow(s: ScheduleTime, now: Instant, zone: ZoneId, notBefore: Instant, handled: Window?): Window?
fun isFrozen(s: ScheduleTime, now: Instant, zone: ZoneId, notBefore: Instant, handled: Window?): Boolean
```

- Jendela dianggap sudah ditangani bila bertumpang dengan `handled` (setengah terbuka: `w.start < handled.end && handled.start < w.end`), bukan bila `start` sama persis. Beri komentar `// shortcut: pindah zona lebih jauh dari durasi sesi bisa memicu ulang`.
- `isFrozen` hanya benar untuk jendela yang memang akan atau sedang mengunci (`start >= notBefore` dan belum ditangani).

- [ ] **Step 1: Ubah tes.** Di `handledOrNewlyEnabledDoesNotLock` ganti `handledStart` dengan `Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))`; di `frozenFromWarningUntilEnd` tambahkan argumen `epoch, null`. Tambahkan:

```kotlin
private val ran = Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))
@Test fun handledWindowSurvivesZoneChange() {
    // Yangon = UTC+6:30, jadi 19:30 di sana jatuh 30 menit sesudah 19:30 Jakarta.
    val yangon = ZoneId.of("Asia/Yangon")
    val now = Instant.parse("2026-12-07T13:10:00Z")
    assertNotNull(dueWindow(mon, now, yangon, epoch, null))
    assertNull(dueWindow(mon, now, yangon, epoch, ran))
}
@Test fun notFrozenWhenItWillNotLock() {
    assertFalse(isFrozen(mon, at("2026-12-07T20:00"), jkt, at("2026-12-07T19:45"), null))
    assertFalse(isFrozen(mon, at("2026-12-07T20:00"), jkt, epoch, ran))
}
```

- [ ] **Step 2:** `./gradlew :core:test` — Expected: FAIL (kompilasi).
- [ ] **Step 3:** Ubah `ScheduleRules.kt`.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5:** Commit `fix(core): track handled windows and freeze only schedules that will lock`

---

### Task 3: Mesin sesi

**Files:** Create `core/.../SessionEngine.kt`; Modify `core/.../CoreConfig.kt`; Test `core/.../SessionEngineTest.kt`

**Interfaces:**
- Consumes: `dueWindow`, `nextStart`, `remaining`, `Window`, `ScheduleTime`, `ClockReading`, `SessionTiming`.
- Produces:

```kotlin
data class ScheduleState(val time: ScheduleTime, val notBefore: Instant, val handled: Window?)
data class RunningSession(val scheduleId: String?, val window: Window, val timing: SessionTiming)
sealed interface SessionStep {
    data object Idle : SessionStep
    data class Start(val session: RunningSession) : SessionStep
    data class Keep(val session: RunningSession) : SessionStep
    data class End(val session: RunningSession) : SessionStep
}
enum class Outcome { COMPLETED, STOPPED, INTERRUPTED }

fun reconcile(running: RunningSession?, schedules: List<ScheduleState>, now: ClockReading, zone: ZoneId): SessionStep
fun manualSession(minutes: Int, now: ClockReading): RunningSession
fun isStorable(s: RunningSession): Boolean
fun endOutcome(lastSeenRemaining: Duration, permissionLost: Boolean): Outcome
fun nextWake(running: RunningSession?, schedules: List<ScheduleState>, now: ClockReading, zone: ZoneId): Instant?
fun scheduleToWarn(schedules: List<ScheduleState>, now: Instant, zone: ZoneId): ScheduleState?
```

Tambahan `CoreConfig`: `GUARD_SECONDS = 45` (sementara, diukur di Task 13), `HEARTBEAT_SECONDS = 30`, `INTERRUPTED_AFTER_SECONDS = 120` **(usul)**, `LOCK_POLL_MS = 500`, `USAGE_WINDOW_MS = 10_000`, `USAGE_SKEW_MS = 5_000`, `FIRST_USAGE_WINDOW_MS = 3_600_000`, `DEFAULT_NOW_MINUTES = 25`, `MIN_EXIT_WAIT_SECONDS = 30`, `MAX_EXIT_WAIT_SECONDS = 600` **(usul)**, `HISTORY_LIMIT = 200` **(usul)**.

Aturan:
- Sesi berjalan adalah sumber kebenaran: jadwal tidak dilihat sampai sesi selesai. `remaining == 0` → `End`. `bootCount` beda → `Keep` dengan `timing = SessionTiming(now, sisa)`. Selain itu `Keep` apa adanya.
- Tanpa sesi: dari semua `dueWindow`, ambil `start` paling awal lalu `id` terkecil → `Start` dengan panjang `window.end - now.wall`.
- `manualSession`: jendela `now.wall .. now.wall + minutes`; `require` dalam batas durasi.
- `isStorable`: panjang > 0 dan ≤ durasi maksimum, `window.end > window.start`.
- `endOutcome`: `INTERRUPTED` bila izin hilang atau `lastSeenRemaining > INTERRUPTED_AFTER_SECONDS`; selain itu `COMPLETED`. `STOPPED` ditetapkan pemanggil.
- `nextWake`: yang paling dekat sesudah `now.wall` di antara akhir sesi berjalan (`now.wall + remaining`), dan untuk tiap jadwal aktif waktu peringatan (`start - WARNING_MINUTES`) bila masih di depan, kalau tidak `start`. Kejadian yang bertumpang dengan `handled` dilewati.
- `scheduleToWarn`: jadwal yang mulai dalam `(now, now + 5 menit]`.

Pemanggil, sesudah `End`, menandai `handled = window` lalu memanggil `reconcile` lagi.

- [ ] **Step 1: Tulis tes**

```kotlin
class SessionEngineTest {
    private val jkt = ZoneId.of("Asia/Jakarta")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(jkt).toInstant()
    private fun clock(s: String, elapsed: Long = 0, boot: Int = 1) = ClockReading(at(s), elapsed, boot)
    private fun state(id: String = "a", time: String = "19:30", handled: Window? = null) = ScheduleState(
        ScheduleTime(id, setOf(DayOfWeek.MONDAY), LocalTime.parse(time), 60), Instant.EPOCH, handled)
    private fun running() = assertIs<SessionStep.Start>(
        reconcile(null, listOf(state()), clock("2026-12-07T19:30"), jkt)).session
    private val evening = Window(at("2026-12-07T19:30"), at("2026-12-07T20:30"))

    @Test fun lateStartLastsUntilTheOriginalEnd() {
        val s = assertIs<SessionStep.Start>(reconcile(null, listOf(state()), clock("2026-12-07T20:00"), jkt)).session
        assertEquals(Duration.ofMinutes(30), s.timing.length)
        assertEquals(evening, s.window)
    }
    @Test fun runningSessionIsKeptNotRestarted() {
        val s = running()
        assertEquals(SessionStep.Keep(s), reconcile(s, listOf(state()), clock("2026-12-07T19:40", 600_000), jkt))
    }
    @Test fun wallClockChangeDoesNotEndTheSession() {
        assertIs<SessionStep.Keep>(reconcile(running(), emptyList(), clock("2026-12-07T23:00", 600_000), jkt))
    }
    @Test fun rebootReanchorsToTheNewElapsedClock() {
        val now = clock("2026-12-07T19:50", 5_000, 2)
        val s = assertIs<SessionStep.Keep>(reconcile(running(), emptyList(), now, jkt)).session
        assertEquals(SessionTiming(now, Duration.ofMinutes(40)), s.timing)
    }
    @Test fun usedUpSessionEnds() {
        assertIs<SessionStep.End>(reconcile(running(), emptyList(), clock("2026-12-07T20:30", 3_600_000), jkt))
    }
    @Test fun stoppedWindowStaysStopped() {
        assertEquals(SessionStep.Idle,
            reconcile(null, listOf(state(handled = evening)), clock("2026-12-07T19:40"), jkt))
    }
    @Test fun earliestThenIdWins() {
        fun first(vararg s: ScheduleState) = assertIs<SessionStep.Start>(
            reconcile(null, s.toList(), clock("2026-12-07T19:40"), jkt)).session.scheduleId
        assertEquals("a", first(state("b"), state("a")))
        assertEquals("z", first(state("a"), state("z", "19:00")))
    }
    @Test fun nextWakeIsWarningThenStartThenEnd() {
        val s = listOf(state())
        assertEquals(at("2026-12-07T19:25"), nextWake(null, s, clock("2026-12-07T10:00"), jkt))
        assertEquals(at("2026-12-07T19:30"), nextWake(null, s, clock("2026-12-07T19:25"), jkt))
        assertEquals(at("2026-12-07T20:30"), nextWake(running(), s, clock("2026-12-07T19:30"), jkt))
        assertNull(nextWake(null, emptyList(), clock("2026-12-07T10:00"), jkt))
    }
    @Test fun nextWakeSeesAWarningDuringASession() {
        val s = listOf(state(), state("b", "20:30"))
        assertEquals(at("2026-12-07T20:25"), nextWake(running(), s, clock("2026-12-07T19:30"), jkt))
    }
    @Test fun warnsOnlyInTheLastFiveMinutes() {
        val s = listOf(state())
        assertNull(scheduleToWarn(s, at("2026-12-07T19:24"), jkt))
        assertEquals("a", scheduleToWarn(s, at("2026-12-07T19:25"), jkt)?.time?.id)
        assertNull(scheduleToWarn(s, at("2026-12-07T19:30"), jkt))
    }
    @Test fun manualAndStorable() {
        val m = manualSession(25, clock("2026-12-07T10:00"))
        assertNull(m.scheduleId)
        assertTrue(isStorable(m))
        assertFalse(isStorable(m.copy(timing = m.timing.copy(length = Duration.ofMinutes(-1)))))
        assertFailsWith<IllegalArgumentException> { manualSession(0, clock("2026-12-07T10:00")) }
        assertFailsWith<IllegalArgumentException> { manualSession(721, clock("2026-12-07T10:00")) }
    }
    @Test fun outcome() {
        assertEquals(Outcome.COMPLETED, endOutcome(Duration.ofSeconds(20), permissionLost = false))
        assertEquals(Outcome.INTERRUPTED, endOutcome(Duration.ofMinutes(10), permissionLost = false))
        assertEquals(Outcome.INTERRUPTED, endOutcome(Duration.ZERO, permissionLost = true))
    }
}
```

- [ ] **Step 2:** `./gradlew :core:test` — Expected: FAIL, `Unresolved reference`.
- [ ] **Step 3:** Implementasikan `SessionEngine.kt` dan angka di `CoreConfig`.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5:** Commit `feat(core): add session engine`

---

### Task 4: Aturan kunci

**Files:** Modify `core/.../AppRules.kt`; Test `core/.../AppRulesTest.kt`

**Interfaces:**

```kotlin
fun allowContext(ownPackage: String, dialer: String?, sms: String?, contacts: String?, messenger: String?,
                 system: Set<String>, hardBlocked: Set<String>, sessionAllowed: Set<String>): AllowContext
fun shouldBlock(front: String?, ctx: AllowContext): Boolean
```

- `allowContext`: `system` dikurangi `hardBlocked`; `messenger` yang ada di `hardBlocked` dianggap `null`; selain itu memakai `alwaysAllowed`.
- `shouldBlock`: `false` bila `front == null` atau `decideApp` mengizinkan.

Tidak ada pengecualian "sedang menelepon": menelepon nomor apa saja akan membuka semua app (anti-tujuan spec §2). Layar panggilan tetap bisa dipakai karena paketnya masuk `system` (Task 7).

- [ ] **Step 1: Tambahkan tes**

```kotlin
private val built = allowContext("me", "dial", "sms", "contacts", "settings",
    system = setOf("emergency", "settings"), hardBlocked = setOf("settings", "installer"),
    sessionAllowed = setOf("pdf", "installer"))

@Test fun settingsNeverBecomesAlwaysAllowed() {
    assertTrue(shouldBlock("settings", built))
    assertTrue(shouldBlock("installer", built))
    assertFalse(shouldBlock("emergency", built))
    assertFalse(shouldBlock("com.whatsapp", built)) // pengirim pesan yang ditolak → WhatsApp
}
@Test fun blocksEverythingElse() {
    assertTrue(shouldBlock("game", built))
    assertFalse(shouldBlock(null, built))
    assertFalse(shouldBlock("pdf", built))
}
```

- [ ] **Step 2:** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3:** Implementasikan.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5:** Commit `feat(core): add lock decision rules`

---

### Task 5: Penyimpanan

**Files:** Create `app/.../data/{Models,Codec,Store}.kt`, `app/src/test/.../data/CodecTest.kt`; Modify `app/build.gradle.kts`, `gradle/libs.versions.toml`

**Interfaces:**

```kotlin
enum class ThemeChoice { SYSTEM, LIGHT, DARK }
data class Schedule(val state: ScheduleState, val subject: String, val intention: String, val allowedApps: Set<String>)
data class ActiveSession(val running: RunningSession, val subject: String, val intention: String,
                         val allowedApps: Set<String>, val lastSeenRemaining: Duration, val permissionLost: Boolean = false)
data class AppSettings(val language: String? = null, val theme: ThemeChoice = ThemeChoice.SYSTEM,
                       val exitWaitSeconds: Int = CoreConfig.DEFAULT_EXIT_WAIT_SECONDS,
                       val messenger: String? = null, val welcomed: Boolean = false)
data class HistoryEntry(val subject: String, val start: Instant, val end: Instant, val outcome: Outcome)

object Codec {
    fun encodeSchedules(list: List<Schedule>): String
    fun decodeSchedules(json: String?): List<Schedule>      // entri rusak dilewati, tidak pernah melempar
    fun encodeSession(s: ActiveSession): String
    fun decodeSession(json: String?): ActiveSession?        // null bila rusak atau !isStorable
    fun encodeSettings(s: AppSettings): String
    fun decodeSettings(json: String?): AppSettings          // bidang hilang = bawaan
    fun encodeHistory(list: List<HistoryEntry>): String
    fun decodeHistory(json: String?): List<HistoryEntry>
}
class Store(context: Context) {
    var schedules: List<Schedule>; var session: ActiveSession?; var settings: AppSettings
    var zenSnapshot: String?                               // dipakai Zen (Task 8)
    val history: List<HistoryEntry>; fun addHistory(e: HistoryEntry)   // simpan HISTORY_LIMIT terakhir
}
```

- [ ] **Step 1: Tulis tes** `CodecTest`: `schedulesRoundTrip` (satu jadwal dengan `handled` dan satu tanpa; `assertEquals(list, decodeSchedules(encodeSchedules(list)))`); `sessionRoundTrip`; `negativeLengthSessionIsRejected` (`assertNull`); `garbageNeverThrows` (`decodeSchedules("{")` kosong, `decodeSession("[]")` null, `decodeSettings(null) == AppSettings()`); `oneBadScheduleDoesNotLoseTheOthers`; `missingSettingsFieldsUseDefaults` (`decodeSettings("{\"language\":\"in\"}")` → `AppSettings(language = "in")`).
- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasikan. Waktu disimpan sebagai epoch milidetik, jam jadwal `HH:mm`, hari sebagai angka ISO.
- [ ] **Step 4:** `./gradlew :app:testDebugUnitTest :app:assembleDebug` — Expected: PASS, `BUILD SUCCESSFUL`.
- [ ] **Step 5:** Commit `feat(app): add local storage`

---

### Task 6: Tema, bahasa, dan rangka layar

**Files:** Create `app/.../ui/{Theme,AppLocale,WelcomeScreen,HomeScreen}.kt`; Modify `MainActivity.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`, `res/values*/strings.xml`

**Interfaces:**

```kotlin
@Composable fun BelajarTheme(dark: Boolean, content: @Composable () -> Unit)
fun Context.localized(language: String?): Context     // null = ikut HP; "in" atau "en"
sealed interface Screen {
    data object Welcome : Screen
    data object Setup : Screen
    data object Home : Screen
    data object StartNow : Screen
    data class Edit(val scheduleId: String?) : Screen
    data object Settings : Screen
    data class Done(val entry: HistoryEntry) : Screen
}
```

- Tema manifest tanpa action bar; `enableEdgeToEdge()` dan semua layar memakai inset (placeholder lama tertutup status bar di Android 15).
- Bahasa: `attachBaseContext` membungkus dengan `createConfigurationContext`, satu jalur untuk semua versi Android; service dan receiver memakai `localized(...)` yang sama untuk teks notifikasi. Ganti bahasa memanggil `recreate()`.
- `Home` di task ini hanya judul, daftar kosong, dan tombol "Mulai sekarang" serta "Pengaturan".

- [ ] **Step 1:** Tambahkan `lint { error += "MissingTranslation" }`, tulis layar dan string dua bahasa.
- [ ] **Step 2:** `./gradlew :app:lintDebug :app:assembleDebug` — Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 3:** Di API 35: pasang, pilih Indonesia lalu Inggris, ambil `adb exec-out screencap -p` untuk masing-masing. Expected: teks berganti, tidak ada yang tertutup status atau navigation bar, dan pilihan bertahan setelah `adb shell am force-stop app.belajaryuk.android`.
- [ ] **Step 4:** Ulangi di API 26. Bila bahasa tidak berganti di salah satu versi, berhenti dan laporkan sebelum menambah dependensi.
- [ ] **Step 5:** Commit `feat(app): add theme, language choice and screen shell`

---

### Task 7: Penyiapan izin

**Files:** Create `app/.../system/{Permissions,AllowedApps}.kt`, `app/.../ui/SetupScreen.kt`; Modify manifest, strings, `MainActivity.kt`

**Interfaces:** Consumes `allowContext`.

```kotlin
data class PermissionStatus(val usage: Boolean, val overlay: Boolean, val dnd: Boolean, val exactAlarm: Boolean,
                            val notifications: Boolean, val batteryUnrestricted: Boolean) {
    val requiredGranted: Boolean get() = usage && overlay && dnd && exactAlarm && notifications
}
fun permissionStatus(context: Context): PermissionStatus
fun lockContext(context: Context, sessionAllowed: Set<String>, messenger: String?): AllowContext
fun messengerCandidates(context: Context): List<AppEntry>
fun pickableApps(context: Context, messenger: String?): List<AppEntry>
data class AppEntry(val packageName: String, val label: String, val isBrowser: Boolean, val isYouTube: Boolean)
```

- Wajib: akses penggunaan, tampil di atas app lain, Jangan Ganggu, alarm presisi, dan notifikasi **(usul)** (peringatan 5 menit dan peringatan izin hilang hanya sampai lewat notifikasi; cek `areNotificationsEnabled()`). Dianjurkan **(usul)**: pengecualian baterai (buka daftar lewat `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`), petunjuk autostart per `Build.MANUFACTURER` (xiaomi/redmi/poco, oppo/realme/oneplus, vivo/iqoo, huawei/honor, samsung, lainnya; belum diuji di HP). Tiap izin punya satu kalimat alasan dan statusnya diperbarui saat kembali ke layar.
- Alarm presisi ditolak secara bawaan di Android 14 ke atas, jadi layar ini harus mengarahkannya.
- `lockContext`: telepon dari `TelecomManager.defaultDialerPackage`, SMS dari `Telephony.Sms.getDefaultSmsPackage`, kontak dari `CATEGORY_APP_CONTACTS`; `system` = hasil query activity `com.android.phone.EmergencyDialer.DIAL`, `ACTION_DIAL`, `AlarmClock.ACTION_SHOW_ALARMS`, dan query service `android.telecom.InCallService` (layar panggilan), **hanya app sistem** (`FLAG_SYSTEM`) supaya app pasangan tidak bisa mendaftarkan diri jadi selalu diizinkan. Seluruh app jam ikut diizinkan **(usul)**, karena layar alarm tidak bisa dibedakan; app alarm pihak ketiga harus dimasukkan ke daftar izin; `hardBlocked` = pemilik `Settings.ACTION_SETTINGS` dan pemasang/penghapus (query `ACTION_DELETE` pada `package:`). Tidak ada nama paket per merek yang ditanam.
- `messengerCandidates`: app peluncur yang menerima `ACTION_SEND` `text/plain`, tanpa browser dan `hardBlocked` **(usul)**. `pickableApps`: app peluncur tanpa app sendiri, `hardBlocked`, dan yang selalu diizinkan.
- `<queries>` untuk semua intent di atas (termasuk `android.telecom.InCallService`) dan `MAIN`/`LAUNCHER`.
- Manifest `:app` mendeklarasikan tepat delapan izin ini: `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `ACCESS_NOTIFICATION_POLICY`, `SCHEDULE_EXACT_ALARM`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`.

- [ ] **Step 1:** Implementasikan; `./gradlew :app:lintDebug :app:assembleDebug` — Expected: PASS.
- [ ] **Step 2:** Di API 35: buka tiap halaman izin dari layar, berikan, kembali. Expected: status berubah tanpa membuka ulang app.
- [ ] **Step 3:** Cetak `lockContext` sementara (`Log.d`, dihapus sebelum commit) di API 35 dan 26. Expected: berisi paket telepon, SMS, kontak, jam, dan dialer darurat; tidak berisi Settings. Di emulator API 35 (diperiksa 2026-12-04) `InCallService` dimiliki `com.google.android.dialer`, `com.google.android.bluetooth`, dan `com.google.android.as`; dialer darurat adalah `com.android.phone`.
- [ ] **Step 4:** Commit `feat(app): add permission setup`

---

### Task 8: Sesi berjalan (tanpa blokir dulu)

**Files:** Create `app/.../system/{Clock,Zen}.kt`, `app/.../session/{SessionController,Alarms,Receivers,Notifications}.kt`, `app/.../lock/{LockService,LockActivity}.kt`, `app/.../ui/StartNowScreen.kt`; Modify manifest, strings, `MainActivity.kt`

**Interfaces:**

```kotlin
fun readClock(context: Context): ClockReading     // Instant.now(), SystemClock.elapsedRealtime(), Settings.Global.BOOT_COUNT
object Zen { fun start(context: Context, store: Store); fun end(context: Context, store: Store) }
class SessionController(context: Context) {
    fun sync()
    fun startNow(subject: String, intention: String, minutes: Int, allowedApps: Set<String>): Boolean
    fun stopEarly()
}
class Alarms(context: Context) { fun scheduleWake(at: Instant?); fun scheduleGuard(); fun cancelGuard() }
class LockService : Service()      // specialUse (dengan property PROPERTY_SPECIAL_USE_FGS_SUBTYPE), START_STICKY
class SessionReceiver : BroadcastReceiver()   // alarm sendiri, exported=false
class SystemReceiver : BroadcastReceiver()    // BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED,
                                              // SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
```

- `sync()` idempoten, di main thread. Urutan `Start`: simpan sesi (`commit`), `Zen.start`, service, alarm. `Keep`: simpan, pastikan service, Jangan Ganggu, dan penjaga hidup. `End`: `Zen.end`, catat riwayat, tandai `handled`, hapus sesi, hentikan service dan penjaga, lalu `reconcile` lagi. Selalu diakhiri `scheduleWake(nextWake(...))` dan peringatan bila `scheduleToWarn` ada.
- `lastSeenRemaining` diisi panjang sesi saat `Start`. Bila `LockService` masih hidup di proses ini saat sesi berakhir, beri `endOutcome` angka nol: detak berhenti ketika HP tidur, jadi angka lama bukan tanda app mati.
- Tidak ada sesi tetapi `zenSnapshot` ada (data rusak atau app mati di tengah jalan) → `Zen.end`.
- `startNow` mengembalikan `false` bila izin wajib kurang, sesi sedang berjalan, atau `!intentionMatches(intention, intention)`.
- `Zen`: salin keadaan hanya bila `zenSnapshot == null`. Android 15+: `AutomaticZenRule` milik app; di bawahnya keadaan global. Panggilan dari siapa pun, penelepon berulang, alarm, media; di bawah API 28 kategori alarm dan media tidak ada. Jangan memeriksa hasilnya seketika.
- Alarm: `setExactAndAllowWhileIdle`; bila alarm presisi tidak diizinkan, `setAndAllowWhileIdle`. Penjaga tiap `GUARD_SECONDS` selama sesi.
- `startForegroundService` dibungkus `try` untuk `IllegalStateException`; penjaga mencoba lagi.
- `LockService` di task ini: notifikasi berjalan, detak tiap `HEARTBEAT_SECONDS` yang menyimpan `lastSeenRemaining`, dan `sync()` saat sisa habis. `LockActivity`: gelap, hitung mundur, pelajaran, jam selesai.
- `MainActivity.onResume` memanggil `sync()` dan membuka `LockActivity` bila ada sesi.
- Layar "Mulai sekarang": pelajaran, niat (wajib), menit (bawaan `DEFAULT_NOW_MINUTES`). Daftar izin masih kosong; pemilihnya di Task 11.

- [ ] **Step 1:** Implementasikan; `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:installDebug` — Expected: PASS.
- [ ] **Step 2:** API 35, izin diberikan, `adb shell settings get global zen_mode` → `0`. Mulai sesi 2 menit.
- [ ] **Step 3:** Expected: `adb shell dumpsys activity services app.belajaryuk.android | grep -c ServiceRecord` ≥ 1; `adb shell dumpsys alarm | grep -E 'Alarm\{.*app\.belajaryuk\.android\}'` tidak kosong; `zen_mode` bukan `0`.
- [ ] **Step 4:** Tunggu habis. Expected: tidak ada `ServiceRecord`, `zen_mode` → `0`, tidak ada alarm penjaga, riwayat `COMPLETED`.
- [ ] **Step 5:** Ulangi di API 26.
- [ ] **Step 6:** API 35: mulai sesi 5 menit, `adb shell am force-stop app.belajaryuk.android` (catat: `zen_mode` tetap bukan `0`), tunggu 1 menit, buka app. Expected: sesi lanjut dengan sisa yang berkurang; sesudah habis `zen_mode` → `0` (keadaan semula tidak tertimpa). Lalu mulai sesi 3 menit, matikan paksa segera, buka sesudah 4 menit. Expected: langsung pulih, `zen_mode` `0`, riwayat `INTERRUPTED`.
- [ ] **Step 7:** Commit `feat(app): run sessions with Do Not Disturb and alarms`

---

### Task 9: Mengunci

**Files:** Modify `lock/{LockService,LockActivity}.kt`, strings, manifest

**Interfaces:** Consumes `lockContext`, `shouldBlock`, `permissionStatus`.

- Tiap `LOCK_POLL_MS`: baca `MOVE_TO_FOREGROUND` dalam `now - USAGE_WINDOW_MS .. now + USAGE_SKEW_MS` (pertama kali `FIRST_USAGE_WINDOW_MS`); simpan app depan terakhir; **jangan** menganggap `timeStamp` sebagai waktu dinding. Keputusan dievaluasi tiap tick, sehingga aktivasi yang ditolak sistem dicoba lagi.
- Blokir: pasang overlay gelap (`TYPE_APPLICATION_OVERLAY`), buka `LockActivity` (`singleTask`, `excludeFromRecents`). Overlay dilepas hanya bila app depan diizinkan.
- `LockActivity`: Back tidak melakukan apa pun; sisa waktu, pelajaran, jam selesai; baris app yang diizinkan; baris selalu diizinkan (Telepon, SMS, Kontak, app pesan); tombol "Panggilan darurat" (`ACTION_DIAL`, tanpa izin `CALL_PHONE`); tautan kecil "Berhenti lebih awal" (Task 10).
- Detak juga memeriksa izin: bila akses penggunaan, overlay, atau Jangan Ganggu hilang, tampilkan notifikasi peringatan dan simpan `permissionLost = true` **(usul)**.

- [ ] **Step 1:** Implementasikan; `./gradlew :app:lintDebug :app:installDebug` — Expected: PASS.
- [ ] **Step 2:** API 35, sesi 5 menit. Untuk `com.android.chrome`, `com.google.android.deskclock`, `com.google.android.youtube`, dan Pengaturan: `adb shell monkey -p <pkg> -c android.intent.category.LAUNCHER 1`, sesudah 2 dtk `adb shell dumpsys activity activities | grep -m1 ResumedActivity`. Expected: `LockActivity`, **kecuali** jam (diizinkan, usul Task 7).
- [ ] **Step 3:** Expected tetap di depan: dialer, SMS, kontak. Home dan daftar terbaru → kembali ke `LockActivity`.
- [ ] **Step 4:** `adb emu gsm call 5550001` saat sesi. Expected: layar panggilan masuk tidak tertutup; `adb emu gsm accept 5550001`, layar panggilan tetap bisa dipakai; selagi panggilan tersambung, membuka Chrome tetap dilempar ke `LockActivity`; sesudah `adb emu gsm cancel 5550001` kunci kembali.
- [ ] **Step 5:** `adb shell appops set app.belajaryuk.android GET_USAGE_STATS ignore`. Expected: dalam 30 dtk muncul notifikasi peringatan. Kembalikan ke `allow`.
- [ ] **Step 6:** Ulangi langkah 2 dan 3 di API 26. Commit `feat(app): block other apps during a session`

---

### Task 10: Berhenti lebih awal dan sesi selesai

**Files:** Create `lock/ExitScreen.kt`; Modify `LockActivity.kt`, `MainActivity.kt`, strings

**Interfaces:** `@Composable fun ExitScreen(intention: String, waitSeconds: Int, remaining: Duration, onStay: () -> Unit, onStop: () -> Unit)`

- Langkah 1: "Tunggu dulu" dengan sisa belajar dan hitung mundur `exitWaitSeconds`; "Lanjut belajar" tombol utama. Meninggalkan layar (activity berhenti) mengulang hitungan **(usul)**.
- Langkah 2: ketik ulang niat; "Berhenti" (teks kecil) aktif hanya bila `intentionMatches(intention, typed)`. Niat tidak ditampilkan sebagai teks yang bisa disalin. Tanpa kalimat menyalahkan.
- `onStop` → `stopEarly()`: riwayat `STOPPED`, `handled` ditandai, Jangan Ganggu dipulihkan.
- Layar selesai (hanya untuk `COMPLETED`): menit belajar, pelajaran, tombol ke beranda; hijau; tanpa konfeti.

- [ ] **Step 1:** Implementasikan; `./gradlew :app:lintDebug :app:installDebug`.
- [ ] **Step 2:** API 35: untuk niat `paham bab ini.` ketik `adb shell input text 'PAHAM%sbab%sini'`. Expected: tombol aktif; teks lain tidak mengaktifkannya. (`input text` hanya ASCII; apostrof dan harakat sudah ditutup tes Task 1.)
- [ ] **Step 3:** Berhenti, tunggu 2 menit. Expected: tidak terkunci lagi, `zen_mode` `0`, tidak ada `ServiceRecord`.
- [ ] **Step 4:** Biarkan satu sesi 1 menit habis. Expected: layar selesai.
- [ ] **Step 5:** Commit `feat(app): add early exit and session summary`

---

### Task 11: Jadwal

**Files:** Create `ui/{ScheduleScreen,AppPicker}.kt`; Modify `HomeScreen.kt`, `StartNowScreen.kt`, `SessionController.kt`, `Notifications.kt`, strings

**Interfaces:** Consumes `isValid`, `findConflict`, `isFrozen`, `pickableApps`, `SessionController.sync()`.

- Beranda: baris jadwal (hari, jam, durasi, pelajaran, sakelar), keadaan kosong, "+ Jadwal baru", "Mulai sekarang", dan peringatan bila izin wajib kurang.
- Editor: pelajaran, hari, jam (`android.app.TimePickerDialog`), durasi, niat, daftar izin app. Browser dan YouTube diberi peringatan saat dicentang.
- Simpan ditolak bila `!isValid`, bertumpuk (`findConflict`, sebut jadwal yang bentrok), atau `!intentionMatches(niat, niat)`. Menyimpan atau mengaktifkan menyetel `notBefore = sekarang` lalu `sync()`.
- Beku (`isFrozen` atau jadwal itu sedang berjalan): tidak bisa diubah, dinonaktifkan, atau dihapus. Mengaktifkan butuh izin wajib lengkap.
- Peringatan 5 menit: notifikasi prioritas tinggi **(usul)** "Sesi <pelajaran> mulai dalam 5 menit", dengan id tetap dan `setOnlyAlertOnce` supaya `sync()` berulang tidak membunyikannya lagi.
- "Mulai sekarang": pilih daftar izin dari satu jadwal atau susun baru.

- [ ] **Step 1:** Implementasikan; `./gradlew :app:testDebugUnitTest :app:lintDebug :app:installDebug`.
- [ ] **Step 2:** API 35: buat jadwal hari ini, mulai 7 menit lagi, durasi 3 menit, satu app diizinkan. Expected: peringatan muncul 5 menit sebelum mulai; jadwal tidak bisa diubah sejak itu; kunci mulai sendiri dengan app itu bisa dibuka; selesai sendiri.
- [ ] **Step 3:** Jadwal yang bertumpuk ditolak; jadwal yang disimpan di tengah waktunya tidak mengunci dan masih bisa diubah.
- [ ] **Step 4:** Commit `feat(app): add schedules`

---

### Task 12: Pengaturan

**Files:** Create `ui/SettingsScreen.kt`; Modify strings, `MainActivity.kt`

- Bahasa, tema (ikut sistem, terang, gelap), lama tunggu berhenti (`MIN`..`MAX_EXIT_WAIT_SECONDS`), daftar selalu diizinkan (baca saja), ganti app pesan (dari `messengerCandidates`), jalan ke penyiapan izin.
- Saat sesi berjalan seluruh isi terkunci dengan pesan "Tidak bisa diubah saat sesi berjalan".

- [ ] **Step 1:** Implementasikan; `./gradlew :app:lintDebug :app:installDebug`.
- [ ] **Step 2:** Expected: pilihan bertahan sesudah app dimatikan; saat sesi layar terkunci.
- [ ] **Step 3:** Commit `feat(app): add settings`

---

### Task 13: Verifikasi menyeluruh di emulator

**Files:** Create `docs/superpowers/notes/2026-12-uji-bagian2.md`; Modify `CoreConfig.kt` dan spec §4.2 bila angka penjaga berubah.

Belum satu pun dari ini terbukti di perangkat mana pun. Catat tiap baris LULUS, GAGAL, atau TIDAK DIUJI beserta angkanya, di API 35 dan 26.

- [ ] **Step 1: Restart di tengah sesi** — `adb reboot`, buka kunci layar, jangan buka app. Expected: kunci kembali sendiri. Catat bila Android menolak service `specialUse` dari `BOOT_COMPLETED`.
- [ ] **Step 2: Restart dengan jam diubah** — Pengaturan terblokir saat sesi, jadi: `adb root`, `adb shell settings put global auto_time 0`, `adb shell date <MMDDhhmmYYYY.ss>`, lalu restart; kembalikan `auto_time 1` sesudahnya. Expected: sisa tidak melebihi panjang sesi dan tidak negatif.
- [ ] **Step 3: Paksa berhenti** — `am force-stop`, buka app. Expected: terkunci lagi.
- [ ] **Step 4: Tombol Stop** (API 35, daftar app aktif), layar menyala. Ukur detik sampai kunci kembali, tiga kali. LULUS bila ≤ 60. Bila lewat, turunkan `GUARD_SECONDS` dan ukur ulang.
- [ ] **Step 5: Penjaga saat Doze** — tekan Stop, matikan layar, lalu `adb shell dumpsys battery unplug; adb shell dumpsys deviceidle force-idle`. Catat kapan service kembali; pulihkan dengan `deviceidle unforce` dan `battery reset`. Catat jedanya; bila jauh di atas 60 dtk, laporkan ke pengguna.
- [ ] **Step 6: Jadwal sesudah perubahan** — di luar sesi, ganti zona waktu dan jam lewat Pengaturan, lalu pasang ulang `adb install -r`. Expected: `dumpsys alarm` menunjukkan alarm bangun yang diperbarui. Catat apakah `TIME_SET` dan `TIMEZONE_CHANGED` sampai ke receiver.
- [ ] **Step 7: Izin dicabut** — di tengah sesi `adb shell appops set app.belajaryuk.android SYSTEM_ALERT_WINDOW ignore`. Expected: peringatan, riwayat `INTERRUPTED`.
- [ ] **Step 8: Peringatan 5 menit dan mulai terjadwal** saat layar mati dan `deviceidle force-idle`.
- [ ] **Step 9:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: PASS.
- [ ] **Step 10:** Commit `docs: record stage 1 part 2 verification`. Laporkan; satu GAGAL pada langkah 1, 3, atau 4 dibicarakan dulu sebelum Bagian 3.

**Tetap butuh HP asli:** panggilan WhatsApp, penghemat baterai pabrikan, layar panggilan pabrikan, "pengaturan terbatas" dan Play Protect, Android 9–14.
