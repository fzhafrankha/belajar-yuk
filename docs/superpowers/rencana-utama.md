# Belajar Yuk! — Rencana Utama

Per 2026-12-04. Status bagian di berkas ini diperbarui manual.

## Posisi sekarang

Tahap 1 bagian 1 dan 2 sudah selesai dan digabung ke `main`; bagian 3 (browser belajar dan YouTube) berikutnya.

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

Android dikerjakan lebih dulu; tahap 2 sampai 5 belum didesain dan belum dibagi menjadi bagian.

1. **Android tanpa akun.** Jadwal, kunci dengan daftar izin, browser belajar, berhenti lebih awal, kuis teknik belajar, dan suara. Sedang berjalan.
2. **Nilai dan target.** Pengguna memasukkan nilai tiap selesai ujian, dengan target per ujian, per semester, dan per kelas.
3. **Server, akun, dan AI.** Chat AI di layar kunci; evaluasi AI atas nilai, kerajinan, dan teknik belajar; penilaian AI apakah suatu video termasuk pelajaran. Penggunanya bisa termasuk anak di bawah umur.
4. **Desktop.** macOS, Windows, dan Linux.
5. **Sinkron** antar perangkat.

iPhone tidak termasuk rencana.

## Enam bagian tahap 1

Dua dari enam bagian selesai; rencana rinci ditulis per bagian, sebelum bagian itu dikerjakan.

| Bagian | Isi | Status | Catatan |
| --- | --- | --- | --- |
| 1. Fondasi | Kerangka proyek, uji coba kecil, logika inti beserta tesnya | Selesai | [Rencana](plans/2026-12-03-belajar-yuk-tahap1-bagian1-fondasi.md), PR #1 |
| 2. Mesin sesi dan kunci | Jadwal, izin, Jangan Ganggu, restart, berhenti lebih awal, layar, dua bahasa | Selesai | [Rencana](plans/2026-12-04-belajar-yuk-tahap1-bagian2-kunci.md), [PR #2](https://github.com/fzhafrankha/belajar-yuk/pull/2) |
| 3. Browser belajar dan YouTube | Situs yang diizinkan, Google bila dipilih, video dan playlist di pemutar resmi, versi WebView minimum | Berikutnya | [Rencana](plans/2026-12-04-belajar-yuk-tahap1-bagian3-browser.md), [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md) |
| 4. Kuis dan jeda istirahat | 12 pertanyaan, rekomendasi teknik, fase belajar dan istirahat di layar | Belum mulai | Isi kuis diperiksa pemilik proyek dulu (masih usul) |
| 5. Suara | File sendiri, ambience online, noise; tetap jalan saat layar mati | Belum mulai | |
| 6. Rilis Google Play | Akun developer, uji tertutup, kebijakan privasi, formulir keamanan data | Ditunda | Diputuskan 2026-12-04: belum diunggah ke Google Play. Syaratnya dicek ulang sebelum rilis |

Rincian perilaku tiap fitur ada di [spec tahap 1](specs/2026-12-03-belajar-yuk-android-tahap1-design.md). Tes terakhir di `main` pada 2026-12-04: 168 tes lulus, dijalankan lokal, tanpa CI.

## Yang masih terbuka dari bagian 2

Tidak ada temuan kritis menurut review akhir, tetapi hal berikut belum beres. Daftar lengkapnya ada di [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md).

- Alarm jadwal pernah terlambat di HP asli: mulai +17,3 detik (satu pengukuran, dengan charger). Belum diperbaiki.
- Dugaan, belum diuji: bila WhatsApp, telepon, atau SMS dikunci App Lock Xiaomi, membukanya saat sesi bisa dilempar ke layar kunci.
- Beberapa kode keputusan (R31, R34, R40, R43, R44) di dokumen tidak punya penjelasan lagi; dirapikan di awal bagian 3.
- [ ] Coba telepon biasa dan WhatsApp masuk saat sesi (perlu HP kedua).
- [ ] Restart HP di tengah sesi.
- [ ] Jadwal mulai saat layar mati, dan sesi panjang tanpa charger.
- [ ] Tombol Stop di panel app aktif.
