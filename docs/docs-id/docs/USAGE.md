# Penggunaan NoffTeam

[Indeks](../README.md) · [Operasi dan data](OPERATIONS.md) · [Validasi](VALIDATION.md)

## Pemain: membuat dan memakai tim

Pemain pertama menjalankan `/team create Penjelajah`, pemain kedua menjalankan `/team join Penjelajah`, lalu keduanya dapat memakai `/team info`. Satu pemain hanya dapat menjadi anggota satu tim. Nama tim hanya huruf ASCII, angka, dan underscore (`^[a-zA-Z0-9_]+$`); nama diperlakukan case-insensitive untuk lookup/keunikan dan ejaan tampilan disimpan terpisah. Tidak ditemukan batas panjang tambahan atau batas jumlah anggota dalam kode.

Tim tanpa password dapat dimasuki siapa pun yang belum memiliki tim. Untuk tim berkunci, pembuat memakai `/team create Penjelajah <password-pilihan-Anda>` dan anggota memakai `/team join Penjelajah <password-yang-sama>`. Placeholder dalam contoh harus diganti; jangan memakai password akun pribadi. Password adalah satu argumen tanpa spasi dan command dapat tercatat oleh server/plugin lain. Jangan menyalin password nyata ke dokumentasi, tiket, atau log yang dibagikan.

Pemilik dapat mengeluarkan anggota, memindahkan kepemilikan, mengubah password dan membubarkan tim. Jika pemilik keluar saat masih ada anggota, pemilik baru dipilih dari iterasi `HashSet`, sehingga urutannya tidak dijamin. Ketika anggota terakhir keluar, tim dihapus. Sumber: [TeamManager.createTeam/joinTeam/leaveTeam](../src/main/java/id/noffteam/team/TeamManager.java), [Team](../src/main/java/id/noffteam/team/Team.java).

## Referensi command

Semua command hanya untuk pemain. Console ditolak sebelum dispatch, termasuk untuk bantuan dan list. Alias root `/noffteam` berlaku untuk seluruh subcommand. `<...>` wajib, `[...]` opsional. Tidak ada command reload/reset/admin atau konfirmasi kedua untuk tindakan penghapusan.

| Sintaks | Alias | Pengguna dan permission | Efek dan contoh |
|---|---|---|---|
| `/team` | `/noffteam` | Semua pemain; tanpa node | Bantuan; subcommand tak dikenal juga menampilkan bantuan |
| `/team create <name> [password]` | Root alias yang sama | Pemain belum punya tim | Buat dan menjadi pemilik; `/team create Penjelajah` |
| `/team join <name> [password]` | Root alias yang sama | Pemain belum punya tim; password benar bila tim terkunci | Masuk; `/team join Penjelajah` |
| `/team leave` | Root alias yang sama | Anggota | Keluar; transfer otomatis jika pemilik, hapus jika kosong |
| `/team disband` | Root alias yang sama | Pemilik tim | Hapus tim dan seluruh keanggotaan; `/team disband` |
| `/team kick <player>` | Root alias yang sama | Pemilik; target anggota online selain diri sendiri | Kick; `/team kick Budi` |
| `/team transfer <player>` | Root alias yang sama | Pemilik; target anggota online selain diri sendiri | Transfer; `/team transfer Budi` |
| `/team password set <password>` | Root alias yang sama | Pemilik | Ganti password satu argumen; `/team password set <password-pilihan-Anda>` |
| `/team password clear` | Root alias yang sama | Pemilik | Hapus password; tim menjadi terbuka untuk join |
| `/team info [name]` | Root alias yang sama | Semua pemain | Tanpa nama: tim sendiri; dengan nama: tim mana pun; `/team info Penjelajah` |
| `/team list` | Root alias yang sama | Semua pemain | Tampilkan semua tim, jumlah anggota dan status terkunci |

`info` menampilkan nama, pemilik, status password (bukan password/hash), dan daftar anggota. Nama offline memakai `Bukkit.getOfflinePlayer(uuid).getName()` sebagai fallback dan bisa tidak tersedia. `kick`/`transfer` memakai `getPlayerExact` dan tidak mendukung target offline. Subcommand/action password diubah ke lowercase; argumen berlebih tidak ditolak dan hanya posisi yang dibutuhkan yang digunakan. Tidak ada bypass operator terhadap pemeriksaan pemilik dalam manager. Sumber: [TeamCommand.onCommand dan handle*](../src/main/java/id/noffteam/command/TeamCommand.java), [TeamManager](../src/main/java/id/noffteam/team/TeamManager.java), [metadata](../src/main/resources/plugin.yml).

Tab completion menawarkan subcommand, nama tim untuk join/info, anggota online selain diri sendiri untuk kick/transfer, serta set/clear untuk password. Saran tidak memeriksa status pemilik, sehingga tampilnya saran bukan izin untuk berhasil menjalankan tindakan.

## Permission

Tidak ada node permission pada `plugin.yml` dan tidak ada `hasPermission` di handler/manager. Semua pemain dapat membuka bantuan/list/info/create/join sesuai kondisi, sedangkan tindakan pemilik dibatasi melalui UUID owner, bukan node atau status OP. Tidak ada default permission, parent/children, wildcard, maupun permission bypass friendly fire yang diimplementasikan.

## Friendly fire

Ketika korban adalah pemain dan penyerang adalah pemain lain dalam tim yang sama, `EntityDamageByEntityEvent` dibatalkan pada prioritas HIGH dengan `ignoreCancelled=true`; penyerang mendapat action bar `You cannot attack your teammate!`. Penyerang dikenali jika damager adalah `Player`, atau `Projectile` dengan shooter `Player`. Serangan ke diri sendiri dilewati. Tidak ada toggle konfigurasi atau command untuk fitur ini.

Jangan menganggap semua bentuk damage terlindungi: TNT, api, lingkungan, mob, dan mekanik lain yang tidak terpetakan ke dua jalur penyerang tersebut tidak ditangani secara khusus. Event yang sudah dibatalkan dilewati, dan plugin lain yang mengubah event kemudian dapat memengaruhi hasil. Tidak ada GUI, scoreboard team vanilla, team chat, item, undangan, atau integrasi placeholder yang ditemukan. Sumber: [FriendlyFireListener.onEntityDamageByEntity/getAttackerPlayer](../src/main/java/id/noffteam/listener/FriendlyFireListener.java).
