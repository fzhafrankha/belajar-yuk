# Hasil uji di HP asli (Xiaomi, HyperOS)

Dijalankan 4 Desember 2026 malam (WIB) pada cabang `tahap1-bagian2`, APK debug versi `0.1.0` yang sudah terpasang (HEAD cabang saat uji: `149535f`; commit pembuatan APK tidak dicek). Uji ini tidak mengubah kode produk.

**HP terhubung ke charger (AC) sepanjang uji** (`AC powered: true`, baterai 62% sampai 85%). Jadi pemeriksaan penghemat baterai dan Doze di sini lemah: HP tidak pernah masuk Doze sungguhan (`deviceidle mState=ACTIVE` di akhir).

## Kesimpulan

- **Pertanyaan utama terjawab: LULUS.** Tanpa izin pop-up latar belakang Xiaomi (`MIUIOP(10021): ignore`), layar kunci tetap muncul dan kembali dari latar belakang. Sistem mencatat `Background activity start ... allowed because SYSTEM_ALERT_WINDOW permission is granted`, dan tidak ada penolakan MIUI. Watchdog tidak menyerah; sesi selesai `COMPLETED`.
- App terblokir dilempar kembali dalam 0,2 sampai 0,75 dtk (dihitung dari baris `START`). Telepon, SMS, kontak, WhatsApp, dan WhatsApp Business tetap bisa dipakai. Tombol darurat membuka dialer bawaan.
- **GAGAL (4):**
  - Tombol baterai membuka halaman yang salah.
  - Petunjuk Xiaomi menyebut menu yang tidak ada atau bernama lain.
  - App Keamanan (Security) bisa dipilih sebagai app yang diizinkan.
  - Alarm terjadwal terlambat: peringatan +5,7 dtk, mulai +17,3 dtk.
- HP kembali ke keadaan awal, kecuali izin yang sekarang dipegang app (lihat "Keadaan akhir").

## Lingkungan

| | |
|---|---|
| HP | Xiaomi, Android 13 (API 33), HyperOS 1.0, bahasa en-US |
| Layar | 1080x2400, densitas 440, `font_scale` 0.86, navigasi gestur (`navigation_mode` 2), tema HP terang |
| Kunci layar | aktif. Karena itu langkah yang mematikan layar dijalankan paling akhir |
| Daya | charger AC sepanjang uji; `stay_on_while_plugged_in=7` |
| Bahasa app | English (dipilih di layar sambutan) |

## Hasil per pemeriksaan

| # | Pemeriksaan | Hasil |
|---|---|---|
| 0 | Jalur pasang | **LULUS**, dengan catatan. Terpasang lewat `adb` (`installer=null`, `firstInstallTime=2026-12-04 20:57:18`). Menurut orang yang memasang (tidak diamati dalam uji ini): dua kali ditolak Play Protect, lalu dialog Xiaomi "install via USB" disetujui di HP |
| 1a | Tombol "Usage access" | **LULUS**. Membuka daftar Usage access (`Settings$UsageAccessSettingsActivity`), bukan halaman app sendiri. Saat sakelar dinyalakan, HyperOS menampilkan peringatan "Danger" dengan hitung mundur 7 dtk dan kotak centang wajib. Bukan "pengaturan terbatas" |
| 1b | Tombol "Display over other apps" | **LULUS**. Walau intent membawa nama paket, yang terbuka daftar semua app (`Settings$OverlaySettingsActivity`), bukan halaman app sendiri. Tidak terblokir |
| 1c | Tombol "Do Not Disturb access" | **LULUS**. Daftar `Settings$ZenAccessSettingsActivity`, lalu dialog "Allow" |
| 1d | Tombol "Alarms and reminders" | **LULUS**. Saat pemasangan sudah "Allowed" (bawaan Android 13). Diuji setelah izin dicabut di luar sesi: membuka halaman app sendiri (`Settings$AlarmsAndRemindersAppActivity`), sakelar menyalakan izin |
| 1e | Tombol "Notifications" | **LULUS**. Halaman notifikasi app sendiri (`Settings$AppNotificationSettingsActivity`) |
| 1f | Tombol "No battery restrictions" | **GAGAL** (sedang). Membuka `com.miui.powerkeeper/.ui.HiddenAppsContainerManagementActivity` ("App battery saver"). App ada di bagian "Active apps", dan mengetuknya hanya menawarkan "Put apps to sleep" atau "Save power". Tidak ada pilihan "No restrictions". Cara mengulang: Setup, "No battery restrictions", Allow, ketuk app di bawah "Active apps" |
| 1g | Baterai lewat petunjuk (App info, Power) | **LULUS**. "Battery details", "No restrictions". Bukti: `deviceidle whitelist` berisi `user,app.belajaryuk.android` |
| 1h | Autostart sesuai petunjuk ("on this app's info page") | **GAGAL** (ringan). Halaman App info (`com.miui.securitycenter/...ApplicationsDetailsActivity`) tidak punya baris Autostart, juga tidak di "Other permissions". Autostart ada di halaman "Background autostart" (`com.miui.permcenter.autostart.AutoStartManagementActivity`). Halaman itu saya buka dengan `am start` (jalan pintas adb), jadi jalan yang dipakai pengguna belum dibuktikan. Cara mengulang: buka App info app ini; tidak ada baris Autostart, juga di "Other permissions". `MIUIOP(10008)` berubah dari `ignore` ke bawaan (`allow`) |
| 1i | Nama izin pop-up di petunjuk | **GAGAL** (ringan). Petunjuk menulis "Display pop-up windows while running in the background". Di "Other permissions" ada dua baris: "Open new windows while running in the background" (ini `10021`, awalnya Deny) dan "Display pop-up windows" (sudah "Always allow", ini izin overlay). Pengguna bisa mengira tugasnya sudah selesai. Cara mengulang: App info, "Other permissions"; lihat kedua baris itu sebelum diubah |
| 1j | Izin terblokir ("restricted setting") | **LULUS** untuk jalur `adb`: tidak ada yang terblokir. TIDAK DIUJI untuk APK yang diunduh lewat browser atau pengelola file |
| 1k | Hitungan izin di layar Setup | **LULUS**. Semua kartu menjadi "✓ Allowed" setelah kembali dari halaman sistem |
| 2a | Sesi 1, izin pop-up bawaan: kunci muncul saat mulai | **LULUS**. `appops 10021` sebelum dan sesudah: `ignore` |
| 2b | Sesi 1: kunci kembali dari latar belakang | **LULUS**. Setelah Home, `START ... LockActivity` 0,06 dtk kemudian. Chrome, YouTube, Pengaturan, dan Keamanan kembali ke kunci dalam 0,71 sampai 0,93 dtk (dari ganti app di depan ke kunci di depan). `permissionLost:false`, riwayat `COMPLETED`. Tidak ada baris penolakan MIUI |
| 3a | Izin pop-up dinyalakan sesuai petunjuk | **LULUS**. App info, Other permissions, "Open new windows while running in the background", "Always allow". `MIUIOP(10021)` kembali ke bawaan |
| 3b | Sesi 2: Chrome, Pengaturan, Keamanan, YouTube, File Manager dilempar kembali | **LULUS**. 0,50 / 0,20 / 0,46 / 0,75 / 0,28 dtk |
| 3c | Play Store diblokir | **LULUS**. `market://` lewat `com.android.vending` 0,29 dtk; lewat GetApps (`com.xiaomi.mipicks`) 0,42 dtk. Tanpa paket: pemilih app sistem (`MiuiResolverActivity`) tertutup kunci 0,50 dtk, lalu pemilih GetApps juga tertutup 0,26 dtk |
| 3d | Dialer, SMS, kontak, WhatsApp, WhatsApp Business tetap bisa dipakai | **LULUS**. Lewat tombol di layar kunci, tiap app tetap di depan lebih dari 5 dtk: `com.android.contacts` (dialer bawaan dan kontak), `com.android.mms`, `com.whatsapp`, `com.whatsapp.w4b`. `ACTION_DIAL` juga tetap di depan |
| 3e | Tombol darurat | **LULUS**. Dialer bawaan (`com.android.contacts`) di depan; Back kembali ke kunci. Tidak ada panggilan |
| 3f | Berhenti lebih awal | **LULUS**. Tunggu 0:30 (diatur sementara), ketik ulang niat, Stop: `zen_mode` 0, riwayat `STOPPED` |
| 3g | Pemilik SOS ada di daftar izin kunci | **LULUS**. `EMERGENCY_ASSISTANCE` dimiliki `com.google.android.apps.safetyhub` (app sistem, pemegang peran EMERGENCY). "Personal Safety" tampil di daftar "Always allowed" di Pengaturan app. Tidak dipicu |
| 3h | Daftar app pesan di pemilih | **LULUS** sesuai kode, **perlu keputusan**. Ditawarkan: 9 app (nama app pengguna tidak dicatat), termasuk WhatsApp (bawaan) dan app SMS bawaan yang sudah selalu diizinkan. Sebagian bukan app pesan, misalnya editor video dan media sosial berisi linimasa; memilihnya membiarkan video atau linimasa terbuka sepanjang sesi |
| 3i | App Keamanan (`com.miui.securitycenter`) bisa dipilih sebagai app tambahan | **GAGAL** (sedang). "Security" ada di pemilih "Choose apps". Di HP ini App info milik app Keamanan, dengan Force stop, Uninstall, dan Clear data. Akibatnya (dari pengamatan halaman, tidak dijalankan di sesi): pengguna yang mengizinkan Security bisa mematikan kunci. Pengaturan sendiri sudah diblokir keras karena alasan yang sama. Cara mengulang: Home, "Start now", "Choose apps"; "Security" ada di daftar |
| 4a | Recents "clear all" | **LULUS** (jalur tertutup). Daftar terbaru dilempar kembali sebelum bisa diketuk (lihat 5). Efek "clear all" terhadap app: TIDAK DIUJI. Saya tidak mengetuk tanpa melihat, karena daftar terbaru berisi app pengguna |
| 4b | Boost atau pembersih di app Keamanan | **LULUS** (jalur tertutup). App Keamanan dilempar kembali 0,46 dtk. Efek boost: TIDAK DIUJI |
| 4c | Layar mati 3 mnt 30 dtk di tengah sesi | **LULUS**. Setiap 15 dtk: proses sama (pid tetap), service 1, `stopped=false`, alarm app 1 sampai 2, `zen_mode` 1. Sesi berakhir 21:52:55,8 untuk akhir 21:52:55,0 (+0,8 dtk), `COMPLETED` |
| 4d | Kunci kembali setelah layar dinyalakan | **LULUS**, dengan catatan. Layar dinyalakan; layar kunci HP di depan. Sekitar 10 dtk kemudian layar kunci HP terbuka, bukan oleh saya. `LockActivity` langsung di depan (0 dtk sesudah layar kunci HP hilang) |
| 4e | Tombol Stop di daftar app aktif | TIDAK DIUJI. Membaca panel kontrol diblokir oleh izin alat uji, karena panel bisa memuat notifikasi pengguna |
| 4f | `stopped=` setelah tiap jalur | **LULUS**. `stopped=false` sepanjang uji; tidak ada force-stop |
| 5 | Daftar terbaru dengan navigasi gestur | **LULUS**. Tombol `APP_SWITCH`: kunci `START` 0,33 dtk setelah `toRecents`. Gesekan ke atas dan tahan: 0,65 dtk |
| 6a | Jadwal dibuat lewat layar jadwal | **LULUS**. Jumat 9:45 PM, 2 menit. Alarm bangun 21:40:00 |
| 6b | Peringatan 5 menit | **LULUS**. Alarm sampai 21:40:05,7 (+5,7 dtk); notifikasi `id=2` muncul |
| 6c | Mulai terjadwal, app di latar belakang (launcher di depan) | **GAGAL** (ringan). Alarm sampai 21:45:17,4 (+17,3 dtk) untuk mulai 21:45:00. Kunci di depan 0,2 dtk sesudahnya; peringatan dihapus. Sesi tercatat `startedWall` 21:45:17,305, panjang 102,7 dtk dari 120 dtk. Alarm exact (`window=0`, `exactAllowReason=permission`) |
| 6d | Mulai terjadwal dengan layar mati | TIDAK DIUJI. Layar kunci HP aktif: setelah layar mati jadwal tidak bisa dihapus lagi tanpa membuka kuncinya |
| 6e | Akhir sesi terjadwal | **LULUS**. `zen_mode` 0 pada 21:47:00,36 (+0,36 dtk), `COMPLETED` |
| 6f | Jadwal dihapus | **LULUS**. `schedules=[]`, tidak ada alarm app |
| 7a | Izin overlay dicabut di tengah sesi | **LULUS**. `permissionLost` dalam 5,0 dtk, notifikasi `id=3` "The lock lost a permission", riwayat `INTERRUPTED`. Dicabut dan dikembalikan lewat adb (`appops set ... SYSTEM_ALERT_WINDOW ignore`, lalu `allow`) |
| 7b | Izin alarm exact dicabut di tengah sesi | **LULUS**, dengan catatan. `appops ... deny` (paket, lalu `--uid`) tidak berefek selama app ada di daftar "No restrictions": alarm tetap `exactAllowReason=permission`, proses tidak dimatikan. Setelah app dikeluarkan sebentar dari daftar baterai: `permissionLost` 5,1 dtk, notifikasi `id=3`, riwayat `INTERRUPTED`. Pencabutan saat app tidak ada di daftar baterai mematikan proses (`Killing ... schedule_exact_alarm revoked`); pencabutan saat app ada di daftar itu tidak. Pemulihan lewat adb: `appops set` paket dan `--uid` ke `default`, daftar baterai lewat `cmd deviceidle whitelist +app.belajaryuk.android`; halaman Power tetap menunjukkan "No restrictions" |
| 7c | `zen_mode` kembali setelah kedua sesi | **LULUS**. 0 |
| 8 | Tema app Gelap, HP terang | **LULUS**. Garis gestur terang di atas latar gelap di Home app dan layar kunci. Layar kunci selalu gelap, jadi dengan tema HP terang pun garisnya terlihat. Tema dikembalikan ke "Follow the phone" |
| 9 | Tata letak (`font_scale` 0.86, 440 dpi) | **LULUS**. Tidak ada teks terpotong atau tumpang tindih di Setup, Home, Pengaturan, layar kunci, layar berhenti, dan layar selesai |

## Rincian

### Sesi yang dijalankan

| Sesi | Isi | Riwayat |
|---|---|---|
| Uji1 (3 mnt) | langkah 2, `10021` bawaan | `COMPLETED` |
| Uji2 (4 mnt) | langkah 3 | `STOPPED` (berhenti lebih awal) |
| Uji3 (4 mnt) | langkah 4 dan 5 | `COMPLETED` |
| Uji4 (3 mnt) | langkah 7a | `INTERRUPTED` |
| Uji5 (3 mnt) | langkah 7b | `INTERRUPTED` |
| Uji6 (2 mnt, terjadwal) | langkah 6 dan 8 | `COMPLETED` |
| Uji7 (4 mnt) | langkah 4c dan 4d | `COMPLETED` |

### 2: tanpa izin pop-up

```
1796393659.677 START u0 {flg=0x10000000 cmp=app.belajaryuk.android/.lock.LockActivity} from uid 10214
1796393659.679 Background activity start for app.belajaryuk.android allowed because SYSTEM_ALERT_WINDOW permission is granted.
1796393685.931 forePkg com.android.chrome
1796393686.283 START ... LockActivity (BAL karena SYSTEM_ALERT_WINDOW)
1796393686.809 forePkg app.belajaryuk.android
```
Dugaan (tidak dibuktikan): MIUI mengizinkan karena app memegang izin overlay dan menampilkan jendela overlay. Batas sekitar 10 dtk (sesudahnya penutup dilepas, sesi ditandai terputus, dan peringatan muncul) tidak tercapai.

### 6c: alarm terjadwal terlambat

Cara mengulang: HP ini, izin lengkap, baterai "No restrictions", buat jadwal sekitar 8 menit ke depan, tekan Home, tunggu. Waktu dari logcat (`AlarmManager: mPendingIntent -> ... app.belajaryuk.android`):
```
peringatan  rencana 21:40:00  sampai 21:40:05,691
mulai       rencana 21:45:00  service dimulai 21:45:17,403 (Background started FGS: Allowed, uidState RCVR), baris AlarmManager 21:45:17,488
```
Akhir sesi tepat waktu karena service berjalan. Hanya satu pengukuran, dengan charger terpasang. Sebabnya (penundaan alarm oleh HyperOS) belum dibuktikan.

### 7b: alarm exact

Selama app ada di daftar baterai, pencabutan lewat `appops` tidak mengubah apa pun. Lewat Pengaturan pencabutan tidak mungkin di tengah sesi, karena Pengaturan diblokir. Tes ini hanya simulasi.

## Keadaan akhir

- `zen_mode` 0. Empat baris Jangan Ganggu (`mZenMode`, `mConsolidatedPolicy`, `mConfig`, aturan otomatis "Timer 1" yang mati) sama persis dengan sebelum uji.
- Tidak ada sesi; `schedules=[]`; alarm app tertunda 0 (baris `Alarm{...}` milik app); service 0; `stopped=false`. App tetap terpasang. `dumpsys alarm | grep belajaryuk` biasa kini tidak kosong seperti sebelum uji, karena memuat statistik dan riwayat alarm (tag GUARD dan WAKE), bukan alarm tertunda.
- Pemberian izin memakai tombol app dan halaman sistem. Jalan pintas adb hanya: halaman Autostart dibuka dengan `am start`, dan pencabutan serta pemulihan di langkah 7 (lihat 7a dan 7b).
- Pengaturan HP tidak berubah: `screen_off_timeout` 60000, `stay_on_while_plugged_in` 7, `font_scale` 0.86, navigasi gestur, tema terang.
- Pengaturan app kembali: tema "Follow the phone", tunggu 2:00, app pesan WhatsApp.
- Izin yang sekarang dipegang app:
  - Usage access, overlay, akses Jangan Ganggu, notifikasi.
  - Alarm exact (bawaan).
  - Baterai "No restrictions" (`deviceidle` user whitelist).
  - Autostart (`MIUIOP(10008)`).
  - "Open new windows while running in the background" (`MIUIOP(10021)` bawaan).
- `MIUIOP(10033): allow` muncul sekitar 21:40 tanpa saya ubah; artinya belum diketahui.
- Di App info, "Pause app activity if unused" menyala (bawaan HP). Ini bisa mencabut izin bila app lama tidak dipakai.

## Yang hanya bisa diuji pengguna

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

- Panggilan biasa masuk dari HP lain saat sesi.
- Panggilan WhatsApp masuk dari HP lain saat sesi.
- Restart di tengah sesi (butuh membuka kunci HP).
- Mulai terjadwal dengan layar mati dan terkunci, lalu hapus jadwal.
- Doze panjang tanpa charger, sesi lebih dari sekitar 54 menit.
- Tombol Stop di panel "app aktif".
- Efek "clear all" di daftar terbaru dan boost Keamanan di luar sesi, lalu buka app untuk sesi berikutnya.
- APK yang dipasang lewat browser atau pengelola file ("pengaturan terbatas").
- Mengirim SMS dan pesan sungguhan saat sesi.
- SOS lewat tombol daya (jangan dipicu tanpa persiapan).

## Cek ulang setelah perbaikan

Dipasang ulang di atas pemasangan lama (`adb install -r`). Percobaan pertama ditolak (`INSTALL_FAILED_VERIFICATION_FAILURE`; proses pemeriksa Google dimatikan `MiuiMemoryService`), percobaan kedua berhasil tanpa mengubah pengaturan keamanan. Izin app tetap ada. Pengecekan di tabel dilakukan tanpa menjalankan sesi.

| Baris lama | Pemeriksaan | Hasil |
|---|---|---|
| 3i | "Security" di pemilih "Choose apps" | **LULUS**. Daftar digulir sampai habis; tidak ada entri "Security". Blokir saat sesi: lihat di bawah tabel |
| 1f | Tombol "No battery restrictions" di Xiaomi | **LULUS**. Membuka App info app ini (`ApplicationsDetailsActivity`) yang memuat baris "Power". Untuk memunculkan tombol, pengecualian baterai dicabut sebentar lewat `cmd deviceidle whitelist`, lalu dikembalikan |
| 1h, 1i | Petunjuk Xiaomi | **LULUS** untuk bahasa Inggris: teks baru tampil di layar Setup. Teks bahasa Indonesia tidak dilihat di HP |
| 3h | Daftar app pesan | **LULUS** sebagian. Hanya pilihan WhatsApp yang tampil; tidak ada app dari daftar dikenal yang terpasang, jadi kemunculan app pesan lain belum diuji |

Baris 6c (alarm terlambat) tidak diperbaiki.

Sesudah itu dijalankan satu sesi 2 menit pada build yang sama, dengan daftar izin kosong. Layar kunci muncul; app Security, App info app ini, dan Pengaturan HP dilempar kembali (dilihat 3 dtk sesudah dibuka). Dialer dan SMS tetap di depan. WhatsApp dan WhatsApp Business terbuka lewat tombol di layar kunci. Sesi selesai `COMPLETED`, Jangan Ganggu kembali mati, tidak ada alarm atau service tersisa. Daftar izin lama yang sudah memuat Security tidak diuji.

Log dan tangkapan layar mentah hanya ada di komputer pengembang dan tidak ikut repositori.
