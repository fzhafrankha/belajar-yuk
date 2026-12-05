# Hasil uji Bagian 5 (suara) di emulator (bukan HP asli)

Dijalankan 5 Desember 2026 di cabang `tahap1-bagian5` (belum digabung saat diuji), kode pada `bbc7e43`. **Semua hasil berasal dari emulator tanpa layar** (`BelajarYuk_API_35` Android 15 dan `BelajarYuk_API_26` Android 8, satu per satu). **Tidak ada uji di HP asli: pemilik memilih melewatinya untuk sekarang.** Kode produk dan tes tidak diubah. Review akhir cabang berjalan bersamaan dengan uji ini; bila ada perbaikan sesudahnya, hasil di sini berlaku untuk `bbc7e43`.

**Uji ulang sesudah perbaikan** (5 Desember 2026, kode `05cb6d9`): hanya baris 1 (tes, build, lint), baris 39 (Android 8, dan langkah yang sama di Android 15), dan bagian slider dari baris 16 (Android 15) yang dijalankan lagi. **Semua baris lain masih berlaku untuk `bbc7e43`**, termasuk tes perangkat (baris 3 dan 4). Perbaikannya mengubah pemutar suara (`StreamPlayer`, `NoisePlayer`, `Sound`) dan satu angka di `CoreConfig`. Rincian di [baris 39](#gagal-baris-39); yang masih terbuka di [catatan bawaan](2026-12-bawaan-bagian-5.md).

## Kesimpulan

- Pilih file, putar file, ambience WAV, noise, gabungan ketiganya, jeda saat panggilan dan pemutar YouTube, pelepasan di akhir sesi, restart, dan pembaruan di atas data lama berjalan seperti di rencana pada kasus yang diuji.
- Satu **GAGAL** pada `bbc7e43`: di Android 8, sesudah panggilan masuk, volume file dan ambience kembali ke penuh, bukan ke nilai slider. Sudah diperbaiki dan **LULUS** diuji ulang untuk file pada `05cb6d9`; ambience tidak diuji ulang ([baris 39](#gagal-baris-39)).
- **Apakah ada suara yang terdengar tidak diketahui.** Yang diperiksa hanya trek audio, volumenya, fokus, dan wake lock.
- **Ambience Ogg belum pernah berhasil diputar.** Satu-satunya item Ogg yang dicoba dijawab 416 lalu 429 oleh server (di bawah). Sudah berubah untuk tiga rekaman rilis: lihat [uji tiga rekaman Ogg](#uji-tiga-rekaman-ogg-dari-rilis-ambience-v1-5-desember-2026).

Jumlah baris: 38 LULUS, 0 GAGAL, 9 TIDAK DIUJI. Baris 39 diuji ulang untuk file saja, tidak untuk ambience. Sebelum perbaikan baris 39 (`bbc7e43`): 37 LULUS, 1 GAGAL, 9 TIDAK DIUJI.

## Yang tidak bisa ditunjukkan emulator

Suara terdengar atau tidak, keras pelan antar warna noise, bunyi pecah saat digabung, HP yang benar-benar tidur (layar mati dan Doze), pembatasan penghemat baterai dan Jangan Ganggu pabrikan, earphone dicabut, panggilan telepon dan WhatsApp sungguhan, dan apa yang diucapkan TalkBack.

## Cara memeriksa

Sama seperti [bagian 4](2026-12-uji-bagian4.md): `dumpsys media.audio_flinger` (trek milik proses app, aliran media, volume kiri dan kanan), `dumpsys audio` (pemain, pemain yang dibisukan, tumpukan fokus), `dumpsys power` (wake lock dengan uid app; wake lock `ExoPlayer` tidak memuat nama app), `settings get global zen_mode` (1 = prioritas), dan `dumpsys netstats detail` (byte diterima uid app). Layar dibaca dengan `uiautomator dump`.

Tiga nada uji WAV 20 detik (440, 550, 660 Hz) dibuat sendiri dan hanya disalin ke emulator.

## Data ambience yang dipakai

`ambience.json` yang ada di git tetap kosong (`"items": []`). Untuk uji, dua item CC0 dari Wikimedia Commons dimasukkan sementara ke APK uji, lalu berkasnya dikembalikan sebelum commit.

| id | Berkas Commons | Format | Ukuran | Hasil |
|---|---|---|---|---|
| `forest` | [Réveil des oiseaux](https://commons.wikimedia.org/wiki/File:R%C3%A9veil_des_oiseaux.ogg) | Ogg | 10.633.133 byte | Tidak pernah diputar |
| `rain` (slot hujan; isinya rekaman hutan) | [Forêt (Joseph SARDIN)](https://commons.wikimedia.org/wiki/File:For%C3%AAt_%28Joseph_SARDIN%29.wav) | WAV 48 kHz stereo, 54 detik | 10.437.034 byte | Diputar |

**Ogg.** Percobaan pertama: app menerima sekitar 11 MB, lalu server menjawab HTTP 416 dan panel menulis "Ambience tidak bisa dimuat". Percobaan kedua: sekitar 11 MB lagi, lalu HTTP 429 (dibatasi). Tidak dicoba lagi. Sebab 416 belum diketahui: bisa dari server, bisa dari cara pemutar membaca Ogg lewat HTTP. WAV juga sempat dijawab 429 satu kali, dan berhasil lagi sekitar 9 menit kemudian.

**Unduh ulang.** Ya, ambience diunduh lagi tiap putaran. Selama 126 detik memutar WAV 54 detik (sekitar 2,3 putaran), app menerima 37,4 MB, sekitar 3,6 kali ukuran berkas. Saat dijeda, byte hampir tidak bertambah. Itu cocok dengan satu unduhan di awal ditambah satu per putaran: untuk berkas ini sekitar 10 MB tiap 54 detik, kira-kira 11 MB per menit.

## Tes, build, dan izin

| # | Uji | Hasil |
|---|---|---|
| 1 | `:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` | **LULUS**: 278 tes unit (134 `core`, 144 `app`), 0 gagal, 0 dilewati; lint 0 error, 30 peringatan. Pada `05cb6d9` (tanpa `--rerun-tasks`): 279 tes (134 `core`, 145 `app`), 0 gagal; lint 0 error, 30 peringatan |
| 2 | Izin gabungan APK (`aapt2 dump permissions`) | **LULUS**: tepat 13 baris di bawah |
| 3 | `:app:connectedDebugAndroidTest`, Android 15 | **LULUS**: 4 tes |
| 4 | `:app:connectedDebugAndroidTest`, Android 8 | **LULUS**: 4 tes |

```
uses-permission: android.permission.PACKAGE_USAGE_STATS
uses-permission: android.permission.SYSTEM_ALERT_WINDOW
uses-permission: android.permission.ACCESS_NOTIFICATION_POLICY
uses-permission: android.permission.SCHEDULE_EXACT_ALARM
uses-permission: android.permission.FOREGROUND_SERVICE
uses-permission: android.permission.FOREGROUND_SERVICE_SPECIAL_USE
uses-permission: android.permission.POST_NOTIFICATIONS
uses-permission: android.permission.RECEIVE_BOOT_COMPLETED
uses-permission: android.permission.INTERNET
uses-permission: android.permission.WAKE_LOCK
permission: app.belajaryuk.android.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
uses-permission: app.belajaryuk.android.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
uses-permission: android.permission.ACCESS_NETWORK_STATE
```

## Pembaruan di atas data lama (Android 15)

| # | Uji | Hasil |
|---|---|---|
| 5 | Pasang build `main` (`2f272fb`), buat jadwal, mulai sesi 20 menit, lalu `adb install -r` build cabang saat sesi berjalan | **LULUS**: jadwal dan sesi tetap (selain sisa waktu yang terus ditulis), layar kunci kembali, service di latar depan, Jangan Ganggu tetap menyala, tombol "Suara" muncul |
| 6 | Sesudah pembaruan | **LULUS**: tidak ada trek app; layar "Suara belajar" kosong ("No files chosen.") |

## Uji jalan, Android 15

| # | Uji | Hasil |
|---|---|---|
| 7 | Di luar sesi pilih dua file dan folder uji; nama tampil | **LULUS** |
| 8 | Hapus satu file: izin bacanya dilepas (`persisted=0x0`), dua lainnya tetap | **LULUS** |
| 9 | Selama peringatan 5 menit, kedua tombol pemilih nonaktif. "Remove" tetap aktif | **LULUS** |
| 10 | Selama sesi: layar kunci, panel suara, dan pemutar tidak punya jalan ke pemilih; membuka app utama lewat `adb` tetap menampilkan layar kunci | **LULUS** |
| 11 | Daftar ambience bawaan (kosong): panel menulis "Ambience belum tersedia.", tanpa tombol | **LULUS** |
| 12 | File: Putar, nama trek tampil, Berikutnya, Ulang berputar semua, satu, mati, Jeda | **LULUS** |
| 13 | Ambience WAV diputar | **LULUS** |
| 14 | Ambience Ogg diputar | **TIDAK DIUJI**: server menjawab 416 lalu 429 (di atas) |
| 15 | Noise brown, pink, white: tiap warna punya trek baru di aliran media | **LULUS** |
| 16 | File, ambience, dan noise bersamaan: tiga trek app, volume berbeda (-6,2, -12, -16 dB); slider mengubah volume trek dan tersimpan | **LULUS** |
| 17 | Sesi 5 menit Pomodoro 2/1: bunyi fase diputar pada menit ke-2 dan ke-3 saat noise jalan; tidak ada di akhir | **LULUS** |
| 18 | Layar mati 2 menit: trek file dan noise tetap jalan; wake lock app ada | **LULUS** |
| 19 | Layar mati 2 menit dengan ambience | **TIDAK DIUJI**: ambience saat itu dijawab 429 |
| 20 | Semua dijeda: wake lock app dan fokus hilang | **LULUS** |
| 21 | Jangan Ganggu menyala (`zen_mode` 1), pemain app tidak dibisukan | **LULUS** |
| 22 | `adb emu gsm call` saat file dan noise jalan: jeda saat berdering, lanjut sesudahnya dengan volume yang sama | **LULUS** |
| 23 | Membuka video di pemutar YouTube kunci: semua jeda, tidak lanjut sesudah pemutar ditutup | **LULUS** |
| 24 | Mode pesawat lalu Putar ambience: keterangan, proses app sama, kunci jalan | **LULUS** |
| 25 | Mode pesawat dimatikan, Putar lagi: ambience jalan | **LULUS** |
| 26 | Byte diterima app selama dua putaran lebih | **LULUS** (dicatat): diunduh ulang tiap putaran |
| 27 | File uji dihapus di tengah putar, lalu Berikutnya: file yang hilang dilewati, lalu "tidak bisa dibuka"; `pidof` sama, kunci jalan | **LULUS** |
| 28 | Sesi selesai sendiri: tidak ada trek app, wake lock, atau fokus | **LULUS** |
| 29 | Sesi dihentikan lebih awal saat noise jalan: tidak ada trek app, wake lock, atau fokus | **LULUS** |
| 30 | `adb reboot` saat noise dan file diputar: kunci kembali, tidak ada trek app sampai Putar diketuk | **LULUS** |
| 31 | Sesi berikutnya: volume, noise, pilihan ambience, dan ulang tetap; tidak ada yang diputar | **LULUS** |
| 32 | Bahasa ID dan EN: teks panel, dan `content-desc` tombol dan slider | **LULUS** |

## Uji jalan, Android 8

| # | Uji | Hasil |
|---|---|---|
| 33 | Pilih folder dan satu file, izin baca tersimpan, file diputar | **LULUS** |
| 34 | Noise (brown) diputar | **LULUS** |
| 35 | Ketiganya bersamaan: tiga trek app dengan volume berbeda | **LULUS** |
| 36 | Jangan Ganggu prioritas (global) menyala, trek tetap jalan | **LULUS** |
| 37 | Sesi 7 menit Pomodoro 2/1: empat bunyi fase saat suara belajar jalan | **LULUS** |
| 38 | Panggilan emulator: file dan ambience jeda saat berdering, semua lanjut sesudahnya | **LULUS** |
| 39 | Volume sesudah panggilan sama dengan slider | **LULUS** pada `05cb6d9` untuk file (**GAGAL** pada `bbc7e43`) |
| 40 | Akhir sesi: tidak ada trek app, wake lock, atau fokus; Jangan Ganggu mati | **LULUS** |

### GAGAL, baris 39

Temuan asli pada `bbc7e43`. Hasil sesudah perbaikan ada di bawahnya.

Langkah (Android 8, `BelajarYuk_API_26`):

1. Pilih file uji, mulai sesi, buka "Suara".
2. Putar file (volume 70, trek -6,2 dB) dan ambience (volume 50, trek -12 dB). Noise boleh ikut.
3. `adb emu gsm call 5551234`, tunggu sekitar 7 detik, `adb emu gsm cancel 5551234`.
4. Baca volume trek di `dumpsys media.audio_flinger`.

Yang terjadi: trek file dan ambience menjadi **0 dB (penuh)**, sedangkan nilai tersimpan dan slider tidak berubah. Jeda lalu Putar tidak memulihkannya. Menggeser slider memulihkan (file -13 dB), dan panggilan berikutnya mengulang masalah yang sama. Noise tidak terpengaruh (tetap -16 dB). Di Android 15 volume file tetap sesudah panggilan; ambience tidak diuji dengan panggilan di Android 15.

Dugaan, belum dibuktikan: Android 8 membisukan pemain selama berdering lalu memulihkannya ke volume 1,0 (saat berdering `dumpsys audio` mendaftar pemain app sebagai dibisukan), dan app tidak menulis ulang volumenya.

#### Perbaikan dan uji ulang (`05cb6d9`)

Dari bytecode Media3 1.11.1: `ExoPlayerImpl.setVolume` dan `DefaultAudioSink.setVolume` langsung kembali bila nilainya tidak berubah, jadi menulis ulang volume yang sama tidak pernah sampai ke trek audio. Perbaikannya dua:

- app menulis nilai tetangga dulu, baru nilai sebenarnya;
- volume file dan ambience ditulis lagi 500 ms sesudah fokus audio kembali (`SOUND_REGAIN_DELAY_MS`).

Langkah di atas diulang di Android 8 dengan file saja, volume trek dibaca 8 detik sesudah panggilan ditutup:

| Kode | Hasil |
|---|---|
| Sebelum perbaikan | -6,2 dB menjadi 0 dB; Jeda lalu Putar tetap 0 dB |
| Hanya nilai tetangga (percobaan, tidak di-commit) | 3 dari 4 panggilan 0 dB (yang ketiga -6,2 dB); dari keadaan 0 dB, Jeda lalu Putar memulihkan ke -6,2 dB |
| Dengan tulis ulang 500 ms | enam panggilan berturut-turut tetap -6,2 dB |
| Dengan noise ikut diputar | file -6,2 dB, noise -16 dB sesudah panggilan |
| Slider file digeser, lalu panggilan | -22 dB sebelum dan sesudah |

Android 15 (`05cb6d9`): satu panggilan, -6,2 dB sebelum dan sesudah; slider file digeser menjadi -22 dB pada trek, dan tetap -22 dB sesudah panggilan berikutnya.

APK uji ulang Android 8 dibangun dari isi kode yang kemudian di-commit sebagai `05cb6d9`.

Batas: ambience tidak diuji ulang (memakai pemutar dan cara tulis volume yang sama; dibaca dari kode). Hasil percobaan tanpa tulis ulang cocok dengan pemulihan oleh sistem yang datang sesudah app melanjutkan pemutaran, tetapi itu tetap dugaan. Jeda 500 ms dipilih, bukan diukur. Dua sisa risiko di Android 8, keduanya disimpulkan, tidak diukur:

- Walau perbaikan bekerja, suara bisa penuh sampai sekitar 500 ms sesudah tiap panggilan. Bacaan pada detik ke-8 tidak bisa menunjukkan ini.
- Bila pemulihan sistem datang lebih dari 500 ms kemudian (mungkin di HP asli), suara tetap penuh sampai slider digeser atau Jeda lalu Putar diketuk.

## TIDAK DIUJI karena butuh HP asli

| # | Uji | Hasil |
|---|---|---|
| 41 | Suara terdengar, keras pelan tiap warna noise, gabungan tidak pecah | **TIDAK DIUJI** |
| 42 | Layar mati lama dan Doze pada HP yang benar-benar tidur | **TIDAK DIUJI** |
| 43 | Penghemat baterai dan Jangan Ganggu pabrikan | **TIDAK DIUJI** |
| 44 | Earphone dicabut | **TIDAK DIUJI** |
| 45 | Panggilan telepon dan WhatsApp sungguhan | **TIDAK DIUJI** |
| 46 | TalkBack membaca label, termasuk nilai persen slider (tidak muncul di `uiautomator dump`) | **TIDAK DIUJI** |
| 47 | Jangan Ganggu milik pengguna yang lebih ketat (senyap total) di Android 15+ | **TIDAK DIUJI** |

## Terlihat saat uji, tidak dihitung GAGAL

- "Diputar: nama file" tetap tampil saat file dijeda atau sesudah file tidak bisa dibuka.
- Keterangan ambience gagal tetap tampil sampai ambience diputar lagi.
- File yang sedang diputar tetap berbunyi dari sisa yang sudah dibaca walau berkasnya dihapus.

## Keadaan emulator sesudah uji

App dicopot dan folder uji dihapus di kedua AVD, mode pesawat dan Jangan Ganggu mati, kedua emulator dimatikan. Selama uji di Android 15, lama tunggu berhenti di app diset 30 detik (hilang bersama data app).

Sesudah uji ulang pada `05cb6d9`, app dicopot dan file uji dihapus lagi di kedua AVD, dan kedua emulator dimatikan. Saat dimatikan, sesi uji masih berjalan dengan `zen_mode` 1 dan nilainya tidak dibaca lagi: Jangan Ganggu mungkin masih menyala di kedua AVD. Periksa sebelum uji berikutnya.

## Pemeriksaan HP asli yang masih terbuka

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

Belum dikerjakan; **bukan syarat merge** (pilihan pemilik).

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

## Uji tiga rekaman Ogg dari rilis `ambience-v1` (5 Desember 2026)

Emulator tanpa layar saja (`BelajarYuk_API_35` dan `BelajarYuk_API_26`, satu per satu), kode `dc13969` ditambah `ambience.json` berisi tiga alamat rilis GitHub (belum di-commit saat diuji). **Tidak ada yang mendengarkan dan tidak ada uji HP asli.** Bagian ini menggantikan keterangan di atas bahwa ambience Ogg belum pernah diputar, hanya untuk tiga berkas ini. Sebab 416 pada item Ogg yang dulu tetap belum diketahui.

Tes dan build (`--rerun-tasks`): 279 tes unit (134 `core`, 145 `app`), 0 gagal, 0 dilewati; lint 0 error, 30 peringatan; `assembleDebug` berhasil.

Berkas rilis: `rain.ogg` 1.037.103 byte, `forest.ogg` 1.870.292 byte, `cafe.ogg` 2.548.981 byte. Dari komputer uji, beberapa permintaan ke GitHub diputus (connection reset) sebelum ada status HTTP; sesudah diulang, ketiganya menjawab 200.

"Jalan" berarti trek audio milik app aktif dan penghitung frame (`Server` di `dumpsys media.audio_flinger`) terus naik pada tiap bacaan (jeda bacaan 5 sampai 10 detik), tanpa underrun di trek. Jeda yang sangat pendek di sambungan putaran tidak bisa dilihat dengan cara ini.

| Item | Android 15 | Android 8 |
|---|---|---|
| `rain` (73 detik) | **LULUS**: sekitar 235 detik, melewati tiga batas putaran | **LULUS**: sekitar 126 detik audio, melewati satu batas putaran |
| `forest` (132 detik) | **LULUS**: 180 detik, melewati satu batas putaran | **LULUS**: sekitar 28 detik; batas putaran tidak diuji |
| `cafe` (180 detik, mono) | **LULUS**: sekitar 27 detik; batas putaran tidak diuji | **LULUS**: sekitar 28 detik; batas putaran tidak diuji |
| Jeda lalu Putar (`rain`) | **LULUS**: penghitung diam sekitar 100 detik, lalu naik lagi di trek yang sama | **LULUS**: sama, jeda sekitar 20 detik |

Selama uji tidak ada galat yang menghentikan pemutaran: tidak ada baris galat pemutar di logcat dan panel tidak menampilkan keterangan gagal. Unduhan yang gagal lalu berhasil sesudah diulang tidak akan terlihat dengan cara ini.

Di Android 8 frame terpakai sekitar 44.100 per detik pada trek ambience 48 kHz. Trek noise 44,1 kHz di AVD yang sama juga lebih lambat sekitar 8% dari nominalnya, jadi ini tidak khusus ambience. Sebabnya tidak diperiksa.

**Byte diterima app** (`dumpsys netstats`, uid app, Android 15):

| Keadaan | Byte |
|---|---|
| `rain` jalan, kira-kira 4 menit pertama (termasuk muatan awal) | 7.272.891 |
| dari jumlah itu, pada sekitar 30 detik pertama | 4.326.463 |
| tambahan sesudahnya, per lonjakan (jarak antar lonjakan kira-kira satu putaran) | sekitar 1,4 sampai 1,6 juta |
| sekitar 12 detik pertama sesudah Jeda | 1.491.162 |
| 90 detik berikutnya, masih dijeda | 104 |

Jadi `rain` diunduh lagi selama diputar, kira-kira 1,1 sampai 1,3 MB per menit sesudah muatan awal (dihitung dari 1,4 sampai 1,6 juta byte tiap putaran 73 detik), dan saat dijeda berhenti sesudah unduhan yang tersisa. Angkanya lebih besar daripada ukuran berkas; rinciannya tidak diperiksa. Untuk `forest`, 185 detik pertama (termasuk muatan awal) 6.579.072 byte.

**Sesudah uji:** app dicopot di kedua AVD dan kedua emulator dimatikan. `zen_mode` bernilai 1 di kedua AVD sebelum uji ini (sisa uji sebelumnya); sebelum dimatikan sudah dimatikan dan dibaca 0.

## Uji cache ambience (6 Desember 2026)

Pilihan pemilik: tiap rekaman ambience diunduh sekali, lalu diputar dari cache (kode `351ffaf`). Emulator tanpa layar saja (`BelajarYuk_API_35` dan `BelajarYuk_API_26`, satu per satu). **Tidak ada yang mendengarkan dan tidak ada uji HP asli.** Bagian ini menggantikan keterangan di atas bahwa `rain` diunduh lagi selama diputar.

Tes dan build (`--rerun-tasks`): 280 tes unit (134 `core`, 146 `app`), 0 gagal, 0 dilewati; lint 0 error, 30 peringatan; `assembleDebug` berhasil. Tes perangkat tidak dijalankan.

Byte diterima uid app: Android 15 dari peta statistik uid di `dumpsys netstats detail`, Android 8 dari jumlah `rb` di bagian `UID stats`. Isi cache dibaca lewat `run-as`.

**Android 15** (pasang bersih):

| Langkah | Byte diterima | Hasil |
|---|---|---|
| `rain` pertama kali (berkas 1.037.103 byte) | 2.161.608, 2,1 kali ukuran berkas, hampir semuanya dalam sekitar 35 detik pertama | Cache berisi tepat 1.037.103 byte |
| Diteruskan sampai sekitar 267 detik (lebih dari tiga putaran) | tambahan 0 | **LULUS** |
| Sesi dihentikan, sesi baru, `rain` 90 detik (proses sama) | 0 | **LULUS** |
| App di-force-stop, mode pesawat, `rain` 90 detik di proses baru | 0 | **LULUS**: trek terus memakai frame |
| `cafe` pertama kali (2.548.981 byte, 180 detik), sampai lewat satu putaran | 2.893.714 (1,1 kali); sesudah berkas lengkap tambahan 0 | **LULUS**: cache bertambah tepat 2.548.981 byte |
| Cache dihapus, `cafe` diulang sampai lewat satu putaran | 2.881.635 | **LULUS** |
| Cache dihapus, `rain` diulang | 1.595.114 (1,5 kali) | Dicatat |

Byte unduhan pertama lebih besar daripada ukuran berkas, padahal yang tersimpan tepat seukuran berkas. Rinciannya tidak diperiksa.

Pada pemutaran `cafe` yang pertama, trek mencatat 11.904 frame underrun (sekitar seperempat detik) sekali, pada saat yang tidak terpantau. Angkanya tidak bertambah di batas putaran berikutnya, dan pengulangan dari cache kosong tidak mencatat underrun. Sebabnya tidak diperiksa.

**Android 8:**

| Langkah | Byte diterima | Hasil |
|---|---|---|
| `rain` pertama kali | 1.772.789 (1,7 kali) | Cache berisi tepat 1.037.103 byte |
| Diteruskan melewati satu batas putaran | tambahan 111 | **LULUS** |
| `forest` pertama kali (1.870.292 byte, 132 detik), sekitar 188 detik audio | 2.573.725 (1,4 kali); sesudah berkas lengkap tambahan 0 | **LULUS**: cache bertambah tepat 1.870.292 byte, tanpa underrun |

Percobaan pertama di Android 8 tidak memutar apa pun dan tidak mengunduh apa pun: `dumpsys media.audio_flinger` menulis "AudioFlinger may be deadlocked", dan thread pemutar tertahan di `AudioSystem.newAudioSessionId`. Sesudah emulator di-restart, langkah di atas jalan. Sebabnya tidak diperiksa.

**Kegagalan yang dibuat sengaja** (Android 15):

| Keadaan | Hasil |
|---|---|
| Isi cache `rain` ditimpa nol seukuran aslinya, lalu Putar | **LULUS**: galat `UnrecognizedInputFormatException`, panel menulis ambience tidak bisa dimuat, salinan `rain` terhapus (`cafe` tetap), proses app sama |
| Putar lagi sesudahnya | **LULUS**: diunduh lagi (1.342.512 byte) dan jalan |
| Folder cache diganti berkas biasa sehingga cache tidak bisa dibuka | **LULUS**: ambience jalan secara stream, tanpa crash |

Selain galat yang sengaja dibuat, tidak ada baris galat pemutar di logcat pada pemeriksaan yang dilakukan.

**Tidak diuji:** rekaman yang baru terunduh sebagian lalu internet putus (hanya keputusan simpan atau hapusnya yang ada tes unit); pembuangan isi lama saat cache penuh (ketiga rekaman berjumlah sekitar 5,5 MB dari batas 20 MB); sistem menghapus cache saat ruang menipis; `forest` di Android 15 dan `cafe` di Android 8.

**Sesudah uji:** app dan datanya dicopot di kedua AVD, mode pesawat mati, `zen_mode` 0 sebelum dan sesudah uji, kedua emulator dimatikan. Di Android 8, `zen_mode` masih 1 sesudah app dicopot saat sesi berjalan, lalu dimatikan lewat panel cepat.
