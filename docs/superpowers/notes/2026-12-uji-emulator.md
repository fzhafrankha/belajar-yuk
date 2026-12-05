# Hasil uji coba di emulator (bukan HP asli)

Dijalankan 4 Desember 2026 untuk Task 3 dan Task 4 dari rencana bagian 1. **Semua angka di bawah berasal dari emulator.** Hasil ini sementara dan tidak menggantikan uji di HP asli. Catatan `2026-12-uji-hp.md` sengaja belum dibuat.

## Kesimpulan

**Berhenti sebelum Bagian 2.** Syarat di Task 3 Step 6 terpicu: risiko 3 GAGAL di Android 15. Setelah `am force-stop`, kunci tidak kembali. Hal yang sama teramati di Android 8.

**Keputusan pemilik proyek (4 Desember 2026):** force-stop diterima sebagai batas tertulis; saat app dibuka lagi, kunci dan Jangan Ganggu dipulihkan.

## Lingkungan

| | Android 15 | Android 8 |
|---|---|---|
| AVD | `Pixel_API_35` (API 35) | `BelajarYuk_API_26` (8.0.0, API 26) |
| WebView | 124.0.6367.219 | 58.0.3029.125 |

Aplikasi uji: modul `:spike` (`app.belajaryuk.spike`), tidak dipakai oleh `:app`. Aplikasi dibuka dengan `adb`, izin sebagian diberikan lewat shell, dan tidak ada uji suara. Aplikasi uji sudah dihapus dari kedua emulator.

## Hasil per kriteria rencana

| Risiko | Uji | Android 15 | Android 8 |
|---|---|---|---|
| 1 | Panggilan WhatsApp saat Jangan Ganggu | TIDAK DIUJI | TIDAK DIUJI |
| 1b | Keadaan Jangan Ganggu kembali persis | **GAGAL** | **GAGAL** |
| 2 | Alarm 10 menit, tanpa pengecualian baterai | LULUS (telat 244 ms) | LULUS (telat 79 ms) |
| 2 | Alarm 10 menit, dengan pengecualian baterai | LULUS (telat 287 ms) | TIDAK DIUJI |
| 2 | Penghemat baterai bawaan pabrikan | TIDAK DIUJI | TIDAK DIUJI |
| 3 | Tombol Stop di daftar app aktif | LULUS, dengan catatan | TIDAK DIUJI (tidak ada tombolnya) |
| 3 | Setelah `am force-stop`, kedua penjaga terpasang | **GAGAL** | Amatan: kunci tidak kembali |
| 3 | Tombol "Paksa berhenti" terjangkau saat sesi | TIDAK DIUJI | TIDAK DIUJI |
| 4 | Jeda deteksi, 5 app × 3 | LULUS | LULUS, dengan catatan |
| Layar sistem | Pengaturan dan dialog hapus app | LULUS | LULUS |
| 5 | 3 video dan 1 playlist tanpa error 152/153 | LULUS | **GAGAL** |
| 5b | Tujuan tautan keluar dari pemutar | Dicatat | TIDAK DIUJI |
| 6 | Satu bentuk `list` untuk ketiga jenis channel | **GAGAL** | TIDAK DIUJI |

## Rincian

### 1 dan 1b: Jangan Ganggu

- WhatsApp tidak ada di emulator, jadi risiko 1 tidak diuji sama sekali.
- Android 15: setelah sesi, mode dan kebijakan yang terlihat oleh app sama, tetapi kebijakan gabungan sistem mendapat tambahan `SUPPRESSED_EFFECT_SCREEN_ON` yang menetap. Tidak terlihat dampaknya.
- Android 8: Jangan Ganggu manual berdurasi satu jam berubah menjadi tanpa batas waktu, dan sistem mencatatnya sebagai dinyalakan oleh app uji.
- Panggilan GSM biasa (bukan kriteria rencana, Android 15): berdering bila sesi dimulai saat Jangan Ganggu mati. **Bila pengguna sudah menyalakan Jangan Ganggu sendiri (hanya kontak berbintang), penelepon tak dikenal tetap senyap.** Ini bertentangan dengan janji spec §4.2 bahwa panggilan tetap terdengar.

### 2: alarm sesi

App digeser dari daftar terbaru, layar mati, kabel "dicabut", dan Doze dipaksa. Satu percobaan per baris, sekitar 10 menit, bukan berjam-jam diam.

### 3: tombol Stop dan force-stop

- Stop (Android 15): layanan hidup lagi setelah 51,7 dtk (penjaga exact) dan 51,6 dtk (alarm clock); layar kunci tampil pada 52,2 dtk (penjaga exact). Satu percobaan masing-masing.
- **Kasus terburuk melewati 60 dtk** menurut hitungan, bukan pengukuran: sekitar 60,3 dtk sampai layanan dan sekitar 60,9 dtk sampai layar kunci.
- Android 8 tidak punya tombol Stop. Padanan `kill -9`: 56,9 dtk.
- `am force-stop`: alarm penjaga tertunda dari 2 menjadi 0, dan tidak ada yang menyala lagi dalam 180 dtk.
- **Aturan Jangan Ganggu milik app tetap menyala** sementara app mati.
- **Membuka app lagi tidak mengunci kembali** (status `locking=true`, `service=false`). Ini perilaku app uji; app asli harus menanganinya.
- Belum dibuktikan apakah tombol "Paksa berhenti" bisa dicapai saat sesi. Info app dilempar kembali selama kunci jalan, jadi celahnya diperkirakan hanya selama jeda setelah Stop.
- Pemulihan setelah restart HP tidak diuji.

### 4: jeda deteksi

| | Median `delayMs` | Maksimum | n |
|---|---|---|---|
| Android 15 | 273 | 469 | 15 |
| Android 8, putaran yang dihitung | 199 | 437 | 15 |
| Android 8, putaran pertama | **2040** (tidak lulus) | | |

- Putaran pertama Android 8 miring karena stempel waktu `UsageStats` tertinggal sekitar 1,7 dtk dari jam dinding. Ukuran perintah-sampai-terblokir di putaran itu: median 299 ms, maksimum 549 ms. Putaran yang dihitung dijalankan setelah jam disetel ulang. Penyebabnya disimpulkan, belum dibuktikan.
- Android 15, dari buka app sampai layar kunci: median 547 ms, maksimum 1038 ms. Ketukan di dalam jendela itu tidak dicoba.
- Layar sistem terlempar. Android 15: Pengaturan 471 ms, pemasang 35 ms, info app 87 ms. Android 8: 13, 120, dan 202 ms; daftar terbaru 229 ms.
- **Bayangan Quick Settings tidak terblokir**, sehingga tombol Stop dan ubin Jangan Ganggu tetap terjangkau.
- Launcher, daftar terbaru, dan dialog izin sistem juga terlempar. Dari pembacaan kode (tidak diuji): dialer darurat, layar panggilan pabrikan, dan layar alarm berbunyi tidak ada di daftar izin app uji, padahal spec §4.2 menyebutnya harus atau diusulkan tetap bisa dipakai.
- Android 8, setelah tombol Home: overlay menutup dalam sekitar 0,3 dtk, tetapi layar kunci baru di depan setelah sekitar 5,1 dtk.
- Telepon, SMS, dan kontak tidak terblokir (hanya layar pertama, 6 sampai 7 dtk).

### 5 dan 5b: pemutar YouTube

- Android 15: tiga video dan satu playlist mencapai `state=1`, masing-masing beberapa detik.
- Android 8: satu video dan satu playlist dicoba, keduanya tidak jalan: `API can only be initiated by a user gesture`; video juga `queueMicrotask is not defined`. Tidak ada error 152/153, jadi penyebabnya WebView 58 bawaan, bukan Referer.
- Percobaan tambahan di Android 8 dengan `mediaPlaybackRequiresUserGesture=false`: video, playlist, dan daftar unggahan mencapai `state=1` setelah diketuk. Gambarnya belum dipastikan tampil. Untuk ini `PlayerActivity.kt` mendapat extra diagnostik `nogesture` (mati secara bawaan).
- Referer yang dipakai `https://app.belajaryuk.android`, sedangkan app yang terpasang adalah `app.belajaryuk.spike`, jadi hasil ini belum tentu sama di app asli.
- 5b (Android 15): judul, logo, dan video terkait menuju URL `youtube.com/watch`; nama channel menuju URL channel; avatar tidak berefek; bagikan membuka lembar di dalam pemutar. Pembukaan browser luar dilakukan oleh kode app uji.

### 6: daftar unggahan channel (Android 15)

| Channel | Bentuk yang dicoba | Hasil |
|---|---|---|
| TED | `tedtalksdirector` (username lama) | Jalan; menjadi playlist `UUAuUUnT6oDeKwE6v1NGQxug` |
| TED | `TED`, `@TED`, `UCAuUUnT6oDeKwE6v1NGQxug` | Error 150 |
| ILLIT | `ILLIT_official`, `@ILLIT_official`, `UCEpFoWeCMCo5z3EvWaz6hQQ` | Error 150 |
| Channel berhandle Arab | nama, `@handle`, `UCGONWo6kCXGwtyA8SHrHIAw` | Error 150 |

Satu percobaan per bentuk. Keberadaan channel ILLIT dan Arab tidak dipastikan terpisah; kesimpulan bertumpu pada TED. Memutar ID playlist unggahan `UU…` secara langsung **belum diuji**. Android 8 hanya mencoba bentuk username lama.

## Usulan perubahan dan keputusannya

Disetujui 4 Desember 2026: butir 1 (pilihan pertama), 2, 3, dan 5 sudah ditulis ke spec. Butir 4 diputuskan pada hari yang sama: versi WebView minimum, sudah ditulis ke spec. Angka minimumnya belum diuji.

1. **§4.2, force-stop:** perlu keputusan. Pilihannya:
   - Terima sebagai batas yang tertulis; saat app dibuka lagi, kunci dipasang kembali dan Jangan Ganggu diakhiri atau dipulihkan.
   - Persempit celah dengan penjaga yang lebih sering. Ini tidak memulihkan apa pun setelah force-stop, hanya mengurangi kesempatan mencapai "Paksa berhenti".
   - Tinjau ulang pilihan AccessibilityService (§3). Pendekatan itu tidak dipilih karena aturan Play Store, dan belum diuji apakah ia bertahan setelah Stop.
2. **§4.2, penjaga:** pakai selang di bawah 60 dtk. Belum diuji dalam Doze, dan batas frekuensi alarm Android saat Doze perlu dicek sebelum memilih angka.
3. **§4.2, Jangan Ganggu:** tulis bahwa keadaan semula tidak selalu pulih persis, dan bahwa Jangan Ganggu milik pengguna bisa membuat panggilan tetap senyap.
4. **§4.3, WebView lama:** pilih antara versi WebView minimum atau mematikan syarat ketukan (cek dulu ketentuan YouTube). Uji di HP Android 8 asli.
5. **§4.3, channel:** terapkan cadangan yang sudah tertulis di spec (channel diganti playlist milik channel itu).

## Catatan untuk Bagian 2

- Jangan anggap `event.timeStamp` sebagai waktu dinding yang tepat; jendela pembacaan harus tahan selisih beberapa detik.
- Di Android 8 perubahan Jangan Ganggu tidak berlaku seketika, jadi jangan langsung memeriksa hasilnya.
- App harus memulihkan kunci dan Jangan Ganggu saat dibuka setelah dimatikan paksa.

## Yang masih butuh HP asli

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

Panggilan WhatsApp (risiko 1), penghemat baterai pabrikan (risiko 2), penolakan izin karena "pengaturan terbatas" atau Play Protect (risiko 9), Android 9 sampai 14, restart HP, dan suara.

Log dan tangkapan layar mentah hanya ada di komputer pengembang dan tidak ikut repositori.
