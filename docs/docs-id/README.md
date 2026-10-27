# NoffTeam

Plugin Paper untuk membuat tim pemain dan mencegah friendly fire antaranggota. Pemain dapat bergabung, keluar, memakai password tim, serta melihat informasi tim. Pemilik dapat mengeluarkan anggota, memindahkan kepemilikan, dan membubarkan tim. Perlindungan damage mencakup serangan langsung pemain dan projectile yang ditembakkan pemain.

Target build: **Paper API 1.21.1 dan Java 21**. Data tim disimpan di SQLite. Kompatibilitas runtime dan batas pengujian ada di [catatan validasi](docs/VALIDATION.md).

## Setup di server Minecraft

1. Build plugin dengan langkah di bawah, lalu hentikan server dan salin `build/libs/noffteam-1.0.0.jar` ke `plugins/`.
2. Jalankan server dan pastikan koneksi SQLite berhasil serta log menampilkan `NoffTeam plugin enabled!`.
3. Buat tim dan minta pemain lain bergabung:

```text
/team create Penjelajah
/team join Penjelajah
/team info
```

Command `create` dijalankan pembuat tim; `join` dijalankan pemain lain. Gunakan `/team` untuk bantuan dan `/team list` untuk daftar tim. Command hanya tersedia bagi pemain; tindakan pengelolaan dibatasi pemilik tim.

**Tidak ada file konfigurasi atau command reload.** Pengaturan tim dan password dilakukan melalui command. Data berada di `plugins/NoffTeam/teams.db`; hentikan server sebelum backup atau restore.

Driver JDBC SQLite harus tersedia pada runtime server; plugin tidak membundelnya. Jika koneksi gagal, lihat [panduan instalasi dan troubleshooting](docs/OPERATIONS.md).

## Setup lokal untuk developer

Install **JDK 21**, clone repository, lalu build dari folder project. Gradle wrapper sudah tersedia; tidak perlu memasang Gradle terpisah.

```powershell
git clone https://github.com/RIFAI1010/noffteam.git
cd noffteam
.\gradlew.bat build --no-daemon
```

Linux/macOS: gunakan `./gradlew build --no-daemon`. Jika menjalankan perintah dalam workspace yang mewajibkan RTK, tambahkan `rtk proxy` di depannya.

Hasil build: `build/libs/noffteam-1.0.0.jar`. Coba perubahan pada server uji dengan dua pemain dan salinan database terpisah. Build menjalankan task test, tetapi belum ada test case otomatis.

## Dokumentasi detail

- [Penggunaan, seluruh command, password, dan friendly fire](docs/USAGE.md)
- [Instalasi, database, backup, keamanan, dan troubleshooting](docs/OPERATIONS.md)
- [Arsitektur, lifecycle, dan pengembangan](docs/DEVELOPMENT.md)
- [Hasil verifikasi, batas pengujian, dan temuan kode](docs/VALIDATION.md)
- [Panduan AI coding agent](docs/AI_GUIDE.md)
