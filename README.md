<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/logo/logo-primary-dark.png">
  <img src="docs/logo/logo-primary.png" alt="Logo GigsHub" width="360">
</picture>

# GigsHub – Weekly Project

**GigsHub** adalah aplikasi Android untuk mencari konser, memesan tiket, dan menyimpan E-Ticket, dengan dua peran: User (penonton) dan Organizer (penyelenggara). Backend REST API tersedia di repository [0254_API_GigsHub](https://github.com/Mayzihardiputra/0254_API_GigsHub).

## Cara Menjalankan Aplikasi

**Kebutuhan:**

- Android Studio versi terbaru (project ini dibuat dengan versi 2026.1)
- Emulator atau HP dengan Android 8.0 (API 26) ke atas
- Backend GigsHub yang sudah terpasang sesuai [panduan pada README backend](https://github.com/Mayzihardiputra/0254_API_GigsHub#cara-menjalankan)

**Langkah:**

1. Nyalakan Laragon, lalu jalankan server dari folder backend:

   ```bash
   php artisan serve --host=0.0.0.0 --port=8000
   ```

2. Clone repository ini, lalu buka foldernya di Android Studio dan tunggu Gradle Sync selesai:

   ```bash
   git clone https://github.com/Mayzihardiputra/0254_GigsHub.git
   ```

3. Pilih emulator, lalu tekan **Run**. Pada Android 17 ke atas, izinkan akses jaringan lokal saat diminta.
4. Masuk dengan akun demo, atau daftar akun baru:

   | Peran     | Email                    | Kata sandi    |
   |-----------|--------------------------|---------------|
   | Organizer | `organizer@gigshub.test` | `password123` |
   | User      | `budi@gmail.com`         | `password123` |

**Menggunakan HP:** hubungkan HP dan laptop ke Wi-Fi yang sama, lalu ganti `10.0.2.2` dengan alamat IP laptop pada dua berkas berikut sebelum menekan **Run**:

- [`ApiConfig.kt`](app/src/main/java/com/example/gigshub/core/network/ApiConfig.kt)
- [`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml)

**Jika muncul pesan "Tidak dapat terhubung ke server":** pastikan Laragon dan server pada langkah 1 masih menyala.

**Menjalankan unit test:**

```bash
./gradlew testDebugUnitTest
```

---

## Week 1 (9 – 15 November 2026)
## Software Requirement Specification (SRS)

Pada minggu pertama, dilakukan penyusunan dokumen Software Requirement Specification (SRS) untuk aplikasi GigsHub. Dokumen ini berisi identifikasi kebutuhan sistem, tujuan pengembangan aplikasi, fitur-fitur utama, serta gambaran fungsionalitas aplikasi yang akan dikembangkan. SRS digunakan sebagai pedoman dan acuan dalam proses pengembangan aplikasi pada minggu-minggu berikutnya.
Merancang awalan untuk srs
<img width="1917" height="1078" alt="image" src="https://github.com/user-attachments/assets/738d1424-9f85-4345-ae89-cea9c34034aa" />

## Week 2 (16 – 22 November 2026)
## GitHub Repository Setup

Pada minggu kedua, dilakukan pembuatan repository GitHub sebagai tempat penyimpanan dan pengelolaan source code project GigsHub. Selain itu, dilakukan initial commit sebagai langkah awal untuk memulai dokumentasi dan version control project. Tahap ini bertujuan agar setiap perkembangan dan perubahan kode selama proses pengembangan dapat tersimpan serta terorganisir dengan baik.
<img width="1917" height="1017" alt="image" src="https://github.com/user-attachments/assets/c465d610-8c80-4828-881a-b99f00e237d1" />

## WEEK 3 (23 – 29 November 2026)
### Inisialisasi Proyek dan Pengembangan Tampilan Awal

Pada minggu ketiga, pengembangan awal aplikasi **GigsHub – Event, Concert, & E-Ticket Companion App** mulai dilakukan menggunakan Android Studio.

**Pekerjaan yang Telah Diselesaikan:**

- Menggunakan Kotlin sebagai bahasa pemrograman dan Jetpack Compose untuk membangun antarmuka aplikasi.
- Menyusun struktur package proyek berdasarkan arsitektur MVVM.
- Membuat struktur package untuk Core, Data, Domain, Feature, dan Dependency Injection.
- Menentukan konsep desain antarmuka dengan tema Coffee Aesthetic.
- Membuat palet warna utama aplikasi, yaitu Espresso, Coffee Brown, Warm Mocha, Latte, Cream Beige, dan Ivory.
- Mengimplementasikan tema aplikasi menggunakan Jetpack Compose Material 3.
- Membuat tampilan awal aplikasi dengan teks sambutan "Welcome to GigsHub!".
- Berhasil menjalankan aplikasi pada Android Emulator.

**Teknologi yang Digunakan:**
- Kotlin
- Jetpack Compose
- Material 3
- MVVM Architecture
- Android Studio

**Pekerjaan yang Sedang Dipersiapkan:**
- Konfigurasi dependency Gradle.
- Persiapan Navigation Compose.
- Persiapan Retrofit dan OkHttp untuk integrasi REST API.
- Persiapan Coroutines, Kotlin Serialization, Coil, dan ViewModel.

## WEEK 4 (30 November – 6 Desember 2026)
### Revisi SRS dan Pengembangan Backend REST API

Pada minggu keempat, dilakukan revisi dokumen SRS berdasarkan masukan asisten dosen, kemudian dilanjutkan dengan pembangunan backend REST API untuk aplikasi **GigsHub** menggunakan Laravel. Source code backend tersedia di repository terpisah: [0254_API_GigsHub](https://github.com/Mayzihardiputra/0254_API_GigsHub).

**Revisi SRS:**

- Memperbaiki Use Case Diagram dengan memisahkan diagram per aktor (User dan Organizer) serta melengkapi relasi include dan extend.
- Memperbaiki seluruh Activity Diagram agar hanya memiliki satu titik awal dan satu titik akhir.
- Mengganti ERD menggunakan notasi Chen.
- Menambahkan Relational Analysis Table (RAT).
- Melengkapi Kamus Data per tabel dengan kolom contoh data.

**Pengembangan Backend:**

- Membuat project backend Laravel dan menghubungkannya dengan database MySQL melalui Laragon.
- Membuat struktur database untuk 6 tabel utama sesuai ERD pada SRS (users, events, lineups, ticket_categories, orders, reviews).
- Membuat model beserta relasi antar tabel dan data contoh (seeder) untuk pengujian.
- Mengimplementasikan autentikasi JWT (register, login, refresh token, dan logout).
- Membatasi akses fitur berdasarkan peran User dan Organizer.
- Menguji endpoint API dan memastikan seluruh test berhasil.

**Teknologi yang Digunakan:**
- Laravel
- MySQL
- Laragon
- JWT Authentication

**Pekerjaan yang Sedang Dipersiapkan:**
- Pembuatan fitur CRUDS untuk Event, Lineup, Kategori Tiket, Pemesanan Tiket, dan Ulasan.
- Integrasi aplikasi Android dengan backend.

## WEEK 5 (7 – 13 Desember 2026)
### Integrasi Autentikasi Android dengan Backend

Pada minggu kelima, aplikasi Android **GigsHub** mulai dihubungkan dengan backend REST API yang telah dibuat pada minggu sebelumnya. Fokus minggu ini adalah fitur autentikasi lengkap, mulai dari registrasi, login, penyimpanan sesi, hingga logout, serta tampilan halaman utama yang berbeda sesuai peran pengguna.

**Pekerjaan yang Telah Diselesaikan:**

- Merapikan struktur package proyek agar sesuai dengan modul fitur pada SRS.
- Menyimpan sesi login (Access Token, Refresh Token, dan data pengguna) secara lokal menggunakan DataStore.
- Menghubungkan aplikasi dengan backend menggunakan Retrofit dan OkHttp, termasuk pembaruan token secara otomatis ketika Access Token kedaluwarsa.
- Membuat repository autentikasi dengan pola MVVM untuk proses register, login, profil, dan logout.
- Membuat halaman Login dan Register beserta validasi input (format email, nama tanpa simbol, nomor telepon hanya angka, dan konfirmasi kata sandi).
- Menyamakan aturan validasi input pada backend agar data yang masuk tetap terjaga.
- Membuat halaman Splash yang memeriksa sesi tersimpan sehingga pengguna tidak perlu login ulang.
- Membuat navigasi berdasarkan peran: User diarahkan ke Home Penonton, sedangkan Organizer diarahkan ke Dashboard Organizer.
- Membuat halaman Profil dan fitur Logout dengan dialog konfirmasi.
- Menambahkan izin akses jaringan lokal agar aplikasi dapat terhubung ke backend pada Android 17.
- Menguji seluruh alur autentikasi pada Android Emulator dengan backend yang berjalan di Laragon.

**Teknologi yang Digunakan:**
- Kotlin dan Jetpack Compose
- Navigation Compose
- Retrofit dan OkHttp
- Kotlin Serialization
- DataStore Preferences
- Laravel REST API (JWT)

**Pekerjaan yang Sedang Dipersiapkan:**
- Pembuatan fitur CRUDS Event, Lineup, dan Kategori Tiket untuk Organizer.
- Menampilkan daftar dan detail event pada halaman User.

## WEEK 6 (14 – 20 Desember 2026)
### Fitur CRUDS Event, Lineup, dan Kategori Tiket

Pada minggu keenam, dikembangkan tiga modul utama aplikasi **GigsHub**, yaitu Event, Lineup Artis, dan Kategori Tiket. Backend REST API dilengkapi dengan endpoint CRUDS untuk ketiga modul tersebut, kemudian aplikasi Android dihubungkan sehingga Organizer dapat mengelola event miliknya, sedangkan User dapat menjelajahi katalog event yang sudah dipublikasikan.

**Pengembangan Backend:**

- Membuat endpoint CRUDS Event beserta pencarian (judul, venue, kota, dan nama artis), filter genre dan kota, serta paginasi.
- Membuat endpoint daftar pilihan filter katalog (genre dan kota) dari event yang sudah dipublikasikan.
- Membuat endpoint CRUDS Lineup dengan validasi jadwal tampil harus berada dalam waktu event dan tidak boleh bentrok pada panggung yang sama.
- Membuat endpoint CRUDS Kategori Tiket dengan aturan nama kategori unik per event, kuota tidak boleh lebih kecil dari tiket terjual, harga terkunci bila sudah ada pesanan, dan periode penjualan tidak boleh melewati waktu mulai event.
- Menghitung status penjualan tiket secara otomatis (Belum Dijual, Dijual, Habis, Ditutup).
- Membatasi pengelolaan data hanya untuk Organizer pemilik event, serta menolak penghapusan event yang memiliki pesanan aktif dan kategori tiket yang sudah memiliki pesanan.
- Memperbarui data contoh (seeder) dengan tanggal yang mengikuti waktu saat ini dan menambahkan beberapa event demo.
- Menambahkan feature test sehingga total 47 test backend berhasil dijalankan.

**Pengembangan Android – Organizer:**

- Membuat halaman Kelola Event yang menampilkan daftar event milik Organizer dengan pencarian, filter status (Draf, Dipublikasikan, Selesai, Dibatalkan), dan pemuatan halaman berikutnya secara otomatis.
- Membuat formulir Tambah dan Ubah Event dengan pemilih tanggal dan waktu, validasi input, serta Hapus Event dengan dialog konfirmasi.
- Membuat halaman Detail Event Organizer dengan tiga tab: Info, Lineup, dan Tiket.
- Tab Lineup: mencari, menambah, mengubah, dan menghapus lineup artis. Formulir otomatis mengisi urutan tampil, panggung, dan jam selesai agar pengisian lebih cepat.
- Tab Tiket: mencari dan memfilter kategori tiket berdasarkan status penjualan, menambah, mengubah, menghapus, serta mengaktifkan atau menonaktifkan penjualan kategori tiket.
- Menampilkan pesan hasil (Snackbar) setelah data berhasil disimpan atau dihapus, dan memuat ulang daftar secara otomatis.
- Menghubungkan menu Kelola Event, Lineup Artis, dan Kategori Tiket pada Dashboard Organizer.

**Pengembangan Android – User:**

- Membuat halaman Jelajahi Event (katalog) dengan pencarian dan filter genre serta kota.
- Membuat halaman Detail Event yang menampilkan poster, jadwal, venue, lineup artis, dan kategori tiket beserta status penjualannya.

**Pengujian:**

- Menambahkan unit test untuk validasi formulir, ViewModel, dan pemetaan data, sehingga total 68 unit test Android berhasil dijalankan.
- Menguji seluruh alur Organizer dan User pada Android Emulator dengan backend yang berjalan di Laragon.

**Teknologi yang Digunakan:**
- Kotlin dan Jetpack Compose (Material 3)
- Navigation Compose (type-safe navigation)
- Retrofit, OkHttp, dan Kotlin Serialization
- Kotlin Coroutines dan StateFlow
- Coil (gambar poster)
- JUnit dan kotlinx-coroutines-test
- Laravel REST API (JWT) dan PHPUnit

**Pekerjaan yang Sedang Dipersiapkan:**
- Pemesanan tiket dan simulasi pembayaran untuk User.
- E-Ticket dan check-in tiket oleh Organizer.
- Fitur ulasan event.

## WEEK 7 (21 – 27 Desember 2026)
### Pemesanan Tiket, E-Ticket Offline, Check-in, dan Ulasan

Pada minggu ketujuh, dikembangkan dua modul terakhir aplikasi **GigsHub**, yaitu Pemesanan Tiket dan Ulasan. User dapat memesan tiket, membayar secara simulasi, menampilkan E-Ticket tanpa koneksi internet, dan menulis ulasan setelah konser dimulai. Organizer dapat memantau pesanan, melakukan check-in E-Ticket, dan membaca ulasan penonton. Dengan selesainya minggu ini, seluruh modul fitur utama pada SRS sudah tersedia di aplikasi.

**Pengembangan Backend:**

- Membuat endpoint pemesanan tiket dengan penguncian kuota di dalam transaksi database, sehingga jumlah tiket terjual tidak melebihi kuota meskipun beberapa User memesan bersamaan.
- Membuat endpoint pembayaran simulasi yang menerbitkan kode E-Ticket, serta pembatalan pesanan yang belum dibayar.
- Mengubah pesanan yang melewati batas pembayaran 30 menit menjadi Kedaluwarsa secara otomatis dan mengembalikan kuotanya.
- Membuat endpoint riwayat pesanan dengan pencarian, filter status, paginasi, dan penghapusan pesanan yang batal atau kedaluwarsa dari riwayat.
- Membuat endpoint daftar pesanan per event, check-in E-Ticket, dan ringkasan penjualan untuk Organizer.
- Membuat endpoint CRUDS Ulasan dengan aturan satu ulasan per event, hanya untuk pemilik tiket yang sudah lunas, dan hanya setelah event dimulai.
- Menambahkan feature test sehingga total 92 test backend berhasil dijalankan.

**Pengembangan Android – User:**

- Membuat halaman Pesan Tiket dengan pemilihan jumlah tiket sesuai batas per pesanan dan sisa kuota, serta total harga yang dihitung otomatis.
- Membuat halaman Detail Pesanan dengan hitung mundur batas pembayaran, pembayaran simulasi, dan pembatalan pesanan.
- Membuat halaman Pesanan Saya dengan pencarian, filter status, dan hapus pesanan dari riwayat.
- Menampilkan E-Ticket dalam bentuk QR Code dan menyimpannya di penyimpanan internal perangkat, sehingga tetap dapat dibuka tanpa internet melalui menu E-Ticket Offline.
- Menambahkan tab Ulasan pada Detail Event yang menampilkan rata-rata rating dan daftar ulasan, beserta pencarian dan filter bintang.
- Membuat formulir tulis dan ubah ulasan, hapus ulasan dengan dialog konfirmasi, serta halaman Ulasan Saya.

**Pengembangan Android – Organizer:**

- Menambahkan tab Pesanan pada Detail Event yang menampilkan ringkasan penjualan dan daftar pesanan, beserta pencarian, filter status pesanan, dan filter status check-in.
- Membuat fitur check-in dengan memasukkan kode E-Ticket. E-Ticket yang sudah dipakai atau milik event lain ditolak.
- Menambahkan tab Ulasan pada Detail Event untuk membaca dan mencari ulasan penonton.
- Menampilkan ringkasan jumlah event, tiket terjual, pendapatan, dan tiket yang sudah check-in pada Dashboard Organizer.

**Pengujian:**

- Menambahkan unit test untuk pesanan, E-Ticket, check-in, dan ulasan, sehingga total 136 unit test Android berhasil dijalankan.
- Menguji alur pemesanan, pembayaran, check-in, dan ulasan pada Android Emulator, termasuk membuka E-Ticket dalam mode pesawat.

**Teknologi yang Digunakan:**
- Kotlin dan Jetpack Compose (Material 3)
- Retrofit, OkHttp, dan Kotlin Serialization
- Kotlin Coroutines dan StateFlow
- ZXing Core (pembuatan QR Code)
- Penyimpanan internal perangkat (file E-Ticket)
- JUnit dan kotlinx-coroutines-test
- Laravel REST API (JWT) dan PHPUnit

**Pekerjaan yang Sedang Dipersiapkan:**
- Merapikan tampilan aplikasi agar konsisten dengan tema Coffee Aesthetic.
- Pengujian akhir dan perbaikan bug.
- Persiapan presentasi proyek akhir.

## WEEK 8 (28 Desember 2026 – 3 Januari 2027)
### Logo Aplikasi, Penyempurnaan Tampilan, dan Pengujian Akhir

Pada minggu kedelapan, tidak ada modul fitur baru yang ditambahkan. Fokus minggu ini adalah memasang logo resmi **GigsHub**, menyamakan warna seluruh tampilan dengan tema Coffee Aesthetic, serta menguji aplikasi secara menyeluruh dari sisi User dan Organizer.

<img src="docs/logo/app-icon-1024.png" alt="Ikon aplikasi GigsHub" width="128">

**Logo Aplikasi:**

- Memasang logo resmi GigsHub berbentuk tiket dengan huruf G, menggunakan warna cokelat dari tema aplikasi.
- Mengganti ikon aplikasi bawaan Android dengan ikon GigsHub, termasuk versi satu warna untuk ikon bertema pada Android 13 ke atas.
- Menampilkan logo pada halaman Splash, Login, Beranda User, dan Dasbor Organizer.
- Menyimpan berkas logo dalam format SVG dan PNG pada folder [docs/logo](docs/logo).

**Penyempurnaan Tampilan:**

- Menerapkan palet Coffee Aesthetic pada seluruh komponen Material 3, sehingga tidak ada lagi warna bawaan yang tampil pada tombol, kartu, dialog, dan formulir.
- Memperjelas teks pada label status agar lebih mudah dibaca.
- Merapikan jarak kolom pencarian pada halaman daftar dan menyesuaikan warna bilah status perangkat.
- Memindahkan menu utama ke navigasi bawah (Bottom Navigation): Beranda, Jelajahi, Pesanan, E-Ticket, dan Profil untuk User, serta Dasbor, Kelola Event, dan Profil untuk Organizer.
- Mengubah Beranda User menjadi halaman iklan festival yang tersedia. Banner bergeser otomatis dan dapat ditekan untuk membuka detail event serta membeli tiket.
- Memindahkan menu Ulasan Saya ke halaman Profil.
- Memperhalus perpindahan halaman: menu utama berganti dengan efek memudar, sedangkan halaman lanjutan bergeser dari kanan dan kembali ke kanan.

**Penyesuaian dengan SRS:**

- Menambahkan tab Lineup pada Detail Event User, beserta pencarian nama artis atau genre dan filter panggung.
- Menambahkan filter panggung pada tab Lineup Organizer.
- Menambahkan progress bar penjualan pada setiap kategori tiket di halaman Organizer.
- Membatasi percobaan login maksimal 5 kali per menit dengan pesan yang jelas di aplikasi.
- Memperketat validasi pendaftaran: simbol pada nama dan email langsung ditolak saat diketik, serta kata sandi hanya boleh berisi 8 sampai 20 huruf atau angka.
- Memperketat validasi event dan kategori tiket: simbol `!@#$%^&*()` pada judul, deskripsi, genre, lokasi event, dan nama kategori langsung ditolak saat diketik.
- Membatasi jadwal event: tanggal mulai tidak boleh sudah lewat dan maksimal 2 tahun ke depan, sedangkan tanggal selesai maksimal 14 hari setelah tanggal mulai.
- Membatasi waktu mulai penjualan tiket agar tidak dapat diisi tanggal sebelum hari ini.
- Memperketat validasi lineup: simbol pada nama artis, genre, panggung, dan deskripsi langsung ditolak, dan waktu tampil hanya dapat dipilih di dalam jadwal event dengan pesan pada kolom yang salah.

**Perbaikan Backend:**

- Menyediakan koleksi Postman berisi 62 request untuk menguji seluruh endpoint REST API, tersedia di repository backend.
- Memperbaiki katalog agar event yang sudah berakhir tidak lagi ditampilkan, meskipun Organizer belum mengubah statusnya menjadi Selesai.
- Memperbaiki data contoh (seeder) agar sesuai dengan aturan aplikasi, yaitu ulasan hanya ada pada event yang sudah berlangsung.

**Pengujian Akhir:**

- Menguji alur Organizer pada Android Emulator: registrasi, membuat event, lineup, dan kategori tiket, memantau pesanan, check-in E-Ticket, hingga menandai event selesai.
- Menguji alur User: registrasi, mencari event, memesan, membayar, dan membatalkan pesanan, membuka E-Ticket, hingga menulis ulasan.
- Menguji kondisi khusus: dua User memperebutkan sisa tiket yang sama, pesanan melewati batas pembayaran, E-Ticket dipakai dua kali, tidak ada koneksi internet, dan sesi login berakhir.
- Menguji tampilan saat layar diputar dan saat ukuran huruf perangkat diperbesar.
- Menjalankan seluruh pengujian otomatis dengan hasil 172 unit test Android dan 102 test backend berhasil.

**Teknologi yang Digunakan:**
- Kotlin dan Jetpack Compose (Material 3)
- Vector Drawable dan Adaptive Icon
- JUnit dan kotlinx-coroutines-test
- Laravel REST API (JWT) dan PHPUnit

**Status Akhir:**
- Seluruh modul fitur aplikasi Android dan backend telah selesai dikembangkan dan diuji.
