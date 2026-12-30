# BNI Secure Code

Dua proyek Java Spring Boot untuk latihan secure coding. Setiap sesi dapat dibangun dan dijalankan sendiri. Data demo menggunakan H2 di memori dan aplikasi mendengarkan di localhost.

| Proyek | Latihan | Port |
| --- | --- | --- |
| [Sesi 1](sesi-1/README.md) | Parameter SQL, output encoding, CSRF, XML yang aman, login dan sesi, kontrol akses, audit log, pemantauan kesehatan | 8081 |
| [Sesi 2](sesi-2/README.md) | Todo API dengan validasi, JDBC/JPA, JWT, otorisasi per pemilik, penanganan error, hashing, AES-GCM, upload PNG, konfigurasi dan audit dependensi | 8082 |

## Jalankan tes

Siapkan JDK 17 atau 21. Maven Wrapper akan mengunduh Maven dan dependensi saat pertama dipakai. Jalankan dari root repo.

```powershell
.\mvnw.cmd verify
```

```sh
./mvnw verify
```

Untuk menguji satu sesi, tambahkan `-pl sesi-1` atau `-pl sesi-2` sebelum `verify`. Tes memakai data fiktif dan berjalan tanpa akun, database eksternal, atau layanan audit.

## Cara belajar

1. Baca README sesi dan ikuti langkah menjalankan aplikasinya.
2. Jalankan latihan melalui browser, API, atau tes yang ditunjuk.
3. Buka kelas implementasi dan tes terkait. Ubah satu aturan di salinan lokal dan jalankan tes untuk melihat apakah aturannya masih terpenuhi.

Proyek ini ditujukan untuk latihan lokal. Pengaturan untuk lingkungan produksi seperti identitas perusahaan, TLS, penyimpanan permanen, serta pengelolaan kunci berada di luar cakupan proyek.
