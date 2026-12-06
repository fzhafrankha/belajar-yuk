# Cek silabus 8 bab latihan terhadap dokumen resmi

Dijalankan 6 Desember 2026. Hanya riset baca-saja: tidak ada kode, `chapters.json`, atau paket soal yang diubah. Catatan sebelumnya (kolom `syllabus` di `chapters.json`) menyebut dokumen resmi belum dibuka. Kali ini **kedua dokumen resmi berhasil dibuka dan dibaca teksnya**, jadi sebagian kolom itu sekarang bisa diganti dengan pernyataan yang benar-benar sudah dicek.

## Ringkasan

- **Merdeka:** teks resmi CP Matematika Fase E terbuka. Dua dari empat bab cocok persis (fungsi kuadrat, trigonometri). Dua bab bermasalah terhadap CP yang berlaku sekarang: **barisan-deret sudah dipindah ke Fase F**, dan **logaritma tidak disebut di CP Fase E** (hanya eksponen).
- **IGCSE:** PDF spesifikasi 4MA1 terbuka dan dibaca. Empat bab cocok dengan empat judul area isi spesifikasi. **9 dari 40 soal berisi materi yang di spesifikasi bertanda Higher saja** (satu di antaranya batas, satu lagi tidak tercantum sama sekali). Sisanya masuk isi Foundation.
- **Hak cipta:** 10 frasa soal dicari di web; tidak ada kecocokan kata demi kata (hasil ini lemah, lihat bagian 4).

## 1. Apa yang terjangkau

| Sumber | Hasil |
| --- | --- |
| `kurikulum.kemdikbud.go.id` (alamat lama yang gagal sebelumnya) | **Tetap tidak terjangkau** (nama host tidak ter-resolve). |
| `kurikulum.kemendikdasmen.go.id` (alamat baru Sistem Informasi Kurikulum Nasional) | **Terjangkau.** Tautan unduh di bagian Rujukan mengirim PDF (header `Content-Type` salah menyebut `text/html`, isinya `%PDF`). |
| `guru.kemendikdasmen.go.id/kurikulum/referensi-penerapan/capaian-pembelajaran/sd-sma/matematika/fase-e/` | Terjangkau, tetapi isinya hanya "Inspirasi ATP" (tiga berkas ATP: 2022, 2024, 2026), **bukan teks CP**. |
| SK BSKAP 046/H/KR/2025 (CP yang berlaku, 1.691 halaman) | **Dibuka dan dibaca.** Tautan: `https://kurikulum.kemendikdasmen.go.id/service/download.php?kategori=rujukan&id=119` |
| SK BSKAP 032/H/KR/2024 (CP sebelumnya, 2.042 halaman) | **Dibuka dan dibaca.** Tautan: `.../service/download.php?kategori=rujukan&id=99` |
| Spesifikasi Pearson 4MA1 (Issue 2, November 2017, 70 halaman) | **Dibuka dan dibaca.** Tautan dari halaman kualifikasi: `https://qualifications.pearson.com/content/dam/pdf/International%20GCSE/Mathematics%20A/2016/Specification%20and%20sample%20assessments/international-gcse-in-mathematics-spec-a.pdf` |

Cara baca: PDF diunduh ke folder sementara yang terpisah, teksnya diekstrak dengan PDFKit bawaan macOS (tanpa menjalankan isi PDF), lalu dibaca. Tidak ada data pribadi yang dikirim ke situs mana pun. Catatan: bagian `id=` pada tautan unduh adalah nomor urut internal situs dan bisa bergeser. SK 046 sendiri menyatakan SK 032/H/KR/2024 "dicabut dan dinyatakan tidak berlaku" (butir KETUJUH), ditetapkan di Jakarta 16 Juli 2025, berlaku sejak ditetapkan.

## 2. Merdeka: hasil cek per bab

CP berlaku = SK 046/H/KR/2025, bagian IV.1 "Capaian Pembelajaran Matematika". Fase E "umumnya untuk Kelas X SMA/MA/SMK/MAK/Program Paket C". Struktur 2025: elemen **5.1 Bilangan, 5.2 Aljabar dan Fungsi, 5.3 Geometri, 5.4 Analisis Data dan Peluang** (Fase E, halaman PDF 118 sampai 119).

| Bab | Elemen / sub-elemen di CP 2025 | Kutipan singkat | Hasil |
| --- | --- | --- | --- |
| `eksponen-logaritma` | Fase E, 5.1 Bilangan; 5.2 Aljabar dan Fungsi (persamaan eksponensial) | "Menggeneralisasi sifat-sifat bilangan berpangkat (termasuk bilangan pangkat pecahan)"; "persamaan eksponensial (berbasis/ bilangan pokok sama) dan fungsi eksponensial" | **Eksponen cocok. Logaritma tidak ada di CP Fase E.** Kata "logaritma" di seluruh bagian Matematika hanya muncul sebagai "fungsi logaritma" pada **Matematika Tingkat Lanjut, Fase F** (bagian IV.2). Di SK 2024 juga sama (hanya di Tingkat Lanjut). |
| `fungsi-kuadrat` | Fase E, 5.2 Aljabar dan Fungsi | "persamaan dan fungsi kuadrat (termasuk akar imajiner)" | **Cocok.** |
| `barisan-deret` | **Fase F**, 6.1 Bilangan (CP 2025) | "Menjelaskan barisan dan deret (aritmetika dan geometri), menerapkannya pada beragam masalah terutama masalah bunga tunggal dan majemuk, memodelkan pinjaman dan investasi ..." | **Tidak cocok dengan CP berlaku.** Di CP 2024 (sudah dicabut) barisan dan deret ada di **Fase E**, elemen Bilangan: "menerapkan barisan dan deret aritmetika dan geometri, termasuk masalah yang terkait bunga tunggal dan bunga majemuk". |
| `trigonometri` | Fase E, 5.3 Geometri | "Mengaplikasikan perbandingan trigonometri (sinus, cosinus, tangen) dari sudut lancip" (CP 2024: "menyelesaikan permasalahan segitiga siku-siku yang melibatkan perbandingan trigonometri dan aplikasinya") | **Cocok**, dan tepat di Fase E (bukan F). Fungsi trigonometri, aturan sinus/cosinus ada di Fase F. |

Catatan tambahan:

- Soal `eksponen-logaritma` q3, q7, q8 (tiga dari sepuluh) menguji logaritma, jadi di luar bunyi CP Fase E. Sisa soal (q1, q2, q5, q6, q9, q10) sesuai 5.1 dan 5.2. q4 (bentuk akar) dan soal Pythagoras di bab trigonometri adalah prasyarat Fase D ("bilangan berpangkat bulat dan akar", teorema Pythagoras), bukan salah, hanya bahan ulang.
- Logaritma tetap lazim diajarkan di kelas X lewat buku teks, jadi ini bukan kesalahan materi, tetapi klaim "sesuai CP Fase E" tidak boleh mencakup logaritma tanpa catatan. Teks CP itu sendiri bersifat umum; keputusan memakai logaritma ada pada penyusun ATP/buku, bukan pada teks CP.
- Bab yang belum ada di aplikasi untuk Fase E CP 2025: pertidaksamaan linear dua variabel, box plot / kuartil / diagram pencar / peluang (5.4). Itu celah cakupan, bukan ketidakcocokan.

## 3. IGCSE: hasil cek per bab

Spesifikasi: *Pearson Edexcel International GCSE in Mathematics (Specification A)*, kode 4MA1, Issue 2, November 2017. Enam area isi: 1 Numbers and the number system, 2 Equations, formulae and identities, 3 Sequences, functions and graphs, 4 Geometry and trigonometry, 5 Vectors and transformation geometry, 6 Statistics and probability. Spesifikasi tertulis dua tingkat (Foundation, halaman 9 sampai 26 dalam daftar isi; Higher, halaman 27 dan seterusnya). Isi Higher **mengandaikan isi Foundation** ("Questions will assume knowledge from the Foundation Tier subject content"). Penanda Higher saja: pada bagian Foundation, sub-bagian yang hanya untuk Higher diberi baris "Higher Tier only" (2.5, 3.2, 3.4, 5.1); pada bagian Higher, topik tanpa tambahan ditulis "See Foundation Tier" dan hanya tambahan Higher yang dirinci.

Hasil bab: `number` = area 1, `equations-formulae` = area 2, `geometry-trigonometry` = area 4, `statistics-probability` = area 6. Judul cocok persis. Area 3 dan 5 belum punya bab (celah cakupan).

### Soal yang ditandai (9 dari 40)

Acuan nomor adalah nomor butir spesifikasi (contoh 2.7B = area 2, butir 7, huruf B).

| Soal | Isi soal | Acuan spesifikasi | Penilaian |
| --- | --- | --- | --- |
| `number` q10 | batas atas luas persegi panjang (upper bound 8,45 x 5,25) | 1.8A Higher ("solve problems using upper and lower bounds"; Foundation 1.8C hanya "identify upper and lower bounds") | Higher, **batas** (hitung dengan batas, contoh resmi di Higher memakai luas persegi panjang) |
| `equations-formulae` q9 | `kx² + 6x + 3 = 0` punya satu akar kembar, cari k (diskriminan) | tidak ada butir diskriminan. Terdekat: 2.7B Higher (rumus kuadrat atau melengkapkan kuadrat) | **Di luar spesifikasi seperti tertulis**; paling jauh Higher |
| `equations-formulae` q10 | `2x² + 5x − 3 = 0`, jumlah akar | 2.2B dan 2.7A Higher (Foundation 2.2F dan 2.7A dibatasi ke `x² + bx + c`) | Higher saja (koefisien x² bukan 1) |
| `geometry-trigonometry` q8 | luas pada benda sebangun dengan rasio panjang 2 : 3 | 4.11A, 4.11B, 4.11C Higher (Foundation 4.11A hanya rasio panjang) | Higher saja |
| `geometry-trigonometry` q10 | aturan cosinus, sisi ketiga | 4.8C Higher | Higher saja |
| `statistics-probability` q4 | koin bias, tepat satu kepala dalam dua lemparan | 6.3A dan 6.3B Higher (diagram pohon, kejadian bebas) | Higher saja |
| `statistics-probability` q8 | dua kelereng tanpa pengembalian | 6.3C Higher (catatan: "Picking two balls out of a bag, one after the other, without replacement") | Higher saja |
| `statistics-probability` q9 | kepadatan frekuensi histogram | 6.1A Higher ("construct and interpret histograms", kelas tidak sama lebar) | Higher saja |
| `statistics-probability` q10 | rentang interkuartil | 6.2C Higher | Higher saja |

Per bab: `number` 1 dari 10, `equations-formulae` 2 dari 10, `geometry-trigonometry` 2 dari 10, `statistics-probability` 4 dari 10.

### Soal yang diperiksa dan tidak ditandai (catatan)

- `number` q7 (bunga majemuk) dan q8 (persen terbalik): Foundation 1.6G dan 1.6F, aman. q9 (bentuk baku) 1.9A, aman.
- `equations-formulae` q5 dan q8 (sistem dua persamaan linear): Foundation 2.6A, aman. q4 (`x² − 5x − 14 = 0`) Foundation 2.7A, aman.
- `geometry-trigonometry` q9 (sudut garis singgung dan tali busur): bisa dikerjakan dengan Foundation 4.6B (garis singgung tegak lurus jari-jari) dan segitiga sama kaki, tidak perlu teorema segmen berselang-seling (4.6C(v), Higher). Aman, asal pembahasan tidak diubah ke teorema itu.
- `statistics-probability` q6 (rata-rata gabungan dua kelas): tidak disebut sebagai butir sendiri di spesifikasi, masuk akal di bawah 6.2B (hitung rata-rata). `q7` (Venn dua himpunan) sesuai 6.3D; notasi `n(A)` (1.5C Higher) tidak dipakai di soal. Aman.
- `statistics-probability` q10: cara hitung kuartil untuk sembilan data (Q1 = 4,5; Q3 = 14) tidak ditentukan oleh spesifikasi; cocok dengan cara yang lazim di skema penilaian Pearson (posisi (n+1)/4), tetapi **belum dibandingkan dengan skema penilaian sungguhan**.

## 4. Kecocokan kata demi kata (hak cipta)

Sepuluh frasa dicari dengan tanda kutip lewat pencarian web: `number` q7, `equations-formulae` q8 dan q9, `geometry-trigonometry` q10, `statistics-probability` q6 dan q9, `barisan-deret` q9, `eksponen-logaritma` q9, `fungsi-kuadrat` q10, `trigonometri` q10.

**Hasil: tidak ada halaman yang memuat teks soal yang sama kata demi kata.** Yang muncul hanya soal sejenis dengan angka atau kalimat berbeda (soal kawat pagar, soal layang-layang 100 m sudut 30° yang umum di buku India, soal pena dan pensil).

Keterbatasan yang harus dibaca bersama hasil ini: mesin pencarian tidak menjamin pencocokan frasa persis, dan hanya 10 dari 80 soal dicari (12,5 persen). Ini bukti lemah, bukan jaminan. Soal bertema umum (layang-layang 100 m, kawat 60 m, pena dan pensil) memang mirip soal lama secara ide; ide dan angka umum tidak dilindungi, tetapi tidak ada pengecekan tambahan di luar pencarian ini.

## 5. Saran suntingan (belum dilakukan, pemilik yang memutuskan)

### Teks `syllabus` Merdeka

- `fungsi-kuadrat`, `trigonometri`: ganti "belum dicek ke dokumen resmi ..." menjadi pernyataan sudah dicek, contoh: "Capaian Pembelajaran Matematika Fase E, Kurikulum Merdeka, SK Kepala BSKAP 046/H/KR/2025, elemen Aljabar dan Fungsi (persamaan dan fungsi kuadrat). Dicek ke teks resmi pada 6 Desember 2026." Untuk trigonometri: elemen Geometri, "perbandingan trigonometri (sinus, cosinus, tangen) dari sudut lancip".
- `eksponen-logaritma`: "Fase E, elemen Bilangan (sifat bilangan berpangkat, termasuk pangkat pecahan) dan Aljabar dan Fungsi (persamaan dan fungsi eksponensial), SK 046/H/KR/2025. Logaritma tidak tercantum di CP Fase E (hanya fungsi logaritma di Matematika Tingkat Lanjut Fase F); bagian logaritma mengikuti lazimnya buku kelas X, bukan teks CP."
- `barisan-deret`: pilihan yang jujur: (a) tulis "Fase F (kelas XI sampai XII) menurut CP 2025; di CP 2024 yang sudah dicabut berada di Fase E", dan pertahankan `grade` 10 hanya bila aplikasi sengaja melayani siswa yang masih mengikuti CP 2024; atau (b) tandai bab sebagai materi di luar CP Fase E yang berlaku. Jangan menulis "Fase E" tanpa catatan.

### Teks `syllabus` IGCSE dan label tingkat

- Ganti kalimat "specification PDF itself was not opened" dengan: "Pearson Edexcel International GCSE Mathematics A (4MA1), spesifikasi Issue 2 (November 2017), dibuka dan dicek 6 Desember 2026. Bab cocok dengan area isi 1, 2, 4, dan 6. Area 3 (Sequences, functions and graphs) dan 5 (Vectors and transformation geometry) belum ada bab."
- Label tingkat: paket soal sekarang **campuran**. 31 dari 40 soal masuk isi Foundation (yang juga dicakup Higher); 9 hanya Higher (tabel di atas). Sebaiknya tulis di `syllabus` "campuran Foundation dan Higher (kertas 1H dan 2H); soal tertentu hanya untuk Higher", atau tambah kolom `tier` per soal (perubahan model data, keputusan pemilik). Jangan menjanjikan "cocok untuk Foundation".
- Untuk `equations-formulae` q9: pertimbangkan mengganti soal atau memindah topik diskriminan ke label "di luar 4MA1 (lazim di A-level)". Saya hanya mengamati bahwa butir diskriminan tidak ada di spesifikasi; saya tidak memeriksa Further Pure Mathematics.

## 6. Yang belum dicek

- Soal IGCSE hanya dicocokkan dengan **teks spesifikasi**, tidak dengan skema penilaian atau soal ujian sungguhan (jadi tingkat kesulitan 4MA1 sesungguhnya tidak dinilai).
- Kebenaran kunci jawaban dan pembahasan tidak diperiksa di sini (urusan alat `tools/latihan/verify_keys.py`, tidak dijalankan).
- ATP Fase E (2022, 2024, 2026) di `guru.kemendikdasmen.go.id` **tidak dibuka**. ATP itu yang menentukan urutan materi per semester; bisa saja menaruh logaritma di Fase E. Perlu dibuka bila klaim logaritma mau dipertahankan.
- Buku teks Kemendikdasmen kelas X belum dibuka.
- Hanya 10 dari 80 soal dicari untuk kecocokan teks; tidak ada pencarian gambar atau pencarian di basis data soal berbayar.
- Matematika Tingkat Lanjut Fase E: tidak dibaca rinci selain pencarian kata "logaritma".
- Penggunaan PDF Pearson di dalam aplikasi (lisensi isi) tidak dibahas di sini; lihat catatan spike PDF Pearson.
