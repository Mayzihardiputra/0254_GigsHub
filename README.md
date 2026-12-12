# GigsHub – Weekly Project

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
