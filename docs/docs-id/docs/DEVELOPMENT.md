# Pengembangan NoffTeam

[Indeks](../README.md) · [AI guide](AI_GUIDE.md) · [Validasi](VALIDATION.md)

## Build lokal

Dari root `noffteam`, dengan JDK 21 dan akses repository dependensi:

```powershell
rtk proxy .\gradlew.bat build --no-daemon
rtk proxy .\gradlew.bat test --no-daemon
```

Unix memakai `rtk proxy ./gradlew build --no-daemon` serta `rtk proxy ./gradlew test --no-daemon`. `rtk` mengikuti instruksi workspace, build project menggunakan Gradle wrapper 8.5. [build.gradle.kts](../build.gradle.kts) hanya memakai plugin Java dan Paper API `1.21.1-R0.1-SNAPSHOT` compile-only dari Maven Central/repository Paper. `jar` menetapkan basename `noffteam` dan version `1.0.0`, sehingga hasil instalasi `build/libs/noffteam-1.0.0.jar`. Tidak ada shading ataupun dependensi driver SQLite yang dibundel.

Versi metadata `plugin.yml` dan Gradle/JAR ditulis secara terpisah. Tidak ada resource expansion versi, CI, publishing, signing, atau test source/framework yang ditemukan. Task test dari plugin Java dapat `NO-SOURCE`; hasil aktual pada VALIDATION. Persiapan rilis manual yang disarankan ialah menyamakan versi di semua lokasi, build, verifikasi runtime database dan uji server pada salinan data, kemudian arsipkan JAR. Ini bukan workflow rilis resmi yang ditemukan.

## Peta kode dan lifecycle

| Area | Class/metode utama | Tanggung jawab |
|---|---|---|
| Entry point | [NoffTeamPlugin](../src/main/java/id/noffteam/NoffTeamPlugin.java) | Koneksi DB, load cache, registrasi command/completer/listener; menutup koneksi |
| Command | [TeamCommand.onCommand/handle*/onTabComplete](../src/main/java/id/noffteam/command/TeamCommand.java) | Validasi bentuk argumen, Player-only, delegasi manager, presentasi info/list |
| Domain | [Team](../src/main/java/id/noffteam/team/Team.java) | Nama, owner, HashSet anggota, SHA-256 password; getter anggota unmodifiable |
| Orkestrasi | [TeamManager](../src/main/java/id/noffteam/team/TeamManager.java) | Validasi state/owner, SQL, cache nama dan UUID, broadcast anggota |
| Persistence | [DatabaseManager](../src/main/java/id/noffteam/database/DatabaseManager.java) | Satu koneksi JDBC SQLite, schema, SQL PreparedStatement, load domain |
| Event | [FriendlyFireListener](../src/main/java/id/noffteam/listener/FriendlyFireListener.java) | Identifikasi player/projectile dan batalkan damage anggota satu tim |

Enable membuat DatabaseManager dan connect; SQLException menonaktifkan plugin dan menghentikan setup. Setelah berhasil, manager memuat seluruh tim. SQLException saat load hanya dicatat dan tidak membatalkan enable. Kemudian `/team` mendapatkan executor dan completer, listener damage didaftarkan, lalu pesan enabled dicetak. Disable menutup koneksi jika manager database sudah dibuat. Tidak ada scheduler plugin atau task berkala, config reload, custom event, migrasi, atau cache disk terpisah.

Aliran command: handler menolak non-pemain, membaca argumen posisi, memanggil manager. Manager memeriksa membership/owner/target, mengakses database dan memperbarui dua cache: `teamByName` (lowercase) dan `playerToTeam` (UUID). Listener membaca cache tersebut, tidak query SQL setiap serangan. Banyak operasi menulis SQL dahulu, tetapi password mengubah objek cache sebelum SQL; leave memiliki beberapa langkah yang tidak ditransaksikan bersama. Periksa [temuan](VALIDATION.md) sebelum mengubah urutan ini.

## Persistence dan threading

`DatabaseManager.createTeam` mentransaksikan insert tim dan owner sebagai anggota dengan rollback dan reset auto-commit. `deleteTeam` menghapus anggota lalu tim dengan dua statement di luar transaksi eksplisit, meskipun foreign key cascade diaktifkan. Update/join/kick memakai statement masing-masing. Saat load, constructor `Team(..., true)` menerima hash yang sudah jadi; anggota termasuk owner dipulihkan dari tabel anggota, bukan ditambahkan otomatis oleh constructor itu.

Command dan listener memakai jalur sinkron server biasa. Seluruh SQL command/load sinkron; koneksi tunggal, HashMap dan HashSet tidak dirancang sebagai struktur concurrent. Jangan memindahkan operasi ke worker atau memakai manager dari async tanpa mengatur kepemilikan data, koneksi dan pengiriman API Bukkit. Tidak ada `folia-supported` atau scheduler region/entity, dan tidak ada bukti kompatibilitas Folia. Build berhasil tidak menguji thread atau driver runtime.

## API dan pola perubahan

Team/TeamManager/DatabaseManager memiliki metode public, tetapi `NoffTeamPlugin` tidak menyediakan getter manager, Bukkit service registration, API module, custom event, atau kontrak stabil untuk plugin lain. Tidak ada contoh integrasi eksternal yang dapat dibuktikan; jangan menyarankan mengambil service yang tidak didaftarkan.

Untuk subcommand baru, periksa dispatcher, handler, bantuan, tab completion, metadata usage dan validasi owner pada manager. Untuk operasi tim, jaga konsistensi objek Team, dua cache dan database. Untuk schema baru, desain migrasi secara eksplisit; `CREATE TABLE IF NOT EXISTS` bukan migrasi. Untuk damage, pertahankan pemeriksaan korban, penyerang, self damage, prioritas, dan cancelled state. Ikuti rencana uji manual di VALIDATION dan perbarui halaman sesuai topik.

Glosarium: **owner/pemilik** = UUID yang berhak mengelola tim; **member/anggota** mencakup owner; **nama lookup** = lowercase untuk keunikan; **display_name** = ejaan tampilan tersimpan; **friendly fire** di plugin ini = damage yang terpetakan ke pemain atau projectile penembak pemain.
