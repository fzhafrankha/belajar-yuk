# Hasil uji Bagian 3 di emulator (bukan HP asli)

## Task 6: browser belajar di layar kunci

Dijalankan 5 Desember 2026 di cabang `tahap1-bagian3-t6`. **Semua hasil berasal dari emulator.**

### Kesimpulan

- Tes perangkat `WebGateTest` (3 tes) **LULUS** di Android 15 dan Android 8.
- Uji jalan Android 15: 29 LULUS, 3 GAGAL, 5 TIDAK DIUJI (rincian di tabel).
- **Batas yang tembus (bukan diblokir):**
  - Iframe di situs yang diizinkan, yang dialihkan server ke host lain, memuat halaman host itu. WebView tidak memberi tahu gerbang tentang alamat tujuan pengalihan di bingkai selain utama: `shouldInterceptRequest` tidak dipanggil untuk pengalihan, dan `shouldOverrideUrlLoading` juga tidak.
    - Bila situs yang diizinkan punya pengalihan terbuka (seperti `httpbin.org/redirect-to`), tiap tautan di bingkai yang tembus yang lewat pengalihan itu lagi juga tembus. Jadi orang bisa menjelajah host lain langkah demi langkah di dalam bingkai. Ini bisa dari situs mana pun yang diizinkan dan menampilkan HTML tulisan pengguna. Yang tetap diblokir: navigasi bingkai langsung ke host terblokir (baris 14).
    - Yang membatasinya: situs yang mengirim `X-Frame-Options` atau `frame-ancestors` menolak dimuat di bingkai (termasuk halaman `watch` youtube.com). Ini TIDAK DIUJI.
    - Belum tentu tidak bisa dicegah. Cara menutupnya: gerbang mengambil sendiri dokumen bingkai (pengalihan dimatikan, cookie disalin) lalu memeriksa tiap tujuan pengalihan. Cara ini belum dibuat dan belum dicoba.
  - Formulir POST yang dijawab pengalihan 307 (atau 308) ke host lain: permintaan POST sampai ke host itu, dan halamannya sempat dimuat. Cadangan `onPageStarted` langsung menghentikannya dan kembali ke halaman sebelumnya. Pengalihan 302 setelah POST terlihat oleh gerbang dan diblokir.
- **Batas: gerbang hanya memeriksa dokumen** (halaman utama dan dokumen bingkai). Yang lain dimuat dari host mana pun: gambar, skrip, CSS, video dan audio, `fetch`/XHR, isi `<object>`/`<embed>` yang tidak meminta `text/html`. WebSocket tidak pernah terlihat oleh gerbang. Jadi halaman yang diizinkan, yang penggunanya bisa menulis skrip (misalnya tempat uji kode), bisa menampilkan isi situs lain di dalamnya.
  - Diuji: gambar dari host terblokir dimuat (baris 18, juga di Android 8); stylesheet dari fonts.googleapis.com dimuat di halaman httpbin.org.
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
