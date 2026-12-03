PUTUSAN: C

# Ketentuan YouTube untuk browser belajar (Task 2, risiko 5–7)

Catatan ini bukan nasihat hukum. Isinya hasil membaca dokumen resmi pada 2026-12-03.

## Alasan singkat

Spec §4.3 merencanakan dua hal yang dilarang tertulis oleh sumber resmi YouTube:

1. **Menyaring halaman youtube.com di WebView.** YouTube Developer Policies melarang API Client mengubah atau mengganggu antarmuka "YouTube Applications" tanpa izin tertulis. Definisi "YouTube Applications" menyebut youtube.com secara eksplisit. Syarat Layanan YouTube juga melarang mengubah bagian mana pun dari Layanan, kecuali yang diizinkan. Yang diizinkan hanya pemutar sematan. Karena itu putusan A gugur.
2. **Memblokir pergantian video di dalam pemutar sematan** (video terkait, layar akhir, tautan di pemutar). Developer Policies melarang memblokir bagian atau fungsi pemutar YouTube. Panduan kepatuhan resmi YouTube menyebut contoh persisnya: memblokir tautan di pemutar dan memblokir tautan Related Video setelah video selesai. Karena pembatasan di dalam pemutar pun bermasalah, putusannya C, bukan B.

Yang tetap aman: memutar video lewat pemutar sematan resmi, tanpa mengubah atau memblokir apa pun di dalam pemutar. Pemutar juga harus diberi identitas app lewat Referer.

App ini terikat Developer Policies karena memakai pemutar sematan. RMF menyebut pemakai pemutar sematan sebagai "API Clients" (lihat P3). API Services Terms mendefinisikan: "API Client means a website or software application (including a mobile application) developed by you that accesses, or uses, the YouTube API Services."

## Sumber yang dibaca (diakses 2026-12-03)

| Sumber | URL | Tanggal di halaman |
|---|---|---|
| YouTube Terms of Service (versi gl=US) | https://www.youtube.com/static?template=terms&hl=en&gl=US (tautan resmi: https://www.youtube.com/t/terms) | "Dated: December 15, 2023" |
| YouTube Terms of Service (versi gl=ID) | https://www.youtube.com/static?template=terms&hl=en&gl=ID | "Dated: January 5, 2022"; bunyi bagian *Permissions and Restrictions* sama dengan versi US |
| YouTube API Services Terms of Service | https://developers.google.com/youtube/terms/api-services-terms-of-service | "Last updated 2026-11-06 UTC" |
| YouTube API Services – Developer Policies | https://developers.google.com/youtube/terms/developer-policies | "Last updated 2026-11-06 UTC" |
| Required Minimum Functionality (RMF) | https://developers.google.com/youtube/terms/required-minimum-functionality | "Last updated 2026-11-06 UTC" |
| Complying with YouTube's Developer Policies (panduan) | https://developers.google.com/youtube/terms/developer-policies-guide | "Last updated 2026-09-14 UTC" |
| YouTube Embedded Players and Player Parameters | https://developers.google.com/youtube/player_parameters | "Last updated 2026-11-01 UTC" |
| YouTube IFrame Player API reference | https://developers.google.com/youtube/iframe_api_reference | "Last updated 2026-10-15 UTC" (tidak menyebut oEmbed) |
| Google Play – Device and Network Abuse | https://support.google.com/googleplay/android-developer/answer/9888379 | tanggal tidak dicatat |
| Google Play – Spam (Webviews and Affiliate Spam) | https://support.google.com/googleplay/android-developer/answer/9899034 | tanggal tidak dicatat |
| Google Play – Intellectual Property | https://support.google.com/googleplay/android-developer/answer/9888072 | tanggal tidak dicatat |
| YouTube robots.txt | https://www.youtube.com/robots.txt | — |
| oembed.com (spesifikasi oEmbed, **pihak ketiga, bukan YouTube**) | https://oembed.com/ | — |

Semua kutipan di bawah disalin dari teks halaman yang diunduh langsung. Tidak ada kutipan dari ringkasan.

## Pertanyaan 1 — Bolehkah app menyembunyikan atau memblokir bagian youtube.com di WebView?

**Jawaban: tidak, kecuali ada izin tertulis dari YouTube.**

- Developer Policies, III.F "YouTube Look and Feel":
  > "Taking both of those points into account, your API Clients must not change or interfere with user interfaces in YouTube Applications unless you have obtained YouTube's prior written approval. You can request that approval at this form ."
- Developer Policies, Definitions:
  > "" YouTube Applications " means YouTube websites, applications, services, products, pages, and other properties, including https://www.youtube.com , m.youtube.com , mobile applications like the YouTube Gaming application, and so forth, but excluding YouTube API Services ."
- YouTube Terms of Service, *Permissions and Restrictions* (versi US dan ID sama):
  > "You may also show YouTube videos through the embeddable YouTube player."
  > "You are not allowed to: access, reproduce, download, distribute, transmit, broadcast, display, sell, license, alter, modify or otherwise use any part of the Service or any Content except: (a) as expressly authorized by the Service; or (b) with prior written permission from YouTube and, if applicable, the respective rights holders;"
  > "circumvent, disable, fraudulently engage with, or otherwise interfere with any part of the Service (or attempt to do any of these things), including security-related features or features that (a) prevent or restrict the copying or other use of Content or (b) limit the use of the Service or Content;"
- Developer Policies, III.I (meniru pengalaman jelajah YouTube):
  > "API Clients must not mimic or replicate YouTube's core user experiences by recreating features or process flows unless they add significant independent value or functionality that improves users' interactions with YouTube. For example, an API Client must not recreate the browse experience from any YouTube Application without adding significant independent value to that flow."
- Developer Policies, III.E (scraping). Ini relevan bila app membaca isi halaman youtube.com untuk menyaringnya:
  > "You and your API Clients must not, and must not encourage, enable, or require others to, directly or indirectly, scrape YouTube Applications or Google Applications , or obtain scraped YouTube data or content."
- Google Play, Device and Network Abuse, contoh pelanggaran:
  > "Apps that access or use a service or API in a manner that violates its terms of service."
- Google Play, Spam (*Webviews and Affiliate Spam*):
  > "We don't allow apps whose primary purpose is to drive affiliate traffic to a website or provide a webview of a website without permission from the website owner or administrator."
  Kemungkinan besar aturan ini tidak terpicu, karena tujuan utama app adalah kunci belajar, bukan WebView youtube.com. Risiko Play yang nyata datang dari contoh Device and Network Abuse di atas: melanggar ketentuan YouTube bisa menjadi alasan penolakan.
- Bukti yang meringankan (panduan kepatuhan, bagian privasi, daftar "Don't use YouTube's API to"):
  > "Restrict, filter, or prohibit a user's access to content on YouTube without their knowledge or consent."
  Kalimat ini menyiratkan bahwa penyaringan dengan sepengetahuan pengguna dinilai berbeda. Tetapi kalimat itu ada di bagian privasi. Ia tidak membatalkan larangan III.F tentang mengubah antarmuka youtube.com.

## Pertanyaan 2 — Bolehkah kontrol, tautan, atau video terkait di pemutar sematan dicegah atau ditutupi?

**Jawaban: tidak.** Yang boleh hanya parameter dan fungsi yang tertulis di dokumentasi API.

- Developer Policies, III.I "Additional Prohibitions" ("You and your API Clients must not, and must not encourage, enable, or require others to:"):
  > "modify, interfere with, replace, or otherwise disable any functionality, data, or content made available as part of, or in connection with, YouTube API Services . For example, you must not remove, obscure, alter, or disable any links that appear in YouTube players or in API Data ."
  > "modify, build upon, or block any portion or functionality of a YouTube player;"
- Panduan kepatuhan, "Your API service must reflect a user's standard experience on YouTube.":
  > "Any service using the YouTube API can't diminish or remove features that are part of a user's standard experience on YouTube, such as captions, volume controls, etc."
  > "Modify, add to or block the standard playback function of the YouTube video player. Some examples include:"
  > "Blocking a link that would normally appear in the YouTube player from appearing in your application."
  > "Disabling or blocking Related Video links from appearing after the video completes."
  > "Links must open in the YouTube application whenever the application is available on a user's device, or if not installed, via the system web browser."
  > "Blocking the standard features of a YouTube player (like the settings wheel) from appearing in your API service."
  > "Apply any restrictions or block access to a user watching a video. If a user has to do anything besides clicking the play button, there's a good chance that you're violating this policy."
- RMF, *YouTube Player attributes* dan *Overlays and frames*:
  > "You must not make changes to the YouTube player that are not explicitly described by the API documentation."
  > "You must not display overlays, frames, or other visual elements in front of any part of a YouTube embedded player, including player controls. Similarly, you must not use overlays, frames or other visual elements to obscure any part of an embedded player, including player controls."
- Player Parameters, `rel`:
  > "After the change, you will not be able to disable related videos. Instead, if the rel parameter is set to 0 , related videos will come from the same channel as the video that was just played."
  > "Titles, channel information, and related videos are an important part of YouTube's core user experience, and these changes help to make the YouTube viewing experience consistent across different platforms."
- Batas pengecualian (Developer Policies, III.C):
  > "An API Client should not limit or reduce the functionality of a YouTube feature unless that limitation is a core aspect (as described in the examples below) of the API Client itself and that YouTube feature is not required by the RMF (" Permitted Feature Limitation ")."
  > "API Clients with Permitted Feature Limitations must explain to users why each limitation is in place and make clear that the limitation is not imposed by YouTube. [...] Within this explanation, an API Client should provide a mechanism for users to access the full feature (such as linking to YouTube Creator Studio or providing an expandable menu within the API Client)."
  Pengecualian ini memakai kata "should", sedangkan III.I memakai "must not". Pengecualian ini juga meminta jalan ke fitur penuh, padahal itu justru yang ditutup oleh kunci belajar. Jadi pengecualian ini tidak bisa dipakai untuk membenarkan blokir di dalam pemutar tanpa persetujuan YouTube.

Rencana §4.3 berbunyi "Pergantian video di dalam pemutar (video terkait, layar akhir) diblokir lewat kendali pemutar". Rencana itu cocok dengan contoh yang dilarang di atas.

## Pertanyaan 3 — Apa syarat referer/identitas app untuk pemutar sematan? (risiko 5)

RMF, *API Client Identity and Credentials*:
> "API Clients that use the YouTube embedded player (including the YouTube IFrame Player API) must provide identification through the HTTP Referer request header."
> "In WebView integrations such as a mobile app or desktop app, HTTP Referer is empty by default and the Referer is typically set using one of these techniques:"
> "In this configuration, the player is loaded in an HTML file that is bundled with the app. When loading this HTML file, setting the baseUrl parameter will set the Referer ." (contoh yang disebut: "Android loadDataWithBaseURL"; untuk loadUrl: "Android loadUrl with the Referer HTTP Header added")
> "When you explicitly provide Referer by setting a WebView parameter or adding an HTTP Header, the format is typically a fully qualified URL. Specify HTTPS as the protocol. Within the URL, the domain name must be your application identifier ("app ID") that is registered with the store that distributed your app to end users. If your app is provided to users through an alternative distribution channel, use the app ID that is registered with the operating system during app install. In most cases, your app ID will be a reversed domain name (also known as "reverse-DNS format"), like com.google.android.youtube ."
> "For API Clients with a high number of requests to YouTube (see Usage and Quotas ), additional credentials might be required to access the YouTube embedded player."
> "Failure to comply with these requirements might result in reduced functionality in the YouTube embedded player."
> "When integrating the YouTube embedded player in a WebView, use one of the OS-provided WebView types when available." (Android: "WebView or CustomTabs")
> "Embedded players must have a viewport that is at least 200px by 200px."

Panduan kepatuhan juga melarang:
> "Restrict or fail to provide accurate signals that allow YouTube to verify the origin and context of a playback."
> "Example: Failing to provide API Client identification or credentials."

Developer Policies, III.D:
> "You must not mask or misrepresent your identity or your API Client's identity when accessing or using YouTube API Services or when creating an API Project or API Credentials ."

Player Parameters, `origin`:
> "If you are using the IFrame API, which means you are setting the enablejsapi parameter value to 1 , you should always specify your domain as the origin parameter value."

Artinya untuk app ini: Referer `https://<applicationId>` sama dengan nama paket di Play. Caranya: `loadDataWithBaseURL` atau header Referer. Bila memakai IFrame API, isi `origin` dengan nilai yang sama.

Kewajiban lain untuk API Client (Developer Policies, III.A). Spec belum mencantumkannya:
> "API Clients must display a link to YouTube's Terms of Service ( https://www.youtube.com/t/terms ), and they must also state in their own terms of use that, by using those API Clients , users are agreeing to be bound by the YouTube Terms of Service."
Selain itu, kebijakan privasi app harus "notify users that the API Client uses YouTube API Services".

## Pertanyaan 4 — Bolehkah oEmbed dipakai untuk memeriksa pemilik video, dan adakah batas permintaan? (risiko 6)

- **Dokumentasi oEmbed dari YouTube: tidak disebut.** oEmbed tidak muncul di Developer Policies, API Services Terms, RMF, panduan kepatuhan, Player Parameters, atau IFrame API reference. Contoh endpoint `https://www.youtube.com/oembed?url=...&format=json` hanya ditemukan di oembed.com. Situs itu spesifikasi pihak ketiga, bukan dokumen YouTube. Contoh responsnya memuat `"author_name"` dan `"author_url"`.
- **Batas permintaan oEmbed: tidak disebut** di sumber resmi mana pun yang dibaca. Developer Policies hanya bicara kuota umum:
  > "YouTube may use quotas and place use restrictions to ensure that YouTube API Services are accessed and used as intended and that you and your API Clients do not reduce service quality or limit access for others."
- **Risiko kepatuhan (bukan temuan pasti).** Developer Policies, *Undocumented Services*:
  > "You must not use undocumented APIs without express permission. You must access data from YouTube API services only according to the means stipulated in the authorized documentation of that YouTube API service."
  Karena YouTube tidak mendokumentasikan oEmbed di situs developernya, larangan ini **mungkin** berlaku. Sumber yang dibaca tidak memastikannya.
- Terms of Service melarang akses otomatis:
  > "access the Service using any automated means (such as robots, botnets or scrapers) except (a) in the case of public search engines, in accordance with YouTube's robots.txt file; or (b) with YouTube's prior written permission;"
  robots.txt YouTube tidak memuat `/oembed` di daftar `Disallow`. Tetapi pengecualian robots.txt hanya untuk "public search engines". Permintaan oEmbed dalam spec terjadi satu kali per tindakan pengguna (saat mendaftarkan channel), lalu juga per video yang diputar. Apakah itu termasuk "automated means": tidak disebut.
- Developer Policies, III.I:
  > "use any technology other than YouTube API Services to access or retrieve API Data , including to access any portion of any YouTube audiovisual content;"

## Yang masih belum pasti

1. **oEmbed.** Statusnya sebagai layanan resmi dan batas permintaannya tidak ada di sumber resmi. Alternatif resmi untuk mengecek pemilik video adalah YouTube Data API (`videos.list`, field `snippet.channelId`). Pilihan itu butuh kunci API dan kuota, sehingga berlawanan dengan "tanpa kunci API" di §4.3.
2. **Pengecualian "Permitted Feature Limitation" (III.C).** Apakah YouTube menerima kunci belajar sebagai "core aspect" bila pengguna sendiri yang menyetujuinya? Panduan kepatuhan menyarankan langkah berikut bila ragu: "If, after reviewing this article and the policies linked to above, you're unsure whether your service is allowed, please apply for an API Compliance Audit". Hanya YouTube yang bisa menjawab.
3. **Tautan keluar dari pemutar saat sesi.** Panduan meminta tautan "must open in the YouTube application [...] or [...] via the system web browser". Kunci belajar memblokir app YouTube dan browser selama sesi. Bila app meneruskan tautan ke sistem lalu kunci OS menutupnya, apakah itu dihitung "blocking a link"? Tidak disebut.
4. **Versi Terms of Service per negara.** gl=US tertanggal 15 Des 2023, gl=ID tertanggal 5 Jan 2022. Klausul yang dikutip sama, tetapi versi yang berlaku untuk pengguna global bisa berbeda per negara.
5. **Halaman kebijakan Play.** Halaman yang dibaca tidak menulis tanggal pembaruan. Penilaian Play atas app tetap keputusan peninjau.
6. **`listType=user_uploads`.** Dokumentasi menyebut nilai `list` sebagai "the YouTube username". Belum diketahui apakah channel modern yang hanya punya handle bisa dimuat. Ini harus diuji.

## Yang harus berubah di spec §4.3 (putusan C) dan pilihannya

**Bagian §4.3 yang bertentangan dengan sumber:**
- "Menjelajah: di browser dalam app hanya halaman daftar video dan playlist milik channel terdaftar yang bisa dibuka. Alamat `/shorts/` diblokir." Ini membuka youtube.com yang disaring di WebView (P1).
- "Beranda, Shorts, dan rekomendasi tidak bisa dibuka." Kalimat ini benar selama youtube.com memang tidak dibuka sama sekali. Ia salah bila dicapai dengan menyaring halaman youtube.com.
- "Pergantian video di dalam pemutar (video terkait, layar akhir) diblokir lewat kendali pemutar." Ini dilarang (P2).
- "Bila pemilik tidak bisa dicek, video tidak diputar" beserta cek pemilik lewat oEmbed. Cara ini belum pasti boleh (P4).
- Belum ada: tautan ke YouTube Terms of Service, pernyataan dalam ketentuan app, dan pemberitahuan di kebijakan privasi bahwa app memakai YouTube API Services (P3).

**Pilihan (pengguna yang memutuskan sebelum Task 4 dan 10):**

1. **Sematan polos, tanpa memblokir di dalam pemutar.** App hanya memutuskan video atau playlist mana yang *dimulai*. Daftar isi dibuat dari data yang ditempel pengguna, tanpa membuka youtube.com. Pemutar memakai parameter yang tertulis di dokumentasi saja, misalnya `rel=0` ("related videos will come from the same channel"). Akibatnya pengguna bisa berpindah ke video lain di dalam pemutar. Penyaringan hanya berlaku di titik mulai, dan batas ini harus disampaikan kepada pengguna. Tautan keluar dari pemutar diteruskan ke sistem (lihat ketidakpastian 3).
2. **Daftar isi lewat pemutar playlist resmi.** Gunakan `listType=playlist&list=<id>` atau `listType=user_uploads`. Ini menggantikan halaman daftar youtube.com, dan perpindahan video di dalam playlist adalah fungsi bawaan pemutar. Batas pilihan 1 tetap berlaku untuk video terkait dan tautan.
3. **Minta izin tertulis YouTube.** Gunakan formulir di III.F untuk mengubah antarmuka youtube.com, dan/atau ajukan API Compliance Audit untuk pembatasan pemutar sebagai *Permitted Feature Limitation*. Waktu dan hasilnya tidak bisa dipastikan. Fitur YouTube tersaring ditunda sampai ada jawaban.
4. **YouTube tidak masuk browser belajar di Tahap 1.** Pertahankan hanya pilihan yang sudah ada di spec: pengguna sengaja mengizinkan app YouTube utuh, tanpa penyaringan, dengan peringatan. Ini paling aman dan paling sedikit kode.

Pilihan 1, 2, dan 4 bisa digabung. Untuk cek pemilik video, pilih salah satu: (a) tetap memakai oEmbed dengan risiko III.D.7 yang disebut terang-terangan; (b) memakai YouTube Data API dengan kunci API dan kuota; atau (c) tanpa cek pemilik, sehingga hanya video atau playlist yang didaftarkan langsung yang bisa diputar.
