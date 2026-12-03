# Bawaan dari bagian 1 untuk rencana bagian 2 dan 3

Temuan review bagian 1 yang belum dikerjakan karena kodenya belum punya pemakai. Rencana bagian 2 dan 3 harus mengambilnya.

## Bagian 2: mesin sesi dan kunci (kerjakan lebih dulu)

- `isFrozen` mengabaikan `notBefore` dan `handledStart`: jadwal yang disimpan di tengah jamnya tidak mengunci tetapi tidak bisa diubah sampai jendelanya habis.
- Catatan sesi berjalan harus menyimpan `windowStart` (itulah nilai `handledStart`). Lama sesi yang mulai terlambat = `window.end - sekarang`, bukan `durationMinutes`.
- Selama sesi berjalan, sumber kebenaran adalah sesi tersimpan dan `remaining()`; `dueWindow` hanya untuk memulai. Jangan menghitung ulang jendela sesudah zona waktu berubah.
- `handledStart` dibandingkan persis: pindah zona waktu bisa membuat kejadian yang sama jatuh tempo lagi. Simpan juga akhir jendelanya.
- Saat jam melompat karena DST, dua jadwal yang bersebelahan bisa jatuh tempo bersamaan. Jam mulai disimpan sampai menit saja.
- Sesudah restart hanya jam biasa yang tersedia: jangkarkan lagi ke jam internal pada saat pertama terlihat. Tolak `length` negatif saat memuat data.
- `elapsedMillis` harus dari `SystemClock.elapsedRealtime()`, `bootCount` dari penghitung boot asli.
- Set "selalu diizinkan" mengalahkan blokir keras: jangan pernah memasukkan Pengaturan atau pemasang app ke sana. Pemilih app pesan menolak keduanya dan app yang bukan pengirim pesan.
- `system` harus memuat paket panggilan darurat secara tersurat dan tetap bisa menelepon bila app telepon bawaan tidak terbaca. `hardBlocked` butuh nama paket Pengaturan dan pemasang per merek.
- Niat disimpan hanya bila `intentionMatches(teks, teks)` benar.
- Perlu keputusan pengguna: apakah beda apostrof (lurus/lengkung), titik akhir, dan harakat dimaafkan.
- Layar nyata pertama harus menangani inset (edge-to-edge) dan memilih tema. Di emulator API 35, `Text` placeholder ada di posisi [0,0], tertutup status bar dan action bar bawaan.
- Domain beraksara non-Latin belum bisa didaftarkan (`java.net.IDN`). Peringatkan saat menambah domain seperti `co.id`.

## Bagian 3: browser belajar dan YouTube

- WebView memeriksa ulang setiap navigasi, redirect, dan muatan iframe. Tanpa ini, gerbangnya bisa dilewati.
- Muat target hasil `unwrapGoogleRedirect`, bukan alamat `google.com/url`. Pertimbangkan `isSiteAllowed` mengembalikan alamat yang harus dimuat.
- Untuk tautan YouTube: pangkas spasi dan buka bungkus redirect Google sebelum `parseYouTube`. Hasil `null` diteruskan ke aturan situs atau diblokir, tidak pernah diizinkan.
- URL pemutar dibangun dari `YouTubeDecision`, bukan dari tautan asli. Kunci channel di-encode atau dipetakan sebelum masuk URL.
- Kunci channel yang didaftarkan harus hasil `parseYouTube` (huruf kecil, NFC). Bila `@Nama` disimpan mentah, tautan yang benar ikut diblokir.
- `/channel//videos` terurai sebagai kunci `channel/videos`; hanya berputar bila kunci itu terdaftar, jadi tolak saat pendaftaran.
- `/embed/videoseries?list=...` sekarang diblokir. Bila perlu, urai sebagai playlist.
- Halaman pencarian Google per negara (misalnya `google.co.id`) tidak tercakup sakelar Google.
- Semua 53 tes `:core` lolos di ART pada emulator API 35 (2026-12-03). Pustaka Android 10 (API 29, `minSdk`) belum diuji; ubah tes menjadi `androidTest` agar bisa diulang.
