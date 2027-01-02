# Daftar gabungan uji HP asli

Satu-satunya daftar pemeriksaan yang hanya bisa dijawab HP asli, dari awal proyek sampai sekarang, supaya bisa dijalankan sekaligus dalam satu kali duduk. Per 2026-12-06.

**Aturan tetap.** Setiap kali sebuah pekerjaan butuh pemeriksaan yang hanya bisa dijawab HP asli, pemeriksaannya ditambahkan di sini. Tugas verifikasi di setiap rencana berikutnya juga begitu. Pemeriksaan di sini **tidak menghalangi merge**. Semuanya dijalankan bersama di akhir, saat pemilik memintanya.

**Status.**

- `belum`: belum pernah dijalankan di HP asli. Lulus di emulator tidak dihitung.
- `gagal`: gagal di HP asli, dan tidak ada catatan sesudahnya yang menunjukkan sudah beres.
- `ulang`: pernah lulus di HP asli, tetapi kode yang dilewatinya berubah sesudahnya.
- `lulus`: lulus di HP asli dan jalurnya tidak berubah sejak itu.

Satu-satunya uji HP asli sejauh ini ada di [catatan uji HP asli](notes/2026-12-uji-hp-asli.md) (4 Desember 2026, Xiaomi, Android 13 HyperOS, charger terpasang, bahasa app Inggris). Commit pembuatan APK-nya tidak dicek. Status `ulang` dan `lulus` di sini membandingkan kode dengan `149535f` (HEAD cabang saat itu), dan untuk pemeriksaan sesudah perbaikan dengan commit perbaikan sampai `067b450` (commit build uji ulang juga tidak dicatat).

Uji kedua, lewat `adb` saja dan dihentikan lebih awal, ada di [catatan uji HP asli tahap 2](notes/2026-12-uji-hp-asli-tahap2.md) (6 Desember 2026, `7897c2e`): B5-01, B2-21, dan B2-29 lulus; baris lain tidak diubah.

Uji ketiga, juga lewat `adb` saja, ada di bagian "Putaran 2" catatan yang sama (6 Desember 2026 malam, `09f52b1`): L-01, L-02, L-04, L-05, L-08, B2-14, B2-18, B2-20, B3-01, dan B4-08 lulus; B3-08 gagal (menu teks sorot membuka Web search ke app lain); baris yang hanya sebagian terbukti tetap `belum` atau `ulang` dengan alasan di catatan.

Uji keempat, juga lewat `adb` saja, ada di bagian "Putaran 3" catatan yang sama (7 Desember 2026, `079cb6e`, sudah memuat perbaikan menu teks): B3-08 lulus (tidak ada menu teks di halaman terdaftar maupun di pemutar video) dan B3-10 lulus (tanpa bagian Android 8); L-03, L-10, L-11, B3-05, B3-07, B2-15, dan B2-22 dikerjakan sebagian dan statusnya tidak diubah. B3-05 menemukan tombol layar penuh pemutar yang tidak bereaksi di HP asli (lihat catatan).

## Persiapan

### Yang dibutuhkan

- HP uji dengan PIN atau kunci layar aktif.
- HP kedua yang bisa menelepon, mengirim SMS, dan menelepon lewat WhatsApp (suara dan video).
- Earphone kabel, dan satu perangkat audio Bluetooth.
- Wi-Fi dan data seluler dengan sisa kuota (ambience memakai data saat pertama diunduh).
- Baterai cukup untuk diuji tanpa charger, dan charger untuk pembanding.
- Komputer dengan `adb` dan kabel, untuk memasang APK dan untuk baris yang menyebut `adb`.
- Beberapa file audio sendiri (misalnya MP3 dan M4A) dalam satu folder.
- Bila ada: HP Android 8 atau 9, dan HP merek lain. Baris yang memerlukannya tetap `belum` bila tidak ada.

### Sebelum mulai

- Catat commit APK, merek HP, versi Android, dan versi Android System WebView.
- Pasang dengan `adb install -r` di atas pemasangan lama (baris B5-01).
- Turunkan lama tunggu berhenti lebih awal di Pengaturan app menjadi 0:30. Kembalikan sesudahnya.
- Pakai sesi pendek. Kuncinya sungguhan.
- Pengaturan HP diblokir selama sesi. Nyalakan TalkBack, Jangan Ganggu pabrikan, atau penghemat baterai **sebelum** sesi, dan pastikan tahu cara mematikannya.
- Catat nilai tiap pengaturan HP sebelum diubah, lalu kembalikan.

### Batas aman

- Jangan pernah menelepon nomor darurat dan jangan memicu SOS (termasuk lewat tombol daya). Tombol darurat hanya dicek sampai dialer terbuka. SOS lewat tombol daya sengaja tidak ada di daftar ini.
- Jangan uninstall, hapus data, atau `pm clear` app yang berisi data yang masih dipakai tanpa bilang dulu: jadwal, riwayat, dan jawaban kuis ikut hilang.
- Jangan jalankan `connectedDebugAndroidTest` di HP asli: app dicopot sesudahnya.
- Force-stop hanya pada sesi uji.
- Repo ini publik. Hasil yang ditulis hanya boleh menyebut merek HP dan versi Android. Tanpa nomor, kontak, akun, nomor seri, nama perangkat, atau nama app terpasang.

### Urutan dan perkiraan waktu

Perkiraan kasar, belum pernah diukur: sekitar 4 sampai 5 jam kerja, ditambah satu sesi tanpa charger lebih dari satu jam.

1. Pasang dan siapkan (B5-01).
2. Kunci, layar, bahasa, jadwal (bagian 2).
3. Browser dan YouTube (bagian 3).
4. Bunyi fase, kuis, suara, dan ambience (bagian 4, 5, ambience). A-07 butuh dua hari: bagian pertamanya di sini, bagian "besoknya" menyusul sehari kemudian.
5. Semua yang butuh HP kedua, sekaligus.
6. Restart di tengah sesi: B2-07 dan B5-10 sekali jalan.
7. Tanpa charger dan layar mati: B5-04, A-05, lalu sesi panjang B2-08 dan B4-04.
8. Penghemat baterai pabrikan: B1-03, B4-05, B5-09.
9. Paling akhir, yang bisa mengganggu pemasangan atau pengaturan: B1-04, B1-05, B2-11, B1-06.

## Bagian 1: risiko dasar

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| B1-01 | Panggilan WhatsApp saat Jangan Ganggu | Mulai sesi, telepon dari HP kedua lewat WhatsApp: suara, lalu video | Berdering atau layar panggilan muncul. Bila senyap: penyiapan perlu memandu menambah WhatsApp sebagai pengecualian | belum | [spec §7](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji emulator](notes/2026-12-uji-emulator.md) |
| B1-02 | Jangan Ganggu milik pengguna yang sudah menyala | Nyalakan Jangan Ganggu sendiri (berdurasi, hanya kontak berbintang), jalankan sesi, telepon dari HP kedua, tunggu sesi selesai | Penelepon yang dibatasi tetap senyap (batas tertulis). Sesudah sesi keadaannya kembali seperti semula; catat bedanya, termasuk durasinya | belum | [spec §4.2](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji emulator](notes/2026-12-uji-emulator.md) |
| B1-03 | Penghemat baterai pabrikan mematikan jadwal | Jadwal 10 menit lagi, geser app dari daftar terbaru, layar mati, tanpa charger. Ulangi: tanpa pengecualian baterai, dengan pengecualian, dan dengan mode hemat baterai menyala | Sesi mulai, terlambat kurang dari 60 detik. Catat keterlambatannya | belum | [rencana bagian 1](plans/2026-12-03-belajar-yuk-tahap1-bagian1-fondasi.md), [spec §7](specs/2026-12-03-belajar-yuk-android-tahap1-design.md) |
| B1-04 | Tombol "Stop" di daftar app aktif (Android 13+) | Saat sesi, buka panel "app aktif", tekan Stop. Ulangi 3 kali, layar menyala | Kunci kembali dalam 60 detik. Catat tiap angka (di HP asli belum diukur) | belum | [spec §4.2](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji HP asli](notes/2026-12-uji-hp-asli.md) |
| B1-05 | Batas force-stop | Sesi uji 5 menit. `adb shell am force-stop app.belajaryuk.android`, tunggu 3 menit, restart HP, buka kunci layar, lalu buka app. Ulangi sekali dan buka app sesudah sesi lewat | Kunci tidak kembali sampai app dibuka (sesudah restart: diperkirakan juga tidak, catat). Saat dibuka: mengunci lagi bila sesi masih jalan, atau Jangan Ganggu dipulihkan bila sudah lewat. Catat juga apakah "Paksa berhenti" bisa dicapai pengguna saat sesi | belum | [spec §4.2](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji emulator](notes/2026-12-uji-emulator.md) |
| B1-06 | "Pengaturan terbatas" dan Play Protect untuk APK dari browser atau pengelola file | **Menghapus data app.** Bilang dulu, uninstall, pasang APK lewat pengelola file, lalu jalani penyiapan izin | Semua izin bisa diberikan, atau tercatat izin mana yang ditolak dan jalan keluarnya | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 1j, [spec §7](specs/2026-12-03-belajar-yuk-android-tahap1-design.md) |

## Bagian 2: mesin sesi dan kunci

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| B2-01 | Ketepatan alarm jadwal | Izin lengkap, baterai tanpa batasan, jadwal sekitar 8 menit lagi, tekan Home, tunggu. Ukur dengan charger dan tanpa charger | Peringatan dan mulai tepat waktu. Terakhir: peringatan +5,7 detik, mulai +17,3 detik (satu kali, dengan charger); belum diperbaiki | gagal | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 6c |
| B2-02 | Jadwal mulai saat layar mati dan terkunci | Buat jadwal, kunci HP, tunggu. Sesudah sesi, hapus jadwalnya | Peringatan muncul, sesi mulai, kunci di depan saat HP dibuka, jadwal bisa dihapus | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 6d |
| B2-03 | Telepon biasa masuk saat sesi | Telepon dari HP kedua, angkat, tutup. Sebaiknya juga di HP merek lain, termasuk Xiaomi lain | Berdering, layar panggilan bawaan bisa dipakai, sesudahnya kembali ke kunci | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md), [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md) |
| B2-04 | SMS dan pesan WhatsApp sungguhan | Saat sesi, kirim dan terima SMS dan pesan WhatsApp dengan HP kedua | Terkirim dan terbaca; app tidak dilempar ke kunci | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md) |
| B2-05 | Layar alarm jam yang sedang berbunyi | Pasang alarm jam yang berbunyi di tengah sesi | Layar alarm tampil dan bisa dimatikan | belum | [spec §4.2](specs/2026-12-03-belajar-yuk-android-tahap1-design.md) |
| B2-06 | "Clear all" di daftar terbaru dan boost app Keamanan | Di luar sesi, pakai clear all, lalu boost. Sesudah tiap tindakan tunggu jadwal berikutnya | Jadwal tetap mulai dan kunci jalan | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 4a dan 4b |
| B2-07 | Restart di tengah sesi (dengan PIN) | Sesi terjadwal 10 menit, restart sekitar menit ke-3, buka kunci layar, jangan buka app | Kunci kembali sendiri, sisa waktu wajar, Jangan Ganggu menyala. Catat juga menit di layar selesai dan jam "Sampai": di emulator menit belajar kurang hitung dan jam itu sempat satu menit lebih awal | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md), [uji bagian 4](notes/2026-12-uji-bagian4.md) baris 29 dan 30 |
| B2-08 | Sesi panjang dalam Doze sungguhan | Sesi lebih dari 60 menit, tanpa charger, layar mati, HP diam | Selesai tepat waktu, tercatat selesai, Jangan Ganggu mati | belum | [spec §4.2](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji bagian 2](notes/2026-12-uji-bagian2.md) |
| B2-09 | App diberi batasan baterai "Restricted" | Di luar sesi, batasi app di pengaturan baterai, buat jadwal, tunggu. Kembalikan sesudahnya | Catat apakah jadwal mulai. Dari pembacaan kode, keadaan ini tidak terdeteksi dan jadwal bisa tidak pernah mulai | belum | [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md) |
| B2-10 | Daftar izin lama yang sudah memuat app Keamanan (Xiaomi) | Hanya bila ada jadwal yang dibuat dengan build lama dan memuat Security: jalankan, buka Security | Security tetap dilempar ke kunci. Catat juga apakah Security masih terhitung di "extra apps" dan bisa dicentang lepas (kekurangan yang belum diperbaiki) | belum | [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md) |
| B2-11 | App Lock Xiaomi pada WhatsApp, telepon, atau SMS (dugaan) | Nyalakan App Lock untuk salah satunya, mulai sesi, buka app itu. **Matikan lagi App Lock sesudahnya** | App terbuka. Dugaan: layar sandinya dilempar ke kunci, melanggar aturan app yang tidak pernah dikunci | belum | [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md) |
| B2-12 | App pesan dikenal sebagai pengganti WhatsApp | Dengan app pesan dikenal terpasang, pilih sebagai pengganti, jalankan sesi. Lalu buat pilihan itu tidak boleh lagi (misalnya dinonaktifkan) | Muncul di pilihan dan bisa dibuka saat sesi; sesudah tidak boleh, kembali ke WhatsApp | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md) cek ulang 3h, [catatan bawaan](notes/2026-12-bawaan-bagian-2-3.md) |
| B2-13 | Bahasa Indonesia dan petunjuk Xiaomi diikuti dengan tangan | Pakai bahasa Indonesia di semua layar. Ikuti petunjuk Autostart dan pop-up sampai menunya ketemu, dalam kedua bahasa. Lihat Pengaturan app saat jadwal segera mulai | Teks terbaca, tidak terpotong, nama menu cocok dengan HP, pesan terkunci masuk akal | belum | [uji HP asli](notes/2026-12-uji-hp-asli.md) cek ulang 1h dan 1i, [spec §8](specs/2026-12-03-belajar-yuk-android-tahap1-design.md) |
| B2-14 | Kunci muncul dan kembali tanpa izin pop-up Xiaomi | Izin "Open new windows while running in the background" ditolak. Mulai sesi, tekan Home. Ulangi dengan izin diberikan | Kunci muncul dan kembali; sesi tidak tercatat terputus. Kode layar dan layanan kunci berubah di bagian 3 sampai 5 | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 2a, 2b, 3a, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| B2-15 | App terblokir dilempar kembali | Buka browser, Pengaturan, Security, App info app ini, Play Store, pengelola file, daftar terbaru (gestur dan tombol) | Semua kembali ke kunci, sekitar 1 detik atau kurang. Layanan kunci berubah | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 3b, 3c, 5, [putaran 3, sebagian](notes/2026-12-uji-hp-asli-tahap2.md) |
| B2-16 | App yang selalu diizinkan | Dari tombol di layar kunci buka telepon, SMS, kontak, WhatsApp, WhatsApp Business | Tetap di depan. Tata letak layar kunci berubah | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 3d |
| B2-17 | Tombol darurat | Ketuk "Panggilan darurat", lalu Back. **Jangan menekan panggil** | Dialer bawaan terbuka, Back kembali ke kunci. Layar kunci berubah | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 3e |
| B2-18 | Berhenti lebih awal | Tunggu habis, ketik ulang niat, Stop | Sesi tercatat dihentikan, Jangan Ganggu mati. Layar berhenti berubah | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 3f, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| B2-19 | Layar mati di tengah sesi | Layar mati beberapa menit, nyalakan, buka kunci layar | Kunci langsung di depan, sesi selesai tepat waktu. Layanan kunci berubah; uji lama memakai charger | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 4c, 4d, 4f |
| B2-20 | Izin dicabut di tengah sesi | `adb shell appops set app.belajaryuk.android SYSTEM_ALERT_WINDOW ignore`, lalu `allow`. Alarm exact: keluarkan app dari daftar tanpa batasan baterai dulu, lalu cabut; kembalikan keduanya | Peringatan izin hilang dalam beberapa detik, sesi tercatat terputus. Kode sesi dan layanan berubah | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 7a dan 7b, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| B2-21 | Jadwal dari awal sampai dihapus | Buat jadwal lewat editor, lihat peringatan 5 menit, biarkan selesai, hapus | Jalan seperti jadwal, Jangan Ganggu mati. Editor jadwal berubah | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 6a, 6b, 6e, 6f, [uji HP asli tahap 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| B2-22 | Tata letak dan warna | Lihat semua layar, termasuk yang baru; tema app gelap dengan HP terang | Tidak ada teks terpotong atau bertumpuk; garis gestur terlihat. Banyak layar berubah atau baru | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 8 dan 9, [putaran 3, sebagian](notes/2026-12-uji-hp-asli-tahap2.md) |
| B2-26 | Petunjuk Xiaomi di layar penyiapan | Buka layar penyiapan, baca petunjuk autostart (bahasa Inggris; yang Indonesia ada di B2-13) | Teks yang sekarang tampil dan cocok dengan menu HP. Kalimat autostart diubah (`067b450`) sekitar waktu cek ulang, dan build yang dicek tidak dicatat | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) cek ulang 1h dan 1i |
| B2-29 | Pemilik SOS ada di daftar selalu diizinkan | Lihat daftar "Selalu diizinkan" di Pengaturan app. **Jangan picu SOS** | App keadaan darurat bawaan tercantum. Cara daftar itu disusun berubah sesudah uji (`766a74c`) | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 3g, [uji HP asli tahap 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| B2-31 | Versi Android lain | Bila ada HP Android 8 sampai 12, 14, atau 16: penyiapan izin, satu sesi terjadwal, restart, berhenti lebih awal | Sama seperti di HP utama; catat versi dan bedanya | belum | [uji bagian 2](notes/2026-12-uji-bagian2.md), [uji emulator](notes/2026-12-uji-emulator.md) |

Lulus dan tidak perlu diulang:

| ID | Yang sudah lulus | Status | Sumber |
| --- | --- | --- | --- |
| B2-23 | Pasang lewat `adb` tanpa izin yang terblokir | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 0, 1j |
| B2-24 | Tombol akses penggunaan, overlay, Jangan Ganggu, alarm, notifikasi, dan hitungan izin di layar penyiapan | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 1a sampai 1e, 1k |
| B2-25 | Tombol baterai membuka App info; "No restrictions" bisa dipilih | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 1g, cek ulang 1f |
| B2-27 | App Keamanan tidak ada di pemilih app | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) cek ulang 3i |
| B2-28 | Tanpa app pesan dikenal lain, pilihan pengganti hanya WhatsApp | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) cek ulang 3h |
| B2-30 | Jangan Ganggu yang semula mati kembali persis sesudah sesi | ulang | [uji HP asli](notes/2026-12-uji-hp-asli.md) baris 7c dan "Keadaan akhir" |

## Bagian 3: browser belajar dan YouTube

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| B3-01 | Versi WebView minimum untuk YouTube | Catat versi Android System WebView, mulai sesi dengan video terdaftar | Versi utama 124 ke atas: video bisa diputar. Di bawahnya: petunjuk memperbarui, bagian lain tetap jalan | ulang | [spec §4.3](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji bagian 3](notes/2026-12-uji-bagian3.md), [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| B3-02 | WebView lama atau bukan buatan Google | Di HP Android 8 atau 9, HP dengan WebView versi 59 sampai 123, atau WebView bukan Google, bila ada. Di luar sesi perbarui Chrome atau WebView | Catat versi dan apakah pemutar benar dimatikan atau dinyalakan; petunjuk pembaruan membantu. Hanya 58 (gagal) dan 124 (jalan) yang pernah diukur, jadi batas 124 mungkin terlalu tinggi | belum | [uji bagian 3](notes/2026-12-uji-bagian3.md), [uji emulator](notes/2026-12-uji-emulator.md) |
| B3-03 | Video dan playlist terputar dengan suara | Dengan Jangan Ganggu app menyala, putar video dan playlist terdaftar | Terputar, tanpa error 152/153, suaranya terdengar | belum | [uji bagian 3](notes/2026-12-uji-bagian3.md) |
| B3-04 | Video terjeda oleh Home, layar mati, dan telepon | Saat video jalan: Home; ulangi dengan layar mati; ulangi dengan telepon dari HP kedua | Video terjeda, tidak ada suara tertinggal (Home hanya menjeda lewat `WebView.onPause`) | belum | [uji bagian 3](notes/2026-12-uji-bagian3.md) |
| B3-05 | Layar penuh, putar layar, layar terbagi | Potret dan lanskap, keluar dengan Back dan tombol pemutar, coba layar terbagi | Video tetap jalan, tidak terpotong, tidak ada layar hitam tersisa atau kedip putih | belum | [uji bagian 3](notes/2026-12-uji-bagian3.md), [belum dikerjakan](notes/2026-12-bawaan-bagian-3-4.md), [putaran 3, sebagian](notes/2026-12-uji-hp-asli-tahap2.md) |
| B3-06 | Tautan keluar dan bingkai di dalam pemutar | Dengan app YouTube terpasang: ketuk judul, logo, bagikan, video terkait, layar akhir | Kunci mengambil alih lagi, tidak crash; bagian pemutar tidak rusak karena bingkai bersarang diblokir | belum | [uji bagian 3](notes/2026-12-uji-bagian3.md) |
| B3-07 | Browser belajar dasar | Buka situs terdaftar: Back, Home, putar layar, coba unduh | Mundur di riwayat, halaman bertahan, unduhan ditolak dengan pesan | belum | [uji bagian 3](notes/2026-12-uji-bagian3.md), [putaran 3, sebagian](notes/2026-12-uji-hp-asli-tahap2.md) |
| B3-08 | Menu teks yang disorot | Sorot teks di browser, coba tiap pilihan menu | Tidak ada app lain yang bisa dipakai lewat menu itu | ulang | [uji bagian 3](notes/2026-12-uji-bagian3.md), [belum dikerjakan](notes/2026-12-bawaan-bagian-3-4.md), [uji HP asli, putaran 2 (gagal) dan putaran 3 (lulus sesudah perbaikan)](notes/2026-12-uji-hp-asli-tahap2.md) |
| B3-09 | Pencarian Google di data seluler | Google dinyalakan: cari, lewati halaman persetujuan bila ada, klik hasil sungguhan ke situs terdaftar dan tidak terdaftar | Hasil tampil; hanya situs terdaftar yang terbuka. Catat bila muncul `/sorry/` (pencarian terblokir) atau fitur yang memakai bingkai Google rusak | belum | [uji bagian 3](notes/2026-12-uji-bagian3.md) |
| B3-10 | Home di layar berhenti lebih awal | Saat hitungan berjalan tekan Home. Juga di HP Android 8 bila ada | Hitungan mulai lagi dari awal | ulang | [uji bagian 3](notes/2026-12-uji-bagian3.md), [uji HP asli, putaran 3](notes/2026-12-uji-hp-asli-tahap2.md) (lulus tanpa Android 8) |

## Bagian 4: kuis dan jeda istirahat

Pakai Pomodoro dengan fase pendek (misalnya 2 dan 1 menit) untuk memeriksa bunyi.

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| B4-01 | Bunyi pergantian fase terdengar; keputusan `STREAM_ALARM` | Jangan Ganggu app menyala, volume media biasa, lalu volume media 0. Di Android 8 juga bila ada | Cukup keras pada volume biasa, pelan atau senyap pada volume 0. **Bila tidak terdengar, putuskan apakah pindah dari aliran media ke `STREAM_ALARM`** | belum | [uji bagian 4](notes/2026-12-uji-bagian4.md), [belum dikerjakan](notes/2026-12-bawaan-bagian-4-5.md) |
| B4-02 | Ujung bunyi tidak terpotong | Dengarkan beberapa pergantian dari dekat | Nada utuh | belum | [uji bagian 4](notes/2026-12-uji-bagian4.md) |
| B4-03 | Bunyi dengan layar mati | Tanpa noise (noise menahan CPU). Layar mati melewati pergantian, dengan dan tanpa charger | Catat keterlambatannya; rancangannya sampai sekitar 45 detik. Bila terlalu telat, pemilik memutuskan apakah bunyi boleh memakai `WAKE_LOCK` | belum | [spec §4.5](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji bagian 4](notes/2026-12-uji-bagian4.md) |
| B4-04 | Bunyi saat Doze | Sama dengan B2-08, dengan fase | Bunyi menunggu HP bangun; fase yang tampil sesudahnya benar | belum | [uji bagian 4](notes/2026-12-uji-bagian4.md) |
| B4-05 | Jangan Ganggu dan penghemat baterai pabrikan | Nyalakan keduanya sebelum sesi, lewati beberapa pergantian | Bunyi dan fase tetap jalan | belum | [uji bagian 4](notes/2026-12-uji-bagian4.md), [uji bagian 5](notes/2026-12-uji-bagian5.md) |
| B4-06 | Bunyi saat HP sedang dipakai hal lain | Pergantian saat telepon masuk, saat video di pemutar, dengan earphone kabel, dan Bluetooth | Catat terdengar atau tidak di tiap keadaan; kunci tetap jalan | belum | [uji bagian 4](notes/2026-12-uji-bagian4.md) |
| B4-07 | TalkBack pada kuis dan label fase | Kerjakan beberapa pertanyaan; tunggu satu pergantian fase | Fokus pindah wajar saat halaman berganti; label fase diumumkan, hitung mundur tidak dibacakan tiap detik | belum | [uji bagian 4](notes/2026-12-uji-bagian4.md) |
| B4-08 | Tombol Next dan Done di papan ketik HP | Isi menit belajar dan istirahat di editor jadwal dan "Mulai sekarang" | Fokus pindah ke kolom berikutnya, papan ketik tertutup di akhir | ulang | [belum dikerjakan](notes/2026-12-bawaan-bagian-4-5.md), [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |

## Bagian 5: suara belajar

Baris di bagian ini butuh fitur Suara. Selama `FeatureFlags.CURRENT` mematikan fitur itu, baris ini dijeda; statusnya tidak diubah.

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| B5-01 | Pembaruan di atas data lama | Sebelum memasang, catat jadwal yang ada. `adb install -r`, buka app | Jadwal dan pengaturan tetap, izin tetap | ulang | [rencana bagian 5](plans/2026-12-05-belajar-yuk-tahap1-bagian5-suara.md) Task 8, [uji HP asli tahap 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| B5-02 | Memilih file dan folder sendiri | Di luar sesi, pilih file dan folder lewat pemilih sistem. Saat sesi: Putar, Berikutnya, Ulang, Jeda | Nama tampil, file terputar, pilihan masih bisa dibaca di sesi berikutnya | belum | [rencana bagian 5](plans/2026-12-05-belajar-yuk-tahap1-bagian5-suara.md) Task 8 |
| B5-03 | Suara terdengar dan seimbang | Putar file dan tiap warna noise, geser slider, gabungkan (juga dengan ambience bila A-01 sudah jalan) | Semua terdengar; keras pelan tiga warna terasa setara; slider mengubah volume; gabungan tidak pecah | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) |
| B5-04 | Layar mati 10 menit tanpa charger | Putar file dan noise, matikan layar | Suara tidak terputus. Catat penurunan baterai (noise menahan CPU) | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md), [spec §4.6](specs/2026-12-03-belajar-yuk-android-tahap1-design.md) |
| B5-05 | Jangan Ganggu app dan pabrikan | Putar suara dengan Jangan Ganggu app, lalu juga Jangan Ganggu pabrikan | Suara belajar dan bunyi fase terdengar. Di Android 15+ Jangan Ganggu pengguna "senyap total" diperkirakan membisukan suara belajar; catat | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) baris 43 dan 47 |
| B5-06 | Panggilan telepon dan WhatsApp saat suara jalan, termasuk volume di Android lama | File, noise, dan ambience bila ada, slider jauh di bawah penuh. Telepon dari HP kedua, tutup; ulangi beberapa kali, dan lewat WhatsApp. **Terutama di HP Android 8** | Jeda saat berdering, lanjut sesudahnya, panggilan terdengar, volume kembali ke nilai slider. Di Android 8 bisa penuh sampai sekitar 500 ms; catat bila tetap penuh (perbaikannya hanya diuji di emulator, untuk file) | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) baris 39, [catatan bawaan](notes/2026-12-bawaan-bagian-5.md) |
| B5-07 | Earphone dan Bluetooth terputus | Saat suara jalan, cabut earphone kabel. Ulangi dengan mematikan perangkat Bluetooth | Suara jeda dan tidak lanjut sendiri | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md), [catatan bawaan](notes/2026-12-bawaan-bagian-5.md) |
| B5-08 | Video YouTube di layar kunci | Saat suara jalan, buka video terdaftar, lalu tutup | Suara jeda dan tidak lanjut sendiri | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) |
| B5-09 | Penghemat baterai pabrikan | Nyalakan sebelum sesi, putar suara, layar mati | Suara dan bunyi fase tetap jalan | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md), [rencana bagian 5](plans/2026-12-05-belajar-yuk-tahap1-bagian5-suara.md) |
| B5-10 | Restart di tengah sesi | Bersama B2-07, saat suara jalan | Tidak ada suara sampai Putar diketuk | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) |
| B5-11 | Akhir sesi menghentikan suara | Biarkan satu sesi selesai sendiri dan hentikan satu sesi lebih awal, saat suara jalan | Suara berhenti di kedua kasus | belum | [rencana bagian 5](plans/2026-12-05-belajar-yuk-tahap1-bagian5-suara.md) Task 8 |
| B5-12 | TalkBack di panel suara | Jelajahi panel suara | Label slider (termasuk nilai persen), tombol, dan pilihan terbaca | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) baris 46 |
| B5-13 | Bunyi halaman situs menimpa suara belajar | Putar noise, lalu buka halaman bersuara di browser belajar | Catat apakah dua suara bertumpuk (diperkirakan bisa, dari pembacaan kode) | belum | [catatan bawaan](notes/2026-12-bawaan-bagian-5.md) |

## Ambience lewat internet

Baris di bagian ini butuh fitur Suara. Selama `FeatureFlags.CURRENT` mematikan fitur itu, baris ini dijeda; statusnya tidak diubah.

Rekaman ada di rilis `ambience-v1` dan `ambience.json` berisi daftarnya. Di emulator ketiganya [terputar](notes/2026-12-uji-bagian5.md#uji-tiga-rekaman-ogg-dari-rilis-ambience-v1-5-desember-2026), tetapi belum didengar di HP lewat app. Rekaman yang sudah diputar satu putaran penuh tersimpan di cache app dan tidak diunduh lagi ([uji di emulator](notes/2026-12-uji-bagian5.md#uji-cache-ambience-6-desember-2026)); baris yang menguji unduhan perlu rekaman yang belum pernah diputar, atau cache app dihapus dulu (di luar sesi).

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| A-01 | Hujan, hutan, dan kafe terputar | Putar tiap item lewat Wi-Fi, dengarkan lebih dari satu putaran | Terdengar, volume wajar, sambungan putaran tidak mengganggu, terulang tanpa gagal | belum | [catatan bawaan](notes/2026-12-bawaan-bagian-5.md), [uji bagian 5](notes/2026-12-uji-bagian5.md) baris 14 |
| A-02 | Ambience lewat data seluler | Matikan Wi-Fi, putar. Pindah dari Wi-Fi ke data di tengah putar. Pakai rekaman yang belum tersimpan | Jalan; catat lama memuat dan putus-putusnya | belum | [spec §4.6](specs/2026-12-03-belajar-yuk-android-tahap1-design.md) |
| A-03 | Pemakaian data | Dengan rekaman yang belum tersimpan: catat pemakaian data app, putar di data seluler 10 menit, catat. Lalu akhiri sesi, mulai sesi baru, putar rekaman yang sama 5 menit, catat lagi | Unduhan pertama sekitar seukuran berkas atau lebih (di emulator 1,1 sampai 2,1 kali; berkas 1,0 sampai 2,5 MB), sesudahnya sekitar 0, termasuk di sesi baru | belum | [uji cache](notes/2026-12-uji-bagian5.md#uji-cache-ambience-6-desember-2026) |
| A-04 | Internet putus | Mode pesawat, Putar rekaman yang sudah pernah diputar satu putaran penuh, lalu yang belum pernah. Nyalakan internet, Putar lagi. Juga putuskan internet di tengah putaran pertama satu rekaman | Yang sudah tersimpan terputar tanpa internet. Yang belum: ada keterangan, tidak crash, kunci jalan, bisa diputar sesudah internet kembali | belum | [spec §4.6](specs/2026-12-03-belajar-yuk-android-tahap1-design.md), [uji cache](notes/2026-12-uji-bagian5.md#uji-cache-ambience-6-desember-2026) |
| A-05 | Layar mati 10 menit dengan ambience | Tanpa charger, sekali di Wi-Fi dan sekali di data seluler, masing-masing dengan rekaman yang belum tersimpan | Tidak terputus, termasuk saat unduhan pertama dan di sambungan putaran | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) baris 19 dan 42 |
| A-06 | Ambience lewat earphone kabel dan Bluetooth | Putar tiap item lewat keduanya, termasuk lewati sambungan putaran | Terdengar, tidak pecah, tidak ada klik atau jeda yang mengganggu | belum | [uji bagian 5](notes/2026-12-uji-bagian5.md) |
| A-07 | Cache dihapus oleh HP | Sesudah satu rekaman tersimpan, di luar sesi jalankan pembersih bawaan pabrikan atau "Hapus cache" untuk app. Lalu di sesi, putar rekaman itu dengan internet. Besoknya, tanpa menjalankan pembersih, putar dengan internet mati | Sesudah dibersihkan: diunduh lagi dan terputar, tidak crash. Besoknya: catat apakah salinan masih ada | belum | [uji cache](notes/2026-12-uji-bagian5.md#uji-cache-ambience-6-desember-2026) |
| A-08 | Salinan bertahan saat keluaran suara berganti | Sesudah satu rekaman tersimpan, putar lewat earphone kabel lalu cabut; ulangi dengan memutus Bluetooth. Lalu mode pesawat, Putar rekaman yang sama | Terputar tanpa internet. Bila muncul keterangan gagal, catat: galat keluaran suara membuang salinan yang masih baik | belum | [catatan bawaan](notes/2026-12-bawaan-bagian-5.md) |

## Tahap 2: nilai dan dashboard

Pemeriksaan untuk nilai, target, grafik, dan perkiraan SAS (tahap 2 bagian 1). Di emulator semuanya sudah [dijalankan](notes/2026-12-uji-tahap2-bagian1.md), tetapi tanpa jari, layar nyata, dan pembaca layar. Latihan soal (sub-proyek 2) bukan bagian dari daftar ini. Siapkan beberapa pelajaran dengan nilai, ada yang sudah mencapai target dan ada yang belum.

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| N-01 | Ukuran huruf sistem terbesar | Pengaturan HP, ukuran huruf terbesar. Buka Beranda dengan beberapa kartu pelajaran, detail pelajaran (grafik, jam belajar, daftar nilai), formulir pelajaran, formulir nilai, dan layar hapus nilai. Ulangi dalam bahasa Indonesia | Kartu, label grafik, tombol, dan formulir tidak terpotong dan tidak saling menimpa; teks bahasa Indonesia membungkus ke baris berikutnya; semua bisa digulir sampai tombol terakhir | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) |
| N-02 | Kontras grafik di layar nyata | Buka detail pelajaran yang punya perkiraan dan yang punya hasil, di tema terang dan gelap, di dalam ruangan dan di bawah cahaya terang | Garis nilai, garis target, pita rentang, label angka, dan "tercapai" hijau terbaca jelas; garis target dan perkiraan bisa dibedakan | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) temuan 4 dan 5 |
| N-03 | TalkBack membaca kartu, grafik, baris nilai, dan formulir | Nyalakan TalkBack di luar sesi. Jelajahi Beranda (ringkasan dan kartu), detail pelajaran (ringkasan grafik, jam belajar), daftar nilai, layar hapus nilai, dan formulir pelajaran dan nilai | Tiap kartu dibacakan lengkap (nama, hasil atau perkiraan, target, tercapai atau kurang); ringkasan grafik dibacakan; baris nilai dan tombol Hapus bisa dicapai; kolom formulir berlabel; pemilih tanggal tidak membacakan dua bahasa sekaligus | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) temuan 1 dan 6 |
| N-04 | Nilai untuk pelajaran yang periodenya belum mulai atau sudah lewat | Ubah periode mulai sebuah pelajaran ke tanggal sesudah hari ini (coba juga lintas bulan, misalnya awal bulan depan), lalu Tambah nilai. Coba juga periode yang berakhir sebelum hari ini | Tidak crash; pemilih tanggal tidak dibuka, ada pesan "periode belum dimulai", tombol "Simpan nilai" mati; periode yang sudah lewat hanya menerima tanggal di dalam periode | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) baris 15, temuan 3 |
| N-05 | Nama pelajaran panjang (60 karakter) | Beri satu pelajaran nama 60 karakter. Lihat kartu Beranda, judul detail, formulir nilai, dan dialog | Nama membungkus ke baris berikutnya, tidak terpotong, tidak menggeser tombol atau grafik keluar layar | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) baris 25 |
| N-06 | Ukuran target ketuk chip dan baris nilai | Dengan jari: pilih jenis nilai, kurikulum, kelas, dan nilai huruf; ketuk baris nilai dan tombol Hapus; ketuk kartu pelajaran | Chip dan baris mudah diketuk tanpa meleset ke yang di sebelahnya; tombol Hapus tidak terketuk tanpa sengaja saat menggulir | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) temuan 7 |
| N-07 | Penyegaran Beranda tiap detik | Buat beberapa pelajaran (misalnya 8) dengan nilai. Biarkan Beranda terbuka beberapa menit dan gulir; catat persentase baterai sebelum dan sesudah | Gulir tetap lancar, tidak tersendat atau berkedip; tidak ada pemakaian baterai yang mencolok dibanding Beranda tanpa pelajaran | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) baris 25 |
| N-08 | Pemilih tanggal memakai warna app | Buka pemilih tanggal di formulir nilai dan formulir pelajaran, tema terang dan gelap, di HP asli (HyperOS) | Header dan tombol pemilih berwarna indigo palet, bukan hijau kebiruan; teks terbaca. Catat bila bahasa pemilih masih mengikuti sistem, bukan bahasa app | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) temuan 1 |
| N-09 | Angka desimal mengikuti bahasa app | Ganti bahasa app ke Indonesia lalu Inggris. Masukkan nilai "85,5" dan "85.5"; lihat daftar nilai, kartu, grafik, ringkasan, dan kolom target yang terisi ulang | Indonesia menampilkan koma (78,5), Inggris titik (78.5); kedua tulisan diterima saat mengetik; tidak ada "1.0E-4" atau titik di tengah teks Indonesia | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) temuan 2 |
| N-10 | Periode bawaan semester berjalan | Tambah pelajaran baru lalu buka formulirnya dan formulir nilai | Periode terisi semester berjalan (Jul sampai Des atau Jan sampai Jun); nilai bertanggal awal semester bisa dimasukkan; baris "Periode" tampil di formulir nilai dan tombol ubah pelajaran jalan | belum | [rencana akhir](plans/2026-12-06-belajar-yuk-tahap2-bagian1-nilai-dashboard.md) |
| N-11 | Garis target dan perkiraan putus-putus; label tidak bertumpuk | Lihat detail pelajaran dengan nilai dekat target, tema terang dan gelap | Garis target dan perkiraan putus-putus, berwarna amber; label nilai terakhir tidak menimpa garis target sampai tak terbaca | belum | [uji tahap 2 bagian 1](notes/2026-12-uji-tahap2-bagian1.md) temuan 4 dan 5 |
| N-12 | Pemilih tanggal memakai bahasa app, bukan bahasa sistem | HP berbahasa Inggris dengan app diset Indonesia, lalu sebaliknya; buka pemilih tanggal periode pelajaran | Nama bulan dan hari serta tombol pemilih semuanya dalam bahasa app, tidak campur; menutup pemilih tidak mengubah bahasa angka atau tanggal di tempat lain | belum | pekerjaan perbaikan kecil tahap 2 bagian 2, `CourseEditScreen.kt` |

## Tahap 2: latihan soal

Baris di bagian ini (termasuk baris Pearson L-10 dan L-11) butuh fitur Latihan soal. Selama `FeatureFlags.CURRENT` mematikan fitur itu, baris ini dijeda; statusnya tidak diubah.

Latihan soal di dalam sesi terkunci (tahap 2 bagian 2). Butuh indeks dan paket bab yang sudah terbit, dan minimal satu pelajaran yang terhubung ke katalog dengan latihan (misalnya Matematika Merdeka kelas 10).

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| L-01 | Latihan tidak jadi jalan keluar kunci | Di sesi, buka Latihan, kerjakan satu bab sampai ringkasan. Ketuk lama dan ketuk teks soal, pilihan, dan pembahasan; tekan Kembali di tiap layar | Tidak ada tautan, menu salin-buka, atau app lain yang terbuka; Kembali dari soal ke daftar bab, dari daftar bab ke kunci; sisa waktu dan "Kembali ke kunci" selalu terlihat | ulang | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 7, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-02 | Pesan offline | Mode pesawat sebelum Latihan pertama kali dibuka; lalu dengan internet buka daftar bab, mode pesawat lagi, ketuk bab yang belum pernah dibuka; lalu bab yang sudah pernah dibuka | Pesan "sambungkan ke internet sekali" untuk daftar bab; pesan "bab ini belum diunduh" untuk bab baru; bab tersimpan terbuka tanpa internet; tidak crash | ulang | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 7, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-03 | Sesi berakhir di tengah unduhan atau latihan | Dengan internet lambat, ketuk bab lalu biarkan sesi habis; ulangi dengan sesi habis di tengah soal | Kunci tertutup tanpa crash; tidak ada hasil latihan baru di dashboard; bab yang terpotong diunduh lagi saat dibuka di sesi berikutnya | belum | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 7, [putaran 3, sebagian](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-04 | Jawaban selamat dari rotasi dan proses yang dimatikan | Jawab tiga soal, putar layar. Lalu di opsi pengembang aktifkan "Jangan simpan aktivitas" atau matikan proses lewat `adb shell am kill`, kembali ke kunci | Soal yang sama dan jawaban tetap ada; bab dibuka dari salinan tersimpan, tanpa unduhan | ulang | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 7, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-05 | Hasil disimpan tepat sekali | Ketuk "Selesai" dua kali cepat; putar layar di ringkasan; keluar dari bab tanpa Selesai | Dashboard menunjukkan satu hasil untuk bab itu; bab yang ditinggalkan tanpa Selesai tidak menambah hasil | ulang | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 7, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-06 | Teks panjang dan label "belum ditinjau guru" | Ukuran huruf terbesar, bahasa Indonesia; buka soal dan ringkasan dengan pembahasan | Soal, pilihan, dan label "Belum ditinjau guru" membungkus dan bisa digulir sampai tombol terakhir; TalkBack membacakan "Soal n dari N", pilihan sebagai tombol radio, dan persen hasil | belum | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 7 |
| L-07 | Unduh bab di data seluler dan Wi-Fi lambat | Matikan Wi-Fi, pakai data seluler (lalu Wi-Fi yang lambat), buka Latihan lalu ketuk satu bab | Daftar bab dan bab terbuka tanpa crash; ada keadaan memuat yang jelas; bab diunduh sekali dan bab lain tidak diminta | belum | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 12 |
| L-08 | Home dan Recents dari layar latihan di HyperOS | Di tengah soal, tekan Home, buka Recents, kembali ke Belajar Yuk! | Kunci kembali ke layar latihan atau kunci; jawaban masih ada; tidak ada jalan ke app lain selama sesi | ulang | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 12, [uji HP asli, putaran 2](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-09 | Keterbacaan teks soal di bawah cahaya terang | Buka satu soal di luar ruangan atau dengan kecerahan layar penuh di dekat jendela | Teks soal, pilihan, dan pembahasan terbaca tanpa menyipit | belum | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 12 |
| L-10 | Past paper Pearson tampil di dalam kunci (PdfRenderer) | Di sesi, buka Latihan lalu Past paper Pearson, ketuk satu kertas soal; gulir semua halaman; putar layar; keluar di tengah unduhan; ulangi dengan internet putus lalu ketuk Coba lagi | PDF tampil sebagai halaman bergambar, tanpa tautan atau app lain terbuka; sisa waktu dan "Kembali ke kunci" terlihat; keluar di tengah unduhan membatalkannya; Coba lagi mengunduh sekali per ketukan; tidak ada berkas PDF tersisa di penyimpanan app sesudahnya | belum | [catatan spike](notes/2026-12-spike-pdf-pearson.md), [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 10, [putaran 3, sebagian](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-11 | Memori dan Android 8 untuk penampil PDF | Buka kertas soal 20+ halaman di HP dengan RAM kecil dan di Android 8; gulir cepat naik turun | Tidak crash atau menutup app; halaman muncul tanpa menunggu lama; memori tidak naik terus | belum | [rencana](plans/2026-12-06-belajar-yuk-tahap2-bagian2-latihan-soal.md) Task 10, [putaran 3, sebagian](notes/2026-12-uji-hp-asli-tahap2.md) |
| L-12 | Latihan tanpa satu pun jawaban tidak menyimpan hasil | Di sesi, buka satu bab, langsung pindah ke soal terakhir tanpa menjawab, ketuk Selesai; lalu buka dashboard di luar sesi | Ringkasan tampil, tetapi tidak ada hasil 0% baru di daftar nilai, kartu, atau grafik pelajaran itu. Ulangi dengan menjawab satu soal saja: hasil tersimpan dan soal lain dihitung salah | belum | pekerjaan perbaikan kecil tahap 2 bagian 2, `PracticeScreen.kt` |

## Redesain tampilan soft (cabang `redesign-soft-tahap-ui`)

Tampilan baru: palet soft, font Instrument Sans (satu file variabel), baris bergaris, menu ⋮ di Beranda. Hanya HP asli (Redmi Note 11, HyperOS) yang bisa memastikan hal di bawah. Semua baris `lulus` di berkas ini diubah menjadi `ulang` karena layarnya digambar ulang.

R-02 bagian "lembar Suara di kunci" butuh fitur Suara dan dijeda selama `FeatureFlags.CURRENT` mematikannya; sisa R-02 tetap berlaku dan statusnya tidak diubah.

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| R-01 | Font Instrument Sans dan bobot 400/500 tampil benar | Buka Beranda, Pengaturan, kunci; bandingkan judul dan isi | Judul terlihat sedikit lebih tebal dari isi; bukan font sistem; angka timer rata (tabular) | belum | [spesifikasi](specs/2026-12-soft-redesign.md) |
| R-02 | Ukuran huruf 150% dan 200% | Setelan HP, ukuran huruf terbesar; buka Izin, Mulai sekarang, Kuis hasil, Ubah pelajaran, Pengaturan terkunci, lembar Suara di kunci | Isi bisa digulir; tombol utama tetap terpin di bawah; timer tidak melewati lebar layar | belum | [spesifikasi](specs/2026-12-soft-redesign.md) |
| R-03 | TalkBack | Nyalakan TalkBack; jelajahi Beranda, satu pelajaran, Jadwal baru, Mulai sekarang, kunci | Tiap kolom dibaca dengan labelnya; sumbu pelajaran dibaca sebagai ringkasan, bukan potongan; menu ⋮ terbaca "Opsi lainnya" dan barisnya bisa dibuka | belum | [spesifikasi](specs/2026-12-soft-redesign.md) |
| R-04 | Menu ⋮ di Beranda | Ketuk ⋮, pilih Kuis, Foto ke catatan, Pengaturan; tekan Kembali | Menu berisi tepat Kuis, Foto ke catatan, Pengaturan (Suara tidak ada); tiap pilihan membuka layarnya; Kembali ke Beranda | belum | HomeScreen |
| R-05 | Gelap dan terang mengikuti HP | Ganti tema HP gelap dan terang saat app terbuka | Warna ganti tanpa kilatan warna lama; layar kunci tetap gelap | belum | [spesifikasi](specs/2026-12-soft-redesign.md) |
| R-06 | Panggilan darurat tetap mudah dijangkau di kunci | Di sesi, ketuk "Emergency call" dan "Stop early" | Tombol teks bisa diketuk di semua ukuran huruf; panggilan darurat membuka penelepon | belum | LockActivity |
| R-07 | Pemilih tanggal dan kolom isian bergaris bawah | Buka Tambah pelajaran, Tambah nilai, Jadwal baru; isi tiap kolom dengan papan ketik layar | Papan ketik tidak menutup kolom yang sedang diisi; pesan galat terbaca | belum | CourseEditScreen |

## Foto ke catatan, bagian 1 (cabang `picture-to-note-bagian1`)

Saklar fitur dan layar tangkap foto ([spek](specs/2026-12-18-foto-ke-catatan-design.md), [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md)). Pemilik sedang tidak memegang HP asli, jadi semua baris di bagian ini `belum`. Hasil emulator tidak boleh mengubah status menjadi `lulus`.

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| F-01 | Izin kamera dan penolakan permanen di HyperOS | Pasang app baru, buka menu "Foto ke catatan", ketuk "Izinkan kamera" lalu Tolak; ulangi sampai penolakan permanen; ketuk "Buka pengaturan", beri izin, kembali | Teks penjelasan izin tampil di layar pertama bersama tombol "Izinkan kamera" (sebelum dialog sistem) dan tetap tampil sesudah tiap penolakan; sesudah penolakan permanen tombol berganti menjadi "Buka pengaturan"; sesudah izin diberikan pratinjau kamera tampil tanpa crash | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |
| F-02 | Kamera belakang di Redmi Note 11: arah dan ukuran | Ambil foto papan tulis dalam posisi tegak dan mendatar, lihat Pratinjau, ketuk "Pakai foto"; periksa berkas hasil di penyimpanan app | Pratinjau kamera tidak terbalik; foto tegak sesudah `downscaleJpeg` (EXIF dibaca); ukuran berkas wajar | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |
| F-03 | Foto tidak hilang bila app dimatikan | Ambil foto, ketuk "Pakai foto", segera matikan app dari Recents, buka lagi | Berkas foto masih ada di penyimpanan app; tidak crash | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |
| F-04 | Beranda, kunci, dan detail pelajaran tanpa Suara dan Latihan | Buka Beranda, menu ⋮, layar kunci saat sesi, dan detail satu pelajaran | Menu hanya Kuis, Foto ke catatan, Pengaturan; layar kunci tanpa baris Suara dan Latihan; detail pelajaran tanpa "Chapter mastery" dan Pearson | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 2-3 |
| F-05 | Foto yang belum dikonfirmasi tertinggal | Ambil foto, di Pratinjau tekan Kembali (bukan "Pakai foto"), buka layar tangkap lagi; periksa penyimpanan app | Tidak crash; catat perilakunya: apakah berkas foto itu tertinggal, dan apakah dipakai ulang atau dihapus | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |
| F-06 | Kamera gagal start | Buka layar tangkap di HP tanpa kamera belakang, atau saat kamera dipakai app lain | Pesan "Kamera tidak ditemukan di perangkat ini" tampil; tidak crash | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |
| F-07 | Papan diambil mendatar dengan kunci rotasi layar aktif | Nyalakan kunci rotasi layar HP, pegang HP mendatar, ambil foto papan tulis, ketuk "Pakai foto"; periksa berkas hasil | Foto tersimpan tegak (papan tidak miring 90 derajat) | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |
| F-08 | Layar diputar saat mengambil foto | Tanpa kunci rotasi, ketuk "Ambil foto" lalu segera putar HP; ulangi beberapa kali | Tidak crash; foto tidak hilang diam-diam, atau ada pesan; catat perilakunya | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |
| F-09 | Pesan gagal simpan | Penuhi penyimpanan HP sampai hampir habis, lalu ambil foto; bila bisa, juga pada foto yang gagal diproses | Pesan "Foto gagal disimpan, coba lagi" muncul; tombol "Ambil foto" tetap bisa diketuk; tidak crash | belum | [rencana](plans/2026-12-18-foto-ke-catatan-bagian1-saklar-kamera.md) Task 6 |

## Foto ke catatan, bagian 2 sampai 4 (cabang `picture-to-note-bagian2`)

Kanvas catatan, akun dan sinkron dengan server, serta catatan dan kamera di sesi terkunci ([spek](specs/2026-12-18-foto-ke-catatan-design.md), [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md)). Dicek di emulator `BelajarYuk_API_35` dengan server lokal (`LLM_FAKE=1`); semua baris di bawah `belum` karena belum dijalankan di HP asli.

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| F-10 | Geser dan zoom dua jari di kanvas | Buka satu catatan hasil foto; geser dengan satu jari di tempat kosong, cubit dua jari untuk zoom keluar dan masuk, lalu pindah dan ubah ukuran satu blok | Kanvas mengikuti jari tanpa lompat; zoom berpusat di antara dua jari; dua jari tidak memindahkan blok atau menggambar coretan; tidak crash | belum | [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md) Task 3 |
| F-11 | Papan ketik pabrikan di sesi terkunci | Di sesi, buka Catatan, ketuk teks; coba tombol pengaturan papan ketik, GIF, stiker, papan klip, terjemah, input suara, dan tema (Gboard dan papan ketik bawaan HyperOS) | Tiap app yang terbuka dari papan ketik ditutup kunci dalam satu putaran pantau; kembali ke kanvas tanpa kehilangan isian; tidak ada web atau app lain yang tetap terbuka | belum | [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md) Task 5 |
| F-12 | Tekan lama teks di sesi terkunci | Di sesi, buka catatan, tekan lama teks berisi alamat web atau nomor telepon, ketuk pilihan teks dan pegangannya | Teks bisa dipilih, tetapi tidak ada menu (Salin, Bagikan, Terjemahkan, Buka tautan, Telepon) yang muncul | belum | [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md) Task 5 |
| F-13 | Kamera di sesi terkunci di HyperOS | Beri izin kamera di luar sesi; mulai sesi, buka Catatan, Foto papan, ambil foto, Pakai foto. Ulangi sesudah izin kamera dicabut lewat pengaturan sebelum sesi | Dengan izin: pratinjau tampil, foto jadi catatan bila masuk akun dan daring; kunci tidak pernah tertutup. Tanpa izin: hanya pesan, tidak ada dialog izin dan tidak membuka Pengaturan | belum | [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md) Task 5 |
| F-14 | Masuk dengan Google kembali ke app | Server dengan `GOOGLE_CLIENT_ID` terpasang; di Akun ketuk masuk dengan Google, pilih akun di browser | Browser kembali ke app lewat `belajaryuk://auth`; Akun menampilkan sudah masuk; di tengah sesi tautan itu tidak membuka layar akun | belum | [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md) Task 4 |
| F-15 | Catatan dan foto tanpa internet | Matikan data dan Wi-Fi; ambil foto, edit satu catatan; nyalakan lagi dan buka Catatan | Kanvas bisa dipakai offline; foto menunggu lalu menjadi catatan sesudah daring; suntingan sampai di server | belum | [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md) Task 4 |
| F-16 | Foto yang gagal dibaca | Dengan server yang gagal menganalisis (misalnya model mati), kirim satu foto sampai batas coba habis; buka Catatan di luar dan di dalam sesi | Satu baris "1 foto tidak bisa dibaca" dengan Coba lagi dan Hapus; Coba lagi mengirim ulang; Hapus meminta konfirmasi lalu foto hilang | belum | [rencana](plans/2026-12-20-foto-ke-catatan-bagian2-4.md) Task 5 |

## Grafik fungsi di catatan (cabang `grafik-di-catatan`, G-02 di `titik-grafik`)

Blok grafik di kanvas catatan ([spek](specs/2026-12-31-grafik-fungsi-di-catatan-design.md), [rencana](plans/2026-12-31-grafik-fungsi-di-catatan.md)) dan ketukan titik ([spek](specs/2027-01-02-titik-grafik-design.md), [rencana](plans/2027-01-02-titik-grafik.md))

| ID | Yang dicek | Langkah singkat | Hasil yang diharapkan | Status | Sumber |
| --- | --- | --- | --- | --- | --- |
| G-01 | Grafik di HP asli | Buka catatan, ketuk Grafik, ubah rumus jadi dua baris (`x^2-4` dan `2x`), ketik `0,5x` dan `1/x`, ubah x dari 0 sampai 5; geser dan ubah ukuran blok; ulangi di dalam sesi terkunci | Kurva dan angka skala terbaca di layar kecil; papan ketik angka dan minus bisa dipakai di kolom x; tidak ada menu teks di sesi terkunci; geser kanvas tetap mulus dengan beberapa grafik | belum | [rencana](plans/2026-12-31-grafik-fungsi-di-catatan.md) Task 3 |
| G-02 | Ketuk titik di grafik di HP asli (Redmi Note 11, HyperOS) | Buka catatan dengan grafik `x^2`; ketuk garis di dekat x = 2, ketuk di luar garis, ubah rumus, lalu ulangi dengan dua rumus dan di dalam sesi terkunci | Bulatan dan label `(x; y)` muncul di titik yang diketuk dan mengikuti jari; label terbaca di layar kecil dan tidak keluar dari blok; ketukan di luar garis atau perubahan rumus menghapus tanda; geser kanvas tetap mulus | belum | [rencana](plans/2027-01-02-titik-grafik.md) Task 3 |

## Cara menambah baris

1. Taruh di bagian yang sesuai. Untuk pekerjaan baru, buat bagian baru dengan awalan ID baru.
2. Pakai nomor berikutnya di bagian itu. ID tidak pernah dipakai ulang atau dinomori ulang.
3. Isi semua kolom: yang dicek, langkah, hasil yang diharapkan, status (`belum` untuk baris baru), dan tautan relatif ke sumbernya.
4. Sesudah diuji, tulis hasilnya di catatan uji bertanggal di `notes/`, lalu ubah status di sini dan tautkan catatan itu. `lulus` hanya bila catatannya menunjukkan lulus di HP asli.
5. Bila perubahan kode menyentuh jalur baris `lulus`, ubah menjadi `ulang` dalam perubahan yang sama.
6. Jangan membuat daftar HP asli kedua di berkas lain; tautkan ke sini.
