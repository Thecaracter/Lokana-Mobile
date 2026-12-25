# Lokana Mobile v0.3.3 — file update tidak menumpuk (APK uji)

APK update hanya file sementara di folder privat aplikasi, bukan folder Download umum, dan sekarang terhapus otomatis. Belum diklaim fixed sebelum tes HP.

### Cleanup file update
- Saat aplikasi dibuka, file APK update versi terpasang atau lebih lama dihapus otomatis (sesudah update selesai dan aplikasi dibuka lagi, file-nya hilang).
- Batal unduh, unduhan gagal, atau verifikasi gagal: file update dihapus.
- Batal di installer sistem: kembali ke aplikasi, file update dihapus.
- Sebelum unduh update baru, file update lama dibersihkan; maksimum hanya satu file update.
- File yang sedang diunduh atau installer sedang berjalan tidak dihapus di tengah jalan; ditandai pending cleanup dan dihapus pada start berikutnya.

### Tes
Update dari v0.3.2 ke v0.3.3 lewat auto-update, buka aplikasi sesudahnya, pastikan tidak ada file APK update tersisa dan storage tidak menumpuk. Data layanan dan login harus tetap ada.
