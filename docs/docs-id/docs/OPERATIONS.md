# Instalasi dan operasi NoffTeam

[Indeks](../README.md) · [Penggunaan](USAGE.md) · [Validasi](VALIDATION.md)

## Administrator: pemasangan

1. Gunakan JDK 21 untuk [build](DEVELOPMENT.md); siapkan server uji Paper target 1.21.1.
2. Hentikan server dan salin `build/libs/noffteam-1.0.0.jar` ke `plugins/`, tanpa duplikat versi.
3. Mulai server. Periksa `Connected to SQLite database: teams.db`, `Database tables are ready.`, `Loaded ... teams from database.`, dan `NoffTeam plugin enabled!` serta pastikan tidak ada error load.
4. Uji `/team create Penjelajah`, join pemain kedua, dan `/team info`.

Tidak ada dependensi plugin yang dideklarasikan. Namun koneksi memakai JDBC SQLite dan build hanya memiliki Paper API compile-only; driver SQLite tidak dibundel/dideklarasikan. Ketersediaannya pada runtime server harus diperiksa. Jika log `Failed to connect to database: ...` muncul, plugin menonaktifkan diri. Jangan menyatakan build berhasil sebagai bukti database dapat dibuka pada server. Sumber: [NoffTeamPlugin.onEnable](../src/main/java/id/noffteam/NoffTeamPlugin.java), [DatabaseManager.connect](../src/main/java/id/noffteam/database/DatabaseManager.java), [build.gradle.kts](../build.gradle.kts).

## Konfigurasi dan penyimpanan

Tidak ada `config.yml`, parser konfigurasi, key runtime, atau command reload pada implementasi. Tidak ada default/tipe/rentang konfigurasi yang dapat didaftarkan. Nama database, schema, format pesan, aturan nama, hashing password, dan perilaku friendly fire ditetapkan oleh kode. Jangan membuat file config berisi opsi rekaan; password tim dikelola melalui command, bukan config.

Lokasi data adalah `getDataFolder()/teams.db`, lazimnya `plugins/NoffTeam/teams.db`. Saat koneksi dibuka, kode membuat tabel jika belum ada dan mengaktifkan `PRAGMA foreign_keys=ON`. Tidak ada migrasi schema berversi atau sinkronisasi lintas server.

| Tabel | Kolom | Peran |
|---|---|---|
| `teams` | `name TEXT PRIMARY KEY`, `display_name TEXT NOT NULL`, `password_hash TEXT`, `owner_uuid TEXT NOT NULL` | Nama lookup lowercase, tampilan, hash opsional, pemilik |
| `team_members` | `player_uuid TEXT PRIMARY KEY`, `team_name TEXT NOT NULL` | Satu tim per UUID; foreign key ke teams dengan ON DELETE CASCADE |

Semua tim dan anggota dimuat ke cache pada startup. Perubahan normal disimpan melalui SQL ketika command berjalan, bukan menunggu disable. Tidak ada flush seluruh cache saat shutdown; koneksi hanya ditutup. Karena itu edit database dari luar saat server berjalan tidak memperbarui cache. Sumber: [DatabaseManager.createTables/getAllTeams](../src/main/java/id/noffteam/database/DatabaseManager.java), [TeamManager.loadAllTeams](../src/main/java/id/noffteam/team/TeamManager.java).

## Backup, restore dan upgrade

Untuk backup konsisten, hentikan server normal, pastikan koneksi ditutup, lalu salin seluruh folder data plugin dan JAR yang terpasang. Salin juga file pendamping SQLite jika ada pada salinan berhenti tersebut; kode tidak mengonfigurasi WAL atau prosedur hot backup. Simpan backup di lokasi terbatas karena memuat UUID anggota, pemilik, dan hash password.

Untuk restore, saat server berhenti kembalikan folder data dan JAR yang sesuai, lalu mulai ulang dan cocokkan jumlah tim, anggota, owner dan status password. Tidak ada reload database dari command. Untuk upgrade, uji JAR tujuan terhadap salinan database sebelum penggunaan nyata; `CREATE TABLE IF NOT EXISTS` tidak memigrasi kolom schema yang sudah berbeda. Jangan mengedit `teams` tanpa menjaga konsistensi `team_members` dan owner. Tidak ada utilitas ekspor/impor atau jaminan kompatibilitas lintas versi yang ditemukan.

## Akses dan password

Tidak ada akses administratif berbasis permission node untuk command. Tindakan sensitif dibatasi owner, dan semua pemain dapat melihat list/info tim. Tim tanpa password terbuka untuk join. Password command hanya satu argumen dan bisa terekspos melalui pencatatan command eksternal; gunakan password tim yang tidak dipakai untuk akun lain. Hash disimpan memakai SHA-256 UTF-8 tanpa salt, bukan enkripsi dan bukan password KDF lambat. Tidak ada rate limit percobaan join. SQL menerima nilai menggunakan PreparedStatement, tetapi ini tidak merupakan audit keamanan menyeluruh. Sumber: [Team.hashPassword/checkPassword](../src/main/java/id/noffteam/team/Team.java), `TeamCommand`, `DatabaseManager`.

## Troubleshooting

| Kondisi/log | Penyebab yang terlihat pada implementasi | Langkah pemeriksaan |
|---|---|---|
| `Failed to connect to database: ...` | SQLException saat koneksi/schema; plugin disable | Periksa driver JDBC SQLite runtime, izin folder, ruang disk, serta pesan exception aktual |
| `Failed to load teams from database: ...` | SQLException load; plugin tetap melanjutkan enable | Jangan menganggap log enabled menjamin cache lengkap; simpan backup dan selidiki database sebelum melanjutkan perubahan |
| `This command can only be used by players.` | Pengirim bukan Player | Jalankan dari akun pemain; tidak ada command admin console |
| `You already have a team.` | UUID sudah ada di cache anggota | Gunakan `/team info`; leave dahulu bila memang ingin pindah |
| `Team name may only contain ...` | Nama melanggar regex | Gunakan huruf ASCII, angka dan underscore tanpa spasi |
| `Incorrect password.` | Hash input tidak cocok atau password tidak diberikan | Gunakan password tim yang benar; pemilik dapat set/clear |
| `Only the team owner can do this.` | UUID pengirim bukan owner | Periksa `/team info`; OP tidak melewati pemeriksaan ini |
| `Player not found or offline.` | Target kick/transfer tidak ditemukan online | Tunggu pemain online dan gunakan nama yang tepat |
| `Failed to ... database` pada log / pesan kegagalan command | Operasi SQL gagal | Periksa izin, lock, disk dan database; jangan menganggap semua perubahan memori telah di-rollback |
| Anggota masih terkena damage | Sumber damage tidak masuk cabang player/projectile, cache berbeda, atau plugin lain memodifikasi event | Uji melee dan panah dua anggota di server terpisah, lalu periksa listener lain |

Kegagalan password/leave/delete dapat menghasilkan state memori dan disk berbeda; lihat [temuan kode](VALIDATION.md). Jangan memperbaiki dengan mengedit database aktif. Hentikan server dan pulihkan salinan yang sudah diperiksa.
