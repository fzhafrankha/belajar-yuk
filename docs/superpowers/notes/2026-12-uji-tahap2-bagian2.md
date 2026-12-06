# Hasil uji Tahap 2 bagian 2 (latihan soal) di emulator

Dijalankan 6 Desember 2026 di cabang `tahap2-bagian2` pada `7897c2e`. **Semua hasil berasal dari emulator tanpa layar** (`BelajarYuk_API_35` Android 15 dan `BelajarYuk_API_26` Android 8.0, satu per satu). **Tidak ada uji di HP asli.** Kode produk dan tes tidak diubah. WebView tidak dipakai (layar latihan hanya teks). Paket dan indeks diunduh dari rilis publik yang sudah terbit (`latihan-index`, `latihan-v1`; 8 bab: 4 Kurikulum Merdeka Matematika kelas 10 dan 4 IGCSE Mathematics). Tes unit dan lint tidak dijalankan ulang di sini (hanya `assembleDebug`).

## Kesimpulan

- Alur latihan berjalan di kedua emulator: pesan offline, daftar bab, unduh satu bab saja, bab tersimpan dibuka tanpa internet, bab lain yang belum diunduh memberi pesan offline, ringkasan dengan persen, hasil masuk ke detail pelajaran, jawaban selamat dari rotasi, Back, Home, dan Recents tidak keluar dari kunci.
- Tidak ada bug produk yang ditemukan. Ada tiga catatan perilaku (di bawah).
- **Satu hal tidak berhasil dipaksakan: sesi habis tepat di tengah unduhan yang macet** (baris g). Yang diuji: sesi habis saat bab terbuka dengan jawaban separuh, dan sesi habis tepat saat bab diketuk. Unduhan yang benar-benar tergantung tidak bisa dibuat di emulator ini (lihat baris g).
- Hitungan baris utama: Android 15 6 LULUS, 1 SEBAGIAN (g), 0 GAGAL. Android 8 6 LULUS, 1 TIDAK DIUJI (g), 0 GAGAL.

## Cara menjalankan

Emulator tanpa jendela dan tanpa suara (`-no-window -no-audio -no-snapshot`), satu per satu, semua perintah `adb` disematkan ke serial emulator (ada perangkat lain di `adb devices`, tidak disentuh). APK debug dipasang, izin diberikan lewat `adb` (`appops`, `cmd notification allow_dnd` di Android 15; `GET_USAGE_STATS` dan `enabled_notification_policy_access_packages` di Android 8). Pelajaran ditambah dari katalog: Kurikulum Merdeka, Matematika, kelas 10 (menyimpan `catalog` = `mathematics`, itu yang menaut pelajaran ke bab). Sesi dimulai lewat "Mulai sekarang" (45 menit; 1 menit untuk uji sesi habis). Teks layar dibaca dengan `uiautomator dump`, isi simpanan dengan `run-as` (`files/latihan`, `shared_prefs`). Tangkapan layar hanya untuk dilihat, tidak di-commit.

Mode pesawat: Android 15 lewat `cmd connectivity airplane-mode enable/disable`. Android 8 tidak punya perintah itu (`svc wifi disable` dan siaran `AIRPLANE_MODE` tidak berefek atau ditolak), jadi dipakai ubin "Airplane mode" di panel pengaturan cepat (bisa dibuka saat kunci aktif). Jawaban dipilih dengan ketukan pada baris pilihan. Kunci jawaban dibaca dari berkas paket di `run-as` untuk uji "persen sesuai harapan".

Tidak ada akun, lisensi, atau unduhan selain paket latihan dari rilis publik. Tidak ada data pribadi yang dikirim.

## Hasil uji, Android 15 (`BelajarYuk_API_35`)

| Baris | Uji | Hasil | Bukti |
| --- | --- | --- | --- |
| a | Latihan dibuka dengan mode pesawat menyala sebelum pembukaan pertama | **LULUS** | Teks "Connect to the internet once to load the chapter list."; tidak ada crash (`FATAL EXCEPTION` 0 di logcat); `files/latihan` belum ada |
| b | Mode pesawat mati: daftar bab muncul; satu bab diketuk | **LULUS** | 4 bab Merdeka, tidak ada bab IGCSE; sesudah daftar `files/latihan` hanya `index.json`; sesudah mengetuk satu bab hanya `index.json` dan berkas bab itu (3334 byte) |
| c | Mode pesawat menyala lagi: bab yang sudah dibuka, bab yang belum | **LULUS** | Bab tersimpan terbuka ke soal 1; bab lain: "This chapter is not downloaded yet. Connect to the internet, then tap the chapter again." dan tombol kembali; membuka Latihan lagi saat offline menampilkan daftar dari simpanan dengan catatan "showing the saved one"; bab kedua diunduh normal sesudah internet kembali, dan daftar tersimpan dipakai |
| d | Kerjakan sampai Selesai; hasil di detail pelajaran; bab kedua | **LULUS** | Bab 1: 3 benar dari 10 (satu tanpa jawaban) tampil "30% correct" dan "Your answer: none" untuk yang kosong. Bab 2: 8 benar tampil "80% correct". `shared_prefs` memuat dua entri latihan (`APP`, persen 30 dan 80, id bab dari indeks). Setelah sesi dihentikan lewat "Stop early" (tunggu 2 menit, ketik niat), detail pelajaran di Beranda menulis "Chapter mastery: 55% correct, from 2 chapters" (rata-rata 30 dan 80). Sebelum ada hasil: "No practice results yet." Pengaruh pada perkiraan nilai (perlu minimal 3 nilai) tidak diuji |
| e | Putar layar di tengah soal | **LULUS** | Jawaban soal 1 tetap tercentang di landscape dan sesudah kembali ke potret; nomor soal tidak berubah |
| f | Back, Home, Recents dari layar latihan | **LULUS** | Home: peluncur sempat tampil sekitar 0,4 dtk, lalu `LockActivity` kembali; Recents: sama; jawaban tetap tercentang. Back dari soal ke daftar bab, ke layar kunci, lalu Back lagi: tetap `LockActivity` |
| g | Sesi habis di tengah unduhan | **SEBAGIAN** | (1) Sesi 1 menit habis saat bab terbuka dengan satu jawaban: layar "Session finished", tidak ada hasil baru di `shared_prefs`, `files/latihan` hanya berkas sah, tidak ada `pack*.tmp`. (2) Bab diketuk saat sisa waktu sekitar 1 dtk: sesi selesai; berkas bab terverifikasi sempat tersimpan beberapa detik sesudahnya, tidak ada hasil, tidak ada berkas sementara. **Unduhan yang tergantung tidak berhasil dibuat**: `emu network speed`/`delay` tidak melambatkan unduhan, dan proksi global (`http_proxy`, `global_http_proxy_*`) ke server yang tidak pernah menjawab tidak dipakai app (tidak ada sambungan masuk). Jadi pembatalan unduhan yang sedang berjalan karena sesi habis belum dibuktikan |
| + | Ketuk Latihan lalu langsung Back; ketuk bab lalu langsung Back | **LULUS** | Tidak ada crash, tidak ada berkas baru. Catatan: unduhan bab sangat cepat (4 KB), jadi apakah unduhan dibatalkan atau tidak sempat mulai belum bisa dibedakan |
| + | Kunci jawaban: pilih benar untuk 3 soal, sisanya salah atau kosong | **LULUS** | Persen 30 sesuai harapan (kunci dibaca dari berkas paket, 3 dari 10 benar) |

## Hasil uji, Android 8.0 (`BelajarYuk_API_26`)

Jalur dipersingkat; baris a, b, d tetap dijalankan, c, e, f ikut.

| Baris | Uji | Hasil | Bukti |
| --- | --- | --- | --- |
| a | Mode pesawat sebelum Latihan pertama dibuka | **LULUS** | Pesan "Connect to the internet once to load the chapter list."; `files/latihan` dihapus dulu supaya benar-benar pembukaan pertama |
| b | Internet hidup: daftar bab; satu bab | **LULUS** | 4 bab Merdeka; sesudah daftar hanya `index.json`; sesudah satu bab diketuk `index.json` dan berkas bab itu saja |
| c | Offline: bab tersimpan dan bab belum diunduh | **LULUS** | Bab tersimpan terbuka; bab lain pesan "not downloaded yet"; daftar dari simpanan dengan catatan |
| d | Kerjakan sampai Selesai; hasil di detail pelajaran | **LULUS** | 30% dan 80% (kunci yang sama seperti di Android 15), dua entri `APP` di `shared_prefs`; detail pelajaran sesudah "Stop early": "Chapter mastery: 55% correct, from 2 chapters" |
| e | Putar layar | **LULUS** | Jawaban tetap di landscape dan kembali ke potret |
| f | Back, Home, Recents | **LULUS** | Back sama seperti Android 15. Home: peluncur tampil sekitar 4 sampai 5 dtk sebelum kunci kembali (di Android 15 sekitar 0,4 dtk); Recents: layar Recents sempat tampil sekitar satu detik lalu kunci kembali; jawaban tetap |
| g | Sesi habis di tengah unduhan | **TIDAK DIUJI** | Tidak dijalankan di Android 8 (jalur dipersingkat) |

## Temuan dan catatan

Tidak ada bug produk. Urut dari yang paling perlu dilihat.

| # | Tingkat | Catatan |
| --- | --- | --- |
| 1 | Info | **Setelah mode pesawat mati di Android 8, ketukan bab pertama menunggu sekitar 30 detik ("Loading…") lalu menampilkan "not downloaded yet. Connect to the internet..."**, padahal jaringan emulator sudah tersambung. Penyebab di emulator: DNS (10.0.2.3) tidak menjawab sesudah pergantian mode pesawat (ping ke IP jalan, ke nama gagal); sesudah emulator dijalankan ulang DNS pulih dan unduhan berhasil. Perilaku app (nama tidak ditemukan dibaca sebagai offline) masuk akal. Belum diuji apakah Back saat "Loading…" langsung membatalkan |
| 2 | Info | Home di Android 8 butuh 4 sampai 5 detik sampai kunci kembali (di Android 15 di bawah satu detik). Sama dengan catatan lama bagian 4. Selama itu layar peluncur terlihat |
| 3 | Info | Daftar bab ditampilkan dari simpanan bila unduhan daftar gagal; catatan "showing the saved one" muncul baik karena offline maupun karena gagal. Wajar |

## Belum bisa ditunjukkan emulator (hanya HP asli)

Keterkaitan dengan baris di [daftar gabungan uji HP asli](../uji-hp-asli.md), bagian "Tahap 2: latihan soal" (semua `belum`):

- L-01 Latihan bukan jalan keluar kunci: ketuk lama dan menu salin-buka tidak dicoba di emulator.
- L-02 Pesan offline: dijalankan di emulator (baris a dan c), tetap perlu di HP asli dengan jaringan seluler nyata.
- L-03 Sesi habis di tengah unduhan lambat atau tengah soal: bagian "tengah soal" diuji di emulator; unduhan lambat sungguhan hanya HP asli.
- L-04 Rotasi dan proses dimatikan: rotasi lulus di emulator; proses dimatikan (`am kill`, "Jangan simpan aktivitas") tidak dicoba.
- L-05 Hasil tepat sekali: ketuk Selesai dua kali cepat tidak dicoba; yang terlihat: satu hasil per bab yang diselesaikan, bab yang ditinggalkan tidak menambah hasil.
- L-06 Teks panjang dan ukuran huruf terbesar: tidak dicoba.
- L-07 Unduh di data seluler dan Wi-Fi lambat: hanya HP asli.
- L-08 Home dan Recents di HyperOS: emulator hanya menunjukkan perilaku AOSP.
- L-09 Keterbacaan di cahaya terang: hanya HP asli.
- L-10 PDF past paper di WebView: ditunda sesuai daftar.
- Tidak ada baris untuk TalkBack pada layar latihan; hanya teks layar yang terbaca lewat dump.

## Keadaan emulator sesudah uji

App dicopot di kedua AVD, rotasi otomatis dinyalakan lagi, mode pesawat mati, pengaturan proksi dan kecepatan jaringan dikembalikan, dan emulator dimatikan. `Pixel_API_35` tidak dijalankan. HP asli tidak disentuh.
