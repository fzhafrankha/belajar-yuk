# Belajar Yuk! — Desain Tahap 1 (Android, tanpa akun)

Tanggal: 2026-12-03. Status: disetujui 2026-12-03; bagian YouTube diubah 2026-12-03 atas pilihanmu (pemutar resmi saja) setelah ketentuan YouTube dibaca. Sudah dibaca satu reviewer sebelum diserahkan.
Diubah 2026-12-04 atas persetujuanmu setelah uji di emulator (`docs/superpowers/notes/2026-12-uji-emulator.md`): batas force-stop, jeda penjaga, batas Jangan Ganggu, dan YouTube per channel diganti playlist. Pada hari yang sama kamu memilih versi WebView minimum untuk YouTube.
Diubah lagi 2026-12-04 atas persetujuanmu setelah uji bagian 2 dan uji HP asli: §4.2 memuat batas kunci yang baru, hanya app pesan yang dikenal bisa menggantikan WhatsApp, dan app Keamanan Xiaomi diblokir.
Tanda **(usul)** berarti keputusan saya yang belum kamu setujui secara tersurat.

## 1. Maksud

Kamu sering sudah berniat belajar, tetapi terdistraksi device di sekitar. App ini mengunci HP pada jadwal dan durasi yang ditentukan pengguna, membantu memilih teknik belajar, dan menyediakan suara untuk konsentrasi. Penggunanya umum (global), bukan hanya santri di pondokmu, di tempat dan waktu mereka boleh memegang HP.

Berhasil bila sesi terjadwal benar-benar mulai, pengganggu tidak bisa dibuka dengan mudah, dan yang dibutuhkan untuk belajar serta keadaan darurat tetap bisa dipakai.

## 2. Cakupan

**Termasuk:** jadwal, kunci dengan daftar izin, browser belajar, berhenti lebih awal, kuis teknik belajar, musik dari file, ambience online, noise, bahasa ID dan EN.

**Tidak termasuk (tahap lain):** nilai dan target (tahap 2); server, akun, AI chat, evaluasi AI, dan penilaian AI apakah suatu video termasuk pelajaran (tahap 3); versi laptop (tahap 4); sinkron (tahap 5); iPhone.

**Anti-tujuan:**
- Kunci yang bisa dilewati dalam beberapa detik dengan cara biasa.
- Pengguna terputus dari telepon atau panggilan darurat.
- Gamifikasi, streak yang menekan, atau kalimat yang menyalahkan.
- Mengumpulkan data pengguna. Tahap 1 tidak punya akun, analitik, atau server.

## 3. Pendekatan

| | A. Flutter + pengunci Kotlin | B. Kotlin + Jetpack Compose |
|---|---|---|
| Kelebihan | Tampilan bisa dipakai lagi di laptop | Satu bahasa, paling pas dengan fitur Android |
| Kekurangan | Dua bahasa dan penghubung yang harus dijaga | Laptop kemungkinan perlu tampilan baru |

**Dipilih: B** (pilihanmu). Jeda istirahat dengan kunci tetap menyala, izin per channel YouTube, dan sasaran pengguna global juga pilihanmu. (Izin per channel diganti izin playlist pada 2026-12-04, lihat §4.3.) React Native dan web dicoret: web tidak bisa mengunci app lain, dan React Native lemah di laptop Linux.

**Cara mendeteksi app yang dibuka (usul):**

| | AccessibilityService | Akses penggunaan (UsageStats) + overlay |
|---|---|---|
| Kelebihan | Reaksi seketika | Tidak terkena aturan Play Store tentang aksesibilitas |
| Kekurangan | Aturan Play Store ketat untuk app yang bukan alat bantu disabilitas | Ada jeda sekitar 1 detik; sedikit lebih boros baterai |

Dipilih UsageStats + overlay karena app akan dirilis di Google Play. App tidak meminta izin SMS atau pembaca notifikasi.

## 4. Perilaku

### 4.1 Jadwal
- Isi: nama pelajaran, hari, jam mulai, durasi, niat belajar (satu kalimat), teknik belajar, daftar izin.
- Jadwal bisa diaktifkan atau dinonaktifkan. Jadwal yang waktunya bertumpuk ditolak saat disimpan **(usul)**.
- Peringatan muncul 5 menit sebelum mulai **(usul)**, lalu sesi mulai otomatis. Sejak peringatan muncul, jadwal itu tidak bisa diubah, dinonaktifkan, atau dihapus **(usul)**.
- Bila HP mati atau alarm terlewat saat jam mulai, sesi mulai terlambat untuk sisa waktunya **(usul)**.
- Daftar izin disimpan per jadwal. "Mulai sekarang" memakai daftar izin dari salah satu jadwal atau daftar baru **(usul)**.
- Riwayat sesi (selesai, dihentikan, terputus) disimpan di HP; belum ada layar riwayat di tahap 1 **(usul)**.
- Selama sesi: jadwal yang sedang berjalan, daftar izin, dan lama tunggu tidak bisa diubah **(usul)**.

### 4.2 Kunci
- Semua app diblokir kecuali daftar izin. Daftar kosong berarti kunci total.
- Selalu diizinkan: app telepon bawaan, app SMS bawaan, Kontak, WhatsApp (termasuk WhatsApp Business), dan panggilan darurat.
- Karena pengguna global, saat penyiapan (bukan saat sesi) WhatsApp boleh diganti satu app pesan lain **(usul)**.
- Penggantinya hanya app pesan yang dikenal dan terpasang (pilihanmu, 2026-12-04): Telegram (versi Play Store dan versi dari telegram.org), Signal, LINE, Messenger, Viber, WeChat, KakaoTalk, Zalo, dan imo. App lain yang sekadar bisa menerima teks tidak ditawarkan. Sebagian app itu punya linimasa, cerita, atau channel, dan bagian itu ikut terbuka bila dipilih.
- Layar panggilan bawaan pabrikan dan layar alarm jam yang sedang berbunyi tetap bisa dipakai **(usul)**.
- Membuka app terblokir langsung membawa pengguna kembali ke layar kunci, bukan hanya menutupinya, karena Android bisa menyembunyikan overlay di layar sistem. Layar kunci selalu mode gelap.
- Pengaturan HP dan pemasang/penghapus app diblokir selama sesi **(usul)**. Wi-Fi dan data tetap bisa diatur dari panel cepat.
- App Keamanan Xiaomi (`com.miui.securitycenter`) diblokir seperti Pengaturan dan tidak bisa dimasukkan ke daftar izin (disetujui 2026-12-04): di HP uji, halaman info app miliknya memuat Force stop, Uninstall, dan Clear data. App pengelola merek lain ditambahkan hanya setelah terlihat di perangkat.
- Notifikasi disenyapkan lewat Jangan Ganggu; panggilan, alarm, dan suara belajar tetap terdengar. Setelah sesi, app mengembalikan keadaan notifikasi seperti semula sejauh Android mengizinkan. Di Android 15 ke atas app memakai aturan Jangan Ganggu miliknya sendiri.
  - Di emulator Android 8, Jangan Ganggu manual yang berdurasi berubah menjadi tanpa batas waktu, dan sistem mencatatnya sebagai dinyalakan oleh app.
  - Di emulator Android 15, satu pengaturan efek visual (`SUPPRESSED_EFFECT_SCREEN_ON`) tetap tertinggal; dampaknya tidak terlihat.
  - Bila Jangan Ganggu milik pengguna sudah menyala dan membatasi panggilan, panggilan itu tetap senyap selama sesi (diuji di emulator Android 15: hanya kontak berbintang, penelepon tak dikenal tidak berdering).
- Restart HP tidak mengakhiri sesi: sisa sesi dilanjutkan setelah menyala.
- Sisa waktu dihitung dengan jam internal yang tidak terpengaruh perubahan jam HP; setelah restart memakai jam biasa.

**Batas yang harus diketahui pengguna:** app biasa tidak bisa membuat kunci yang mustahil ditembus. Safe mode, mencabut izin lewat jalan yang tidak terduga, atau mematikan HP tetap bisa melewatinya.

- **Tombol "Stop"** pada daftar app aktif di panel notifikasi (Android 13 ke atas) bisa mematikan app dalam beberapa ketukan. Alarm penjaga setiap 45 detik (`CoreConfig.GUARD_SECONDS`) menyalakan kunci kembali, jadi ada jeda; selang penjaga harus tetap di bawah 60 detik. Di emulator Android 15 jedanya 19,9, 45,6, dan 25,9 detik, lalu 10,9 dan 39,3 detik setelah jenis alarm penjaga diubah. Di HP asli pemulihan ini **belum diukur**. (Riwayat: dengan penjaga 60 detik yang lama, emulator menunjukkan sekitar 52 detik.)
- **Doze:** alarm penjaga tidak berjalan saat Doze, supaya tidak menghabiskan kuota alarm yang dibutuhkan akhir sesi. App yang mati saat Doze baru kembali saat HP bangun, dan sesinya bisa tercatat terputus. Doze sungguhan di HP asli **belum diuji** (HP uji tersambung ke charger).
- **Tanpa izin alarm exact**, alarm menjadi tidak tepat waktu: menurut jendela alarm di emulator (hitungan, bukan pengukuran), penjaga bisa terlambat sampai sekitar 79 detik dan alarm akhir sesi sampai sekitar 25 menit. Bila izin ini hilang saat sesi, kunci tetap menutup app dan sesi dicatat terputus.
- **Alarm terjadwal di HP asli** pernah terlambat: peringatan 5,7 detik dan mulai 17,3 detik (satu pengukuran, dengan charger; sebabnya belum dibuktikan).
- **"Paksa berhenti" (force-stop)** membatalkan alarm penjaga: kunci tidak kembali sampai app dibuka lagi, restart HP pun diperkirakan tidak menyalakannya (belum diuji), dan aturan Jangan Ganggu milik app tetap menyala sementara itu. Saat dibuka lagi, app mengunci kembali bila sesi masih berjalan, atau mengakhiri dan memulihkan Jangan Ganggu bila sesi sudah lewat.
- **Sematkan layar (screen pinning)** yang dimulai sebelum jadwal tetap bisa dipakai selama sesi (batas yang diterima). Setelah sekitar 10 detik kunci berhenti menutupinya dan sesi dicatat terputus (diuji di emulator Android 15); hal yang sama terjadi bila layar kunci tidak bisa terbuka karena sebab lain.
- **Menghindari jadwal** (dari pembacaan kode, belum diuji): sebelum peringatan muncul, jadwal masih bisa dimatikan atau didahului "Mulai sekarang". Mengubah jam atau zona waktu selama peringatan, menghapus data app, mencopot app, atau mencabut izin juga bisa menghindarinya.
- **Daftar terbaru:** di emulator dengan navigasi 3 tombol dan di HP asli yang diuji (navigasi gestur), kunci kembali. Di emulator Android 15 dengan navigasi gestur belum dipastikan: gesekan ke atas dikembalikan ke kunci, tetapi tidak bisa dibedakan dari gerakan Home.
- Gambar-dalam-gambar, layar terbagi, jendela mengambang, ruang kedua, dan app kloning juga bisa lolos.

Bila izin penting hilang saat sesi, app menampilkan peringatan dan mencatat sesi sebagai terputus **(usul)**.

### 4.3 Browser belajar
Karena izin per situs tidak bisa dipaksakan di browser lain, semua browser diblokir saat sesi, kecuali bila pengguna sengaja memasukkannya ke daftar izin (diberi peringatan) **(usul)**. Situs yang diizinkan dibuka di browser dalam app.

- **Situs:** domain yang didaftarkan beserta subdomainnya. Yang dibatasi hanya halaman dan dokumen bingkai; isi lain sebuah halaman bisa datang dari host mana pun (lihat batas di bawah).
- **Google:** hanya tersedia bila dimasukkan ke daftar izin jadwal itu **(usul)**. Halaman hasil pencarian boleh; tautan hanya terbuka bila domainnya terdaftar.
- Unduhan dan tautan ke app lain dimatikan. PDF tidak tampil di browser ini: unduh sebelum sesi dan izinkan pembaca PDF **(usul)**.
- Login akun Google di browser dalam app tidak didukung Google; situs yang butuh login itu tidak didukung.
- **Batas yang terukur di emulator** (`docs/superpowers/notes/2026-12-uji-bagian3.md`):
  - Iframe di situs yang diizinkan yang dialihkan server ke host lain memuat halaman tujuan itu, karena WebView tidak memberi tahu gerbang tentang pengalihan di dalam iframe. Yang diuji hanya satu pengalihan (`httpbin.org/redirect-to`, sekali). Dari pembacaan kode, belum diuji: bila situs yang diizinkan punya pengalihan terbuka, tiap tautan di bingkai itu yang lewat pengalihan tersebut juga tembus, jadi orang bisa menjelajah langkah demi langkah dari situs mana pun yang diizinkan dan menampilkan HTML tulisan pengguna. Dengan Google dinyalakan, bingkai tidak bisa langsung membuka halaman pencarian atau persetujuan Google lalu lewat pengalihannya: halaman itu tidak dimuat sebagai bingkai. Pengalihan terbuka di situs yang diizinkan tetap bisa membawa bingkai ke mana pun. Situs yang menolak dimuat di bingkai (`X-Frame-Options`, `frame-ancestors`) membatasinya; ini belum diuji. Menutupnya mungkin bisa, dengan gerbang mengambil sendiri dokumen bingkai (pengalihan dimatikan, cookie disalin); cara ini belum dibuat dan belum dicoba.
  - Gerbang hanya memeriksa dokumen. Gambar, skrip, CSS, video dan audio, `fetch`/XHR, WebSocket, dan isi `<object>`/`<embed>` yang tidak meminta `text/html` dimuat dari host mana pun. Halaman yang diizinkan dan penggunanya bisa menulis skrip (misalnya tempat uji kode) bisa menampilkan isi situs lain. Yang diuji hanya gambar dari host lain (dimuat); stylesheet dan sisanya belum diuji.
  - Formulir POST yang dijawab pengalihan 307/308 ke host lain: permintaannya sampai ke host itu dan halamannya sempat dimuat, lalu browser langsung kembali ke halaman sebelumnya.
  - Alamat di situs yang diizinkan diblokir bila query-nya memuat `|`, `{`, `}` atau `%` telanjang, atau path-nya memuat `%` telanjang.
  - Bila Google meminta verifikasi "unusual traffic" (`/sorry/`), pencarian diblokir; beranda Google tetap terbuka.

**YouTube (pemutar resmi saja)**

Dasarnya: `docs/superpowers/notes/2026-12-youtube-ketentuan.md`. YouTube melarang menyaring halaman youtube.com dan memblokir apa pun di dalam pemutar sematan.

- Yang bisa diizinkan: video dan playlist. Channel tidak bisa didaftarkan; sebagai gantinya daftarkan playlist milik channel itu.
- Alasannya: di emulator Android 15, daftar unggahan channel (`listType=user_uploads`) hanya jalan untuk username lama; nama, handle, dan ID channel menghasilkan error 150. Memutar ID playlist unggahan (`UU…`) secara langsung belum diuji dan tidak dipakai.
- Halaman youtube.com tidak pernah dibuka di browser dalam app. Beranda, pencarian, dan Shorts tidak dibuka.
- App menampilkan daftar milikmu sendiri berisi video dan playlist yang didaftarkan. Mengetuknya membuka pemutar resmi.
- Tautan YouTube yang diketuk di browser belajar: video terdaftar diputar; tautan yang membawa playlist terdaftar memutar playlist itu; selain itu, termasuk tautan channel, diblokir.
- Tidak ada pengecekan pemilik video dan tidak memakai oEmbed.
- Pemutar tidak diubah, ditutupi, atau diblokir. Hanya parameter terdokumentasi yang dipakai (misalnya `rel=0`), dan app mengirim identitasnya lewat Referer `https://<applicationId>`.
- **Batas yang harus dikatakan kepada pengguna:** dari dalam pemutar masih bisa berpindah ke video lain (video terkait, layar akhir, kartu). Yang dibatasi hanya titik mulainya.
- Tautan keluar dari pemutar (judul, logo) diteruskan ke sistem, lalu kunci memperlakukannya seperti app lain. Apakah YouTube menerima ini tidak disebut di sumber yang dibaca.
- Video yang pemiliknya melarang sematan tidak bisa diputar.
- Aplikasi YouTube diblokir selama sesi, kecuali pengguna sengaja mengizinkannya (diberi peringatan).
- **WebView minimum:** pemutar YouTube hanya dibuka bila Android System WebView memenuhi versi minimum; syarat ketukan tidak dimatikan. Di emulator Android 8 dengan WebView bawaan 58 pemutar tidak mau memulai (tanpa error 152/153, jadi bukan karena Referer); WebView 124 di Android 15 jalan. Angka minimumnya ditetapkan lewat uji dan disimpan di konfigurasi: sekarang versi utama **124** (`CoreConfig.MIN_WEBVIEW_MAJOR`) **(usul)**. Hanya 58 (gagal) dan 124 (jalan) yang diukur; versi di antaranya belum diuji, jadi angka ini mungkin terlalu tinggi.
- Bila versinya kurang, hanya bagian YouTube yang dinonaktifkan, dengan petunjuk memperbarui Chrome atau Android System WebView di luar sesi (di Android 8 dan 9 WebView biasanya disediakan Chrome) **(usul)**. HP yang tidak bisa memperbaruinya tidak mendapat YouTube.

**Yang berbeda dari rencana atau baru diketahui saat bagian 3 dibangun** (2026-12-05; belum kamu setujui):

- Halaman selalu dimuat lewat `https`: alamat `http` dinaikkan ke `https`. Situs yang tidak punya `https` tidak bisa dibuka. Bila server mengalihkan halaman ke alamat `http`, yang ditampilkan pesan "Diblokir", tidak dinaikkan lagi: server yang mengirim `https` kembali ke `http` akan membuat halaman dimuat ulang tanpa henti. Alamat `http` yang diketik atau diketuk tetap dinaikkan.
- Di editor, alamat situs dan tautan YouTube yang sudah diketik tetapi belum ditambahkan ikut ditambahkan saat "Selesai" atau Back. Bila ditolak, editor tetap terbuka dengan alasannya. Petunjuk di bawah kolom situs meminta domain utama (misalnya `wikipedia.org`, bukan `en.wikipedia.org`), karena situs bisa mengarahkan HP ke subdomain lain.
- Browser dan pemutar tidak berkedip putih sebelum halaman pertama tampil: browser tidak terlihat (yang tampak latar gelap kunci) sampai halaman pertamanya tampil, lalu memakai latar putih bawaan WebView, supaya halaman tanpa latar sendiri tetap terbaca. Pemutar berlatar hitam.
- Entri luas seperti `co.id` diberi peringatan, tidak punya tombol di layar kunci (alamatnya diketik), dan tidak membuka domain Google **(usul)**.
- Halaman pencarian Google per negara (`google.co.id/search`) tetap diblokir; tombol Google membuka `google.com` **(usul)**.
- Dari pembacaan kode, belum diuji: dengan Google dinyalakan, apa pun yang Google tampilkan di `google.com/search` ikut terbuka, dan semua halaman `consent.google.com` lolos. Subdomain Google yang didaftarkan sendiri sebagai situs (misalnya `m.google.co.id`) terbuka tanpa sakelar Google. Halaman pencarian dan persetujuan Google hanya dibuka sebagai halaman utama, tidak pernah sebagai dokumen bingkai (diuji di tes unit dan tes perangkat).
- Di dalam bingkai, satu-satunya pengecualian YouTube adalah sematan video atau playlist yang terdaftar.
- Daftar unggahan (`UU…`) ditolak seperti channel. Playlist campuran otomatis (`RD…`) masih bisa didaftarkan, padahal isinya bisa terus bertambah (dari pembacaan kode, belum diuji) **(usul)**.
- Home saat video jalan menjeda video dan pemutar tetap terbuka; mematikan layar menutup pemutar (diuji di emulator Android 15).

### 4.4 Berhenti lebih awal
Tunggu 2 menit (bisa diatur di Pengaturan, di luar sesi), lalu ketik ulang niat belajar. Perbandingan mengabaikan huruf besar-kecil dan spasi berlebih, serta memaafkan beda bentuk apostrof, satu titik di akhir, dan harakat Arab (diputuskan 2026-12-04). "Lanjut belajar" tetap tombol utama. Meninggalkan layar mengulang hitungan **(usul)**: Home, membuka app lain (termasuk panggilan darurat), dan layar mati menutup layar berhenti, jadi hitungannya mulai lagi. Home tetap terhitung walau kunci langsung kembali ke depan. Menarik panel notifikasi tidak mengulangnya.

### 4.5 Kuis teknik belajar
12 pertanyaan pilihan ganda **(usul)**, bisa dilewati dan diulang. Yang ditanyakan: tujuan belajar, jenis materi, lama bisa fokus, cepat lupa atau tidak, jarak ke ujian, jumlah mata pelajaran, cara mengecek pemahaman, gangguan utama, waktu belajar yang tersedia, kebiasaan menunda, kemampuan menjelaskan ulang, dan jenis soal yang sulit.

Hasil: satu teknik utama dan satu pendukung dari active recall, spaced repetition, Pomodoro, teknik Feynman, latihan soal, dan selang-seling materi (interleaving). Tiap hasil berisi alasan, tiga langkah, dan durasi sesi yang disarankan. Pertanyaan, bobot nilai, dan teks hasil disimpan sebagai file data dua bahasa, bukan di dalam kode. Bila nilai seri, dipakai urutan prioritas yang ditulis di file data.

Kuis ini panduan, bukan alat ukur yang tervalidasi, dan app mengatakannya. Isi kuis (pertanyaan, bobot, teks hasil) saya tulis, lalu kamu periksa **(usul)**.

**Untuk apa kuis ini** (ditegaskan 2026-12-05): jawabannya menjadi bahan analisis AI, yang lalu menyarankan teknik belajar untuk pengguna. AI baru ada di tahap 3. Di tahap 1 saran dihitung di HP dengan bobot di file data, tanpa internet, dan app tidak menyebutnya sebagai analisis AI.

**Jawaban disimpan:** tiap kuis yang selesai disimpan di HP sebagai versi kuis, tanggal, dan pilihan untuk tiap pertanyaan yang dijawab (id pertanyaan dan id pilihan, bukan teksnya), supaya tahap 3 bisa menganalisisnya walau teks kuis sudah berubah. Yang disimpan hanya pengisian terakhir **(usul)**. Tidak ada yang dikirim keluar HP di tahap 1. Pengiriman ke AI di tahap 3 butuh persetujuan pengguna lebih dulu, dirancang di tahap itu.

**Pendekatan yang dipertimbangkan:** (A) saran sementara dari bobot dan jawaban disimpan untuk tahap 3; (B) AI sejak bagian 4, yang berarti server tahap 3 harus dibuat lebih dulu, ada biaya per pemakaian, kuis butuh internet, dan jawaban (mungkin dari anak di bawah umur) keluar dari HP. Kunci AI tidak bisa ditaruh di app karena repo dan APK-nya publik. Dipilih A pada 2026-12-05.

**Jeda istirahat:** bila teknik pada jadwal punya jeda (misalnya Pomodoro), sesi terbagi menjadi fase belajar dan fase istirahat. Kunci tetap menyala selama istirahat. Panjang fase ada di file data teknik dan bisa diubah per jadwal sebelum sesi **(usul)**. Istirahat terhitung di dalam durasi sesi **(usul)**. Bunyi singkat menandai pergantian fase **(usul)**.

**Yang diputuskan atau baru diketahui saat bagian 4 dibangun** (2026-12-05; semuanya **(usul)** dan bisa kamu batalkan). Bagian 4 ada di cabang `tahap1-bagian4`, belum digabung. Hasil uji emulator: `docs/superpowers/notes/2026-12-uji-bagian4.md`.

1. Kuis bisa dilewati seluruhnya ("Lewati kuis") atau per pertanyaan ("Lewati pertanyaan ini"). **(usul)**
2. Saran hanya bila minimal 6 pertanyaan dijawab (`min_answered` di file data); kalau kurang, tidak ada saran dan pengguna memilih teknik di jadwal. **(usul)**
3. Urutan seri seperti draf: `active_recall`, `spaced_repetition`, `practice_questions`, `interleaving`, `feynman`, `pomodoro`. **(usul)**
4. Pomodoro yang hanya menjadi teknik pendukung tidak membagi sesi; yang membagi hanya teknik yang dipilih di jadwal. **(usul)**
5. Sesi boleh berakhir di tengah atau sesudah istirahat; durasi tidak dibulatkan ke putaran utuh. **(usul)**
6. Tidak ada varian fase pendek sekarang; panjang fase bisa diubah per jadwal sebelum sesi. **(usul)**
7. Nama "Teknik Feynman" dipertahankan, dengan penjelasan sederhana dari draf. **(usul)**
8. Saran lama sesi hanya saran, tidak dipendekkan menurut jawaban P9. **(usul)**
9. Tidak ada tautan sumber penelitian di app. **(usul)**
10. Uji teks dengan pelajar di luar rencana ini. **(usul)**
11. Teks antarmuka (judul, tombol, penegas) ada di `values/` dan `values-in/`; isi kuis (pertanyaan, pilihan, teks hasil) ada di file data, karena spec §4.5 meminta satu file data dua bahasa. Bahasa isi dipilih lewat string `quiz_content_language` (`en`/`id`), jadi mengikuti bahasa app tanpa membandingkan kode lokal. **(usul)**
12. "Lewati kuis" di tengah jalan membuang jawaban sementara dan tidak menyimpan apa pun; jawaban tersimpan sebelumnya tetap. Kuis yang sampai akhir disimpan bila minimal satu pertanyaan dijawab, walau di bawah 6 (tanpa saran). **(usul)**
13. Waktu disimpan sebagai epoch milidetik (`completedAt`), bukan hanya tanggal. **(usul)**
14. Id pertanyaan stabil untuk tahap 3: `goal, material, focus, forgetting, exam, subjects, checking, distraction, time, starting, explaining, hard_questions` (P1–P12); id pilihan `a`–`d`. **(usul)**
15. Pembuka kuis menyebut bahwa jawaban hanya disimpan di HP ini. **(usul)**
16. Sesudah penyiapan izin pertama kali, kuis langsung tampil (bisa dilewati); sesudahnya lewat tombol di Beranda. Bila jawaban tersimpan masih versi yang sama, tombol itu membuka hasilnya dulu, dengan tombol "Ulangi kuis". **(usul)**
17. Jadwal baru dan "Mulai sekarang" memilih teknik utama hasil kuis terakhir sebagai bawaan; tanpa saran, bawaannya "Tanpa teknik". **(usul)**
18. "Mulai sekarang" juga punya pilihan teknik dan fase, dan chip "salin dari jadwal" ikut menyalinnya. **(usul)**
19. Irama fase mengikuti jendela sesi: sesi terjadwal yang mulai terlambat masuk di tengah putaran, dan restart HP tidak mengulang putaran. **(usul)**
20. Bunyi: `ToneGenerator` di aliran media (lolos Jangan Ganggu app di Android 9+ dan tidak disenyapkan di Android 8), volume `CoreConfig.PHASE_TONE_VOLUME`, tanpa getar (getar butuh izin baru). Tidak ada bunyi saat sesi mulai atau selesai, atau pada pembacaan pertama sesudah app hidup lagi. **(usul)**
21. Bunyi diatur timer `Handler` di `LockService` yang dipasang tepat di batas fase, dan fase juga diperiksa di setiap alarm penjaga. Timer `Handler` berhenti saat CPU tidur (layar mati, tanpa wakelock), jadi dengan layar mati bunyi bisa terlambat sampai sekitar `CoreConfig.GUARD_SECONDS` (45 detik); saat Doze bunyi menunggu HP bangun. Tidak ada alarm `AlarmManager` baru, karena kuota while-idle disimpan untuk akhir sesi. Bunyi tepat waktu dengan layar mati butuh izin baru `WAKE_LOCK`; itu pilihan pemilik dan tidak dibuat di sini. **(usul)**
22. Panjang fase 1–120 menit (`CoreConfig.MIN_PHASE_MINUTES`, `MAX_PHASE_MINUTES`). **(usul)**
23. Layar selesai tetap menulis "N menit belajar" untuk seluruh sesi, termasuk istirahat (spec: istirahat terhitung di dalam sesi). **(usul)**
24. Id teknik yang tersimpan tetapi tidak ada lagi di file data tampil sebagai "Tanpa teknik"; `breakPlan` yang tersimpan tetap dipakai sesi sampai jadwal disimpan ulang. **(usul)**

**Batas yang harus diketahui:**

- Bunyi diatur timer di service yang berhenti saat CPU tidur. Dengan layar mati bunyi bisa terlambat (rancangannya sampai sekitar 45 detik, jarak alarm penjaga), dan saat Doze bunyi menunggu HP bangun. Belum diukur di HP asli.
- Apakah bunyi terdengar belum diketahui: di emulator tanpa layar yang terbukti hanya app memutar nada di aliran media. Pindah ke aliran alarm belum diputuskan.
- Kuis yang diulang dan diselesaikan dengan 1-5 jawaban mengganti hasil lama.
- Label fase hanya ada di layar kunci utama.
- Isi kuis masih draf yang belum kamu baca.

### 4.6 Suara
Tiga sumber terpisah, masing-masing punya volume dan bisa digabung:
- **File sendiri:** pilih file atau folder audio di HP; putar, jeda, berikutnya, ulang.
- **Ambience online:** hujan, hutan, kafe. Alamat file ada di file konfigurasi; hanya rekaman berlisensi bebas (CC0), dicari oleh pembangun dan disimpan di hosting statis gratis seperti GitHub Releases **(usul)**. Saat offline, bagian ini dinonaktifkan dengan keterangan.
- **Noise:** brown, pink, white, dibuat langsung oleh app tanpa internet **(usul)**.

Suara tetap jalan saat layar mati.

**Yang diputuskan atau baru diketahui saat bagian 5 dibangun** (2026-12-05). Diverifikasi **di emulator saja** (Android 15 dan Android 8). Pemilik memilih melewati uji di HP asli untuk sekarang; daftar yang masih terbuka ada di hasil uji: `docs/superpowers/notes/2026-12-uji-bagian5.md`.

Keputusan pemilik:

- Izin `WAKE_LOCK` ditambahkan, hanya untuk memutar suara, dan hanya dipegang selama sesuatu diputar. Bunyi pergantian fase tidak pernah memegang wake lock.
- Ambience: rekaman CC0 (hujan, hutan, kafe), diunggah ke GitHub Releases repo publik ini, lisensi tiap rekaman diperiksa. Tiga rekaman diunggah ke rilis `ambience-v1`, dan `ambience.json` berisi alamatnya. Bila daftarnya kosong, panel menulis "Ambience belum tersedia."
- Uji di HP asli dilewati untuk sekarang dan bukan syarat merge.
- (2026-12-06) Tiap rekaman ambience diunduh sekali, lalu diputar dari cache, termasuk di putaran dan sesi belajar berikutnya. File pengguna sendiri tidak disalin.

Temuan:

- Jangan Ganggu app sudah meloloskan suara media, jadi aturannya tidak diubah. Di Android 15+, Jangan Ganggu milik pengguna yang lebih ketat (senyap total) tetap membisukan suara belajar (dibaca dari kode dan dokumentasi, belum diuji).
- Manifest gabungan: Media3 membawa `ACCESS_NETWORK_STATE` (izin normal, tanpa dialog; kode app tidak memakainya) dan `WAKE_LOCK`. Daftar izin gabungan ada di hasil uji.
- Pemutar YouTube di kunci tidak bisa diandalkan meminta fokus audio, jadi membuka pemutar menjeda semua suara dan tidak melanjutkannya.
- Ambience tanpa cache diunduh ulang tiap putaran (diukur: sekitar 10 MB tiap putaran WAV 54 detik, kira-kira 11 MB per menit). Sudah diganti cache pada 2026-12-06: di emulator, sesudah berkas lengkap tersimpan, putaran dan sesi berikutnya tidak menambah byte yang berarti.
- Saat offline, bagian ambience tidak dinonaktifkan: sesudah Putar, panel menulis bahwa ambience tidak bisa dimuat, dan Putar bisa diketuk lagi. Sejak 2026-12-06 rekaman yang sudah terunduh lengkap tetap terputar saat offline.
- Di Android 8, sesudah panggilan masuk volume file dan ambience kembali ke penuh, tidak mengikuti slider (gagal uji pada `bbc7e43`). Diperbaiki: volume ditulis ulang, sekali lagi 500 ms sesudah fokus audio kembali; lulus di emulator untuk file pada `05cb6d9`, ambience tidak diuji ulang. Sisa dari bagian 5: [catatan bawaan](../notes/2026-12-bawaan-bagian-5.md).
- Tiga rekaman Ogg dari rilis `ambience-v1` terputar di emulator Android 15 dan 8. Item uji Ogg lain pernah dijawab server 416 lalu 429; sebabnya belum diketahui.

Keputusan pembangun, semuanya **(usul)** dan bisa kamu batalkan:

1. Suara hanya diputar selama sesi, dari layar kunci; layar "Suara belajar" hanya mengatur daftar file, tanpa pratinjau. **(usul)**
2. Tombol "Suara" membuka panel di dalam layar kunci, dengan "Kembali ke kunci". **(usul)**
3. Folder dibaca tidak rekursif: hanya file `audio/*` langsung di dalamnya, urut nama, paling banyak 500. **(usul)**
4. Paling banyak 20 pilihan (file atau folder); izin baca yang tidak dipakai lagi dilepas. **(usul)**
5. Tombol pemilih nonaktif sejak peringatan 5 menit sampai sesi selesai. **(usul)**
6. "Ulang" berputar Mati, Semua, Satu; bawaannya Semua. **(usul)**
7. Volume awal: file 70, ambience 50, noise 40; kurva `gain = (v/100)²`. **(usul)**
8. Noise bawaan brown; ambience bawaan item pertama. **(usul)**
9. Tiap item ambience memuat `license` (harus `CC0-1.0`) dan `source` (`https`); alamat harus `https`, host tidak dibatasi. **(usul)**
10. Daftar ambience kosong atau rusak tampil sebagai "Ambience belum tersedia.", tanpa tombol. **(usul)**
11. Ambience disimpan di cache app, paling banyak 20 MB, yang paling lama tidak dipakai dibuang dulu; salinan dihapus sesudah galat pemutar selain jaringan putus atau habis waktu; bila cache tidak bisa dibuka, di-stream seperti biasa. Gagal memuat menjeda sumber itu dengan keterangan; panel menulis "Memakai internet." **(usul)**
12. `ACCESS_NETWORK_STATE` dari manifest Media3 dibiarkan. **(usul)**
13. Pengecilan suara sesaat (ducking) diserahkan ke sistem. **(usul)**
14. Fokus audio ditolak (misalnya saat panggilan): tidak ada yang diputar, dengan keterangan. **(usul)**
15. Wake lock dipegang `ExoPlayer` untuk file dan ambience; noise memegang wake lock sendiri dengan batas waktu sisa sesi ditambah satu menit. **(usul)**
16. Suara milik satu sesi; sesi berikutnya tidak membawa suaranya. **(usul)**
17. Volume disimpan saat slider dilepas; pilihan lain saat dipilih. **(usul)**
18. Masalah suara hanya ditulis di panel, tanpa notifikasi kedua. **(usul)**
19. Noise tanpa fade; jeda bisa terdengar "klik". **(usul)**
20. Sumber yang dijeda pengguna saat fokus hilang sementara tidak ikut dilanjutkan saat fokus kembali. **(usul)**

**Batas yang harus diketahui:**

- Apakah suara terdengar, juga dengan layar mati lama, Doze, penghemat baterai pabrikan, earphone dicabut, dan panggilan sungguhan, belum diketahui.
- Android 17 dan review Google Play untuk audio di service `specialUse` tanpa jenis `mediaPlayback` belum diperiksa.
- Ambience memakai kuota saat pertama diunduh (dan lagi bila salinannya terhapus); rekaman yang belum terunduh lengkap bisa berhenti bila internet hilang. HP boleh menghapus cache saat ruang menipis.
- Browser belajar tidak menjeda suara app bila halaman tidak meminta fokus; dua suara bisa bertumpuk (belum diuji).
- Noise memegang wake lock selama diputar, jadi baterai lebih boros.
- Kuota izin URI sistem dibagi dengan semua pilihan; app membatasi 20.
- Tidak ada pratinjau di luar sesi, kontrol di notifikasi, fade, atau folder rekursif.

### 4.7 Bahasa dan layar
- Indonesia dan Inggris, dipilih saat pertama buka dan bisa diganti. Bila bahasa HP bukan Indonesia, bawaannya Inggris **(usul)**.
- Layar: sambutan dan bahasa, penyiapan izin, kuis, hasil, beranda, edit jadwal, peringatan, sesi, browser belajar, berhenti lebih awal, sesi selesai, pengaturan.
- Palet dan aturan warna mengikuti `docs/figma-prompt.md`. Desain Figma yang ada berukuran laptop, jadi dipakai sebagai acuan gaya; tata letak HP dibuat mengikuti gaya itu **(usul)**.

## 5. Bagian teknis

- Kotlin, Jetpack Compose, Android 8.0 (API 26) ke atas (diturunkan dari Android 10 atas permintaan pengguna, 2026-12-03).
- **Mesin sesi:** satu foreground service dan alarm penjaga; satu sumber kebenaran status sesi yang disimpan di HP. Setelah restart, kunci dilanjutkan tetapi musik tidak diputar otomatis. Jenis service untuk Android 14 ke atas kemungkinan `specialUse`, yang perlu pernyataan di Play Console; harus diverifikasi.
- **Deteksi:** UsageStatsManager diperiksa berkala (interval ada di konfigurasi) dan overlay.
- **Daftar app terpasang:** memakai `<queries>` untuk intent peluncur, bukan izin `QUERY_ALL_PACKAGES`.
- **Jadwal:** AlarmManager dengan `SCHEDULE_EXACT_ALARM` yang diberikan pengguna, dijadwalkan ulang setelah restart, pembaruan app, atau perubahan jam.
- **Notifikasi:** NotificationManager (akses Jangan Ganggu).
- **Browser:** WebView dengan pemeriksaan alamat.
- **Suara:** Media3 untuk file dan ambience; AudioTrack untuk noise.
- **Data:** disimpan lokal.
- **Konfigurasi:** semua angka yang bisa disetel (lama tunggu, waktu peringatan, interval periksa, volume awal, alamat ambience) di satu tempat.

**Penyiapan izin** (layar pandu, tiap izin dijelaskan): akses penggunaan, tampil di atas app lain, Jangan Ganggu, alarm presisi, notifikasi, pengecualian penghemat baterai, dan petunjuk autostart sesuai merek HP. Jadwal tidak bisa diaktifkan sebelum izin wajib lengkap.

## 6. Pembagian app

Sasarannya publik global, jadi rilis lewat **Google Play** **(usul)**. Uji sendiri memakai pemasangan lewat kabel (ADB).

- Perlu akun developer Google Play (biaya sekali bayar, pemiliknya harus berusia 18 tahun ke atas).
- Akun pribadi baru perlu uji tertutup dengan sejumlah penguji selama 14 hari sebelum boleh rilis.
- Perlu kebijakan privasi dan formulir keamanan data, walau app tidak mengumpulkan data. Pemutar YouTube mengirim data ke YouTube, jadi harus ikut dijelaskan.
- Karena memakai pemutar YouTube: app menampilkan tautan ketentuan YouTube (https://www.youtube.com/t/terms), ketentuan app menyatakan pengguna terikat padanya, dan kebijakan privasi menyebut pemakaian YouTube API Services.
- Usia sasaran di Play ditetapkan 13 tahun ke atas **(usul)**; pilihan ini menentukan apakah kebijakan Keluarga berlaku.
- Izin akses penggunaan, overlay, alarm presisi, dan foreground service harus dijelaskan alasannya di Play Console dan di dalam app.
- Semua merek HP harus ditangani, tidak hanya merek yang kita punya.

Syarat Play di atas dari pengetahuan saya dan harus dicek ulang sebelum rilis.

## 7. Risiko yang harus diuji

1. Panggilan WhatsApp mungkin tetap senyap saat Jangan Ganggu, karena bukan panggilan telepon biasa. Bila terbukti, penyiapan meminta pengguna menambahkan WhatsApp sebagai pengecualian.
2. Penghemat baterai pabrikan bisa mematikan service sehingga jadwal tidak mulai.
3. Tombol "Stop" di daftar app aktif: seberapa cepat alarm penjaga menyalakan kunci kembali.
4. Jeda deteksi membuat app terblokir terlihat sekilas.
5. Pemutar sematan YouTube di WebView perlu alamat asal (referer) yang benar agar bisa memutar.
6. Daftar unggahan channel di pemutar resmi (`listType=user_uploads`) mungkin tidak jalan untuk channel yang hanya punya handle.
7. Selesai: ketentuan YouTube dibaca 2026-12-03; penyaringan halaman dan pemutar tidak dipakai.
8. Dicabut: pengenalan Short tidak lagi diperlukan.
9. Khusus pemasangan lewat ADB atau file APK (uji coba): Android bisa membatasi izin tertentu ("pengaturan terbatas") dan Play Protect bisa memperingatkan.

Hasil uji emulator 2026-12-04 (bukan HP asli; rinciannya di `docs/superpowers/notes/2026-12-uji-emulator.md`):
- Risiko 3: dengan penjaga 60 detik yang lama, Stop pulih di emulator dalam sekitar 52 detik. Penjaga sekarang 45 detik; di emulator Android 15 Stop pulih dalam 19,9, 45,6, dan 25,9 detik, lalu 10,9 dan 39,3 detik setelah jenis alarm penjaga diubah. Di HP asli pemulihan ini belum diukur. Setelah force-stop kunci tidak kembali (batasnya ditulis di §4.2).
- Risiko 5: lulus di Android 15, gagal di Android 8 dengan WebView 58 (diputuskan: versi WebView minimum, §4.3).
- Risiko 6: gagal; channel diganti playlist (§4.3).
- Risiko 1 dan penghemat baterai pabrikan (risiko 2) belum diuji.

Rencana implementasi dimulai dengan uji coba kecil di HP asli untuk risiko 1, 2, 3, 5, dan 6.

Mac dengan RAM 8 GB membuat emulator berat. JDK 17 (Homebrew) dan `adb` (di folder SDK) sudah ada tetapi tidak di PATH; Android Studio tidak diperlukan. Pengujian butuh HP Android asli.

## 8. Pengujian

- Tes otomatis untuk logika: jadwal berikutnya, tumpang tindih, sisa waktu (termasuk restart dan jam diubah), fase belajar dan istirahat, aturan izin app, alamat, dan YouTube, penilaian kuis, pencocokan niat.
- Daftar periksa manual di HP asli untuk kunci, izin, restart, Jangan Ganggu, panggilan, suara, dan dua bahasa.

## 9. Diserahkan ke pembangun

Struktur modul, pustaka penyimpanan, navigasi, susunan kalimat antarmuka, dan rincian tampilan HP.
