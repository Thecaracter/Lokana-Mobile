# Lokana Mobile v0.3.1 — APK uji teroptimasi

Optimasi dan perbagus dari v0.3.0, menerapkan veto Ima/Jessica. Belum diklaim fixed sebelum tes HP.

### Optimasi
- APK build release R8 + shrink resources (sebelumnya debug tanpa minify 18.756.590 byte), tetap debug-signed supaya bisa diinstal langsung untuk tes.
- Panel Muse tidak lagi diparkir 1dp: sheet tutup total, WebView dilepas dari tampilan dan di-pause, cookie di-flush, login/chat tetap dipertahankan saat dibuka lagi.
- WebView layanan tetap lazy, hanya yang aktif berjalan.

### Perbagus
- Kontras oranye diperbaiki: aksen gelap #A85527 (4,99:1 dengan teks cream), tile aktif oranye pucat teks cokelat gelap.
- Area sentuh tile layanan, tombol tambah, dan pengaturan minimal 48dp walau ikon diperkecil slider.
- Panel Muse berlabel jelas, sheet hampir penuh, tombol Back dan ketuk luar menutup, keyboard tidak menimpa.
- Fresh install kosong ada penjelasan dan tombol "Tambah layanan pertama".
- Sisa nama Sodium di tampilan/notifikasi/agent dibersihkan jadi Lokana; tidak ada menu Excel.

### Install
Download `app-release.apk`, izinkan instal aplikasi tak dikenal, buka, tambah layanan lewat +, login sekali per layanan dan di panel Muse.
