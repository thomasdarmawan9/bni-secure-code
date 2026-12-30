# Sesi 1 · OWASP dan keamanan aplikasi web

Aplikasi web kecil untuk melihat bagaimana kontrol keamanan bekerja pada input, sesi, dan akses pengguna. H2 diisi dengan dua kontak fiktif dan konfigurasi autentikasi menyediakan akun lokal `member` serta `admin`.

## Jalankan lokal

Siapkan password berbeda dengan minimal 12 karakter dan maksimal 72 byte. Dari root repo, jalankan salah satu blok berikut.

PowerShell 7

```powershell
$env:S1_MEMBER_PASSWORD = Read-Host "Password member" -MaskInput
$env:S1_ADMIN_PASSWORD = Read-Host "Password admin" -MaskInput
.\mvnw.cmd -pl sesi-1 spring-boot:run
```

Bash

```bash
read -rsp 'Password member: ' S1_MEMBER_PASSWORD; echo
read -rsp 'Password admin: ' S1_ADMIN_PASSWORD; echo
export S1_MEMBER_PASSWORD S1_ADMIN_PASSWORD
./mvnw -pl sesi-1 spring-boot:run
```

Buka [aplikasi Sesi 1](http://127.0.0.1:8081/) dan masuk sebagai `member`. Coba tautan pencarian, halaman catatan, dan form penyimpanan. Masuk sebagai `admin` untuk mencoba halaman yang dibatasi peran. Untuk latihan HTTP lokal, atribut `Secure` pada cookie dapat diaktifkan lewat `S1_SECURE_COOKIE=true` saat aplikasi berada di belakang TLS. Cookie sesi selalu `HttpOnly`, memakai `SameSite=Lax`, dan kedaluwarsa setelah 15 menit tidak aktif.

## Peta latihan

| Topik | Contoh | Yang bisa diperiksa |
| --- | --- | --- |
| SQL injection | `ContactDirectory`, `GET /contacts?name=Dina` | `JdbcClient` mengikat nama sebagai parameter. Tes juga memakai nama yang mengandung apostrof. |
| XSS | `GET /notes`, `templates/note.html` | `th:text` menampilkan markup sebagai teks. Header Content Security Policy membatasi script di browser. |
| CSRF | `POST /profile/note` | Form menyertakan token CSRF. Tanpa token, server menolak perubahan catatan. |
| XXE | `SafeXml`, `POST /xml` | Parser menerima XML biasa dan menolak deklarasi DTD. Tes juga memeriksa batas ukuran dokumen. |
| Autentikasi dan sesi | `WebSecurity`, `/login`, `/logout` | ID sesi berubah saat login. Logout membatalkan sesi. |
| Broken access control | `GET /admin` | `member` mendapat HTTP 403 dan `admin` dapat membuka halaman. |
| Logging dan monitoring | `SecurityAudit`, `GET /actuator/health` | Log mencatat keberhasilan, kegagalan, dan perubahan catatan. Password dan isi catatan tidak masuk log. |

Jalankan `./mvnw -pl sesi-1 test` atau `.\mvnw.cmd -pl sesi-1 test`. Tes `WebSecurityTests` menggunakan Spring MVC dan Spring Security untuk memeriksa semua kontrol pada tabel.

Untuk latihan manajemen kerentanan, mulai dengan inventaris `./mvnw -pl sesi-1 dependency:tree`. Catat temuan dan versi yang terdampak, prioritaskan berdasarkan penggunaan di aplikasi, perbarui dependensi, lalu jalankan tes ulang. Log aplikasi bisa dibaca dari terminal atau diteruskan oleh lingkungan lab ke SIEM seperti Wazuh.

Referensi [OWASP Top 10 2021](https://owasp.org/Top10/2021/) dan [keamanan JAXP](https://docs.oracle.com/en/java/javase/21/security/java-api-xml-processing-jaxp-security-guide.html).
