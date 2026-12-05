# Hasil uji Bagian 3 di emulator (bukan HP asli)

## Task 6: browser belajar di layar kunci

Dijalankan 5 Desember 2026 di cabang `tahap1-bagian3-t6`. **Semua hasil berasal dari emulator.**

### Kesimpulan

- Tes perangkat `WebGateTest` (3 tes) **LULUS** di Android 15 dan Android 8.
- Uji jalan Android 15: 29 LULUS, 3 GAGAL, 5 TIDAK DIUJI (rincian di tabel).
- **Batas yang tembus (bukan diblokir):**
  - Iframe di situs yang diizinkan, yang dialihkan server ke host lain, memuat halaman host itu. WebView tidak memberi tahu gerbang tentang alamat tujuan pengalihan di bingkai selain utama: `shouldInterceptRequest` tidak dipanggil untuk pengalihan, dan `shouldOverrideUrlLoading` juga tidak.
    - Yang diuji hanya satu pengalihan (baris 13). Bagian berikut berasal dari pembacaan kode, **tidak diuji**: bila situs yang diizinkan punya pengalihan terbuka (seperti `httpbin.org/redirect-to`), tiap tautan di bingkai yang tembus yang lewat pengalihan itu lagi juga tembus. Jadi orang bisa menjelajah host lain langkah demi langkah di dalam bingkai. Ini bisa dari situs mana pun yang diizinkan dan menampilkan HTML tulisan pengguna. Yang tetap diblokir: navigasi bingkai langsung ke host terblokir (baris 14).
    - Yang membatasinya: situs yang mengirim `X-Frame-Options` atau `frame-ancestors` menolak dimuat di bingkai (termasuk halaman `watch` youtube.com). Ini TIDAK DIUJI.
    - Belum tentu tidak bisa dicegah. Cara menutupnya: gerbang mengambil sendiri dokumen bingkai (pengalihan dimatikan, cookie disalin) lalu memeriksa tiap tujuan pengalihan. Cara ini belum dibuat dan belum dicoba.
  - Formulir POST yang dijawab pengalihan 307 (atau 308) ke host lain: permintaan POST sampai ke host itu, dan halamannya sempat dimuat. Cadangan `onPageStarted` langsung menghentikannya dan kembali ke halaman sebelumnya. Pengalihan 302 setelah POST terlihat oleh gerbang dan diblokir.
- **Batas: gerbang hanya memeriksa dokumen** (halaman utama dan dokumen bingkai). Yang lain dimuat dari host mana pun: gambar, skrip, CSS, video dan audio, `fetch`/XHR, isi `<object>`/`<embed>` yang tidak meminta `text/html`. WebSocket tidak pernah terlihat oleh gerbang. Jadi halaman yang diizinkan, yang penggunanya bisa menulis skrip (misalnya tempat uji kode), bisa menampilkan isi situs lain di dalamnya.
  - Diuji: gambar dari host terblokir dimuat (baris 18, juga di Android 8).
  - Stylesheet dari fonts.googleapis.com di halaman httpbin.org pernah ditulis di sini sebagai dimuat, tetapi tidak ada baris uji jalan atau log yang mencatatnya. Dianggap **TIDAK DIUJI**.
  - TIDAK DIUJI: skrip, video, audio, `fetch`/XHR, WebSocket, dan `<object>`/`<embed>` dari host terblokir.
- **GAGAL yang memblokir terlalu banyak (bukan kebocoran):**
  - Alamat di situs yang diizinkan diblokir bila query-nya memuat `|`, `{`, `}` atau `%` telanjang, atau path-nya memuat `%` telanjang. Chromium membiarkan karakter ini apa adanya, dan `java.net.URI` menolaknya. Di path, `|`, `{`, `}`, `^` dan `` ` `` di-escape Chromium, jadi halamannya dimuat.
  - Pencarian Google dari emulator ini dialihkan Google ke `www.google.com/sorry/index` (halaman "unusual traffic"). Gerbang memblokir halaman itu, jadi pencarian gagal dengan "Blocked: www.google.com". Beranda google.com tetap dimuat. Halaman `/sorry/` butuh iframe reCAPTCHA yang juga akan diblokir.

### Lingkungan

| | Android 15 | Android 8 |
|---|---|---|
| AVD | `BelajarYuk_API_35` | `BelajarYuk_API_26` |
| WebView | 124.0.6367.219 | 58.0.3029.125 |
| APK | debug, lihat "Build yang dipakai" | debug dari `4f41e7b` |

Build yang dipakai di Android 15: putaran pertama memakai pohon kerja sebelum commit, termasuk satu build dengan log debug sementara (untuk mencari tahu pemblokiran pencarian Google). Keputusan gerbangnya sama dengan commit; yang berbeda hanya teks pesan blokir untuk alamat non-web ("Blocked: scan" untuk `intent://scan`, sekarang "Blocked: intent"). Putaran kedua memakai build dari `3a3d024` dan mengulang baris 2-4, 7-13, 16, 17, 20, 21, 23 dan 24 dengan hasil yang sama, lalu menjalankan baris 30-32. Baris 1, 5, 6, 14, 15, 18, 19, 22 dan 25-29 hanya dijalankan di putaran pertama.

Sesi nyata: dimulai lewat "Mulai sekarang". Cabang ini belum punya layar untuk mengisi daftar situs (Task 5). Karena itu app dihentikan paksa, lalu daftar `web` sesi yang tersimpan diisi lewat `run-as`: situs `httpbin.org`, `wikipedia.org`, `ac.id` (entri luas), Google hidup, satu video YouTube terdaftar. Setelah app dibuka lagi, kunci kembali dengan daftar itu.

Halaman uji: elemen HTML (tautan, formulir, iframe) disisipkan ke halaman `https://httpbin.org/` yang diizinkan lewat WebView DevTools (build debug), lalu diketuk dengan `adb shell input tap`. Situs publik yang dipakai: httpbin.org (termasuk `/redirect-to`), example.com sebagai host terblokir, en.wikipedia.org, www.ui.ac.id, google.com, youtube.com. Tidak ada data pribadi yang diketik dan tidak ada login.

Cara membedakan blokir dari muat sungguhan: respons blokir gerbang berstatus `403 Blocked` tanpa alamat IP. Respons dari jaringan membawa IP server. example.com sendiri menjawab POST dengan 405.

### Hasil uji jalan, Android 15

| # | Uji | Hasil |
|---|---|---|
| 1 | Layar kunci: tombol `httpbin.org` dan `wikipedia.org`, "Google", "Type an address"; `ac.id` tidak punya tombol | **LULUS** |
| 2 | Tautan ke domain lain | **LULUS**: navigasi dibatalkan, "Blocked: example.com", halaman tetap |
| 3 | Tautan ke `httpbin.org/redirect-to` yang mengalihkan (302) ke domain lain | **LULUS**: pengalihan dibatalkan |
| 4 | `target=_blank` ke domain lain | **LULUS**: dibatalkan |
| 5 | `target=_blank` ke situs yang diizinkan | **LULUS**: dibuka di jendela yang sama |
| 6 | `window.open` ke domain lain | **LULUS**: dibatalkan |
| 7 | `location.href` lewat JavaScript ke domain lain | **LULUS**: dibatalkan |
| 8 | Formulir GET ke domain lain | **LULUS**: dibatalkan |
| 9 | Formulir POST ke domain lain | **LULUS**: dijawab gerbang (`403 Blocked`, tanpa IP), lalu kembali ke halaman sebelumnya |
| 10 | Formulir POST, dijawab 302 ke domain lain | **LULUS**: pengalihan dibatalkan |
| 11 | Formulir POST, dijawab 307 ke domain lain | **GAGAL**: POST sampai ke example.com (405 dari IP server); halaman sempat dimuat, lalu cadangan kembali ke httpbin.org |
| 12 | Iframe langsung ke host terblokir | **LULUS**: `403 Blocked` |
| 13 | Iframe ke `httpbin.org/redirect-to` yang mengalihkan ke host terblokir | **GAGAL**: example.com dimuat di iframe (200 dari IP server) |
| 14 | Iframe yang mengarahkan dirinya sendiri ke host terblokir | **LULUS**: `403 Blocked` |
| 15 | Iframe ke situs yang diizinkan | **LULUS**: dimuat |
| 16 | Iframe `/embed/<video terdaftar>` | **LULUS**: dimuat |
| 17 | Iframe `/embed/<video lain>`, `/embed/<video terdaftar>?list=PLx`, `watch?v=<video terdaftar>` | **LULUS**: ketiganya `403 Blocked` |
| 18 | Gambar dari host terblokir di halaman yang diizinkan | **LULUS**: tetap dimuat (bukan dokumen) |
| 19 | Unduhan (`/bytes/64`) dan tautan dengan atribut `download` | **LULUS**: muncul "Downloads are turned off", tidak ada file di Download |
| 20 | Tautan `mailto:` | **LULUS**: tidak ada app yang terbuka, "Blocked: mailto" |
| 21 | Tautan `intent://` (juga dari dalam iframe) | **LULUS**: tidak ada app yang terbuka, kunci tetap di depan |
| 22 | Alamat ketikan: `example.com` diblokir; `en.wikipedia.org/...` dimuat; `www.ui.ac.id` (di bawah entri luas `ac.id`) dimuat | **LULUS** |
| 23 | Karakter `\|` `{` `}` `^` `` ` `` di path situs yang diizinkan | **LULUS**: dimuat (di-escape Chromium) |
| 24 | `\|`, `{ }`, `%` telanjang di query, atau `%` telanjang di path, situs yang diizinkan | **GAGAL**: diblokir ("Blocked: httpbin.org") |
| 25 | Home lalu kembali | **LULUS**: kunci kembali ke depan dalam 5 dtk; halaman Wikipedia masih ada |
| 26 | Putar layar ke lanskap dan kembali | **LULUS**: halaman dan posisi gulir tetap, activity tidak dibuat ulang |
| 27 | Tombol Back: mundur di riwayat, lalu ke layar kunci; Back di layar kunci tidak keluar | **LULUS** |
| 28 | Sesi berakhir saat browser terbuka (panjang sesi tersimpan dipendekkan agar berakhir dalam 100 dtk) | **LULUS**: layar "Session finished", tidak ada crash |
| 29 | Proses renderer mati (`Page.crash` lewat DevTools) | **LULUS**: browser tertutup, app dan kunci tetap; browser bisa dibuka lagi |
| 30 | Tautan `http://` ke situs yang diizinkan (`decidePage` menjawab alamat https yang lain) | **LULUS**: navigasi asli dibatalkan, alamat https dimuat sekali, tanpa pesan blokir dan tanpa ulangan |
| 31 | Pengganti "klik hasil Google", disimulasikan dari beranda google.com: `www.google.com/url?q=` ke Wikipedia | **LULUS**: Wikipedia dimuat sekali, langsung tanpa lewat `/url` |
| 32 | Sama, `/url?q=` ke domain lain | **LULUS**: dibatalkan, "Blocked: example.com" |
| 33 | Google lalu klik hasil sungguhan | **TIDAK DIUJI**: pencarian dialihkan ke `/sorry/` dan diblokir (lihat Kesimpulan) |
| 34 | Konten sematan di hasil Google | **TIDAK DIUJI**: sebab sama |
| 35 | Pengalihan setelah POST formulir persetujuan Google | **TIDAK DIUJI**: halaman persetujuan tidak muncul di jaringan uji; diganti uji 10 dan 11 |
| 36 | Tautan video YouTube terdaftar | **TIDAK DIUJI**: pemutarnya Task 7; sampai itu tautannya tidak membuka apa pun |
| 37 | Permintaan dari service worker | **TIDAK DIUJI** |

### Android 8 (WebView 58)

`WebGateTest` **LULUS**. Pemeriksaan singkat di sesi nyata: tautan ke domain lain diblokir; iframe ke host terblokir dan `/embed/<video lain>` dijawab `403 Blocked`; iframe ke situs yang diizinkan dan `/embed/<video terdaftar>` dimuat; gambar dari host terblokir tetap dimuat, jadi permintaan gambar membawa header `Accept`; formulir POST ke domain lain tidak dimuat. Iframe yang dialihkan ke host terblokir juga tembus, sama seperti di Android 15.

### Tes dan build

- `./gradlew :app:connectedDebugAndroidTest`: 3 tes LULUS di `BelajarYuk_API_35` dan `BelajarYuk_API_26`, juga pada `3a3d024`. Langkah 2 (GAGAL kompilasi sebelum implementasi) diperiksa dengan `:app:compileDebugAndroidTestKotlin`.
- `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`: `BUILD SUCCESSFUL`, 197 tes unit, 0 gagal; lint 0 error.
- Sesudah uji, app sudah dicopot dari kedua AVD (oleh `connectedDebugAndroidTest`) dan Jangan Ganggu dimatikan. Di Android 8 Jangan Ganggu masih menyala dari sesi uji dan dimatikan lewat ubin pengaturan cepat.

## Task 7: pemutar YouTube

Dijalankan 5 Desember 2026 di cabang `tahap1-bagian3`. **Semua hasil berasal dari emulator tanpa layar (headless).**

### Kesimpulan

- Video dan playlist terdaftar terputar di Android 15 sesudah ketukan, dengan cookie pihak ketiga dimatikan.
- Android 8 (WebView 58): daftar diganti petunjuk memperbarui WebView, juga bila video dibuka dari browser.
- **Ditemukan dan diperbaiki saat uji:** Home tidak menghentikan video. Kunci kembali ke depan dalam kurang dari 1 detik, sebelum activity sempat `onStop`; yang terjadi hanya `onPause` lalu `onResume`. Sekarang pemutar menjeda WebView pada `onPause`. Akibatnya sesudah Home pemutar **tetap terbuka dalam keadaan terjeda**, tidak tertutup. Pemutar baru tertutup bila activity sampai `onStop` (misalnya layar dimatikan).
- Uji jalan: 26 LULUS, 0 GAGAL, 7 TIDAK DIUJI.

### Cara memeriksa suara

Emulator dijalankan tanpa jendela, jadi suara **tidak didengar**. Yang diperiksa: `adb shell dumpsys audio` (ada atau tidaknya pemutar audio milik app dengan `state:started`), tangkapan layar yang gambarnya berubah atau diam, dan posisi waktu di pemutar. Sesaat sesudah video terjeda, pemutar audio masih bisa tercatat `state:started`; sekitar 20 detik kemudian sudah tidak ada.

### Lingkungan

Sama dengan Task 6 (AVD dan versi WebView). APK debug dari pohon kerja sebelum commit task ini. Baris 6, 8 dan 9, serta bagian "video tetap jalan" di baris 7, hanya dijalankan dengan build sebelum perbaikan `onPause` (selisihnya hanya jeda dan lanjut WebView); baris lain dijalankan atau diulang dengan build sesudahnya. Izin diberikan lewat `adb` atau halaman pengaturan. Sesi dimulai lewat "Mulai sekarang", daftar diisi lewat layar "Situs dan YouTube" (situs `httpbin.org`, satu video Blender Foundation, satu playlist MIT OpenCourseWare). Tidak ada login dan tidak ada data pribadi yang diketik. Tautan uji di baris 16 dan 18-20 disisipkan ke halaman lewat WebView DevTools (build debug), lalu diketuk dengan `adb shell input tap`.

### Hasil uji jalan, Android 15

| # | Uji | Hasil |
|---|---|---|
| 1 | Layar kunci menampilkan video dan playlist dengan namanya | **LULUS** |
| 2 | Video tidak mulai sendiri; terputar sesudah ketukan (gambar berubah, audio `started`) | **LULUS** |
| 3 | Playlist terputar sesudah ketukan, ada tombol video sebelumnya dan berikutnya | **LULUS** |
| 4 | Cookie pihak ketiga mati: video dan playlist jalan, tidak ada error 152/153 | **LULUS** |
| 5 | `origin` dan alamat dasar halaman `https://app.belajaryuk.android`; app hanya memberi `rel=0` dan `origin`, ditambah `listType` dan `list` untuk playlist (parameter lain ditambahkan IFrame API sendiri) | **LULUS** |
| 6 | Ukuran: potret 393×222 dp; lanskap lebar penuh, tinggi 297 dp; baris sisa waktu di atas pemutar, tidak menumpuk | **LULUS** |
| 7 | Layar penuh masuk; Back keluar dari layar penuh dulu, video tetap jalan | **LULUS** |
| 8 | Keluar dari layar penuh lewat tombol pemutar | **LULUS** |
| 9 | Putar layar ke lanskap saat video jalan: terus jalan, tidak mulai ulang | **LULUS** |
| 10 | Ketuk judul video: `ACTION_VIEW` + `BROWSABLE` dikirim, kunci mengambil alih lagi, tidak crash, video terjeda | **LULUS** |
| 11 | Home saat video jalan: video terjeda di posisi saat Home, tidak ada pemutar audio sesudahnya | **LULUS** (sesudah perbaikan) |
| 12 | Home dari layar penuh: terjeda; Back dua kali kembali ke layar kunci yang tampil normal | **LULUS** |
| 13 | Layar dimatikan saat video jalan: pemutar tertutup, audio berhenti, layar kunci tampil | **LULUS** |
| 14 | "Kembali ke kunci" dan Back menutup pemutar | **LULUS** |
| 15 | Alamat ketikan di browser: video terdaftar dan playlist terdaftar membuka pemutar | **LULUS** |
| 16 | Ketuk tautan ke video terdaftar di halaman situs yang diizinkan: pemutar terbuka | **LULUS** |
| 17 | Video tidak terdaftar (ketikan `youtu.be` dan `watch?v=`, juga tautan diketuk): "Blocked" | **LULUS** |
| 18 | Dari halaman pemutar: `intent:` (jendela sama dan baru), `market:`, `tel:`, `file:` diketuk: tidak ada yang dikirim ke app lain | **LULUS** |
| 19 | Dari halaman pemutar: tautan `https` jendela sama, jendela baru, dan `window.open`: dikirim ke sistem, halaman pemutar tetap, jendela baru tidak memuat apa pun | **LULUS** |
| 20 | Formulir POST ke youtube.com sebagai halaman utama: halaman youtube.com tidak dimuat; pemutar menampilkan halaman galat WebView sampai ditutup | **LULUS** |
| 21 | Proses renderer mati (`Page.crash`): pemutar tertutup, app dan kunci tetap, video bisa dibuka lagi | **LULUS** |
| 22 | Sesi berakhir saat video layar penuh: "Session finished", tidak ada tampilan hitam tersisa, tidak ada audio, Jangan Ganggu mati | **LULUS** |
| 23 | Berhenti lebih awal sesudah memakai pemutar: Jangan Ganggu mati | **LULUS** |
| 24 | Tautan keluar saat tidak ada app yang menanganinya | **TIDAK DIUJI** |
| 25 | Tautan non-web dari dalam bingkai YouTube sendiri (saringan skema diuji di `PlayerLinkTest`) | **TIDAK DIUJI** |
| 26 | Klien service worker browser sudah dilepas saat pemutar jalan | **TIDAK DIUJI** |
| 27 | Suara benar-benar terdengar | **TIDAK DIUJI** |
| 28 | Tombol bagikan, logo YouTube, nama channel, video terkait dan layar akhir | **TIDAK DIUJI** |
| 29 | Layar penuh di orientasi lanskap | **TIDAK DIUJI** |

### Android 8 (WebView 58)

| # | Uji | Hasil |
|---|---|---|
| 30 | Layar kunci: daftar YouTube diganti petunjuk memperbarui WebView | **LULUS** |
| 31 | Alamat video terdaftar diketik di browser: petunjuk yang sama, tanpa pemutar, tidak crash | **LULUS** |
| 32 | Berhenti lebih awal: Jangan Ganggu mati | **LULUS** |
| 33 | Sesi di Android 8 berjalan sampai waktunya habis | **TIDAK DIUJI** |

## Task 8: verifikasi akhir

Dijalankan 5 Desember 2026 di cabang `tahap1-bagian3`, kode pada `1631f03`. **Semua hasil berasal dari emulator tanpa layar** (`BelajarYuk_API_35` Android 15 dan `BelajarYuk_API_26` Android 8, satu per satu). Tidak ada kode yang diubah.

### Tes dan build

| Uji | Hasil |
|---|---|
| `:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` | **LULUS**: 199 tes unit (101 `core`, 98 `app`), 0 gagal, 0 dilewati; lint 0 error, 18 peringatan |
| `:app:connectedDebugAndroidTest`, Android 15 | **LULUS**: 3 tes |
| `:app:connectedDebugAndroidTest`, Android 8 | **LULUS**: 3 tes |

### Uji jalan

| # | Uji | Hasil |
|---|---|---|
| 1 | Android 15: pasang build `main` (`47c0def`), buat jadwal lewat layar app, pasang build cabang di atasnya (`adb install -r`) | **LULUS**: data tersimpan sama persis sebelum dan sesudah pemasangan, alarm jadwal masih terpasang pada waktu yang sama, jadwal tampil di beranda dan editor, tombol baru "Sites and YouTube (0)" |
| 2 | Android 15, editor: tambah `wikipedia.org`, `co.id`, satu video, satu playlist; simpan; app dihentikan paksa (tanpa sesi) dan dibuka lagi | **LULUS**: empat entri dan namanya tetap ada |
| 3 | Editor: `co.id` | **LULUS**: peringatan entri luas tampil |
| 4 | Editor: `google.com` | **LULUS**: ditolak dengan pesan untuk memakai sakelar Google |
| 5 | Editor: tautan channel (`youtube.com/@...`) | **LULUS**: ditolak dengan pesan untuk mendaftarkan playlist channel itu |
| 6 | Editor: putar ke lanskap dan kembali, dengan alamat situs, tautan video, dan nama yang belum ditambahkan; juga di editor jadwal sesudah mengisi daftar | **LULUS**: teks dan daftar tidak hilang |
| 7 | Android 8: sesi 1 menit lewat "Start now" berjalan sampai habis | **LULUS**: layar "Session finished", tercatat selesai, service berhenti; `zen_mode` 0 sebelum, 1 selama, 0 sesudah |
| 8 | Android 15: layar berhenti lebih awal, tekan Home, kunci kembali. Apakah tunggunya mulai lagi? | **GAGAL**: tidak mulai lagi (rincian di bawah) |
| 9 | Android 15: pembanding, layar dimatikan lalu dinyalakan saat menunggu | **LULUS**: kembali ke layar kunci; dibuka lagi, tunggunya mulai dari awal |
| 10 | Android 15: tunggu habis, ketik ulang niat, "Stop" | **LULUS**: tercatat dihentikan, `zen_mode` kembali 0 |

**Rincian baris 8.** Spec §4.4 (usul) dan teks di layar mengatakan meninggalkan layar mengulang hitungan. Yang terjadi: tunggu 2 menit terbaca 1:36 sebelum Home dan 1:29 sekitar 7 detik kemudian, di layar yang sama. Log aktivitas menunjukkan launcher tampil sekitar setengah detik, lalu kunci kembali; `LockActivity` hanya `onPause` dan `onResume`, tanpa `onStop`, sedangkan hitungan diulang hanya pada `onStop`. Karena kunci langsung kembali, tidak ada waktu tunggu yang bisa dipakai di app lain lewat jalan ini. Di Android 8 (kunci kembali lebih lambat sesudah Home) dan di HP asli: **TIDAK DIUJI**. Berasal dari bagian 2; kode tidak diubah.

> Diperbaiki sesudah review akhir: lihat "Perbaikan sesudah review akhir" di bawah, baris R3. Hasil baris 8 di atas tetap seperti dicatat.

**Tidak diuji di sini:** editor dalam bahasa Indonesia dan di Android 8; sakelar Google di editor.

## Perbaikan sesudah review akhir

Dijalankan 5 Desember 2026 di cabang `tahap1-bagian3`, kode pada `dcb4c90`. **Semua hasil berasal dari emulator tanpa layar** (`BelajarYuk_API_35` Android 15 dan `BelajarYuk_API_26` Android 8, satu per satu). Situs publik: httpbin.org, wikipedia.org, satu video YouTube publik. Tidak ada login dan tidak ada data pribadi yang diketik.

### Yang diubah

- Pengalihan server pada halaman utama ke alamat `http`, yang hanya akan dinaikkan ke `https`, diblokir dengan pesan "Blocked", tidak dimuat ulang (`decideRedirect`). Alamat `http` yang diketik atau diketuk tetap dinaikkan.
- Halaman pencarian dan persetujuan Google tidak dimuat sebagai dokumen bingkai (`isFrameAllowed`); sebagai halaman utama tidak berubah.
- Editor "Situs dan YouTube": "Selesai" dan Back menambahkan teks di kolom situs dan tautan yang belum ditambahkan; bila ditolak, editor tetap terbuka dengan alasannya. Done di papan ketik pada kolom kosong tidak menampilkan error. Petunjuk domain utama di bawah kolom situs; petunjuk WebView menyebut Chrome.
- Berhenti lebih awal: hitungan tunggu diulang di `onUserLeaveHint` (Home, membuka app lain) selain `onStop`.
- `uiMode` ditangani layar kunci, jadi mengganti tema gelap tidak membuat ulang activity.
- Browser tidak terlihat sampai halaman pertamanya tampil; pemutar berlatar hitam. WebView di keduanya dipotong ke batasnya.
- **Ditemukan saat uji:** WebView kosong mengisi seluruh kanvasnya, dan di dalam Compose kanvas itu tidak dipotong. Browser kosong (misalnya "Ketik alamat" sebelum ada halaman) menutupi sisa waktu, kolom alamat, dan pesan blokir. Dengan latar putih bawaan dulu diduga sama, layar putih penuh (dari pembacaan, tidak diuji di build lama); dengan latar gelap sementara layar gelap penuh, tanpa satu pun tombol. Diperbaiki dengan memotong WebView ke batasnya.
- **Ditemukan saat uji:** cara pertama (WebView berlatar gelap, lalu diganti putih pada `onPageCommitVisible`) tidak berhasil: callback terpanggil (dicek dengan log sementara), tetapi latar dasar halaman tetap gelap, jadi `httpbin.org/html` yang tidak punya latar sendiri tampil teks gelap di atas gelap. Diganti dengan WebView yang tidak terlihat sampai halaman pertama.

### Tes dan build

| Uji | Hasil |
|---|---|
| `:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` | **LULUS**: 202 tes unit (103 `core`, 99 `app`), 0 gagal, 0 dilewati; lint 0 error, 18 peringatan |
| `:app:connectedDebugAndroidTest`, Android 15 | **LULUS**: 4 tes |
| `:app:connectedDebugAndroidTest`, Android 8 | **LULUS**: 4 tes |

### Uji jalan, Android 15

| # | Uji | Hasil |
|---|---|---|
| R1 | Pasang build `main` (`47c0def`), mulai sesi 6 menit lewat "Mulai sekarang", lalu `adb install -r` build cabang saat sesi berjalan | **LULUS**: kunci kembali ke depan dalam sekitar 2 dtk, sisa waktu dan jam akhir sama, service tetap di latar depan, Jangan Ganggu tetap menyala; sesi berakhir pada waktunya, Jangan Ganggu mati |
| R2 | Editor: Done di papan ketik pada kolom situs kosong | **LULUS**: tidak ada pesan error |
| R3 | Layar berhenti lebih awal, tunggu 1:42, Home | **LULUS**: kunci kembali dalam 4 dtk ke layar kunci biasa; dibuka lagi, tunggu mulai dari 1:58. Log: jeda `LockActivity` dengan `userLeaving=true`; layanan kunci membuka kunci lagi lewat `onNewIntent` tanpa jeda `userLeaving` |
| R4 | Layar berhenti lebih awal, panel notifikasi ditarik lalu ditutup | **LULUS**: tunggu tidak diulang (1:58 menjadi 1:43 dalam 15 dtk) |
| R5 | Layar berhenti lebih awal, "Panggilan darurat" | **LULUS**: dialer terbuka (`userLeaving=true`, lalu `onStop`); sesudah Home kunci kembali ke layar kunci biasa, jadi tunggu mulai lagi. Sama dengan perilaku sebelum perbaikan (`onStop`) |
| R6 | Layar berhenti lebih awal, tema gelap dinyalakan lalu dimatikan (`cmd uimode night`) | **LULUS**: layar dan hitungan tetap (1:51, 1:46, 1:41), activity tidak dibuat ulang |
| R7 | Editor: alamat situs dan tautan video diketik tanpa "Tambah", lalu "Selesai" | **LULUS**: tombol menjadi "Sites and YouTube (2)" |
| R8 | Editor: `google.com` diketik tanpa "Tambah", lalu "Selesai" | **LULUS**: editor tetap terbuka dengan pesan untuk memakai sakelar Google |
| R9 | Editor: kolom itu diganti `wikipedia.org`, lalu Back | **LULUS**: ditambahkan, tombol menjadi "(3)" |
| R10 | Browser "Ketik alamat", sebelum ada halaman | **LULUS**: area browser gelap; sisa waktu, kolom alamat dan tombol terlihat |
| R11 | Ketik `https://httpbin.org/redirect-to?url=http://httpbin.org/get` (pengalihan 302 dari `https` ke `http`) | **LULUS**: "Blocked: httpbin.org", tidak dimuat ulang, area browser tetap gelap. Pengalihan ini hanya sekali, jadi yang terbukti adalah jalur blokirnya; putaran tanpa henti dari server sungguhan tidak direproduksi |
| R12 | Ketik `http://httpbin.org/html` (tanpa latar sendiri) | **LULUS**: dimuat sebagai `https://httpbin.org/html` (dilihat lewat WebView DevTools), teks gelap di atas putih |
| R13 | Halaman wikipedia.org terbuka, tema gelap dinyalakan lalu dimatikan | **LULUS**: halaman tetap, activity tidak dibuat ulang |
| R14 | Pemutar video terbuka, tema gelap dinyalakan lalu dimatikan | **LULUS**: pemutar tetap, activity tidak dibuat ulang |

Tidak diuji di sini: kedipan putih pemutar sebelum halaman pertamanya (terlalu cepat untuk tangkapan layar); halaman Google sebagai bingkai (hanya tes unit dan tes perangkat); editor dalam bahasa Indonesia dan di Android 8.

## Daftar uji yang butuh HP asli

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

Semua di bawah ini **belum diuji**.

- [ ] Video dan playlist terputar, dan suaranya benar-benar terdengar saat Jangan Ganggu menyala.
- [ ] Home, layar mati, dan telepon masuk saat video jalan: video terjeda dan tidak ada suara tertinggal.
- [ ] Layar penuh di potret dan lanskap, putar layar, dan layar terbagi.
- [ ] Judul, logo, tombol bagikan, video terkait, dan layar akhir di pemutar, dengan app YouTube terpasang: kunci mengambil alih lagi.
- [ ] WebView HP asli, termasuk versi di antara 58 dan 124 bila ada perangkatnya.
- [ ] Pencarian Google di jaringan seluler: halaman `/sorry/`, halaman persetujuan, klik hasil sungguhan, konten sematan di hasil.
- [ ] Menyorot teks di browser: apakah menu teks bisa membuka app lain (temuan review, belum dicoba).
- [ ] Browser belajar: Back, Home, putar layar, dan unduhan.
- [ ] WebView bukan buatan Google, yang penomoran versinya mungkin lain: YouTube bisa salah dimatikan (atau dinyalakan).
- [ ] Bingkai di dalam sematan YouTube terdaftar: bingkai bersarang yang bukan sematan terdaftar diblokir, jadi bagian pemutar bisa rusak.
- [ ] Bila Google menjawab dengan `/sorry/`, pencarian tidak bisa dipakai: halaman itu dan iframe reCAPTCHA-nya diblokir.
- [ ] Halaman pencarian dan persetujuan Google tidak dimuat sebagai bingkai: apakah persetujuan atau fitur pencarian yang memakai bingkai Google jadi rusak.
- [ ] Home menjeda pemutar hanya lewat `WebView.onPause`: apakah suaranya benar-benar berhenti di WebView HP asli.
- [ ] Home di layar berhenti lebih awal di HP asli dan di Android 8: apakah hitungannya mulai lagi (`onUserLeaveHint`).
- [ ] Daftar HP asli dari bagian 2 di `rencana-utama.md`.
