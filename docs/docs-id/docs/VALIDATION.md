# Validasi dan temuan NoffTeam

[Indeks](../README.md) · [Pengembangan](DEVELOPMENT.md) · [Operasi](OPERATIONS.md)

## Pemeriksaan yang dilakukan, 26 Oktober 2026

| Jenis | Hasil dan batas bukti |
|---|---|
| Statis | Enam file Java, metadata plugin, build/settings/wrapper diperiksa. Seluruh subcommand/argumen, batas owner/player, ketiadaan node permission dan config runtime dicocokkan dengan kode. Dokumentasi lama serta salinannya tidak dipakai |
| Build awal | `rtk proxy .\gradlew.bat build --no-daemon` berhasil setelah percobaan download awal terhalang jaringan; kompilasi UP-TO-DATE |
| Kompilasi ulang | `rtk proxy .\gradlew.bat build --rerun-tasks --no-daemon` berhasil, 28 detik; compileJava, processResources dan jar dieksekusi |
| Pengujian otomatis | Task test ikut build dan `NO-SOURCE`; tidak ditemukan test case. Test terpisah tidak dijalankan |
| Artefak | `build/libs/noffteam-1.0.0.jar` ditemukan setelah build |
| Minecraft/SQLite runtime | Server tidak dijalankan; koneksi driver SQLite, SQL runtime dan damage belum diuji langsung |
| Dokumentasi | Tautan lokal serta konsistensi format diperiksa hanya pada berkas baru |

## Rencana uji manual, belum dijalankan

Gunakan server Paper terpisah, Java 21, tiga pemain uji dan backup database. Jangan merusak database produksi untuk simulasi error.

| Skenario | Hal yang perlu diverifikasi |
|---|---|
| Startup bersih | Driver SQLite ditemukan, folder/teams.db/tabel dibuat, enabled tanpa error |
| Tim terbuka | Create, join, satu tim per pemain, nama case-insensitive dan regex nama |
| Password | Create berkunci, join tanpa/salah/benar password, set/clear oleh owner; jangan bagikan log berisi input |
| Command | Semua subcommand dan alias `/noffteam`, kurang argumen, argumen ekstra, subcommand tak dikenal, console ditolak |
| Owner | Non-owner ditolak untuk disband/kick/transfer/password; owner OP tidak memberi bypass khusus |
| Kick/transfer | Anggota online berhasil, target offline/luar tim/diri sendiri ditolak |
| Leave/disband | Owner keluar mentransfer pada salah satu anggota; anggota terakhir menghapus tim; disband menghapus semua membership |
| Info/list | Tim sendiri/lain, kosong, owner/anggota offline, status password tanpa mengungkap hash |
| Friendly fire | Melee dan projectile penembak pemain satu tim dibatalkan; beda tim tetap mengikuti aturan server; self/environment di luar cabang yang ditangani |
| Restart | Tim, owner, anggota dan hash tetap cocok setelah disable/enable; database dan cache sejalan |
| Failure path | Pada salinan saja: kegagalan load/write/password/leave/delete, periksa perbedaan cache-database dan log |

## Temuan kode terpisah, tidak diperbaiki

1. [TeamManager.setTeamPassword/clearTeamPassword](../src/main/java/id/noffteam/team/TeamManager.java) mengubah hash cache sebelum update SQL. Jika SQL gagal, metode mengembalikan pesan gagal tetapi tidak memulihkan hash lama di memori; perilaku join sebelum dan setelah restart bisa berbeda.
2. `leaveTeam` menghapus membership terlebih dahulu, lalu mencoba delete tim kosong atau transfer owner. Jika langkah lanjutan gagal, cache tetap berubah dan metode dapat mengembalikan pesan sukses. [DatabaseManager.deleteTeam](../src/main/java/id/noffteam/database/DatabaseManager.java) sendiri menghapus anggota dan tim dalam dua statement tanpa transaksi eksplisit. Kegagalan parsial perlu ditangani sebelum mengandalkan konsistensi data.
3. `TeamManager.loadAllTeams` menangkap SQLException dan mencatat error, tetapi entry point tetap mendaftarkan command/listener dan mencetak enabled. Cache bisa kosong walaupun database masih berisi tim. UUID malformed memicu `UUID.fromString` yang tidak ditangkap oleh catch SQLException tersebut; perilaku startup perlu diuji.
4. Build tidak mendeklarasikan driver SQLite. Kompilasi sukses karena menggunakan API JDBC JDK, tetapi tidak membuktikan koneksi runtime tersedia. Pesan exception aktual pada server diperlukan sebelum menyimpulkan driver hilang.
5. [Team.hashPassword](../src/main/java/id/noffteam/team/Team.java) memakai SHA-256 tanpa salt. Password masuk melalui argumen command; tidak ada rate limit join. Ini batas implementasi yang perlu diperhatikan, bukan klaim perlindungan password kuat.
6. SQL berjalan sinkron pada startup dan command; database lambat/terkunci dapat menahan thread server. HashMap/HashSet dan koneksi tunggal tidak menyediakan keamanan thread untuk pemanggil async eksternal.

Versi runtime server lain, Folia, driver SQLite distribusi tertentu, kapasitas operasional, dan lisensi project belum dapat dipastikan. Tidak ada perubahan kode, dependensi atau konfigurasi runtime untuk memperbaiki temuan dalam tugas ini.
