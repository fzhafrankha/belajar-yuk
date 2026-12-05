# Belajar Yuk! Tahap 1, Bagian 4: Kuis Teknik Belajar dan Jeda Istirahat — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Pengguna bisa mengikuti kuis 12 pertanyaan yang menyarankan satu teknik utama dan satu pendukung (dihitung di HP dari bobot di file data). Jadwal dan "Mulai sekarang" bisa memakai teknik. Sesi dengan teknik yang punya jeda (Pomodoro) terbagi menjadi fase belajar dan istirahat, kunci tetap menyala, dan bunyi singkat menandai pergantian fase.

**Architecture:** Penilaian kuis, pemeriksaan isi kuis, dan fase sesi adalah fungsi murni di `:core`. Isi kuis (pertanyaan, pilihan, bobot, urutan seri, `min_answered`, teks hasil, panjang fase, versi) ada di satu file JSON dua bahasa di aset `:app`, dibaca dengan `org.json` seperti `Codec`. Jadwal dan sesi menyimpan `technique` dan `breakPlan`; sesi menyalin `breakPlan` dari jadwal saat mulai. Fase dihitung dari jendela sesi, sehingga restart HP tidak mengulang putaran. Bunyi diputar oleh `LockService`, bukan oleh layar kunci, karena layar bisa mati.

**Tech Stack:** seperti bagian 3. Tidak ada dependensi baru. `android.media.ToneGenerator` untuk bunyi. Aset baru: `app/src/main/assets/quiz.json`.

**Spec:** `docs/superpowers/specs/2026-12-03-belajar-yuk-android-tahap1-design.md` (§4.5; juga §4.1, §4.2, §4.7, §8)

**Baca juga:** draf isi kuis `.superpowers/draf-kuis/draf-isi-kuis.md` (diabaikan git, hanya ada di checkout utama), `docs/superpowers/notes/2026-12-bawaan-bagian-2-3.md`, `2026-12-bawaan-bagian-3-4.md`.

**Di luar bagian ini:** AI, server, dan pengiriman jawaban (tahap 3); suara belajar (bagian 5); Google Play.

## Keputusan bagian ini

Keputusan pemilik 2026-12-05 (spec §4.5): kuis ada supaya jawabannya bisa dianalisis AI di tahap 3; di bagian ini tidak ada AI dan tidak ada jaringan; saran dihitung di HP dari bobot di file data dua bahasa; app tidak menyebutnya analisis AI; tiap kuis yang selesai menyimpan versi kuis, waktu, dan id pilihan per id pertanyaan yang dijawab, hanya yang terakhir, di HP.

Jawaban atas pertanyaan terbuka di draf (§5), semuanya **(usul)** dan bisa dibatalkan pemilik:

1. Kuis bisa dilewati seluruhnya ("Lewati kuis") atau per pertanyaan ("Lewati pertanyaan ini").
2. Saran hanya bila minimal 6 pertanyaan dijawab (`min_answered` di file data); kalau kurang, tidak ada saran dan pengguna memilih teknik di jadwal.
3. Urutan seri seperti draf: `active_recall`, `spaced_repetition`, `practice_questions`, `interleaving`, `feynman`, `pomodoro`.
4. Pomodoro yang hanya menjadi teknik pendukung tidak membagi sesi; yang membagi hanya teknik yang dipilih di jadwal.
5. Sesi boleh berakhir di tengah atau sesudah istirahat; durasi tidak dibulatkan ke putaran utuh.
6. Tidak ada varian fase pendek sekarang; panjang fase bisa diubah per jadwal sebelum sesi.
7. Nama "Teknik Feynman" dipertahankan, dengan penjelasan sederhana dari draf.
8. Saran lama sesi hanya saran, tidak dipendekkan menurut jawaban P9.
9. Tidak ada tautan sumber penelitian di app.
10. Uji teks dengan pelajar di luar rencana ini.

Keputusan saya saat menulis rencana ini, juga **(usul)**:

11. Teks antarmuka (judul, tombol, penegas) ada di `values/` dan `values-in/`; isi kuis (pertanyaan, pilihan, teks hasil) ada di file data, karena spec §4.5 meminta satu file data dua bahasa. Bahasa isi dipilih lewat string `quiz_content_language` (`en`/`id`), jadi mengikuti bahasa app tanpa membandingkan kode lokal.
12. "Lewati kuis" di tengah jalan membuang jawaban sementara dan tidak menyimpan apa pun; jawaban tersimpan sebelumnya tetap. Kuis yang sampai akhir disimpan bila minimal satu pertanyaan dijawab, walau di bawah 6 (tanpa saran).
13. Waktu disimpan sebagai epoch milidetik (`completedAt`), bukan hanya tanggal.
14. Id pertanyaan stabil untuk tahap 3: `goal, material, focus, forgetting, exam, subjects, checking, distraction, time, starting, explaining, hard_questions` (P1–P12); id pilihan `a`–`d`.
15. Pembuka kuis menyebut bahwa jawaban hanya disimpan di HP ini.
16. Sesudah penyiapan izin pertama kali, kuis langsung tampil (bisa dilewati); sesudahnya lewat tombol di Beranda. Bila jawaban tersimpan masih versi yang sama, tombol itu membuka hasilnya dulu, dengan tombol "Ulangi kuis".
17. Jadwal baru dan "Mulai sekarang" memilih teknik utama hasil kuis terakhir sebagai bawaan; tanpa saran, bawaannya "Tanpa teknik".
18. "Mulai sekarang" juga punya pilihan teknik dan fase, dan chip "salin dari jadwal" ikut menyalinnya.
19. Irama fase mengikuti jendela sesi: sesi terjadwal yang mulai terlambat masuk di tengah putaran, dan restart HP tidak mengulang putaran.
20. Bunyi: `ToneGenerator` di aliran media (lolos Jangan Ganggu app di Android 9+ dan tidak disenyapkan di Android 8), volume `CoreConfig.PHASE_TONE_VOLUME`, tanpa getar (getar butuh izin baru). Tidak ada bunyi saat sesi mulai atau selesai, atau pada pembacaan pertama sesudah app hidup lagi.
21. Bunyi diatur timer `Handler` di `LockService` yang dipasang tepat di batas fase, dan fase juga diperiksa di setiap alarm penjaga. Timer `Handler` berhenti saat CPU tidur (layar mati, tanpa wakelock), jadi dengan layar mati bunyi bisa terlambat sampai sekitar `CoreConfig.GUARD_SECONDS` (45 detik); saat Doze bunyi menunggu HP bangun. Tidak ada alarm `AlarmManager` baru, karena kuota while-idle disimpan untuk akhir sesi. Bunyi tepat waktu dengan layar mati butuh izin baru `WAKE_LOCK`; itu pilihan pemilik dan tidak dibuat di sini.
22. Panjang fase 1–120 menit (`CoreConfig.MIN_PHASE_MINUTES`, `MAX_PHASE_MINUTES`).
23. Layar selesai tetap menulis "N menit belajar" untuk seluruh sesi, termasuk istirahat (spec: istirahat terhitung di dalam sesi).
24. Id teknik yang tersimpan tetapi tidak ada lagi di file data tampil sebagai "Tanpa teknik"; `breakPlan` yang tersimpan tetap dipakai sesi sampai jadwal disimpan ulang.

**Isi kuis masih draf.** Teks di `quiz.json` disalin dari draf dan belum dibaca pemilik. Begitu di-commit, teks itu ikut terbit di repo publik. Pemilik harus membacanya sebelum rilis.

## Global Constraints

- `minSdk = 26`, `targetSdk = 36`, `compileSdk` 37.1; `applicationId = "app.belajaryuk.android"`.
- Tidak ada izin baru (`ToneGenerator` tidak butuh izin; getar tidak dipakai). Tetap dilarang: `QUERY_ALL_PACKAGES`, `USE_EXACT_ALARM`, AccessibilityService, SMS, pembaca notifikasi, server, akun, analitik.
- Kuis tidak memakai jaringan. Tidak ada teks yang menyebut AI, kecerdasan buatan, atau analisis AI. Pengguna tidak melihat poin. Tidak ada tautan sumber penelitian.
- `:core` tidak mengimpor `android.*`, `androidx.*`, atau pustaka JSON. `:app` tidak bergantung pada `:spike`.
- Angka yang bisa disetel ada di `CoreConfig.kt` atau `quiz.json`. Hanya Task 2 yang mengubah `CoreConfig.kt`.
- Bahasa: setiap string antarmuka ada di `values/` (Inggris) dan `values-in/` (Indonesia). Tiap task UI memakai file string miliknya sendiri: `strings_quiz.xml` (Task 4, 6), `strings_phase.xml` (Task 5), `strings_technique.xml` (Task 7). Isi kuis ada di `quiz.json` dengan kunci `id` dan `en`.
- Warna: `docs/figma-prompt.md` dan `Theme.kt` yang ada; layar kunci selalu gelap.
- Penyimpanan: kunci JSON baru dibaca dengan `opt*` dan bawaannya null. Data bagian 2 dan 3 tetap terbaca. Satu kolom baru yang rusak menjadi null; entrinya tidak boleh hilang. `BreakPlan` melempar di `init`, jadi pembacaannya dibungkus sendiri. `org.json` hanya `put`, `get*`, `opt*`, `has`, `isNull`, `length`.
- Jawaban kuis hanya di SharedPreferences `belajaryuk`, kunci baru `quizAnswers`; `allowBackup="false"` dan `data_extraction_rules.xml` sudah mengecualikannya dari cadangan dan pemindahan.
- Aturan beku berlaku untuk `technique` dan `breakPlan`: keduanya disimpan lewat `SessionController.saveSchedule`, dan kontrol barunya `enabled = !frozen`.
- Gradle: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`, lalu `./gradlew`. `adb`: `~/Library/Android/sdk/platform-tools/adb`.
- Emulator: hanya `BelajarYuk_API_35` dan `BelajarYuk_API_26`, satu pada satu waktu, `./gradlew --stop` dulu, matikan setelah selesai. **Jangan pernah menyalakan `Pixel_API_35`.** HP asli bisa tersambung ke adb: setiap perintah `adb` memakai `-s <serial emulator>` (lihat `adb devices`, nomor emulator), dan Gradle dijalankan dengan `ANDROID_SERIAL=<serial emulator>`.
- Repo publik: berkas yang di-commit tidak memuat path rumah, nama pengguna, email, nomor seri, atau nama app terpasang.
- Cabang `tahap1-bagian4`. Pesan commit diakhiri `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Jangan push tanpa diminta.

## Kerja paralel

| Gelombang | Task | Butuh |
|---|---|---|
| 1 | 1, 2, 3 | — |
| 2 | 4, 5 | 4 butuh 1 dan 3; 5 butuh 2 dan 3 |
| 3 | 6, 7 | 6 butuh 1, 3, 4; 7 butuh 1, 2, 3, 4 (5 boleh berjalan bersamaan dengan 6 atau 7) |
| 4 | 8 | semua |

- Pasangan yang boleh paralel: (1,2), (1,3), (2,3), (4,5), (5,6), (5,7), (6,7). File yang disentuh tiap pasangan tidak bertumpuk.
- Tiap agen paralel bekerja di worktree sendiri (superpowers:using-git-worktrees) dan digabung ke `tahap1-bagian4` menurut nomor task. Task 4 dijalankan di checkout utama, karena draf kuis diabaikan git dan tidak ada di worktree.
- RAM 8 GB: paling banyak dua Gradle bersamaan.
- Task 1–7 hanya menjalankan tes JVM, lint, dan build. Semua langkah emulator ada di Task 8, berurutan.

## Review Focus

1. Jadwal dan sesi berjalan yang disimpan bagian 2 dan 3 tetap ada sesudah app diperbarui; kolom baru yang hilang atau rusak tidak menghapus entri. Task 3 (`part3DataStillDecodes`, `brokenBreakPlanKeepsTheSchedule`), Task 8 Step 3.
2. Restart HP atau mulai terlambat di tengah sesi Pomodoro: fase tidak kembali ke awal belajar. Task 2 (`rebootKeepsThePhase`, `lateStartJoinsTheScheduleRhythm`).
3. Jawaban yang dilewati, id yang tidak dikenal, atau jawaban tersimpan dari versi kuis lama: tidak crash, dan tidak dinilai dengan bobot baru. Task 1 (`tooFewAnswersGiveNoSuggestion`), Task 4 (`otherVersionGivesNoSuggestion`).
4. Bunyi fase tidak terdengar pada pembacaan pertama sesudah app hidup lagi, saat sesi berakhir, atau saat sesi baru mulai. Task 5 (`PhaseWatchTest`), Task 8 Step 4.
5. Angka fase yang salah ketik (kosong, 0, 999) tidak bisa disimpan, dan teknik atau fase jadwal beku tidak bisa diubah. Task 7 (`breakPlanOnlyFromValidNumbers`), Task 3 (`techniqueAndBreakPlanAreFrozenToo`).

## Struktur berkas

```
core/src/main/kotlin/app/belajaryuk/core/
  Quiz.kt                       (baru: tipe kuis, suggest, quizProblems, fillBreakPlan)   Task 1
  Phases.kt  CoreConfig.kt      (diubah: sessionPhase, batas fase, bunyi)                Task 2
app/src/main/assets/quiz.json   (baru)                                                    Task 4
app/src/main/kotlin/app/belajaryuk/android/
  data/     Models.kt  Codec.kt  Store.kt                                                 Task 3
  session/  SessionController.kt                                                          Task 3
  quiz/     QuizData.kt         (baru: parseQuiz, loadQuiz, suggestionFor)                Task 4
  lock/     LockWatch.kt  LockService.kt  LockActivity.kt                                 Task 5
  ui/       QuizScreen.kt (baru), HomeScreen.kt; MainActivity.kt                          Task 6
  ui/       TechniqueField.kt (baru), ScheduleScreen.kt, StartNowScreen.kt                Task 7
app/src/main/res/values{,-in}/  strings_quiz.xml (4, 6)  strings_phase.xml (5)  strings_technique.xml (7)
```

---

### Task 1: Core: kuis, penilaian, dan pemeriksaan isi

**Files:** Create `core/src/main/kotlin/app/belajaryuk/core/Quiz.kt`; Test `core/src/test/kotlin/app/belajaryuk/core/QuizTest.kt`

**Interfaces:**
- Consumes: `BreakPlan`, `CoreConfig.MIN_DURATION_MINUTES`, `CoreConfig.MAX_DURATION_MINUTES` (sudah ada).
- Produces:

```kotlin
data class Bilingual(val indonesian: String, val english: String) {
    fun pick(language: String): String          // "id" → indonesian, lainnya english
}
data class QuizOption(val id: String, val text: Bilingual, val points: Map<String, Int>)
data class QuizQuestion(val id: String, val text: Bilingual, val options: List<QuizOption>)
data class Technique(
    val id: String, val name: Bilingual, val why: Bilingual, val steps: List<Bilingual>,
    val suggestedMinutes: Int, val breakPlan: BreakPlan?,
)
data class Quiz(
    val version: Int, val minAnswered: Int, val tieOrder: List<String>,
    val questions: List<QuizQuestion>, val techniques: List<Technique>,
) { fun technique(id: String?): Technique? }
data class Suggestion(val main: Technique, val support: Technique)

fun answeredCount(quiz: Quiz, answers: Map<String, String>): Int
fun suggest(quiz: Quiz, answers: Map<String, String>): Suggestion?
fun quizProblems(quiz: Quiz): List<String>
fun fillBreakPlan(text: String, plan: BreakPlan?): String
```

Aturan:
- `answers` = id pertanyaan → id pilihan. Pasangan yang pertanyaan atau pilihannya tidak dikenal diabaikan (tidak dihitung, tidak bernilai).
- `suggest`: null bila `answeredCount < minAnswered`. Skor = jumlah `points`; urut menurut skor turun lalu posisi di `tieOrder`; `main` = pertama, `support` = kedua.
- `quizProblems` mengembalikan satu kalimat per masalah: `version < 1`; `minAnswered` di luar `1..questions.size`; id pertanyaan, pilihan per pertanyaan, atau teknik ganda; pertanyaan dengan kurang dari 2 pilihan; teks kosong di salah satu bahasa; kunci `points` yang bukan id teknik atau nilai negatif; `tieOrder` bukan permutasi id teknik; `steps` tidak tepat 3; `suggestedMinutes` di luar `MIN_DURATION_MINUTES..MAX_DURATION_MINUTES`; `{s}` atau `{b}` pada teknik tanpa `breakPlan`; placeholder yang ada di satu bahasa tetapi tidak di bahasa lain.
- `fillBreakPlan` mengganti `{s}` dengan `studyMinutes` dan `{b}` dengan `breakMinutes`; dengan `plan` null teks tidak berubah.

- [ ] **Step 1: Tulis tes.** Fixture kecil di tes: teknik `x`, `y`, `z`; `tieOrder = listOf("y", "x", "z")`; pertanyaan `q1`, `q2`, `q3`, masing-masing pilihan `a` dan `b`; `minAnswered = 2`.

```kotlin
@Test fun highestScoreIsMainSecondIsSupport()   // q1→a (x:3), q2→a (y:2) → Suggestion(x, y)
@Test fun tieUsesDataOrder()                    // x dan y sama skor → main y, support x
@Test fun tooFewAnswersGiveNoSuggestion() {
    assertNull(suggest(quiz, mapOf("q1" to "a")))
    assertNull(suggest(quiz, mapOf("q1" to "a", "q9" to "a", "q2" to "zz")))   // id asing tidak dihitung
    assertEquals(1, answeredCount(quiz, mapOf("q1" to "a", "q9" to "a")))
}
@Test fun goodDataHasNoProblems() = assertEquals(emptyList(), quizProblems(quiz))
@Test fun badDataIsReported() {
    for (bad in listOf(
        quiz.copy(minAnswered = 4), quiz.copy(tieOrder = listOf("y", "x")), quiz.copy(version = 0),
        /* pertanyaan ganda, poin untuk teknik "w", poin -1, dua langkah, teks Inggris kosong,
           suggestedMinutes 0, "{s}" pada teknik tanpa breakPlan, "{s}" hanya di teks Indonesia */
    )) assertTrue(quizProblems(bad).isNotEmpty(), bad.toString())
}
@Test fun breakPlanFillsSteps() {
    assertEquals("Belajar 25 menit, istirahat 5", fillBreakPlan("Belajar {s} menit, istirahat {b}", BreakPlan(25, 5)))
    assertEquals("Belajar {s}", fillBreakPlan("Belajar {s}", null))
    assertEquals("Belajar", Bilingual("Belajar", "Study").pick("id"))
    assertEquals("Study", Bilingual("Belajar", "Study").pick("en"))
}
```

- [ ] **Step 2:** `./gradlew :core:test` — Expected: FAIL (kompilasi).
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5:** Commit `feat(core): score the study technique quiz and check its data`

---

### Task 2: Core: fase sesi, batas fase, angka bunyi

**Files:** Modify `core/.../Phases.kt`, `core/.../CoreConfig.kt`; Test `core/.../PhasesTest.kt`

**Interfaces:**
- Consumes: `phaseAt`, `RunningSession`, `ClockReading`, `remaining`.
- Produces:

```kotlin
/** Elapsed counts from the window start, so a late start joins the schedule's rhythm and a reboot keeps it. */
fun sessionPhase(s: RunningSession, plan: BreakPlan?, now: ClockReading): Phase?
// = phaseAt(windowLength, plan, windowLength - remaining(s.timing, now)), windowLength = window.end - window.start
CoreConfig.MIN_PHASE_MINUTES = 1        // usul
CoreConfig.MAX_PHASE_MINUTES = 120      // usul
CoreConfig.PHASE_TONE_MS = 400
CoreConfig.PHASE_TONE_VOLUME = 80       // 0..100 dari volume media; usul
```

`BreakPlan.init` memakai `MIN_PHASE_MINUTES..MAX_PHASE_MINUTES` untuk kedua fase. Jangan memakai `timing.length - remaining`: sesudah restart `reconcile` memasang `SessionTiming(now, left)`, sehingga putaran akan mulai lagi.

- [ ] **Step 1: Tulis tes.** Jendela 19:30–20:30 (`Window`), `pomodoro = BreakPlan(25, 5)`.

```kotlin
@Test fun onTimeSessionFollowsThePlan()       // mulai 19:30 elapsed 0; elapsed +26 mnt → Phase(BREAK, 4 mnt)
@Test fun lateStartJoinsTheScheduleRhythm()   // timing mulai 19:40 (length 50 mnt); saat itu → Phase(STUDY, 15 mnt)
@Test fun rebootKeepsThePhase() {
    // Sesudah restart pukul 20:00: timing = SessionTiming(ClockReading(20:00, 5_000, 2), 30 mnt)
    assertEquals(Phase(PhaseKind.STUDY, m(25)), sessionPhase(running, pomodoro, ClockReading(at("20:00"), 5_000, 2)))
    assertEquals(Phase(PhaseKind.BREAK, m(5)), sessionPhase(running, pomodoro, ClockReading(at("20:25"), 1_505_000, 2)))
}
@Test fun noPlanIsOneStudyPhaseAndEndIsNull() // plan null → STUDY sisa sesi; sesudah 20:30 → null
@Test fun phaseLengthBounds() {
    assertFailsWith<IllegalArgumentException> { BreakPlan(121, 5) }
    assertFailsWith<IllegalArgumentException> { BreakPlan(25, 121) }
    BreakPlan(120, 120)
}
```

- [ ] **Step 2:** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS, termasuk `PhasesTest` lama.
- [ ] **Step 5:** Commit `feat(core): session phases that survive a reboot`

---

### Task 3: Simpan teknik, jeda, dan jawaban kuis

**Files:** Modify `app/.../data/Models.kt`, `data/Codec.kt`, `data/Store.kt`, `session/SessionController.kt`, `MainActivity.kt`, `ui/StartNowScreen.kt`; Test `app/src/test/.../data/CodecTest.kt`, `session/SessionPlanTest.kt`, `session/ScheduleChangesTest.kt`

**Interfaces:**
- Consumes: `BreakPlan` (sudah ada).
- Produces:

```kotlin
data class Schedule(..., web: WebAllow = WebAllow(), val technique: String? = null, val breakPlan: BreakPlan? = null)
data class ActiveSession(..., web: WebAllow = WebAllow(), val breakPlan: BreakPlan? = null)
data class QuizAnswers(val version: Int, val completedAt: Instant, val answers: Map<String, String>)
Codec.encodeQuizAnswers(a: QuizAnswers): String
Codec.decodeQuizAnswers(json: String?): QuizAnswers?        // null bila rusak; tidak pernah melempar
Store.quizAnswers: QuizAnswers?                             // kunci "quizAnswers", apply()
SessionController.startNow(subject, intention, minutes, allowedApps, web: WebAllow, breakPlan: BreakPlan?): Boolean
StartNowScreen(onStart: (subject, intention, minutes, allowedApps, web, breakPlan: BreakPlan?) -> Int?, ...)
```

Kunci JSON: di jadwal `technique` (teks, ditiadakan bila null) dan `breakPlan` (`{"study": n, "break": n}`, ditiadakan bila null); di sesi `breakPlan`. Dibaca dengan `opt`; tipe salah atau `BreakPlan` yang melempar menjadi null tanpa menggugurkan jadwal atau sesi (dibungkus sendiri, bukan oleh `runCatching` milik `list()`). Teknik kosong atau bukan teks → null. Jawaban kuis: `{"version": n, "completedAt": ms, "answers": {"goal": "a"}}`; `version` atau `completedAt` rusak → null; satu nilai jawaban yang bukan teks dilewati sendiri. `planSync` menyalin `breakPlan` dari jadwal saat `Start`. `startNow` menyimpannya ke sesi. `StartNowScreen` sementara memanggil `onStart(..., null)` (Task 7 menyambungnya); `MainActivity` meneruskannya ke `startNow`.

- [ ] **Step 1: Tulis tes**

```kotlin
@Test fun part3DataStillDecodes() {
    // JSON jadwal dan sesi persis bentuk bagian 3: dengan "sites", "google", "youtube", tanpa kunci baru.
    assertNull(schedule.technique); assertNull(schedule.breakPlan); assertNull(session.breakPlan)
    assertEquals(WebAllow(setOf("a.org"), true, emptyList()), schedule.web)
}
@Test fun techniqueAndBreakPlanRoundTrip()     // jadwal ("pomodoro", BreakPlan(25, 5)) dan sesi (BreakPlan(50, 10))
@Test fun brokenBreakPlanKeepsTheSchedule() {
    for (bad in listOf("""{"study":0,"break":5}""", "\"x\"", """{"study":"25","break":5}""", """{"study":25}"""))
        // jadwal tetap terbaca, breakPlan null; "technique":5 → technique null
}
@Test fun brokenBreakPlanKeepsTheSession()   // sama untuk sesi: decodeSession tidak null, breakPlan null (kunci tidak boleh hilang)
@Test fun quizAnswersRoundTrip()
@Test fun brokenQuizAnswers() {
    assertNull(Codec.decodeQuizAnswers("x")); assertNull(Codec.decodeQuizAnswers(null))
    assertNull(Codec.decodeQuizAnswers("""{"completedAt":1,"answers":{}}"""))
    assertEquals(mapOf("goal" to "a"),
        Codec.decodeQuizAnswers("""{"version":1,"completedAt":1,"answers":{"goal":"a","exam":3}}""")?.answers)
}
```

`SessionPlanTest`: `scheduledSessionCarriesItsBreakPlan` (jadwal dengan `BreakPlan(25, 5)` yang jatuh tempo → sesi dengan `BreakPlan(25, 5)`; nilai bawaan membuat kompiler diam bila lupa disalin, seperti `web`). `ScheduleChangesTest`: `techniqueAndBreakPlanAreFrozenToo` (pada `warned`, draf yang hanya mengubah `technique` dan `breakPlan` → `Frozen`; pada `before` → `Applied` dengan nilai baru tersimpan).

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` — Expected: PASS, BUILD SUCCESSFUL.
- [ ] **Step 5:** Commit `feat(app): store technique, break plan and quiz answers`

---

### Task 4: File data kuis

Dijalankan di checkout utama (draf ada di sana).

**Files:** Create `app/src/main/assets/quiz.json`, `app/.../quiz/QuizData.kt`, `app/src/main/res/values/strings_quiz.xml`, `values-in/strings_quiz.xml`; Test `app/src/test/.../quiz/QuizDataTest.kt`

**Interfaces:**
- Consumes: Task 1 (`Quiz`, `Technique`, `Bilingual`, `quizProblems`, `suggest`), Task 3 (`QuizAnswers`).
- Produces:

```kotlin
fun parseQuiz(json: String): Quiz                    // IllegalArgumentException berisi semua masalah
fun loadQuiz(context: Context): Quiz                 // aset "quiz.json", diurai sekali per proses
fun suggestionFor(quiz: Quiz, stored: QuizAnswers?): Suggestion?   // null bila null atau versi lain
// strings_quiz.xml: quiz_content_language = "en" (values), "id" (values-in)
```

Bentuk file (kunci teks `id` = Indonesia, `en` = Inggris; poin 0 tidak ditulis):

```json
{ "version": 1, "min_answered": 6,
  "tie_order": ["active_recall", "spaced_repetition", "practice_questions", "interleaving", "feynman", "pomodoro"],
  "techniques": [ { "id": "pomodoro", "minutes": 60, "break_plan": { "study": 25, "break": 5 },
                    "name": { "id": "Teknik Pomodoro", "en": "Pomodoro Technique" },
                    "why": { "id": "…", "en": "…" }, "steps": [ { "id": "…", "en": "…" } ] } ],
  "questions": [ { "id": "goal", "text": { "id": "…", "en": "…" },
                   "options": [ { "id": "a", "text": { "id": "…", "en": "…" },
                                  "points": { "active_recall": 3, "spaced_repetition": 2 } } ] } ] }
```

Isi disalin dari draf: pertanyaan dan poin dari §1, teks hasil dan saran lama dari §2, urutan seri dan `min_answered` dari §3. Urutan teknik di file mengikuti draf (AR, SR, PO, FE, PQ, IL). Id pertanyaan: lihat keputusan 14. `parseQuiz` membaca tipe dengan ketat seperti `Codec` (tipe salah = masalah, bukan nilai bawaan), lalu `quizProblems`; ada masalah → `IllegalArgumentException`. Tes di bawah menjamin file yang dikirim lolos, jadi lemparan saat jalan hanya terjadi pada build yang rusak.

- [ ] **Step 1: Tulis tes.** Tes membaca `File("src/main/assets/quiz.json")`. Helper `answers("aaaaaaacabba")` memetakan huruf ke-n ke id pertanyaan ke-n.

```kotlin
@Test fun shippedQuizIsValid() {
    // 12 pertanyaan × 4 pilihan; 6 teknik; version 1; minAnswered 6;
    // hanya pomodoro punya breakPlan = BreakPlan(25, 5); "{s}" dan "{b}" ada di kedua bahasa langkah Pomodoro
}
@Test fun shippedWeightsMatchTheDraftTotals() {
    // jumlah semua poin per teknik: AR 29, SR 30, PO 30, FE 29, PQ 29, IL 30
    // jumlah poin tertinggi per pertanyaan: AR 19, SR 18, PO 16, FE 22, PQ 24, IL 21
}
@Test fun shippedQuizMatchesTheDraftExamples() {
    val expected = mapOf(
        "aaaaaaacabba" to ("active_recall" to "spaced_repetition"),
        "aadacbbaacaa" to ("spaced_repetition" to "active_recall"),
        "daaadaaabaaa" to ("pomodoro" to "active_recall"),        // AR dan SR seri 10: urutan seri
        "bbccdaddcdab" to ("feynman" to "interleaving"),
        "ccccadcdbccc" to ("practice_questions" to "interleaving"),
        "acccbccbcdcd" to ("interleaving" to "practice_questions"),
    )
}
@Test fun brokenFileIsRefused()   // parseQuiz("{}"), poin bertipe teks, teks "en" hilang → IllegalArgumentException
@Test fun otherVersionGivesNoSuggestion() {
    // suggestionFor(quiz, QuizAnswers(1, t, answers("aaaaaaacabba")))?.main?.id == "active_recall"
    // version 2 → null; null → null
}
@Test fun noTextCallsTheSuggestionAi() {
    // quiz.json dan semua src/main/res/values*/strings*.xml:
    // tidak cocok Regex("\\bAI\\b") dan tidak memuat (abaikan huruf besar) "kecerdasan buatan", "artificial intelligence"
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Tulis `QuizData.kt`, string bahasa, lalu `quiz.json`.
- [ ] **Step 4:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug` — Expected: PASS, lint 0 error.
- [ ] **Step 5:** Commit `feat(app): ship the quiz as a bilingual data file`. Pesan commit menyebut bahwa teks masih draf yang belum dibaca pemilik.

---

### Task 5: Fase di layar kunci dan bunyi pergantian

**Files:** Modify `app/.../lock/LockWatch.kt`, `lock/LockService.kt`, `lock/LockActivity.kt`, `session/Receivers.kt`; Create `values/strings_phase.xml`, `values-in/strings_phase.xml`; Test `app/src/test/.../lock/PhaseWatchTest.kt`

**Interfaces:**
- Consumes: `sessionPhase`, `Phase`, `PhaseKind`, `CoreConfig.PHASE_TONE_MS`, `PHASE_TONE_VOLUME` (Task 2); `ActiveSession.breakPlan` (Task 3); `formatRemaining`.
- Produces: `internal class PhaseWatch { fun changed(window: Window, kind: PhaseKind?): Boolean }` — benar hanya bila jendela sama dengan pembacaan sebelumnya dan jenis fase berganti dari satu fase ke fase lain. `LockService.checkPhase()` (companion, seperti `lockInFront()`; tidak berbuat apa-apa tanpa service).

Service: `Runnable` sendiri (`phaseTick`), dimulai di `onStartCommand` bersama `heartbeat` (dengan `removeCallbacks(phaseTick)` lebih dulu, seperti `beat` dan `poll`) dan dihentikan di `onDestroy`. `SessionReceiver.onReceive` memanggil `LockService.checkPhase()` sesudah `sync()`: alarm penjaga (`ELAPSED_REALTIME_WAKEUP`, tiap `GUARD_SECONDS`) membangunkan CPU, sedangkan timer `Handler` berhenti saat CPU tidur. `checkPhase()` menjalankan `phaseTick` sekarang; `PhaseWatch` mencegah bunyi ganda. Tiap jalan: baca sesi; `phase = sessionPhase(s.running, s.breakPlan, readClock(this))`; `if (phaseWatch.changed(...)) playTone()`; bila `breakPlan != null` dan `phase != null`, pasang lagi tepat sesudah `phase.remaining`. Tidak bergantung pada `poll` (yang mungkin dihentikan saat layar mati, lihat bawaan bagian 2). `playTone`: `ToneGenerator(AudioManager.STREAM_MUSIC, PHASE_TONE_VOLUME)`, nada `TONE_PROP_BEEP2` selama `PHASE_TONE_MS`, `release()` lewat `handler` sesudahnya; `RuntimeException` ditangkap.

Layar kunci (hanya bila `breakPlan != null`), di bawah angka sisa sesi: label fase (`lock_phase_study` "Study" / "Belajar", `lock_phase_break` "Break. The lock stays on." / "Istirahat. Kunci tetap menyala.") dengan `liveRegion = Polite`, dan di baris terpisah sisa fase (`lock_phase_left` "%1$s left in this phase" / "%1$s lagi di fase ini"), yang diperbarui tiap detik tanpa liveRegion. Fase dihitung di ticker yang sudah ada.

- [ ] **Step 1: Tulis tes**

```kotlin
@Test fun firstReadingIsSilent()          // changed(w, STUDY) pertama → false
@Test fun studyToBreakAndBackSound()      // STUDY, STUDY, BREAK → true; BREAK → false; STUDY → true
@Test fun sessionEndIsSilent()            // STUDY lalu null → false
@Test fun newSessionStartsSilent()        // jendela w1 BREAK, lalu w2 STUDY → false
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 5:** Commit `feat(app): show study and break phases and sound the change`

---

### Task 6: Layar kuis dan hasil

**Files:** Create `app/.../ui/QuizScreen.kt`; Modify `MainActivity.kt`, `ui/HomeScreen.kt`, `values/strings_quiz.xml`, `values-in/strings_quiz.xml`; Test `app/src/test/.../ScreenSaveTest.kt`, `app/src/test/.../ui/QuizFlowTest.kt`

**Interfaces:**
- Consumes: `loadQuiz`, `suggestionFor`, `R.string.quiz_content_language` (Task 4); `suggest`, `answeredCount`, `fillBreakPlan`, `Bilingual.pick` (Task 1); `Store.quizAnswers`, `QuizAnswers` (Task 3).
- Produces: `Screen.Quiz` (data object, disimpan sebagai `"Quiz"`); `@Composable fun QuizScreen(onDone: () -> Unit)`; `HomeScreen(..., onQuiz: () -> Unit)`;

```kotlin
/** Only known question/option pairs; null when none: a quiz with nothing answered is not stored. */
internal fun finishedAnswers(quiz: Quiz, answers: Map<String, String>, now: Instant): QuizAnswers?
```

Alur (state di `rememberSaveable`: halaman dan jawaban sebagai `ArrayList` `"q=o"`, supaya putar layar tidak menghapusnya):
- Masuk: bila `suggestionFor(quiz, store.quizAnswers)` ada → halaman hasil dari jawaban itu; bila tidak → pembuka.
- Pembuka: judul, kalimat pembuka dengan jumlah pertanyaan dari data (plural), "Jawabanmu hanya disimpan di HP ini.", kalimat penegas, tombol "Mulai" dan "Lewati kuis" (`onDone`, tidak menyimpan apa pun).
- Pertanyaan: "Pertanyaan n dari 12", teks, empat pilihan (`selectable`, `Role.RadioButton`, pilihan sebelumnya tampak terpilih); memilih langsung lanjut; "Lewati pertanyaan ini" lanjut tanpa jawaban; "Lewati kuis" keluar tanpa menyimpan. Back = pertanyaan sebelumnya; di pertanyaan pertama kembali ke pembuka.
- Sesudah pertanyaan terakhir: `finishedAnswers(...)` disimpan ke `store.quizAnswers` bila tidak null; tampil hasil.
- Hasil tanpa saran: "Jawab setidaknya %d pertanyaan agar kami bisa memberi saran." (`minAnswered` dari data) dan "Kamu bisa memilih teknik sendiri saat membuat jadwal."; tombol "Ulangi kuis" dan "Ke beranda".
- Hasil dengan saran: judul, untuk teknik utama dan pendukung: nama, "Mengapa ini bisa membantu", tiga langkah (`fillBreakPlan` dengan `breakPlan` teknik itu), "Saran lama sesi: %d menit", dan "%1$d menit belajar, %2$d menit istirahat" bila punya `breakPlan`; lalu penutup, penegas, "Ulangi kuis", "Ke beranda". Tidak ada poin.
- Teks layar mengikuti tabel draf §0 dan penegas draf §3, di `strings_quiz.xml` dua bahasa; angka 12 dan 6 tidak ditulis langsung.
- `MainActivity`: `screenFromSaved` mengenal `Screen.Quiz`; `Setup.onDone` membaca `first = !store.settings.welcomed` sebelum menyetel `welcomed`, lalu `leaveSetup(if (first) Screen.Quiz else Screen.Home)`; `QuizScreen(onDone = { screen = Screen.Home })`.
- Beranda: `OutlinedButton` "Kuis teknik belajar" di atas tombol Pengaturan.

- [ ] **Step 1: Tulis tes.** `ScreenSaveTest`: tambahkan `Screen.Quiz` ke `everyScreenButDoneComesBack`, dan di `unknownTextComesBackAsHome` ganti `"Quiz"` dengan `"Nope"` (tes lama memakai `"Quiz"` sebagai teks yang tidak dikenal). `QuizFlowTest` (memakai `parseQuiz(File("src/main/assets/quiz.json").readText())`):

```kotlin
@Test fun nothingAnsweredIsNotStored() = assertNull(finishedAnswers(quiz, emptyMap(), t))
@Test fun finishedKeepsOnlyKnownAnswersAndTheVersion() {
    val a = assertNotNull(finishedAnswers(quiz, mapOf("goal" to "a", "goal2" to "a", "exam" to "z"), t))
    assertEquals(QuizAnswers(1, t, mapOf("goal" to "a")), a)
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi. Setiap pilihan dan tombol terbaca TalkBack; judul tiap halaman `heading()`.
- [ ] **Step 4:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 5:** Commit `feat(app): study technique quiz and its suggestion`

---

### Task 7: Teknik dan fase di jadwal dan "Mulai sekarang"

**Files:** Create `app/.../ui/TechniqueField.kt`, `values/strings_technique.xml`, `values-in/strings_technique.xml`; Modify `ui/ScheduleScreen.kt`, `ui/StartNowScreen.kt`; Test `app/src/test/.../ui/TechniqueChoiceTest.kt`

**Interfaces:**
- Consumes: `loadQuiz`, `suggestionFor`, `quiz_content_language` (Task 4); `Technique`, `Quiz.technique` (Task 1); `Schedule.technique`, `Schedule.breakPlan`, `StartNowScreen.onStart(..., breakPlan)`, `Store.quizAnswers` (Task 3); `CoreConfig.MIN_PHASE_MINUTES`, `MAX_PHASE_MINUTES` (Task 2).
- Produces:

```kotlin
/** Null when [technique] has no break plan, or when the typed minutes are not a valid plan. */
internal fun breakPlanFrom(technique: Technique?, study: String, rest: String): BreakPlan?
@Composable fun TechniqueField(
    technique: String?, study: String, rest: String, enabled: Boolean,
    onTechnique: (String?) -> Unit, onStudy: (String) -> Unit, onRest: (String) -> Unit,
)
```

- Pilihan: "Tanpa teknik" lalu enam teknik dalam urutan file data, nama dalam bahasa app (`selectable`, `Role.RadioButton`). Id yang tidak dikenal tampil sebagai "Tanpa teknik".
- Bila teknik terpilih punya `breakPlan`: dua kolom angka "Menit belajar" dan "Menit istirahat" (isi awal: `breakPlan` jadwal, atau milik teknik), `isError` bila `breakPlanFrom` null, dan keterangan "Istirahat terhitung di dalam lama sesi. Kunci tetap menyala saat istirahat." Memilih teknik lain mengisi ulang kolom dari teknik itu.
- `ScheduleScreen`: state `technique`, `studyText`, `restText` di `rememberSaveable`; jadwal lama memakai nilainya, jadwal baru memakai `suggestionFor(quiz, store.quizAnswers)?.main?.id`. Draf `Schedule(..., web, technique, breakPlanFrom(...))`; tombol Simpan `enabled = !frozen && planOk` dengan `planOk = quiz.technique(technique)?.breakPlan == null || breakPlanFrom(...) != null`. Kontrol `TechniqueField` `enabled = !frozen`.
- `StartNowScreen`: sama, bawaan dari saran kuis; tombol Mulai juga butuh `planOk`; `onStart(..., breakPlanFrom(...))`. Chip "salin dari jadwal" menyalin teknik dan fase juga, dan `selected` ikut membandingkannya.

- [ ] **Step 1: Tulis tes** (teknik diambil dari `quiz.json` yang dikirim):

```kotlin
@Test fun breakPlanOnlyForTechniquesWithBreaks() {
    assertEquals(BreakPlan(30, 10), breakPlanFrom(pomodoro, "30", "10"))
    assertNull(breakPlanFrom(activeRecall, "25", "5"))
    assertNull(breakPlanFrom(null, "25", "5"))
}
@Test fun breakPlanOnlyFromValidNumbers() {
    for ((s, b) in listOf("" to "5", "0" to "5", "25" to "121", "abc" to "5", "999" to "5"))
        assertNull(breakPlanFrom(pomodoro, s, b), "$s/$b")
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 5:** Commit `feat(app): choose a technique and its break plan per session`

---

### Task 8: Verifikasi akhir di emulator dan dokumen

**Files:** Create `docs/superpowers/notes/2026-12-uji-bagian4.md`; Modify spec §4.5, `docs/superpowers/rencana-utama.md`

Semua langkah emulator berurutan, satu emulator pada satu waktu. `SERIAL` = serial emulator dari `adb devices`; setiap `adb` memakai `-s $SERIAL`.

- [ ] **Step 1:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` — Expected: BUILD SUCCESSFUL, 0 tes gagal, lint 0 error.
- [ ] **Step 2:** `ANDROID_SERIAL=$SERIAL ./gradlew :app:connectedDebugAndroidTest` di `BelajarYuk_API_35`, lalu di `BelajarYuk_API_26` — Expected: PASS (tes perangkat bagian 3 tetap lulus).
- [ ] **Step 3: Pembaruan di atas data lama** (API 35): buat APK dari `main` di worktree sementara di luar repo, pasang, buat jadwal dengan situs dan video, mulai sesi manual; lalu `adb -s $SERIAL install -r` APK cabang. Expected: jadwal dan sesi masih ada, kunci jalan, jadwal tampil "Tanpa teknik".
- [ ] **Step 4: Uji jalan API 35** (catat LULUS/GAGAL/TIDAK DIUJI per butir):
  - Pasang bersih: Sambutan → Izin → Kuis tampil. Jawab 12 → hasil dua teknik dengan langkah Pomodoro berisi angka (pakai jawaban `daaadaaabaaa`). Putar layar di tengah kuis: jawaban tetap.
  - Lewati 7 pertanyaan → pesan "setidaknya 6", tanpa saran. "Lewati kuis" di tengah → jawaban tersimpan sebelumnya tetap (buka lagi dari Beranda: hasil lama tampil).
  - Ganti bahasa ID/EN: isi kuis, hasil, dan nama teknik ikut berganti.
  - Jadwal baru memilih teknik hasil kuis; Pomodoro dengan fase 2/1 menit dan sesi 5 menit: label fase dan sisa fase berganti; bunyi terdengar di tiap pergantian dengan Jangan Ganggu app menyala; kunci tetap saat istirahat (Home → kunci kembali); sesi berakhir di tengah istirahat tanpa bunyi tambahan; layar mati saat pergantian (dicatat, tetapi emulator tidak tidur seperti HP: bunyi dengan layar mati masuk daftar uji HP asli); `adb -s $SERIAL reboot` di tengah sesi → fase berlanjut, tanpa bunyi saat app hidup lagi.
  - Jadwal beku (dalam 5 menit sebelum mulai): pilihan teknik dan kolom fase tidak bisa diubah.
  - "Mulai sekarang": salin dari jadwal ikut menyalin teknik dan fase.
- [ ] **Step 5: Uji jalan API 26:** kuis dalam bahasa Indonesia sampai hasil; sesi Pomodoro 2/1 menit dengan Jangan Ganggu: label fase dan bunyi. Bila bunyi media tidak terdengar di salah satu versi, ganti ke `STREAM_ALARM`, ulangi, dan catat.
- [ ] **Step 6: Dokumen.** Tulis hasil ke `2026-12-uji-bagian4.md`. Di spec §4.5 tambahkan "Yang diputuskan atau baru diketahui saat bagian 4 dibangun" berisi keputusan 1–24 (tetap bertanda usul) dan batas bunyi saat Doze. Di `rencana-utama.md` tandai bagian 4, tulis bahwa isi kuis masih menunggu bacaan pemilik, dan tulis daftar uji yang butuh HP asli.
- [ ] **Step 7:** Commit `docs: record stage 1 part 4 verification`. Jangan push atau membuat PR tanpa diminta.

---

## Ditunda (tidak dikerjakan di bagian ini)

- Semua butir `2026-12-bawaan-bagian-2-3.md` dan `2026-12-bawaan-bagian-3-4.md`. Yang memengaruhi bagian ini: pemeriksaan layar 2 Hz yang tetap jalan saat layar mati (bunyi sengaja memakai timer sendiri), dan menit belajar yang kurang hitung sesudah restart.
- Fase di notifikasi sesi, di browser, dan di pemutar (bunyi tetap terdengar di sana).
- Langkah teknik di layar kunci; layar riwayat jawaban; tombol menghapus jawaban kuis.
- Menit istirahat tidak dikurangi di layar selesai (keputusan 23).
- Uji di HP asli: bunyi saat Doze, volume, dan Jangan Ganggu pabrikan.
