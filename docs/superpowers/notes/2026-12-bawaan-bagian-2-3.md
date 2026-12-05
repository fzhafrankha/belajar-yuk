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
- App Google masih bisa masuk daftar izin sesi tanpa peringatan browser.
- Pemeriksaan layar 2 Hz tetap berjalan saat layar mati (boros baterai).
- Kolom ketik ulang niat menerima tempel. Layar selesai hilang saat rotasi atau bila sesi berikutnya langsung menyusul.

### Tampilan, aksesibilitas, tes, dokumen

- Di Pengaturan, kalimat "sesi berjalan atau segera mulai" tampil dua kali saat jadwal diperingatkan; komentar "Said once" jadi salah.
- `MessengerChoiceTest` tidak menjangkau `messengerPackages`.
- `2026-12-uji-bagian2.md` masih memuat pernyataan usang (Step 5 mengukur penjaga lama; alarm presisi dan kuota disebut belum diputuskan). Betulkan sebelum Bagian 3. (Sudah diberi catatan di berkas itu, 2026-12-04.)
- Aksesibilitas: pesan terkunci tidak diumumkan, label sakelar dan slider, pilihan bahasa di editor.
- Celah tes: sambungan sinkronisasi (catat sebelum hapus), `lockSettled`, `frozenSchedules`, tripwire watchdog di polling, penanda layar selesai.
- Daftar lengkap catatan kecil per tugas ada di bagian terakhir berkas ini; yang di atas adalah ringkasannya.

### Belum diuji di perangkat

> Butir yang butuh HP asli dijalankan dari [daftar gabungan uji HP asli](../uji-hp-asli.md); sisanya (bisa di emulator) hanya tercatat di sini. Isi di bawah dibiarkan sebagai riwayat.

- Teks `messenger_locked` di Pengaturan saat terkunci hanya karena jadwal segera mulai; kembali ke WhatsApp bila app pesan tersimpan tidak lagi boleh; perbaikan riwayat 1970.
- Android 8 untuk perbaikan penjaga, izin, pemilih app pesan, dan layar kunci saat app di depan.
- Pemulihan sesudah alarm presisi dicabut saat tidak ada activity app di task; penjaga di bawah batas app standby.
- Sesi Doze 60 menit yang sungguhan.

## Bawaan dari uji HP asli (2026-12-04)

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

Sumber: `2026-12-uji-hp-asli.md`.

- Belum diperbaiki: alarm jadwal terlambat (peringatan +5,7 dtk, mulai +17,3 dtk; satu kali diukur, dengan charger).
- Belum diperbaiki: Security yang sudah tersimpan di daftar izin lama tetap dihitung di "extra apps" dan tidak bisa dicentang lepas. Kuncinya tetap memblokir.
- Dugaan, belum diuji: layar sandi App Lock Xiaomi adalah activity milik `com.miui.securitycenter`. Bila WhatsApp, telepon, atau SMS dilindungi App Lock, membukanya saat sesi kemungkinan dilempar ke layar kunci, bertentangan dengan aturan bahwa app itu tidak pernah dikunci. Sejak Security diblokir keras, pengguna juga tidak bisa mengizinkannya.
- Dugaan, belum diuji: di build Xiaomi lain, bila `com.miui.securitycenter` pemilik dialer atau layar panggilan, blokir keras mengeluarkannya dari daftar selalu diizinkan.
- Belum diuji di HP: daftar izin lama yang sudah memuat Security tetap terblokir; app pesan dikenal yang terpasang muncul sebagai pilihan; teks bahasa Indonesia yang baru.

## Catatan kecil per tugas, bagian 2 (salinan ledger)

Disalin dalam bahasa aslinya saat dicatat. Sebagian sudah dikerjakan sesudahnya (misalnya peringatan yang sudah ditutup, awal riwayat sesudah restart, daftar app pesan), jadi cek kode dulu.

- Task 5: Store lint warnings ApplySharedPref/UseKtx not suppressed; commit() result ignored; skipped entries not logged; no test for one bad history entry among good ones. Non-string scheduleId reads as null; a test for it does not prove the session survives; fractional numbers truncate.
- Task 6: Screen.toSaved uses else (a new data-class screen would silently restore as Home); lint warning DataExtractionRules wants fullBackupContent; language options lack radio semantics and the check glyph is spoken; Theme lacks inverse*/errorContainer, background hex duplicated; outlined buttons look disabled, pill corners vs 10px; no BackHandler; windowSoftInputMode not adjustResize; API 26 not re-run after the screen recreation fix.
- Task 7: default WHATSAPP_PACKAGES not filtered by hardBlocked (better: subtract hardBlocked once in allowContext); stored messenger never cleared on fallback (can silently return); hardcoded "5" in permission_notifications_reason vs CoreConfig.WARNING_MINUTES; two UseKtx lint warnings; 1 s main-thread permission poll never stops; usage access treats MODE_DEFAULT as denied; EN "WhatsApp stays open" wording; Collator uses device language.
- Task 8: history start after mid-session reboot is the reboot time (manual sessions could use window.start); End writes are three edits (duplicate history possible); dismissed 5-minute warning re-posted on every guard sync; FGS notification up to 10 s late (FOREGROUND_SERVICE_IMMEDIATE); StartNow failure text blames permissions even when a session already runs; stale LockActivity; sync() ordering (record-before-clear, alive) untested; UseKtx at Zen.kt:27; stopEarly, wider Zen catch and guard-first order untested; Zen swallows RuntimeException with no log.
- Task 9: permission warning never cancelled when permissions come back; equal usage timestamps dropped; polling continues with screen off (6 binder calls + JSON at 2 Hz); PACKAGE_CHANGED rebuilds lockContext often; loose cache key type; no run on API 36, none with a call during the post-Home overlay; watchdog trip posts no warning if permissionLost already true; poll wiring of the watchdog untested; thin margin on API 26 (10 s limit vs 5-7 s lock arrival, repeated Home may trip it); screen pinning set up in advance can switch the lock off after 10 s (recorded INTERRUPTED).
- Task 10: retype field accepts paste; done screen becomes Home on rotation; back-to-back done marker: latest ended session decides; glue untested (done marker write/consume, Zen.end placement, ON_STOP reset); an unseen done screen is lost if a following session is stopped; studiedMinutes undercounts after reboot; doneGreen detects dark by background comparison and is lowerCamel.
- Task 11: Store.warned holds one key; time picker reopens by itself after the freeze ends; Warning.start computed twice; 12/24h button vs picker; broken schedule entry dropped on next save; Setup radio shows an unsaved messenger during warning; switching on <5 min before start freezes at once; literal ⚠ ✓ · in Kotlin; switch label for TalkBack; red body-size error text; 1 s main-thread polling; refusal text and dialog lost on rotation; wrong message when two refusals apply; lockSettled/frozenSchedules untested; messenger choice locked from the schedule warning, and a dismissed 5-minute warning staying dismissed during a session, not run on device.
- Task 12: locked message not announced; always-allowed list blank while loading; slider a11y wording; off-grid stored wait; Setup messengerLocked not polled; Welcome radios change; toDrawable relies on transitive core-ktx; shared helpers live in screen files. Untested on device: setupFromSettings clearing, Setup from Home/StartNow then Back.
- Review akhir: remaining() mengunci terlalu lama bila jam mundur sesudah restart; app yang dibatasi latar belakang tidak terdeteksi; startForeground yang ditolak tanpa peringatan. `messenger_locked` tampil dua kali. Catatan uji emulator memuat pernyataan usang (lihat di atas).
- Uji HP: Security tersimpan masih dihitung di "extra apps" dan tidak bisa dicentang lepas.
