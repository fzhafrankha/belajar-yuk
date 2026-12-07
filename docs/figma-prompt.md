Design "Belajar Yuk!", a desktop study-focus app (macOS, Windows, Linux) that blocks everything except an allow list during scheduled study sessions. The user is a student at an Islamic boarding school who intends to study but gets distracted by devices.

Create ALL of the screens listed below in one go, with one consistent design system, connected as a clickable prototype.

STYLE
Calm, low-stimulation, no gamification, no decorative illustrations. Dark mode by default, plus a light mode variant, using exactly this soft palette (light / dark): focus periwinkle #5559B5 / #AAAEEC (primary button, navigation, links); lamp apricot #E9B97D / #E9BF8C (timer, progress, target marker); done sage #3E8C6C / #8CCBAA (session finished, target reached); emergency coral #C0605A / #E49A93 (early unlock, errors); background #F8F6F2 / #181A24; card #FFFEFB / #20222E; soft indigo #ECEDF7 / #2D3049 (chips, selected items); line #E4E0D8 / #3A3D52 (hairlines, dividers); muted text #666879 / #ABADBF; text #2A2C3D / #ECEBF2. Colour rules: about 60% neutral, 30% indigo, 10% amber. The lock (running session) screen is always dark. One indigo primary button per screen; other buttons are outlined or soft indigo. Amber is never used for buttons; on light backgrounds it is only a chip or badge fill, and amber text uses #86592A. Green appears only when a session is finished or a target is reached. Red is only for early unlock and errors, kept small (text or icon, never a large button). Text on core colours is white in light mode (#2A2C3D on amber) and #181A24 in dark mode. Generous spacing, 8px grid, rounded corners (10px). Instrument Sans (bundled variable font, weights 400 and 500; 600 only on the primary button label) with tabular numerals for all timers. Type scale 12/14/16/20/28, plus 40 and 72 for large headings and the timer. Spacing in multiples of 4. Lists are hairline rows (min height 56), not cards; secondary actions are text buttons. WCAG AA contrast, visible keyboard focus states. The app is bilingual (Indonesian and English): show UI copy in Indonesian, add an ID | EN switch, and let every label grow about 30% without breaking the layout. Desktop frame size 1280x800. Use auto layout and reusable components (button, chip, list row, input, modal, timer).

SCREENS

1. Language and welcome. First-launch screen: choose language (Bahasa Indonesia / English), one sentence explaining the app, primary button "Mulai", secondary link "Lewati kuis".

2. Study technique quiz and result. A short quiz, one question per screen, with a progress indicator. Sample question: "Biasanya kamu belajar untuk apa?" with options "Menghafal", "Memahami konsep", "Latihan soal", "Menyelesaikan tugas". Result screen: recommends a study technique (for example Pomodoro, active recall, spaced repetition), with a two-line reason, how to do it in three steps, and a button "Pakai di jadwal". Do not use visual/auditory/kinesthetic "learning styles".

3. Home. Schedule list, each row showing days, start time, duration, subject and an on/off switch. Examples: "Senin, Rabu · 19.30 · 60 menit · Nahwu" and "Setiap hari · 05.00 · 30 menit · Hafalan". Buttons "+ Jadwal baru" and "Mulai sekarang". Small card with the recommended technique. Include an empty state.

4. Create or edit schedule. Form: subject name, day picker, start time, duration, one-line intention ("Niat belajar"). Allow list editor with three tabs: Apps (pick installed apps), Sites (add a domain), YouTube (add a specific video or playlist; the YouTube home feed and Shorts stay blocked). Fixed, non-removable note: "Selalu diizinkan: Telepon, SMS, Kontak, WhatsApp. Notifikasi disenyapkan, panggilan tetap berdering."

5. Five-minute warning. Small modal: "Sesi Nahwu mulai dalam 5 menit. Simpan pekerjaanmu." with a countdown and an "Oke" button.

6. Running session. Full screen, distraction-free. Large countdown "42:17", subject and end time above it. A row of allowed items that can be opened. A visible "always allowed" row for Phone, SMS, Contacts, WhatsApp (muted). Sound panel with three independent controls, each with its own volume slider: local music file (play, pause, next), online ambience (rain, forest, cafe), and focus noise (Brown, Pink, White). Low-emphasis link "Berhenti lebih awal". Also show an offline state where online ambience is disabled with a short explanation, while local files and focus noise keep working.

7. Early exit, two steps. Step 1: "Tunggu dulu. Sisa belajarmu 42 menit." with a 2:00 countdown and a primary button "Lanjut belajar". Step 2, after the countdown: the user retypes their intention exactly before a low-emphasis "Berhenti" button becomes enabled. "Lanjut belajar" stays the primary action. No guilt-trip wording. Emergency apps stay reachable.

8. Session complete. Calm confirmation with minutes studied, the subject, and a button back to Home. No confetti, no streak pressure.

9. Settings. Language (ID/EN), theme, early-exit waiting time, the always-allowed list (read only). Show a locked state with the message "Tidak bisa diubah saat sesi berjalan".

ANDROID VARIANT
After the desktop screens, adapt screens 3, 4, 6 and 7 to an Android frame (360x800) with the same components and bottom navigation.
