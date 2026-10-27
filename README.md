# NoffTeam

A Paper plugin for player teams and protection against friendly fire between teammates. Players can join, leave, use team passwords, and view team information. Owners can kick members, transfer ownership, and disband teams. Damage protection covers direct player attacks and projectiles fired by players.

Build target: **Paper API 1.21.1 and Java 21**. Team data is stored in SQLite. See [validation notes](docs/VALIDATION.md) for compatibility and testing limits. [Original Indonesian documentation](docs-id/README.md).

## Minecraft server setup

1. Build the plugin using the steps below, stop the server, and copy `build/libs/noffteam-1.0.0.jar` to `plugins/`.
2. Start the server and check that SQLite connects successfully and the log includes `NoffTeam plugin enabled!`.
3. Create a team and have another player join:

```text
/team create Penjelajah
/team join Penjelajah
/team info
```

The team creator runs `create`; another player runs `join`. Use `/team` for help and `/team list` for the team list. Commands are player-only; management actions require team ownership.

**There is no configuration file or reload command.** Team settings and passwords use commands. Data is stored at `plugins/NoffTeam/teams.db`; stop the server before backup or restore.

A SQLite JDBC driver must be available at server runtime; the plugin does not bundle it. If connection fails, see [installation and troubleshooting](docs/OPERATIONS.md).

## Local development setup

Install **JDK 21**, clone the repository, and build from its root. The Gradle wrapper is included; a separate Gradle installation is unnecessary.

```powershell
git clone https://github.com/RIFAI1010/noffteam.git
cd noffteam
.\gradlew.bat build --no-daemon
```

On Linux/macOS, use `./gradlew build --no-daemon`. If your workspace requires RTK, prefix commands with `rtk proxy`.

Output: `build/libs/noffteam-1.0.0.jar`. Try changes on a test server with two players and a separate database copy. The build includes the test task, but no automated test cases are present.

## Detailed documentation

- [Usage, all commands, passwords, and friendly fire](docs/USAGE.md)
- [Installation, database, backups, security, and troubleshooting](docs/OPERATIONS.md)
- [Architecture, lifecycle, and development](docs/DEVELOPMENT.md)
- [Verification results, testing limits, and code findings](docs/VALIDATION.md)
- [AI coding agent guide](docs/AI_GUIDE.md)
