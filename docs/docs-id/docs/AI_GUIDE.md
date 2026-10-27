# Panduan AI coding agent: NoffTeam

[Indeks](../README.md) · [Pengembangan](DEVELOPMENT.md) · [Validasi](VALIDATION.md)

NoffTeam mengelola tim SQLite/cache serta pembatalan damage sesama anggota. Selalu periksa kode terkini dan instruksi agen workspace; dokumentasi ini hanya peta kerja. Tidak ada config runtime atau permission node saat dokumentasi ditulis.

| Perubahan | Sumber yang harus diperiksa |
|---|---|
| Command/akses | `command/TeamCommand`, `team/TeamManager`, resource `plugin.yml` |
| Domain/password | `team/Team`, `TeamManager`, load constructor dalam `database/DatabaseManager` |
| Cache/SQL/schema | `TeamManager` kedua map dan semua jalur error; `DatabaseManager` transaksi/foreign key |
| Damage | `listener/FriendlyFireListener`, `TeamManager.areInSameTeam` |
| Startup/cleanup | `NoffTeamPlugin.onEnable/onDisable` |
| Artefak/versi/driver | `build.gradle.kts`, `settings.gradle.kts`, metadata dan lingkungan runtime |

Perintah dari root: `rtk proxy .\gradlew.bat build --no-daemon`, `rtk proxy .\gradlew.bat test --no-daemon`. Hasil yang benar-benar dijalankan ada di VALIDATION. Toolchain Java 21, wrapper Gradle 8.5, Paper API 1.21.1 compile-only. Periksa bahwa JAR hasil build baru ada; task NO-SOURCE bukan test case. Driver SQLite runtime belum dibuktikan hanya dengan build.

Jaga satu tim per pemain, nama lookup lowercase, owner anggota tim, validasi owner sebelum operasi sensitif, serta konsistensi DB dan kedua cache. Constructor load menerima hash jadi, bukan plaintext. Password menggunakan SHA-256 tanpa salt; jangan mencetak password/hash/UUID nyata ke contoh. Tidak ada bypass OP atau permission wildcard tersirat.

Semua SQL, command, dan listener saat ini sinkron. Koneksi tunggal serta HashMap/HashSet tidak thread-safe untuk akses bebas. Tidak ada scheduler khusus atau dukungan Folia yang dideklarasikan; jangan mengklaimnya tanpa perubahan dan uji yang sesuai. Disable hanya menutup DB, bukan menyimpan ulang seluruh cache.

Sebelum selesai: build, periksa command/metadata/help/tab completion, uji dua pemain dan owner/non-owner/console, periksa database setelah restart, uji melee/projectile dan sumber damage di luar cakupan. Uji kegagalan database hanya pada salinan terisolasi. Perubahan command memperbarui USAGE, persistence/config/backup memperbarui OPERATIONS, lifecycle/build/API memperbarui DEVELOPMENT, hasil dan masalah memperbarui VALIDATION. Area pemeriksaan tambahan: driver runtime, rollback password, leave/delete multi-langkah, load gagal yang tetap enable, UUID database malformed, dan operasi SQL yang memblokir thread server.
