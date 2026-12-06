# Belajar Yuk! Tahap 2: nilai, target, dashboard, latihan soal

Tanggal: 2026-12-06. Status: **draf, menunggu persetujuan pemilik**. Belum ada kode.
Tahap 1 (Android tanpa akun, bagian 1–5) sudah selesai; lihat [spec tahap 1](2026-12-03-belajar-yuk-android-tahap1-design.md). Tahap 2 adalah butir "nilai dan target" yang sengaja dikeluarkan dari tahap 1.

## 1. Maksud dan alasan

Pemilik ingin tahu apakah belajarnya benar-benar naik, bukan hanya berapa jam dikunci. Maka app perlu:

- menampilkan **peningkatan per pelajaran** dan **perkiraan nilai ujian akhir semester (SAS)**;
- menyediakan **latihan soal per bab per pelajaran**, dan nilai latihan ikut menjadi bahan evaluasi.

Pengguna: pelajar SMA, kelas 10, 11, 12. Dua kurikulum jalan berdampingan: **Kurikulum Merdeka** dan **Pearson Edexcel (International GCSE dan International A Level)**. Pelajaran awal: **Matematika, Fisika, Kimia, Biologi**. Bahasa antarmuka tetap ID/EN. Tanpa akun; semua data di HP (akun dan AI adalah tahap 3).

## 2. Tujuan, bukan tujuan, anti-tujuan

**Tujuan**
- Pengguna memasukkan nilai sekolah per pelajaran dan menetapkan target per pelajaran per semester.
- Dashboard tiga lapis: ringkasan, daftar pelajaran, detail satu pelajaran.
- Perkiraan SAS (atau ujian akhir) per pelajaran, jujur soal ketidakpastiannya.
- Latihan soal per bab dengan penilaian otomatis; soal diunduh hanya saat dibutuhkan.
- Nilai latihan ikut dihitung ke perkiraan dengan bobot 15%.

**Bukan tujuan (tahap 2)**
- Analisis AI, chat AI, rekomendasi berbasis server (tahap 3).
- Sinkronisasi antar perangkat (tahap 5).
- Target per ujian dan per kelas (hanya per pelajaran per semester dulu).
- Menyalin, menyimpan, atau memecah past paper Pearson.
- Seluruh pelajaran SMA; hanya empat pelajaran di atas.

**Anti-tujuan (gagal walau secara teknis jalan)**
- Perkiraan yang terlalu optimis sehingga pengguna merasa aman.
- Soal yang kunci jawabannya salah dipercaya sebagai benar.
- Unduhan di latar belakang atau unduhan yang tidak diminta pengguna.
- Gamifikasi (aturan palet dan nada app dari tahap 1 berlaku).

## 3. Batasan

- Repo publik, GPL-3.0-only. Tidak ada konten pihak ketiga tanpa lisensi terbuka yang terbukti.
- **Sumber soal.** Sepuluh situs bank soal Indonesia dicek pada 2026-12-06; tidak satu pun menyediakan lisensi terbuka (semuanya "hak cipta" atau tanpa keterangan). Past paper dan mark scheme Edexcel dimiliki Pearson tanpa lisensi terbuka dan tidak boleh disalin atau dibagikan ulang ([kebijakan Pearson](https://qualifications.pearson.com/en/support/support-topics/exams/past-papers/pearson-copyright-policy.html)). Jadi soal ditulis sendiri (Claude), asli.
- **Unduhan hanya saat pengguna mengetuk satu bab untuk berlatih.** Tanpa prefetch, tanpa unduhan latar belakang, tanpa jadwal.
- Berkas unduhan adalah data tak tepercaya: divalidasi seperti `ambience.json` (versi, bentuk, batas ukuran, host yang diizinkan).
- Palet dan aturan visual dari `docs/figma-prompt.md`: gelap bawaan; indigo untuk aksi utama; kuning untuk timer, streak, progres (tidak untuk tombol); hijau hanya saat sesi selesai atau target tercapai; merah hanya untuk buka kunci dini atau galat; angka tabular; label ID bisa 30% lebih panjang dari EN.
- minSdk 26, tumpukan tahap 1 (Kotlin, Compose). Data di `Store` dan `Codec`.

## 4. Pendekatan yang dipertimbangkan

**Urutan kerja**
- A. Dashboard dan nilai sekolah dulu, lalu latihan soal. **Dipilih** (sesuai permintaan pemilik "dashboard dulu"); model data sejak awal menyediakan tempat nilai latihan.
- B. Latihan soal dulu. Ditolak: dashboard yang diminta pertama tertunda.

**Bentuk paket soal**
- A. Satu berkas kecil per bab, diunduh saat bab dibuka, lalu disimpan. **Dipilih**: cocok dengan aturan unduh-saat-dibutuhkan, memakai pola cache ambience.
- B. Satu paket besar per pelajaran. Ditolak: unduhan jauh lebih besar dari yang dibutuhkan.

**Sumber soal**
- A. Soal asli buatan Claude, dirilis lewat GitHub release. **Dipilih oleh pemilik.**
- B. Menyalin dari situs bank soal atau past paper. Ditolak: hak cipta (bagian 3).
- C. Izin tertulis dari pemilik situs atau Pearson. Tidak dikejar sekarang; boleh diminta pemilik sewaktu-waktu.

**Past paper Pearson.** Tautan keluar ke halaman resmi Pearson, dibuka di browser bawaan app (`WebGate`). Pemilik memilih ini. Pengguna mencocokkan jawaban dengan mark scheme dan mengetik skornya sendiri. Impor PDF lokal tidak dibangun.

**Bobot latihan dalam perkiraan.** Terpisah sama sekali (ditolak) atau ikut dengan bobot kecil. **Pemilik memilih ikut, bobot 15%.**

## 5. Sub-proyek 1: nilai, target, dashboard

### 5.1 Data

- **Pelajaran** milik pengguna: nama, **jalur** (`merdeka` | `igcse` | `alevel` | `other`), kelas (untuk Merdeka: 10/11/12). Dipilih pengguna; app tidak menebak.
- **Nilai sekolah**: pelajaran, jenis (`UH`, `Tugas`, `PTS`, `SAS`), nilai, tanggal, semester.
- **Target**: satu per pelajaran per semester.
- **Hasil latihan** (diisi sub-proyek 2): pelajaran, bab, persen benar, tanggal, sumber (`app` atau `manual`).
- Semua nilai disimpan sebagai **persen 0–100** di dalam; skala jalur hanya untuk tampilan dan input. Merdeka 0–100; IGCSE 9–1; A Level A*–E. Pemetaan antara persen dan nilai huruf/angka adalah perkiraan tetap yang tertulis di satu tempat (lihat bagian 8), bukan batas resmi.
- Edexcel tidak punya "SAS"; padanannya "ujian akhir" (mock atau ujian akhir) dengan jenis nilai yang sama. Di antarmuka: SAS untuk Merdeka, "Ujian akhir" untuk jalur Edexcel.

### 5.2 Dashboard (tiga lapis)

**Tempat:** di layar **Beranda** app (`MainActivity`), bukan di layar kunci dan bukan tab terpisah (diputuskan pemilik, 2026-12-06). Layar kunci tidak menampilkan dashboard, perkiraan, atau nilai. Lapis 1 dan 2 tampil langsung di Beranda; lapis 3 terbuka dengan mengetuk satu pelajaran.

1. **Ringkasan**: "n dari m pelajaran diperkirakan mencapai target" dan rata-rata kenaikan sejak awal semester.
2. **Daftar pelajaran**, diurutkan dari yang paling jauh dari target: garis nilai kecil, perkiraan beserta rentang, jarak ke target.
3. **Detail** (ketuk satu pelajaran): grafik nilai tiap ujian menuju SAS dengan garis target, jam belajar mingguan, "penguasaan bab" dari latihan.

Gabungan tiga tata letak yang dibahas: lapis 1 dari "ringkasan lalu yang paling butuh perhatian" (satu angka besar), lapis 2 dari "daftar per pelajaran" (kartu dengan garis kecil, perkiraan SAS dengan rentang, jarak ke target), lapis 3 dari "satu pelajaran sekali tampil" (grafik nilai ke SAS dengan garis target, batang jam belajar per minggu). Mockup asal ada di `.superpowers/brainstorm/` (di luar git), tidak perlu dibaca untuk membangun. Warna: amber untuk garis target dan perkiraan, hijau hanya saat target tercapai.

### 5.3 Perkiraan SAS (tanpa AI)

- Garis tren (regresi linear) dari nilai sekolah per pelajaran terhadap waktu; titik perkiraan di tanggal SAS (atau akhir semester bila tanggal tak diisi).
- **Perkiraan hanya tampil bila ada minimal 3 nilai sekolah.** Latihan saja tidak membuka perkiraan.
- Rentang (atas–bawah) dari sisaan garis dan jumlah nilai; makin sedikit nilai, makin lebar. Rumus tepat diserahkan ke pembangun (bagian 8).
- **Bobot latihan 15%**: `perkiraan_akhir = 0,85 × tren + 0,15 × rata-rata penguasaan bab`. Tanpa nilai latihan: 100% tren. Rata-rata penguasaan bab memakai hasil terbaru tiap bab, dan hanya dihitung bila ada hasil latihan di minimal 2 bab (pilihan Claude).
- Bobot 15% disimpan sebagai satu konstanta bernama dan bisa diubah (pengaturan 0–40% adalah usulan Claude, boleh ditunda).
- Jam belajar (dari `HistoryEntry`, sudah ada subjek dan waktu) hanya ditampilkan, tidak masuk rumus.
- Perkiraan selalu berlabel "perkiraan" dan menampilkan rentang.

### 5.4 Memilih kurikulum dan pelajaran (tambahan pemilik, 2026-12-06)

Saat pengguna menambah pelajaran (pertama kali dari Beranda yang kosong, dan seterusnya dari tombol "Tambah pelajaran"), alurnya dua langkah:

1. **Pilih kurikulum:** Kurikulum Merdeka, Edexcel IGCSE, Edexcel A Level, atau **Lainnya** bila tidak ada yang cocok. "Lainnya" memakai skala 0–100 seperti Merdeka dan tidak punya katalog bab (jalur `other`).
2. **Pilih mata pelajaran** dari daftar kurikulum itu, boleh lebih dari satu. Daftar awal (usulan Claude, mudah diubah di berkas data): **Merdeka** (SMA): Matematika, Fisika, Kimia, Biologi, Geografi, Sejarah, Ekonomi, Sosiologi, Informatika, Bahasa Indonesia, Bahasa Inggris, PPKn, Pendidikan Agama. **IGCSE dan A Level**: Mathematics, Physics, Chemistry, Biology, Geography, History, Economics, Business, Computer Science, English Language, English Literature. Hanya Matematika, Fisika, Kimia, dan Biologi (dan padanannya di Edexcel) yang kelak punya paket latihan; yang lain hanya untuk nilai dan dashboard, dan ditandai di data (`punyaLatihan`), ditambah kolom "Pelajaran lain" untuk mengetik sendiri. Untuk "Lainnya" hanya ada kolom ketik sendiri.

Tiap pelajaran yang dipilih menjadi satu pelajaran dengan periode bawaan; target, tanggal, dan kelas diisi atau diubah di formulir pelajaran sesudahnya. Nama disimpan sebagai teks dalam bahasa antarmuka saat dibuat. Daftar pelajaran per kurikulum ada di satu tempat (data, bukan tersebar di kode) supaya mudah ditambah.

## 6. Sub-proyek 2: latihan soal

### 6.1 Paket soal

- Satu berkas JSON per bab, berversi, dua bahasa untuk teks soal bila perlu (Merdeka: ID; Edexcel: EN; teks antarmuka tetap ID/EN).
- Isi per soal: id, jenis (awal: pilihan ganda), teks, pilihan, kunci, pembahasan singkat, dan penanda `ditinjau_guru: false`.
- Diterbitkan sebagai aset GitHub release (pola `ambience-v1`). **Paket yang diganti harus terbit dengan alamat baru** (tag atau nama berkas baru), karena salinan yang sudah di-cache tidak pernah diminta lagi.
- Manifest berversi menunjuk paket tiap bab dengan alamat, ukuran, dan hash; host dan skema alamat diperiksa; ukuran dibatasi.

### 6.2 Alur latihan dan unduhan

1. Pengguna memilih jalur, pelajaran, bab.
2. Hanya saat bab diketuk: paket bab itu diunduh (pola `AmbienceCache`: cache di `cacheDir`, batas ukuran, jatuh ke pesan bila gagal).
3. Pesan jelas bila offline dan paket belum tersimpan; paket yang sudah tersimpan dipakai tanpa internet.
4. Tidak ada unduhan di luar langkah 2.
5. Selesai latihan: persen benar disimpan sebagai hasil latihan (pelajaran, bab, tanggal, sumber `app`), lalu tampil di dashboard dan ikut bobot 15%.
6. Soal berlabel "belum ditinjau guru" selama penanda itu `false`.

### 6.0 Tempat latihan dikerjakan (diputuskan pemilik, 2026-12-06)

Latihan soal dan tautan past paper dikerjakan **di dalam sesi terkunci** dan dihitung sebagai waktu belajar, seperti video pelajaran. Layar latihan menjadi bagian `LockActivity`; unduhan paket bab terjadi dari dalam sesi, tetap hanya saat bab diketuk. Tautan Pearson dibuka di `WebGate` hanya untuk **alamat past paper resmi yang tetap**, bukan seluruh domain Pearson. Pembangun harus menjaga agar layar latihan tidak menjadi jalan keluar dari kunci (tidak ada navigasi bebas, tidak ada tautan keluar selain daftar tetap itu). Dashboard dan input nilai tetap di luar sesi. Latihan di luar sesi (opsi C) tidak dibangun di tahap 2.

### 6.3 Past paper Pearson (tautan keluar)

- App menyimpan hanya **tautan** ke halaman past paper resmi Pearson per pelajaran dan topik, bukan isinya.
- Dibuka di `WebGate`; domain Pearson yang dipakai masuk daftar izin situs.
- Setelah mencocokkan dengan mark scheme, pengguna mengetik skor; disimpan sebagai hasil latihan dengan sumber `manual`.
- **Risiko yang harus diuji sebelum desain dikunci (spike di emulator):** past paper berbentuk PDF dan WebView Android tidak menampilkan PDF langsung. Bila gagal: Chrome Custom Tabs (tidak bisa dikunci app) atau penampil PDF bawaan Android. Putusan setelah uji; dicatat sebagai butir terbuka.

### 6.4 Membuat soal

- Rilis pertama kecil untuk menguji bentuk dari ujung ke ujung: Matematika Merdeka kelas 10 dan IGCSE Mathematics; lalu ditambah bertahap per pelajaran dan jalur.
- Soal asli mengikuti daftar topik di silabus resmi; wording dan angka tidak disalin dari soal Pearson atau situs lain.
- Jawaban hitungan (Matematika, Fisika, Kimia) diperiksa dengan skrip; satu agen lain memeriksa silang kunci jawaban.
- Perkiraan skala: lebih dari 100 bab untuk empat pelajaran di lima jalur (belum dihitung dari silabus; angka kasar).

## 7. Privasi, uji, bukti

- Semua data lokal; tidak ada akun, analitik, atau pengiriman nilai. Satu-satunya lalu lintas jaringan baru: unduhan paket bab dan tautan Pearson yang dibuka pengguna.
- Uji otomatis: hitungan perkiraan, pemetaan skala, validasi paket dan manifest (di `core`), `Store`/`Codec` untuk model baru.
- Uji emulator: dashboard, unduh bab saat dibuka dan pesan offline, cache bab, tautan Pearson dan PDF di `WebGate`.
- Setiap pemeriksaan yang hanya bisa dengan HP asli masuk `docs/superpowers/uji-hp-asli.md`.

## 8. Diserahkan ke pembangun (pilihan Claude, boleh diubah)

- Rumus rentang perkiraan, pemetaan persen ke 9–1 dan A*–E (satu tabel bernama, bukan batas resmi Pearson), dan aturan memilih tanggal SAS.
- Format pasti JSON paket dan manifest, serta tempat penyimpanan hasil latihan.
- Pengaturan bobot 0–40%: boleh ditunda.
- Urutan layar dan cara membuka input nilai dari Beranda (dashboard sendiri ada di Beranda, bukan tab).
- Daftar bab awal per pelajaran dan jalur (diambil dari silabus resmi, dicatat sumbernya).

## 8b. Pilihan Claude setelah peninjauan pembangun (tandai bila tidak setuju)

- **Hubungan dengan `subject` bebas dari tahap 1.** Formulir jadwal dan sesi mendapat pemilih Pelajaran; entri lama dicocokkan lewat nama (tanpa beda huruf besar kecil) saat migrasi `Codec`, dan yang tidak cocok tetap bernama bebas. Jam belajar hanya tampil bila ada hubungan. Pengguna boleh melacak pelajaran di luar empat pelajaran awal (nilai dan dashboard jalan); katalog bab hanya ada untuk empat itu, jadi Pelajaran punya nama dan id katalog yang boleh kosong.
- **Semester.** Pengguna mengisi tanggal mulai dan akhir semester (dan tanggal SAS bila sudah diketahui) sekali per pelajaran. Untuk IGCSE dan A Level artinya "periode" yang diisi pengguna, dengan tanggal ujian akhir sebagai titik perkiraan. Target dikaitkan ke periode itu.
- **Indeks bab.** Daftar bab, alamat paket, ukuran, dan hash diambil **saat pengguna membuka layar Latihan** (satu berkas kecil, dianggap "akan mengerjakan"), disimpan, dan dipakai ulang; tanpa itu app baru harus dirilis tiap ada bab baru. Paket bab tetap hanya diunduh saat bab diketuk.
- **Penyimpanan paket.** Paket bab yang sudah diunduh disimpan di `filesDir` (bukan `cacheDir`), jadi tidak hilang saat sistem membersihkan cache dan tetap dipakai offline. Pola validasi dan unduhnya meniru `AmbienceCache`.
- **Nilai yang masuk garis tren.** UH, Tugas, PTS, dan SAS sama bobotnya. Setelah SAS asli dimasukkan, dashboard menampilkan hasil nyata menggantikan perkiraan untuk semester itu.
- **Input Edexcel.** Pengguna memasukkan nilai huruf atau angka jalur itu; disimpan sebagai titik tengah pita nilainya dalam persen, dan rentang perkiraan dilebarkan sesuai kasarnya pemetaan.
- **"Diperkirakan mencapai target"** memakai batas bawah rentang, sesuai anti-tujuan (jangan terlalu optimis). Titik perkiraan tetap ditampilkan.

## 9. Terbuka

- Apakah `WebGate` bisa membuka PDF Pearson (spike, bagian 6.3).
- Tautan resmi Pearson per topik belum dikumpulkan.
- Syarat umum Pearson soal pemakaian pribadi hanya dibaca dari ringkasan; ketentuan menaut belum jelas.
- Kemampuan menulis kunci jawaban yang benar untuk soal A Level Fisika dan Kimia belum diuji.
- Pemilik belum memilih apakah bobot bisa diubah pengguna.
