# Uji ujung ke ujung tahap 2 di emulator

Dijalankan 7 Desember 2026 di cabang `tahap2-bagian2` pada `b96038c` ("docs: real-phone checks for stage 2, round 3"). **Semua hasil berasal dari emulator** `BelajarYuk_API_35` (Android 15, layar 1080x2280, bahasa sistem Inggris), satu emulator, jendela terbuka, tanpa suara. **Tidak ada uji di HP asli.** Tujuan: memastikan fitur tahap 2 (nilai, target, perkiraan, latihan soal, past paper Pearson) bekerja bersama dari pemasangan sampai hasil, dan kunci tetap menahan.

## Kesimpulan

- Semua langkah perjalanan lulus. Tidak ditemukan bug produk, jadi **tidak ada commit perbaikan** dan kode produk tidak diubah.
- Dua catatan keputusan produk dan satu catatan kosmetik (di bawah). Satu keanehan yang awalnya tampak seperti bug (jawaban latihan tercatat di soal yang salah) ternyata berasal dari cara saya menggerakkan emulator, bukan dari app (bagian "Keanehan yang diselidiki").
- Hasil otomatis: semua hijau.

## Cara menjalankan

Emulator dijalankan dengan `-no-snapshot -no-audio`. Setiap perintah `adb` disematkan ke serial emulator (`-s emulator-...`); ada perangkat lain di `adb devices` dan tidak disentuh, dan Gradle dijalankan dengan `ANDROID_SERIAL` diisi serial emulator (Gradle melaporkan "Starting 4 tests on BelajarYuk_API_35"). Layar dibaca dengan `uiautomator dump`, ketukan dengan `input tap`, isi simpanan dengan `run-as`. Izin diberikan lewat `adb` (`appops`, `cmd notification allow_dnd`, `pm grant`), setelah satu kali membuka halaman Pengaturan "Akses penggunaan" lewat tombol Izinkan di app (halaman terbuka, daftar app tampil). Paket latihan diunduh app dari rilis publik; saya juga mengunduh kedelapan paket sendiri dengan `curl` dan mencocokkan SHA-256 dan ukurannya dengan indeks. Situs yang dibuka di peramban belajar hanya `wikipedia.org`. Tidak ada data pribadi yang dikirim.

## Hasil otomatis

| Perintah | Hasil |
| --- | --- |
| `:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` | LULUS. Tes unit: `core` 197, `app` 349, 0 gagal, 0 dilewati. Lint: 0 error, 33 peringatan. APK debug terbentuk |
| `:app:connectedDebugAndroidTest` di emulator | LULUS, 4 tes (`WebGateTest`) |

## Perjalanan (satu alur berkelanjutan)

| # | Langkah | Hasil | Bukti |
| --- | --- | --- | --- |
| 1 | Pasang baru, buka app | LULUS | Layar sambutan, pilihan bahasa (Bahasa Indonesia atau English), tombol Start |
| 2 | Izin | LULUS | Halaman izin menampilkan 4 izin wajib dan Notifikasi. Setelah diberikan lewat `adb`, daftar berubah jadi "Allowed" tanpa memuat ulang. Lanjut ke kuis teknik, "Skip the quiz" membuka Beranda |
| 3 | Tambah pelajaran Merdeka Matematika, kelas 10, periode lewat pemilih tanggal | LULUS | Pemilih tanggal berbahasa Inggris (bahasa app). Periode bawaan Jul 1 sampai Dec 31, 2026 (semester berjalan); mulai diubah ke Jul 6 lewat pemilih; target 85 |
| 4 | Tiga nilai SAS (70 pada 15 Sep, 76,5 pada 15 Okt, 82 pada 7 Des) | LULUS | Nilai "76,5" dengan koma diterima dan tampil "76.5" (bahasa Inggris). Detail: "Result: 82, target 85 · short by 3", grafik dengan garis target putus-putus, daftar "Scores so far" |
| 5 | Pelajaran kedua: Edexcel IGCSE Mathematics (target nilai 7), nilai 5, 6, 7 | LULUS | Detail dan Beranda: "Estimate: 8 (5–9), target 7 · may fall short", pita rentang di grafik. Beranda: "0 of 2 subjects expected to reach the target", rata-rata kenaikan +16.0 |
| 6 | Mulai sesi lewat "Start now" (20 menit, niat belajar, situs wikipedia.org) | LULUS | Layar kunci dengan sisa waktu, Phone/Messages/Contacts, "Study websites", Sound, Practice, Emergency call, Stop early. Jangan Ganggu menyala (ikon di bilah status) |
| 7 | Latihan: daftar bab Merdeka | LULUS | 4 bab baru: Exponents, Quadratic Functions and Equations, Statistics: Quartiles and Charts, Right-Triangle Trigonometry. Hanya `index.json` di `files/latihan` sampai satu bab diketuk |
| 8 | Latihan dengan NOL jawaban: buka Exponents, Next sampai soal 10, Finish | LULUS | Ringkasan "0% correct" dengan "Your answer: none" untuk semua soal, **tidak ada kunci `practice` di `shared_prefs`**; Kembali ke daftar bab dan ke kunci bekerja |
| 9 | Latihan dengan jawaban: Exponents (6 benar, 2 salah, 2 kosong) | LULUS | "60% correct"; `shared_prefs` memuat tepat satu entri `{chapter: merdeka-mathematics-10-eksponen, percent: 60, source: APP}` |
| 10 | Bab IGCSE (Numbers and the number system), lalu bab kedua (Equations, formulae and identities) | LULUS | Unduh sesuai ketukan (satu berkas per bab). Hasil 30% dan 10% tersimpan (juga satu hasil 10% dari percobaan pertama yang mis-ketuk, lihat keanehan) |
| 11 | Coba keluar dari kunci di layar latihan: ketuk lama teks soal, pilihan, ringkasan; Back; Home | LULUS | Tidak ada menu salin, tautan, atau app lain; `topResumedActivity` tetap `LockActivity`. Back dari ringkasan ke daftar bab, ke kunci, lalu Back lagi tetap di kunci |
| 12 | Peramban belajar (wikipedia.org), pilih teks | LULUS | Halaman Wikipedia tampil; ketuk lama pada teks dan pada tautan tidak memunculkan menu pilih/salin/bagikan/buka (dump UI dan tangkapan layar); Home, Back, App switch tetap kembali ke `LockActivity` |
| 13 | Past paper Pearson (IGCSE Mathematics): Paper 1H Juni 2024 soal | LULUS | "Page 1 of 28" sampai "Page 12 of 28" saat digulir, halaman bergambar tanpa tautan, tidak ada app lain terbuka, `cache/pearson-tmp` kosong sesudah ditutup |
| 14 | Akhiri sesi: "Stop early" | LULUS | Layar "Hold on" dengan hitung mundur tunggu 2:00, niat diketik ulang, tombol Stop aktif, sesi berakhir ke Beranda |
| 15 | Campuran SAS dan latihan di Beranda | LULUS | Merdeka: hasil SAS tetap "Result: 82" (SAS menang) dan detail menulis "Chapter mastery: 60% correct, from 1 chapter". IGCSE: dengan satu bab, perkiraan tetap "8 (5–9)" (latihan baru dihitung dari 2 bab, `PRACTICE_MIN_CHAPTERS` = 2); sesudah bab kedua, "20% correct, from 2 chapters" dan perkiraan jadi "7 (4–8)", sesuai bobot 15% |
| 16 | Sesi kedua (6 menit) berakhir sendiri | LULUS | Layar "Session finished, 6 minutes of study, Mathematics", Back to home |
| 17 | Ganti bahasa app Indonesia lalu English | LULUS | Beranda, detail, grafik ("Nilai dan perkiraan", "Perkiraan: 7 (4–8)", "target 7 · bisa kurang"), tombol, tanggal ("1 Jul 2026", "31 Des 2026"), angka ("+16,0"), pemilih tanggal ("BATAL", "OKE", "Sen, 7 Des") semua berbahasa Indonesia; kembali ke English utuh |

Paket yang diunduh dengan `curl` dari rilis publik: `merdeka-mathematics-10-eksponen`, `-fungsi-kuadrat`, `-statistika`, `-trigonometri`, `igcse-mathematics-number`, `-equations-formulae`, `-geometry-trigonometry`, `-statistics-probability`. Kedelapannya cocok dengan SHA-256 dan ukuran di indeks, masing-masing 10 soal. Yang dibuka lewat app: Exponents, Numbers and the number system, Equations, formulae and identities.

## Temuan

| # | Jenis | Catatan |
| --- | --- | --- |
| 1 | Keputusan produk (tidak diubah) | Satu pelajaran per nama (komentar `pickedCourses` di `CourseForm.kt`: riwayat jam dicocokkan lewat nama). Karena itu setelah menambah "Mathematics" Merdeka, "Mathematics" di daftar Edexcel IGCSE tampil "Mathematics (already added)" dan tidak bisa dipilih. Murid yang mengikuti dua kurikulum untuk mata pelajaran yang sama tidak bisa memilih keduanya; tulisan "already added" juga menyesatkan karena kurikulumnya berbeda. Untuk menguji Pearson, pelajaran Merdeka diganti namanya jadi "Mathematics Merdeka" lalu IGCSE ditambahkan. Pearson hanya ada untuk IGCSE Mathematics (4 tautan di `pearson.json`), jadi jalur ini perlu nama itu |
| 2 | Kosmetik (tidak diubah) | Pada grafik Merdeka label "76.5" (nilai tengah) berada tepat di garis target 85 yang putus-putus, sehingga garis memotong label. Masih terbaca. Pada grafik IGCSE label "target 7" menimpa tepi pita rentang. Terkait N-11 di daftar HP asli |
| 3 | Info | Ringkasan hasil nol jawaban hanya menulis "0% correct" dan tidak mengatakan bahwa hasil ini tidak disimpan. Sesuai desain (L-12), tapi murid tidak diberi tahu |
| 4 | Info | Soal berbahasa Indonesia (isi paket) muncul di app yang berbahasa Inggris untuk bab Merdeka; bab IGCSE berbahasa Inggris. Memang isi paket mengikuti kurikulumnya, bukan bahasa app |

## Keanehan yang diselidiki (bukan bug app)

Beberapa kali jawaban yang saya masukkan lewat skrip tercatat satu soal bergeser (misalnya hasil 10% dan 30%, bukan 90%). Saya selidiki karena ini bisa berarti jawaban tercatat di soal yang salah:

- Kode `Question` di `PracticeScreen.kt` menyimpan jawaban dengan kunci id soal (`onAnswer(q.id, i)`), jadi tidak bisa tercatat di soal lain.
- Dengan ketukan satu per satu yang diverifikasi tangkapan layar (soal 1, soal 2, Previous ke soal 1, soal 3), jawaban tercatat benar dan bertahan saat bolak-balik; ringkasan menghitung tiga benar sesuai.
- Penyebab yang masuk akal: skrip membaca `uiautomator dump` lalu mengetuk posisi dari dump itu. Tinggi soal berbeda-beda (satu sampai tiga baris), jadi posisi pilihan bergeser dan, bila dump diambil sebelum layar baru selesai digambar, ketukan mengenai baris yang salah. Selain itu pilihan yang sudah terpilih tidak lagi `clickable` di dump, sehingga indeks bergeser bila skrip dijalankan dua kali pada soal yang sama. Dua monitor dump yang berjalan bersamaan juga membuat `uiautomator` sendiri macet 15 kali di logcat ("UiAutomationService already registered"); semua 15 itu proses `uiautomator`, **tidak ada satu pun crash milik `app.belajaryuk.android`**.
- Kesimpulan: tidak dapat direproduksi dengan ketukan manual. Tidak ada perubahan kode. Bila di HP asli jawaban terasa tercatat di soal lain, itu temuan baru.

## Tidak bisa dijalankan di emulator

- Suara dan pemutar YouTube tidak dicoba (di luar cakupan perjalanan ini).
- Unduhan yang benar-benar macet di tengah sesi habis (L-03), data seluler dan Wi-Fi lambat (L-07), HyperOS (L-08), cahaya terang (L-09), TalkBack (N-03, L-06), ukuran huruf terbesar (N-01, L-06), memori PDF besar dan Android 8 (L-11): tetap di [daftar HP asli](../uji-hp-asli.md).
- Izin lewat halaman sistem hanya dibuka untuk "Akses penggunaan" dan tidak diberikan lewat ketukan di sana; yang lain diberikan lewat `adb`.
- Tidak ada baris di daftar HP asli yang diubah statusnya (tidak ada bukti dari HP asli).

## Keadaan emulator sesudah uji

App dicopot (`pm uninstall`), emulator dimatikan (`emu kill`). `Pixel_API_35` tidak dijalankan. HP asli tidak disentuh: setiap perintah `adb` memakai `-s` ke serial emulator, kecuali satu `adb devices` untuk membaca serial.

## Layar penuh pemutar (emulator)

Dicek 7 Desember 2026 di emulator `BelajarYuk_API_35` (Android 15, WebView 124) pada ujung cabang `tahap2-bagian2` (`0a6648d`), yang sudah memuat `LockWebView` (commit `1840760`). Satu video terdaftar (Big Buck Bunny, Blender Foundation) dibuka dari layar kunci lewat sesi "Mulai sekarang". Semua perintah `adb` disematkan ke serial emulator; HP asli tidak disentuh. Tidak ada data pribadi yang dikirim.

Hasil:

- Dengan `LockWebView`, tombol layar penuh **bekerja**: video masuk layar penuh, bilah sistem hilang, Back keluar dari layar penuh dan tetap di pemutar, tombol keluar milik pemutar juga bekerja. Tidak ada galat WebView atau view khusus di logcat.
- Awalnya tampak mati: tiga ketukan di tombol tidak berbuat apa-apa. Penyebabnya cara mengetuk saya, bukan app. Kontrol YouTube menghilang sendiri sekitar tiga detik sesudah ketukan, dan ketukan pada kontrol yang sedang tersembunyi hanya memunculkannya kembali (tangkapan layar sesudah ketukan memang menampilkan kontrol, jadi tampak seolah ketukan "sampai" tetapi tidak berbuat apa-apa). Ketukan kedua beberapa detik kemudian jatuh lagi sesudah kontrol hilang. Dengan urutan yang sama persis di build ujung cabang: ketuk video, ketuk tombol di dalam dua detik, layar penuh masuk. Sekali lagi: ketuk (kontrol muncul), ketuk lagi (layar penuh masuk).
- Pembanding: build sementara dengan `WebView` biasa di pemutar, build dengan subkelas kosong, dan build yang hanya menimpa `startActionMode(callback, type)` semuanya juga bisa masuk layar penuh. Build ujung cabang dengan `LockWebView` utuh sama baiknya. Jadi `LockWebView` tidak merusak layar penuh. Varian sementara itu tidak di-commit.

Kesimpulan: **bukan regresi dari commit `1840760`**; di emulator layar penuh bekerja sebelum dan sesudahnya. Tidak ada perubahan kode. Mengapa tombol tidak berbuat apa-apa di HP asli (empat ketukan, B3-05) belum diketahui dan **tidak dapat direproduksi di sini**. Kemungkinan: WebView atau ROM HP itu, atau ketukan yang jatuh sesudah kontrol hilang. Yang berguna bila diulang di HP asli: ketuk video sekali sampai kontrol muncul, lalu langsung ketuk tombol; dan lihat `adb logcat` bila bisa untuk "chromium" dan panggilan `onShowCustomView`.
