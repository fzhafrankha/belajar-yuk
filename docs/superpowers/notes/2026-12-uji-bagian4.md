# Hasil uji Bagian 4 di emulator (bukan HP asli)

Dijalankan 5 Desember 2026 di cabang `tahap1-bagian4` (belum digabung), kode pada `e2d278b`. **Semua hasil berasal dari emulator tanpa layar** (`BelajarYuk_API_35` Android 15 dan `BelajarYuk_API_26` Android 8, satu per satu). Kode produk dan tes tidak diubah. Review akhir seluruh cabang berjalan bersamaan dengan uji ini; bila ada perbaikan sesudahnya, hasil di sini berlaku untuk `e2d278b`.

Perbaikan sesudahnya ada di `3e204e6` (teks tombol salin dan cadangan waktu sebelum bunyi dilepas). Hanya baris 24 dan 25 yang diulang pada kode itu, hanya di Android 15, dan keduanya LULUS ([rincian](#ulangan-pada-3e204e6)). Selebihnya tetap berlaku untuk `e2d278b`.

## Kesimpulan

- Kuis, pilihan teknik, fase belajar dan istirahat, pembaruan di atas data lama, dan restart di tengah sesi berjalan seperti di rencana pada kasus yang diuji.
- Di tiap pergantian fase yang diamati, app memutar nada pendek di aliran media saat Jangan Ganggu menyala. **Apakah nada itu terdengar belum diketahui**: emulator berjalan tanpa jendela dan tidak ada yang mendengarkan.
- Dua GAGAL, keduanya di kode yang sudah ada sebelum bagian 4:
  - Sesudah restart di tengah sesi, layar selesai menulis menit belajar yang kurang (sesi 10 menit tertulis "7 menit belajar"). Sudah tercatat di [catatan bawaan](2026-12-bawaan-bagian-2-3.md).
  - Layar kunci sesi terjadwal sempat menulis jam selesai satu menit lebih awal.
- Bunyi tidak dipindah ke `STREAM_ALARM`. Rencana memintanya bila bunyi media tidak terdengar, tetapi di emulator ini hal itu tidak bisa diamati. Keputusannya menunggu uji di HP asli.

## Cara memeriksa bunyi

`adb shell dumpsys media.audio_flinger` mencatat tiap trek audio yang ditambah dan dilepas, beserta proses pemiliknya, jenis aliran, dan jamnya. Yang dihitung hanya trek milik proses app, di aliran media (jenis 3). Keadaan Jangan Ganggu dibaca dari `settings get global zen_mode` (1 = prioritas). Ini membuktikan app memutar nada dan nada sampai ke pencampur audio emulator, **bukan** bahwa nada terdengar dari pengeras suara.

Di kedua versi trek hidup sekitar 340-500 ms dan sekitar 14.400 frame (300 ms pada 48 kHz) terpakai sebelum trek dilepas. Apakah ujung bunyi terpotong di HP asli belum diketahui. Angka ini dari `e2d278b`; ukuran pada `3e204e6` ada di [ulangan](#ulangan-pada-3e204e6).

## Lingkungan

Izin di Android 15 diberikan lewat `adb`, jadi layar izin sudah menunjukkan "Allowed". Di Android 8 akses Jangan Ganggu diberikan lewat halaman pengaturan, sisanya lewat `adb`. Tidak ada login dan tidak ada data pribadi yang diketik. Data uji: situs `wikipedia.org` dan satu video Blender Foundation. Jam di tabel adalah jam emulator.

## Tes dan build

| Uji | Hasil |
|---|---|
| `:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` | **LULUS**: 239 tes unit (116 `core`, 123 `app`), 0 gagal, 0 dilewati; lint 0 error, 21 peringatan |
| `:app:connectedDebugAndroidTest`, Android 15 | **LULUS**: 4 tes |
| `:app:connectedDebugAndroidTest`, Android 8 | **LULUS**: 4 tes |

## Pembaruan di atas data lama (Android 15)

| # | Uji | Hasil |
|---|---|---|
| 1 | Pasang build `main` (`2c41d6e`), buat jadwal dengan satu situs dan satu video, mulai sesi 20 menit lewat "Mulai sekarang", lalu `adb install -r` build cabang saat sesi berjalan | **LULUS**: data tersimpan sama (selain sisa waktu yang terus ditulis), layar kunci kembali dengan sisa waktu yang berlanjut dan jam selesai yang sama, service tetap di latar depan, Jangan Ganggu tetap menyala, tanpa label fase |
| 2 | Sesudah sesi dihentikan, buka jadwal lama | **LULUS**: jadwal ada, situs dan video tetap 2, teknik "No technique" |

## Uji jalan, Android 15

| # | Uji | Hasil |
|---|---|---|
| 3 | Pasang bersih: Sambutan, Izin, lalu kuis tampil | **LULUS** |
| 4 | 12 jawaban `daaadaaabaaa`: dua teknik (Pomodoro utama, active recall pendukung), langkah Pomodoro berisi angka 25 dan 5, tanpa poin | **LULUS** |
| 5 | Putar layar di pertanyaan 6: halaman tetap, jawaban pertanyaan 5 masih terpilih | **LULUS** |
| 6 | Yang tersimpan: versi kuis, waktu, id pertanyaan dan id pilihan | **LULUS** |
| 7 | Dari Beranda, kuis membuka hasil tersimpan | **LULUS** |
| 8 | "Lewati kuis" di tengah pengisian ulang: jawaban tersimpan tidak berubah, hasil lama tampil | **LULUS** |
| 9 | Jawab 5, lewati 7: pesan "setidaknya 6 pertanyaan", tanpa saran. Hasil lama terganti oleh 5 jawaban itu (batas di bawah) | **LULUS** |
| 10 | Dua ketukan cepat pada satu pilihan: hanya satu pertanyaan maju, pertanyaan berikutnya tidak terjawab | **LULUS** |
| 11 | Dua ketukan lambat, berjarak lebih dari batas ketuk ganda sistem | **TIDAK DIUJI** |
| 12 | Back di pertanyaan 1 kembali ke pembuka | **LULUS** |
| 13 | Ganti bahasa EN ke ID lewat Pengaturan: pembuka, pertanyaan, hasil, dan nama teknik (juga di editor jadwal) ikut berganti | **LULUS** |
| 14 | Jadwal baru dan "Mulai sekarang" memilih Pomodoro 25/5 dari hasil kuis | **LULUS** |
| 15 | Menit belajar 0: "Simpan" tidak bisa diketuk | **LULUS** |
| 16 | Tombol Next dan Done di papan ketik: menit belajar ke menit istirahat, lalu papan ketik tertutup. Next dari "Menit" sesi pindah ke menit belajar (melewati daftar teknik), atau ke niat belajar bila tanpa teknik | **LULUS** |
| 17 | Jadwal dalam 5 menit sebelum mulai: pilihan teknik dan kedua kolom fase tidak bisa diubah | **LULUS** |
| 18 | Sesi terjadwal 5 menit, fase 2/1: label "Belajar" dan "Istirahat. Kunci tetap menyala.", sisa fase berganti sesuai jam | **LULUS** |
| 19 | Sesi itu: app memutar nada pada 11:24:00 dan 11:25:00, aliran media, Jangan Ganggu menyala | **LULUS** |
| 20 | Sesi itu: tidak ada nada saat mulai (11:22) dan saat selesai (11:27) | **LULUS** |
| 21 | Home saat istirahat: layar kunci kembali ke depan | **LULUS** |
| 22 | Layar dimatikan melewati pergantian 11:25: nada tetap diputar tepat waktu **di emulator**, yang tidak tidur seperti HP | **LULUS** |
| 23 | Layar selesai menulis "5 menit belajar", termasuk istirahat | **LULUS** |
| 24 | "Mulai sekarang" 3 menit, fase 2/2 (berakhir di tengah istirahat): satu nada saat istirahat mulai, tidak ada nada saat selesai | **LULUS** |
| 25 | Chip "salin dari jadwal" ikut menyalin teknik dan fase 2/1 | **LULUS** |
| 26 | `adb reboot` dua kali dalam satu sesi 10 menit: layar kunci kembali, fase mengikuti jam sesi (tidak mulai ulang dari belajar), Jangan Ganggu menyala | **LULUS** |
| 27 | Restart yang melewati satu pergantian fase: tidak ada nada saat app hidup lagi | **LULUS** |
| 28 | Pergantian sesudah restart: nada diputar (11:36:06, 11:39:06, 11:40:06, 11:42:06, 11:43:06), tidak ada nada saat selesai | **LULUS** |
| 29 | Layar selesai sesudah restart itu | **GAGAL**: sesi 10 menit tertulis "7 menit belajar" (rincian di bawah) |
| 30 | Jam "Sampai" di layar kunci sesi terjadwal | **GAGAL**: sempat tertulis satu menit lebih awal (rincian di bawah) |
| 31 | Bunyi benar-benar terdengar | **TIDAK DIUJI** |
| 32 | Label fase di layar kunci dalam bahasa Inggris | **TIDAK DIUJI** |
| 33 | Fokus TalkBack saat halaman kuis berganti | **TIDAK DIUJI** |
| 34 | Id teknik yang tidak dikenal atau data tersimpan yang rusak di perangkat (hanya tes unit) | **TIDAK DIUJI** |
| 35 | Menit fase kosong atau 121 di perangkat (hanya tes unit) | **TIDAK DIUJI** |
| 36 | Pemeriksaan fase lewat alarm penjaga saat timer service tertidur | **TIDAK DIUJI** |

**Baris 29.** Langkah: mulai sesi 10 menit, restart HP di tengah sesi (di sini dua kali, sekitar 1 dan 3 menit sesudah mulai), tunggu sampai selesai. Riwayat menyimpan awal sesi sebagai saat app hidup lagi sesudah restart terakhir, bukan awal sesi. Keputusan 23 (seluruh sesi ditulis) tidak terpenuhi sesudah restart. Sudah tercatat sejak bagian 2 dan sengaja tidak dikerjakan di bagian ini.

**Baris 30.** Langkah: buat jadwal yang mulai beberapa menit lagi, biarkan sesi mulai, baca layar kunci. Untuk sesi 11:22-11:27, bacaan pada 11:22:22 menulis "Sampai 11.26" dengan sisa 4:38; sedetik kemudian "Sampai 11.27" dengan sisa 4:37. Diamati satu kali. Dugaan dari pembacaan kode (belum dibuktikan): jam itu dihitung dari waktu sekarang ditambah sisa waktu, lalu dipotong ke menit, sehingga selisih beberapa milidetik dari menit bulat terlihat sebagai satu menit. Baris kodenya tidak diubah bagian 4.

**Terlihat juga, tidak dihitung GAGAL.** Sesi tanpa pelajaran memakai judul "Belajar", dan label fase belajar juga "Belajar", jadi kata itu tampil dua kali di layar kunci.

## Uji jalan, Android 8

| # | Uji | Hasil |
|---|---|---|
| 37 | Pasang bersih, pilih Bahasa Indonesia, Izin, lalu kuis tampil | **LULUS** |
| 38 | Kuis bahasa Indonesia sampai hasil: Pomodoro dan active recall, langkah berisi angka 25 dan 5 | **LULUS** |
| 39 | App dihentikan paksa dan dibuka lagi: hasil tersimpan terbaca | **LULUS** |
| 40 | "Mulai sekarang" memilih Pomodoro; sesi 7 menit fase 2/1: label dan sisa fase berganti | **LULUS** |
| 41 | App memutar nada pada 11:51:35, 11:52:35, 11:54:35, 11:55:35, aliran media, Jangan Ganggu menyala | **LULUS** |
| 42 | Tidak ada nada saat mulai (11:49:35) dan saat selesai (11:56:35) | **LULUS** |
| 43 | Home saat istirahat: layar kunci kembali ke depan | **LULUS** |
| 44 | Layar selesai "7 menit belajar", Jangan Ganggu mati | **LULUS** |
| 45 | Bunyi benar-benar terdengar | **TIDAK DIUJI** |
| 46 | Restart, layar mati, jadwal beku, dan sesi terjadwal dengan fase | **TIDAK DIUJI** |

## Ulangan pada `3e204e6`

Android 15 saja, emulator tanpa layar, 5 Desember 2026. Tes unit dan build diulang dengan `--rerun-tasks`: 239 tes (116 `core`, 123 `app`), 0 gagal, lint 0 error, 21 peringatan. Tes perangkat tidak diulang.

| # | Uji | Hasil |
|---|---|---|
| 25 | Jadwal dengan situs `wikipedia.org`, Pomodoro, fase 2/1: label chip "Copy settings from a schedule:", dan mengetuk chip memilih Pomodoro dengan fase 2/1 | **LULUS** |
| 25 | Sesudah bahasa app diganti lewat Pengaturan: label "Salin pengaturan dari jadwal:" (ketukan chip tidak diulang dalam bahasa Indonesia) | **LULUS** |
| 24 | "Mulai sekarang" 3 menit, fase 2/2, mulai 12:11:12: satu trek bunyi pada 12:13:11 saat istirahat mulai, aliran media; tidak ada trek app saat mulai maupun saat selesai (dibaca sampai sekitar 30 detik sesudah selesai) | **LULUS** |

Jangan Ganggu menyala saat dibaca di tengah sesi dan mati sesudah selesai. Trek itu berhenti 395 ms sesudah ditambah (`AT::remove`, 12:13:11.925 sampai 12:13:12.320, status `S`) dan baru dilepas pada 600 ms (`removeTrack_l`). Pada `e2d278b`, dua trek yang catatannya masih ada dilepas pada 400 dan 433 ms, 1-9 ms sesudah `AT::remove` (status `S` pada yang pertama, `T` pada yang kedua). Jadi pelepasan mundur sesuai cadangan 200 ms. Frame terpakai tetap 14.400, sehingga dari sini tidak bisa diketahui apakah ujung bunyi pernah terpotong; itu tetap perlu HP asli. Diukur satu kali.

Sesudahnya app dicopot, Jangan Ganggu mati, dan emulator dimatikan.

## Batas yang diketahui

- Kuis yang diulang dan diselesaikan dengan 1-5 jawaban mengganti hasil lama, jadi saran sebelumnya hilang (keputusan 12; terlihat di baris 9).
- Label fase hanya ada di layar kunci utama, tidak di browser belajar, pemutar, atau notifikasi (dari pembacaan kode).
- Dengan layar mati bunyi bisa terlambat, dan saat Doze bunyi menunggu HP bangun (keputusan 21; tidak bisa diamati di emulator).
- Jadwal yang hanya punya teknik (tanpa app dan situs) tidak punya chip "salin dari jadwal" (terlihat di Android 15).
- Isi kuis di `quiz.json` masih draf yang belum dibaca pemilik.

## Daftar uji yang butuh HP asli

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

Semua di bawah ini **belum diuji**.

- [ ] Bunyi pergantian fase benar-benar terdengar saat Jangan Ganggu menyala, di Android 8 dan yang lebih baru; cukup keras pada volume media biasa dan pelan bila volume media 0. Bila tidak terdengar, putuskan apakah pindah ke `STREAM_ALARM`.
- [ ] Ujung bunyi tidak terpotong (sejak `3e204e6` pelepasan dijadwalkan sesudah lama nada 400 ms ditambah cadangan 200 ms; terpotong atau tidak belum diuji di HP asli).
- [ ] Bunyi dengan layar mati: seberapa terlambat, dengan dan tanpa charger.
- [ ] Bunyi saat Doze, pada sesi panjang tanpa charger.
- [ ] Jangan Ganggu dan penghemat baterai buatan pabrikan: bunyi dan fase tetap jalan.
- [ ] Bunyi saat ada panggilan masuk, video di pemutar, atau earphone terpasang.
- [ ] TalkBack: fokus saat halaman kuis berganti, dan pengumuman label fase.
- [ ] Daftar HP asli dari bagian 2 di `rencana-utama.md` dan dari [bagian 3](2026-12-uji-bagian3.md).

## Keadaan emulator sesudah uji

App dicopot dari kedua AVD. Rotasi otomatis Android 15 dikembalikan menyala dengan rotasi 0. Jangan Ganggu mati di keduanya. Bahasa sistem tidak diubah.
