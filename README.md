# Status Saver v2 — Termux + GitHub Actions

Versi 2 menghapus tombol dan proses pembersihan cache. Pada peluncuran pertama, aplikasi otomatis membuka pemilih folder Android. Pilih folder `.Statuses` WhatsApp satu kali dan izinkan akses. Android menyimpan izin tersebut sehingga aplikasi dapat menyambung kembali pada peluncuran berikutnya.

**Catatan Android:** aplikasi tidak dapat mengambil izin folder `.Statuses` secara diam-diam. Pengguna harus menyetujui akses melalui pemilih folder sistem. Untuk WhatsApp biasa, lokasi umumnya `Android/media/com.whatsapp/WhatsApp/Media/.Statuses`. Setelah status baru dilihat di WhatsApp, tekan Muat Ulang Status.

Hasil unduhan tersimpan di `Pictures/StatusSaver` atau `Movies/StatusSaver`. File sumber WhatsApp dan hasil unduhan tidak dihapus.

Build:
```sh
pkg update && pkg install git unzip curl openjdk-17 -y
git init
git add -A
git commit -m "Status Saver v2"
git remote add origin https://github.com/USERNAME/StatusSaver.git
git push -u origin main
```
