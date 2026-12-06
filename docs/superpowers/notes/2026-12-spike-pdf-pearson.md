# Spike: PDF past paper Pearson di browser belajar

Dijalankan 6 Desember 2026 di cabang `tahap2-bagian2` (kode pada `c345740`). **Semua hasil berasal dari satu emulator tanpa layar** (`BelajarYuk_API_35`, Android 15, WebView 124.0.6367.219). **Tidak ada uji di HP asli.** Kode produk tidak diubah dan tidak ada yang di-commit selain catatan ini. Pertanyaan dari spec 6.3: apakah PDF past paper resmi Pearson bisa tampil di `BrowserScreen` tanpa membuka jalan keluar dari kunci (spec 6.0).

## Kesimpulan

- **PDF tidak tampil di `WebView`.** Mengetuk tautan PDF di halaman resmi Pearson, dan mengetik alamat PDF langsung di kolom alamat, sama-sama berakhir di `DownloadListener`: toast "Downloads are turned off" ("unduhan dimatikan"). Tidak ada tampilan PDF, tidak ada permintaan ke aplikasi luar, dan layar tetap di `LockActivity`.
- Halaman daftar Pearson (JavaScript berat) **tampil dan berfungsi** di `WebView` bila `qualifications.pearson.com` diizinkan. Jadi yang gagal hanya langkah terakhir: membuka berkasnya.
- Tidak ada host lain yang terlibat. Daftar dan PDF sama-sama di `qualifications.pearson.com`; PDF dijawab langsung (tanpa pengalihan) dan tidak ada pesan blokir gerbang di log.
- Penyebabnya bukan gerbang. `WebView` Android tidak punya penampil PDF bawaan; respons `application/pdf` selalu dianggap unduhan. Bila toast ini diganti, jalan keluar yang tersisa adalah jalan yang spec 6.0 larang (lihat "Pertanyaan untuk pemilik").

## Cara menguji

- Emulator `BelajarYuk_API_35` dijalankan tanpa jendela dan tanpa suara, satu-satunya emulator, semua perintah `adb` dialamatkan ke serial emulator itu. Tidak ada HP yang tersambung.
- Izin diberikan lewat `adb` (overlay, alarm, Jangan Ganggu, akses penggunaan, notifikasi). Tidak ada akun, tidak ada login, tidak ada data pribadi yang diketik ke situs mana pun. Tombol cookie Pearson dijawab "Reject All".
- **Tanpa mengubah kode:** sesi dimulai lewat "Mulai sekarang" dengan satu situs di daftar: `qualifications.pearson.com` (diisi lewat layar "Sites and YouTube"). Alamat diketik di kolom alamat browser belajar, jadi lewat `decidePage` yang sama dengan tautan. Gerbang memeriksa host, jadi satu entri host sudah cukup untuk spike ini.
- Isi `href` dibaca lewat DevTools `WebView` (build debug). Isi halaman tidak disalin.

## Yang diamati

| # | Langkah | Hasil |
| --- | --- | --- |
| 1 | Buka `https://qualifications.pearson.com/` lewat baris situs di layar kunci | Dimuat. Muncul spanduk cookie, ditolak. |
| 2 | Buka halaman Edexcel International GCSE Mathematics A (2016), "Course materials" | Dimuat dengan JavaScript; daftar kategori tampil. |
| 3 | Tambah `#filterQuery=category:Pearson-UK:Category%2FExam-materials` pada alamat | Daftar "Exam materials (399)" tampil, dikelompokkan per sesi ujian; sesi bisa dibuka (June 2024 dipakai). Pemilihan kategori lewat kotak pilih juga ada. |
| 4 | Ketuk "Question paper - Paper 1HR - June 2024" | Toast "Downloads are turned off". Halaman tidak berubah. Tidak ada aktivitas lain di depan (`topResumedActivity` tetap `LockActivity`). |
| 5 | Ketik alamat PDF langsung (mark scheme Paper 1H, Juni 2024) di kolom alamat | Hasil sama: toast yang sama, tidak ada tampilan. |

Catatan: ketukan pertama pada baris PDF tidak menunjukkan apa pun yang terlihat karena toast hilang sebelum tangkapan layar (8 detik). Ketukan kedua memotret toast pada detik ke-1,5.

## Alamat PDF sebenarnya

- Tautan di halaman daftar adalah **tautan langsung ke berkas**, bukan halaman perantara: `<a href="https://qualifications.pearson.com/content/dam/pdf/International-GCSE/Mathematics-A/2016/Exam-materials/<nama>.pdf" target="_blank">`. Jadi alamat PDF **berbeda** dari alamat halaman daftar (halaman daftar: `.../international-gcse-mathematics-a-2016.coursematerials.html`).
- `target="_blank"` tidak jadi masalah: app mematikan jendela ganda, jadi tautan dibuka di `WebView` yang sama lewat gerbang, lalu jatuh ke `DownloadListener`.
- Respons PDF (dari komputer pengembang, `curl`): `200` (atau `206` untuk rentang), `application/pdf`, tanpa `Content-Disposition`, tanpa pengalihan, `X-Frame-Options: SAMEORIGIN`, tanpa header `Access-Control-Allow-Origin`. Disajikan lewat CloudFront dengan nama host yang sama.
- **Kestabilan:** pola nama `4ma1-<kertas>-<jenis>-<tanggal>.pdf` konsisten untuk 2023 sampai 2025 (`que` = soal, `rms` = mark scheme, `pef` = laporan penguji), tetapi **tanggal di akhir nama tidak bisa ditebak** dan berbeda antara soal (tanggal ujian) dan mark scheme (tanggal terbit). Sesi lama (2021) memakai ejaan jalur lain: `International%20GCSE/Mathematics%20A/2016/exam-materials/4MA1_1H_rms_20210604.pdf`. Jadi alamat harus disalin dari halaman daftar, bukan dihitung; satu awalan jalur tidak cukup untuk semua tahun.
- Pearson menandai di halaman daftar bahwa kertas terbaru bisa dibatasi untuk pusat terdaftar; semua alamat di bawah ini dijawab bebas tanpa login.

## Calon isi `pearson.json` (alamat saja)

Semua diperiksa dari komputer pengembang pada 6 Desember 2026 (`206`, `application/pdf`, tanpa pengalihan). Awalan sama: `https://qualifications.pearson.com/content/dam/pdf/International-GCSE/Mathematics-A/2016/Exam-materials/`.

| Isi | Nama berkas |
| --- | --- |
| Halaman daftar (Exam materials) | `https://qualifications.pearson.com/en/qualifications/edexcel-international-gcses/international-gcse-mathematics-a-2016.coursematerials.html#filterQuery=category:Pearson-UK:Category%2FExam-materials` |
| Soal Paper 1H, Juni 2024 | `4ma1-1h-que-20240517.pdf` |
| Mark scheme Paper 1H, Juni 2024 | `4ma1-1h-rms-20240822.pdf` |
| Soal Paper 2H, Juni 2024 | `4ma1-2h-que-20240604.pdf` |
| Mark scheme Paper 2H, Juni 2024 | `4ma1-2h-rms-20240822.pdf` |
| Mark scheme Paper 1HR, Juni 2025 | `4ma1-1hr-rms-20250821.pdf` |

Foundation tier (`1f`, `2f`) ada dengan pola yang sama; contoh soal `4ma1-1f-que-20240517.pdf` terbaca di daftar tetapi belum diperiksa lewat `curl`.

## Pertanyaan untuk pemilik (PDF gagal di `WebView`)

Spec 6.0 berkata: latihan dan tautan past paper dikerjakan di dalam sesi terkunci, **tanpa jalan keluar**. Hasil spike membuat tiga pilihan di spec 6.3 berbenturan dengan itu:

- **Chrome Custom Tabs atau penampil PDF luar**: membuka aplikasi lain di atas kunci; app tidak bisa menguncinya dan layar luar punya tombol, tautan, dan menu sendiri. Ini jalan keluar. Ditolak oleh 6.0.
- **`PdfRenderer` bawaan Android**: butuh berkas yang bisa dibaca acak (dekriptor berkas) berarti PDF harus diunduh dan ditulis lebih dulu; bertentangan dengan "app tidak menyimpan isi" dan dengan unduhan yang dimatikan. Tidak diuji di spike ini.
- **Penampil PDF di dalam `WebView` (pdf.js dalam aset app)**: tidak diuji. Memerlukan bytes PDF di memori; `fetch` dari halaman app ditolak karena Pearson tidak mengirim `Access-Control-Allow-Origin`, jadi harus lewat kode app (unduh ke memori), yang mengubah aturan "unduhan dimatikan" dan menambah pustaka besar ke app. Layak dinilai sendiri, bukan jalan pintas.

Pertanyaan:

1. **Apakah past paper tetap harus tampil di dalam sesi?** Rekomendasi Claude: **tunda tampilan PDF di dalam app**, dan di tahap 2 cukup menyimpan tautan halaman daftar Pearson (yang tampil dan jalan di `WebView`) serta memakai pengisian skor manual yang sudah ada. Pengguna melihat daftar di sesi, tetapi PDF sendiri tidak terbuka; ia membuka PDF di luar sesi (di luar kunci) lalu mengisi skor di app.
2. **Bila pemilik ingin PDF tampil di dalam sesi:** pilih satu. (a) pdf.js di dalam aset app dengan bytes di memori, hanya untuk awalan jalur resmi (bukan satu alamat persis, karena tanggal di nama berkas tidak bisa ditebak dan ejaan jalur berubah antar tahun); butuh perubahan gerbang yang sekarang hanya memeriksa host (`isSiteAllowed` memakai daftar domain), jadi aturan baru "host + awalan jalur + jenis `application/pdf`" harus ditambah, dengan uji. (b) Tautan keluar tanpa kunci hanya untuk Pearson: ditolak oleh 6.0, tidak direkomendasikan.
3. **Soal hukum/ketentuan:** apakah memuat PDF Pearson ke memori app cocok dengan ketentuan penggunaan Pearson? Belum diperiksa; tidak ada salinan isi yang disimpan di spike ini.

## Yang tidak bisa ditunjukkan spike ini

HP asli (WebView lebih lama, Android 8 dengan WebView 58 tidak diuji sama sekali di spike ini), perilaku halaman daftar bila Pearson mengubah markup, apakah Pearson menerapkan pembatasan negara atau pembatasan laju (beberapa permintaan `curl` pertama dari komputer pengembang kehabisan waktu lalu berhasil pada percobaan berikutnya, dan penyebabnya tidak diselidiki), dan pdf.js. Tidak ada yang masuk `docs/superpowers/uji-hp-asli.md`; bila pemilik memilih jalur pdf.js, uji HP asli perlu ditambahkan saat itu.

## Jalur yang dibangun (Task 10, 6 Desember 2026)

Pemilik memilih agar PDF tampil di dalam sesi. Yang dibangun adalah `PdfRenderer` bawaan Android, di layar sendiri di dalam `LockActivity` (`lock/PearsonScreen.kt`, dibuka dari layar Latihan). `WebGate` dan `BrowserScreen` tidak diubah. Tidak ada Custom Tabs, penampil luar, WebView, atau pdf.js.

- **Daftar tetap:** `app/src/main/assets/pearson.json` ikut di app dan tidak pernah diunduh. Sebuah alamat hanya diambil bila **sama persis** dengan satu entri daftar itu. Bentuknya juga harus resmi:
  - https;
  - host `qualifications.pearson.com`, tanpa port dan tanpa userinfo;
  - jalur di bawah `/content/dam/pdf/` yang berakhir `.pdf`;
  - tanpa query, fragment, `%`, atau `..`.
- **Unduhan:**
  - Hanya terjadi saat pengguna mengetuk satu past paper. "Coba lagi" berarti satu permintaan per ketukan, tanpa ulang otomatis.
  - Tanpa pengalihan, tanpa cookie, dengan User-Agent umum `BelajarYuk`.
  - Harus `200`, `application/pdf`, dan isi diawali `%PDF-`.
  - Paling besar 8 MiB, dihitung selama mengalir.
  - Keluar dari layar atau sesi berakhir membatalkannya.
- **Berkas sementara:** isi ditulis ke `cacheDir/pearson-tmp`, dibuka sebagai `ParcelFileDescriptor`, lalu berkasnya **langsung dihapus** selagi deskriptor tetap terbuka. Tidak ada berkas bernama yang tertinggal. Ruang dibebaskan saat dokumen ditutup (keluar dari layar atau sesi berakhir). Isi folder itu dibersihkan saat penampil pertama kali dipakai di tiap proses, untuk sisa dari proses yang mati di tengah jalan.
- **Tampilan:**
  - Halaman digambar satu per satu (`PdfRenderer` tidak aman dipakai bersamaan) menjadi gambar berlatar putih.
  - Paling banyak 4 gambar halaman disimpan di memori.
  - Gambar tidak bisa diketuk, jadi tidak ada tautan keluar.
  - Pemberitahuan hak cipta Pearson di halaman tetap terlihat, dengan baris "Sumber: Pearson Edexcel (tautan resmi)".
  - Belum ada zoom.
- **Skor:** diketik di luar sesi, di layar pelajaran, sebagai hasil latihan dengan sumber `manual` dan bab `pearson:<id>`.

Empat alamat dari tabel "Calon isi `pearson.json`" dipakai. Mark scheme Paper 1HR Juni 2025 tidak dipakai karena soalnya tidak ada di daftar (skor diketik per soal). Pada 6 Desember 2026, `curl -sI` terhadap masing-masing menjawab `HTTP/2 200`, `application/pdf`, tanpa `location`. Ukurannya:

| Berkas | Ukuran (byte) |
| --- | --- |
| `4ma1-1h-que-20240517.pdf` | 1314259 |
| `4ma1-1h-rms-20240822.pdf` | 578666 |
| `4ma1-2h-que-20240604.pdf` | 1020212 |
| `4ma1-2h-rms-20240822.pdf` | 658565 |
| `4ma1-1hr-rms-20250821.pdf` | 608018 |

Sebagian besar percobaan pertama diputus ("connection reset") dan berhasil pada percobaan berikutnya.
