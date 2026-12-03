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
- Perlu keputusan pengguna: apakah beda apostrof (lurus/lengkung), titik akhir, dan harakat dimaafkan.
- Layar nyata pertama harus menangani inset (edge-to-edge) dan memilih tema. Di emulator API 35, `Text` placeholder ada di posisi [0,0], tertutup status bar dan action bar bawaan.
- Domain beraksara non-Latin belum bisa didaftarkan (`java.net.IDN`). Peringatkan saat menambah domain seperti `co.id`.

## Bagian 3: browser belajar dan YouTube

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
