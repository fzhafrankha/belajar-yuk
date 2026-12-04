# Bawaan dari bagian 1 untuk rencana bagian 2 dan 3

Temuan review bagian 1 yang belum dikerjakan karena kodenya belum punya pemakai. Rencana bagian 2 dan 3 harus mengambilnya.

## Bagian 2: mesin sesi dan kunci (kerjakan lebih dulu)

- Dari uji emulator (`2026-12-uji-emulator.md`): saat app dibuka setelah dimatikan paksa, pasang kembali kunci atau pulihkan Jangan Ganggu (spec §4.2). Selang penjaga di bawah 60 detik, ditetapkan setelah diuji saat Doze.
- Jangan anggap `event.timeStamp` milik `UsageStats` sebagai waktu dinding yang tepat. Di Android 8 perubahan Jangan Ganggu tidak berlaku seketika.
- Dialer darurat, layar panggilan pabrikan, dan layar alarm berbunyi harus ada di daftar yang tidak diblokir (app uji tidak memasukkannya).
- Teks antarmuka tidak boleh menjanjikan panggilan selalu berdering (spec §4.2). `docs/figma-prompt.md` masih memuat kalimat itu.
- `isFrozen` mengabaikan `notBefore` dan `handledStart`: jadwal yang disimpan di tengah jamnya tidak mengunci tetapi tidak bisa diubah sampai jendelanya habis.
- Catatan sesi berjalan harus menyimpan `windowStart` (itulah nilai `handledStart`). Lama sesi yang mulai terlambat = `window.end - sekarang`, bukan `durationMinutes`.
- Selama sesi berjalan, sumber kebenaran adalah sesi tersimpan dan `remaining()`; `dueWindow` hanya untuk memulai. Jangan menghitung ulang jendela sesudah zona waktu berubah.
- `handledStart` dibandingkan persis: pindah zona waktu bisa membuat kejadian yang sama jatuh tempo lagi. Simpan juga akhir jendelanya.
- Saat jam melompat karena DST, dua jadwal yang bersebelahan bisa jatuh tempo bersamaan. Jam mulai disimpan sampai menit saja.
- Sesudah restart hanya jam biasa yang tersedia: jangkarkan lagi ke jam internal pada saat pertama terlihat. Tolak `length` negatif saat memuat data.
- `elapsedMillis` harus dari `SystemClock.elapsedRealtime()`, `bootCount` dari penghitung boot asli.
- Set "selalu diizinkan" mengalahkan blokir keras: jangan pernah memasukkan Pengaturan atau pemasang app ke sana. Pemilih app pesan menolak keduanya dan app yang bukan pengirim pesan.
- `system` harus memuat paket panggilan darurat secara tersurat dan tetap bisa menelepon bila app telepon bawaan tidak terbaca. `hardBlocked` butuh nama paket Pengaturan dan pemasang per merek.
- `minSdk` 26: kategori mode senyap untuk alarm dan media baru ada di API 28, jadi uji mode senyap terpisah di Android 8. Data zona waktu HP lama bisa usang; simpan dan tampilkan jadwal memakai zona perangkat, jangan menanam ID zona baru.
- Niat disimpan hanya bila `intentionMatches(teks, teks)` benar.
- Diputuskan 2026-12-04: beda apostrof, titik akhir, dan harakat dimaafkan (spec §4.4).
- Layar nyata pertama harus menangani inset (edge-to-edge) dan memilih tema. Di emulator API 35, `Text` placeholder ada di posisi [0,0], tertutup status bar dan action bar bawaan.

## Bagian 3: browser belajar dan YouTube

- Domain beraksara non-Latin belum bisa didaftarkan (`java.net.IDN`). Peringatkan saat menambah domain seperti `co.id`.
- Izin per channel dicabut 2026-12-04 (spec §4.3). `PlayChannelUploads`, `channelKeys`, dan tesnya di `:core` tidak punya pemakai lagi: hapus, atau jadikan tautan channel diblokir. Butir tentang kunci channel di bawah gugur.
- Pemutar hanya dibuka bila WebView memenuhi versi minimum (spec §4.3). Rencana harus memuat uji untuk menetapkan angkanya (58 gagal, 124 jalan) dan tampilan saat versinya kurang.
- WebView memeriksa ulang setiap navigasi, redirect, dan muatan iframe. Tanpa ini, gerbangnya bisa dilewati.
- Muat target hasil `unwrapGoogleRedirect`, bukan alamat `google.com/url`. Pertimbangkan `isSiteAllowed` mengembalikan alamat yang harus dimuat.
- Untuk tautan YouTube: pangkas spasi dan buka bungkus redirect Google sebelum `parseYouTube`. Hasil `null` diteruskan ke aturan situs atau diblokir, tidak pernah diizinkan.
- URL pemutar dibangun dari `YouTubeDecision`, bukan dari tautan asli. Kunci channel di-encode atau dipetakan sebelum masuk URL.
- Kunci channel yang didaftarkan harus hasil `parseYouTube` (huruf kecil, NFC). Bila `@Nama` disimpan mentah, tautan yang benar ikut diblokir.
- `/channel//videos` terurai sebagai kunci `channel/videos`; hanya berputar bila kunci itu terdaftar, jadi tolak saat pendaftaran.
- `/embed/videoseries?list=...` sekarang diblokir. Bila perlu, urai sebagai playlist.
- Halaman pencarian Google per negara (misalnya `google.co.id`) tidak tercakup sakelar Google.
- Tes `:core` di ART (2026-12-03): emulator API 35, 53/53 lolos; emulator API 26 (`minSdk`), 51/53. Dua tes Nuuk gagal di API 26 karena `tzdata2017b` belum mengenal `America/Nuuk`. Ubah tes menjadi `androidTest` agar bisa diulang.

## Bawaan dari bagian 2 (ditunda 2026-12-04)

Temuan review bagian 2 yang belum dikerjakan. Tidak ada yang kritis menurut review akhir.

### Perilaku

- `Store.warned` hanya menyimpan satu kunci: jadwal kedua yang diperingatkan bisa membuat peringatan yang sudah ditutup berbunyi lagi.
- Pemilih jam di editor jadwal terbuka sendiri sesudah masa beku selesai.
- `remaining()` mengunci terlalu lama bila HP restart dengan jam mundur (bisa melewati akhir jendela).
- App yang diatur "Restricted" di pengaturan baterai tidak terdeteksi; jadwal bisa tidak pernah mulai. Periksa `ActivityManager.isBackgroundRestricted()` (API 28+).
- `startForeground` yang ditolak tidak memunculkan peringatan: sesi berjalan tanpa kunci, lalu tercatat terputus.
- Peringatan izin hilang tidak pernah dibatalkan sesudah izin kembali.
- Menit belajar kurang hitung sesudah restart di tengah sesi (awal riwayat = waktu restart). Entri `INTERRUPTED` jangan dihitung sebagai waktu belajar di tahap 2.
- Drive, Gmail, dan app sosial yang menerima kiriman teks masih bisa dipilih sebagai app pesan. App Google masih bisa masuk daftar izin sesi tanpa peringatan browser.
- Pemeriksaan layar 2 Hz tetap berjalan saat layar mati (boros baterai).
- Kolom ketik ulang niat menerima tempel. Layar selesai hilang saat rotasi atau bila sesi berikutnya langsung menyusul.

### Tampilan, aksesibilitas, tes, dokumen

- Di Pengaturan, kalimat "sesi berjalan atau segera mulai" tampil dua kali saat jadwal diperingatkan; komentar "Said once" jadi salah.
- `MessengerChoiceTest` tidak menjangkau `messengerPackages`: tes tetap lolos tanpa perbaikan app Google.
- Spec §4.2 masih menyebut 52 detik dengan penjaga 60 detik; belum memuat angka 45 detik dan batas baru.
- `2026-12-uji-bagian2.md` masih memuat pernyataan usang (Step 5 mengukur penjaga lama; alarm presisi dan kuota disebut belum diputuskan). Betulkan sebelum Bagian 3.
- Aksesibilitas: pesan terkunci tidak diumumkan, label sakelar dan slider, pilihan bahasa di editor.
- Celah tes: sambungan sinkronisasi (catat sebelum hapus), `lockSettled`, `frozenSchedules`, tripwire watchdog di polling, penanda layar selesai.
- Daftar lengkap catatan kecil per tugas ada di ledger lokal (tidak ikut git); yang di atas adalah ringkasannya.

### Belum diuji di perangkat

- Teks R44 di Pengaturan; kembali ke WhatsApp bila app pesan tersimpan tidak lagi boleh; perbaikan riwayat 1970.
- Android 8 untuk perbaikan penjaga, izin, pemilih app pesan, dan layar kunci saat app di depan.
- Pemulihan sesudah alarm presisi dicabut saat tidak ada activity app di task; penjaga di bawah batas app standby.
- Sesi Doze 60 menit yang sungguhan.

## Bawaan dari uji HP asli (2026-12-04)

Sumber: `2026-12-uji-hp-asli.md`.

- Belum diperbaiki: alarm jadwal terlambat (peringatan +5,7 dtk, mulai +17,3 dtk; satu kali diukur, dengan charger).
- Belum diperbaiki: Security yang sudah tersimpan di daftar izin lama tetap dihitung di "extra apps" dan tidak bisa dicentang lepas. Kuncinya tetap memblokir.
- Dugaan, belum diuji: layar sandi App Lock Xiaomi adalah activity milik `com.miui.securitycenter`. Bila WhatsApp, telepon, atau SMS dilindungi App Lock, membukanya saat sesi kemungkinan dilempar ke layar kunci, bertentangan dengan aturan bahwa app itu tidak pernah dikunci. Sejak Security diblokir keras, pengguna juga tidak bisa mengizinkannya.
- Dugaan, belum diuji: di build Xiaomi lain, bila `com.miui.securitycenter` pemilik dialer atau layar panggilan, blokir keras mengeluarkannya dari daftar selalu diizinkan.
- Belum diuji di HP: Security tetap diblokir saat sesi pada build baru; app pesan dikenal yang terpasang muncul sebagai pilihan; teks bahasa Indonesia yang baru.
