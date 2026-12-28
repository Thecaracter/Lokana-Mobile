# Lokana Mobile v0.3.4 — update & optimasi (APK uji)

Belum diklaim fixed sebelum tes HP. Installer sistem tetap meminta konfirmasi, tidak diam-diam.

**Penting, sekali ini saja:** versi lama (v0.3.3 ke bawah) ditandatangani kunci debug yang berganti tiap build CI, jadi Android menolak memasang v0.3.4 menimpa versi lama. Uninstall Lokana lama dulu, lalu pasang v0.3.4 — login layanan perlu masuk lagi sekali. Mulai v0.3.4 kunci tanda tangan stabil (disimpan sebagai secret CI), jadi update berikutnya menimpa langsung tanpa uninstall dan data/login tetap.

### Update lebih aman
- Batal unduh sekarang benar-benar berhenti (sebelumnya bisa berubah jadi pesan "Unduhan hilang").
- Ketuk "Update sekarang" dua kali tidak lagi mengunduh dua kali.
- Cek update tidak lagi menimpa unduhan yang berjalan / file yang siap dipasang.
- Gagal jaringan saat cek otomatis tidak lagi menunda cek berikutnya 6 jam.
- Verifikasi lebih ketat: digest SHA-256 yang rusak/salah algoritma ditolak, sertifikat penanda tangan harus sama persis (SHA-256), dan file diverifikasi ulang tepat sebelum installer dibuka.
- Cleanup: file APK sementara yang gagal dihapus dicoba lagi pada start berikutnya, termasuk file lama yang namanya tidak terparse. Maksimum tetap satu file update di folder privat.

### Lebih ringan
- Panel Muse dibuat saat pertama dibuka saja (sebelumnya WebView muse.ai dibuat dan dimuat tiap aplikasi dibuka). Sesudah pernah dibuka, panel tetap dipertahankan: tutup-buka tidak reload, login/chat tetap.
- Perubahan pengaturan kecil tidak lagi memicu decode ulang semua data, injeksi ulang adblock, dan cek ulang layanan Telegram.
- Polling unduhan update 1 detik (sebelumnya 0,5 detik); poller Telegram berhenti mengulang cepat saat terkunci/error (backoff sampai 60 detik).
- Dependensi yang tidak dipakai dihapus, resource dibatasi id/en, file lisensi library tidak ikut APK.

### Diperbarui
- Kotlin 2.5.0, AGP 8.8.2, Gradle 8.14.3, Compose BOM 2025.05.01, AndroidX kohort compileSdk 35. Target SDK tetap 35. Kunci tanda tangan dibuat stabil mulai versi ini (sebelumnya berganti tiap build CI — itu sebabnya update menimpa versi lama tidak pernah bisa).
- Sesi login tidak ikut cloud backup (`allowBackup=false`); WebView tidak bisa membuka file lokal.

### Tes HP
1. Sekali ini: uninstall Lokana lama, pasang v0.3.4, login layanan lagi. (Update otomatis dari v0.3.3 akan menolak file ini karena sertifikat berbeda — itu pengaman yang benar, bukan error baru.)
2. Ulangi alur batal: batal unduh (harus kembali tenang, bukan pesan gagal), dan batal di installer (kembali ke aplikasi, file update terhapus).
3. Panel Muse: buka pertama kali (muncul "Membuka Muse…"), login, tutup, buka lagi — harus langsung tampil tanpa reload/login ulang.
4. Pindah layanan bolak-balik, bottom bar tidak tertutup tombol navigasi sistem, keyboard tidak menutupi kolom ketik.
