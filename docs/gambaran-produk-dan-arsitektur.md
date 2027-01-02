# Belajar Yuk!: gambaran produk, arsitektur, dan kebutuhan frame Figma

Per 2027-01-02, sesuai kode di cabang `grafik-di-catatan` (digabung ke `main` bersama dokumen ini); ketukan titik di grafik (bagian 2.7) baru ada di cabang `titik-grafik` dan belum digabung ke `main`. Dokumen ini merangkum apa yang sudah dibangun. Keputusan dan rinciannya ada di [rencana utama](superpowers/rencana-utama.md) dan spek di `superpowers/specs/`.

## 1. Apa ini

App Android yang mengunci HP selama sesi belajar sesuai jadwal dan durasi yang dipilih pengguna. Selama sesi, semua app diblokir kecuali daftar izin. Telepon, SMS, Kontak, dan WhatsApp tidak pernah dikunci. Di atas kunci itu ada bantuan belajar: kuis teknik belajar, nilai dan perkiraan hasil, dan (fitur terbaru) foto papan tulis yang diubah menjadi catatan interaktif.

- Platform: Android 8.0 ke atas. Kotlin dan Jetpack Compose. Bahasa Indonesia dan Inggris.
- Pengguna sasaran sekarang mahasiswa, dan app cocok untuk kurikulum atau kampus mana pun lewat skala nilai bebas (bagian 2.3). Katalog pelajaran bawaan hanya Merdeka, Edexcel IGCSE, dan A Level; selebihnya pelajaran diketik sendiri.
- Lisensi GPL-3.0-only, repo publik. Server ada di repo privat terpisah.
- iPhone dan desktop tidak termasuk rencana dekat.

## 2. Fitur

Status: **aktif** (di build sekarang), **dimatikan** (kode ada, saklar `FeatureFlags` mati), **belum**.

### 2.1 Sesi dan kunci
| Fitur | Status | Catatan |
| --- | --- | --- |
| Jadwal berulang (hari, jam, durasi, niat) dan "Mulai sekarang" | aktif | alarm tepat waktu, mulai otomatis |
| Kunci layar dengan daftar izin | aktif | app, situs, video dan playlist YouTube |
| Baris "selalu diizinkan" (Telepon, SMS, Kontak, WhatsApp) | aktif | tidak bisa dihapus |
| Notifikasi disenyapkan (Jangan Ganggu), panggilan tetap berdering | aktif | |
| Peringatan 5 menit sebelum sesi | aktif | |
| Berhenti lebih awal: hitung mundur lalu ketik ulang niat | aktif | "Lanjut belajar" tetap tombol utama |
| Panggilan darurat dari layar kunci | aktif | |
| Browser belajar (situs yang diizinkan) dan pemutar YouTube resmi | aktif | |
| Teknik belajar dengan fase belajar dan istirahat (mis. Pomodoro) | aktif | kunci tetap menyala saat istirahat |
| Sesi selesai | aktif | menit belajar, tanpa gamifikasi |
| Pulih setelah restart HP | aktif | |

### 2.2 Kuis dan teknik belajar
12 pertanyaan yang merekomendasikan teknik belajar (bukan gaya belajar), dengan alasan dan tiga langkah, lalu "Pakai di jadwal". Isi kuis masih draf yang menunggu bacaan pemilik.

### 2.3 Nilai, target, dan dasbor
Pelajaran, nilai, target, perkiraan hasil akhir, grafik tren, jam belajar per minggu, dan sumbu target per pelajaran di Beranda. Semua nilai disimpan sebagai persen 0 sampai 100, jadi perkiraan dan dasbor sama untuk semua skala.

- **Kurikulum bawaan:** Merdeka (angka 0 sampai 100), Edexcel IGCSE (nilai 9 sampai 1), dan A Level (A* sampai E), dengan katalog pelajaran.
- **Kurikulum lain ("Other"):** pelajaran diketik sendiri dan skala nilainya dipilih: Persen 0-100, IPK 0-4, Huruf A B C D F, Huruf A+ sampai F, IB 1-7, AP 1-5, Jerman 6-1 (1 terbaik), Prancis dan Belgia 0-20, Poin 0-10, atau **Kustom** (minimum, maksimum, dan arah "lebih tinggi lebih baik" atau "lebih rendah lebih baik"). Skala berlabel memakai chip nilai; skala angka memakai kolom ketik dengan rentang sebagai petunjuk.
- Skala bisa diganti selama pelajaran belum punya nilai; sesudah itu hanya terbaca. Mengganti skala menghapus target yang sudah diketik, kecuali skalanya identik.
- Bagan dan bilah target tetap memakai sumbu 0 sampai 100; label menampilkan skala pelajaran itu.
- Istilah sekolah Indonesia (UH, PTS, SAS) hanya dipakai untuk Merdeka; yang lain memakai Kuis, Ujian tengah, dan Ujian.
- Latihan soal dan Pearson ikut mempengaruhi perkiraan, tetapi sedang **dimatikan**.

### 2.4 Suara
File musik sendiri, ambience online, dan noise (brown, pink, white), tetap jalan saat layar mati. **Dimatikan** lewat `FeatureFlags.sound`.

### 2.5 Latihan soal dan past paper Pearson
Soal per bab di layar kunci (teks saja, tanpa tautan) dan penampil PDF past paper. **Dimatikan** lewat `FeatureFlags.practiceQuestions`.

### 2.6 Foto ke catatan (fitur terbaru)
| Fitur | Status |
| --- | --- |
| Foto papan dari kamera di dalam app (izin kamera diminta di luar sesi) | aktif |
| Kanvas catatan bebas ala Freeform: geser, zoom dua jari, blok teks, sticky note, coretan, gambar potongan foto, bingkai topik, undo dan redo | aktif |
| Persamaan: tulis `$...$` atau `$$...$$` (LaTeX), tampil sebagai rumus; harga seperti `$5` tetap teks | aktif |
| Analisis foto di server oleh model visi (bawaan DeepSeek) menjadi catatan tertata per topik, diagram dipotong dari foto (grafik fungsi dengan persamaan terbaca digambar ulang sebagai blok grafik, bagian 2.7) | aktif |
| Akun: email dan kata sandi (18+ dan persetujuan kirim foto), verifikasi email, lupa kata sandi, Google lewat browser, keluar, hapus akun | aktif bila server dikonfigurasi |
| Sinkron antar perangkat, jalan offline, yang terakhir menang per blok | aktif |
| Foto yang gagal dibaca atau tanpa materi: satu baris "N foto tidak terbaca atau tidak berisi materi" dengan Coba lagi dan Hapus | aktif |
| Catatan dan kamera di dalam sesi terkunci | aktif |
| Berbagi catatan antarpengguna, kartu hafalan, pencarian lintas catatan | belum (di luar versi pertama) |

Di sesi terkunci: tidak ada layar akun, hapus catatan, menu teks (salin, bagikan), tautan, atau permintaan izin kamera.

### 2.7 Grafik fungsi di catatan
Desain: [spek](superpowers/specs/2026-12-31-grafik-fungsi-di-catatan-design.md). Ketukan titik: [spek](superpowers/specs/2027-01-02-titik-grafik-design.md).

| Fitur | Status |
| --- | --- |
| Blok `GRAPH` di kanvas: sampai 3 rumus, satu per baris, digambar dengan sumbu, angka skala, dan kurva | aktif |
| Rumus ditulis seperti di buku: `x^2-4`, `2x+1`, `0,5x`, `sin(x)`, `ln(x)`, `1/x` (koma desimal, perkalian tersirat, awalan `y=` boleh) | aktif |
| Editor: kolom rumus serta kolom "x dari" dan "x sampai"; rentang y otomatis | aktif |
| Nilai yang tidak terdefinisi (mis. `1/x` di 0) memutus garis; rumus yang tidak terbaca menampilkan pesan "Rumus ini tidak terbaca..." | aktif |
| Jalan offline, ikut sinkron dan undo | aktif |
| Ketuk garis: satu titik pada garis ditandai dengan bulatan berwarna garis dan label koordinat `(x; y)` (3 angka penting); tanda hilang saat rumus atau rentang berubah, dan tidak disimpan di catatan | aktif di cabang `titik-grafik` |
| Di sesi terkunci: grafik tampil dan bisa diedit seperti blok teks, tanpa tautan | aktif |
| AI: foto papan yang menggambar fungsi dengan persamaan terbaca, atau meminta menggambarnya, menjadi blok grafik | aktif |
| Diagram batang, grafik dari tabel, 3D, persamaan implisit, geser dan zoom di dalam blok | belum (di luar versi ini) |

Pembacaan foto boleh mengembalikan `graph` hanya bila papan menggambar grafik fungsi dengan persamaan yang terbaca atau jelas meminta menggambarnya. App mengubahnya menjadi blok `GRAPH`; rumus yang tidak bisa dibaca penghitung tetap menjadi teks, supaya isinya tidak hilang. Kurva tanpa persamaan yang terbaca tidak dikarang: itu tetap gambar potongan dari foto. Penghitung memakai exp4j 0.4.8 (Apache-2.0, kompatibel dengan GPL-3.0-only), yang hanya mengevaluasi ekspresi.

## 3. Arsitektur

### 3.1 Repositori dan modul
- **`belajar-yuk`** (publik, GPL): modul Gradle `:core`, `:app`, `:spike` (percobaan awal). Konten soal dan alat pembuatnya di `content/` dan `tools/latihan/`.
- **`Belajar-Yuk-Backend`** (privat): server TypeScript, dijalankan sebagai Cloudflare Worker.

`:core` adalah Kotlin murni tanpa Android (satu-satunya pustaka luar: exp4j untuk grafik), jadi seluruh aturan bisa diuji cepat di JVM:

| Area | Berkas utama |
| --- | --- |
| Jadwal dan sesi | `ScheduleRules`, `SessionEngine`, `SessionClock`, `Phases`, `IntentionMatch` |
| Aturan kunci | `AppRules`, `SiteRules`, `WebRules`, `YouTubeRules` |
| Belajar | `Quiz`, `GradeScale` (skala bawaan dan kustom), `Forecast`, `Practice`, `PearsonLinks` |
| Suara | `SoundRules`, `Noise` (pembangkit noise) |
| Catatan | `Notes` (model, gabung, undo, scan ke catatan), `MathText`, `Graph` (penyiapan rumus, titik kurva, rentang), `PhotoRules` |
| Konfigurasi | `CoreConfig` (semua angka yang bisa diubah), `FeatureFlags` |

### 3.2 Lapisan app (`:app`)
```
ui/       layar Compose, komponen bersama (Components.kt), tema (Theme.kt, Type.kt), gambar rumus dan grafik (MathDraw.kt, GraphDraw.kt)
lock/     LockActivity (layar kunci), LockService, browser, pemutar, panel suara dan latihan
session/  SessionController, Alarms, receiver (alarm, boot, sistem)
data/     Store (SharedPreferences), NoteStore, PendingPhotos, ApiClient, AuthStore, Sync
practice/ paket soal, Pearson (diunduh saat dibutuhkan)
sound/    pemutar file, ambience, noise
system/   izin, daftar app yang diizinkan
```
Navigasi satu activity (`MainActivity`) dengan `Screen` sealed interface yang disimpan dan dipulihkan; layar kunci adalah `LockActivity` terpisah.

### 3.3 Cara kunci bekerja
1. Alarm tepat waktu (`SCHEDULE_EXACT_ALARM`) memulai sesi, atau pengguna menekan "Mulai sekarang".
2. `LockService` (layanan latar depan) memantau app di depan lewat statistik penggunaan (`PACKAGE_USAGE_STATS`) tiap sekitar 0,5 detik.
3. App yang tidak diizinkan ditutup dengan membawa `LockActivity` ke depan (`SYSTEM_ALERT_WINDOW`); Jangan Ganggu diaktifkan lewat `ACCESS_NOTIFICATION_POLICY`.
4. Sesi dan status disimpan dengan `commit()` supaya selamat dari proses yang dimatikan; `RECEIVE_BOOT_COMPLETED` memulihkannya setelah restart.
5. Layar kunci tidak boleh membaca nilai, target, perkiraan, atau hasil latihan; `LockIsolationTest` menjaga aturan ini, juga untuk layar catatan dan kamera.

Izin dipakai: statistik penggunaan, tampil di atas app lain, kebijakan notifikasi, alarm tepat waktu, layanan latar depan, notifikasi, boot selesai, internet, wake lock (hanya saat suara diputar), kamera (opsional).

### 3.4 Data di perangkat
- Pengaturan, jadwal, pelajaran, nilai, riwayat: `Store` (SharedPreferences, JSON).
- Catatan: satu berkas JSON per catatan di `filesDir/notes`, ditulis atomik, dengan satu kunci per proses (`NoteStore.update`). Gambar potongan di `notes/images`.
- Foto menunggu analisis: `filesDir/pending_photos` beserta berkas `.job` (pemilik, id pekerjaan, jumlah coba).
- Semua dikecualikan dari cadangan dan transfer perangkat (`data_extraction_rules.xml`).

### 3.5 Model catatan dan sinkron
Catatan terdiri atas blok (`text`, `sticky`, `image`, `stroke`, `topic`, `graph`) dengan posisi, ukuran, teks atau gambar atau titik coretan, `updatedAt`, dan tanda hapus. **Aturan gabung** (sama di app dan server): blok dicocokkan lewat id; `updatedAt` lebih besar menang; bila sama, yang terhapus menang, lalu yang datang. Hapus berupa tombstone sehingga tidak hidup lagi. Sinkron lewat satu endpoint `POST /sync` dengan kursor `since`, balasan bertahap sekitar 4 MiB per halaman.

Blok `graph` memakai kolom yang sudah ada: `Block.text` berisi rumus (satu per baris, paling banyak 3), `Block.points` berisi `[xMin, xMax, yMin, yMax]`; kosong berarti x dari -10 sampai 10, dan `yMin == yMax` berarti y otomatis. Server menerima jenis `graph`. Blok berjenis yang tidak dikenal dilewati saat catatan dimuat, jadi catatan tetap terbuka di app lama; salinan di server tetap utuh.

### 3.6 Backend
- Cloudflare Worker meneruskan semua permintaan ke satu **Durable Object ber-SQLite** yang menjalankan kode server Node yang sama (`node:http`); kode yang sama juga bisa jalan lokal di Node dengan `node:sqlite`.
- Deploy otomatis dari GitHub (Workers Builds) setiap push ke `main`; rahasia disimpan sebagai secret Worker. Alamat publik memakai domain sendiri karena `workers.dev` diblokir sebagian penyedia internet.
- API: `/auth/*` (daftar, verifikasi lewat halaman web, masuk, refresh, keluar, lupa kata sandi, Google), `/sync`, `/images/{id}`, `/analyses` (kirim foto lalu polling), `DELETE /account`, `/config`.
- Keamanan: kata sandi di-hash dengan scrypt; token buram yang disimpan sebagai hash; refresh berputar dan pemakaian ulang mencabut seluruh keluarga token; penguncian percobaan masuk dihitung atomik; batas per IP, per email, jumlah hash per detik, memori badan permintaan, dan ukuran penyimpanan; setiap data dipisah per pengguna; foto asli hanya di memori dan tidak pernah ditulis ke disk.
- Analisis foto: model visi lewat API kompatibel OpenAI (`LLM_BASE_URL`, `LLM_MODEL`, `LLM_API_KEY`). Keluaran model dianggap tidak tepercaya dan divalidasi ketat.
- Email lewat SMTP (port 465 dari Worker). Login Google dijalankan server dan dibuka di browser, memakai PKCE, karena pustaka Google untuk Android tidak sesuai dengan lisensi GPL.

### 3.7 Konfigurasi dan saklar
Semua angka yang bisa diubah ada di `CoreConfig` (app) dan `config.ts` (server). Saklar fitur: `FeatureFlags.CURRENT` = `sound=false`, `practiceQuestions=false`, `pictureNote=true`. Build rilis tanpa `-PbelajarYuk.serverUrl=https://...` menyembunyikan fitur akun; build debug memakai `http://localhost:8080`.

### 3.8 Pengujian dan kualitas
Gerbang: `:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` (ratusan tes unit, lint 0 error). Server: `npm test` dan `tsc --noEmit`. Emulator: `BelajarYuk_API_35` (dan API 26). Semua yang butuh HP asli ada di [daftar uji HP asli](superpowers/uji-hp-asli.md); hampir seluruhnya masih `belum`.

## 4. Sistem desain
Rincian di [spek redesain](superpowers/specs/2026-12-soft-redesign.md). Ringkas:

- Palet soft gelap dan terang; layar kunci selalu gelap. Utama periwinkle, amber hanya untuk timer dan penanda, hijau hanya untuk selesai atau target tercapai, merah kecil hanya untuk keluar dini dan galat.
- Font Instrument Sans (400 dan 500; 600 hanya label tombol utama); angka timer tabular; skala 12, 14, 16, 20, 28, plus 40 dan 72.
- Satu tombol terisi per layar, aksi lain tombol teks; daftar berupa baris bergaris, bukan kartu; kolom isian bergaris bawah; tanpa emoji; jarak kelipatan 4; target sentuh minimal 48 dp; tombol utama dipin di bawah supaya terjangkau di font 150%.

## 5. Figma

### 5.1 Berkas dan penamaan
File `6imEH08YjmXmLupHYyFswV`, halaman **"Android · arah Beranda"** (`17:452`). Ukuran frame 360 × 800. Nama frame `A · <layar>`; varian terang diberi akhiran ` · Terang`; frame layar kunci hanya gelap. Halaman yang sama juga memuat frame eksplorasi arah lain (`B · Hari ini sebagai garis waktu`, `C · Tiga tab (jalan aman)`) dan label `caption`; arah yang dipakai adalah **A**.

### 5.2 Frame yang sudah ada (44 layar gelap, 28 punya pasangan terang)
- **Awal dan izin:** Selamat datang, Izin, Kuis · Pertanyaan, Kuis · Hasil, Teknik belajar
- **Beranda:** `A · Satu kalimat, satu sumbu` (Beranda), Beranda kosong, Beranda · Izin kurang, Beranda · Menu
- **Jadwal dan sesi:** Jadwal baru, Mulai sekarang, Mulai otomatis, Pilih app, Situs dan YouTube · Situs, Situs dan YouTube · YouTube, Dialog · Hapus jadwal, Dialog · Lainnya
- **Pelajaran dan nilai:** Tambah pelajaran, Pilih kurikulum, Pelajaran, Ubah pelajaran, Tambah nilai, Skor past paper
- **Pengaturan:** Pengaturan, Pengaturan · Terkunci, Pengaturan · App pesan, Suara file
- **Layar kunci (hanya gelap):** Sesi berjalan, Sesi berjalan · Suara, · Suara offline, · Istirahat, Keluar dini · 1 hitungan, Keluar dini · 2 niat, Browser, Pemutar YouTube, Latihan, Latihan · Bab, · Offline, · Hasil, Pearson · Daftar, · Halaman, · Memuat, · Gagal
- **Sesudah sesi:** Sesi selesai

Frame Suara, Latihan, dan Pearson menggambarkan fitur yang sekarang dimatikan; jangan dihapus.

### 5.3 Frame yang perlu diperbarui
- `A · Beranda · Menu`: isi menu sekarang Kuis, Catatan, Foto ke catatan, Akun, Pengaturan (tanpa Suara). Akun hanya tampil bila server dikonfigurasi.
- `A · Sesi berjalan`: baris Suara dan Latihan diganti satu baris **Catatan**.
- `A · Pelajaran`: tanpa bagian "Penguasaan bab" dan skor Pearson selama latihan dimatikan; label nilai dan bagan mengikuti skala pelajaran (mis. 3,5 dari 4, atau huruf B).
- `A · Tambah pelajaran`, `A · Pilih kurikulum`, `A · Ubah pelajaran`, `A · Tambah nilai`: jalur "Other" kini punya kolom **Skala nilai** (lihat 5.4, bagian Skala nilai); label jenis nilai memakai Kuis, Ujian tengah, dan Ujian untuk selain Merdeka.

### 5.4 Frame baru yang dibutuhkan (belum digambar)
Semua gelap dan terang kecuali bagian layar kunci (hanya gelap). Satu tombol utama per layar; teksnya sudah ada di `strings_notes.xml` (termasuk teks grafik), `strings_picture_note.xml`, dan `strings_account.xml`.

**Catatan**
1. `A · Catatan · Daftar`: judul, "Catatan baru", baris catatan bergaris ("Tanpa judul" bila kosong). Kondisi: kosong, berisi, berisi dengan baris foto gagal.
2. `A · Catatan · Foto tidak terbaca`: baris "N foto tidak terbaca atau tidak berisi materi" dengan Coba lagi dan Hapus, ditambah dialog konfirmasi hapus.
3. `A · Catatan · Hapus`: dialog hapus catatan.
4. `A · Catatan · Kanvas`: bar atas (Kembali, kolom judul), kanvas dengan bingkai topik, blok teks, sticky, gambar potongan, coretan; bar bawah: Teks, Sticky, Grafik, Coret, Hapus, Undo, Redo (Hapus, Undo, Redo bisa nonaktif).
5. `A · Catatan · Kanvas · Pilihan`: satu blok terpilih dengan garis seleksi dan pegangan ubah ukuran di pojok.
6. `A · Catatan · Kanvas · Mengetik`: papan ketik terbuka, blok teks sedang diedit.
7. `A · Catatan · Kanvas · Rumus`: blok berisi persamaan (pecahan, integral, akar, sigma) dan satu baris campuran kalimat dan rumus; di mode edit tampil teks mentah `$...$`.
8. `A · Catatan · Kanvas · Mode coret`: tombol Coret aktif.
9. `A · Catatan · Gagal simpan`: pesan "Catatan tidak bisa disimpan..." di kanvas.

**Grafik fungsi**
- `A · Catatan · Grafik`: blok grafik di kanvas dengan sumbu, angka skala, dan kurva; satu rumus (kurva aksen) dan tiga rumus (dua kurva lain abu-abu pada ramp); satu kurva berlubang karena `1/x`.
- `A · Catatan · Grafik · Editor`: blok terpilih, editor kecil dengan kolom rumus (satu per baris, tiga baris) serta kolom "x dari" dan "x sampai".
- `A · Catatan · Grafik · Rumus tidak terbaca`: blok berisi pesan "Rumus ini tidak terbaca. Coba misalnya x^2 atau 2sin(x)" (di dalam blok dan di bawah kolom rumus editor).
- `A · Catatan · Grafik · Kosong`: blok tanpa rumus dengan petunjuk "Ketik rumus, misalnya x^2".
- `A · Catatan · Grafik · Titik`: blok grafik dengan satu titik ditandai: bulatan berwarna garis dan label `(x; y)` di atas-kanannya, misalnya `(2; 4)` pada `x^2`; satu varian dengan dua rumus supaya warna bulatan mengikuti garis yang diketuk.
- `A · Kunci · Catatan · Grafik` (hanya gelap): grafik di kanvas dalam sesi terkunci, bisa dilihat dan diedit, tanpa hapus catatan dan menu teks.

**Skala nilai (kurikulum lain)**
- `A · Ubah pelajaran · Skala nilai`: pemilih preset (Persen, IPK, Huruf, IB, AP, Jerman, Prancis, Poin, Kustom) sebagai baris bergaris.
- `A · Ubah pelajaran · Skala kustom`: kolom minimum, maksimum, dan pilihan arah; pesan galat "minimum harus lebih kecil dari maksimum".
- `A · Ubah pelajaran · Skala terkunci`: skala terbaca saja dengan catatan "Hapus nilainya untuk mengubah".
- `A · Tambah nilai · Skala angka` dan `· Skala huruf`: kolom ketik dengan petunjuk rentang (mis. "0 sampai 4") dan galat di luar rentang; deretan chip huruf atau angka.
- `A · Pelajaran · Skala terbalik`: rentang terbaca naik (mis. "1,39 (1 sampai 3,51)") dan teks "di bawah target" pada skala desimal.

**Foto papan**
10. `A · Foto · Izin`: judul, penjelasan singkat pemakaian kamera, tombol utama "Izinkan kamera".
11. `A · Foto · Izin ditolak`: penjelasan dan tombol "Buka pengaturan".
12. `A · Foto · Bidik`: pratinjau kamera penuh dengan tombol "Ambil foto".
13. `A · Foto · Pratinjau`: foto hasil, "Pakai foto" (utama), "Ulangi".
14. `A · Foto · Gagal simpan` dan `A · Foto · Tanpa kamera`.

**Akun**
15. `A · Akun · Masuk`: email, kata sandi, "Masuk" (utama), "Lanjut dengan Google", "Belum punya akun? Buat akun", "Lupa kata sandi".
16. `A · Akun · Daftar`: email, kata sandi (petunjuk 8 sampai 128 karakter), kotak "Saya berusia 18 tahun atau lebih", kotak persetujuan kirim foto (menyebut penyedia model), "Buat akun" (utama), catatan bahwa akun Google baru butuh kedua kotak.
17. `A · Akun · Cek email`: setelah daftar, minta cek email dan memberi tahu halaman verifikasi akan meminta kata sandi.
18. `A · Akun · Lupa kata sandi`: kolom email dan konfirmasi terkirim.
19. `A · Akun · Sudah masuk`: "Masuk sebagai ...", status sinkron (selesai, offline, kuota harian habis, tertahan di perangkat), "Sinkron sekarang", "Keluar", "Hapus akun".
20. `A · Akun · Keluar · Peringatan`: dialog "Sebagian catatan atau foto belum sampai ke server" dengan "Keluar tetap" dan "Batal".
21. `A · Akun · Hapus akun`: dialog konfirmasi dengan kolom kata sandi opsional.
22. `A · Akun · Foto sebelum masuk`: dialog "N foto diambil sebelum masuk" dengan teks persetujuan, "Unggah ke akun ini" dan "Hapus".
23. `A · Akun · Galat`: kata sandi salah, email belum diverifikasi, terkunci sementara, offline, Google gagal, kotak 18+ belum dicentang (boleh digabung dalam satu frame).

**Di sesi terkunci (hanya gelap)**
24. `A · Kunci · Catatan · Daftar`, `· Kanvas`, `· Rumus`, `· Foto papan`: sama seperti versi biasa tetapi tanpa hapus catatan, tanpa menu teks, dan tanpa tombol akun.
25. `A · Kunci · Foto · Tanpa izin`: hanya pesan bahwa izin kamera diminta di luar sesi, tanpa tombol izin atau pengaturan.

Jumlahnya sekitar 36 layar baru, kira-kira 67 frame bila semua punya varian terang.

### 5.5 Komponen Figma yang perlu ada
Tombol utama dan teks, baris bergaris, kolom isian bergaris bawah (dengan keadaan fokus dan galat), kotak centang berlabel panjang, chip status, dialog, bilah bawah yang dipin, sumbu aturan (`RuleAxis`), timer 72 sp, blok kanvas (teks, sticky, gambar, bingkai topik, coretan, grafik, terpilih dengan pegangan), dan bilah alat kanvas.

## 6. Yang masih terbuka
Lihat bagian "Foto ke catatan" dan "Yang masih terbuka" di [rencana utama](superpowers/rencana-utama.md): uji HP asli, model dan login Google yang belum diuji sampai selesai di perangkat nyata, kebijakan privasi dan nama pengendali data, keystore rilis, dan rata-rata kenaikan di dasbor yang masih menjumlahkan poin persen lintas skala.
