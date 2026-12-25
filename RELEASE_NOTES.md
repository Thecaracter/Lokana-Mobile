# Lokana Mobile v0.3.0 — APK uji pertama (debug)

Sodium-Android diganti nama jadi **Lokana Mobile**: sama seperti Lokana desktop, kurangnya cuma Excel (tidak ada menu Excel di mobile).

### Baru di build uji ini
- Rebrand penuh: nama Lokana Mobile, logo #8 Lokana, glass oranye tenang (#C46A35 di cream), ikon Google Material, tanpa neon/biru nabrak.
- Burger daftar layanan berkelompok (Chat/Kerja/Sosial/AI/Media/Belanja, bisa dilipat), grup bisa diisi saat tambah/edit layanan.
- Panel Muse AI (tombol bintang): muse.ai resmi, login persisten, tutup panel tidak mereset chat. Agent API tetap ada.
- Slider ukuran ikon 32–56px di Pengaturan.
- Cek update tetap terlihat, titik merah bila update ada.
- Fresh install mulai kosong (tidak ada layanan terisi), bottom bar di atas navigasi sistem (insets).
- WebView lazy + ditahan seperlunya (RAM hemat, login/no-reload terjaga), adblock hanya YouTube.

### Install
Download `app-debug.apk`, izinkan instal aplikasi tak dikenal, buka, tambah layanan lewat +, login sekali per layanan dan di panel Muse.

### Catatan
- Debug-signed prerelease untuk tes HP, bukan Play Store. Belum diklaim fixed sebelum tes HP.
- applicationId baru `id.lokana.mobile` — terinstal sebagai aplikasi baru di samping Sodium lama, data lama tidak terbawa.
