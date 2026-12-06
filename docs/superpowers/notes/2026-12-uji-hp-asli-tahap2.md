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

Daftar "Always allowed" di Pengaturan app memuat: Clock, Contacts and dialer, Messaging, satu app keadaan darurat bawaan (pemegang peran EMERGENCY, ditanya lewat `cmd role`, cocok dengan app yang tampil), WhatsApp, WhatsApp Business. SOS tidak dipicu.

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
