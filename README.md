# Status Saver — Termux + GitHub Actions

Panduan ini mengikuti alur pada PDF referensi *Peta Pikiran: Membangun Aplikasi Android dari Nol* (halaman 1): siapkan ZIP, ekstrak di Termux, unggah ke GitHub, tunggu Actions, lalu unduh APK dari Artifacts.

## 1. Siapkan Termux

```sh
pkg update && pkg upgrade -y
pkg install git unzip curl openjdk-17 -y
termux-setup-storage
git config --global user.name "Nama Anda"
git config --global user.email "email@anda.com"
```

## 2. Ekstrak ZIP

```sh
mkdir -p ~/proyek-apk
cd ~/proyek-apk
cp ~/storage/downloads/StatusSaverAndroid-Termux.zip .
unzip StatusSaverAndroid-Termux.zip
cd StatusSaverTermuxBuild
ls -la
```

Pastikan ada `gradlew`, `gradle/wrapper/gradle-wrapper.properties`, `app/`, dan `.github/workflows/android.yml`. Script `gradlew` mengunduh Gradle 8.9 saat pertama dijalankan. Build Android penuh dilakukan di GitHub Actions agar lebih ringan untuk HP.

## 3. Buat repositori GitHub

Buat repositori kosong di https://github.com/new. Jangan tambahkan README atau .gitignore dari GitHub.

## 4. Push dari Termux

Ganti URL dengan URL repositori Anda:

```sh
git init
git branch -M main
git add -A
git status
git commit -m "Initial commit"
git remote add origin https://github.com/USERNAME/NAMA-REPO.git
git push -u origin main
```

Jika diminta password HTTPS, gunakan GitHub Personal Access Token (PAT), bukan password akun. Jaga token tetap rahasia.

## 5. Build otomatis

Buka repositori GitHub → Actions → Build Status Saver APK. Workflow berjalan otomatis saat push ke `main`; tunggu sampai centang hijau.

## 6. Unduh APK

Pada halaman run Actions yang berhasil, buka Artifacts → unduh `status-saver-apk` → ekstrak ZIP → instal `app-debug.apk`. Android mungkin meminta izin Install unknown apps.

## 7. Gunakan aplikasi

Pilih folder `.Statuses` melalui pemilih folder Android, muat ulang daftar, lalu tekan Simpan. Lokasi umum WhatsApp: `Android/media/com.whatsapp/WhatsApp/Media/.Statuses`; lokasi dapat berbeda untuk WhatsApp Business/perangkat tertentu.

Setelah download berhasil, aplikasi hanya membersihkan cache privatnya. File sumber dan hasil download tidak dihapus. Aplikasi tidak melewati privasi atau pembatasan akses WhatsApp/Android.

Catatan: ZIP ini berisi source code, bukan APK siap instal. Akses `.Statuses` bergantung pada versi Android dan izin sistem.
