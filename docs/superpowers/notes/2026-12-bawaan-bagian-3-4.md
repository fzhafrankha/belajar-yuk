# Bawaan dari bagian 3

Temuan review bagian 3 yang belum dikerjakan, per 2026-12-05. Tidak satu pun membuka kunci menurut review akhir. Sebagian besar dibaca dari kode dan belum diuji. Batas gerbang browser yang sudah diketahui ada di spec §4.3 dan di [hasil uji bagian 3](2026-12-uji-bagian3.md).

## Pendaftaran dan aturan alamat

- Tautan dengan `v=` atau `list=` ganda: yang pertama dipakai tanpa pemberitahuan.
- Belum ada tes tautan jahat untuk pendaftaran.
- Shorts yang ditempel sebagai `watch?v=` tidak bisa dibedakan dari video biasa.
- Playlist campuran otomatis (`RD…`) bisa didaftarkan, isinya bisa tidak ada habisnya.
- Halaman pada situs yang diizinkan diblokir bila alamatnya memuat `|`, `{`, `}`, `^`, aksen balik, atau `%` polos.
- `origin` di `playerHtml` tidak di-escape. Nilainya hanya dari app sendiri.
- Alamat IP serta `m.google.*` dan `images.google.*` bisa didaftarkan sebagai situs.
- Alamat ketikan berdomain non-Latin yang memakai port ditolak.
- Pengalihan ke `http` lewat meta-refresh atau JavaScript masih bisa memuat ulang terus. Yang ditutup hanya pengalihan dari server.

## Penyimpanan dan layar pengaturan

- Komentar KDoc `isStorable` lebih luas dari yang diperiksa, dan ada dua fungsi bernama `isStorable`.
- Belum ada tes `decodeSchedules` dengan `web` bertipe salah, dan belum ada tes `ScheduleChanges` untuk `web`.
- Editor tetap terbuka saat masa beku jadwal mulai (Simpan tetap ditolak).
- Dua entri bernama sama punya label hapus yang sama.
- Menambahkan ulang tautan dengan nama kosong menghapus nama lamanya.
- Teks tombol salin masih menyebut satu daftar, padahal menyalin app dan web. (Selesai di `3e204e6`: teksnya kini "Salin pengaturan dari jadwal:".)

## Browser

- Menu teks yang disorot mungkin bisa membuka app lain. Belum diuji.
- Pemeriksaan sematan YouTube mengabaikan `;` dan fragmen alamat.
- Halaman yang mengganti alamat lewat `pushState` dengan karakter di atas akan dikembalikan.
- Kata "Google" ditulis langsung di kode, tidak lewat berkas string.
- Pencarian Google lewat service worker mungkin ikut terblokir.
- Halaman pada koneksi lambat mungkin lebih lama tampak kosong, dan halaman pertama yang dihentikan bisa tampil putih.

## Pemutar

- Tinggi minimal 200 dp bisa terpotong di layar terbagi atau ukuran tampilan besar.
- Urutan pembersihan saat layar dibuang (`onRelease` dan `chrome.release`) perlu dirapikan, dan WebView bisa tertinggal bila tidak pernah sempat tampil.
- Skema alamat keluar belum dinormalkan, dan respons kosong dibuat di dua tempat.
- Sesudah video, tombol kembali menuju layar kunci, bukan halaman browser yang tadi.

## Dokumen

- [Uji HP asli](2026-12-uji-hp-asli.md) masih menyebut batas "sekitar 54 menit" dari penjaga lama.
- Spec menyebut pemutar tidak berkedip putih, padahal untuk pemutar belum diuji.
