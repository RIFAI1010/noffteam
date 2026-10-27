# NoffTeam Plugin — Dokumentasi Fungsi & Alur Kerja

## Ringkasan Plugin

NoffTeam adalah plugin Paper (Minecraft 1.21.1) yang menyediakan **sistem tim berbasis command** dengan fitur utama:

- Pemain bisa membuat, bergabung, dan meninggalkan tim.
- Tim bisa dilindungi dengan **password**.
- Anggota **satu tim tidak bisa saling menyerang** (anti friendly-fire).
- Tim **otomatis terhapus** ketika tidak ada anggota tersisa.

Data tim hanya tersimpan di memori (RAM) — restart server = semua tim hilang.

---

## Model Data

### Objek `Team`

| Field          | Tipe            | Keterangan                                      |
| -------------- | --------------- | ----------------------------------------------- |
| `name`         | `String`        | Nama tim, unik, case-insensitive                |
| `passwordHash` | `String / null` | Hash password (SHA-256). `null` = tanpa password |
| `owner`        | `UUID`          | UUID pemain yang membuat tim (leader)            |
| `members`      | `Set<UUID>`     | Kumpulan UUID semua anggota (termasuk owner)     |

### Pengelola `TeamManager`

| Struktur Internal  | Tipe                    | Fungsi                                  |
| ------------------ | ----------------------- | --------------------------------------- |
| `teamByName`       | `Map<String, Team>`     | Cari tim berdasarkan nama (lower-case)  |
| `playerToTeam`     | `Map<UUID, Team>`       | Cari tim berdasarkan UUID pemain        |

---

## Daftar Command

Semua command diawali `/team` (alias: `/noffteam`).

### Command untuk Semua Pemain

| Command                          | Fungsi                                                        |
| -------------------------------- | ------------------------------------------------------------- |
| `/team create <nama> [password]` | Buat tim baru. Password opsional.                             |
| `/team join <nama> [password]`   | Gabung ke tim yang sudah ada. Masukkan password jika ada.     |
| `/team leave`                    | Keluar dari tim saat ini.                                     |
| `/team info [nama]`              | Lihat info tim sendiri, atau tim lain jika nama diberikan.    |
| `/team list`                     | Tampilkan daftar semua tim yang aktif beserta jumlah anggota. |

### Command Khusus Owner (Leader)

| Command                         | Fungsi                                            |
| -------------------------------- | ------------------------------------------------ |
| `/team disband`                  | Bubarkan tim. Semua anggota dikeluarkan.         |
| `/team kick <player>`            | Keluarkan anggota dari tim.                      |
| `/team transfer <player>`        | Pindahkan kepemilikan tim ke anggota lain.       |
| `/team password set <password>`  | Pasang atau ubah password tim.                   |
| `/team password clear`           | Hapus password tim (jadi terbuka untuk siapa pun)|

---

## Alur Kerja Utama

### 1. Membuat Tim (`/team create`)

```mermaid
flowchart TD
    Start["Pemain ketik /team create NamaTim password123"] --> CekSudahPunyaTim{Pemain sudah punya tim?}
    CekSudahPunyaTim -->|Ya| Tolak1["Pesan: Kamu sudah punya tim"]
    CekSudahPunyaTim -->|Tidak| CekNama{Nama tim sudah dipakai?}
    CekNama -->|Ya| Tolak2["Pesan: Nama tim sudah dipakai"]
    CekNama -->|Tidak| BuatTim["Buat objek Team baru"]
    BuatTim --> SetOwner["Set pemain sebagai owner + member"]
    SetOwner --> SetPassword{Password diberikan?}
    SetPassword -->|Ya| HashPassword["Hash password dengan SHA-256 dan simpan"]
    SetPassword -->|Tidak| TanpaPassword["passwordHash = null"]
    HashPassword --> Selesai["Pesan: Tim berhasil dibuat!"]
    TanpaPassword --> Selesai
```

### 2. Bergabung ke Tim (`/team join`)

```mermaid
flowchart TD
    Start["Pemain ketik /team join NamaTim password123"] --> CekSudahPunyaTim{Pemain sudah punya tim?}
    CekSudahPunyaTim -->|Ya| Tolak1["Pesan: Kamu sudah punya tim, leave dulu"]
    CekSudahPunyaTim -->|Tidak| CekTimAda{Tim ditemukan?}
    CekTimAda -->|Tidak| Tolak2["Pesan: Tim tidak ditemukan"]
    CekTimAda -->|Ya| CekPassword{Tim punya password?}
    CekPassword -->|Tidak| Gabung["Tambahkan pemain ke members"]
    CekPassword -->|Ya| CocokkanPassword{Password cocok?}
    CocokkanPassword -->|Tidak| Tolak3["Pesan: Password salah"]
    CocokkanPassword -->|Ya| Gabung
    Gabung --> Notif["Broadcast ke anggota tim: Player bergabung!"]
```

### 3. Meninggalkan Tim (`/team leave`)

```mermaid
flowchart TD
    Start["Pemain ketik /team leave"] --> CekPunyaTim{Pemain punya tim?}
    CekPunyaTim -->|Tidak| Tolak["Pesan: Kamu tidak punya tim"]
    CekPunyaTim -->|Ya| HapusDariMembers["Hapus pemain dari members"]
    HapusDariMembers --> CekKosong{Members kosong?}
    CekKosong -->|Ya| HapusTim["Hapus tim dari sistem"]
    CekKosong -->|Tidak| CekOwner{Pemain adalah owner?}
    CekOwner -->|Tidak| Selesai["Pesan: Kamu keluar dari tim"]
    CekOwner -->|Ya| TransferOtomatis["Ownership dipindahkan ke anggota pertama yang tersisa"]
    TransferOtomatis --> Selesai
```

### 4. Pemain Disconnect (Quit Server)

```mermaid
flowchart TD
    Start["Pemain disconnect dari server"] --> CekPunyaTim{Pemain punya tim?}
    CekPunyaTim -->|Tidak| Selesai["Tidak ada aksi"]
    CekPunyaTim -->|Ya| HapusDariMembers["Hapus pemain dari members"]
    HapusDariMembers --> CekKosong{Members kosong?}
    CekKosong -->|Ya| HapusTim["Hapus tim dari sistem - tim hilang"]
    CekKosong -->|Tidak| CekOwner{Pemain adalah owner?}
    CekOwner -->|Tidak| Selesai2["Tim tetap ada"]
    CekOwner -->|Ya| TransferOtomatis["Ownership dipindahkan ke anggota tersisa"]
    TransferOtomatis --> Selesai2
```

### 5. Anti Friendly-Fire (Inti Plugin)

```mermaid
flowchart TD
    Event["EntityDamageByEntityEvent terjadi"] --> CekVictim{Victim adalah Player?}
    CekVictim -->|Tidak| Lewat["Biarkan damage terjadi"]
    CekVictim -->|Ya| IdentifikasiAttacker["Identifikasi attacker"]
    IdentifikasiAttacker --> TipeAttacker{Tipe attacker?}
    TipeAttacker -->|Player langsung| DapatAttacker["attacker = Player"]
    TipeAttacker -->|Projectile| CekShooter{Shooter adalah Player?}
    TipeAttacker -->|Bukan keduanya| Lewat
    CekShooter -->|Tidak| Lewat
    CekShooter -->|Ya| DapatShooter["attacker = Shooter Player"]
    DapatAttacker --> CekSamaTim{Attacker dan Victim satu tim?}
    DapatShooter --> CekSamaTim
    CekSamaTim -->|Tidak| Lewat
    CekSamaTim -->|Ya| Cancel["CANCEL event - damage dibatalkan"]
    Cancel --> PesanOptional["Opsional: Pesan ke attacker - Tidak bisa menyerang rekan tim!"]
```

### 6. Disband Tim (`/team disband`)

```mermaid
flowchart TD
    Start["Owner ketik /team disband"] --> CekOwner{Pengirim adalah owner?}
    CekOwner -->|Tidak| Tolak["Pesan: Hanya owner yang bisa membubarkan tim"]
    CekOwner -->|Ya| BroadcastSemua["Kirim pesan ke semua anggota: Tim dibubarkan"]
    BroadcastSemua --> HapusSemua["Hapus semua anggota dari playerToTeam"]
    HapusSemua --> HapusTim["Hapus tim dari teamByName"]
    HapusTim --> Selesai["Pesan: Tim berhasil dibubarkan"]
```

### 7. Kick Anggota (`/team kick`)

```mermaid
flowchart TD
    Start["Owner ketik /team kick PlayerName"] --> CekOwner{Pengirim adalah owner?}
    CekOwner -->|Tidak| Tolak["Pesan: Hanya owner yang bisa kick"]
    CekOwner -->|Ya| CekTarget{Target ada di tim?}
    CekTarget -->|Tidak| Tolak2["Pesan: Pemain bukan anggota tim kamu"]
    CekTarget -->|Ya| CekDiriSendiri{Kick diri sendiri?}
    CekDiriSendiri -->|Ya| Tolak3["Pesan: Tidak bisa kick diri sendiri, gunakan /team leave"]
    CekDiriSendiri -->|Tidak| HapusTarget["Hapus target dari members + playerToTeam"]
    HapusTarget --> NotifTarget["Pesan ke target: Kamu dikeluarkan dari tim"]
    NotifTarget --> NotifTim["Broadcast ke tim: PlayerName telah dikeluarkan"]
```

### 8. Transfer Ownership (`/team transfer`)

```mermaid
flowchart TD
    Start["Owner ketik /team transfer PlayerName"] --> CekOwner{Pengirim adalah owner?}
    CekOwner -->|Tidak| Tolak["Pesan: Hanya owner yang bisa transfer"]
    CekOwner -->|Ya| CekTarget{Target ada di tim?}
    CekTarget -->|Tidak| Tolak2["Pesan: Pemain bukan anggota tim kamu"]
    CekTarget -->|Ya| CekDiriSendiri{Transfer ke diri sendiri?}
    CekDiriSendiri -->|Ya| Tolak3["Pesan: Kamu sudah menjadi owner"]
    CekDiriSendiri -->|Tidak| GantiOwner["Set target sebagai owner baru"]
    GantiOwner --> NotifSemua["Broadcast: PlayerName sekarang owner tim"]
```

### 9. Atur Password (`/team password`)

```mermaid
flowchart TD
    Start["Owner ketik /team password ..."] --> CekOwner{Pengirim adalah owner?}
    CekOwner -->|Tidak| Tolak["Pesan: Hanya owner yang bisa atur password"]
    CekOwner -->|Ya| SubCommand{Subcommand?}
    SubCommand -->|set| HashBaru["Hash password baru dengan SHA-256"]
    SubCommand -->|clear| HapusPassword["Set passwordHash = null"]
    SubCommand -->|lainnya| HelpMsg["Pesan: Gunakan /team password set atau /team password clear"]
    HashBaru --> Selesai["Pesan: Password tim berhasil diubah"]
    HapusPassword --> Selesai2["Pesan: Password tim dihapus, tim sekarang terbuka"]
```

---

## Skenario Penggunaan (Contoh Gameplay)

### Skenario 1: Bermain Bersama Teman

```
[Alex]  /team create Warriors secret123
        -> Tim "Warriors" berhasil dibuat! (dengan password)

[Steve] /team join Warriors secret123
        -> Kamu bergabung ke tim "Warriors"!
        -> [Notif ke Alex]: Steve bergabung ke tim!

[Alex memukul Steve dengan pedang]
        -> Damage dibatalkan
        -> [Pesan ke Alex]: Tidak bisa menyerang rekan tim!

[Alex]  /team info
        -> Tim: Warriors
        -> Owner: Alex
        -> Anggota: Alex, Steve (2 orang)
        -> Password: Ada
```

### Skenario 2: Tim Kosong Otomatis Terhapus

```
[Alex]  /team create Solo
        -> Tim "Solo" berhasil dibuat!

[Alex]  /team leave
        -> Kamu keluar dari tim "Solo"
        -> Tim "Solo" dihapus karena tidak ada anggota

[Steve] /team join Solo
        -> Tim "Solo" tidak ditemukan!
```

### Skenario 3: Owner Keluar, Ownership Pindah

```
[Alex]  /team create Legends        (Alex = owner)
[Steve] /team join Legends
[Notch] /team join Legends

[Alex]  /team leave
        -> Kamu keluar dari tim "Legends"
        -> Ownership dipindahkan ke Steve
        -> [Notif ke Steve]: Kamu sekarang owner tim "Legends"!
```

### Skenario 4: Password Salah

```
[Alex]  /team create Secret rahasia456
        -> Tim "Secret" berhasil dibuat! (dengan password)

[Steve] /team join Secret passwordsalah
        -> Password salah.

[Steve] /team join Secret rahasia456
        -> Kamu bergabung ke tim "Secret"!
```

### Skenario 5: Kick Anggota

```
[Alex]  /team create MyTeam          (Alex = owner)
[Steve] /team join MyTeam
[Notch] /team join MyTeam

[Alex]  /team kick Steve
        -> [Pesan ke Steve]: Kamu dikeluarkan dari tim "MyTeam"
        -> [Broadcast tim]: Steve telah dikeluarkan dari tim

[Steve] /team info
        -> Kamu tidak memiliki tim.
```

### Skenario 6: Anti Friendly-Fire dengan Panah

```
[Alex dan Steve satu tim "Archers"]

[Alex menembak panah ke Steve]
        -> Damage dibatalkan
        -> [Pesan ke Alex]: Tidak bisa menyerang rekan tim!

[Alex menembak panah ke Notch (bukan satu tim)]
        -> Damage normal terjadi
```

### Skenario 7: Disband Tim

```
[Alex]  /team create TempTeam        (Alex = owner)
[Steve] /team join TempTeam
[Notch] /team join TempTeam

[Steve] /team disband
        -> Hanya owner tim yang bisa membubarkan tim.

[Alex]  /team disband
        -> [Pesan ke Steve]: Tim "TempTeam" telah dibubarkan!
        -> [Pesan ke Notch]: Tim "TempTeam" telah dibubarkan!
        -> Tim "TempTeam" berhasil dibubarkan.

[Steve] /team info
        -> Kamu tidak memiliki tim.
```

### Skenario 8: Transfer Ownership

```
[Alex]  /team create Royals          (Alex = owner)
[Steve] /team join Royals

[Alex]  /team transfer Steve
        -> Ownership tim "Royals" dipindahkan ke Steve
        -> [Notif ke Steve]: Kamu sekarang owner tim "Royals"!

[Steve] /team kick Alex
        -> [Pesan ke Alex]: Kamu dikeluarkan dari tim "Royals"
```

---

## Tabel Validasi & Pesan Error

| Situasi                                   | Pesan Error                                          |
| ----------------------------------------- | ---------------------------------------------------- |
| Buat tim tapi sudah punya tim             | "Kamu sudah memiliki tim. Gunakan /team leave dulu." |
| Buat tim dengan nama yang sudah ada       | "Tim dengan nama itu sudah ada."                     |
| Join tim tapi sudah punya tim             | "Kamu sudah memiliki tim. Gunakan /team leave dulu." |
| Join tim yang tidak ada                   | "Tim tidak ditemukan."                               |
| Join tim tapi password salah              | "Password salah."                                    |
| Leave tapi tidak punya tim                | "Kamu tidak memiliki tim."                           |
| Kick/disband/transfer tapi bukan owner    | "Hanya owner tim yang bisa melakukan ini."           |
| Kick pemain yang tidak ada di tim         | "Pemain tersebut bukan anggota tim kamu."            |
| Kick diri sendiri                         | "Tidak bisa kick diri sendiri. Gunakan /team leave." |
| Transfer ke diri sendiri                  | "Kamu sudah menjadi owner."                          |
| Transfer ke pemain di luar tim            | "Pemain tersebut bukan anggota tim kamu."            |
| Nama tim mengandung spasi/karakter aneh   | "Nama tim hanya boleh huruf, angka, dan underscore." |
| Command tanpa argumen yang dibutuhkan     | "Penggunaan: /team create <nama> [password]"         |
| Console (bukan player) menjalankan command| "Command ini hanya bisa dijalankan oleh pemain."     |

---

## Cakupan Anti Friendly-Fire (v1)

| Tipe Serangan              | Dilindungi? | Keterangan                              |
| -------------------------- | ----------- | --------------------------------------- |
| Melee (pedang, tangan)     | Ya          | Player langsung ke Player               |
| Panah (bow / crossbow)     | Ya          | Projectile, shooter diidentifikasi      |
| Trident (lempar)           | Ya          | Projectile, shooter diidentifikasi      |
| Snowball / Egg             | Ya          | Projectile, shooter diidentifikasi      |
| TNT yang dinyalakan player | Tidak (v2)  | Ownership TNT sulit dilacak             |
| Creeper yang dipancing     | Tidak       | Bukan damage dari player                |
| Splash Potion negatif      | Tidak (v2)  | Bisa ditambahkan di versi berikutnya    |
| Wolf/pet milik player      | Tidak (v2)  | Bisa ditambahkan di versi berikutnya    |

---

## Ringkasan Aturan Bisnis

1. Satu pemain hanya bisa berada di **satu tim** pada satu waktu.
2. Nama tim bersifat **unik** dan **case-insensitive** ("Warriors" = "warriors").
3. Pembuat tim otomatis menjadi **owner**.
4. Owner punya hak eksklusif: `disband`, `kick`, `transfer`, `password`.
5. Jika owner keluar (leave/quit), ownership **otomatis dipindahkan** ke anggota tersisa.
6. Jika anggota terakhir keluar, tim **otomatis dihapus**.
7. Password disimpan sebagai **hash SHA-256** (tidak plain text di memori).
8. Anti friendly-fire aktif untuk **serangan langsung + projectile** antar anggota satu tim.

---

## Arsitektur Kelas (Overview)

```mermaid
classDiagram
    class NoffTeamPlugin {
        -TeamManager teamManager
        +onEnable()
        +onDisable()
    }

    class TeamManager {
        -Map teamByName
        -Map playerToTeam
        +createTeam(name, owner, password)
        +joinTeam(player, name, password)
        +leaveTeam(player)
        +disbandTeam(team)
        +kickPlayer(owner, target)
        +transferOwnership(owner, target)
        +setPassword(team, password)
        +clearPassword(team)
        +getTeamOfPlayer(player) Team
        +getTeamByName(name) Team
        +getAllTeams() Collection
        +handlePlayerQuit(player)
    }

    class Team {
        -String name
        -String passwordHash
        -UUID owner
        -Set members
        +getName() String
        +getOwner() UUID
        +setOwner(uuid)
        +getMembers() Set
        +addMember(uuid)
        +removeMember(uuid)
        +isEmpty() boolean
        +hasPassword() boolean
        +checkPassword(input) boolean
        +setPassword(hash)
        +clearPassword()
    }

    class TeamCommand {
        -TeamManager teamManager
        +onCommand(sender, command, label, args) boolean
        +onTabComplete(sender, command, label, args) List
        -handleCreate(player, args)
        -handleJoin(player, args)
        -handleLeave(player)
        -handleDisband(player)
        -handleKick(player, args)
        -handleTransfer(player, args)
        -handlePassword(player, args)
        -handleInfo(player, args)
        -handleList(player)
    }

    class FriendlyFireListener {
        -TeamManager teamManager
        +onEntityDamageByEntity(event)
        +onPlayerQuit(event)
    }

    NoffTeamPlugin --> TeamManager : memiliki
    NoffTeamPlugin --> TeamCommand : mendaftarkan
    NoffTeamPlugin --> FriendlyFireListener : mendaftarkan
    TeamCommand --> TeamManager : menggunakan
    FriendlyFireListener --> TeamManager : menggunakan
    TeamManager --> Team : mengelola banyak
```

---

## Struktur File Project

```
noffteam/
├── build.gradle.kts                 # Konfigurasi Gradle + Paper API dependency
├── settings.gradle.kts              # Nama project Gradle
├── gradle/
│   └── wrapper/                     # Gradle wrapper (auto-generated)
├── src/
│   └── main/
│       ├── java/
│       │   └── id/
│       │       └── noffteam/
│       │           ├── NoffTeamPlugin.java         # Main plugin class
│       │           ├── team/
│       │           │   ├── Team.java               # Model data tim
│       │           │   └── TeamManager.java        # Logika bisnis tim
│       │           ├── command/
│       │           │   └── TeamCommand.java        # Handler command /team
│       │           └── listener/
│       │               └── FriendlyFireListener.java # Anti friendly-fire + quit handler
│       └── resources/
│           └── plugin.yml                          # Metadata plugin untuk Paper
└── docs/
    └── PLUGIN_DOCUMENTATION.md      # File dokumentasi ini
```
