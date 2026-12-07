# Redesign UI mobile, palet soft (arah A "Satu kalimat, satu sumbu")

Tidak ada perubahan perilaku, string, atau fitur. Hanya tampilan.

Figma: file key `6imEH08YjmXmLupHYyFswV`, halaman "Android · arah Beranda" (`17:452`). Frame bernama `A · <layar>`, varian terang berakhiran ` · Terang`. Frame lock hanya gelap.

## Token (sudah di `ui/Theme.kt` dan `ui/Type.kt`, jangan diubah)

Gelap / terang: latar `#181A24` / `#F8F6F2`, kartu `#20222E` / `#FFFEFB`, garis `#3A3D52` / `#E4E0D8`, teks `#ECEBF2` / `#2A2C3D`, muted `#ABADBF` / `#666879`, utama `#AAAEEC` / `#5559B5`, amber `#E9BF8C` / teks `#86592A`, hijau `#8CCBAA` / `#3E8C6C`, merah `#E49A93` / `#C0605A`.
Font Instrument Sans lewat `MaterialTheme.typography` (12/14/16/20/28, 40 dan 72 untuk timer). Bobot 400 dan 500; 600 hanya label tombol utama (`PrimaryLabel`). Angka timer dan nilai pakai `tabular(...)`.

## Komponen bersama (`ui/Components.kt`, dipakai, tidak diubah)

- `HairlineRow` baris min 56 dp, garis di bawah, tanpa kartu. `Modifier.bottomHairline()`.
- `UnderlinedFieldFrame` kolom berlabel dengan garis bawah (utama bila fokus).
- `RuleAxis` sumbu 0-100 dengan tik tiap 10, tik target, pita perkiraan (biru bila di jalur, amber bila bisa kurang), titik nilai.
- `ScreenWithBottomBar` isi bisa digulir, tombol utama dipin di bawah (wajib untuk layar yang tombolnya di dasar, agar tetap terjangkau di font 150%).
- `CappedFontScale` batasi skala font timer di 1.5.

## Aturan desain

- Satu tombol utama (terisi) per layar. Aksi lain: tombol teks (`TextButton`), bukan `OutlinedButton`.
- Daftar dan pilihan: baris bergaris (`HairlineRow`), bukan `Card`. Kolom isian: garis bawah, bukan kotak.
- Amber tidak pernah jadi tombol. Hijau hanya sesi selesai atau target tercapai. Merah kecil, hanya keluar dini atau galat.
- Tanpa emoji dan simbol dekoratif (hapus awalan "⚠ " dan sejenisnya).
- Jarak kelipatan 4 dp. Target sentuh minimal 48 dp.
- Layar yang harus bisa digulir dengan tombol utama dipin di font 150%: Izin, Mulai sekarang, Kuis hasil, Ubah pelajaran, Beranda saat izin kurang, Pengaturan terkunci, lembar Suara.
- Beranda: satu kalimat status di atas, tiap pelajaran satu `RuleAxis`, bilah bawah "Mulai sekarang". Kuis, Suara, Pengaturan pindah ke menu ⋮ di pojok kanan atas. Rute navigasi tidak berubah.

## Layar kunci (aturan tambahan)

- Selalu gelap. Tidak ada nilai, target, perkiraan, atau latihan sebelumnya (`LockIsolationTest` harus tetap hijau).
- Latihan dan Pearson hanya teks biasa: tanpa tautan, kolom isian, atau teks yang bisa dipilih.
- Baris app yang selalu diizinkan (Telepon, SMS, Kontak, WhatsApp) tetap terlihat.
- Keluar dini: "Lanjut belajar" tetap tombol utama, tanpa kata yang menyalahkan.
- Timer 72 sp dibungkus `CappedFontScale`.
