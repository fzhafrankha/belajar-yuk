# Belajar Yuk! Tahap 1, Bagian 3: Browser Belajar dan YouTube — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Saat sesi, pengguna bisa membuka situs yang didaftarkan (dan pencarian Google bila dipilih) serta memutar video dan playlist YouTube yang didaftarkan, tanpa keluar dari kunci.

**Architecture:** Keputusan "muat, putar, atau blokir" adalah fungsi murni di `:core`. Browser dan pemutar adalah layar Compose di dalam `LockActivity` (seperti `ExitScreen`), sehingga halaman tetap ada saat pengguna kembali dari app lain. Daftar situs dan video disimpan per jadwal dan disalin ke sesi saat sesi dimulai.

**Tech Stack:** seperti bagian 2. Android `WebView`. Dependensi baru hanya untuk tes perangkat `:app`: `androidx.test:runner` dan `androidx.test.ext:junit` (versi stabil terbaru dari Google Maven, dicatat di `gradle/libs.versions.toml`).

**Spec:** `docs/superpowers/specs/2026-12-03-belajar-yuk-android-tahap1-design.md` (§4.1, §4.3)

**Baca juga:** `docs/superpowers/notes/2026-12-bawaan-bagian-2-3.md` dan `2026-12-youtube-ketentuan.md`. `spike/.../PlayerActivity.kt` sudah memutar video dan playlist di Android 15.

**Di luar bagian ini:** kuis dan fase istirahat (bagian 4), suara (bagian 5), Google Play (ditunda atas permintaan pengguna).

## Global Constraints

- `minSdk = 26`, `targetSdk = 36`, `compileSdk` 37.1; `applicationId = "app.belajaryuk.android"`.
- Izin baru satu: `android.permission.INTERNET` (di bagian 2 dilarang karena belum dibutuhkan). Tetap dilarang: `QUERY_ALL_PACKAGES`, `USE_EXACT_ALARM`, AccessibilityService, SMS, pembaca notifikasi, server, akun, analitik, oEmbed, YouTube Data API.
- `usesCleartextTraffic` tidak diubah (HTTP polos diblokir platform); alamat `http://` dinaikkan ke `https://` sebelum dimuat **(usul)**.
- `:core` tidak mengimpor `android.*` atau `androidx.*`. `:app` tidak bergantung pada `:spike`.
- Angka yang bisa disetel tinggal di `CoreConfig.kt`.
- Pemutar YouTube: hanya sematan resmi; tidak ada yang digambar di atasnya; ukuran minimal 200×200 dp; hanya parameter `rel=0` dan `origin`; Referer dan `origin` = `https://` + `packageName` lewat `loadDataWithBaseURL`; syarat ketukan (`mediaPlaybackRequiresUserGesture`) tidak dimatikan; halaman youtube.com tidak pernah dimuat di WebView; tidak ada yang diblokir di dalam pemutar.
- Penyimpanan: kunci JSON baru dibaca dengan `opt*` dan bawaannya kosong. Data bagian 2 harus tetap terbaca. `org.json` hanya `put`, `get*`, `opt*`, `has`, `isNull`, `length`.
- Browser dan pemutar membaca daftar dari sesi, tidak pernah dari jadwal.
- Bahasa: setiap string ada di `values/` (Inggris) dan `values-in/` (Indonesia).
- Warna: `docs/figma-prompt.md`; layar kunci, browser, dan pemutar selalu gelap.
- Gradle: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`, lalu `./gradlew`. `adb`: `~/Library/Android/sdk/platform-tools/adb`.
- Emulator: hanya `BelajarYuk_API_35` dan `BelajarYuk_API_26`, satu pada satu waktu, `./gradlew --stop` dulu, matikan setelah selesai. **Jangan pernah menyalakan `Pixel_API_35`.** HP asli hanya dipakai bila pengguna memintanya.
- Repo publik: berkas yang di-commit tidak memuat path rumah, nama pengguna, email, nomor seri, atau nama app terpasang.
- Cabang `tahap1-bagian3`. Pesan commit diakhiri `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Jangan push tanpa diminta.

## Review Focus

1. Jadwal dan sesi berjalan yang disimpan bagian 2 tetap ada sesudah app diperbarui. Task 4 (`part2DataStillDecodes`).
2. Situs yang diizinkan mengalihkan, membuka jendela baru, mengirim formulir, atau memuat iframe ke host lain: tetap diblokir. Task 3 (`decidePage`), Task 6 (tes perangkat dan Step 7).
3. Tautan YouTube berspasi, terbungkus redirect Google, `/shorts/`, channel, atau video dengan `list=`: tidak pernah memutar yang tidak terdaftar. Task 2, Task 3.
4. Tautan keluar dari pemutar saat tidak ada app yang menanganinya: tidak crash, kunci tetap berlaku. Task 7.
5. `intent:`, `market:`, `tel:`, `file:`, dan unduhan di situs yang diizinkan: tidak membuka apa pun. Task 3 (`onlyWebAddressesLoad`), Task 6.

## Struktur berkas

```
core/src/main/kotlin/app/belajaryuk/core/
  YouTubeRules.kt  SiteRules.kt  AppRules.kt  CoreConfig.kt   (diubah)
  WebRules.kt                                                 (baru: WebAllow, decidePage, playerHtml)
app/src/main/kotlin/app/belajaryuk/android/
  data/    Models.kt  Codec.kt                                (diubah)
  ui/      WebAllowEditor.kt (baru), ScheduleScreen.kt, StartNowScreen.kt, AppPicker.kt
  lock/    BrowserScreen.kt, WebGate.kt, PlayerScreen.kt (baru), LockActivity.kt
app/src/androidTest/kotlin/app/belajaryuk/android/lock/WebGateTest.kt   (baru)
```

---

### Task 1: Rapikan dokumen sebelum kode

**Files:** Modify `docs/superpowers/notes/2026-12-bawaan-bagian-2-3.md`, `2026-12-uji-bagian2.md`, `2026-12-uji-hp-asli.md`, `docs/superpowers/rencana-utama.md`

Ganti setiap kode R dengan kata biasa (daftar keputusan aslinya sudah dihapus; ini artinya):

| Kode | Arti |
|---|---|
| R31 | Daftar terbaru dengan navigasi gestur di Android 15 tidak pasti dilempar kembali (batas yang diterima). |
| R34 | Bila layar kunci tidak bisa tampil sekitar 10 detik, penutup dilepas, sesi ditandai terputus, dan peringatan muncul. |
| R40 | Peringatan 5 menit yang sudah ditutup tidak muncul lagi. |
| R43 | Pilihan app pesan terkunci sejak peringatan jadwal muncul. |
| R44 | Saat Pengaturan terkunci hanya karena jadwal segera mulai, yang tampil adalah teks `messenger_locked`. |

- [ ] **Step 1:** `grep -rnE '\bR(31|34|40|43|44)\b' docs/superpowers/notes docs/superpowers/rencana-utama.md` dan ganti tiap temuan dengan kalimat dari tabel (boleh diringkas sesuai konteks). Di `rencana-utama.md` hapus butir tentang kode R.
- [ ] **Step 2:** Di `2026-12-uji-bagian2.md` tandai pernyataan usang: langkah 5 mengukur penjaga lama (45 dtk, alarm allow-while-idle; yang berubah sesudahnya adalah jenis alarmnya, bukan selangnya), dan kalimat yang menyebut alarm presisi atau kuota "perlu keputusan" sudah diputuskan di "Perbaikan akhir". Beri catatan di tempatnya; jangan mengubah hasil uji.
- [ ] **Step 3:** Run: grep yang sama. Expected: tidak ada hasil.
- [ ] **Step 4:** Commit `docs: replace dangling decision codes and mark stale verification notes`

---

### Task 2: Aturan YouTube tanpa channel, dan pendaftaran tautan

**Files:** Modify `core/.../YouTubeRules.kt`; Test `core/.../YouTubeRulesTest.kt`

**Interfaces:**
- Consumes: `unwrapGoogleRedirect(url: String): String`.
- Produces:

```kotlin
data class YouTubeAllow(val videoIds: Set<String> = emptySet(), val playlistIds: Set<String> = emptySet())
// YouTubeDecision: PlayVideo(videoId), PlayPlaylist(playlistId), Block. PlayChannelUploads dihapus.
data class YouTubeItem(val id: String, val isPlaylist: Boolean, val label: String = "")
sealed interface YouTubeRegistration {
    data class Item(val item: YouTubeItem) : YouTubeRegistration
    data object Channel : YouTubeRegistration
    data object Invalid : YouTubeRegistration
}
fun registerYouTube(input: String, label: String = ""): YouTubeRegistration
```

`YouTubeTarget.Channel` tetap ada (untuk pesan "daftarkan playlist-nya") dan selalu `Block`. `registerYouTube`: pangkas spasi, tambahkan `https://` bila tanpa skema, buka redirect Google, lalu `parseYouTube`. Video dengan `list=` mendaftarkan videonya saja. Label dipangkas.

- [ ] **Step 1: Ubah tes.** Hapus asersi `channelKeys` dan `PlayChannelUploads` (asersi channel menjadi `Block`). Tambahkan:

```kotlin
@Test fun videoseriesEmbedIsItsPlaylist() = assertEquals(
    YouTubeTarget.Playlist("PL1"), parseYouTube("https://www.youtube.com/embed/videoseries?list=PL1"))
@Test fun registrationTakesPastedLinks() {
    val video = YouTubeRegistration.Item(YouTubeItem(v, isPlaylist = false, label = "Bab 1"))
    assertEquals(video, registerYouTube("  youtu.be/$v?si=abc ", " Bab 1 "))
    assertEquals(video, registerYouTube("https://www.google.com/url?q=https://youtu.be/$v", "Bab 1"))
    assertEquals(YouTubeRegistration.Item(YouTubeItem(v, false)), registerYouTube("https://www.youtube.com/watch?v=$v&list=PL1"))
    assertEquals(YouTubeRegistration.Item(YouTubeItem("PL1", true)), registerYouTube("https://www.youtube.com/playlist?list=PL1"))
}
@Test fun registrationRefusesChannelsShortsAndOthers() {
    assertEquals(YouTubeRegistration.Channel, registerYouTube("https://youtube.com/@jawed"))
    for (bad in listOf("https://youtube.com/shorts/$v", "https://example.com/watch?v=$v", "halo", ""))
        assertEquals(YouTubeRegistration.Invalid, registerYouTube(bad), bad)
}
```

(`v` adalah ID 11 karakter yang sudah dipakai tes lama.)

- [ ] **Step 2:** `./gradlew :core:test` — Expected: FAIL (kompilasi).
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS.
- [ ] **Step 5:** Commit `feat(core): register YouTube videos and playlists, drop channel playback`

---

### Task 3: Aturan web: domain, halaman, pemutar, versi WebView

**Files:** Create `core/.../WebRules.kt`; Modify `core/.../SiteRules.kt`, `CoreConfig.kt`; Test `core/.../WebRulesTest.kt`, `SiteRulesTest.kt`

**Interfaces:**
- Consumes: Task 2; `normalizeDomain`, `isSiteAllowed`, `unwrapGoogleRedirect`.
- Produces:

```kotlin
data class WebAllow(val sites: Set<String> = emptySet(), val google: Boolean = false, val youtube: List<YouTubeItem> = emptyList()) {
    val isEmpty: Boolean
    fun youTubeAllow(): YouTubeAllow
}
sealed interface DomainRegistration {
    data class Site(val domain: String, val broad: Boolean) : DomainRegistration
    data object Google : DomainRegistration
    data object YouTube : DomainRegistration
    data object Invalid : DomainRegistration
}
fun registerDomain(input: String): DomainRegistration
sealed interface PageDecision {
    data class Load(val url: String) : PageDecision
    data class Play(val play: YouTubeDecision) : PageDecision
    data object Block : PageDecision
}
fun decidePage(url: String, web: WebAllow): PageDecision
fun playerHtml(play: YouTubeDecision, origin: String): String?      // null untuk Block
fun webViewSupportsPlayer(versionName: String?): Boolean
fun typedAddress(input: String): String?   // alamat ketikan jadi https://, host punycode; null bila kosong atau tanpa titik
fun isBroadDomain(domain: String): Boolean
const val GOOGLE_HOME_URL = "https://www.google.com/"
```

Aturan:
- `normalizeDomain` mengubah nama beraksara non-Latin ke punycode (`java.net.IDN.toASCII`) sebelum diperiksa.
- `broad` benar bila domain terdiri dari dua label, label kedua dua huruf, dan label pertama salah satu dari `co com ac or go sch web my biz net org gov edu mil ne` (lingkupnya seluruh akhiran, misalnya `co.id`).
- `decidePage`: pangkas; `unwrapGoogleRedirect`; bila `parseYouTube` bukan null, hasil `decideYouTube` menjadi `Play`, atau `Block` (tidak pernah `Load`); skema `http` menjadi `https`; `isSiteAllowed` → `Load(alamat hasil buka bungkus)`; selain itu `Block`.
- Halaman pencarian Google per negara (`google.co.id`) tetap tidak tercakup: tombol Google membuka `GOOGLE_HOME_URL` **(usul)**.
- `playerHtml`: halaman seperti `spike` (IFrame API, tanpa jembatan JavaScript), `playerVars: { rel: 0, origin: '<origin>' }`, playlist lewat `listType: 'playlist', list:`. ID yang tidak cocok `[A-Za-z0-9_-]+` menghasilkan null.
- `CoreConfig.MIN_WEBVIEW_MAJOR = 124` dengan komentar `// shortcut: hanya 58 (gagal) dan 124 (jalan) yang diukur; turunkan bila versi di antaranya terbukti jalan`. `webViewSupportsPlayer` membaca angka sebelum titik pertama; null atau bukan angka → false.

- [ ] **Step 1: Tulis tes**

```kotlin
class WebRulesTest {
    private val v = "jNQXAC9IVRw"
    private val web = WebAllow(sites = setOf("example.org"), youtube = listOf(YouTubeItem(v, false)))

    @Test fun allowedSiteAndSubdomainLoad() {
        assertEquals(PageDecision.Load("https://a.example.org/x"), decidePage("https://a.example.org/x", web))
        assertEquals(PageDecision.Load("https://example.org/"), decidePage("http://example.org/", web))
        assertEquals(PageDecision.Block, decidePage("https://notexample.org/", web))
    }
    @Test fun googleWrapperLoadsItsTargetOrIsBlocked() {
        assertEquals(PageDecision.Load("https://example.org/a"),
            decidePage("https://www.google.com/url?q=https://example.org/a", web))
        assertEquals(PageDecision.Block, decidePage("https://www.google.com/url?q=https://bad.example/", web))
    }
    @Test fun googleSearchOnlyWhenChosen() {
        assertEquals(PageDecision.Block, decidePage("https://www.google.com/search?q=a", web))
        assertEquals(PageDecision.Load("https://www.google.com/search?q=a"),
            decidePage("https://www.google.com/search?q=a", web.copy(google = true)))
        assertEquals(PageDecision.Block, decidePage("https://accounts.google.com/", web.copy(google = true)))
    }
    @Test fun youTubeNeverLoadsAsAPage() {
        assertEquals(PageDecision.Play(YouTubeDecision.PlayVideo(v)), decidePage(" https://youtu.be/$v ", web))
        for (bad in listOf("https://youtu.be/aaaaaaaaaaa", "https://youtube.com/shorts/$v",
                           "https://youtube.com/@jawed", "https://www.youtube.com/", "https://youtubekids.com/"))
            assertEquals(PageDecision.Block, decidePage(bad, web.copy(sites = web.sites + "youtube.com")), bad)
    }
    @Test fun onlyWebAddressesLoad() {
        for (bad in listOf("intent://example.org#Intent;end", "market://details?id=a", "tel:123",
                           "file:///sdcard/a", "data:text/html,a", "javascript:alert(1)", "about:blank", ""))
            assertEquals(PageDecision.Block, decidePage(bad, web), bad)
    }
    @Test fun domainRegistration() {
        assertEquals(DomainRegistration.Site("example.org", false), registerDomain("https://www.example.org/a"))
        assertEquals(DomainRegistration.Site("co.id", true), registerDomain("co.id"))
        assertEquals(DomainRegistration.Site("xn--e1afmkfd.xn--p1ai", false), registerDomain("пример.рф"))
        assertEquals(DomainRegistration.Google, registerDomain("google.co.id"))
        assertEquals(DomainRegistration.YouTube, registerDomain("youtu.be"))
        assertEquals(DomainRegistration.Invalid, registerDomain("halo"))
    }
    @Test fun typedAddresses() {
        assertEquals("https://example.org/a", typedAddress(" example.org/a "))
        assertEquals("https://example.org/", typedAddress("http://example.org/"))
        assertEquals("https://xn--e1afmkfd.xn--p1ai", typedAddress("пример.рф"))
        assertNull(typedAddress("  "))
        assertNull(typedAddress("halo"))
        assertTrue(isBroadDomain("co.id"))
        assertFalse(isBroadDomain("example.org"))
    }
    @Test fun playerPageCarriesOnlyTheChosenId() {
        val html = checkNotNull(playerHtml(YouTubeDecision.PlayVideo(v), "https://app.belajaryuk.android"))
        assertTrue("videoId: '$v'" in html && "rel: 0" in html && "origin: 'https://app.belajaryuk.android'" in html)
        assertNull(playerHtml(YouTubeDecision.Block, "https://a"))
        assertNull(playerHtml(YouTubeDecision.PlayVideo("a'b"), "https://a"))
    }
    @Test fun oldWebViewCannotPlay() {
        assertTrue(webViewSupportsPlayer("124.0.6367.219"))
        assertFalse(webViewSupportsPlayer("58.0.3029.125"))
        assertFalse(webViewSupportsPlayer(null))
        assertFalse(webViewSupportsPlayer("beta"))
    }
}
```

- [ ] **Step 2:** `./gradlew :core:test` — Expected: FAIL.
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** `./gradlew :core:test` — Expected: PASS, termasuk `SiteRulesTest` lama.
- [ ] **Step 5:** Commit `feat(core): decide web pages, player page and WebView support`

---

### Task 4: Simpan daftar situs dan video per jadwal dan per sesi

**Files:** Modify `app/.../data/Models.kt`, `data/Codec.kt`, `session/SessionController.kt`, `MainActivity.kt`; Test `app/src/test/.../data/CodecTest.kt`, `session/SessionPlanTest.kt`

**Interfaces:**
- Consumes: `WebAllow`, `YouTubeItem`.
- Produces: `Schedule(..., allowedApps, web: WebAllow = WebAllow())`; `ActiveSession(..., permissionLost, web: WebAllow = WebAllow())`; `SessionController.startNow(subject, intention, minutes, allowedApps, web: WebAllow): Boolean`; `Codec.encodeWeb(w: WebAllow): String`, `Codec.decodeWeb(json: String?): WebAllow`.

Kunci JSON di jadwal dan sesi: `sites` (array teks), `google` (boolean), `youtube` (array `{"id", "playlist", "label"}`). Semua dibaca dengan `opt*`; satu entri `youtube` atau `sites` yang rusak dilewati sendiri, jadwalnya tetap. `SessionController` menyalin `web` dari jadwal saat sesi mulai.

- [ ] **Step 1: Tulis tes**

```kotlin
@Test fun part2DataStillDecodes() {
    val schedule = """[{"id":"a","days":[1],"start":"19:30","duration":60,"enabled":true,"notBefore":0,"subject":"s","intention":"i","allowedApps":["x"]}]"""
    val decoded = Codec.decodeSchedules(schedule).single()
    assertEquals(setOf("x"), decoded.allowedApps)
    assertEquals(WebAllow(), decoded.web)
    val session = """{"start":0,"end":60000,"startedWall":0,"startedElapsed":0,"bootCount":1,"length":60000,"subject":"s","intention":"i","allowedApps":[],"lastSeenRemaining":60000,"permissionLost":false}"""
    assertEquals(WebAllow(), checkNotNull(Codec.decodeSession(session)).web)
}
@Test fun webListsRoundTrip() {
    val web = WebAllow(setOf("example.org"), true, listOf(YouTubeItem("jNQXAC9IVRw", false, "Bab 1"), YouTubeItem("PL1", true)))
    assertEquals(web, Codec.decodeWeb(Codec.encodeWeb(web)))
}
@Test fun oneBrokenWebEntryDoesNotDropTheRest() {
    val web = Codec.decodeWeb("""{"sites":["a.org",5],"google":"yes","youtube":[{"id":"PL1","playlist":true},{"playlist":true},7]}""")
    assertEquals(WebAllow(setOf("a.org"), false, listOf(YouTubeItem("PL1", true))), web)
}
```

Tambahkan juga round-trip `web` ke tes jadwal dan sesi yang sudah ada. Di `SessionPlanTest`, tambahkan `scheduledSessionCarriesItsWebList`: jadwal dengan `web = WebAllow(sites = setOf("example.org"))` yang jatuh tempo menghasilkan sesi dengan `web` yang sama (nilai bawaan membuat kompiler tidak akan mengingatkan bila lupa disalin).

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest` — Expected: FAIL.
- [ ] **Step 3:** Implementasi. `MainActivity` sementara meneruskan `WebAllow()` ke `startNow` (Task 5 menyambungnya).
- [ ] **Step 4:** `./gradlew :core:test :app:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5:** Commit `feat(app): store allowed sites and videos with schedules and sessions`

---

### Task 5: Layar pengaturan situs dan YouTube

**Files:** Create `app/.../ui/WebAllowEditor.kt`; Modify `ScheduleScreen.kt`, `StartNowScreen.kt`, `AppPicker.kt`, `system/AllowedApps.kt`, `core/.../AppRules.kt`, `MainActivity.kt`, `values/strings.xml`, `values-in/strings.xml`

**Interfaces:**
- Consumes: `registerDomain`, `registerYouTube`, `WebAllow`, `Codec.encodeWeb/decodeWeb`, `webViewSupportsPlayer`.
- Produces: `@Composable fun WebAllowEditor(web: WebAllow, onChange: (WebAllow) -> Unit, onDone: () -> Unit)`; `fun webViewVersion(): String?` (`WebView.getCurrentWebViewPackage()?.versionName`); `const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"`; `AppEntry.isGoogleApp`.

Isi layar (satu kolom bergulir, pola `AppPicker`):
- **Situs:** kolom alamat dan tombol tambah; daftar dengan tombol hapus; peringatan di bawah entri `broad`; pesan penolakan per jenis `DomainRegistration` (Google: "pakai sakelar Google"; YouTube: "tambahkan di bagian YouTube").
- **Pencarian Google:** sakelar, dengan keterangan: hasil hanya terbuka bila situsnya didaftarkan.
- **YouTube:** kolom tautan, kolom nama (opsional), tombol tambah; daftar (nama, atau ID bila kosong, dan jenisnya); pesan khusus channel: "daftarkan playlist milik channel itu"; teks batas: dari dalam pemutar masih bisa pindah ke video lain; tautan ke `https://www.youtube.com/t/terms` (dibuka dengan `ACTION_VIEW`, `ActivityNotFoundException` ditangkap) dengan kalimat bahwa memakai fitur ini berarti setuju dengan ketentuan itu; bila `webViewSupportsPlayer` salah: petunjuk memperbarui Android System WebView.

`ScheduleScreen` dan `StartNowScreen`: tombol "Situs dan YouTube" dengan jumlah entri; `web` disimpan di `rememberSaveable` sebagai `Codec.encodeWeb`. Chip "salin dari jadwal" menyalin app dan web sekaligus, dan menampilkan jadwal yang salah satunya tidak kosong. Aturan beku yang sudah ada berlaku juga untuk web (disimpan lewat jalur `ScheduleChanges` yang sama).

`AppPicker`: app Google (`GOOGLE_APP_PACKAGE`) diberi peringatan seperti browser.

- [ ] **Step 1:** Implementasi, string dua bahasa. Setiap sakelar dan tombol hapus punya label yang terbaca TalkBack.
- [ ] **Step 2:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL, lint 0 error.
- [ ] **Step 3:** Di `BelajarYuk_API_35`: tambah situs, `co.id`, `google.com`, video, playlist, dan tautan channel; simpan jadwal; buka lagi. Expected: entri bertahan, tiga pesan khusus muncul, putar layar tidak menghilangkan isian.
- [ ] **Step 4:** Commit `feat(app): edit allowed sites and videos per session`

---

### Task 6: Browser belajar di layar kunci

**Files:** Create `app/.../lock/WebGate.kt`, `lock/BrowserScreen.kt`, `app/src/androidTest/.../lock/WebGateTest.kt`; Modify `lock/LockActivity.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, strings

**Interfaces:**
- Consumes: `decidePage`, `PageDecision`, `GOOGLE_HOME_URL`, `ActiveSession.web`.
- Produces:

```kotlin
class WebGate(private val web: WebAllow, private val onPlay: (YouTubeDecision) -> Unit, private val onBlocked: (String) -> Unit) : WebViewClient()
@Composable fun BrowserScreen(web: WebAllow, startUrl: String, remaining: Duration, onPlay: (YouTubeDecision) -> Unit, onClose: () -> Unit)
fun WebView.applyStudySettings()
```

Gerbang (`WebGate`):
- `shouldOverrideUrlLoading`, bingkai utama: `Load(u)` dengan `u` sama → muat; `u` beda → `loadUrl(u)`; `Play` → `onPlay`; `Block` → `onBlocked(host)`.
- `shouldInterceptRequest`: dokumen bingkai utama (termasuk kiriman formulir) dan dokumen iframe dijawab respons kosong kecuali keputusannya `Load(u)` dengan `u` sama dengan alamat yang diminta. Satu pengecualian untuk iframe: alamat `/embed/<id>` dengan ID terdaftar, atau `/embed/videoseries?list=<id>` dengan playlist terdaftar. Halaman youtube.com lain, termasuk `watch?v=` yang terdaftar, tetap diblokir di iframe. Dokumen iframe dikenali dari header `Accept` yang memuat `text/html` (`// shortcut: iframe dikenali dari header Accept`).
- Bingkai selain utama hanya dibiarkan atau diblokir; `onPlay` tidak pernah dipanggil dari iframe.
- `onPageStarted` dan `doUpdateVisitedHistory`: cadangan; alamat selain `about:blank` yang bukan `Load` → `stopLoading()` dan kembali.
- `ServiceWorkerController` diberi klien yang memakai keputusan dokumen yang sama.

`applyStudySettings`: JavaScript dan DOM storage hidup; `allowFileAccess`, `allowContentAccess`, geolokasi mati; cookie pihak ketiga mati; `setSupportMultipleWindows(false)`; `setDownloadListener` hanya menampilkan "unduhan dimatikan". Kesalahan TLS dibiarkan bawaan (dibatalkan).

Layar: baris atas (sisa waktu, tombol "Kembali ke kunci", muat ulang), kolom alamat **(usul)**, WebView di bawahnya, pesan "diblokir: <host>". Alamat ketikan melewati `typedAddress` lalu `decidePage`, sama seperti tautan; tanpa ini subdomain dan entri lingkup luas tidak bisa dicapai. `BackHandler`: `goBack()` bila bisa, kalau tidak `onClose`. `onPause`/`onResume` WebView mengikuti siklus hidup; `destroy()` saat layar dibuang.

`LockActivity`: di layar kunci tampil tombol tiap situs yang bukan lingkup luas, "Google" bila dipilih, dan "Ketik alamat" bila ada situs (browser dibuka kosong; `startUrl` kosong). `app/build.gradle.kts`: `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"` dan dependensi `androidTestImplementation`. Manifest: `INTERNET`, dan `android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"` pada `LockActivity` supaya putar layar tidak membuang halaman.

- [ ] **Step 1: Tes perangkat** `WebGateTest`: di thread utama buat `WebView` dengan `WebGate(WebAllow(sites = setOf("allowed.test"), youtube = listOf(YouTubeItem("jNQXAC9IVRw", false))), {}, {})`, panggil `shouldInterceptRequest` dan `shouldOverrideUrlLoading` dengan `WebResourceRequest` palsu. Asersi: bingkai utama `https://blocked.test/` diblokir; iframe `https://blocked.test/` dengan `Accept: text/html` diblokir; gambar dari `https://blocked.test/` (`Accept: image/*`) tidak diblokir; iframe `https://www.youtube.com/embed/<ID tidak terdaftar>` diblokir dan yang terdaftar tidak; iframe `https://www.youtube.com/watch?v=jNQXAC9IVRw` (ID terdaftar) tetap diblokir; `intent://` mengembalikan `true` tanpa membuka apa pun.
- [ ] **Step 2:** `./gradlew :app:connectedDebugAndroidTest` di `BelajarYuk_API_35` — Expected: FAIL (kompilasi).
- [ ] **Step 3:** Implementasi.
- [ ] **Step 4:** Tes yang sama — Expected: PASS di API 35 dan API 26.
- [ ] **Step 5:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL.
- [ ] **Step 6:** Commit `feat(app): study browser limited to allowed sites`
- [ ] **Step 7: Uji jalan** di API 35 dengan sesi nyata dan situs publik sungguhan: tautan ke domain lain, pengalihan ke domain lain, iframe di situs yang diizinkan yang dialihkan ke host terblokir (periksa apakah gerbang melihat alamat tujuan; bila tembus, catat sebagai batas di berkas uji dan spec §4.3, jangan disebut diblokir), tautan `target=_blank`, formulir ke domain lain, unduhan, tautan `mailto:`/`intent:`, Google lalu klik hasil, Home lalu kembali (halaman masih ada), putar layar, sesi berakhir saat browser terbuka. Catat tiap hasil LULUS/GAGAL/TIDAK DIUJI di `docs/superpowers/notes/2026-12-uji-bagian3.md`.

---

### Task 7: Pemutar YouTube

**Files:** Create `app/.../lock/PlayerScreen.kt`; Modify `lock/LockActivity.kt`, strings

**Interfaces:**
- Consumes: `playerHtml`, `YouTubeDecision`, `webViewSupportsPlayer`, `webViewVersion()`, `ActiveSession.web.youtube`.
- Produces: `@Composable fun PlayerScreen(play: YouTubeDecision, remaining: Duration, onClose: () -> Unit)`.

- Layar kunci menampilkan daftar video dan playlist (nama atau ID). Bila WebView terlalu lama, daftar diganti petunjuk memperbarui di luar sesi.
- `loadDataWithBaseURL("https://" + packageName, playerHtml(...), "text/html", "utf-8", null)`.
- Pemutar: lebar penuh, rasio 16:9, tinggi minimal 200 dp, tanpa elemen di atasnya; baris sisa waktu dan "Kembali ke kunci" berada di atas pemutar, tidak menumpuk.
- Layar penuh: `WebChromeClient.onShowCustomView`/`onHideCustomView`; Kembali keluar dari layar penuh dulu.
- Tautan keluar (bingkai utama atau jendela baru, `setSupportMultipleWindows(true)` seperti `spike`): diteruskan dengan `ACTION_VIEW` + `CATEGORY_BROWSABLE` + `NEW_TASK`; `ActivityNotFoundException` dan `SecurityException` ditangkap; kunci memperlakukan app tujuan seperti app lain.
- `ON_STOP` menutup pemutar (tidak ada putar di latar belakang); `destroy()` saat dibuang.

- [ ] **Step 1:** Implementasi.
- [ ] **Step 2:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` — Expected: BUILD SUCCESSFUL.
- [ ] **Step 3: Uji jalan** API 35: video dan playlist terputar sesudah ketukan; layar penuh masuk dan keluar; ketuk judul (diblokir kunci, tidak crash); Home menghentikan suara; tautan YouTube terdaftar dari browser membuka pemutar, yang tidak terdaftar diblokir. API 26 (WebView 58): daftar diganti petunjuk. Catat di berkas uji bagian 3.
- [ ] **Step 4:** Commit `feat(app): play allowed videos in the official YouTube player`

---

### Task 8: Verifikasi akhir dan dokumen

**Files:** Modify `docs/superpowers/notes/2026-12-uji-bagian3.md`, spec §4.3, `rencana-utama.md`, `README.md` bila perlu

- [ ] **Step 1:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` — Expected: BUILD SUCCESSFUL, 0 tes gagal, lint 0 error.
- [ ] **Step 2:** `:app:connectedDebugAndroidTest` di API 35 dan API 26 — Expected: PASS.
- [ ] **Step 3:** Di API 35, pasang versi `main` lebih dulu, buat jadwal, lalu pasang versi cabang di atasnya (`adb install -r`). Expected: jadwal masih ada.
- [ ] **Step 4:** Tulis ke spec §4.3 apa yang berbeda dari rencana atau baru diketahui (angka WebView 124 sebagai usul, `http` dinaikkan ke `https`, batas gerbang yang ditemukan). Tandai bagian 3 di `rencana-utama.md`. Tulis daftar uji yang butuh HP asli.
- [ ] **Step 5:** Commit `docs: record stage 1 part 3 verification`. Jangan push atau membuat PR tanpa diminta.

---

## Ditunda (tidak dikerjakan di bagian ini)

- Temuan "Bawaan dari bagian 2" dan "Bawaan dari uji HP asli" selain yang masuk task (termasuk alarm jadwal yang terlambat dan App Lock Xiaomi).
- Dua tes zona Nuuk gagal di Android 8 karena data zona lama; kode app tidak terkena, tes tetap tes JVM.
- Halaman Google per negara, PDF di browser, login akun Google, channel YouTube.
