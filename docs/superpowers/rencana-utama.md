# Belajar Yuk! — Rencana Utama

Per 2026-12-06. Status bagian di berkas ini diperbarui manual.

## Posisi sekarang

Tahap 1 bagian 1 sampai 5 sudah selesai dan digabung ke `main`. Isi kuisnya masih draf yang menunggu bacaan pemilik. Bagian 5 (suara) diverifikasi di emulator saja. Tahap 2 sub-proyek 1 (nilai, target, dashboard, perkiraan SAS) sudah digabung lewat PR #8. Sub-proyek 2 (latihan soal) dibangun di cabang `tahap2-bagian2` (belum digabung): kode, alat konten, 8 bab soal asli (Matematika Merdeka kelas 10 dan IGCSE Mathematics) dan spike PDF Pearson sudah ada; paket belum terbit ke rilis GitHub dan uji emulator menunggu itu; tugas Pearson ditunda menunggu jawaban pemilik. Rencana: [latihan soal](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md).

Belajar Yuk! adalah app yang mengunci HP selama sesi belajar, pada jadwal dan durasi yang ditentukan pengguna. App ini juga membantu memilih teknik belajar dan menyediakan suara untuk konsentrasi. Sasarannya pengguna umum di seluruh dunia, dalam bahasa Indonesia dan Inggris.

## Keputusan yang sudah disepakati

Tahap 1 dibuat untuk Android tanpa akun, dengan Kotlin dan Jetpack Compose, untuk Android 8.0 ke atas.

- Semua app diblokir kecuali daftar izin. Situs dan app tertentu bisa diizinkan, misalnya video pelajaran di YouTube dan Google.
- Telepon, SMS, kontak, dan WhatsApp tidak pernah dikunci; notifikasi disenyapkan.
- WhatsApp hanya bisa diganti app pesan yang dikenal. App Keamanan Xiaomi diblokir selama sesi.
- Berhenti lebih awal: tunggu dulu, lalu ketik ulang niat belajar.
- Jeda istirahat teknik belajar (misalnya Pomodoro) terjadi di dalam sesi, kunci tetap menyala.
- YouTube hanya lewat pemutar sematan resmi; yang didaftarkan video dan playlist.
- Kuis merekomendasikan teknik belajar, bukan gaya belajar.
- Suara: file musik sendiri, ambience online, dan noise (brown, pink, white).
- Bahasa Indonesia dan Inggris.
- Palet sendiri untuk mode terang dan gelap; layar kunci selalu gelap.
- Lisensi GPL-3.0-only, repo publik, target rilis Google Play.

## Lima tahap

Android dikerjakan lebih dulu; tahap 3 sampai 5 belum didesain dan belum dibagi menjadi bagian. Tahap 2 sudah didesain: [spec tahap 2](specs/2026-12-06-belajar-yuk-tahap2-nilai-dashboard-latihan-design.md).

1. **Android tanpa akun.** Jadwal, kunci dengan daftar izin, browser belajar, berhenti lebih awal, kuis teknik belajar, dan suara. Sedang berjalan.
2. **Nilai, target, dashboard, dan latihan soal.** Pengguna memasukkan nilai sekolah dan target per pelajaran per semester; dashboard di Beranda menampilkan peningkatan per pelajaran dan perkiraan SAS; latihan soal per bab (soal asli, diunduh saat dibutuhkan) ikut memengaruhi perkiraan. Cakupan: SMA kelas 10 sampai 12 (Kurikulum Merdeka) dan Pearson Edexcel IGCSE dan A Level; Matematika, Fisika, Kimia, Biologi. Desain disetujui 2026-12-06; dua sub-proyek: (1) nilai dan dashboard, (2) latihan soal. Sub-proyek 1 (nilai, target, dashboard, perkiraan SAS) selesai di cabang `tahap2-bagian1`, belum digabung ke `main`: [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian1-nilai-dashboard.md), [hasil uji](notes/2026-12-uji-tahap2-bagian1.md) (emulator saja, belum di HP asli). Sub-proyek 2 (latihan soal) belum dikerjakan.
3. **Server, akun, dan AI.** Chat AI di layar kunci; evaluasi AI atas nilai, kerajinan, dan teknik belajar; penilaian AI apakah suatu video termasuk pelajaran. Penggunanya bisa termasuk anak di bawah umur.
4. **Desktop.** macOS, Windows, dan Linux.
5. **Sinkron** antar perangkat.

iPhone tidak termasuk rencana.

## Enam bagian tahap 1

Lima dari enam bagian sudah selesai dan digabung; rencana rinci ditulis per bagian, sebelum bagian itu dikerjakan.

| Bagian | Isi | Status | Catatan |
| --- | --- | --- | --- |
| 1. Fondasi | Kerangka proyek, uji coba kecil, logika inti beserta tesnya | Selesai | [Rencana](plans/2026-12-03-belajar-yuk-tahap1-bagian1-fondasi.md), PR #1 |
| 2. Mesin sesi dan kunci | Jadwal, izin, Jangan Ganggu, restart, berhenti lebih awal, layar, dua bahasa | Selesai | [Rencana](plans/2026-12-04-belajar-yuk-tahap1-bagian2-kunci.md), [PR #2](https://github.com/fzhafrankha/belajar-yuk/pull/2) |
| 3. Browser belajar dan YouTube | Situs yang diizinkan, Google bila dipilih, video dan playlist di pemutar resmi, versi WebView minimum | Selesai (diuji di emulator, belum di HP asli) | [Rencana](plans/2026-12-04-belajar-yuk-tahap1-bagian3-browser.md), [hasil uji](notes/2026-12-uji-bagian3.md), [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md), [belum dikerjakan](notes/2026-12-bawaan-bagian-3-4.md), [PR #3](https://github.com/fzhafrankha/belajar-yuk/pull/3) |
| 4. Kuis dan jeda istirahat | 12 pertanyaan, rekomendasi teknik, fase belajar dan istirahat di layar | Selesai (diuji di emulator, belum di HP asli) | Isi kuis masih draf, belum dibaca pemilik. [Rencana](plans/2026-12-05-belajar-yuk-tahap1-bagian4-kuis.md), [hasil uji](notes/2026-12-uji-bagian4.md), [belum dikerjakan](notes/2026-12-bawaan-bagian-4-5.md), [PR #4](https://github.com/fzhafrankha/belajar-yuk/pull/4) |
| 5. Suara | File sendiri, ambience online, noise; tetap jalan saat layar mati | Selesai (diuji di emulator, belum di HP asli) | Ambience: tiga rekaman dari rilis `ambience-v1`. [Rencana](plans/2026-12-05-belajar-yuk-tahap1-bagian5-suara.md), [hasil uji](notes/2026-12-uji-bagian5.md), [catatan bawaan](notes/2026-12-bawaan-bagian-5.md), [PR #5](https://github.com/fzhafrankha/belajar-yuk/pull/5), [PR #6](https://github.com/fzhafrankha/belajar-yuk/pull/6) |
| 6. Rilis Google Play | Akun developer, uji tertutup, kebijakan privasi, formulir keamanan data | Ditunda | Diputuskan 2026-12-04: belum diunggah ke Google Play. Syaratnya dicek ulang sebelum rilis |

Rincian perilaku tiap fitur ada di [spec tahap 1](specs/2026-12-03-belajar-yuk-android-tahap1-design.md). Tes terakhir pada 2026-12-05, dijalankan lokal, tanpa CI. Kode yang sama dengan `main` sesudah PR #5: 279 tes unit lulus, lint 0 error. Tes perangkat (4, di emulator Android 15 dan Android 8) terakhir lulus pada `bbc7e43` ([hasil uji bagian 5](notes/2026-12-uji-bagian5.md) baris 3 dan 4), sebelum perbaikan `05cb6d9`, dan tidak diulang sesudahnya. Pada 2026-12-06, sesudah cache ambience (`351ffaf`): 280 tes unit lulus, lint 0 error; tes perangkat tidak diulang.

Semua pemeriksaan yang butuh HP asli, dari semua bagian, ada di satu tempat: [daftar gabungan uji HP asli](uji-hp-asli.md).

## Foto ke catatan

Fitur baru: foto papan tulis jadi catatan. Desain: [spek](specs/2026-12-18-foto-ke-catatan-design.md). Bagian 1 (saklar fitur dan layar tangkap foto): [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md), dikerjakan di cabang `picture-to-note-bagian1` dan belum digabung ke `main`.

- Suara dan Latihan dimatikan lewat `FeatureFlags` (`FeatureFlags.CURRENT`: `sound = false`, `practiceQuestions = false`, `pictureNote = true`). Kodenya tetap ada, tidak dihapus.
- Versi pertama dibagikan sebagai APK dari GitHub Releases. Belum ada unggahan foto; bagian 1 hanya mengambil dan menyimpan foto di app.
- Terbuka: layar tangkap belum dicek di emulator. AVD `BelajarYuk_API_35` hilang saat akan dipakai, jadi pemeriksaan itu belum jalan.
- Terbuka: pemilik tidak memegang HP asli untuk sementara. Semua baris `F-` di [daftar uji HP asli](uji-hp-asli.md#foto-ke-catatan-bagian-1-cabang-picture-to-note-bagian1) tetap `belum`.

## Yang masih terbuka dari bagian 5

Diverifikasi di emulator saja pada `bbc7e43`, dengan uji ulang sebagian pada `05cb6d9`; pemilik memilih melewati uji HP asli untuk sekarang. Rincian ada di [hasil uji](notes/2026-12-uji-bagian5.md): 38 LULUS, 0 GAGAL, 9 TIDAK DIUJI (baris 39: file saja). Yang ditinggalkan, termasuk hasil dua syarat daftar ambience, ada di [catatan bawaan](notes/2026-12-bawaan-bagian-5.md).

- Volume penuh sesudah panggilan di Android 8 sudah diperbaiki dan diuji ulang di emulator untuk file; ambience dan HP asli belum.
- Tiga rekaman ambience ada di rilis `ambience-v1` dan terputar di emulator Android 15 dan 8. Pemilik menyetujui unggahnya; belum didengar di HP lewat app.
- Ambience sekarang diunduh sekali lalu diputar dari cache (pilihan pemilik, 2026-12-06), [diuji di emulator saja](notes/2026-12-uji-bagian5.md#uji-cache-ambience-6-desember-2026). Unduhan pertama 1,1 sampai 2,1 kali ukuran berkas; sebabnya belum diperiksa.

Pemeriksaan HP asli (bukan syarat merge): [daftar gabungan uji HP asli](uji-hp-asli.md), bagian 5 dan ambience.

## Yang masih terbuka dari bagian 4

Semua diuji di emulator saja. Rincian ada di [hasil uji](notes/2026-12-uji-bagian4.md) dan [catatan bawaan](notes/2026-12-bawaan-bagian-4-5.md).

- Isi kuis (pertanyaan, bobot, teks hasil) masih draf. Teksnya sudah ada di repo; pemilik harus membacanya sebelum rilis.
- Kuis yang diulang dan diselesaikan dengan 1-5 jawaban mengganti hasil lama.
- Label fase hanya ada di layar kunci utama, tidak di browser, pemutar, atau notifikasi.
- Bunyi pergantian fase bisa terlambat saat layar mati.
- Terlihat saat uji, kode dari bagian sebelumnya: sesudah restart menit belajar kurang hitung; jam "Sampai" sesi terjadwal sempat satu menit lebih awal.

Pemeriksaan HP asli: [daftar gabungan uji HP asli](uji-hp-asli.md), bagian 4.

## Yang masih terbuka dari bagian 3

Semua diuji di emulator saja. Rincian ada di [hasil uji](notes/2026-12-uji-bagian3.md); batas browser ada di spec §4.3.

- Browser: iframe yang dialihkan server dan POST yang dijawab 307/308 bisa mencapai host lain.
- Browser: sebagian alamat sah di situs yang diizinkan terblokir (`|`, `{`, `}`, `%` telanjang di query).
- Browser: bingkai di dalam sematan YouTube terdaftar mungkin ikut terblokir; halaman pencarian dan persetujuan Google tidak lagi dimuat sebagai bingkai, dampaknya di jaringan sungguhan belum diuji.
- Dari review, belum diuji: menu teks yang disorot di browser mungkin bisa membuka app lain.
- YouTube: WebView bukan buatan Google bisa menomori versinya lain, sehingga pemutar salah dimatikan.

Pemeriksaan HP asli: [daftar gabungan uji HP asli](uji-hp-asli.md), bagian 3.

## Yang masih terbuka dari bagian 2

Tidak ada temuan kritis menurut review akhir, tetapi hal berikut belum beres. Daftar lengkapnya ada di [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md).

- Alarm jadwal pernah terlambat di HP asli: mulai +17,3 detik (satu pengukuran, dengan charger). Belum diperbaiki.
- Dugaan, belum diuji: bila WhatsApp, telepon, atau SMS dikunci App Lock Xiaomi, membukanya saat sesi bisa dilempar ke layar kunci.

Pemeriksaan HP asli: [daftar gabungan uji HP asli](uji-hp-asli.md), bagian 1 dan 2.
