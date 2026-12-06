# Hasil uji Tahap 2 bagian 1 (nilai, target, dashboard, perkiraan SAS) di emulator

Dijalankan 6 Desember 2026 di cabang `tahap2-bagian1` (belum digabung), kode pada `3487779`. **Semua hasil berasal dari emulator tanpa layar** (`BelajarYuk_API_35` Android 15 dan `BelajarYuk_API_26` Android 8, satu per satu). **Tidak ada uji di HP asli.** Kode produk dan tes tidak diubah. Rencana: [rencana tahap 2 bagian 1](../plans/2026-12-06-belajar-yuk-tahap2-bagian1-nilai-dashboard.md).

## Kesimpulan

- Alur utama berjalan di kedua emulator: tambah pelajaran (Kurikulum Merdeka dan Edexcel IGCSE), isi target, masukkan nilai, perkiraan baru muncul di nilai ke-3, nilai SAS atau ujian akhir menggantikan perkiraan dengan hasil nyata, detail pelajaran, hapus nilai dengan konfirmasi, tema gelap dan terang, bahasa Indonesia dan Inggris, tutup-buka app. Tidak ada crash dan tidak ada teks yang terpotong yang saya lihat.
- Tidak ada temuan berat. Ada beberapa temuan kecil sampai sedang soal tampilan dan konsistensi (di bawah).
- Layar kunci tidak menyentuh data nilai: `grep -rn "scores\|courses\|forecast\|Dashboard"` pada folder `lock/` tidak menemukan apa pun.
- Jumlah baris di tabel: 21 LULUS, 0 GAGAL, 4 TIDAK DIUJI.

## Tes dan build (`--rerun-tasks`)

`./gradlew --max-workers=2 --rerun-tasks :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`: **BUILD SUCCESSFUL**.

- 372 tes unit, 0 gagal, 0 dilewati: 154 di `core` dan 218 di `app`. Sebelum bagian ini: 280 tes (134 `core`, 146 `app`).
- Lint: 0 error, 33 peringatan (sebelum bagian ini 30). Jenisnya: `UseKtx` 21, `PluralsCandidate` 4, `MutableCollectionMutableState` 4, dan masing-masing satu `OldTargetApi`, `MissingApplicationIcon`, `DataExtractionRules`, `ApplySharedPref`. Tiga peringatan tambahan tidak dirunut ke berkasnya.
- Tes perangkat (`connectedDebugAndroidTest`) tidak dijalankan.

## Cara menjalankan

Emulator dijalankan tanpa jendela dan tanpa suara (`-no-window -no-audio -no-snapshot-save -no-boot-anim`), satu per satu, dan semua perintah `adb` dialamatkan ke serial emulator. APK debug dipasang lalu app dibuka lewat `adb`. Teks layar dibaca dengan `uiautomator dump`, tangkapan layar dengan `screencap` (tidak di-commit). Tema diganti dengan `cmd uimode night`, rotasi dengan `settings put system user_rotation`. Jam dan zona waktu emulator tidak diubah (tanggal di emulator 6 Desember 2026, jadi semua nilai bertanggal hari itu). Bahasa diganti lewat pengaturan di dalam app, bukan bahasa sistem. Izin app tidak diberikan (banner "Izin wajib belum lengkap" tetap tampil), karena bagian ini tidak memakai kunci. Tidak ada akun, lisensi, atau unduhan.

## Uji jalan

| # | Uji | API | Hasil | Bukti |
| --- | --- | --- | --- | --- |
| 1 | Beranda kosong | 35 | **LULUS** | Judul "Pelajaran", teks ajakan, tombol "Tambah pelajaran" |
| 2 | Tambah pelajaran, pilih Kurikulum Merdeka, daftar pelajaran | 35 | **LULUS** | Daftar 12 pelajaran dengan kotak centang; Matematika dan Fisika dicentang |
| 3 | Dua pelajaran sekaligus langsung masuk ke Beranda; satu pelajaran membuka formulir "Ubah pelajaran" | 35, 26 | **LULUS** | Dua kartu (Fisika, Matematika) tanpa formulir; satu pelajaran membuka formulirnya |
| 4 | Target angka (80) untuk Fisika | 35 | **LULUS** | Detail menulis "target 80" |
| 5 | Edexcel IGCSE (Chemistry) dengan target nilai huruf 8 | 35 | **LULUS** | Pilihan 9 sampai 1; detail menulis "target 8" |
| 6 | Tombol "Simpan nilai" mati sampai nilai dipilih | 35 | **LULUS** | Tombol abu-abu tanpa nilai |
| 7 | Dua nilai: tidak ada perkiraan | 35 | **LULUS** | Kartu dan detail menulis "baru 2 nilai", tanpa "Perkiraan" |
| 8 | Nilai ke-3: perkiraan muncul | 35, 26 | **LULUS** | Chemistry "Perkiraan: 7 (5–9)", "target 8 · kurang 1"; Fisika "72 (67–78)"; Matematika di Android 8 "66 (52–80)". Grafik menampilkan garis perkiraan putus-putus dan pita rentang |
| 9 | Nilai SAS atau ujian akhir menggantikan perkiraan; hijau hanya bila mencapai target | 35, 26 | **LULUS** | Chemistry ujian akhir 9: "Hasil: 9", "target 8 · tercapai" (hijau). Fisika SAS 78,5: "Hasil: 79", "kurang 2" (abu-abu). Matematika SAS 85 di Android 8: "tercapai" (hijau) |
| 10 | Ringkasan Beranda | 35, 26 | **LULUS** | "1 dari 2 pelajaran diperkirakan mencapai target" (pelajaran tanpa nilai tidak dihitung), "Rata-rata kenaikan sejak awal periode: +19,3" di Android 15; "0 dari 1 ...", "+12,0" di Android 8 (nilai 60 menjadi 72) |
| 11 | Detail pelajaran | 35, 26 | **LULUS** | Grafik, jam belajar per minggu (lima batang, label "Minggu lalu" dan "Minggu ini"), "Penguasaan bab" ("Belum ada hasil latihan."), daftar nilai |
| 12 | Ketuk baris nilai membuka layar hapus; konfirmasi; batal; hapus | 35, 26 | **LULUS** | Dialog "Hapus nilai ini?". Batal: ketiga nilai tetap. Hapus: nilai 75 hilang (Android 15), SAS 85 hilang dan detail kembali ke perkiraan (Android 8) |
| 13 | Ubah nama menjadi nama pelajaran yang sudah ada | 35 | **LULUS** | Kolom merah "Nama ini sudah dipakai pelajaran lain."; tombol Simpan mati |
| 14 | Nilai bertanggal di luar periode | 35 | **LULUS** | Periode Matematika dimulai 20 Des 2026: "Tanggal harus di dalam periode pelajaran.", Simpan mati. Pemilih tanggal pada pelajaran biasa tidak membolehkan tanggal sebelum awal periode atau sesudah hari ini (hari-hari itu abu-abu) |
| 15 | Periode dimulai di masa depan: pemilih tanggal tidak crash, Simpan mati dengan pesan | 35 | **LULUS** | Semua hari tampak abu-abu, tetapi tanggal 20 Des masih bisa dipilih; sesudahnya "Tanggal tidak boleh di masa depan." dan Simpan mati. Tidak ada crash (lihat temuan 3) |
| 16 | Pindah bahasa Inggris lewat Pengaturan, lalu kembali ke Indonesia | 35 | **LULUS** | Teks Beranda dan detail ikut berganti ("short by 2", "Result: 79", "Scores so far", "Add score"); kembali ke Indonesia menampilkan teks Indonesia |
| 17 | Tema gelap | 35 | **LULUS** | Beranda, detail, dan grafik terbaca (formulir dalam tema gelap tidak saya lihat); hijau "tercapai" dan garis target tampak jelas |
| 18 | Tema terang | 35, 26 | **LULUS** | Semua tangkapan layar lain |
| 19 | Rotasi ke landscape dan kembali | 35, 26 | **LULUS** | Detail tetap tampil, tidak crash, data tetap. Di landscape grafik memenuhi tinggi layar sehingga sumbu tanggal baru terlihat sesudah digulir (lihat temuan 8) |
| 20 | Tutup paksa app (hanya paket ini) lalu buka lagi | 35, 26 | **LULUS** | Pelajaran, nilai, target, dan pilihan bahasa tetap sama |
| 21 | Jalur pendek di Android 8: tambah pelajaran, tiga nilai, SAS, detail, hapus, rotasi, buka ulang | 26 | **LULUS** | Sama dengan Android 15, selain temuan 7 |
| 22 | Bahasa Inggris dan tema gelap di Android 8 | 26 | **TIDAK DIUJI** | Jalur pendek tidak memuatnya |
| 23 | Ubah bahasa sistem HP (bukan bahasa app) | 35 | **TIDAK DIUJI** | Hanya bahasa app yang diganti; pemilih tanggal tetap memakai bahasa sistem (temuan 1) |
| 24 | Dua pelajaran dengan nilai di tanggal berbeda (garis naik pada grafik penuh) | 35, 26 | **TIDAK DIUJI** | Semua nilai uji bertanggal hari yang sama karena jam emulator tidak diubah; pemilih tanggal hanya membolehkan hari ini |
| 25 | Nama pelajaran panjang, banyak pelajaran, jam belajar lebih dari 0 | 35, 26 | **TIDAK DIUJI** | Tidak dicoba; jam belajar selalu 0 jam |

## Yang tidak bisa ditunjukkan emulator

Kontras grafik dan teks di layar nyata (kecerahan, sudut pandang), ukuran huruf sistem terbesar, ucapan TalkBack untuk kartu, ringkasan grafik, dan baris nilai (hanya teks `content-desc` yang terbaca lewat dump), rasa sentuhan dan ukuran target ketuk di jari, serta kelancaran Beranda dengan banyak pelajaran selama penyegaran tiap detik. Semuanya ada di bagian "Tahap 2: nilai dan dashboard" di [daftar gabungan uji HP asli](../uji-hp-asli.md).

## Temuan

Tidak ada yang diperbaiki; kode produk tidak diubah. Urut dari yang paling berat.

| # | Tingkat | Temuan |
| --- | --- | --- |
| 1 | Sedang | **Pemilih tanggal tidak mengikuti bahasa dan warna app.** Dengan app berbahasa Indonesia dan sistem berbahasa Inggris, judul pemilih tertulis "Sun, Dec 6" dan label hari di daftar "01 December 2026" (bahasa Inggris), sedangkan judul bulan, huruf hari, dan tombol "BATAL"/"OKE" berbahasa Indonesia. Kepala dan tombolnya hijau kebiruan, bukan biru indigo palet app. Campuran bahasa seperti ini juga berarti pembaca layar bisa membacakan dua bahasa |
| 2 | Rendah | **Format angka tidak seragam.** Dalam bahasa Indonesia nilai desimal tertulis dengan titik di daftar nilai, grafik, dan ringkasan layar ("78.5"), sedangkan petunjuk kolom ("misalnya 85,5") dan "Rata-rata kenaikan ... +19,3" memakai koma. Hasil dibulatkan ("78.5" menjadi "Hasil: 79"), sehingga "nilai terakhir 78.5" dan "Hasil: 79" muncul bersama di ringkasan layar |
| 3 | Rendah | **Pemilih tanggal untuk pelajaran yang periodenya baru dimulai.** Semua hari tampak abu-abu (tidak bisa dipilih), tetapi hari awal periode (20 Des) tetap bisa diketuk dan diterima, lalu ditolak dengan pesan "Tanggal tidak boleh di masa depan." Tidak crash dan Simpan mati, jadi hasilnya benar, hanya tampilannya membingungkan |
| 4 | Rendah | **Garis target tidak putus-putus di Android 8.** Di Android 15 garis target dan garis perkiraan putus-putus; di Android 8 keduanya garis penuh berwarna sama, jadi sulit dibedakan. Kode memang memakai `PathEffect.dashPathEffect`. Belum diketahui apakah ini soal emulator Android 8 atau soal app |
| 5 | Rendah | **Label nilai terakhir menimpa garis target.** Di Android 8 landscape angka "72" tertimpa garis target; di Android 15 angka perkiraan "7" menempel pada garis target. Tidak terpotong, tetapi sulit dibaca |
| 6 | Rendah | **Teks bahasa Inggris untuk pelajaran tanpa nilai** terbaca "only 0 scores so far" (kartu dan pembaca layar). Bahasa Indonesia ("baru 0 nilai") wajar |
| 7 | Rendah | **Layar hapus nilai.** Dialog hanya bertanya "Hapus nilai ini?" tanpa menyebut nilai mana. Baris nilai di layar "Tambah nilai" membungkus tanggal ("6 Des" lalu "2026" di baris berikutnya) pada layar 1080 piksel. Chip "SAS (akhir semester)" sendirian di baris ketiga |
| 8 | Rendah | **Ruang kosong pada tampilan.** Grafik detail menyisakan sekitar seperempat tingginya kosong di bawah garis bantu terbawah. Kartu pelajaran tanpa nilai menyisakan celah kosong tempat grafik mini seharusnya berada. Di landscape grafik memenuhi layar dan sumbu tanggal perlu digulir |
| 9 | Info | **Tiga nilai di hari yang sama.** Perkiraan menjadi rata-rata (60, 66, 72 menjadi perkiraan 66, di bawah nilai terakhir 72), dan grafik detail menumpuk semua titik di satu kolom. Wajar untuk nilai sehari yang sama, tetapi nilai uji selalu begitu karena jam emulator tidak diubah; perilaku dengan tanggal berbeda belum diuji |
| 10 | Info | Menambah satu pelajaran membuka formulir "Ubah pelajaran" (target bisa diisi), tetapi menambah beberapa sekaligus langsung ke Beranda tanpa formulir; target baru bisa diisi lewat "Ubah pelajaran" |

## Keadaan emulator sesudah uji

App dicopot di kedua AVD, tema kembali ke terang dan rotasi otomatis dinyalakan lagi, dan kedua emulator dimatikan. AVD `Pixel_API_35` tidak dijalankan. HP asli tidak disentuh; selama uji hanya serial emulator yang terdaftar di `adb`.
