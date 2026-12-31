# Grafik fungsi di catatan: desain

Status: disetujui pengguna pada 2026-12-31, dengan tambahan: AI harus bisa membuat grafik bila perlu (bagian "AI membuat grafik"). Sudah dikerjakan menurut rencana `docs/superpowers/plans/2026-12-31-grafik-fungsi-di-catatan.md`.

## Maksud

Murid menaruh grafik `y = f(x)` di kanvas catatan, di samping teks, rumus, dan foto papan. Alasannya: Belajar Yuk! dipakai untuk belajar, kanvas sudah bisa menampilkan rumus, dan murid matematika perlu melihat bentuk kurva dari rumus yang ia catat, tanpa membuka app lain.

## Tujuan

- Blok baru `GRAPH`: satu blok menampilkan sampai tiga fungsi sekaligus (satu per baris), dengan sumbu, angka skala, dan kurva.
- Rumus ditulis seperti di buku: `x^2 - 4`, `2x+1`, `sin(x)`, `sqrt(x)`, `ln(x)`, `1/x`. Awalan `y=` boleh ada.
- Berjalan tanpa internet, ikut sinkron, undo, dan mode kunci seperti blok lain.
- Analisis foto papan (AI) membuat blok grafik sendiri bila papan memuat grafik fungsi, jadi murid tidak perlu mengetik ulang.

## Bukan tujuan

- Diagram batang, pie, dan grafik dari tabel data.
- Grafik 3D, persamaan implisit (`x^2+y^2=1`), dan kurva parametrik.
- Menggeser atau memperbesar isi grafik dengan gestur di dalam blok. Gestur itu bertabrakan dengan geser dan zoom kanvas; rentang diatur lewat kolom.
- Menghitung titik potong atau turunan.

## Pendekatan

Tiga pendekatan dipertimbangkan.

- A: penghitung buatan sendiri di `:core`. Tanpa dependensi baru.
- B: blok `GRAPH` dengan penghitung dari pustaka. Dipilih oleh pengguna.
- C: grafik dirender sekali menjadi gambar. Tidak bisa diedit dan menambah ukuran sinkron.

Dipilih B dengan pustaka **exp4j 0.4.8** (Apache License 2.0, kompatibel dengan GPL-3.0-only; tersedia di Maven Central). Penggambaran tetap di Compose Canvas.

## Rancangan

**Data.** `BlockKind.GRAPH`. Kolom `text` berisi rumus, satu per baris, paling banyak 3 baris dan `NOTE_GRAPH_MAX_CHARS` karakter. Rentang tampilan disimpan di `points` sebagai `[xMin, xMax, yMin, yMax]`; kosong berarti x dari -10 sampai 10 dan y mengikuti nilai kurva. Dengan begitu `Block` tidak berubah bentuk dan penggabungan per blok (`updatedAt`, tombstone) berlaku tanpa kode baru.

**Penghitung (`:core`, Kotlin murni, bisa diuji di JVM).** Fungsi `graphFunction(line)` menyiapkan teks lalu menyerahkannya ke exp4j:
- huruf kecil, buang awalan `y=` dan spasi;
- koma desimal menjadi titik (`0,5x` jadi `0.5x`), karena pengguna menulis desimal dengan koma;
- `ln` (alami) menjadi `log` milik exp4j dan `log` (basis 10, seperti di buku sekolah) menjadi `log10`, dikerjakan pada token sehingga `log10` dan `log2` tetap dikenal; `π` menjadi `pi`;
- perkalian tersirat: `2x`, `2(x+1)`, `)(`, `x(`, `3sin(x)` menjadi `2*x` dan seterusnya;
- hasilnya `Result.Ok(fungsi)` atau `Result.Err` untuk rumus yang tidak dikenal.

Fungsi `sampleGraph(fungsi, xMin, xMax, titik)` mengembalikan nilai y per x. Nilai `NaN` atau tak hingga (misalnya `1/x` di 0, `sqrt` dari bilangan negatif) memutus garis dan tidak digambar. Jumlah titik dibatasi `NOTE_GRAPH_SAMPLES`. Exp4j hanya mengevaluasi ekspresi, tidak menjalankan kode.

**Penggambaran (`app`).** Fungsi `drawGraph` di samping `MathDraw.kt`: sumbu x dan y pada nol bila terlihat, garis skala dengan langkah "bulat" (1, 2, 5, 10...), angka skala berhuruf kecil, kurva dengan warna aksen untuk fungsi pertama dan langkah abu-abu pada ramp untuk dua lainnya (tanpa warna baru). Rumus yang tidak dikenal menampilkan teks "Rumus tidak dikenali" di dalam blok, bukan kosong.

**Penyuntingan.** Tombol "Grafik" di bilah alat kanvas menambah blok dengan `x^2`. Mengetuk blok membuka editor kecil: kolom rumus (satu per baris) serta kolom "x dari" dan "x sampai". Aturan yang sama dengan blok teks dipakai untuk ukuran, pindah, hapus, dan undo.

**Mode kunci.** Layar catatan di dalam kunci menampilkan grafik dan boleh mengeditnya, sama seperti blok teks. Tidak ada tautan atau pilihan teks, jadi `LockIsolationTest` tetap berlaku tanpa pengecualian.

**Server dan kompatibilitas.** Repo backend menerima `'graph'` di `BLOCK_KINDS` (`src/sync.ts`), dan batas `points` yang ada sudah cukup. Saat ini satu blok dengan jenis yang tidak dikenal membuat seluruh catatan gagal dibaca (`NoteJson.decodeBlock`). Aturan baru: blok dengan jenis tidak dikenal dilewati saat dimuat dan catatannya tetap terbuka. Salinan di server tidak terhapus, karena penggabungan server tidak menghapus blok yang tidak dikirim. Blok itu tidak ditampilkan. Satu-satunya rilis publik (`v0.1.0`) tidak memuat catatan, jadi risiko dengan app lama kecil, tetapi aturan ini tetap dipasang.

**AI membuat grafik.** Pembacaan foto papan (server) boleh mengembalikan grafik, hanya bila papan menggambar grafik fungsi dengan rumus yang terbaca, atau jelas meminta menggambarnya (mis. "Gambar grafik y = x² − 4"). Persamaan biasa tetap menjadi teks LaTeX. Bentuk balasan: item mendapat kolom opsional `graph`, yaitu `{"functions": ["x^2-4"], "range": [xMin, xMax] | null}`.
- Server (`src/llm.ts`): prompt menjelaskan kapan `graph` dipakai dan menuliskan rumus dalam ASCII yang sama dengan yang dibaca penghitung (`x^2-4`, `sin(x)`, `sqrt(x)`, `ln(x)`, `pi`); contoh balasan di prompt ditambah satu grafik. Parser membersihkan `graph`: paling banyak 3 rumus berupa teks, tiap rumus dipotong pada batas karakter, `range` hanya dua angka terbatas dengan xMin < xMax, selebihnya dibuang tanpa menggagalkan seluruh balasan.
- Klien: `ScanItem` mendapat `graph: ScanGraph?`. `noteFromScan` membuat blok `GRAPH` (rumus per baris di `text`, rentang di `points`) setelah teks keterangan item. Rumus yang ditolak `graphFunction` tidak membuat blok grafik; rumusnya tetap tampil sebagai teks supaya isinya tidak hilang. Item dengan `graph` tidak ikut memotong gambar dari `box`, karena kurvanya digambar ulang.
- Bila kurva tergambar tanpa rumus yang terbaca, AI tidak mengarang rumus: item itu tetap gambar potongan (`box`) seperti sekarang.

**Konfigurasi.** Semua angka baru masuk `CoreConfig`: `NOTE_GRAPH_MAX_LINES = 3`, `NOTE_GRAPH_MAX_CHARS`, `NOTE_GRAPH_SAMPLES`, `NOTE_GRAPH_SIZE`, rentang bawaan. Teks antarmuka dalam dua bahasa (Indonesia dan Inggris).

**Lisensi.** `licenses/exp4j-LICENSE.txt` ditambahkan dan disebut di README, seperti JLaTeXMath.

## Pengujian

- `:core`: penyiapan rumus (koma, `ln`, perkalian tersirat, `y=`), rumus salah, `NaN` dan tak hingga memutus garis, batas baris dan karakter, rentang di `points`.
- `Notes`: serialisasi, penggabungan, dan undo blok `GRAPH`; blok berjenis tidak dikenal dilewati tanpa menggagalkan catatan.
- Backend: `'graph'` diterima, jenis lain yang tidak dikenal tetap ditolak, tes yang ada lulus; parser `graph` (valid, lebih dari 3 rumus, bukan teks, rentang rusak, tanpa `graph`); `LLM_FAKE` mengembalikan satu grafik untuk tes e2e.
- Klien: `noteFromScan` dengan `graph` menghasilkan blok `GRAPH`; rumus ditolak menjadi teks; item dengan `graph` tidak memotong gambar.
- DeepSeek asli: foto papan sintetis berisi parabola `y = x² − 4` dan papan persamaan biasa. Yang pertama harus mengembalikan `graph`, yang kedua tidak.
- `LockIsolationTest` dan gerbang penuh (`:core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`).
- Emulator `BelajarYuk_API_35`: tambah grafik, ubah rumus dan rentang, `1/x`, rumus salah, undo, di dalam sesi terkunci.
- Belum bisa diuji: HP asli (ditambahkan ke `uji-hp-asli.md` sebagai baris `belum`).

## Keputusan saya (bisa diubah)

- Sampai tiga fungsi per blok, supaya dua kurva bisa dibandingkan.
- Rentang di `points`, bukan kolom baru, supaya format dan server hampir tidak berubah.
- Tanpa gestur geser atau zoom di dalam blok.
- AI hanya membuat grafik dari foto papan yang memuatnya; tidak ada tombol "buatkan grafik" di editor (tidak ada fitur obrolan AI di app).

## Dokumen yang ikut diperbarui

`docs/gambaran-produk-dan-arsitektur.md`: fitur Catatan, model blok, dan daftar frame Figma baru (blok grafik di kanvas, editor grafik, rumus salah, blok tidak didukung).
