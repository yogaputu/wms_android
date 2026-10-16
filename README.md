# Budimas WMS Android

Aplikasi WMS Android native untuk alur receiving barang, pembuatan pallet, cetak/bagikan QR pallet, putaway dengan scan QR, dan daftar pallet gudang.

## Teknologi

- Android native Java + XML/resource standar
- Minimum Android 5.0 / API 21
- QR scan: Google Code Scanner dengan cadangan ZXing Android Embedded yang dibundel dalam APK
- QR generate: ZXing Core
- Cetak QR: Android Print Framework
- Penyimpanan lokal: SharedPreferences JSON

## Alur Utama

0. Login API
   Aplikasi wajib login ke `https://erp.budimas.swakarya.my.id:9092/api/auth/login`. Token disimpan lokal dan dipakai sebagai `Authorization: Bearer <token>` untuk request API berikutnya.

1. Barang Datang
   Barang datang sudah membawa QR yang dicetak oleh admin.

2. Rak Titipan
   Semua barang datang langsung masuk ke Rak Titipan.

3. Transfer Rak
   Operator scan Rak Tetap tujuan terlebih dahulu, pindahkan barang secara fisik, lalu scan QR barang untuk update lokasi rak. Jika Rak Tetap penuh, sistem memakai Rak Lorong dengan kolom yang sama.

4. Inventory Scan
   Operator bisa scan barang untuk melihat barang berada di rak mana saja, atau scan rak untuk melihat isi rak tersebut.

5. Picking
   Draft picking dimuat dari server, lalu operator scan QR barang/rak tetap.

6. Loading / Shipping
   Barang yang sudah ready-to-load dikonfirmasi ke manifest.

7. Monitoring
   Inventory, master rak, transaksi, dropping/karantina, dan alert low stock mengikuti modul WMS di `new_budimas`.

## Alur API WMS

- Lokasi Rak
  Muat master rak dari `GET /api/wms/racks?active=true`. Data ini dipakai untuk daftar lokasi rak dan validasi scan/input putaway.

- Incoming API
  Muat nota dari `GET /api/incoming/incoming/note-details/{nota}`, lalu proses QR pallet lewat `POST /api/incoming/incoming/process-single-pallet`.

- Picking API
  Muat draft dari `GET /api/picking/picking/draft-detail/{nota}`, scan QR rak, lalu submit ke `POST /api/picking/picking/scan-rak`.

- Inventory
  Muat stok dari `GET /api/inventory/inventory/inventory`, cari berdasarkan kode/nama/rak, filter tipe rak, dan scan barcode produk lewat `GET /api/inventory/inventory/barcode/{kode}`.

- History Transaksi
  Muat riwayat dari `GET /api/transactions/transactions` dengan filter Incoming, Picking, Transfer, dan Adjustment.

- Loading
  Muat daftar barang siap dimuat dari `GET /api/loading/loading/ready-to-load`.

- Transfer Stock
  Muat stok titipan dari `GET /api/transfer/transfer/temporary-stocks`, pilih rak tujuan tipe Tetap, lalu konfirmasi transfer lewat `POST /api/transfer/transfer/confirm`. Jika rak tetap penuh, API WMS mengarahkan ke rak Lorong pada kolom yang sama.

Data test API real yang sudah dicek tersedia di `docs/api-test-data.md` dan juga muncul sebagai tombol cepat di menu Data Test, Incoming API, dan Picking API.

## Scanner kamera (1.0.16)

- Google Scanner tetap dicoba pertama kali. Jika gagal, kamera WMS langsung dibuka dan pilihan ini diingat pada perangkat.
- Settings → Scanner Kamera → **Gunakan kamera WMS langsung** dapat dipilih tanpa menunggu Google gagal, atau dimatikan untuk mencoba Google kembali.
- Saat pertama membuka kamera WMS, izinkan akses kamera. Jika ditolak, gunakan **Buka Pengaturan Izin**, lalu kembali ke scanner. Tidak perlu menghapus data/login aplikasi.
- Decoder QR, EAN, UPC, dan Code 39/93/128 tersedia di APK tanpa unduhan modul Google. Proses transaksi setelah scan tetap memerlukan API.
- Kamera dilepas saat aplikasi berada di belakang layar. Hasil dari form yang sudah berubah/restart ditolak agar tidak masuk ke transaksi yang salah.
- Tidak menyimpan atau mengunggah foto kamera. Tidak ada perubahan API/database untuk perbaikan scanner ini.

## Tampilan WMS (1.0.17)

- Beranda memakai kartu dua kolom dengan kategori operasional, ikon, dan profil ringkas. Ukuran huruf besar memakai satu kolom supaya judul menu tetap terbaca.
- Judul halaman tetap terlihat saat menggulir; navigasi bawah lebih ringkas, dengan indikator menu aktif dan respons saat disentuh.
- Form, tombol, kartu informasi, label status, serta halaman login menggunakan warna dan jarak yang konsisten untuk tema Terang/Gelap.
- Form memiliki indikator fokus; tombol utama menggunakan teks putih pada biru yang tetap terbaca di kedua tema.
- Tampilan menyesuaikan area status bar, navigasi sistem, dan keyboard pada Android 15 ke atas.
- Alur transaksi, request API, pemilihan data, perhitungan jumlah, validasi, serta scanner tetap menggunakan proses versi sebelumnya. Tidak memerlukan migrasi atau deploy API.
- Pemeriksaan visual dapat dijalankan di emulator melalui `AppearanceInstrumentation` dengan data lokal; pemeriksaan form loading memakai `LoadingUiInstrumentation` dengan API mock.

## Revisi 14 Oktober 2026 (1.0.18)

- Kartu Beranda tidak lagi terpotong oleh baris dua kolom. Dialog pallet/rak dan pemilih master mengikuti tema Terang/Gelap.
- Faktor CT mengikuti UOM bernama Carton/Karton, bukan otomatis UOM pada level tertinggi. Contoh 1 Carton = 12 PCS dan 1 Box = 120 PCS tetap memakai faktor CT 12.
- Karton utuh lolos checker otomatis; hanya PCS lepas dihitung operator. Untuk 91 PCS, checker mengisi 7 PCS dan loading mengisi 7 CT + 7 PCS.
- Konfirmasi checker mengirim `quantity_mode: "LOOSE_PCS"`. API tetap menerima mode lama `TOTAL` untuk kompatibilitas; jumlah yang tersimpan tetap total PCS.
- Membutuhkan API revisi yang mengembalikan `packing_factor`, `checker_required_quantity`, dan `auto_checked_quantity`. Migrasi `20261014_checker_carton_units.sql` hanya memperbaiki antrean checker yang belum diperiksa, bukan transaksi yang sudah dimuat atau ditahan karena NG.
- API ERP menambahkan pagination `offset` pada pilihan produk dan filter `availability=Terisi/Kosong` pada pallet, terpisah dari `status=Aktif/Nonaktif`.
- APK pengujian bertanda tangan debug tetap diarahkan ke API server. Signing produksi belum dikonfigurasi pada workspace ini.

## Referensi Checking & Pre-Loading (1.0.19)

- Tampilan loading mengikuti referensi: header biru, jadwal manifest, progres gabungan, serta kartu progres dan QR per draf.
- Ringkasan muatan menampilkan SKU, toko, CT/PC dan total PCS dari data API yang sudah ada. Nama picker/alamat tidak diisi dengan data contoh bila API tidak menyediakannya.
- Tab By Nota/By Varian dan rincian buka-tutup mempertahankan jumlah aktual, checklist, dan pencarian. Kartu menampilkan Picked/Loading/Packing/Toko; rincian menampilkan Draf/Picked/Isi/Sisa dan input per nota.
- Tombol Isi Full tetap menggunakan faktor kemasan versi 1.0.18. Checklist grup hanya mencentang alokasi yang seluruh jumlahnya sudah sesuai; penyelesaian tetap memeriksa semua nota, termasuk yang disembunyikan pencarian.
- Scan pada kolom pencarian hanya mengisi filter lokal. Request dan payload proses loading/checker, validasi, faktor UOM, jadwal, serta saldo stok tidak berubah. Tidak memerlukan migrasi atau deploy API.
- `LoadingReferenceInstrumentation` memeriksa tampilan dengan fixture lokal dalam Terang/Gelap; fixture tidak ikut masuk APK aplikasi.

## Printer Bluetooth

Menu Settings menyimpan konfigurasi printer untuk pengembangan cetak Bluetooth berikutnya:

- Mode cetak: Android Print atau Bluetooth ESC/POS
- Nama dan MAC address printer
- Lebar kertas 58 mm atau 80 mm
- Opsi auto print setelah QR dibuat
- Cek perangkat Bluetooth yang sudah paired di Android
- Minta aktifkan Bluetooth dari aplikasi
- Cari perangkat Bluetooth baru dan tautkan/pair printer dari hasil scan

## Build APK Development

Pastikan Android SDK tersedia, lalu jalankan:

```powershell
.\gradlew.bat :app:assembleDebug
```

APK debug akan dibuat di:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Build APK Production

Endpoint production dikonfigurasi di `app/build.gradle`:

```text
https://erp.budimas.swakarya.my.id:9092/api/
```

Untuk APK release yang siap install, siapkan file lokal `keystore.properties` di root project:

```properties
storeFile=/absolute/path/budimas-wms.jks
storePassword=isi_password_keystore
keyAlias=budimas-wms
keyPassword=isi_password_key
```

Lalu build:

```powershell
.\gradlew.bat :app:assembleRelease
```

Jika `keystore.properties` tersedia, APK release siap install akan dibuat di:

```text
app/build/outputs/apk/release/app-release.apk
```

Jika file signing belum tersedia, Gradle tetap bisa membuat APK unsigned untuk verifikasi build:

```text
app/build/outputs/apk/release/app-release-unsigned.apk
```

Project ini juga bisa langsung dibuka lewat Android Studio dari folder ini.

## Auto Reload Saat Development

Native Android Java tidak punya hot reload penuh seperti Flutter/React Native. Untuk menghindari install manual dari Android Studio, gunakan script watcher:

```powershell
.\dev-live-reload.ps1
```

Script akan:

- Mendeteksi perubahan `.java`, `.xml`, dan file Gradle penting
- Menjalankan `:app:installDebug`
- Membuka ulang aplikasi di device/emulator via ADB

Pastikan HP/emulator sudah terdeteksi:

```powershell
C:\Users\user\AppData\Local\Android\Sdk\platform-tools\adb.exe devices
```
