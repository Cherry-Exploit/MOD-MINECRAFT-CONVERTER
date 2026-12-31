# MINECRAFT MOD CONVERTER ULTIMATE

> ONE MOD. TWO EDITIONS. UNLIMITED POSSIBILITIES.

Aplikasi Android native (**Kotlin + Jetpack Compose + Material 3 + Firebase AI Logic**) untuk mengonversi, memperbaiki, menganalisis, mengedit, dan mengubah versi mod Minecraft **Java Edition** dan **Bedrock Edition** langsung di perangkat Android.

## Fitur Utama

- **Dashboard Futuristik**: Tema hitam pekat obsidian dengan aksen hijau neon Minecraft & cyan, statistik nyata dari Room Database lokal, dan ikon launcher kustom adaptif.
- **Multi-File Mod Importer**: Mendukung `.jar`, `.zip`, `.mcpack`, `.mcaddon`, `.mcworld`, `.mcproject`, `.json`, `.mcmeta`, `.png`, `.tga`, `.ogg`, dan `.fsb` melalui Android Storage Access Framework (zero broad storage permissions) dengan batas upload yang dapat dikonfigurasi (default **500 MB**).
- **Mode Konversi**: `JAVA TO BEDROCK`, `BEDROCK TO JAVA`, `AI MOD REPAIR`, dan `FORMAT CONVERTER`.
- **Minecraft Version Changer**: Preset `1.20.1`, `1.20.4`, `1.21`, `1.21.50`, `1.21.60`, `1.21.80`, `1.26.50` (unverified notice), serta `Custom Version` lengkap dengan pengecekan kompatibilitas dan dependency.
- **Real-Time 10-Stage Pipeline**: Proses nyata di background (`Dispatchers.IO`) dengan proteksi keamanan **ZIP Bomb**, **Zip Slip**, dan tanpa mengeksekusi bytecode Java.
- **Firebase AI Logic (Gemini)**: Analisis mod streaming, perbaikan JSON/manifest, dan penulisan skrip lintas edisi (`gemini-4-hydrogen` + failover `gemini-3.5-flash-lite`) tanpa API key hardcoded.
- **AI Texture Converter**: Validasi PNG, cek transparansi alpha, cek ukuran power-of-two atlas, dan resize pixel-art tajam (16–512 px).
- **Mod Editor & Download Center**: Edit file JSON/manifest/script langsung dengan validasi sintaks live, tombol AI Fix, ekspor `.mcpack` / `.mcaddon` / `.zip` / project archive, dan handoff `IMPORT TO MINECRAFT` via `FileProvider`.

## Repository GitHub

Nama repository yang disarankan:
```text
minecraft-mod-converter-ultimate
```

## Build APK Otomatis (GitHub Actions)

Workflow sudah disediakan di `.github/workflows/build-apk.yml`.

1. Sinkronkan/ekspor seluruh project ini ke repository GitHub Anda (`minecraft-mod-converter-ultimate`).
2. Buka tab **Actions** → pilih **Build Android APK**.
3. Workflow berjalan otomatis setiap `push` / `pull_request` ke `main`/`master`, atau bisa dijalankan manual melalui tombol **Run workflow**.
4. Setelah workflow berstatus **Success**, unduh file APK asli dari bagian **Artifacts**:
   - `minecraft-mod-converter-ultimate-debug-apk` (`app-debug.apk` siap instal di HP Android).

### Secret Opsional di GitHub

- `DEBUG_KEYSTORE_BASE64`: Jika ingin APK debug memakai SHA-1 yang sama dengan debug keystore Firebase Anda.
- `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`: Jika ingin menjalankan **Release APK** melalui opsi `build_release` saat manual trigger.

## Catatan Penting

- Project ini **sudah berupa aplikasi Android native** (bukan web app), sehingga tidak memerlukan Capacitor.
- Jangan men-commit `debug.keystore`, `.env`, atau file keystore release ke repository publik.
- Pastikan `app/google-services.json` ikut berada di repo privat (atau disediakan lewat Secret) agar Firebase AI Logic tetap aktif pada APK hasil build.
