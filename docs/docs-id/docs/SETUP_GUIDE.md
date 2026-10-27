# Panduan Lengkap: Dari Nol Sampai Plugin Siap Pakai

> Panduan ini ditulis untuk pemula yang **belum pernah** membuat plugin Minecraft.
> Ikuti setiap tahap secara berurutan.

---

## Daftar Isi

- [Fase 0 — Persiapan Software](#fase-0--persiapan-software)
- [Fase 1 — Setup Project Plugin](#fase-1--setup-project-plugin)
- [Fase 2 — Perancangan & Penulisan Kode (Cursor AI)](#fase-2--perancangan--penulisan-kode-cursor-ai)
- [Fase 3 — Build Plugin (JAR)](#fase-3--build-plugin-jar)
- [Fase 4 — Setup Server Paper Lokal](#fase-4--setup-server-paper-lokal)
- [Fase 5 — Testing & Debug](#fase-5--testing--debug)
- [Fase 6 — Plugin Siap Digunakan](#fase-6--plugin-siap-digunakan)
- [Ringkasan Alur Fase](#ringkasan-alur-fase)

---

## Fase 0 — Persiapan Software

**Tujuan:** Install semua software yang dibutuhkan sebelum mulai coding.

### 0.1 Install JDK 21 (Java Development Kit)

Plugin Paper ditulis dalam bahasa Java. JDK adalah compiler + runtime Java.

| Item              | Detail                                                              |
| ----------------- | ------------------------------------------------------------------- |
| Yang diinstall    | Eclipse Temurin JDK 21 (gratis, open-source)                        |
| Download dari     | https://adoptium.net/temurin/releases/?version=21                   |
| Pilih             | Windows x64 → `.msi` installer                                      |
| Saat install      | **Centang** opsi "Set JAVA_HOME variable" dan "Add to PATH"         |

**Verifikasi setelah install:**

Buka PowerShell / Command Prompt, ketik:

```
java -version
```

Harus muncul sesuatu seperti:

```
openjdk version "21.x.x" ...
```

Jika muncul versi lain atau error, restart komputer lalu coba lagi.

---

### 0.2 Install Cursor (IDE Text Editor AI)

Kamu sudah menggunakan Cursor — jadi langkah ini sudah selesai.

| Item              | Detail                                                  |
| ----------------- | ------------------------------------------------------- |
| Apa itu Cursor    | IDE berbasis VS Code dengan AI bawaan (Claude, dll)     |
| Kegunaan utama    | Menulis kode plugin dengan bantuan AI                   |
| Download          | https://cursor.com (jika belum punya)                   |

**Extension yang perlu diinstall di Cursor:**

Buka Cursor → klik ikon Extensions (sidebar kiri, ikon kotak-kotak) → cari dan install:

| Extension                        | Fungsi                                      |
| -------------------------------- | ------------------------------------------- |
| **Extension Pack for Java**      | Autocomplete, syntax highlight, error check |
| **Gradle for Java**              | Menjalankan build Gradle dari dalam IDE     |

Cara install:
1. Klik ikon Extensions di sidebar kiri (atau tekan `Ctrl+Shift+X`)
2. Ketik "Extension Pack for Java" di kotak pencarian
3. Klik **Install**
4. Ulangi untuk "Gradle for Java"

---

### 0.3 Install Gradle (Build Tool) — Opsional

Gradle adalah tool untuk mengunduh dependency (Paper API) dan membangun plugin jadi file `.jar`.

**Kamu TIDAK perlu install Gradle secara manual.** Project kita akan menyertakan **Gradle Wrapper** (`gradlew.bat`) yang otomatis mengunduh Gradle versi yang tepat. Cukup pastikan JDK 21 sudah terinstall.

---

## Fase 1 — Setup Project Plugin

**Tujuan:** Membuat struktur folder project dan konfigurasi Gradle agar siap coding.

> **Fase ini bisa dilakukan sepenuhnya di Cursor** dengan bantuan AI.
> Kamu cukup minta AI untuk generate file-file konfigurasi.

### 1.1 Buat Folder Project

Kamu sudah punya folder workspace: `E:\Mnew\minecraft plugin\noffteam`

### 1.2 File yang Harus Dibuat

Berikut file-file konfigurasi yang perlu ada sebelum mulai coding:

```
noffteam/
├── build.gradle.kts          ← Konfigurasi build + dependency Paper API
├── settings.gradle.kts       ← Nama project
└── src/
    └── main/
        ├── java/
        │   └── id/
        │       └── noffteam/  ← Package utama (kosong dulu, diisi di Fase 2)
        └── resources/
            └── plugin.yml     ← Metadata plugin (nama, versi, command)
```

**Penjelasan setiap file:**

| File                   | Isi / Fungsi                                                            |
| ---------------------- | ----------------------------------------------------------------------- |
| `settings.gradle.kts`  | Satu baris: nama project Gradle                                        |
| `build.gradle.kts`     | Deklarasi dependency Paper API, versi Java, cara build                 |
| `plugin.yml`           | Deskripsi plugin untuk Paper: nama, class utama, versi, daftar command |

### 1.3 Generate Gradle Wrapper

Setelah file konfigurasi dibuat, jalankan satu kali di terminal Cursor:

```
# Di folder noffteam/
gradle wrapper --gradle-version 8.5
```

> Jika kamu belum punya `gradle` terinstall, kamu bisa install via:
> - Download dari https://gradle.org/releases/ lalu extract dan tambahkan ke PATH, **ATAU**
> - Minta AI di Cursor untuk generate file wrapper secara langsung (lebih mudah).

Setelah Gradle Wrapper ter-generate, akan muncul:

```
noffteam/
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
├── gradlew          ← Script untuk Linux/Mac
├── gradlew.bat      ← Script untuk Windows  ← INI YANG KAMU PAKAI
├── build.gradle.kts
├── settings.gradle.kts
└── src/ ...
```

### 1.4 Verifikasi Setup

Buka terminal di Cursor (`` Ctrl+` ``) lalu jalankan:

```
.\gradlew.bat build
```

Jika berhasil (walau belum ada kode), akan muncul:

```
BUILD SUCCESSFUL
```

Jika error, kemungkinan besar:
- JDK belum terinstall atau belum di PATH → kembali ke Fase 0.1
- File konfigurasi Gradle ada typo → minta AI periksa

---

## Fase 2 — Perancangan & Penulisan Kode (Cursor AI)

**Tujuan:** Menulis semua kode Java plugin menggunakan Cursor AI.

> ### DI FASE INI KAMU FOKUS MENGGUNAKAN CURSOR AI
>
> Ini adalah fase utama di mana kamu bekerja bersama AI. Kamu **tidak perlu**
> menghafal API Paper atau syntax Java. Cukup jelaskan apa yang kamu mau,
> dan AI akan menuliskan kodenya.

### Cara Kerja di Fase Ini

```
┌─────────────────────────────────────────────────────────────┐
│                    ALUR KERJA DI CURSOR                     │
│                                                             │
│  1. Buka file yang ingin dibuat/diedit                      │
│  2. Tekan Ctrl+I (Inline Edit) atau buka Chat (Ctrl+L)      │
│  3. Jelaskan dalam bahasa Indonesia apa yang kamu mau       │
│  4. AI tulis kodenya → kamu review → Accept/Reject          │
│  5. Ulangi sampai semua file selesai                        │
│                                                             │
│  Mode yang tersedia:                                        │
│  • Ask Mode    → tanya jawab, minta penjelasan              │
│  • Agent Mode  → AI langsung buat/edit file untuk kamu      │
│                                                             │
│  TIPS: Gunakan Agent Mode untuk fase ini agar AI bisa       │
│        langsung membuat semua file kode sekaligus.          │
└─────────────────────────────────────────────────────────────┘
```

### 2.1 File Kode yang Perlu Dibuat

Buat file-file ini satu per satu (atau minta AI buat sekaligus di Agent Mode):

| No | File                                  | Fungsi                                           |
| -- | ------------------------------------- | ------------------------------------------------ |
| 1  | `src/.../NoffTeamPlugin.java`         | Class utama plugin, titik masuk ke server Paper   |
| 2  | `src/.../team/Team.java`              | Model data tim (nama, owner, members, password)   |
| 3  | `src/.../team/TeamManager.java`       | Logika bisnis (create/join/leave/kick/dll)        |
| 4  | `src/.../command/TeamCommand.java`    | Handler semua command `/team ...`                 |
| 5  | `src/.../listener/FriendlyFireListener.java` | Anti friendly-fire + handle player quit    |

> Path lengkap: `src/main/java/id/noffteam/` lalu sub-folder sesuai tabel.

### 2.2 Urutan Pembuatan yang Disarankan

```mermaid
flowchart TD
    A["1. Team.java\n(Model data)"] --> B["2. TeamManager.java\n(Logika bisnis)"]
    B --> C["3. TeamCommand.java\n(Handler command)"]
    B --> D["4. FriendlyFireListener.java\n(Anti friendly-fire)"]
    C --> E["5. NoffTeamPlugin.java\n(Hubungkan semuanya)"]
    D --> E
```

**Kenapa urutan ini?**
- `Team.java` adalah fondasi data — harus ada dulu.
- `TeamManager.java` menggunakan `Team` — butuh `Team.java`.
- `TeamCommand` dan `FriendlyFireListener` menggunakan `TeamManager`.
- `NoffTeamPlugin` menghubungkan semuanya dan mendaftarkan ke server Paper.

### 2.3 Contoh Cara Minta AI di Cursor

Berikut contoh prompt yang bisa kamu berikan ke AI di setiap file:

**Untuk `Team.java`:**
> "Buatkan class Team.java untuk model data tim. Fields: name (String), passwordHash (String nullable), owner (UUID), members (Set UUID). Tambahkan method untuk add/remove member, cek password dengan SHA-256, dan cek apakah tim kosong."

**Untuk `TeamManager.java`:**
> "Buatkan TeamManager.java yang mengelola semua tim. Harus bisa: createTeam, joinTeam (cek password), leaveTeam, disbandTeam, kickPlayer, transferOwnership. Jika tim kosong setelah leave/kick, otomatis hapus tim."

**Untuk `TeamCommand.java`:**
> "Buatkan TeamCommand.java yang handle command /team dengan subcommand: create, join, leave, disband, kick, transfer, password set/clear, info, list. Tampilkan pesan error yang jelas dalam bahasa Indonesia."

**Untuk `FriendlyFireListener.java`:**
> "Buatkan listener yang cancel EntityDamageByEntityEvent jika attacker dan victim satu tim. Handle juga Projectile (panah, trident). Tambahkan handler PlayerQuitEvent untuk auto-leave dan auto-delete tim kosong."

**Untuk `NoffTeamPlugin.java`:**
> "Buatkan main class plugin yang extends JavaPlugin. Di onEnable: buat TeamManager, daftarkan TeamCommand sebagai executor command 'team', daftarkan FriendlyFireListener."

### 2.4 Review Kode

Setelah AI menuliskan kode:

1. **Baca sekilas** — apakah logikanya masuk akal?
2. **Cek error merah** — Cursor menandai error syntax/import secara otomatis.
3. **Tanya AI jika bingung** — "Jelaskan apa yang dilakukan method ini"
4. **Minta perbaikan** — "Tambahkan pesan ke attacker saat friendly fire di-cancel"

> Kamu tidak perlu paham 100% syntax Java di tahap ini. Yang penting
> logika dan alur kerjanya sesuai dokumentasi (`PLUGIN_DOCUMENTATION.md`).

---

## Fase 3 — Build Plugin (JAR)

**Tujuan:** Compile semua kode Java menjadi file `.jar` yang bisa dipakai di server.

### 3.1 Jalankan Build

Buka terminal di Cursor (`` Ctrl+` ``), pastikan kamu di folder `noffteam/`, lalu:

```
.\gradlew.bat build
```

### 3.2 Kemungkinan Hasil

| Hasil              | Artinya                                           | Yang harus dilakukan                  |
| ------------------ | ------------------------------------------------- | ------------------------------------- |
| `BUILD SUCCESSFUL` | Kode berhasil di-compile, JAR sudah jadi          | Lanjut ke Fase 4                      |
| `BUILD FAILED`     | Ada error di kode                                 | Baca pesan error, minta AI perbaiki   |

### 3.3 Lokasi File JAR

Jika build berhasil, file JAR ada di:

```
noffteam/build/libs/noffteam-1.0.0.jar
```

File ini yang akan kamu copy ke server Paper.

### 3.4 Jika Build Gagal

Contoh error umum dan solusinya:

| Error                                    | Penyebab                           | Solusi                                 |
| ---------------------------------------- | ---------------------------------- | -------------------------------------- |
| `cannot find symbol`                     | Import kurang atau typo nama class | Minta AI cek dan tambahkan import     |
| `package does not exist`                 | Dependency Paper API belum benar   | Cek `build.gradle.kts`                |
| `incompatible types`                     | Tipe data tidak cocok              | Copy pesan error, tanya AI            |
| `java.lang.UnsupportedClassVersionError` | Versi Java salah                   | Pastikan JDK 21 yang aktif            |

**Tips:** Copy-paste seluruh pesan error ke chat Cursor AI, dia akan langsung tahu cara memperbaikinya.

---

## Fase 4 — Setup Server Paper Lokal

**Tujuan:** Jalankan server Minecraft Paper di komputermu untuk menguji plugin.

### 4.1 Download Paper Server

| Item          | Detail                                                 |
| ------------- | ------------------------------------------------------ |
| Download dari | https://papermc.io/downloads/paper                     |
| Pilih versi   | Minecraft **1.21.1** → download build terbaru          |
| File yang     | `paper-1.21.1-xxx.jar` (xxx = nomor build)             |
| didapat       |                                                        |

### 4.2 Buat Folder Server

Buat folder terpisah untuk server (jangan campur dengan folder plugin project):

```
E:\Mnew\minecraft server\
├── paper-1.21.1-xxx.jar
```

### 4.3 Jalankan Server Pertama Kali

Buka PowerShell di folder server, jalankan:

```
java -jar paper-1.21.1-xxx.jar --nogui
```

Server akan berhenti dan minta kamu menyetujui EULA:

1. Buka file `eula.txt` yang baru muncul
2. Ubah `eula=false` menjadi `eula=true`
3. Simpan
4. Jalankan lagi:

```
java -jar paper-1.21.1-xxx.jar --nogui
```

Tunggu sampai muncul:

```
Done (xx.xxxs)! For help, type "help"
```

Server sudah berjalan. Ketik `stop` di console untuk menghentikan server.

### 4.4 Konfigurasi Server untuk Testing

Edit `server.properties`:

```properties
online-mode=false
gamemode=survival
difficulty=normal
max-players=5
```

> `online-mode=false` memungkinkan kamu join tanpa akun Minecraft premium
> (hanya untuk testing lokal, jangan dipakai di server publik).

### 4.5 Pasang Plugin

1. Pastikan server dalam keadaan **mati** (ketik `stop` di console server)
2. Copy file JAR hasil build:

```
COPY DARI:  E:\Mnew\minecraft plugin\noffteam\build\libs\noffteam-1.0.0.jar
COPY KE:    E:\Mnew\minecraft server\plugins\noffteam-1.0.0.jar
```

3. Jalankan server lagi:

```
java -jar paper-1.21.1-xxx.jar --nogui
```

4. Perhatikan console, harus muncul sesuatu seperti:

```
[NoffTeam] Loading NoffTeam v1.0.0
[NoffTeam] Enabling NoffTeam v1.0.0
[NoffTeam] NoffTeam plugin aktif!
```

Jika muncul error merah → copy pesan error → paste ke Cursor AI → minta perbaikan → build ulang → copy JAR lagi → jalankan server lagi.

---

## Fase 5 — Testing & Debug

**Tujuan:** Uji semua fitur plugin di dalam game.

### 5.1 Cara Join Server Lokal

1. Buka Minecraft Java Edition
2. Multiplayer → Add Server
3. Server Address: `localhost`
4. Join

### 5.2 Testing dengan Dua Pemain

Untuk menguji friendly-fire, kamu butuh **dua pemain** di server yang sama.

**Opsi A — Dua akun Minecraft:**
- Buka dua instance Minecraft dengan akun berbeda
- Keduanya join ke `localhost`

**Opsi B — Satu akun + server offline mode:**
- Jalankan server dengan `online-mode=false`
- Buka Minecraft → join dengan akun apapun
- Buka Minecraft versi cracked/TLauncher di komputer lain atau VM → join dengan nama berbeda

### 5.3 Checklist Testing

Uji setiap fitur dan centang:

```
[ ] /team create TestTeam password123     → Tim berhasil dibuat
[ ] /team list                            → TestTeam muncul di daftar
[ ] /team info                            → Info tim tampil benar

(Pemain kedua)
[ ] /team join TestTeam passwordsalah     → Pesan "Password salah"
[ ] /team join TestTeam password123       → Berhasil join

(Kedua pemain satu tim)
[ ] Pemain 1 pukul Pemain 2              → Damage TIDAK terjadi
[ ] Pemain 1 panah Pemain 2              → Damage TIDAK terjadi

[ ] /team kick NamaPemain2               → Pemain 2 dikeluarkan
[ ] Pemain 1 pukul Pemain 2              → Damage TERJADI (sudah beda tim)

[ ] /team leave (semua anggota)          → Tim otomatis terhapus
[ ] /team list                            → Tim tidak ada lagi

[ ] /team disband                         → Tim bubar, semua anggota keluar
[ ] /team transfer NamaPemain             → Ownership berpindah
[ ] /team password set newpass            → Password berubah
[ ] /team password clear                  → Password dihapus
```

### 5.4 Jika Ada Bug

Alur debug:

```mermaid
flowchart TD
    Bug["Menemukan bug/error"] --> CekConsole{Cek console server}
    CekConsole -->|Ada error merah| CopyError["Copy pesan error"]
    CekConsole -->|Tidak ada error| Jelaskan["Jelaskan perilaku salahnya"]
    CopyError --> TanyaAI["Paste ke Cursor AI, minta perbaikan"]
    Jelaskan --> TanyaAI
    TanyaAI --> EditKode["AI perbaiki kode"]
    EditKode --> BuildUlang[".\gradlew.bat build"]
    BuildUlang --> CopyJAR["Copy JAR baru ke plugins/"]
    CopyJAR --> RestartServer["Restart server"]
    RestartServer --> TestLagi["Test fitur yang bermasalah"]
```

---

## Fase 6 — Plugin Siap Digunakan

**Tujuan:** Finalisasi plugin untuk dipakai di server sesungguhnya.

### 6.1 Checklist Kesiapan

```
[ ] Semua command berfungsi sesuai dokumentasi
[ ] Friendly-fire antar anggota tim ter-block
[ ] Tim otomatis terhapus saat kosong
[ ] Tidak ada error di console server
[ ] Pesan-pesan ke pemain jelas dan informatif
[ ] Edge case tertangani (password salah, nama duplikat, dll)
```

### 6.2 Deploy ke Server Asli

1. Build final:
   ```
   .\gradlew.bat build
   ```
2. Copy `build/libs/noffteam-1.0.0.jar` ke folder `plugins/` server production
3. Restart server
4. Verifikasi plugin ter-load di console

### 6.3 Catatan untuk Server Production

- Set `online-mode=true` di `server.properties` (keamanan)
- Ingat: data tim di memori saja — restart server = tim hilang
- Jika nanti ingin data tim tersimpan permanen, bisa dikembangkan ke v2 (simpan ke file YAML/JSON)

---

## Ringkasan Alur Fase

```mermaid
flowchart TD
    Fase0["FASE 0\nInstall JDK 21\nInstall Cursor + Extensions"] --> Fase1
    Fase1["FASE 1\nSetup Project Gradle\nbuild.gradle.kts + plugin.yml\nGenerate Gradle Wrapper"] --> Fase2
    Fase2["FASE 2 - FOKUS DI SINI\nTulis Kode dengan Cursor AI\nTeam, TeamManager\nTeamCommand, FriendlyFireListener\nNoffTeamPlugin"] --> Fase3
    Fase3["FASE 3\nBuild JAR\ngradlew.bat build"] --> CekBuild{Build sukses?}
    CekBuild -->|Tidak| FixError["Fix error dengan Cursor AI"] --> Fase3
    CekBuild -->|Ya| Fase4
    Fase4["FASE 4\nSetup Server Paper Lokal\nCopy JAR ke plugins/\nJalankan server"] --> Fase5
    Fase5["FASE 5\nTesting semua fitur\ndi dalam game"] --> CekBug{Ada bug?}
    CekBug -->|Ya| FixBug["Debug dengan Cursor AI"] --> Fase3
    CekBug -->|Tidak| Fase6
    Fase6["FASE 6\nPlugin Siap!\nDeploy ke server production"]
```

### Kapan Menggunakan Cursor AI?

| Fase   | Peran Kamu                            | Peran Cursor AI                                     |
| ------ | ------------------------------------- | ---------------------------------------------------- |
| Fase 0 | Download & install software           | —                                                    |
| Fase 1 | Buka folder project                   | **Generate semua file konfigurasi** (Gradle, yml)    |
| Fase 2 | Jelaskan fitur yang diinginkan        | **Tulis semua kode Java** sesuai permintaan          |
| Fase 3 | Jalankan `gradlew.bat build`          | **Perbaiki error build** jika ada                    |
| Fase 4 | Download Paper, jalankan server       | —                                                    |
| Fase 5 | Main Minecraft, uji fitur             | **Debug dan perbaiki bug** berdasarkan error console |
| Fase 6 | Copy JAR ke server production         | —                                                    |

> **Kesimpulan:** Kamu menggunakan Cursor AI paling banyak di **Fase 1, 2, 3, dan 5**.
> Fase 2 adalah fase terpanjang dan paling penting — di sinilah semua kode ditulis.

---

## FAQ (Pertanyaan Umum)

### "Apakah saya harus bisa Java dulu?"
Tidak wajib. Cursor AI bisa menulis kode Java untuk kamu. Tapi memahami dasar-dasar (variabel, if-else, method) akan sangat membantu untuk review kode.

### "Berapa lama prosesnya?"
Untuk plugin sederhana seperti ini:
- Fase 0: 15-30 menit (download & install)
- Fase 1: 10-15 menit (setup project)
- Fase 2: 1-3 jam (tulis kode, tergantung seberapa detail)
- Fase 3: 5 menit (build)
- Fase 4: 15-30 menit (setup server)
- Fase 5: 30-60 menit (testing)
- **Total: sekitar 3-5 jam** untuk pertama kali

### "Bagaimana jika saya ingin menambah fitur baru nanti?"
Kembali ke Fase 2 → jelaskan fitur baru ke AI → build ulang → test. Prosesnya sama persis.

### "Apakah harus pakai IntelliJ?"
Tidak. Panduan ini menggunakan **Cursor** sebagai IDE utama. Cursor sudah cukup dengan extension Java yang tepat. IntelliJ hanya alternatif jika kamu ingin fitur Java yang lebih lengkap.
