# Foto ke catatan (picture to note): desain

Tanggal: 2026-12-18. Status: disetujui pemilik 2026-12-18. Bagian 1 diimplementasi di cabang `picture-to-note-bagian1` (belum digabung); bagian 2 sampai 4 belum dikerjakan.

## Maksud dan alasan

Mahasiswa memfoto papan tulis di kelas atau di tempat belajar. Server menganalisis foto itu dan mengubahnya menjadi catatan interaktif yang tertata menurut isi materi. Catatan bisa dibuka dan diedit di dalam sesi belajar terkunci maupun di luarnya.

Alasannya: sesi terkunci sekarang tidak punya bahan belajar milik murid sendiri. Fitur Suara dan Latihan soal dimatikan; catatan dari papan tulis mereka sendiri menggantikannya sebagai isi sesi.

## Yang diputuskan pemilik (2026-12-18)

- Musik (panel Suara) dan Latihan soal dinonaktifkan.
- Pemanggilan API analisis terjadi di server, bukan di perangkat.
- Foto papan menjadi catatan interaktif yang tertata menurut analisis isi materi.
- Dipakai di dalam sesi belajar dan di luarnya. Catatan bisa dibuka di sesi terkunci maupun tidak.
- Interaktif berarti murid ikut mengedit, dengan cara seperti Freeform milik Apple: kanvas tak terbatas dengan blok yang bebas diletakkan.
- Kamera ada di dalam app (CameraX), bukan app kamera bawaan.
- Di sesi terkunci murid boleh mengedit penuh (mengetik, menggeser, mencoret). Menu pilih-teks dimatikan, tautan tidak bisa dibuka, tidak ada tombol bagikan atau ekspor.
- Pendekatan B: server dengan akun dan penyimpanan awan.
- Pengguna sasaran sekarang adalah mahasiswa.
- Masuk dengan email dan kata sandi (manual) wajib ada. Masuk dengan Google ditambahkan di sampingnya.
- Usulan yang diterima apa adanya: catatan tetap tersimpan di perangkat dan jalan offline, sinkron sesudahnya, yang terakhir menang per blok; foto asli dibuang dari server setelah dianalisis; kuota harian per akun; layar masuk hanya di luar sesi.

- Distribusi: APK dari GitHub Releases. Perlu keystore rilis yang dibuat dan disimpan pemilik di luar repo; kunci itu didaftarkan di Google Cloud untuk masuk dengan Google. Kewajiban Play Store tidak berlaku sekarang.
- Layar baru (kanvas, kamera, daftar dan masuk, persetujuan, kuota habis) dirancang langsung di gaya soft yang ada, tanpa Figma baru.

## Tujuan

- Dari foto papan ke catatan tertata dalam satu langkah, dalam hitungan detik sampai puluhan detik.
- Kanvas yang terasa seperti Freeform: geser dan zoom, blok teks dan sticky note, gambar potongan foto, coretan tangan, kelompok per topik.
- Bisa dipakai penuh di sesi terkunci tanpa menjadi jalan keluar dari kunci.
- Bisa dipakai offline di sesi terkunci.
- Data murid dilindungi: persetujuan jelas, hapus akun menghapus semua data, tanpa menyimpan foto asli.

## Bukan tujuan (versi pertama)

- Berbagi catatan antarmurid atau mengedit bersama. Pemilik belum memutuskan; usul saya: tidak di versi pertama. Model data dibuat per pemilik akun dan tidak menutup pintu ke berbagi.
- Bentuk bebas dan garis penghubung ala Freeform.
- Mengubah catatan jadi kartu hafalan, bertanya ke catatan, atau pencarian lintas catatan.
- Mengubah dasbor nilai, target, kuis, dan isi pelajaran yang sekarang berorientasi SMA dan IGCSE. Itu proyek terpisah (lihat catatan di bawah).

## Anti-tujuan (gagal walau secara teknis jalan)

- Catatan atau kamera menjadi cara membuka app lain, web, atau tautan dari sesi terkunci.
- Layar masuk, unggah, atau tindakan fitur ini muncul di tengah sesi dan memecah fokus.
- Foto papan orang lain (wajah, nama) tersimpan di server lebih lama dari yang perlu.
- Biaya model tak terkendali karena satu akun mengunggah tanpa batas.

## Kendala

- Android 8.0 (API 26) ke atas, Kotlin, Jetpack Compose. Kode app bergaris GPL-3.0-only dan publik; tidak ada rahasia di repo.
- Kunci API model hanya ada di server, tidak pernah di app.
- Kunci sesi sekarang mengembalikan murid ke layar kunci begitu app lain terbuka. Kamera karena itu dibangun di dalam app.
- Pembatasan layar kunci tetap berlaku: tidak ada nilai, target, atau ramalan di layar kunci; `LockIsolationTest` harus diperluas ke layar catatan.
- Data pribadi mahasiswa: kebijakan privasi dan persetujuan sebelum rilis, hak hapus akun, retensi minimal (UU PDP).
- Aturan config proyek: nilai yang bisa diubah (batas kuota, ukuran foto maksimum, waktu habis, saklar fitur) tinggal di satu tempat, bukan angka di dalam logika.

## Pendekatan yang dipertimbangkan

**A. Server tanpa simpanan.** App mengunggah foto, server memanggil model visi dan langsung membuang foto, catatan hanya di perangkat. Sederhana, tanpa akun, tanpa data murid di server. Tidak ikut ke perangkat lain. Ditolak pemilik demi B.

**B. Server dengan akun dan simpanan awan (dipilih).** Catatan ikut ke semua perangkat. Harga yang dibayar: login, penyimpanan data murid, kebijakan privasi, pemulihan akun, sinkronisasi.

**C. Antrean pekerjaan di server.** App mengunggah, mendapat nomor pekerjaan, dan menunggu hasil sambil boleh menutup layar. Tahan terhadap sesi yang berakhir atau app yang mati di tengah analisis. Dipakai di atas B: analisis papan penuh bisa belasan detik dan tidak boleh hilang karena sesi selesai.

Analisis: satu panggilan model visi yang mengembalikan JSON terstruktur (transkrip, pengelompokan topik, kotak posisi tiap potongan), dipilih dibanding OCR lalu model teks karena tulisan tangan dan diagram ikut terbaca. Pemotongan gambar per blok dilakukan di perangkat dari kotak posisi itu.

Kanvas: Compose asli, bukan WebView, supaya tidak ada pintu keluar ke web di sesi terkunci.

## Desain

### Alur

```
Kamera di app -> foto dikecilkan di HP -> antre unggah (butuh login dan internet)
   -> server: validasi, kuota, pekerjaan analisis (model visi, JSON terstruktur)
   -> foto asli dibuang
   -> HP menerima JSON, memotong gambar, menyusun blok di kanvas, menyimpan lokal
   -> sinkron ke server (blok teks dan gambar potongan)
```

Jika sesi habis atau app mati saat menunggu, pekerjaan tetap jadi di server dan catatan muncul saat app dibuka lagi.

### Akun

- Email dan kata sandi manual, plus Google. Server menyimpan kata sandi dengan algoritma yang dirancang untuk itu (argon2id), tidak pernah menulisnya ke log.
- Verifikasi email, pemulihan kata sandi lewat tautan sekali pakai berumur pendek, batas percobaan masuk dan penguncian sementara.
- Token akses berumur pendek dan token penyegar yang diganti tiap pakai; semua lalu lintas lewat TLS.
- Hapus akun menghapus catatan, potongan gambar, dan semua data akun di server.
- Layar masuk dan daftar hanya muncul di luar sesi. Di sesi terkunci, murid yang belum masuk tidak melihat fitur foto ke catatan; yang sudah masuk memakainya dengan token yang tersimpan.

### Kanvas

- Kanvas tak terbatas: geser, zoom dua jari, objek bebas diletakkan.
- Objek: blok teks, sticky note, gambar potongan foto, coretan tangan, kelompok topik (bingkai berlabel).
- Hasil analisis otomatis disusun per topik; murid bebas memindah, mengubah ukuran, mengedit teks, menambah dan menghapus.
- Undo dan redo.
- Dibuat dengan `Canvas` dan gestur Compose, dengan model objek sendiri yang bisa diserialisasi.

### Di sesi terkunci

- Kamera dan kanvas dibuka dari layar kunci, di dalam `LockActivity` yang sama.
- Boleh: mengetik, menggeser, mencoret, memfoto.
- Tidak boleh: menu pilih-teks (salin, cari di web, bagikan), tautan yang bisa dibuka (teks ditampilkan sebagai teks biasa), tombol bagikan dan ekspor, membuka app lain. Papan ketik pihak ketiga bisa menyediakan pencarian web, tempel dari papan klip, dan sejenisnya; ini harus dicek di HP asli (HyperOS, Gboard dan papan ketik lain) dan bila bocor, ketikan dibatasi ke mode tanpa saran.
- Izin kamera diminta di luar sesi, bukan di tengah sesi terkunci.
- Unggah di sesi terkunci hanya ke server app ini, bukan ke host lain.

### Offline dan sinkron

- Penyimpanan utama di perangkat; server adalah salinan dan jembatan antarperangkat.
- Perubahan antre saat offline dan dikirim kemudian. Konflik pada blok yang sama: yang terakhir menang per blok (waktu perubahan terakhir).
- Foto yang diambil tanpa internet tetap tertahan di perangkat sampai bisa diunggah, lalu dihapus dari perangkat setelah analisis berhasil.

### Privasi dan kuota

- Foto asli dihapus dari server segera setelah analisis; yang disimpan hanya teks dan potongan gambar yang jadi blok.
- Kuota foto per hari per akun, nilainya ada di config server. Ukuran dan resolusi foto dibatasi.
- Persetujuan eksplisit sebelum unggah pertama: foto dikirim ke server dan ke penyedia model; peringatan agar tidak memotret wajah orang lain.
- Hapus akun menghapus semuanya.

### Menonaktifkan Suara dan Latihan soal

- Satu saklar fitur di config (`FeatureFlags`) mematikan panel Suara dan Latihan serta Pearson di layar kunci dan Beranda, juga pemuatan paket soal. Kode tetap disimpan; tidak dihapus.
- Pengujian yang menyentuh fitur itu diatur agar tidak gagal saat saklar mati.

## Pembagian proyek (berurutan, satu per satu)

1. Matikan Suara dan Latihan, izin kamera, layar tangkap foto (CameraX).
2. Kanvas catatan, dengan catatan buatan sendiri, tanpa server.
3. Server: akun (email dan kata sandi, Google), antrean analisis foto, penyimpanan catatan, sinkron.
4. Catatan di sesi terkunci: pembatasan, izin, dan pengujian isolasi.

Tiap bagian mendapat rencana dan siklus uji sendiri.

## Catatan: mahasiswa dan isi app sekarang

Sasaran pengguna kini mahasiswa, sedangkan pengaturan app yang sudah ada berorientasi SMA kelas 10 sampai 12 (Kurikulum Merdeka) dan Pearson Edexcel IGCSE dan A Level: pilihan kurikulum, skala nilai, perkiraan SAS. Desain ini tidak mengubahnya. Bagaimana pengaturan nilai dan dasbor menyesuaikan diri ke mahasiswa (IPK, SKS, ujian tengah dan akhir semester) adalah proyek terpisah yang perlu diputuskan pemilik.

## Pilihan saya sesudah pemeriksaan pembangun (belum disetujui pemilik)

- **Kepemilikan catatan lokal.** Sejak proyek 2 tiap catatan punya `ownerId` (boleh kosong) dan status sinkron, supaya proyek 3 tidak butuh migrasi data. Catatan yang dibuat sebelum masuk akun dimiliki "perangkat ini" dan diambil alih oleh akun pertama yang masuk. Dua akun di satu HP memisahkan catatan lewat `ownerId`. Keluar dari akun menghapus salinan lokal akun itu setelah antrean sinkronnya kosong; bila belum kosong, murid diperingatkan dulu. Menghapus akun menghapus salinan lokal juga.
- **Token habis saat offline di sesi terkunci.** Murid tetap bisa mengedit catatan lokal; sinkron menunggu sampai ada internet dan token valid di luar sesi. Layar masuk tidak pernah muncul di sesi terkunci.
- **Pembatasan usia.** Daftar akun meminta pernyataan berusia 18 tahun atau lebih; tanpa pernyataan itu akun tidak dibuat. Tanggal lahir tidak disimpan. Ini pilihan sederhana karena sasarannya mahasiswa; bila pemilik ingin menerima yang di bawah 18, perlu cabang persetujuan orang tua.
- **Cakupan rencana.** Bagian 1, 2, dan 4 direncanakan penuh. Bagian 3 (server) direncanakan sebagai kontrak API ditambah server palsu untuk uji app, sampai keputusan di bawah diambil; keputusan itu perlu sebelum bagian 3 dimulai, bukan sebelum bagian 1 dan 2.

## Diserahkan ke pembangun

- Pustaka kanvas dan gestur di Compose, bentuk serialisasi objek, penyimpanan lokal (mis. Room atau berkas).
- Skema JSON dari model dan cara memotong gambar.
- Bentuk API server dan antrean (REST biasa dengan polling atau notifikasi).
- Pustaka dan gaya penyimpanan sesi di server.

## Belum diputuskan (hanya pemilik yang bisa)

- Di mana server dijalankan dan oleh siapa (biaya, pemeliharaan).
- Penyedia dan model visi yang dipakai, dan anggaran biaya per bulan.
- Bahasa dan kerangka server, dan di repo mana kodenya (repo ini publik, GPL).
- Layanan pengirim email untuk verifikasi dan pemulihan kata sandi, dan domainnya.
- Batas kuota harian dan batas ukuran foto.
- Teks kebijakan privasi dan persetujuan, dan siapa yang menandatangani sebagai pengendali data.
- Apakah berbagi catatan dimasukkan di versi berikutnya.
- Bagaimana pengaturan nilai dan dasbor menyesuaikan diri ke mahasiswa.
