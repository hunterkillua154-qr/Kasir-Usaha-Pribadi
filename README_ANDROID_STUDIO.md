# Kasir Usaha Pribadi — Panduan Android Studio & Pembuatan APK

Aplikasi kasir (Point of Sale) **100% OFFLINE** untuk usaha pribadi tunggal menggunakan Kotlin, Jetpack Compose + Material 3, Room SQLite, MVVM + StateFlow, Navigation Compose, ML Kit Bundled Barcode Scanner, dan dukungan printer Bluetooth thermal 58mm.

---

## 1. Struktur Folder Proyek Lengkap

```text
KasirZamrudOffline/
├── settings.gradle.kts
├── gradle.properties
├── build.gradle.kts
├── gradle/
│   └── libs.versions.toml
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml                  # Tanpa izin INTERNET
        ├── res/
        │   ├── font/                            # Bundel font lokal (.ttf)
        │   │   ├── playfair_display_semibold.ttf
        │   │   ├── playfair_display_bold.ttf
        │   │   ├── poppins_regular.ttf
        │   │   ├── poppins_semibold.ttf
        │   │   ├── cormorant_garamond_semibold.ttf
        │   │   └── fraunces_warm_semibold.ttf
        │   ├── values/
        │   │   ├── strings.xml
        │   │   └── themes.xml
        │   └── xml/
        │       └── file_paths.xml               # Untuk berbagi gambar/PDF/CSV offline
        └── java/id/kasirzamrud/offline/
            ├── MainActivity.kt                  # KasirZamrudApp + Navigasi Utama
            ├── data/
            │   ├── local/
            │   │   ├── PosDatabase.kt           # SQLite Room Database + WAL Checkpoint
            │   │   ├── dao/PosDaos.kt           # DAO & @Transaction atomik penjualan/stok
            │   │   └── entity/PosEntities.kt    # Semua entitas tabel lokal
            │   └── repository/
            │       └── PosRepository.kt         # Validasi & aturan bisnis offline
            ├── ui/
            │   ├── components/
            │   │   └── BentoComponents.kt       # BentoCard 26dp, CountUp, Floating Nav
            │   ├── screens/
            │   │   ├── DashboardScreen.kt       # Beranda Bento Grid + Grafik 7 Hari
            │   │   ├── KasirScreen.kt           # Kasir + Scan Barcode + Struk Teks/PNG/PDF + 58mm
            │   │   ├── ProdukStokScreen.kt      # CRUD Produk, Kategori, Riwayat Stok
            │   │   ├── LaporanPengeluaranScreen.kt # Laporan Harian/Mingguan/Bulanan/Kustom
            │   │   └── PengaturanAndPinScreens.kt  # Profil, Logo, PIN, Tema Gelap, Backup DB
            │   ├── theme/
            │   │   ├── Color.kt                 # Hijau Zamrud, Sage, Krem, Emas Champagne
            │   │   ├── Type.kt                  # Playfair Display + Poppins lokal
            │   │   └── Theme.kt                 # Material 3 Light/Dark Theme
            │   └── viewmodel/
            │       └── PosViewModel.kt          # StateFlow & aksi seluruh aplikasi
            └── util/
                ├── Formatters.kt                # Format Rupiah & generator INV-YYYYMMDD-001
                └── ExportAndPrinterHelper.kt    # Teks, Gambar PNG, PDF, CSV, Thermal 58mm, Backup .db
```

---

## 2. Langkah Menyiapkan Font Lokal (Wajib Sebelum Build)

Karena aplikasi berjalan **tanpa internet**, font dibundel langsung di folder `app/src/main/res/font/`:
1. Unduh font **Playfair Display** (`PlayfairDisplay-SemiBold.ttf`, `PlayfairDisplay-Bold.ttf`) dan **Poppins** (`Poppins-Regular.ttf`, `Poppins-SemiBold.ttf`).
2. Buat folder `app/src/main/res/font/` di Android Studio.
3. Salin ke-4 file `.ttf` tersebut lalu ubah namanya menjadi huruf kecil dengan garis bawah:
   - `playfair_display_semibold.ttf`
   - `playfair_display_bold.ttf`
   - `poppins_regular.ttf`
   - `poppins_semibold.ttf`

---

## 3. Cara Menjalankan di Android Studio

1. Ekstrak file ZIP proyek (`KasirZamrud-AndroidKotlin.zip`) ke folder kerja Anda.
2. Buka **Android Studio** (disarankan versi Ladybug / Meerkat atau lebih baru dengan JDK 17).
3. Pilih **File → Open**, lalu arahkan ke folder `KasirZamrudOffline`.
4. Tunggu proses **Gradle Sync** selesai.
5. Sambungkan HP Android (aktifkan *USB Debugging*) atau jalankan Emulator Android (API 26+).
6. Tekan tombol **Run ▶** (Shift + F10).

---

## 4. Cara Membuat File APK (Siap Dipasang di HP)

### A. APK Debug (Untuk Pemakaian Pribadi Langsung)
1. Di menu atas Android Studio, klik **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
2. Setelah selesai, klik tautan **locate** pada notifikasi kanan bawah, atau buka folder:
   `app/build/outputs/apk/debug/app-debug.apk`
3. Salin file `app-debug.apk` ke HP Anda lalu pasang (*Install*).

### B. APK Release (Ukuran Lebih Kecil & Teroptimasi)
1. Klik **Build → Generate Signed Bundle / APK...** → pilih **APK** → klik **Next**.
2. Pilih **Create new...** untuk membuat *keystore* pribadi (simpan password keystore dengan aman agar nanti bisa update versi aplikasi).
3. Pilih build variant **release**, centang **V2 (Full APK Signature)**, lalu klik **Finish**.
4. File APK siap pakai berada di `app/release/app-release.apk`.
