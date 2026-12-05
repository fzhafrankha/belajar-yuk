# Hasil uji Bagian 2 di emulator (bukan HP asli)

Dijalankan 4 Desember 2026 untuk Task 13 rencana bagian 2, pada commit `2386fc9` (cabang `tahap1-bagian2`). **Semua angka di bawah berasal dari emulator.** Hasil ini tidak menggantikan uji di HP asli.

## Kesimpulan

- Langkah 1, 3, dan 4 **LULUS** di Android 15. Tidak ada GAGAL yang menghalangi Bagian 3.
- `GUARD_SECONDS` tetap 45. Tombol Stop: kunci kembali dalam 19,9, 45,6, dan 25,9 dtk (batas 60).
- **Risiko baru (GAGAL dalam simulasi):** penjaga 45 dtk memakai kuota alarm "allow while idle" Android 12+ (72 per jam saat Doze), yang juga dipakai alarm akhir sesi. Penjaga sendiri sudah 80 per jam. Setelah kuota habis, alarm akhir sesi ditunda. Lihat rincian langkah 5. (Diperbaiki, lihat "Perbaikan akhir".)
- Juga GAGAL: app yang disematkan (app pinning) tetap bisa dipakai selama sesi; sesi tercatat terputus.
- Perlu keputusan: tanpa izin alarm exact, penjaga menjadi tidak exact dan bisa terlambat sampai sekitar 79 dtk, dan hilangnya izin itu di tengah sesi tidak diawasi `LockService` (dari pembacaan kode). (Sudah diputuskan, lihat "Perbaikan akhir": hilangnya izin memunculkan peringatan dan mencatat `INTERRUPTED`; tanpa izin itu alarm tetap tidak exact.)
- Restart dengan jam yang tetap salah sesudah boot tidak bisa dibuat di emulator Android 15; di Android 8 jam menjadi 1970.
- Android 8: semua yang dijalankan LULUS, kecuali satu GAGAL kecil: setelah restart yang membuat jam kembali ke 1970, riwayat mencatat awal sesi pada 1970.

## Lingkungan

| | Android 15 | Android 8 |
|---|---|---|
| AVD | `BelajarYuk_API_35` (API 35, google_apis) | `BelajarYuk_API_26` (8.0.0, API 26, google_apis) |
| Navigasi | gestur (3 tombol hanya untuk satu uji) | 3 tombol |
| APK | debug dari `2386fc9`, dipasang dengan `adb install -r` | sama |

Izin diberikan lewat shell sesuai rencana. Di Android 8 akses Jangan Ganggu sudah terdaftar dari Task 8. Pengukuran waktu memakai stempel waktu perangkat dan logcat (`-v epoch`), bukan riwayat: riwayat memotong akhir sesi ke `window.end`, jadi tidak bisa menunjukkan akhir yang terlambat.

## Hasil per langkah

| # | Uji | Android 15 | Android 8 |
|---|---|---|---|
| 1 | Restart di tengah sesi, app tidak dibuka | **LULUS**: kunci di depan 1,7 dtk setelah siaran saat boot membangunkan `SystemReceiver` | **LULUS**: kunci di depan 0,2 dtk setelah `SystemReceiver` dibangunkan |
| 1 | Service `specialUse` saat boot ditolak? | **LULUS**: tidak ditolak (`Background started FGS: Allowed`) | **LULUS**: service berjalan (`svc=1`; Android 8 belum punya batasan jenis service saat boot). Siaran yang membangunkan `SystemReceiver` tidak tercatat, jadi peran `BOOT_COMPLETED` baru terjawab sebagian |
| 2 | Jam dimajukan di tengah sesi (sebelum restart): sisa tetap | **LULUS**: "Time left 14:11", "Until 9:44 PM" | **LULUS**: "Time left 14:25", "Until 10:04 PM" |
| 2 | Restart dengan jam diubah: sisa 0 sampai panjang sesi | TIDAK DIUJI: emulator kembali ke jam host saat boot, jadi ini sama dengan langkah 1 | **LULUS**, dengan catatan: jam jadi 1 Januari 1970 saat boot; sisa 14:35 |
| 3 | `am force-stop`, lalu buka app | **LULUS**: kunci 1,15 dtk setelah dibuka | **LULUS**: kunci 0 dtk setelah dibuka, pada resolusi 1 dtk |
| 4 | Tombol Stop, layar menyala, ≤ 60 dtk, 3 kali | **LULUS**: 19,9 / 45,6 / 25,9 dtk | TIDAK DIUJI (tidak ada tombol Stop) |
| 5 | Penjaga saat Doze setelah Stop (penjaga lama, lihat catatan di rincian) | **LULUS**: service kembali 16,4 dtk setelah Stop (penjaga dijadwalkan 15,6 dtk lagi) | TIDAK DIUJI (tidak ada tombol Stop) |
| 5b | Alarm akhir sesi saat Doze, kuota bawaan, sesi 4 menit | **LULUS**: berakhir +20 ms | **LULUS**: berakhir 18:44:00 (resolusi 1 dtk) |
| 5c | Alarm akhir sesi saat kuota allow-while-idle habis (kuota diturunkan ke 3 untuk mencapai keadaan itu) | **GAGAL** (simulasi): alarm akhir ditunda sekitar 11 menit. **Diperbaiki dan diuji ulang: LULUS**, lihat "Perbaikan akhir" | TIDAK DIUJI |
| 6 | Zona waktu diganti lewat Pengaturan: alarm bangun diperbarui | **LULUS** | **LULUS** |
| 6 | Tanggal diganti lewat Pengaturan: alarm bangun diperbarui | **LULUS** | **LULUS** |
| 6 | `TIME_SET` dan `TIMEZONE_CHANGED` sampai ke receiver | **LULUS**: keduanya | **LULUS**: keduanya |
| 6 | `adb install -r` (`MY_PACKAGE_REPLACED`), di luar sesi | **LULUS**: `SystemReceiver` dibangunkan; alarm bangun sudah 18 Desember sebelumnya, jadi bukti hanya menunjukkan receiver berjalan | **LULUS**: sama, `SystemReceiver` menerima siaran; alarm sudah 18 Desember sebelumnya |
| 7 | Izin overlay dicabut di tengah sesi | **LULUS**: peringatan ≤ 7,7 dtk, riwayat `INTERRUPTED` | **LULUS**: peringatan 5 dtk, `INTERRUPTED` |
| 8 | Peringatan 5 menit dan mulai terjadwal, layar mati, `force-idle` | **LULUS**: peringatan +0,13 dtk, mulai +0,01 dtk | **LULUS**: peringatan 18:35:00, mulai 18:40:00 |

**Langkah 9, LULUS:** `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --rerun-tasks` selesai dengan `BUILD SUCCESSFUL`: 163 tes, 0 gagal, 0 dilewati; lint 0 error, 15 peringatan.

### Pemeriksaan tambahan

| Uji | Android 15 | Android 8 |
|---|---|---|
| `adb install -r` di tengah sesi (`MY_PACKAGE_REPLACED`) | **LULUS**: kunci kembali 1,6 dtk setelah proses dimatikan | TIDAK DIUJI |
| Izin alarm exact dicabut di tengah sesi: kunci kembali | **LULUS**: sekitar 0,7 dtk, tetapi alarm sesudahnya tidak exact (lihat rincian) | TIDAK DIUJI (tidak ada izinnya) |
| Izin alarm exact hilang: peringatan dan `INTERRUPTED` | TIDAK DIUJI (sesi yang sama sudah `permissionLost` dari langkah 7) | TIDAK DIUJI |
| Izin alarm exact diberikan lagi: siaran sampai, alarm kembali exact | **LULUS** | TIDAK DIUJI |
| Tombol Stop: restart sticky | **LULUS**: tidak ada restart sticky; kunci kembali lewat alarm penjaga | TIDAK DIUJI |
| Daftar terbaru, navigasi 3 tombol | **LULUS**: dilempar kembali 0,2 dtk | **LULUS**: dilempar kembali sekitar 0,3 dtk |
| App terblokir dibuka dengan `monkey --pct-syskeys 0` (Chrome, Pengaturan, YouTube) | **LULUS**: ketiganya dilempar ke layar kunci | **LULUS** (YouTube, Pengaturan, Kalender; tanpa `--pct-syskeys`) |
| Peringatan 5 menit yang digeser saat sesi berjalan tidak muncul lagi | **LULUS** | TIDAK DIUJI |
| Setup dari Home, lalu Back | **LULUS**: kembali ke Home | TIDAK DIUJI |
| Setup dari "Mulai sekarang" (gagal karena izin), lalu Back | **LULUS**: kembali ke Home | TIDAK DIUJI |
| Setup dari Pengaturan, Back, lalu Setup dari Home dan Back | **LULUS**: Pengaturan, Home, Home | TIDAK DIUJI |
| Pengaturan (tunggu 30 dtk, tema, bahasa) | TIDAK DIUJI (sudah di Task 12) | **LULUS** |
| Jadwal dibuat lewat layar jadwal | TIDAK DIUJI (sudah di Task 11) | **LULUS** |
| Berhenti lebih awal | TIDAK DIUJI (sudah di Task 10) | **LULUS**: tunggu 0:30, ketik ulang, `STOPPED` |
| Jangan Ganggu global milik pengguna dipulihkan setelah berhenti lebih awal | TIDAK DIUJI (Android 15 memakai aturan milik app) | **LULUS**: kembali ke "hanya alarm" |
| Layar sesi selesai | TIDAK DIUJI (sudah di Task 10) | **LULUS** |
| App disematkan (app pinning) sebelum sesi terjadwal | **GAGAL**: Chrome tetap bisa dipakai | TIDAK DIUJI |
| Riwayat setelah restart dengan jam 1970 | TIDAK DIUJI (jam tidak rusak di Android 15) | **GAGAL**: awal sesi tercatat `6097` (1970). Diperbaiki di kode dan diuji unit, belum diuji ulang di perangkat |

## Rincian

### 1: restart di tengah sesi (Android 15)

Sesi 15 menit, `adb reboot`, layar dibuka tanpa PIN, app tidak disentuh. `sys.boot_completed` 16 dtk setelah perintah restart. Siaran mana yang membangunkan `SystemReceiver` tidak tercatat.
```
18:22:26.054 Start proc ... for broadcast {.../.session.SystemReceiver}
18:22:26.980 Background started FGS: Allowed [... intent: Intent { cmp=app.belajaryuk.android/.lock.LockService }
18:22:27.800 START u0 {... cmp=app.belajaryuk.android/.lock.LockActivity} ... (BAL_ALLOW_SAW_PERMISSION) result code=0
```
Sisa sesi sesudah boot: `length` 873552 ms, sama dengan `end` dikurangi `startedWall` baru. Waktu selama HP mati ikut terhitung. Jangan Ganggu tetap menyala.

### 2: restart dengan jam diubah (Android 15)

`adb root` berhasil (image google_apis). Di tengah sesi: `settings put global auto_time 0`, lalu `date 120421302026.00` (maju sekitar 3 jam).
- Sebelum restart, layar kunci tetap menghitung dengan jam internal: "Time left 14:11", "Until 9:44 PM".
- **Setelah restart, emulator memakai jam host lagi** (`device=1796383393 host=1796383394`), walau `auto_time` masih 0. Jadi yang teruji hanyalah: jam dimajukan sebelum restart, lalu kembali benar saat boot. Jam yang tetap salah sesudah boot tidak bisa dibuat di emulator ini.
- Sesudah boot: "Time left 13:35", `length` 816425 ms, antara 0 dan 900000. Kunci kembali sendiri.
- `auto_time` dikembalikan ke 1.

### 3: force-stop (Android 15)

`am force-stop`: service 0, alarm app 0, launcher di depan, Jangan Ganggu tetap menyala. App dibuka: layar kunci 1,15 dtk kemudian, alarm penjaga dan alarm bangun terpasang lagi.
```
fs=1796380347.204972278
17:32:27.294 zen=1 svc=0 top=com.google.android.apps.nexuslauncher/.NexusLauncherActivity sess=1
0
open=1796380347.464236945
lock=1796380348.617793987
17:32:28.650 zen=1 svc=1 top=app.belajaryuk.android/.lock.LockActivity sess=1
ELAPSED_WAKEUP #5: Alarm{c89e57 type 2 origWhen 456186 whenElapsed 456186 app.belajaryuk.android}
RTC_WAKEUP #17: Alarm{99eff62 type 0 origWhen 1796382420264 whenElapsed 2482815 app.belajaryuk.android}
```

### 4: tombol Stop (Android 15)

Tombol "Stop" di dialog "Active apps" (panel cepat, "1 app is active") ditekan lewat uiautomator. Waktu diukur dari baris logcat `Stopping app for user` sampai `wm_set_resumed_activity ... LockActivity`.

| Percobaan | Penjaga berbunyi lagi dalam | Kunci kembali |
|---|---|---|
| 1 | 21,2 dtk | 19,9 dtk |
| 2 (ditunggu sampai penjaga baru dipasang, kasus terburuk) | 45,0 dtk | 45,6 dtk |
| 3 | 25,4 dtk | 25,9 dtk |

- Kunci selalu kembali lewat alarm penjaga: `Start proc ... for broadcast {.../.session.SessionReceiver}`, lalu `Background started FGS: Allowed ... code:ALARM_MANAGER`.
- Tidak ada restart sticky: logcat menulis `fully stop app.belajaryuk.android/0 by user request` dan tidak ada `Scheduling restart`.
- Amatan: dialog "Active apps" sistem tetap tampil di atas layar kunci dengan tombol "Stopped" yang mati, sampai ditutup dengan Back.

### 5: Doze (Android 15)

> Usang: langkah 5 mengukur penjaga lama (alarm allow-while-idle, selang 45 dtk). Penjaga sekarang memakai `setExact` / `set` dan bisa ditunda Doze; lihat "Perbaikan akhir".

**5. Penjaga setelah Stop.** Stop ditekan, layar dimatikan, `battery unplug`, `deviceidle force-idle` (`mState=IDLE`). Penjaga dijadwalkan 15,6 dtk lagi; service kembali 16,4 dtk setelah Stop, masih `IDLE`.

**5b. Alarm akhir sesi, kuota bawaan.** Sesi 4 menit, Doze dipaksa sejak awal. `zen_mode` jadi 0 pada 946,009 untuk akhir 945,989 (+20 ms), masih `IDLE`. Riwayat allow-while-idle app berisi 6 entri: 5 penjaga dengan jarak 45 dtk dan alarm akhir.

**5c. Alarm akhir sesi saat kuota habis.**
- Konstanta sistem: `allow_while_idle_quota=72`, `allow_while_idle_window=+1h`. Kuota hanya terpakai saat Doze, dan penjaga 45 dtk memakai 80 per jam. Jadi pada sesi Doze yang lebih dari sekitar 54 menit, kuota habis sebelum alarm akhir sesi.
  > Catatan: angka 54 menit hanya berlaku untuk penjaga lama yang memakai alarm allow-while-idle. Penjaga sekarang tidak memakai kuota itu (lihat "Perbaikan akhir").
- Agar keadaan itu tercapai tanpa menunggu satu jam, kuota diturunkan: `device_config put alarm_manager allow_while_idle_quota 3`, lalu sesi 4 menit dalam Doze. Kuota sudah habis oleh sesi 5b sebelumnya.
  ```
  tag=*walarm*:app.belajaryuk.android.GUARD  policyWhenElapsed: requester=-2m38s290ms ... device_idle=+11m36s870ms
  tag=*walarm*:app.belajaryuk.android.WAKE   policyWhenElapsed: requester=+36s486ms  ... device_idle=+11m36s870ms
  ```
- Alarm akhir sesi ditunda sekitar 11 menit dari waktunya (36,5 dtk lagi menjadi 11 mnt 36,9 dtk lagi); penjaga terlambat sekitar 14 menit. Sesi tetap berakhir tepat waktu (+22 ms) hanya karena detak jantung service masih berjalan: CPU emulator tidak tidur. Di HP asli dalam Doze dalam, CPU tidur dan sesi diperkirakan baru berakhir saat alarm akhirnya berbunyi. Bagian ini belum diukur.
- Kuota dikembalikan (`device_config delete`, terbaca lagi 72).
- Perlu keputusan: selang penjaga, atau alarm akhir sesi yang tidak berbagi kuota (misalnya `setAlarmClock`), atau batas ini ditulis di spec. (Sudah diputuskan, lihat "Perbaikan akhir": penjaga tidak lagi memakai alarm allow-while-idle; alarm akhir sesi tidak berubah.)

### 6: jadwal sesudah perubahan (Android 15)

Di luar sesi. Proses app dimatikan dulu (`am kill`), supaya siaran terlihat sebagai `Start proc ... for broadcast`.
- **Zona:** Pengaturan, "Set automatically" dimatikan, zona diganti ke Jayapura (GMT+9, dari Jakarta GMT+7). `TIMEZONE_CHANGED` membangunkan `SystemReceiver`. Alarm bangun tetap tercetak `2026-12-11 16:21:00` dalam zona baru; alarm yang tidak diperbarui akan tercetak 18:21.
- **Tanggal:** "Set time automatically" dimatikan, tanggal diganti ke 11 Desember (jam 20:21). `TIME_SET` membangunkan `SystemReceiver`. Alarm bangun pindah dari 11 Desember 16:21 (sudah lewat) ke `2026-12-18 16:21:00`.
- **`adb install -r`** dengan tanggal masih 11 Desember: `Start proc ... for broadcast {.../.session.SystemReceiver}`, alarm bangun `2026-12-18 16:21:00`.
- Waktu dan zona otomatis dinyalakan lagi lewat Pengaturan; alarm kembali ke 11 Desember 16:21 WIB, jam perangkat sama dengan host.

### 7: izin overlay dicabut (Android 15)

`appops set ... SYSTEM_ALERT_WINDOW ignore` di tengah sesi. `permissionLost` tersimpan dalam 7,7 dtk. Notifikasi `id=3` "The lock lost a permission" muncul. Izin dikembalikan; sesi dihentikan lebih awal dan tercatat `INTERRUPTED`.

### 8: peringatan dan mulai terjadwal saat Doze (Android 15)

Jadwal disuntikkan ke preferensi (`run-as`), lalu app dibuka. Layar mati, `battery unplug`, `force-idle` sejak 17:57.
```
17:59:00.145 zen=0 IDLE   (sesi sebelumnya berakhir, +145 ms)
18:03:00.125 warn=1 IDLE  (peringatan untuk mulai 18:08)
18:08:00.149 zen=1 IDLE   (startedWall 18:08:00.011)
```

### Izin alarm exact dicabut (Android 15)

`appops set ... SCHEDULE_EXACT_ALARM ignore` di tengah sesi.
- Sistem mematikan proses: `Killing ...: schedule_exact_alarm revoked`, dan membatalkan alarmnya.
- Tugas MainActivity ada di belakang layar kunci, jadi sistem langsung membuka MainActivity lagi. Kunci kembali dalam sekitar 0,7 dtk. Restart service juga dijadwalkan (1000 ms).
- **Alarm sesudahnya tidak exact:** penjaga `window=+33s750ms`, alarm akhir sesi `window=+25m39s85ms`, `flags=0x20` (kuota kompatibilitas, `allow_while_idle_compat_quota=7` per jam). Penjaga bisa terlambat sampai sekitar 79 dtk, di atas batas 60 dtk langkah 4, dan alarm akhir sampai 25 menit.
- Apakah hilangnya izin ini saja memicu peringatan dan `INTERRUPTED` tidak bisa dilihat di sini: sesi ini sudah `permissionLost` dari langkah 7. Dari pembacaan kode: `LockService.poll()` hanya memeriksa akses penggunaan, overlay, dan Jangan Ganggu, padahal `requiredGranted` juga memuat alarm exact, dan spec §4.2 meminta peringatan bila izin penting hilang. Perlu keputusan. (Sudah diputuskan, lihat "Perbaikan akhir": hilangnya izin memunculkan peringatan dan mencatat `INTERRUPTED`.)
- Izin diberikan lagi: `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` sampai ke `SystemReceiver` dalam 1 ms. Kedua alarm exact lagi (`window=0 exactAllowReason=permission`).
- Pengaturan diblokir saat sesi, jadi pengguna biasa sulit mencabutnya di tengah sesi.

### `adb install -r` di tengah sesi (Android 15)

Dua kali (APK percobaan, lalu APK asli). `Killing ...: stop app.belajaryuk.android due to installPackageLI`, lalu `Start proc ... for broadcast {.../.session.SystemReceiver}`. Layar kunci kembali 1,6 dtk setelah proses dimatikan (478,332 dikurangi 476,688). Keluaran percobaan kedua:
```
installed=1796380477.214393924
lock=1796380478.331557507
1796380476.688 ActivityManager: Killing 9301:app.belajaryuk.android/u0a208 (adj 0): stop app.belajaryuk.android due to installPackageLI
1796380477.261 ActivityManager: Start proc 865:app.belajaryuk.android/u0a208 for broadcast {app.belajaryuk.android/app.belajaryuk.android.session.SystemReceiver}
1796380478.165 ActivityManager: Background started FGS: Allowed [callingPackage: app.belajaryuk.android; callingUid: 10208; uidState: RCVR; ...
1796380478.293 ActivityTaskManager: START u0 {flg=0x10000000 cmp=app.belajaryuk.android/.lock.LockActivity} with LAUNCH_SINGLE_TASK from uid 10208 (BAL_ALLOW_SAW_PERMISSION) ...
```

### Daftar terbaru dan `onTopResumedActivityChanged` (Android 15)

- **3 tombol:** `KEYCODE_APP_SWITCH` saat layar kunci di depan. Launcher sempat di depan, lalu layar kunci kembali 0,2 dtk kemudian; tangkapan layar 5 dtk kemudian menunjukkan layar kunci.
  - Catatan: setelah navigasi diganti, tombol Recents tidak berbuat apa-apa sampai launcher dimulai ulang (`am force-stop` launcher). Hasil di atas diambil sesudah launcher dimulai ulang. Ketukan tombol Recents di layar (bukan tombol keyboard) tidak memicu apa-apa dua kali; sebabnya tidak dicari.
- **Gestur:** satu gesekan ke atas (1,2 dtk) membuat launcher di depan dan layar kunci kembali 0,4 dtk kemudian, tanpa gambaran terbaru yang tertinggal. Hasilnya sama dengan gerakan Home, jadi tidak pasti daftar terbaru yang terbuka. Batas yang diterima tetap berlaku: daftar terbaru dengan navigasi gestur di Android 15 tidak pasti dilempar kembali.
- **Percobaan sementara (tidak di-commit, sudah dikembalikan):** log di `onTopResumedActivityChanged` dan `onWindowFocusChanged` di `LockActivity`.
  - Panel notifikasi dan panel cepat: hanya `focus=false` lalu `focus=true`. `onTopResumedActivityChanged(false)` **tidak** terpanggil.
  - Gesekan ke atas (Home atau daftar terbaru, tidak terbedakan): `topResumed=false`, karena launcher menjadi aktivitas teratas.
  - Jadi panel hanya mengubah fokus, sedangkan meninggalkan layar kunci ke launcher memicu `topResumed=false`. Daftar terbaru sendiri belum dipastikan: tekanan 3 tombol yang bersih dijalankan dengan APK asli, tanpa log percobaan.

### Peringatan yang ditutup saat sesi berjalan (Android 15)

Jadwal "Tauhid" mulai 17:57. "Mulai sekarang" 6 menit pada 17:48. Peringatan muncul 17:52:00 saat sesi berjalan, digeser pada 17:52:10. Dari 17:52:14 sampai 17:57:00 (15360 sampel) jumlah notifikasi `id=2` tetap 0. Rentang itu melewati beberapa alarm penjaga dan akhir sesi pada 17:54:04. "Tauhid" mulai sendiri pada 17:57:00.

### App disematkan (Android 15)

`settings put secure lock_to_app_enabled 1`. Menu kartu Chrome di daftar terbaru tidak menampilkan "Pin" (sebab tidak dicari), jadi Chrome disematkan dengan `am task lock <id>` (`mLockTaskModeState=PINNED`). Jadwal "Hadits" mulai 18:18:00:
```
18:18:00.195 top=Chrome ourwin=0 lost=0 zen=1
18:18:00.673 top=Chrome ourwin=1 lost=0 zen=1   (overlay menutupi)
18:18:09.745 top=Chrome ourwin=1 lost=1 zen=1   (watchdog menyerah)
18:18:09.799 top=Chrome ourwin=0 lost=1 zen=1   (overlay dilepas)
```
Sesudah itu Chrome bisa dipakai sampai sesi berakhir. Riwayat: `INTERRUPTED`. Setelah `am task lock stop`, layar kunci langsung di depan. Peringatan 5 menit tetap muncul saat Chrome disematkan.

### Setup dan Pengaturan (Android 15)

Izin overlay dicabut di luar sesi agar kartu izin muncul. Home, "Open permission setup", Back: Home. "Start now", Start (gagal: "The session did not start..."), "Open permission setup", Back: Home. Pengaturan, "Open permission setup", Back: Pengaturan; Back: Home; kartu Home, Setup, Back: Home.

### Android 8

- **Pengaturan:** penggeser tunggu ke ujung kiri: tampil `0:30`, tersimpan `exitWaitSeconds:30`. Tema Gelap lalu "Follow the phone", bahasa Indonesia lalu English: tersimpan dan tampilan berganti.
- **Jangan Ganggu global:** pengguna menyalakan Jangan Ganggu dari panel cepat ("alarms only", `zen_mode=3`). Sesi mulai: `ZEN_MODE_IMPORTANT_INTERRUPTIONS`, snapshot `filter:4`. Berhenti lebih awal (tunggu 0:29, ketik ulang): `zen_mode=3` dan `ZEN_MODE_ALARMS` lagi, tetap 3 dalam 6 dtk berikutnya. Aturan manual kini tercatat `enabler=app.belajaryuk.android`, sesuai catatan spec §4.2.
- **Layar sesi selesai:** sesi 1 menit berakhir saat layar kunci di depan; tampil "Session finished", "1 minute of study", "Sharaf", "Back to home".
- **Langkah 3:** `am force-stop`: service 0, alarm 0, launcher di depan. Dibuka lagi: layar kunci, kedua alarm terpasang lagi. Jam diukur per detik:
  ```
  18:30:05.N zen=1 svc=0 top=com.google.android.apps.nexuslauncher/.NexusLauncherActivity sess=1
  0
  lock_after=0s
  18:30:05.N zen=1 svc=1 top=app.belajaryuk.android/.lock.LockActivity sess=1
  ELAPSED_WAKEUP #0: Alarm{abbf7e1 type 2 when 275596 app.belajaryuk.android}
  RTC_WAKEUP #0: Alarm{836bf8c type 0 when 1796384404853 app.belajaryuk.android}
  ```
- **Langkah 7:** `permissionLost` 5 dtk setelah izin overlay dicabut, notifikasi "The lock lost a permission", riwayat `INTERRUPTED`.
- **Jadwal lewat layar jadwal:** "+ New schedule", subjek, Jumat, jam 6:40 PM lewat pemilih jam, 4 menit, niat. Tersimpan; alarm bangun 18:35:00. Keyboard emulator mengoreksi niat menjadi "paham baby ini"; ini akibat cara mengetik, bukan app.
- **Langkah 8 dan 5b:** layar mati, `force-idle` sejak 18:32:18:
  ```
  18:35:00 warn=1 zen=0 svc=0 IDLE
  18:40:00 warn=1 zen=1 svc=1 IDLE   (startedWall 18:40:00.002)
  18:44:00 warn=1 zen=0 svc=0 IDLE   (COMPLETED)
  ```
  Penjaga tetap berbunyi 45 dtk setelah mulai, walau Android 8 membatasi alarm allow-while-idle sekali per 9 menit (`allow_while_idle_long_time=+9m0s0ms`). Diduga karena service latar depan memakai batas pendek (`allow_while_idle_short_time=+5s0ms`); sebabnya tidak dibuktikan.
- **Langkah 6:** zona diganti ke Tokyo (GMT+9) lewat Pengaturan: `SystemReceiver` ada di daftar penerima `TIMEZONE_CHANGED`, alarm bangun tetap `2026-12-11 18:35:00` dalam zona baru. Tanggal diganti ke 11 Desember: `SystemReceiver` menerima `TIME_SET`, alarm pindah ke `2026-12-18 18:35:00`. `adb install -r`: `SystemReceiver` menerima `MY_PACKAGE_REPLACED`, alarm tetap `2026-12-18 18:35:00`. Otomatis dinyalakan lagi.
- **App terblokir dibuka dengan `monkey`:** untuk tiap paket `monkey -p <paket> -c android.intent.category.LAUNCHER 1`, tunggu 7 dtk, lalu aktivitas teratas:
  ```
  Events injected: 1
  com.google.android.youtube -> app.belajaryuk.android/.lock.LockActivity
  Events injected: 1
  com.android.settings -> app.belajaryuk.android/.lock.LockActivity
  Events injected: 1
  com.google.android.calendar -> app.belajaryuk.android/.lock.LockActivity
  ```
- **Daftar terbaru (3 tombol):** `RecentsActivity` dibuka, layar kunci kembali di depan sekitar 0,3 dtk kemudian; tangkapan layar 3 dtk kemudian menunjukkan layar kunci.
- **Langkah 1:** sesi 15 menit, `adb reboot`. `sys.boot_completed` 10 dtk kemudian. Siaran mana yang membangunkan `SystemReceiver` tidak tercatat.
  ```
  lock_at=18:48:02 uptime=6.81
  18:48:02.N zen=1 svc=1 top=app.belajaryuk.android/.lock.LockActivity sess=1
  18:48:02.679 I/ActivityManager: Start proc 4396:app.belajaryuk.android/u0a76 for broadcast app.belajaryuk.android/.session.SystemReceiver
  18:48:02.901 I/ActivityManager: START u0 {flg=0x10000000 cmp=app.belajaryuk.android/.lock.LockActivity} from uid 10076
  18:48:02.906 I/am_set_resumed_activity: [0,app.belajaryuk.android/.lock.LockActivity,minimalResumeActivityLocked]
  ```
- **Langkah 2:** `adb root` berhasil. `date 120421502026.00` (maju sekitar 3 jam) di tengah sesi: layar kunci "Time left 14:25", "Until 10:04 PM". Restart.
  - **Jam perangkat jadi 1 Januari 1970** setelah boot (`date +%s` = 3), bukan jam yang diubah dan bukan jam host.
  - Layar kunci kembali sendiri: "Time left 14:35", "Until 7:14 AM". Sisa naik 10 dtk dibanding sebelum restart, tetapi tetap di bawah 15 menit dan tidak negatif.
  - Setelah `auto_time 1`, jam benar lagi; layar kunci "Time left 14:24", "Until 7:03 PM".
  - **GAGAL (ringan):** sesi dihentikan lebih awal dan riwayat mencatat `{"start":6097,"end":1796384963918,...,"outcome":"STOPPED"}`. Awal sesi diambil dari jam 1970 saat boot. Lama belajar yang dihitung dari riwayat ini salah. Cara mengulang: Android 8 emulator, sesi berjalan, `adb root`, `settings put global auto_time 0`, `date <jam lain>`, `adb reboot`, tunggu kunci kembali, nyalakan `auto_time`, lalu akhiri sesi.

## Yang masih butuh HP asli

> Daftar yang masih berlaku untuk dijalankan: [daftar gabungan uji HP asli](../uji-hp-asli.md). Isi di bawah dibiarkan sebagai riwayat.

- Panggilan WhatsApp saat sesi.
- Penghemat baterai pabrikan.
- Layar panggilan bawaan pabrikan.
- "Pengaturan terbatas" dan Play Protect.
- Android 9 sampai 14, dan Android 16.
- Play Store diblokir saat sesi (emulator ini tidak punya Play Store).
- Panggilan darurat dan SOS.
- Xiaomi: izin pop-up saat berjalan di latar belakang. Tanpa izin itu kunci menyerah sekitar 10 dtk: penutup dilepas, sesi ditandai terputus, dan peringatan muncul.
- Warna ikon bilah navigasi bila tema app berlawanan dengan tema HP.
- Sesi panjang (lebih dari sekitar 54 menit) dalam Doze sungguhan, dengan CPU benar-benar tidur (lihat langkah 5c).
  > Catatan: batas 54 menit berasal dari penjaga lama (allow-while-idle). Dengan penjaga sekarang, yang tetap perlu diuji adalah sesi panjang dalam Doze sungguhan dan alarm akhir sesinya.

Log dan tangkapan layar mentah hanya ada di komputer pengembang dan tidak ikut repositori.

## Perbaikan akhir, 4 Desember 2026 (malam)

Gelombang perbaikan setelah review akhir, commit `ee983b4`..`e4f389f`. Semua angka dari emulator `BelajarYuk_API_35` dan `BelajarYuk_API_26`, APK debug dari `e4f389f`.

**Yang diubah:**
- Alarm penjaga memakai `setExact` / `set` (tiga jalurnya), bukan varian allow-while-idle. Alarm akhir sesi (WAKE) tidak berubah. Akibatnya: proses yang mati saat Doze baru kembali saat perangkat bangun.
- Izin alarm exact yang hilang di tengah sesi memunculkan peringatan dan mencatat sesi `INTERRUPTED`. Kunci tetap menutup app.
- Pengaturan saat jadwal hanya diperingatkan atau segera mulai memakai teks "sedang berjalan atau segera mulai".
- Pemilik `WEB_SEARCH` (app Google) tidak ditawarkan sebagai app pesan.
- Jadwal yang mulai saat layar app terbuka langsung membuka layar kunci.
- Awal dan akhir riwayat dijaga di dalam jendela sesi, dan akhir tidak pernah sebelum awal.

**Uji ulang:**

| Uji | Android 15 | Android 8 |
|---|---|---|
| Tes dan build: `./gradlew :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` | **LULUS**: 167 tes, 0 gagal; lint 0 error, 15 peringatan | - |
| Jadwal uji sisa dihapus | Sharaf 16:26, Tauhid, Fiqih, Hadits (Jumat, aktif) | Tafsir |
| Bendera alarm | GUARD `flags=0x1`, WAKE `flags=0x5` | GUARD `flags=0x1`, WAKE `flags=0x5` |
| Tombol Stop asli ("1 app is active") | **LULUS**: kunci kembali 10,9 dtk dan 39,3 dtk; `Background started FGS: Allowed ... code:ALARM_MANAGER` | TIDAK DIUJI |
| 5c: kuota 3, sesi 4 menit, `force-idle` | **LULUS**: alarm akhir tidak ditunda | TIDAK DIUJI |
| Jadwal mulai saat Home app di depan | **LULUS**: layar kunci 0,41 dtk setelah mulai | TIDAK DIUJI |
| "Mulai sekarang": layar kunci dibuka sekali | **LULUS**: satu `START`, tanpa `am_new_intent` | TIDAK DIUJI |
| Izin alarm exact dicabut di sesi bersih: peringatan dan `INTERRUPTED` | **LULUS** | TIDAK DIUJI (tidak ada izinnya) |
| Daftar app pesan tanpa app Google | **LULUS**: WhatsApp (bawaan), Drive, Gmail, Messages | TIDAK DIUJI |
| Pengaturan, Setup, Back, Back | **LULUS**: Pengaturan, lalu Home | TIDAK DIUJI |
| Sesi 1 menit mulai dan selesai | - | **LULUS**: `COMPLETED` |
| Teks Pengaturan saat jadwal segera mulai | TIDAK DIUJI | TIDAK DIUJI |
| Riwayat setelah restart dengan jam 1970 | TIDAK DIUJI | TIDAK DIUJI (hanya tes unit) |

**Rincian:**
- Tombol Stop 1: `Stopping app` pada `...6999.030`, `LockActivity` kembali pada `...7009.953`. Tombol Stop 2: `...7106.181` ke `...7145.490`; penjaga waktu itu dijadwalkan 40,9 dtk lagi. Baris FGS Stop 2 terpotong dalam catatan sebelum kolom `code`, jadi `ALARM_MANAGER` hanya tercatat untuk Stop 1. Sesi 6 menit itu tetap selesai `COMPLETED`.
- 5c, 12 dtk sebelum akhir (`mState=IDLE`):
  ```
  WAKE   policyWhenElapsed: requester=+12s32ms app_standby=-3m47s753ms device_idle=-3m45s783ms
  GUARD  policyWhenElapsed: requester=-3m2s756ms app_standby=-3m47s755ms device_idle=+11m14s216ms
  ```
  "Allow while idle history" kosong untuk app ini selama Doze. Dump pada 19:33:31 berisi satu entri (`-9s49ms`), jadi alarm berbunyi sekitar 19:33:22, waktu akhir sesi. Entri itu bukan penjaga: penjaga memakai `flags=0x1` (tanpa allow-while-idle). Penjaga yang ditunda Doze adalah biaya yang diterima, bukan kegagalan. Kuota dipulihkan (`allow_while_idle_quota=72`), Doze `unforce`, `battery reset`.
- Jadwal saat Home di depan: mulai 19:36:00; `START u0 {cmp=.../.lock.LockActivity}` pada `...7760.411`, `MainActivity` dijeda `...7760.422`.
- Izin alarm exact dicabut dengan `appops set ... SCHEDULE_EXACT_ALARM deny`: `Killing ... schedule_exact_alarm revoked`, lalu `Start proc ... for top-activity`; layar kunci kembali 0,63 dtk kemudian. Notifikasi "The lock lost a permission" berisi teks baru. Selama dicabut: GUARD `flags=0x0` (jendela `+33s750ms`), WAKE `flags=0x20` (jendela `+2m53s`). Riwayat: `{"start":1796387938978,"end":1796388178978,"subject":"","outcome":"INTERRUPTED"}`. Proses lama dimatikan 1 ms setelah izin hilang (`...7947.482` ke `.483`), sedangkan `PermissionWatch` butuh 10 bacaan (sekitar 5 dtk), jadi sesi yang dijalankan ulang yang mencatatnya. Izin diberikan lagi (`SCHEDULE_EXACT_ALARM: allow`).
- Yang membangkitkan sesi setelah pencabutan adalah aktivitas teratas, bukan penjaga: alarm exact ikut terhapus. Tanpa izin itu, alarm akhir tidak exact dan bisa terlambat sampai jendelanya (di sini sekitar 3 menit); sesi ini tetap berakhir 19:42:59 karena layar menyala.
- App Google: `cmd package query-activities -a android.intent.action.WEB_SEARCH` hanya memberi `com.google.android.googlequicksearchbox`. Drive dan Gmail masih bisa dipilih.
- Android 8: sesi 1 menit 19:44:04 sampai 19:45:04, `COMPLETED`.
