# Belajar Yuk! — Desain Tahap 1 (Android, tanpa akun)

Tanggal: 2026-12-03. Status: disetujui 2026-12-03. Sudah dibaca satu reviewer sebelum diserahkan.
Tanda **(usul)** berarti keputusan saya yang belum kamu setujui secara tersurat.

## 1. Maksud

Kamu sering sudah berniat belajar, tetapi terdistraksi device di sekitar. App ini mengunci HP pada jadwal dan durasi yang ditentukan pengguna, membantu memilih teknik belajar, dan menyediakan suara untuk konsentrasi. Penggunanya umum (global), bukan hanya santri di pondokmu, di tempat dan waktu mereka boleh memegang HP.

Berhasil bila sesi terjadwal benar-benar mulai, pengganggu tidak bisa dibuka dengan mudah, dan yang dibutuhkan untuk belajar serta keadaan darurat tetap bisa dipakai.

## 2. Cakupan

**Termasuk:** jadwal, kunci dengan daftar izin, browser belajar, berhenti lebih awal, kuis teknik belajar, musik dari file, ambience online, noise, bahasa ID dan EN.

**Tidak termasuk (tahap lain):** nilai dan target (tahap 2); server, akun, AI chat, evaluasi AI, dan penilaian AI apakah suatu video termasuk pelajaran (tahap 3); versi laptop (tahap 4); sinkron (tahap 5); iPhone.

**Anti-tujuan:**
- Kunci yang bisa dilewati dalam beberapa detik dengan cara biasa.
- Pengguna terputus dari telepon atau panggilan darurat.
- Gamifikasi, streak yang menekan, atau kalimat yang menyalahkan.
- Mengumpulkan data pengguna. Tahap 1 tidak punya akun, analitik, atau server.

## 3. Pendekatan

| | A. Flutter + pengunci Kotlin | B. Kotlin + Jetpack Compose |
|---|---|---|
| Kelebihan | Tampilan bisa dipakai lagi di laptop | Satu bahasa, paling pas dengan fitur Android |
| Kekurangan | Dua bahasa dan penghubung yang harus dijaga | Laptop kemungkinan perlu tampilan baru |

**Dipilih: B** (pilihanmu). Jeda istirahat dengan kunci tetap menyala, izin per channel YouTube, dan sasaran pengguna global juga pilihanmu. React Native dan web dicoret: web tidak bisa mengunci app lain, dan React Native lemah di laptop Linux.

**Cara mendeteksi app yang dibuka (usul):**

| | AccessibilityService | Akses penggunaan (UsageStats) + overlay |
|---|---|---|
| Kelebihan | Reaksi seketika | Tidak terkena aturan Play Store tentang aksesibilitas |
| Kekurangan | Aturan Play Store ketat untuk app yang bukan alat bantu disabilitas | Ada jeda sekitar 1 detik; sedikit lebih boros baterai |

Dipilih UsageStats + overlay karena app akan dirilis di Google Play. App tidak meminta izin SMS atau pembaca notifikasi.

## 4. Perilaku

### 4.1 Jadwal
- Isi: nama pelajaran, hari, jam mulai, durasi, niat belajar (satu kalimat), teknik belajar, daftar izin.
- Jadwal bisa diaktifkan atau dinonaktifkan. Jadwal yang waktunya bertumpuk ditolak saat disimpan **(usul)**.
- Peringatan muncul 5 menit sebelum mulai **(usul)**, lalu sesi mulai otomatis. Sejak peringatan muncul, jadwal itu tidak bisa diubah, dinonaktifkan, atau dihapus **(usul)**.
- Bila HP mati atau alarm terlewat saat jam mulai, sesi mulai terlambat untuk sisa waktunya **(usul)**.
- Daftar izin disimpan per jadwal. "Mulai sekarang" memakai daftar izin dari salah satu jadwal atau daftar baru **(usul)**.
- Riwayat sesi (selesai, dihentikan, terputus) disimpan di HP; belum ada layar riwayat di tahap 1 **(usul)**.
- Selama sesi: jadwal yang sedang berjalan, daftar izin, dan lama tunggu tidak bisa diubah **(usul)**.

### 4.2 Kunci
- Semua app diblokir kecuali daftar izin. Daftar kosong berarti kunci total.
- Selalu diizinkan: app telepon bawaan, app SMS bawaan, Kontak, WhatsApp (termasuk WhatsApp Business), dan panggilan darurat.
- Karena pengguna global, saat penyiapan (bukan saat sesi) WhatsApp boleh diganti satu app pesan lain **(usul)**.
- Layar panggilan bawaan pabrikan dan layar alarm jam yang sedang berbunyi tetap bisa dipakai **(usul)**.
- Membuka app terblokir langsung membawa pengguna kembali ke layar kunci, bukan hanya menutupinya, karena Android bisa menyembunyikan overlay di layar sistem. Layar kunci selalu mode gelap.
- Pengaturan HP dan pemasang/penghapus app diblokir selama sesi **(usul)**. Wi-Fi dan data tetap bisa diatur dari panel cepat.
- Notifikasi disenyapkan lewat Jangan Ganggu; panggilan, alarm, dan suara belajar tetap terdengar. Setelah sesi, keadaan notifikasi kembali seperti semula. Di Android 15 ke atas app memakai aturan Jangan Ganggu miliknya sendiri.
- Restart HP tidak mengakhiri sesi: sisa sesi dilanjutkan setelah menyala.
- Sisa waktu dihitung dengan jam internal yang tidak terpengaruh perubahan jam HP; setelah restart memakai jam biasa.

**Batas yang harus diketahui pengguna:** app biasa tidak bisa membuat kunci yang mustahil ditembus. Safe mode, mencabut izin lewat jalan yang tidak terduga, atau mematikan HP tetap bisa melewatinya. Di Android 13 ke atas, tombol "Stop" pada daftar app aktif di panel notifikasi bisa mematikan app dalam beberapa ketukan; app memasang alarm penjaga untuk menyalakan kunci kembali, tetapi ada jeda. Gambar-dalam-gambar, layar terbagi, jendela mengambang, ruang kedua, dan app kloning juga bisa lolos. Bila izin penting hilang saat sesi, app menampilkan peringatan dan mencatat sesi sebagai terputus **(usul)**.

### 4.3 Browser belajar
Karena izin per situs tidak bisa dipaksakan di browser lain, semua browser diblokir saat sesi, kecuali bila pengguna sengaja memasukkannya ke daftar izin (diberi peringatan) **(usul)**. Situs yang diizinkan dibuka di browser dalam app.

- **Situs:** domain yang didaftarkan beserta subdomainnya.
- **Google:** hanya tersedia bila dimasukkan ke daftar izin jadwal itu **(usul)**. Halaman hasil pencarian boleh; tautan hanya terbuka bila domainnya terdaftar.
- Unduhan dan tautan ke app lain dimatikan. PDF tidak tampil di browser ini: unduh sebelum sesi dan izinkan pembaca PDF **(usul)**.
- Login akun Google di browser dalam app tidak didukung Google; situs yang butuh login itu tidak didukung.

**YouTube**
- Yang bisa diizinkan: video, playlist, dan channel. Beranda, Shorts, dan rekomendasi tidak bisa dibuka.
- Mendaftarkan channel: tempel tautan channel dan tautan salah satu videonya. App menyimpan identitas pemilik yang dikembalikan layanan oEmbed publik YouTube (tanpa kunci API) untuk video itu, sehingga tidak bergantung pada bentuk tautan channel **(usul)**.
- Menjelajah: di browser dalam app hanya halaman daftar video dan playlist milik channel terdaftar yang bisa dibuka. Alamat `/shorts/` diblokir.
- Memutar: tautan video apa pun dipindahkan ke pemutar sematan. Video diputar bila video atau playlist-nya terdaftar, atau pemiliknya cocok dengan channel terdaftar. Bila pemilik tidak bisa dicek, video tidak diputar.
- Pergantian video di dalam pemutar (video terkait, layar akhir) diblokir lewat kendali pemutar, bukan hanya pemeriksaan alamat.
- Semua video channel terdaftar dianggap pelajaran. App tidak menilai isi video dan tidak menyadap lalu lintas jaringan.
- Short yang dibuka lewat tautan video biasa mungkin belum bisa dikenali. Cara mengenalinya diuji dulu; bila tidak terbukti, batas ini disampaikan kepada pengguna **(usul)**.
- Video yang pemiliknya melarang sematan tidak bisa diputar.
- Aplikasi YouTube diblokir selama sesi; bila pengguna sengaja mengizinkannya, penyaringan ini tidak berlaku.

### 4.4 Berhenti lebih awal
Tunggu 2 menit (bisa diatur di Pengaturan, di luar sesi), lalu ketik ulang niat belajar. Perbandingan mengabaikan huruf besar-kecil dan spasi berlebih **(usul)**. "Lanjut belajar" tetap tombol utama. Meninggalkan layar mengulang hitungan **(usul)**.

### 4.5 Kuis teknik belajar
12 pertanyaan pilihan ganda **(usul)**, bisa dilewati dan diulang. Yang ditanyakan: tujuan belajar, jenis materi, lama bisa fokus, cepat lupa atau tidak, jarak ke ujian, jumlah mata pelajaran, cara mengecek pemahaman, gangguan utama, waktu belajar yang tersedia, kebiasaan menunda, kemampuan menjelaskan ulang, dan jenis soal yang sulit.

Hasil: satu teknik utama dan satu pendukung dari active recall, spaced repetition, Pomodoro, teknik Feynman, latihan soal, dan selang-seling materi (interleaving). Tiap hasil berisi alasan, tiga langkah, dan durasi sesi yang disarankan. Pertanyaan, bobot nilai, dan teks hasil disimpan sebagai file data dua bahasa, bukan di dalam kode. Bila nilai seri, dipakai urutan prioritas yang ditulis di file data.

Kuis ini panduan, bukan alat ukur yang tervalidasi, dan app mengatakannya. Isi kuis (pertanyaan, bobot, teks hasil) saya tulis, lalu kamu periksa **(usul)**.

**Jeda istirahat:** bila teknik pada jadwal punya jeda (misalnya Pomodoro), sesi terbagi menjadi fase belajar dan fase istirahat. Kunci tetap menyala selama istirahat. Panjang fase ada di file data teknik dan bisa diubah per jadwal sebelum sesi **(usul)**. Istirahat terhitung di dalam durasi sesi **(usul)**. Bunyi singkat menandai pergantian fase **(usul)**.

### 4.6 Suara
Tiga sumber terpisah, masing-masing punya volume dan bisa digabung:
- **File sendiri:** pilih file atau folder audio di HP; putar, jeda, berikutnya, ulang.
- **Ambience online:** hujan, hutan, kafe. Alamat file ada di file konfigurasi; hanya rekaman berlisensi bebas (CC0), dicari oleh pembangun dan disimpan di hosting statis gratis seperti GitHub Releases **(usul)**. Saat offline, bagian ini dinonaktifkan dengan keterangan.
- **Noise:** brown, pink, white, dibuat langsung oleh app tanpa internet **(usul)**.

Suara tetap jalan saat layar mati.

### 4.7 Bahasa dan layar
- Indonesia dan Inggris, dipilih saat pertama buka dan bisa diganti. Bila bahasa HP bukan Indonesia, bawaannya Inggris **(usul)**.
- Layar: sambutan dan bahasa, penyiapan izin, kuis, hasil, beranda, edit jadwal, peringatan, sesi, browser belajar, berhenti lebih awal, sesi selesai, pengaturan.
- Palet dan aturan warna mengikuti `docs/figma-prompt.md`. Desain Figma yang ada berukuran laptop, jadi dipakai sebagai acuan gaya; tata letak HP dibuat mengikuti gaya itu **(usul)**.

## 5. Bagian teknis

- Kotlin, Jetpack Compose, Android 10 ke atas **(usul)**.
- **Mesin sesi:** satu foreground service dan alarm penjaga; satu sumber kebenaran status sesi yang disimpan di HP. Setelah restart, kunci dilanjutkan tetapi musik tidak diputar otomatis. Jenis service untuk Android 14 ke atas kemungkinan `specialUse`, yang perlu pernyataan di Play Console; harus diverifikasi.
- **Deteksi:** UsageStatsManager diperiksa berkala (interval ada di konfigurasi) dan overlay.
- **Daftar app terpasang:** memakai `<queries>` untuk intent peluncur, bukan izin `QUERY_ALL_PACKAGES`.
- **Jadwal:** AlarmManager dengan `SCHEDULE_EXACT_ALARM` yang diberikan pengguna, dijadwalkan ulang setelah restart, pembaruan app, atau perubahan jam.
- **Notifikasi:** NotificationManager (akses Jangan Ganggu).
- **Browser:** WebView dengan pemeriksaan alamat.
- **Suara:** Media3 untuk file dan ambience; AudioTrack untuk noise.
- **Data:** disimpan lokal.
- **Konfigurasi:** semua angka yang bisa disetel (lama tunggu, waktu peringatan, interval periksa, volume awal, alamat ambience) di satu tempat.

**Penyiapan izin** (layar pandu, tiap izin dijelaskan): akses penggunaan, tampil di atas app lain, Jangan Ganggu, alarm presisi, notifikasi, pengecualian penghemat baterai, dan petunjuk autostart sesuai merek HP. Jadwal tidak bisa diaktifkan sebelum izin wajib lengkap.

## 6. Pembagian app

Sasarannya publik global, jadi rilis lewat **Google Play** **(usul)**. Uji sendiri memakai pemasangan lewat kabel (ADB).

- Perlu akun developer Google Play (biaya sekali bayar, pemiliknya harus berusia 18 tahun ke atas).
- Akun pribadi baru perlu uji tertutup dengan sejumlah penguji selama 14 hari sebelum boleh rilis.
- Perlu kebijakan privasi dan formulir keamanan data, walau app tidak mengumpulkan data.
- Usia sasaran di Play ditetapkan 13 tahun ke atas **(usul)**; pilihan ini menentukan apakah kebijakan Keluarga berlaku.
- Izin akses penggunaan, overlay, alarm presisi, dan foreground service harus dijelaskan alasannya di Play Console dan di dalam app.
- Semua merek HP harus ditangani, tidak hanya merek yang kita punya.

Syarat Play di atas dari pengetahuan saya dan harus dicek ulang sebelum rilis.

## 7. Risiko yang harus diuji

1. Panggilan WhatsApp mungkin tetap senyap saat Jangan Ganggu, karena bukan panggilan telepon biasa. Bila terbukti, penyiapan meminta pengguna menambahkan WhatsApp sebagai pengecualian.
2. Penghemat baterai pabrikan bisa mematikan service sehingga jadwal tidak mulai.
3. Tombol "Stop" di daftar app aktif: seberapa cepat alarm penjaga menyalakan kunci kembali.
4. Jeda deteksi membuat app terblokir terlihat sekilas.
5. Pemutar sematan YouTube di WebView perlu alamat asal (referer) yang benar agar bisa memutar.
6. Layanan oEmbed bisa membatasi jumlah permintaan.
7. Menyaring dan menyembunyikan bagian youtube.com di dalam WebView bisa melanggar ketentuan YouTube dan membuat Play menolak app. Ketentuannya harus dibaca sebelum dibangun.
8. Mengenali Short yang dibuka lewat tautan video biasa.
9. Khusus pemasangan lewat ADB atau file APK (uji coba): Android bisa membatasi izin tertentu ("pengaturan terbatas") dan Play Protect bisa memperingatkan.

Rencana implementasi dimulai dengan uji coba kecil di HP asli untuk risiko 1, 2, 3, 5, 7, dan 8.

Mac dengan RAM 8 GB membuat emulator berat. JDK 17 (Homebrew) dan `adb` (di folder SDK) sudah ada tetapi tidak di PATH; Android Studio tidak diperlukan. Pengujian butuh HP Android asli.

## 8. Pengujian

- Tes otomatis untuk logika: jadwal berikutnya, tumpang tindih, sisa waktu (termasuk restart dan jam diubah), fase belajar dan istirahat, aturan izin app, alamat, dan channel, penilaian kuis, pencocokan niat.
- Daftar periksa manual di HP asli untuk kunci, izin, restart, Jangan Ganggu, panggilan, suara, dan dua bahasa.

## 9. Diserahkan ke pembangun

Struktur modul, pustaka penyimpanan, navigasi, susunan kalimat antarmuka, dan rincian tampilan HP.
