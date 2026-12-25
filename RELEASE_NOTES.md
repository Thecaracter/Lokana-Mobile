# Lokana Mobile v0.3.2 — auto-update APK uji

Bisa otomatis cek dan unduh update di Android, tapi install tidak bisa diam-diam untuk APK sideload: Android selalu meminta izin "Instal aplikasi tak dikenal" dan konfirmasi installer. Belum diklaim fixed sebelum tes HP.

### Auto-update
- Cek otomatis saat aplikasi dibuka dan tiap 6 jam selama aplikasi aktif, ke GitHub Releases Lokana-Mobile.
- Ada versi baru: titik merah di tombol Cek update dan dialog "Update sekarang / Nanti" dengan catatan rilis ringkas. "Nanti" menunda dialog 24 jam untuk versi itu, titik merah tetap ada.
- Update sekarang mengunduh APK dengan progress, verifikasi ukuran, SHA-256 dari GitHub, nama paket, versionCode lebih baru, dan sertifikat tanda tangan sama dengan aplikasi terpasang.
- Belum ada izin install: diarahkan ke pengaturan Android, kembali ke aplikasi unduhan lanjut otomatis.
- Offline atau gagal cek tidak mengganggu dan tidak spam dialog.
- APK tetap debug-signed dengan kunci yang sama supaya update menimpa versi lama tanpa uninstall dan data/login tetap aman. Kalau kunci tanda tangan berubah, Android akan menolak update.

### Tes update
Pasang v0.3.1 dulu, buka aplikasi, tunggu dialog update v0.3.2, ketuk Update sekarang, izinkan install bila diminta, konfirmasi installer. Data layanan dan login harus tetap ada sesudah update.
