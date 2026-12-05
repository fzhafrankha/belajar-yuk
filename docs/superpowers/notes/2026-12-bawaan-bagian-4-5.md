# Bawaan dari bagian 4

Yang ditinggalkan bagian 4 (kuis dan jeda istirahat), per 2026-12-05. Butir bertanda "(kode)" hanya dibaca dari kode dan belum diuji. Hasil uji emulator dan daftar uji HP asli ada di [hasil uji bagian 4](2026-12-uji-bagian4.md).

## Perlu diketahui pemilik

- Rencana jeda tersimpan yang rusak pada teknik Pomodoro tampil 25/5 di editor, padahal sesinya tanpa fase sampai jadwal disimpan ulang. (kode)
- Kuis yang diulang dan diselesaikan dengan 0 jawaban membiarkan hasil lama (kode). Dengan 1-5 jawaban hasil lama terganti dan sarannya hilang (baris 9 hasil uji). Yang kedua sesuai keputusan 12.
- Sesi yang tidak lebih panjang dari satu blok belajar tidak punya istirahat, dan tidak ada teks yang memberi tahu. (kode)
- Pengguna yang memperbarui app tidak otomatis ditawari kuis; kuisnya hanya lewat tombol di Beranda. (kode)
- Bunyi pergantian fase bisa terlambat saat layar mati atau Doze (kode; tidak bisa diamati di emulator). Agar tepat waktu perlu izin `WAKE_LOCK`; itu keputusan pemilik (keputusan 21).
- Menit istirahat ikut dihitung sebagai menit belajar di layar selesai (keputusan 23; baris 23 hasil uji).
- Teks kuis masih draf yang belum dibaca pemilik. Dua teks Inggris, `quiz_privacy` dan `quiz_choose_later`, ditulis saat pengerjaan dan perlu persetujuan pemilik.

## Data dan layar kuis

- `quizProblems` menerima data dengan kurang dari dua teknik, padahal dari data itu tidak ada saran. (kode)
- Pesan masalah untuk teknik tidak menyebut kolom yang salah. (kode)
- Pesan parser tidak lengkap: hanya kesalahan pertama tiap pertanyaan atau teknik yang dilaporkan, dan isi baru diperiksa sesudah semua nilai terbaca. (kode)
- Celah tes: di `:core` belum ada tes skor yang dijumlahkan dari beberapa pertanyaan; hanya contoh draf di `QuizDataTest` yang melewatinya, secara tidak langsung.
- Celah tes: `assertBroken` tidak memeriksa pesan, dan belum ada tes angka di tempat teks.
- `decodeQuizAnswers` tanpa `answers`, atau dengan `answers` yang bukan objek, menghasilkan jawaban kosong, bukan `null`. (kode)
- Penguraian "pertanyaan=pilihan" di `QuizScreen` ditulis dua kali. (kode)
- Peringatan lint: `MutableCollectionMutableState` di layar kuis dan `PluralsCandidate` pada `quiz_break_plan`.
- Label "Teknik utama" dan "Teknik pendukung" bukan bagian dari judul untuk pembaca layar. (kode)
- Ketuk ganda yang lambat, dilepas sesudah jendela ketuk ganda sistem, masih bisa menjawab atau melompati pertanyaan berikutnya. (kode)
- Fokus TalkBack saat halaman kuis berganti belum diuji.

## Pilihan teknik di jadwal dan "Mulai sekarang"

- Id teknik yang tidak dikenal tetap disimpan, tetapi rencana jedanya dibuang saat jadwal disimpan. (kode)
- Dengan data rusak, chip "salin dari jadwal" bisa tidak tampil terpilih sesudah diketuk. (kode)
- Jadwal yang hanya punya teknik, tanpa app dan situs, tidak punya chip salin.
- Pemeriksaan `planOk` dan pengubahan rencana jeda ke teks ditulis dua kali, di `ScheduleScreen` dan `StartNowScreen`. (kode)
- Celah tes `breakPlanFrom`: kolom istirahat "0" atau kosong, dan batas 1 dan 120.
- Tombol Next di papan ketik pada layar jadwal baru diperiksa di emulator (baris 16 hasil uji), belum di HP asli.

## Fase dan bunyi

- Bunyi benar-benar terdengar, dan ujungnya tidak terpotong, belum diuji di HP asli. Dengan cadangan 200 ms (`3e204e6`), di emulator trek dilepas pada 600 ms; terpotong atau tidaknya tetap perlu HP asli. Bila tidak terdengar, putuskan apakah pindah ke `STREAM_ALARM`.
- Label fase hanya ada di layar kunci utama, tidak di browser, pemutar, atau notifikasi. (kode)
- Belum ada tes pergantian fase sesudah sesi (window) berganti; yang diuji hanya bahwa pembacaan pertama sesi baru diam.
- KDoc `checkPhase` agak longgar.
- `PHASE_TONE_MS` berada di kelompok "usul" di `CoreConfig` tanpa penanda sendiri.

## Terlihat saat uji emulator

- Layar kunci sesi terjadwal sempat menulis jam selesai satu menit lebih awal, diamati satu kali (baris 30 hasil uji). Penyebab belum dibuktikan; kodenya lebih tua dari bagian 4.
- Menit belajar kurang hitung sesudah restart (baris 29) sudah tercatat di [catatan bawaan bagian 2](2026-12-bawaan-bagian-2-3.md).
- Yang tidak diuji ada di baris bertanda TIDAK DIUJI di [hasil uji](2026-12-uji-bagian4.md).
