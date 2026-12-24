# SEBLAK — Kasir Pro

Aplikasi kasir Android offline dengan tema merah.

## Fitur versi awal
- Dashboard ringkasan penjualan
- Kasir dengan keranjang, level pedas 0–5, pembayaran tunai dan kembalian
- Tambah/hapus menu dan harga
- Pencatatan stok porsi sederhana
- Riwayat dan laporan total transaksi
- Data disimpan lokal di perangkat (SharedPreferences)

## Build APK
1. Buka repository GitHub dan unggah seluruh isi folder proyek ini.
2. Pastikan file workflow ada di `.github/workflows/build.yml`.
3. Jalankan tab **Actions** → **Build Kasir Seblak Pro APK** → **Run workflow**.
4. Setelah selesai, unduh artifact `Kasir-Seblak-Pro-debug`.

Bisa juga build lokal dengan Android Studio (JDK 17, Android SDK 35).

## Catatan
Ini versi awal. Stok masih berupa hitungan porsi sederhana, laporan belum dipisah berdasarkan tanggal, dan belum ada printer Bluetooth. Uji aplikasi sebelum dipakai untuk transaksi sungguhan.
