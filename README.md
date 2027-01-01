# Eelmoo

Pendamping akademik offline-first untuk mahasiswa UPNVJT (Ilmu2 & SIAMIK).

**Status:** V1 + Phase 2–12 review fixes complete (Android native, Kotlin + Jetpack Compose + Material 3, `minSdk = 26`). Repo: `https://github.com/Alfar0nt/Eelmoo`. Belum ada APK release; masih pengembangan aktif.

## Build & install

Requires the project-local JDK/Android toolchain used during development.

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Run checks:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

## Features

- **Offline-first** Room-backed schedule, courses, deadlines/tasks, announcements, profile, KRS, presensi, transkrip, and semester archive.
- **Tabs:** Beranda, Jadwal, Portal, Akademik; initials avatar top-right on all four tabs.
  - Beranda: `Jadwal Hari Ini` (maks. 2 kelas: sedang berlangsung + berikutnya, `Lihat semua` bila lebih), `Tenggat Terdekat`, checklist `Mulai dari sini` (login/sync SIAMIK & Ilmu 2, lengkapi profil, atur jadwal; hilang otomatis saat selesai), `Pengumuman`.
  - Jadwal: `Jadwal Kuliah` | `Tugas` segmented; bottom-nav label `Jadwal` berubah jadi `< Tugas >` saat tab Jadwal aktif; selector 5 hari kerja (Sen–Jum); validasi bentrok jadwal (dialog konfirmasi tetap tambah / ubah) dan toast error di atas layar.
  - Portal: landing dua kartu SIAMIK & Ilmu 2 (`Buka`, `Sinkronkan`, plus `Sinkronkan keduanya`) → WebView per situs; sinkron berjalan di latar dengan progress bar; bila sesi belum ada/kedaluwarsa muncul dialog `Perlu login` lalu lanjut otomatis setelah login. Di dalam WebView header berubah jadi `[←]` + `Reload` + `Sinkron` (profil & menu setelan disembunyikan); tombol Back sistem mengikuti riwayat halaman web sebelum kembali ke landing.
  - Akademik: ringkasan IPK/SKS/kehadiran, Riwayat Akademik (KHS/Transkrip/Presensi), roadmap Magang/PKL/KKN, arsip semester read-only, wizard semester.
- **Design system:** dua gaya (Neo-Brutalism default + Apple-like) × Gelap/Terang; font Space Grotesk/Space Mono; dynamic color hanya pada Apple-like.
- **Tema WebView:** CSS/JS injeksi Neo-Brutalism (dark/light) untuk SIAMIK dan Ilmu 2, termasuk halaman login SIAMIK custom, skeleton loading native, dan ganti style/tema tanpa reload.
- **Sinkronisasi SIAMIK:** profil, KRS, presensi, transkrip (KHS/IPS/IPK diturunkan); hasil sync memakai dialog `Terapkan keduanya` (simpan profil + impor KRS + update semester aktif), semester aktif dideteksi dari transkrip (`max + 1`) dan hanya diterapkan lewat dialog; sesi memakai cookie `ASPSESSIONID` yang tersimpan di WebView.
- **Ilmu 2:** sync mata kuliah + tugas lewat AJAX `core_calendar_get_action_events_by_timesort` (±180 hari) dengan fallback kalender (status selesai dari `Edit/Remove submission` vs `Add submission`), deteksi guest (`guest access`/tidak terdaftar → minta login), membuka tugas langsung ke halaman Moodle-nya, multi-tab prompt Moodle dijawab otomatis dengan "Cancel".
- **Impor KRS:** SIAMIK utama; upload PDF/foto (OCR ML Kit) sekunder; edit manual terakhir.
- **Lain-lain:** onboarding 4 halaman (`Lewati` hanya halaman 1, `Kembali` di halaman berikutnya, halaman `Notice` dengan kredit `Dibuat oleh Dhiar Harianto · SIFO 25`) + persetujuan Kebijakan Privasi & Syarat & Layanan (2 ceklis wajib) sekali-tampil; `Hapus data aplikasi` di section paling bawah (di bawah `Mode pengembang`) dengan konfirmasi ketik `yakin` lalu `yakin banget`; Tentang Eelmoo (creator, GitHub, Instagram, Saweria placeholder, lisensi MIT); developer mode + log debug in-app (tanpa credential/cookie); toggle notifikasi menonaktifkan pengingat kelas/tenggat/pengumuman; WorkManager, widget Glance, remote JSON static (updates/announcements/peta akademik), feedback toast global.

## Static JSON data

The app polls static files from `data/` on `Alfar0nt/Eelmoo`:

- `data/updates.json` — app version, changelog, APK link
- `data/announcements.json` — announcements and optional `start_new_semester` action
- `data/academic_roadmap.json` — per-prodi semester roadmap

Remote config: `https://raw.githubusercontent.com/Alfar0nt/Eelmoo/main/data`.

## Statistik

[![Unduhan rilis](https://img.shields.io/github/downloads/Alfar0nt/Eelmoo/total)](https://github.com/Alfar0nt/Eelmoo/releases)
[![Bintang](https://img.shields.io/github/stars/Alfar0nt/Eelmoo)](https://github.com/Alfar0nt/Eelmoo/stargazers)

[![Star History Chart](https://api.star-history.com/svg?repos=Alfar0nt/Eelmoo&type=Date)](https://star-history.com/#Alfar0nt/Eelmoo&Date)

Eelmoo tidak mengumpulkan analytics pengguna: tidak ada server, tidak ada telemetri, dan tidak ada data yang dikirim ke pengembang. Angka di atas hanya berasal dari GitHub (unduhan rilis publik dan bintang repositori), bukan statistik pemakaian aplikasi.

## Security

- No backend stores credentials, cookies, or academic data.
- SIAMIK credentials are encrypted locally with Tink/Android Keystore and excluded from backup.
- CSS/JS injection and bridge payloads are limited to the exact allowlisted Ilmu2/SIAMIK HTTPS origins and paths.
- CAPTCHA is never solved automatically; autofill only fills NPM/password, focuses CAPTCHA, no auto-submit.

## Design reference

Visual references live in `design/eelmoo-ui-b/` (dark default + Terang) and `design/eelmoo-ui-prototype/`; app code is Jetpack Compose/Material 3.

## Docs

- `docs/superpowers/specs/2026-12-30-eelmoo-design.md` — design spec + review notes
- `docs/spike-0-ilmu2-sso.md` — Spike 0 (Ilmu2 Google SSO di WebView)
- `.ai/IMPLEMENTATION-PLAN.md`, `.ai/STATUS.md` — rencana & catatan progres
- `LICENSE` — MIT
