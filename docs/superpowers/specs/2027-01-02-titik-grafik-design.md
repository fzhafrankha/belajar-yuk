# Koordinat titik di grafik catatan: desain

Status: disetujui pengguna pada 2027-01-02 (pendekatan A). Melanjutkan [grafik fungsi di catatan](2026-12-31-grafik-fungsi-di-catatan-design.md).

## Maksud

Murid yang melihat kurva sering ingin tahu nilai pada satu titik, misalnya "di mana y = 0" atau "berapa y saat x = 2". Permintaan pengguna: mengetuk garis grafik di satu titik memunculkan koordinat titik itu.

## Tujuan

- Mengetuk dekat garis di blok `GRAPH` menandai satu titik pada garis itu dan menulis koordinatnya sebagai `(x; y)`.
- Nilai diambil dari rumus di x tersebut, jadi titiknya pasti ada pada garis. Posisi jari mentah tidak dipakai.
- Dengan beberapa rumus, yang dipilih garis terdekat, dan bulatan memakai warna garis itu.
- Berjalan offline dan di dalam sesi terkunci. Tanpa perubahan server, sinkronisasi, atau format data.

## Bukan tujuan

- Menelusuri garis dengan menggeser jari: bertabrakan dengan geser dan pindah blok.
- Pembacaan koordinat oleh TalkBack. Tugas terpisah.
- Menyimpan titik di catatan. Tanda ini hanya tampilan sementara.
- Menyentuh `lock/`.

## Pendekatan

- A: titik terdekat pada garis, nilainya dari rumus. Dipilih.
- B: koordinat jari mentah. Titik bisa berada di luar garis, jadi tidak menjawab permintaan.
- C: telusur dengan geser. Lebih besar dan bertabrakan dengan gestur kanvas.

## Rancangan

**Pemilih titik (`:core`).** `graphPick(functions, view, width, height, tapX, tapY, reach): GraphPoint?` dan `GraphPoint(curve, x, y)`. Jarak dihitung dalam satuan blok, sama di kedua sumbu. Pencarian mencoba `NOTE_GRAPH_PICK_STEPS` titik di sekitar x ketukan, lalu mempersempit sekitar titik terbaik sebanyak `NOTE_GRAPH_PICK_ROUNDS` putaran. Celah rumus (`NaN`) dilewati. Hasil null bila tidak ada garis dalam jangkauan, atau tampilan tidak bisa diskalakan.

**Tampilan (app).** Ketukan pada blok `GRAPH` memanggil pemilih dengan jangkauan `NOTE_TOUCH_DP / zoom`. Hasilnya disimpan di keadaan layar bersama id blok, teks, dan `points` saat itu. Titik digambar hanya bila ketiganya masih sama dengan blok, jadi mengubah rumus atau rentang, termasuk lewat undo, menghapus tandanya. Ketukan di luar garis, di blok lain, atau di kanvas kosong menghapusnya. Ketukan tetap memilih blok dan membuka kolom rumus seperti sebelumnya.

**Gambar.** Bulatan berwarna garis di titik, dan label kecil `(x; y)` di atas-kanan bulatan; bila tidak muat di blok, label pindah ke bawah atau kiri. Angka dibulatkan ke 3 angka penting, tanpa pemisah ribuan, dengan pemisah desimal sesuai bahasa. Tanda titik koma dipilih supaya tidak bentrok dengan koma desimal bahasa Indonesia.

## Diserahkan ke pembangun

Ukuran bulatan, warna latar label, dan penempatan persisnya, selama label terbaca di mode terang dan gelap dan tidak keluar dari blok.
