# Bawaan dari bagian 5

Yang ditinggalkan bagian 5 (suara belajar), per 2026-12-05. Butir bertanda "(kode)" hanya dibaca dari kode dan belum diuji. Hasil uji emulator dan daftar uji HP asli ada di [hasil uji bagian 5](2026-12-uji-bagian5.md). Keputusan **(usul)** ada di [spec tahap 1](../specs/2026-12-03-belajar-yuk-android-tahap1-design.md) §4.6.

## Dua syarat sebelum `ambience.json` diisi

1. **Putar alamat rilis tiap file di emulator: sudah** (5 Desember 2026, [rincian](2026-12-uji-bagian5.md#uji-tiga-rekaman-ogg-dari-rilis-ambience-v1-5-desember-2026)). Ketiga file Ogg dari rilis `ambience-v1` jalan di emulator Android 15 dan Android 8. Waktu itu batas putaran dilewati oleh `rain` (keduanya) dan `forest` (Android 15 saja); uji cache sehari kemudian juga melewatkan `forest` di Android 8 dan `cafe` di Android 15. Putaran `cafe` di Android 8 belum diuji. "Jalan" artinya trek audio terus memakai frame, bukan bahwa suaranya terdengar. Item Ogg uji yang dulu dijawab HTTP 416 lalu 429 tetap belum diketahui sebabnya.
2. **Ambience diunduh lagi selama diputar**: untuk `rain` di Android 15 kira-kira 1,1 sampai 1,3 MB per menit sesudah muatan awal sekitar 4,3 MB, dihitung dari 1,4 sampai 1,6 juta byte tiap putaran 73 detik (WAV uji dulu sekitar 11 MB per menit). Pemilik memilih cache: sudah dibuat dan diuji di emulator (6 Desember 2026, [hasil](2026-12-uji-bagian5.md#uji-cache-ambience-6-desember-2026)). Sesudah berkas lengkap tersimpan, putaran dan sesi berikutnya tidak menambah byte yang berarti.

## Rekaman ambience

- Tiga rekaman CC0 1.0 (`rain.ogg`, `forest.ogg`, `cafe.ogg`) ada di rilis GitHub `ambience-v1`, dan `ambience.json` diisi dengan alamatnya. Salinan lokal dan `SOURCES.md` ada di `.superpowers/ambience-b5/` (di luar git); menghapus folder `.superpowers/` menghilangkannya.
- Pemilik menyetujui unggah pada 5 Desember 2026 sesudah diminta mendengarnya dulu; uji emulator tidak mendengarkan apa pun. Isi, keras pelan, dan bunyi di sambungan putaran perlu didengar di HP asli.
- Sumbernya: hujan dari [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Light_Rain_Distant_Thunder_July_5th_2016.wav), hutan dari [freesound 385280](https://freesound.org/people/bajko/sounds/385280/), kafe dari [freesound 370973](https://freesound.org/people/waweee/sounds/370973/). Lisensi hujan (CC0 1.0) diperiksa di Commons dan freesound; hutan dan kafe tercatat CC0 1.0 di Openverse. Yang diunduh untuk hutan dan kafe adalah pratinjau MP3, lalu diubah ke Ogg.

## Cache ambience, yang masih terbuka

- Unduhan pertama 1,1 sampai 2,1 kali ukuran berkas di emulator. Dugaan dari membaca sumber media3, belum diukur: pembaca Ogg melompat ke akhir berkas untuk mencari durasi, sehingga sambungan ditutup dan dibuka lagi dan byte yang sedang di jalan terbuang.
- Berkas yang sudah tersimpan penuh tidak pernah diminta lagi. Rekaman yang diganti harus terbit dengan alamat baru (tag rilis atau nama berkas baru); mengganti berkas di alamat yang sama tidak sampai ke HP yang sudah menyimpannya, dan salinan yang baru sebagian bisa tercampur. (kode)
- Satu underrun sekitar seperempat detik pada pemutaran pertama `cafe` di Android 15; tidak terulang, sebabnya tidak diperiksa.
- Belum diuji: rekaman terunduh sebagian lalu internet putus, cache penuh (batas 20 MB), dan sistem menghapus cache.
- Salinan dibuang pada galat apa pun selain jaringan putus atau habis waktu, jadi jawaban galat server di tengah unduhan juga membuang bagian yang sudah tersimpan. (kode)
- Salinan rusak yang tidak menimbulkan galat pemutar tetap dipakai. (kode)
- Indeks cache ada di folder database app, bukan di `cacheDir`; yang dihapus oleh "hapus cache" hanya rekamannya. (kode)
- Cache yang tidak bisa dibuka tidak diberi tahu ke pengguna; ambience di-stream seperti sebelumnya, dan dicoba dibuka lagi saat pemutar ambience berikutnya dibuat. (kode)

## Belum terbukti di HP asli

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

- Tidak ada satu pun yang diuji di HP asli: suara terdengar, layar mati, Doze, batas baterai pabrikan, panggilan, earphone, dan Bluetooth.
- Bunyi pergantian fase dari bagian 4 juga belum.
- Volume sesudah panggilan di Android 8 hanya diuji di emulator, untuk file. Jeda tulis ulang 500 ms dipilih, bukan diukur, dan ambience tidak diuji ulang.
- Sisa risiko di Android 8, disimpulkan dan tidak diukur: suara bisa penuh sampai sekitar 500 ms sesudah tiap panggilan. Bila pemulihan sistem datang lebih lambat dari itu, suara tetap penuh sampai slider digeser atau Jeda lalu Putar diketuk.

## Tidak diperbaiki, perlu diketahui pemilik

- Halaman situs yang diizinkan bisa berbunyi menimpa suara belajar. (kode)
- `LinkageError` saat membuat pemutar akan menjatuhkan proses kunci; yang ditangkap di batas `Sound` dan `LockService` hanya `RuntimeException`. (kode)
- `ExoPlayer.release()` bisa menahan main thread sebentar, sampai sekitar 1 detik. (kode)
- Android 17 dan review Google Play untuk audio di service `specialUse` belum diperiksa.

## Pemutar dan pemilik suara

- `heartbeat` tidak memanggil `checkSound` lagi sesudah `sync` di dalamnya, jadi sesi berikutnya bisa sebentar mewarisi suara. (kode)
- Tanpa sesi tersimpan, noise bisa tampil sedang diputar padahal tidak ada yang berbunyi. (kode)
- `cycleRepeat` memakai nilai ulang di memori, bukan membaca penyimpanan dulu. (kode)
- `NoisePlayer.play()` sesudah `release()` akan memegang wake lock tanpa pemilik. `Sound` tidak memanggilnya sesudah dilepas; penjagaan di `NoisePlayer` sendiri tidak ada. (kode)
- Tiap jeda noise bisa memunculkan `IllegalStateException` yang ditangkap di main thread, dan nama `Run.interrupt` mirip `Thread.interrupt`. (kode)
- Penghentian noise tertunda diulang paling banyak 5 kali selama thread hidup. Kasus thread yang terlambat dijadwalkan tidak bisa dipaksa dalam uji. (kode)

## Panel suara di layar kunci

- "Diputar: nama file" tetap tampil saat dijeda atau sesudah file tidak bisa dibuka.
- Keterangan masalah satu sumber tetap tampil sesudah sumber lain dimulai; keterangan ambience gagal hilang baru sesudah ambience diputar lagi.
- Bila pembuatan `Sound` gagal, panel tampil biasa tetapi tombolnya diam, tanpa pesan. (kode)
- Menggeser slider memanggil pemilik suara di tiap gerakan. (kode)
- Panel lama punya jendela sekitar 1 detik untuk membuat `Sound` milik sesi berikutnya. (kode)
- `SectionTitle` di panel menduplikasi yang sudah dipakai bersama. (kode)
- File yang sedang diputar tetap berbunyi dari sisa yang sudah dibaca walau berkasnya dihapus.

## Layar "Suara belajar" (pilih file)

- "Remove" tetap aktif saat tombol pemilih nonaktif. Belum diputuskan apakah itu yang diinginkan.
- Nama bisa berupa id dokumen mentah, dan label "Remove" bisa sama persis. (kode)
- Hasil pemilih yang dibuang, atau HP tanpa pemilih sistem, tidak diberi pesan. (kode)
- Pengambilan ulang izin baca yang gagal tidak memberi tahu apa pun. (kode)
- Folder dibaca isinya setiap layar dibuka lagi, hanya untuk memeriksa masih bisa dibaca. (kode)
- Baris file dan folder memakai ulang komponen dari editor situs; bila keduanya mulai berbeda, komponennya perlu dipisah. (kode)

## Data ambience dan manifest

- Parser berhenti di salah tipe pertama, jadi tidak melaporkan semua masalah. (kode)
- JSON yang bersarang sangat dalam hanya tertangkap oleh `ambienceOrEmpty`. (kode)
- Alamat dengan bagian pengguna (`user@host`) atau port aneh diterima. (kode)
- Pembacaan aset yang gagal di-cache selama proses hidup. (kode)
- `ManifestTest` hanya memeriksa daftar yang dilarang, bukan daftar izin yang diharapkan.

## Celah tes

- Tidak ada tes `LOSS` langsung dari keadaan sedang diputar.
- Tidak ada tes nilai bawaan volume ambience dan noise.
- Urutan "buang duplikat sebelum memotong" daftar pilihan tidak dikunci tes.
- Volume tersimpan berupa angka `Long` yang sangat besar terpotong sebelum dibatasi ke 0-100. (kode)
- `add()` di layar pilih file belum punya tes.
