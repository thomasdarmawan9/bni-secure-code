# Sesi 2 · Secure Coding dengan Spring Boot

Todo API dengan 3 akun demo. `alice` dan `bob` punya peran CUSTOMER. `admin` punya peran ADMINISTRATOR. Aplikasi menyimpan data dalam H2 dan membuat kunci penandatanganan JWT baru saat proses dimulai.

## Jalankan lokal

Gunakan tiga password lokal yang berbeda, minimal 12 karakter, maksimal 72 byte, dan tanpa spasi. Jalankan dari root repo.

PowerShell 7

```powershell
$env:S2_ALICE_PASSWORD = Read-Host "Password alice" -MaskInput
$env:S2_BOB_PASSWORD = Read-Host "Password bob" -MaskInput
$env:S2_ADMIN_PASSWORD = Read-Host "Password admin" -MaskInput
.\mvnw.cmd -pl sesi-2 spring-boot:run
```

Bash

```bash
read -rsp 'Password alice: ' S2_ALICE_PASSWORD; echo
read -rsp 'Password bob: ' S2_BOB_PASSWORD; echo
read -rsp 'Password admin: ' S2_ADMIN_PASSWORD; echo
export S2_ALICE_PASSWORD S2_BOB_PASSWORD S2_ADMIN_PASSWORD
./mvnw -pl sesi-2 spring-boot:run
```

Alamat default [http://127.0.0.1:8082](http://127.0.0.1:8082/actuator/health).

## Coba Todo API

Di terminal PowerShell 7 lain, login sebagai `alice`, buat satu todo, lalu lihat daftarnya.

```powershell
$api = "http://127.0.0.1:8082"
$credentials = @{ username = "alice"; password = (Read-Host "Password alice" -MaskInput) }
$tokens = Invoke-RestMethod "$api/login" -Method Post -ContentType "application/json" `
    -Body ($credentials | ConvertTo-Json -Compress)
$bearer = @{ Authorization = "Bearer $($tokens.accessToken)" }
$todo = @{ activity = "Siapkan laporan"; startDate = "2030-01-01"; endDate = "2030-01-03" }

Invoke-RestMethod "$api/todos" -Method Post -Headers $bearer -ContentType "application/json" `
    -Body ($todo | ConvertTo-Json -Compress)
Invoke-RestMethod "$api/todos?page=0" -Headers $bearer
```

| Endpoint | Akses dan aturan |
| --- | --- |
| `POST /login` | Menerima JSON `username` dan `password`. Mengembalikan access token dan refresh token. |
| `POST /refresh-token` | Menerima JSON dengan field `refreshToken`. Token refresh lama hanya bisa dipakai sekali. |
| `GET /todos?page=0` | CUSTOMER melihat miliknya. ADMINISTRATOR melihat semua secara bertahap, 25 todo per halaman. |
| `POST /todos` | CUSTOMER membuat todo dengan `activity`, `startDate`, dan `endDate` opsional. |
| `PUT /todos/{todoId}` | CUSTOMER memperbarui todo miliknya. Bentuk body sama dengan create. |
| `DELETE /todos/{todoId}` | CUSTOMER menghapus todo miliknya. |
| `POST /uploads` | CUSTOMER mengirim multipart field `file`. PNG hingga 2 MB, maksimal 1024 × 1024 piksel. |
| `GET /actuator/health` | Menampilkan status kesehatan aplikasi. |

Tanggal mengikuti `YYYY-MM-DD`. `endDate`, jika diberikan, harus sesudah `startDate`. `activity` wajib diisi, maksimal 120 karakter, dan latihan ini menolak karakter `$ % # @ ^ *`. Identitas pemilik berasal dari `sub` pada JWT yang sudah diverifikasi.

## Peta latihan

| Topik | Kode |
| --- | --- |
| Jakarta Bean Validation dan JSON | `LoginRequest`, `TodoRequest`, `JsonConfiguration` |
| Query dengan parameter dan ORM | `AccountLookup` dengan JdbcClient dan `TodoRepository` dengan Spring Data JPA |
| Hashing dan pencocokan password | `AccountLookup`, `AuthService`, `PasswordEncoder` |
| Login, refresh, role, dan kepemilikan | `ApiSecurity`, `AuthService`, `TodoService` |
| Respons error yang aman | `ApiErrors` |
| AES-GCM dengan nonce dan data konteks | `PayloadCrypto`, `PayloadCryptoTests` |
| File upload | `UploadController`, `PngStorage` |
| Konfigurasi eksternal | `application.yml` dan variabel lingkungan |
| Dependensi Maven | `pom.xml`, Maven Wrapper, `dependency:tree` |

Access token berlaku 10 menit dan refresh token berlaku 1 jam. Reset aplikasi menghapus data H2 dan refresh token, serta mengganti kunci JWT. Upload disimpan dengan nama UUID, di luar direktori aset web. `S2_UPLOAD_DIRECTORY` dapat mengganti lokasi `var/uploads` relatif terhadap direktori proses.

Contoh AES-GCM berjalan lewat tes. Enkripsi tambahan di level payload bersifat opsional dan tetap membutuhkan HTTPS untuk komunikasi nyata. Contoh membuktikan round trip yang sah dan memastikan dekripsi gagal jika konteks autentikasi berbeda.

## Tes dan audit dependensi

```sh
./mvnw -pl sesi-2 verify
./mvnw -pl sesi-2 dependency:tree
```

Di Windows, gunakan `.\mvnw.cmd` sebagai pengganti `./mvnw`. Tes mencakup validasi, refresh token, JWT kedaluwarsa atau salah audience, role, kepemilikan todo, respons error, isi file PNG, serta enkripsi dan dekripsi.

Jika peserta sudah menyiapkan autentikasi [Snyk CLI untuk Maven](https://docs.snyk.io/supported-languages/supported-languages-list/java-and-kotlin/snyk-cli-for-java-and-kotlin), jalankan build dari root repo dengan `./mvnw -pl sesi-2 clean install`. Dari folder `sesi-2`, jalankan `snyk test --file=pom.xml` dan periksa versi serta jalur dependensi yang dilaporkan.
