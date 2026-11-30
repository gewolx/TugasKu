# TugasKu

<p align="center">
  <strong>Atur tugas, kelola deadline, belajar lebih terarah.</strong><br>
  Aplikasi Android untuk pelajar dan mahasiswa tetap teratur, dengan Asisten AI dan cadangan aman.
</p>

<p align="center">
  <a href="https://github.com/gewolx/TugasKu/releases/latest"><img alt="Unduh APK" src="https://img.shields.io/badge/Unduh-APK-1C70F6?style=for-the-badge&logo=android&logoColor=white"></a>
  <img alt="Platform Android" src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white">
  <img alt="Versi 1.0.0" src="https://img.shields.io/badge/Versi-1.0.0-8AB4FF?style=for-the-badge">
  <img alt="Min SDK 28" src="https://img.shields.io/badge/Min%20SDK-28-111827?style=for-the-badge">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-A97BFF?style=for-the-badge&logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=android&logoColor=white">
</p>

---

## Galeri slide

<p align="center">
  <a href="Screenshots/slideshow.webp"><img src="Screenshots/slideshow.png" alt="Slide otomatis tampilan aplikasi TugasKu" width="420"></a>
</p>

<p align="center">
  <sub>Slide otomatis penuh warna dari 24 tangkapan layar emulator <strong>Gewol API 37.0</strong>. Klik gambar untuk membuka versi WebP berkualitas tinggi.</sub>
</p>

---

## Kenapa TugasKu?

| Kebutuhan | Solusi di TugasKu |
|---|---|
| Tugas kuliah menumpuk | Satu daftar untuk tugas, tenggat, prioritas, subtugas, dan catatan |
| Takut terlewat deadline | Pengingat, kalender, ringkasan “Mendesak/Terlewat/Selesai”, dan notifikasi |
| Butuh bantuan belajar | Asisten AI untuk penjelasan materi, latihan, ringkasan, dan rencana belajar |
| Ingin data aman | Cadangan privat ke Google Drive `appDataFolder` dengan pratinjau sebelum restore |
| Ingin tampilan nyaman | Material 3, mode terang/gelap, warna tema, font, dan 14 bahasa |

---

## Fitur utama

- **Kelola tugas** — judul, mata pelajaran, pengajar, catatan, tenggat, prioritas, tag, subtugas, tugas kelompok, template, dan lampiran.
- **Beranda ringkas** — statistik Mendesak/Terlewat/Selesai, sapaan dinamis dengan animasi ketik, filter cepat, dan pencarian.
- **Navigasi modern** — `Tugas → Kalender → AI → Statistik → Pengaturan` dengan bottom bar kapsul dan transisi halus.
- **Asisten AI** — penjelasan materi, definisi, latihan soal, rencana belajar, dan ringkasan tenggat. Mendukung lampiran PDF, DOCX, XLSX, PPTX, dan teks. **Tugas dari chat hanya menjadi draf dan tersimpan setelah tombol Simpan ditekan.**
- **Akun & login** — email/password, Google, atau GitHub; tautkan/putuskan provider; ganti akun; foto profil lokal per akun; riwayat login.
- **Lupa kata sandi** — alur reset dengan email profesional, konfirmasi aman, dan kirim ulang setelah 60 detik.
- **Kalender** — tampilan bulanan dengan penanda tenggat dan daftar tugas per tanggal.
- **Statistik** — grafik penyelesaian 8 minggu dan progres per mata pelajaran.
- **Arsip & sampah** — pisahkan tugas selesai/diarsipkan dari tugas yang dibuang; tersedia restore dan snackbar undo.
- **Notifikasi** — riwayat notifikasi deadline, tertunda, digest, dan update, mengikuti bahasa aktif aplikasi.
- **Cadangan Google Drive** — folder privat `appDataFolder`, format biner CRC32, pratinjau restore, dan pengaturan ikut tersimpan.
- **Produktivitas** — digest harian, share sheet, undo snackbar, dan share target dari aplikasi lain.
- **14 bahasa** — Ikuti sistem, Bahasa Indonesia, English, Español, Français, Deutsch, Português (Brasil), 日本語, 한국어, 简体中文, العربية, हिन्दी, Basa Jawa, Basa Sunda.
- **Pembaruan aman** — notifikasi pembaruan sekali per versi dan verifikasi SHA-256 sebelum instalasi APK.

---

## Unduh dan instal

Unduh APK terbaru dari [GitHub Releases](https://github.com/gewolx/TugasKu/releases/latest). Buka file `TugasKu.apk` di perangkat Android dan ikuti petunjuk pemasangan. Jika diminta, izinkan pemasangan dari sumber tersebut.

**Persyaratan:** Android 9 (API 28) atau lebih baru.

---

## Catatan migrasi v1.0.0

Rilis **v1.0.0** memakai tanda tangan aplikasi baru. Aplikasi lama dengan tanda tangan berbeda tidak dapat diperbarui langsung.

1. Di aplikasi lama: **Pengaturan → Cadangkan ke Drive**.
2. Uninstall aplikasi lama.
3. Install TugasKu v1.0.0.
4. Login dengan akun yang sama.
5. **Pengaturan → Pulihkan dari Drive**.

---

## Izin dan privasi

TugasKu hanya meminta izin yang relevan:

- **INTERNET** — Firebase Auth, OAuth, AI, Drive backup, dan pengecekan update.
- **POST_NOTIFICATIONS** (Android 13+) — pengingat tugas dan digest harian.
- **CAMERA** (opsional) — hanya saat pengguna memilih ambil foto profil dari kamera.
- **Media/lampiran** — memakai Photo Picker / Storage Access Framework, tanpa izin penyimpanan permanen.
- **RECEIVE_BOOT_COMPLETED** — menjadwalkan ulang alarm setelah reboot/update/timezone.
- **REQUEST_INSTALL_PACKAGES** — instal APK pembaruan setelah konfirmasi pengguna.

Cadangan Drive disimpan di `appDataFolder` privat. Token tidak disimpan oleh aplikasi.

---

## Build dari source

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew assembleRelease testDebugUnitTest
```

Output: `app/build/outputs/apk/release/app-release.apk`

Buat `keystore.properties` di root (jangan commit):

```properties
storeFile=C:\\path\\ke\\keystore.jks
storePassword=***
keyAlias=***
keyPassword=***
```

---

## Saran dan laporan bug

Punya saran atau menemukan bug? Buka [GitHub Issues](https://github.com/gewolx/TugasKu/issues) atau kirim email ke [gewol.dev@gmail.com](mailto:gewol.dev@gmail.com). Sertakan versi aplikasi, perangkat Android, dan langkah untuk mengulangi masalah.

---

## Pengembang

**Gewol (Didik Pribadi)**

<p>
  <a href="https://github.com/gewolx"><img alt="GitHub" src="https://img.shields.io/badge/GitHub-gewolx-181717?style=for-the-badge&logo=github&logoColor=white"></a>
  <a href="https://instagram.com/didikpribadii"><img alt="Instagram" src="https://img.shields.io/badge/Instagram-didikpribadii-E4405F?style=for-the-badge&logo=instagram&logoColor=white"></a>
  <a href="https://www.tiktok.com/@gewolx"><img alt="TikTok" src="https://img.shields.io/badge/TikTok-%40gewolx-000000?style=for-the-badge&logo=tiktok&logoColor=white"></a>
  <a href="https://www.youtube.com/@gewolx"><img alt="YouTube" src="https://img.shields.io/badge/YouTube-gewolx-FF0000?style=for-the-badge&logo=youtube&logoColor=white"></a>
</p>

---

## Teknologi

- **Kotlin** — bahasa utama aplikasi Android.
- **Jetpack Compose** — UI deklaratif modern.
- **Material 3** — komponen dan sistem desain.
- **Firebase Auth / AI Logic** — autentikasi dan Asisten AI.
- **Google Drive appDataFolder** — cadangan privat per akun.
- **Cloud Functions** — alur lupa kata sandi.
- **App Check + Play Integrity** — perlindungan layanan backend.

---

## Lisensi

Hak cipta © 2026 Gewol (Didik Pribadi). Semua hak dilindungi kecuali dinyatakan lain.
