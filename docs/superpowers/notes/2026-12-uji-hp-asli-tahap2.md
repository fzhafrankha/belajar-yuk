# Hasil uji HP asli, bagian yang bisa lewat adb (tahap 2)

Dijalankan 6 Desember 2026 malam (WIB) di HP asli (Redmi Note 11, HyperOS, Android 13, bahasa sistem Inggris), dari cabang `tahap2-bagian2` (HEAD `7897c2e`), APK debug dibangun dari HEAD itu dan dipasang dengan `adb install -r` di atas pemasangan lama. Kode produk tidak diubah. **HP terhubung ke charger sepanjang uji** (baterai 15% sampai 27%), jadi uji yang bergantung pada baterai tetap lemah. Daftar yang diacu: [daftar gabungan uji HP asli](../uji-hp-asli.md). Cara mengemudikan layar: [uji HP asli 4 Desember](2026-12-uji-hp-asli.md) dan [uji tahap 2 bagian 1](2026-12-uji-tahap2-bagian1.md).

## Kesimpulan

- **Uji dihentikan lebih awal.** Satu pelanggaran aturan aman: saat menekan Back untuk keluar dari app, layar jatuh ke layar utama HP, dan satu perintah berantai tetap menjalankan `screencap` serta gambarnya dibuka. Itu satu tangkapan layar app lain yang tidak disengaja. Berkasnya langsung dihapus, tidak ada yang dicatat atau disimpan dari isinya, dan tidak ada apa pun dari gambar itu masuk ke repositori. Sesudahnya semua tangkapan layar dan dump dijaga ketat (hanya bila app ini yang di depan). Karena itu uji tidak dilanjutkan: semua baris latihan soal, kunci, dan browser yang belum sempat dijalankan ditandai "tidak dijalankan: uji dihentikan".
- **Lulus di HP asli: 3 baris** (B5-01, B2-21, B2-29). **Gagal: 0.**
- Delapan baris lain dikerjakan sebagian (N-01, N-04, N-05, N-08, N-09, N-10, N-11, B2-26). Statusnya **tidak diubah**, karena tidak semua kalimat "hasil yang diharapkan" terlihat. Rinciannya di bawah.
- Tidak ada crash. Tidak ada teks terpotong pada ukuran huruf 1,3 kali.
- Temuan baru kecil: lihat "Yang aneh".

## Persiapan dan lingkungan

| | |
|---|---|
| HP | Redmi Note 11, HyperOS, Android 13, bahasa sistem Inggris, navigasi gestur, charger terpasang |
| WebView | Android System WebView 158 (tidak dipakai di uji ini) |
| Keadaan awal | Layar menyala dan terbuka, tidak ada jadwal, `zen_mode` 0, `font_scale` 0,86, app berbahasa Inggris, tema "Follow the phone", tunggu berhenti lebih awal 2:00 |
| Sebelum pasang | Tidak ada jadwal, tidak ada pelajaran (app lama tanpa fitur pelajaran) |
| Diubah sementara | Tunggu berhenti lebih awal 0:30 di Pengaturan app; `font_scale` 1,3 lewat `settings put system` (nilai terbesar HyperOS tidak dicek); tema app Gelap; bahasa app Indonesia. Semua dikembalikan (lihat "Keadaan akhir") |

Alat bantu (skrip pembaca layar, hanya untuk app ini) dan tangkapan layar mentah hanya ada di komputer pengembang dan tidak ikut repositori.

## Triase semua baris `belum` dan `ulang`

| ID | Hasil |
| --- | --- |
| B1-01, B1-02 | perlu pemilik: panggilan WhatsApp dan telepon dari HP kedua |
| B1-03 | perlu pemilik: baterai dan penghemat pabrikan dalam jam, layar mati, tanpa charger |
| B1-04 | perlu pemilik: panel "app aktif" memuat notifikasi pengguna, tidak boleh dibaca |
| B1-05 | perlu pemilik: force-stop lalu restart HP |
| B1-06 | perlu pemilik: menghapus data app dan memasang dari pengelola file |
| B2-01 | di luar cakupan (status `gagal`); pengukuran sampingan di "Yang aneh" |
| B2-02, B2-19 | perlu pemilik: butuh layar mati dan kunci layar HP (tombol daya dilarang) |
| B2-03, B2-04, B2-05 | perlu pemilik: telepon, SMS, WhatsApp, dan alarm jam sungguhan |
| B2-06 | perlu pemilik: menyentuh app lain (clear all, boost) |
| B2-07, B2-08 | perlu pemilik: restart HP dan sesi lebih dari satu jam tanpa charger |
| B2-09 | perlu pemilik: batasan baterai lewat pengaturan HP, menunggu jadwal |
| B2-10 | perlu pemilik: butuh jadwal buatan build lama |
| B2-11, B2-12 | perlu pemilik: App Lock dan app pesan lain (pengaturan keamanan dan app lain) |
| B2-13 | perlu pemilik: mengikuti menu di app Keamanan dan Pengaturan HP (tidak boleh ditangkap) |
| B2-14, B2-15, B2-16, B2-17, B2-18, B2-20, B2-22 | tidak dijalankan: uji dihentikan |
| B2-21 | **LULUS**, lihat di bawah |
| B2-26 | **sebagian**, status tetap `ulang`, lihat di bawah |
| B2-29 | **LULUS**, lihat di bawah |
| B2-31 | perlu pemilik: HP Android lain |
| B3-01, B3-05, B3-07, B3-10 | tidak dijalankan: uji dihentikan |
| B3-02 | perlu pemilik: HP lain atau WebView lain |
| B3-03, B3-04 | perlu pemilik: mendengar suara, telepon dari HP kedua |
| B3-06, B3-08 | tidak dijalankan: uji dihentikan |
| B3-09 | perlu pemilik: data seluler |
| B4-01 sampai B4-07 | perlu pemilik: mendengar bunyi, earphone, Bluetooth, TalkBack, layar mati tanpa charger |
| B4-08 | tidak dijalankan: uji dihentikan |
| B5-01 | **LULUS**, lihat di bawah |
| B5-02 sampai B5-13 | perlu pemilik: pemilih berkas sistem, mendengar suara, earphone, telepon, TalkBack, restart. B5-11 ikut karena butuh mendengar suara berhenti |
| A-01 sampai A-08 | perlu pemilik: mendengar ambience, data seluler, earphone, layar mati, pembersih pabrikan |
| N-01 | **sebagian**, status tetap `belum` |
| N-02 | perlu pemilik: cahaya terang (bagian dalam ruangan terlihat di N-11) |
| N-03 | perlu pemilik: TalkBack |
| N-04, N-05 | **sebagian**, status tetap `belum` |
| N-06 | perlu pemilik: rasa sentuhan jari |
| N-07 | perlu pemilik: pemakaian baterai selama beberapa menit |
| N-08, N-09, N-10, N-11 | **sebagian**, status tetap `belum` |
| L-01, L-03, L-04, L-05, L-06, L-07, L-08 | tidak dijalankan: uji dihentikan |
| L-02 | tidak dijalankan: uji dihentikan (butuh mematikan Wi-Fi dan data) |
| L-09 | perlu pemilik: cahaya terang |
| L-10 | perlu pemilik: ditunda menunggu keputusan past paper |

## Baris yang lulus

### B5-01: pembaruan di atas data lama (LULUS)

- Pemasangan pertama (`install -r`) di atas pemasangan 4 Desember: app tidak punya jadwal waktu itu, jadi bagian "jadwal tetap" belum teruji. Pengaturan tetap (tunggu berhenti lebih awal, bahasa), izin tetap (overlay, akses penggunaan, Jangan Ganggu, alarm exact, pengecualian baterai).
- Untuk menutup celah itu, jadwal dibuat (Minggu 22:25, 3 menit) lalu APK dipasang ulang dengan `install -r`. Sesudahnya: jadwal tetap ada di daftar, alarm peringatan (`22:20:00`) terdaftar ulang oleh app (id alarm baru, waktu sama), pengaturan 0:30 tetap, pengecualian baterai tetap, overlay tetap. Tidak ada kunci yang hilang.

### B2-21: jadwal dari awal sampai dihapus (LULUS)

- Dibuat lewat editor jadwal (pelajaran, hari, jam lewat pemilih jam dengan warna indigo, 3 menit, niat belajar). Di editor, jadwal tidak bisa diubah, dimatikan, atau dihapus dari 5 menit sebelum mulai sampai selesai (pesan di editor sesuai rencana).
- Peringatan 5 menit: alarm sampai 22:20:10,7 (rencana 22:20:00), notifikasi `id=2` diposting (dilihat dari log; isi notifikasi tidak dibaca).
- Mulai: alarm sampai 22:25:26,3 (rencana 22:25:00, **+26 detik**), `LockActivity` di depan 0,2 detik sesudahnya, `zen_mode` 1.
- Akhir: tepat 22:28:00,05, layar "Session finished", `zen_mode` 0, tidak ada service, tidak ada alarm app. Jadwal dihapus lewat editor sesudahnya; daftar kembali "No schedules yet". Keterlambatan alarm sudah tercatat di B2-01.

### B2-29: pemilik SOS ada di daftar selalu diizinkan (LULUS)

Daftar "Always allowed" di Pengaturan app memuat jam, telepon dan kontak, pesan, satu app keadaan darurat bawaan (pemegang peran EMERGENCY, cocok dengan app yang tampil), dan app pesan yang dikenal. SOS tidak dipicu.

## Baris dikerjakan sebagian (status tidak berubah)

- **B2-26** (`ulang`): teks petunjuk di layar penyiapan terbaca utuh dan tidak terpotong (menyebut "Other permissions", "Open new windows while running in the background", "Display pop-up windows ... is a different permission", "Power", "No restrictions", dan halaman "Background autostart" bila Autostart tidak ada di halaman info). Kecocokan dengan menu HP **tidak** dicek ulang karena itu butuh membuka layar app lain; nama menu sama dengan yang dicatat di uji 4 Desember.
- **N-01** (`belum`): ukuran huruf 1,3 kali (bukan terbesar HyperOS yang pasti), tema gelap. Beranda, detail pelajaran, formulir nilai, formulir pelajaran, dan dialog hapus nilai, bahasa Indonesia; Beranda juga dalam bahasa Inggris. Tidak ada teks terpotong atau saling menimpa; teks Indonesia membungkus; semuanya bisa digulir sampai tombol terakhir. Belum dilihat: ukuran terbesar yang sebenarnya, detail dan formulir dalam bahasa Inggris pada ukuran besar, tema terang.
- **N-04** (`belum`): periode mulai 1 Januari 2027 (lintas bulan dari Desember): tidak crash, pemilih tanggal tidak dibuka, pesan "This subject's period has not started yet. You can add scores from Jan 1, 2027", tombol "Save score" mati. Periode 1 Januari sampai 28 Februari 2026 (sudah lewat): pemilih tanggal hanya menampilkan Januari sampai Februari 2026 dan berhenti di Februari; batas bawah (tanggal sebelum 1 Januari) tidak diperiksa.
- **N-05** (`belum`): nama 60 karakter memakai spasi (kolom nama menghentikan di 60). Kartu Beranda, judul detail, dan formulir nilai membungkus tanpa terpotong. Tidak ada dialog yang menampilkan nama (dialog hapus tidak menyebutnya), jadi bagian "dialog" tidak teruji.
- **N-08** (`belum`): pemilih tanggal dan pemilih jam di formulir pelajaran, tema terang dan gelap: kepala dan tombol biru indigo palet, teks terbaca. Pemilih di formulir nilai tidak dibuka dalam tema gelap. **Campuran bahasa terkonfirmasi di HP:** dengan app berbahasa Indonesia dan sistem berbahasa Inggris, bulan dan tombol berbahasa Indonesia ("Juli 2026", "BATAL", "OKE") tetapi judul "Wed, Jul 1" dan deskripsi hari ("01 July 2026") berbahasa Inggris. Badan pemilih tetap putih di tema gelap.
- **N-09** (`belum`): "85.5" dan "85,5" diterima di kedua bahasa. Indonesia menampilkan koma ("85,5", "78,5", "80,5" di kolom target yang terisi ulang), Inggris titik ("85.5", "70.5"). Tidak ada "1.0E-4". Hasil dan target dibulatkan di ringkasan ("Hasil: 79", "target 81" untuk target 80,5; selisih "kurang 2" konsisten). Belum dilihat: kolom target terisi ulang dalam bahasa Inggris dan label grafik desimal dalam bahasa Inggris. Petunjuk kolom nilai masih "85,5" (koma) dalam bahasa Inggris.
- **N-10** (`belum`): pelajaran baru: periode terisi 1 Juli sampai 31 Desember 2026 (semester berjalan), dan baris "Period" tampil di formulir nilai dengan tombol "Edit subject". Belum dilakukan: menyimpan nilai bertanggal 1 Juli.
- **N-11** (`belum`): detail pelajaran dengan hasil akhir (SAS 78,5, target 80,5), tema terang dan gelap: garis target putus-putus berwarna amber, label "target" tidak menimpa garis nilai. Label nilai terakhir ("78,5") tertindih garis penanda rentang di atas titik, tetap terbaca. Pada tema terang dengan perkiraan (bukan hasil) garis target dan garis perkiraan sama-sama putus-putus dan sama-sama amber, dan sulit dibedakan; perkiraan tidak dilihat di tema gelap.

## Yang aneh

1. Peringatan 5 menit datang +10,7 detik dan mulai +26 detik dari rencana (satu pengukuran, charger terpasang, izin lengkap). Konsisten dengan B2-01.
2. Layar "Session finished" menulis "3 minutes of study" untuk sesi yang benar-benar berjalan 2 menit 34 detik (mulai 22:25:26, akhir 22:28:00). Mungkin memang memakai panjang rencana; tidak diperiksa di kode.
3. Petunjuk kolom nilai "for example 85,5" memakai koma padahal bahasa app Inggris.
4. Bila periode pelajaran diubah sehingga nilai lama jatuh di luar periode, Beranda dan grafik menulis "No scores yet" tetapi daftar nilai di formulir masih memuatnya. Wajar menurut rancangan, tetapi bisa membingungkan.
5. Garis penanda rentang menimpa label nilai terakhir; label "Minggu lalu" dan "Minggu ini" hampir bersentuhan pada huruf 1,3 kali (tidak bertumpuk).

## Keadaan akhir

- Sesi selesai sendiri 22:28:00; `zen_mode` 0, `mZenMode` OFF, tidak ada service app, tidak ada alarm app, pengecualian baterai app masih ada.
- Jadwal dan kedua pelajaran uji dihapus lewat app; daftar kosong seperti sebelum uji (data nilai di app lama tidak ada).
- Pengaturan HP: `font_scale` 0,86 (nilai awal), kunci layar tidak disentuh, Wi-Fi dan data tidak diubah, tidak ada izin app lain disentuh.
- Pengaturan app: tunggu berhenti lebih awal 2:00 (nilai awal), bahasa English, tema "Follow the phone".
- Tangkapan layar mentah dan skrip bantu hanya ada di komputer pengembang.

## Putaran 2 (latihan soal, Pearson, kunci, browser)

Dijalankan 6 Desember 2026 malam di HP asli yang sama (Redmi Note 11, HyperOS, Android 13, Android System WebView 158, RAM sekitar 3,7 GB, charger terpasang). APK debug dibangun dari cabang `tahap2-bagian2` (HEAD `09f52b1`, sudah memuat Pearson) dan dipasang dengan `adb install -r`. Percobaan pasang pertama ditolak (`INSTALL_FAILED_VERIFICATION_FAILURE`), percobaan kedua berhasil. Pemasangan melempar layar ke peluncur; app dibuka lagi dengan `am start`. Kode produk tidak diubah. Tangkapan layar dan dump hanya lewat pembungkus yang menolak mengambil bila app ini tidak di depan, dan tidak ada tangkapan layar app lain. Tangkapan layar mentah tidak di-commit.

### Hasil per baris

| ID | Hasil | Catatan singkat |
| --- | --- | --- |
| L-01 | **LULUS** | Latihan Matematika Merdeka kelas 10, satu bab sampai ringkasan. Tekan lama dan ketuk pada soal, pilihan, dan pembahasan: tidak ada menu, tautan, atau app lain. Tombol Back sistem: ringkasan ke daftar bab, daftar bab ke kunci, di kunci tetap di kunci. Sisa waktu dan "Back to lock" terlihat di semua layar latihan |
| L-02 | **LULUS** | Simpanan latihan app dikosongkan, Wi-Fi dan data dimatikan sebentar: "Connect to the internet once to load the chapter list." Internet hidup: daftar bab muncul, satu bab dibuka (hanya indeks dan bab itu tersimpan). Internet mati lagi: bab lain "This chapter is not downloaded yet. Connect to the internet, then tap the chapter again.", bab tersimpan terbuka, membuka Latihan lagi menampilkan daftar tersimpan dengan catatan "showing the saved one". Tidak crash. Wi-Fi dan data dikembalikan dan dicek |
| L-03 | sebagian, tetap `belum` | Sesi 2 menit habis saat bab terbuka di soal 1 dengan satu jawaban: layar "Session finished", tidak crash, tidak ada hasil baru di penyimpanan app, Jangan Ganggu mati. **Sesi habis di tengah unduhan tidak bisa dibuat**: unduhan bab selesai kurang dari satu detik, dan tanpa Wi-Fi unduhan gagal seketika, bukan menggantung |
| L-04 | **LULUS** | Tiga jawaban lalu putar layar: soal 3 dan jawaban tetap. "Don't keep activities" (`always_finish_activities` 1, dikembalikan ke 0) lalu kembali ke kunci: aktivitas dibuat ulang, soal dan jawaban sama, bab dibuka dari salinan tersimpan. Mematikan proses sungguhan tidak bisa dicoba karena layanan kunci sedang jalan (dipakai "Don't keep activities") |
| L-05 | **LULUS** | Dua ketukan cepat pada "Finish" (satu perintah): tepat satu hasil (60%) di penyimpanan; putar layar di ringkasan: ringkasan tetap; bab kedua dikerjakan sebagian lalu ditinggalkan lewat "Back to lock": hasil tetap satu. Detail pelajaran sesudah sesi: "60% correct, from 1 chapter" |
| L-06 | sebagian, tetap `belum` | Bahasa Indonesia, `font_scale` 1,3 (dikembalikan ke 0,86): soal, ringkasan, pembahasan, label "Belum ditinjau guru", "Jawabanmu", "Jawaban benar" membungkus dan tidak terpotong; bisa digulir sampai "Kembali ke daftar bab" dan "Kembali ke kunci". Ukuran terbesar HyperOS dan TalkBack tidak dicoba |
| L-07 | tidak bisa dijalankan, tetap `belum` | Wi-Fi dimatikan, tetapi data seluler HP ini tidak punya internet saat uji. Latihan menampilkan pesan "Connect to the internet once...". Wi-Fi dihidupkan lagi dan dicek |
| L-08 | **LULUS** | Di tengah soal: Home dan Recents. Peluncur sempat muncul, kunci dimulai lagi 0,3 sampai 0,7 detik sesudah tombol (dari log sistem, tanpa tangkapan layar saat itu), lalu kembali ke layar latihan yang sama dengan jawaban utuh. Tidak ada app lain yang dipakai |
| L-10 | sebagian, tetap `belum` | Subjek diubah ke Edexcel IGCSE agar tombol past paper muncul. Soal Paper 1H Juni 2024 (28 halaman) dan mark scheme (29 halaman) tampil sebagai halaman bergambar, sisa waktu dan "Back to lock" terlihat, tidak ada tautan; menggulir sampai halaman terakhir; putar layar: tetap. `cache/pearson-tmp` kosong selama dan sesudah membaca, tidak ada berkas PDF di penyimpanan app. Internet mati lalu ketuk kertas: "Could not reach Pearson. Check the connection, then try again."; "Try again" saat mati: pesan sama; internet hidup lalu "Try again": kertas terbuka. **Tidak terbukti**: keluar di tengah unduhan membatalkannya (unduhan selesai terlalu cepat) dan "satu unduhan per ketukan" |
| L-11 | sebagian, tetap `belum` | Mark scheme 29 halaman, tujuh putaran gulir cepat naik turun: tidak crash, halaman terus muncul, memori app tidak naik terus (sekitar 220 sampai 270 MB PSS). HP ini Android 13 dengan RAM 3,7 GB. Android 8 tidak ada di sini |
| B2-14 | **LULUS** | `appops` op Xiaomi 10021 ("Open new windows while running in the background") pada app ini diset deny: sesi dimulai, kembali ke peluncur lewat `am start` (bukan tombol Home): kunci kembali kurang dari satu detik, sesi tidak ditandai izin hilang. Diulang dengan allow: sama. Op dikembalikan ke allow |
| B2-15 | sebagian, tetap `ulang` | Pengaturan HP dan halaman App info app ini (lewat `am start`): kunci kembali kurang dari satu detik. Recents lewat L-08. Browser luar, Play Store, dan pengelola berkas tidak dicoba |
| B2-18 | **LULUS** | Berhenti lebih awal beberapa kali (tunggu, ketik ulang niat, Stop): tiap kali kembali ke Beranda, `zen_mode` 0, tidak ada layanan; riwayat sesi mencatat hasil `STOPPED`. Tombol Stop tidak aktif sampai niat diketik cocok |
| B2-20 | **LULUS** | `appops set ... SYSTEM_ALERT_WINDOW ignore` di tengah sesi: dalam kurang dari 20 detik status sesi `permissionLost` jadi true dan sesi tercatat `INTERRUPTED`; izin dikembalikan `allow`. Alarm exact: app dikeluarkan dari daftar tanpa batasan baterai, lalu `SCHEDULE_EXACT_ALARM ignore`: `permissionLost` true dalam 8 detik, tercatat `INTERRUPTED`; keduanya dikembalikan dan dicek. Teks notifikasi peringatan tidak dibaca, jadi hanya penandanya yang dibuktikan, bukan tampilnya peringatan |
| B2-22 | sebagian, tetap `ulang` | Layar yang terlihat (kunci, latihan, ringkasan, penampil PDF, browser, Mulai sekarang, editor jadwal, Pengaturan) tidak ada teks terpotong atau bertumpuk pada skala huruf 0,86 dan 1,3. Tema gelap app dengan HP terang dan garis gestur tidak dicek |
| B3-01 | **LULUS** | WebView versi utama 158 (di atas 124). Video terdaftar: tombol "Play video" muncul dan video berputar (bingkai berganti). Volume media diturunkan ke 0 selama itu dan dikembalikan ke 6; suara tidak diuji (itu B3-03) |
| B3-05 | sebagian, tetap `belum` | Potret dan lanskap saat video jalan: tetap jalan, tidak terpotong. Layar penuh, Back dari layar penuh, dan layar terbagi tidak dicoba |
| B3-07 | sebagian, tetap `belum` | Situs terdaftar terbuka; putar layar: halaman bertahan; kembali ke kunci lewat intent peluncur: halaman bertahan. Mengetik alamat PDF langsung lalu Open: halaman tidak berubah. Back dengan tombol dan unduhan sungguhan tidak dicoba |
| B3-08 | **GAGAL** | Sorot teks di halaman terdaftar: menu menawarkan Copy, Select all, **Web search**, **Share**, dan menu titik tiga. Ketuk "Web search": log sistem mencatat intent `WEB_SEARCH` dari app ini ke luar, dan kunci mengambil alih lagi 0,6 detik kemudian. Jadi app lain bisa terbuka sekejap dan teks sorotan terkirim ke sana. Share dan titik tiga sengaja tidak diketuk (daftar bagikan bisa memuat nama kontak) |
| B3-10 | sebagian, tetap `belum` | Kembali ke peluncur lewat intent saat hitungan berhenti lebih awal jalan: kunci kembali ke layar kunci; "Stop early" lagi: hitungan mulai dari awal. Tombol Home sungguhan tidak dipakai (di luar L-01 dan L-08); Android 8 tidak ada |
| B4-08 | **LULUS** | "Start now": di kolom niat, tombol aksi papan ketik (Next) memindahkan fokus ke Menit; kolom Menit memakai papan angka dengan tanda centang (Done) dan menutup papan ketik. Editor jadwal dengan Pomodoro: Menit belajar, Next ke Menit istirahat, Done menutup papan ketik |

Tidak dijalankan di putaran ini, karena perlu pemilik, HP lain, atau dilarang aturan uji: L-09 (cahaya terang), B2-16 dan B2-17 (telepon, SMS, kontak, WhatsApp, panggilan darurat), B2-19 (layar mati dan kunci layar), B3-02 sampai B3-04, B3-06, B3-09, dan baris lain di luar daftar prioritas.

### Temuan

1. **B3-08 (gagal):** menu teks sorot di browser belajar menawarkan "Web search" dan "Share". "Web search" mengirim intent ke app lain sekitar 0,6 detik sebelum kunci menariknya kembali. Kata yang disorot meninggalkan app dan app lain sempat tampil. Perlu menonaktifkan menu teks atau membatasinya ke Copy dan Select all.
2. Menyelesaikan bab tanpa menjawab satu soal pun menyimpan hasil 0%. Kemungkinan memang rancangannya (soal tanpa jawaban dihitung salah, seperti di emulator); tidak diperiksa di kode.
3. Home dan Recents dari layar latihan: peluncur sempat tampil sebelum kunci kembali. Dari log, jedanya 0,3 sampai 0,7 detik; di emulator Android 15 sekitar 0,4 detik.
4. Kolom Menit di "Start now" menerima angka sebagai tambahan di belakang angka yang ada ("25" jadi "258"); untuk mengganti angka harus menyorot dulu dengan tekan lama. Kemungkinan perilaku papan ketik, bukan bug.
5. Setelah `font_scale` diubah, papan ketik HP menampilkan spanduk "font size updated" yang menaikkan tinggi papan ketik dan menutupi tombol "Stop" di layar berhenti lebih awal sampai halaman digulir.
6. Subjek Matematika Merdeka dan IGCSE tidak bisa ada bersamaan (nama sama), jadi tombol past paper hanya bisa dicapai dengan mengubah kurikulum subjek yang ada.
7. Data seluler HP ini tidak punya internet saat uji, jadi baris yang butuh data seluler (L-07) belum bisa diuji.

### Catatan proses

Tidak ada `monkey`, panggilan, SMS, SOS, tombol daya, perubahan jam atau pengaturan keamanan, reboot, atau pembacaan app lain. Tombol Back, Home, dan Recents sungguhan hanya dipakai di L-01 dan L-08; baris lain yang menyebut Home memakai intent peluncur. Penyimpangan kecil dari aturan "satu aksi per perintah": beberapa perintah menggabungkan satu ketukan dengan pemanggilan pembungkus tangkapan layar; pembungkus tidak pernah sampai menangkap layar app lain. Satu ketukan "Web search" di menu teks membuka intent ke app lain sekejap (B3-08); tidak ada yang dibaca atau ditangkap dari app itu. Pengaturan yang diubah sementara dan sudah dikembalikan: `font_scale`, `always_finish_activities`, rotasi, volume media, Wi-Fi dan data (beberapa detik), op Xiaomi 10021, `SYSTEM_ALERT_WINDOW`, `SCHEDULE_EXACT_ALARM`, pengecualian baterai app ini, pengaturan app (bahasa, lama tunggu berhenti).

### Keadaan akhir

- Tidak ada sesi, layanan kunci, atau alarm app ini; `zen_mode` 0; app ini di depan di Beranda; tidak ada jadwal.
- Pengaturan HP: `font_scale` 0,86, rotasi 0, `always_finish_activities` 0, volume media 6, Wi-Fi dan data hidup, pengecualian baterai app ini ada, op Xiaomi 10021 allow, `SYSTEM_ALERT_WINDOW` allow, `SCHEDULE_EXACT_ALARM` dikembalikan.
- Pengaturan app: bahasa English, tema "Follow the phone", tunggu berhenti lebih awal 2:00. Pelajaran uji dihapus lewat app; simpanan latihan app dikosongkan.
- Riwayat sesi app ini bertambah beberapa entri uji (selesai, dihentikan, terputus).

## Emulator, B3-08 (6 Desember 2026, `1840760`)

Perbaikan B3-08 (`LockWebView` mengembalikan `null` dari `startActionMode`) diperiksa di emulator `BelajarYuk_API_35` (Android 15, API 35, tanpa jendela). Build debug dari `1840760`, semua perintah `adb` disematkan ke serial emulator. Sesi 25 menit lewat "Mulai sekarang" dengan satu situs, `wikipedia.org`; browser belajar membuka `https://en.wikipedia.org/wiki/Cat`. Tekan lama (1,5 detik) pada kata biasa di teks isi (bukan tautan) dua kali di dua halaman, tekan lama pada satu kata lain, dan ketuk dua kali pada kata biasa. Sesudah tiap aksi diambil tangkapan layar dan dump UI. **Hasil: LULUS di emulator.** Tidak muncul bilah atau menu aksi teks (tidak ada Copy, Select all, Web search, atau Share di dump; satu-satunya "Search" dan "Share" adalah ikon halaman Wikipedia itu sendiri), tidak ada kata yang tersorot, tidak ada pegangan sorotan, dan tidak ada app lain terbuka: fokus jendela tetap `LockActivity` dan log tidak mencatat intent ke app lain. Ketuk dua kali pada satu kata tidak menyorot apa pun. Setelah itu "Back to lock" lalu "Stop early" (tunggu 2 menit, ketik niat) mengakhiri sesi; beranda di depan, tidak ada layanan app ini, tidak ada alarm tertunda, `zen_mode` 0. App dicopot dan emulator dimatikan.

Batas bukti: tidak ada kontrol positif. Build sebelum perbaikan tidak dijalankan di emulator ini, jadi tidak diperlihatkan bahwa tekan lama di build lama memang menyorot kata di emulator yang sama. Yang terlihat hanya bahwa di build ini tidak ada sorotan atau menu. Ini **bukan** lulus di HP asli: baris B3-08 di [daftar gabungan](../uji-hp-asli.md) tetap `gagal` sampai diuji ulang di HP asli.

## Putaran 3 (perbaikan B3-08, sisa baris sebagian)

Dijalankan 7 Desember 2026 pagi di HP asli yang sama (Redmi Note 11, HyperOS, Android 13, RAM sekitar 3,7 GB, charger terpasang, bahasa sistem Inggris). APK debug dibangun dari cabang `tahap2-bagian2` (HEAD `079cb6e`, sudah memuat perbaikan B3-08: `LockWebView` tidak menampilkan menu teks) dan dipasang dengan `adb install -r`; percobaan pertama ditolak (`INSTALL_FAILED_VERIFICATION_FAILURE`), kedua berhasil, seperti di putaran 2. Kode produk tidak diubah. HP baru dibuka pemilik sesudah putaran dihentikan sekali karena layar terkunci. Semua tangkapan layar dan dump lewat pembungkus yang menolak mengambil bila app ini tidak di depan; tidak ada tangkapan layar app lain. Tangkapan layar mentah tidak di-commit.

Sesi yang dipakai: satu sesi 2 menit (L-03) dan satu sesi 20 menit dengan satu situs terdaftar dan satu video uji publik, dihentikan lebih awal lewat jalur "Stop early" (tunggu 0:30, ketik niat).

### Hasil per baris

| ID | Hasil | Catatan singkat |
| --- | --- | --- |
| B3-08 | **LULUS** | Browser belajar di halaman terdaftar (portal lalu beranda ensiklopedia): tekan lama (1,5 sampai 2 detik) pada tiga kata biasa di teks isi, ketuk dua kali cepat pada satu kata: tidak ada kata yang tersorot, tidak ada pegangan sorotan, tidak ada menu (tidak ada Copy, Select all, Web search, Share; dump UI juga tidak memuatnya), tidak ada app lain terbuka; fokus jendela tetap kunci. Halaman pemutar video (embed terdaftar): tekan lama pada judul dan pada video yang berputar: sama, tidak ada menu dan tidak ada app lain. Di putaran 2 build lama menu muncul di HP yang sama, jadi perbaikan terbukti di HP asli |
| B3-10 | **LULUS** (tanpa Android 8) | Layar "Hold on" (hitungan berhenti lebih awal, terlihat 0:27 lalu sekitar 0:23) lalu tombol Home sungguhan: kunci kembali dalam kurang dari satu detik ke layar kunci utama; "Stop early" lagi: hitungan mulai dari 0:30 lagi (0:27 tiga detik kemudian). Bagian Android 8 tidak bisa dijalankan (tidak ada HP-nya) |
| B3-07 | sebagian, tetap `belum` | Dilakukan: Back sistem di browser mundur di riwayat (butuh dua kali tekan setelah ikon unduh di halaman, lihat "Yang aneh"), halaman bertahan; Home sungguhan: kunci kembali dalam kurang dari satu detik dan halaman bertahan; putar layar (putaran 2). Unduhan: ikon unduh di halaman dan alamat PDF langsung diketik: tidak ada unduhan, halaman tidak berubah, tidak ada app lain. **Tidak terbukti**: pesan "Downloads are turned off" tidak sempat terlihat (toast singkat, tidak tertangkap) |
| B3-05 | sebagian, tetap `belum` | Potret dan lanskap saat video jalan: tetap jalan, tidak terpotong (lanskap diulang). **Tombol layar penuh di pemutar tidak membuka layar penuh** (empat ketukan: tiga di potret dengan kontrol terlihat, satu di lanskap; kontrol lain bereaksi). Karena itu "keluar dengan Back dan tombol pemutar" tidak bisa dicoba. Layar terbagi tidak dicoba (butuh membuka app lain berdampingan). Lihat "Temuan" |
| L-11 | sebagian, tetap `belum` | HP ini (RAM sekitar 3,7 GB, Android 13): mark scheme 29 halaman, 84 gulir cepat naik turun dalam dua gelombang (42 tiap gelombang): tidak crash, halaman terus muncul dan terbaca. Memori app (PSS): 240 MB sebelum, 343 MB sesudah gelombang pertama, 255 MB sesudah gelombang kedua: tidak naik terus. Bagian Android 8: tidak bisa dijalankan |
| L-10 | sebagian, tetap `belum` | Diulang di build ini: mark scheme tampil sebagai halaman bergambar "Page 1 of 29", sisa waktu dan "Back to lock" terlihat, ketuk tulisan alamat web di halaman PDF: tidak membuka apa pun; `cache/pearson-tmp` kosong sesudah ketuk dan sesudah menggulir, tidak ada berkas PDF di penyimpanan app. Tetap tidak terbukti: keluar di tengah unduhan membatalkannya dan "Try again" mengunduh sekali per ketukan (unduhan selesai kurang dari satu detik di Wi-Fi ini; tidak bisa diperlambat dengan aman) |
| L-03 | sebagian, tetap `belum` | Sesi 2 menit habis saat bab terbuka di soal 1 dengan satu jawaban: layar "Session finished" ("2 minutes of study"), tidak crash, Jangan Ganggu mati, detail pelajaran sesudahnya "No practice results yet." (tidak ada hasil baru). Tidak bisa dijalankan: sesi habis di tengah unduhan atau dengan internet lambat (unduhan selesai terlalu cepat, tidak ada cara aman memperlambat). Bagian "bab terpotong diunduh lagi" tidak teruji |
| L-06 | tidak dijalankan ulang | Sisa baris ini adalah ukuran huruf terbesar HyperOS dan TalkBack; TalkBack perlu pemilik, ukuran terbesar tidak diketahui. Hasil putaran 2 (skala 1,3) tidak berubah |
| B2-15 | sebagian, tetap `ulang` | Browser (lewat intent), toko app bawaan, pemilih foto (stand-in pengelola berkas), tombol daftar terbaru, dan gestur daftar terbaru: kunci kembali dalam kurang dari satu detik (0,1 sampai 0,7 detik dari log sistem), tidak ada app lain tertahan. Tidak dicoba: app Keamanan (butuh membuka app sistem lain yang tidak boleh ditangkap) dan pengelola berkas sungguhan. Pengaturan dan App info sudah di putaran 2 |
| B2-22 | sebagian, tetap `ulang` | Tema gelap app dengan HP terang: Pengaturan, Beranda, detail pelajaran dengan grafik, formulir "Start now": tidak ada teks terpotong atau bertumpuk, garis gestur terlihat, ikon status terang. Layar lain (editor jadwal, layar sesi tema gelap) tidak diulang di tema gelap |

Baris yang perlu pemilik tetap tidak dijalankan (TalkBack, cahaya terang, suara, panggilan, baterai berjam-jam). L-07 tetap tidak bisa dijalankan dan tidak dicoba lagi.

### Temuan

1. **B3-05, kemungkinan bug:** tombol layar penuh di pemutar video tidak berbuat apa-apa di HP asli (empat ketukan, potret dan lanskap), padahal di emulator layar penuh masuk dan keluar dengan benar (catatan bagian 3, baris 7 dan 8). Penyebab belum diketahui (bisa embed, WebView HP ini, atau `onShowCustomView` tidak terpanggil). Perlu dicek sekali lagi dengan tangan oleh pemilik; bila memang tidak jalan, layar penuh perlu diperbaiki atau tombolnya disembunyikan.
2. Pemutar video menampilkan tombol bagikan di dalam embed (kiri bawah). Tidak diketuk, jadi tidak diketahui apa yang dibukanya; layak dicek bahwa tidak ada jalan keluar ke app lain lewat tombol itu.
3. Setelah mengetuk ikon unduh di halaman, Back pertama tidak mundur ke halaman sebelumnya (halaman tetap sama), baru Back kedua mundur. Kemungkinan halaman menambah entri riwayat sendiri; tidak dianggap bug app.
4. Pesan "Downloads are turned off" hanya toast sekitar dua detik dan tidak tertangkap jarak ketuk ke tangkapan layar; sulit dibuktikan lewat `adb`.
5. Pengukuran waktu: dari `am start` browser sampai kunci kembali 0,13 detik (log sistem); toko app bawaan 0,2 detik; pemilih foto 0,66 detik; daftar terbaru 0,3 detik.

### Catatan proses

Tidak ada `monkey`, panggilan, SMS, SOS, tombol daya, perubahan jam atau pengaturan keamanan, reboot, atau pembacaan isi app lain. Tombol Home dan Back sungguhan dipakai hanya di B3-07 dan B3-10, APP_SWITCH di B2-15 (sesuai langkah baris). Untuk B2-15 tiga app lain (peramban, toko app bawaan, pemilih foto) dibuka sekejap lewat intent `am start` dan hanya fokus jendelanya yang dicek, tanpa tangkapan layar; HP juga menampilkan sebentar layar peluncur. Penyimpangan kecil dari aturan "satu aksi per perintah": satu perintah menggabungkan pemanggilan pembungkus tangkapan layar dengan pembacaan fokus jendela (tanpa membuka berkas sebelum pembungkus selesai), dan ketukan ganda memakai satu perintah `sh` dengan dua `input tap`. Sebuah gerakan geser yang salah mulai di atas papan ketik mengetik dua huruf ke kolom alamat situs app ini; dihapus sebelum disimpan. Layar yang sempat tampil memuat daftar "Always allowed" milik app ini dan ikon status app lain; isinya tidak dicatat. Pengaturan yang diubah sementara dan sudah dikembalikan: waktu tunggu berhenti lebih awal 2:00 menjadi 0:30 lalu 2:00; tema app Gelap lalu "Follow the phone"; `screen_off_timeout` 60000 menjadi 600000 lalu 60000 (agar HP tidak terkunci di tengah uji); volume media 6 menjadi 0 lalu 6; rotasi pengguna 0 menjadi 1 lalu 0; satu pelajaran uji dibuat lalu dihapus lewat app.

### Keadaan akhir

- Tidak ada sesi, layanan kunci, atau alarm app ini yang aktif; `zen_mode` 0; app ini di depan di Beranda; tidak ada jadwal dan tidak ada pelajaran.
- Pengaturan HP: `font_scale` 0,86, `screen_off_timeout` 60000, rotasi 0 (`accelerometer_rotation` 0), `always_finish_activities` 0, volume media 6, Wi-Fi hidup (tidak pernah dimatikan di putaran ini), layar terbuka.
- Pengaturan app: bahasa English, tema "Follow the phone", tunggu berhenti lebih awal 2:00. Daftar situs dan video untuk "Start now" masih berisi satu situs dan satu video uji.
- Riwayat sesi app ini bertambah dua entri (satu selesai, satu dihentikan).
