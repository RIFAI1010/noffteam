# NoffTeam installation and operations

[Index](../README.md) · [Usage](USAGE.md) · [Validation](VALIDATION.md)

## Administrators: installation

1. Use JDK 21 for the [build](DEVELOPMENT.md) and prepare a Paper test server targeting 1.21.1.
2. Stop the server and copy `build/libs/noffteam-1.0.0.jar` to `plugins/`, without duplicate versions.
3. Start it and check `Connected to SQLite database: teams.db`, `Database tables are ready.`, `Loaded ... teams from database.`, and `NoffTeam plugin enabled!`, with no loading errors.
4. Try `/team create Penjelajah`, have a second player join, and run `/team info`.

No plugin dependency is declared. However, connection uses SQLite JDBC, while the build only includes compile-only Paper API; a SQLite driver is neither bundled nor declared. Runtime availability must be checked on the server. `Failed to connect to database: ...` disables the plugin. A successful build does not prove that the database can open on the server. Sources: [NoffTeamPlugin.onEnable](../src/main/java/id/noffteam/NoffTeamPlugin.java), [DatabaseManager.connect](../src/main/java/id/noffteam/database/DatabaseManager.java), [build.gradle.kts](../build.gradle.kts).

## Configuration and storage

There is no `config.yml`, configuration parser, runtime configuration key, or reload command. There are no configurable defaults/types/ranges to list. The database name, schema, messages, name rules, password hashing, and friendly-fire behavior are set in code. Do not create configuration files with invented options; team passwords are managed through commands.

Data is stored at `getDataFolder()/teams.db`, normally `plugins/NoffTeam/teams.db`. Opening the connection creates missing tables and enables `PRAGMA foreign_keys=ON`. There is no versioned schema migration or cross-server synchronization.

| Table | Columns | Purpose |
|---|---|---|
| `teams` | `name TEXT PRIMARY KEY`, `display_name TEXT NOT NULL`, `password_hash TEXT`, `owner_uuid TEXT NOT NULL` | Lowercase lookup name, display spelling, optional hash, owner |
| `team_members` | `player_uuid TEXT PRIMARY KEY`, `team_name TEXT NOT NULL` | One team per UUID; foreign key to teams with ON DELETE CASCADE |

All teams/members are loaded into memory at startup. Normal changes are persisted through SQL during commands, rather than waiting for disable. Shutdown does not flush the entire cache; it only closes the connection. External edits to an active database therefore do not refresh the cache. Sources: [DatabaseManager.createTables/getAllTeams](../src/main/java/id/noffteam/database/DatabaseManager.java), [TeamManager.loadAllTeams](../src/main/java/id/noffteam/team/TeamManager.java).

## Backups, restore, and upgrades

For consistent backups, stop the server normally, ensure the connection has closed, then copy the entire plugin data folder and installed JAR. Include any SQLite companion files present in that stopped copy; the code does not configure WAL or a hot-backup procedure. Restrict backup access because it contains member/owner UUIDs and password hashes.

Restore matching data/JAR copies while the server is stopped, restart, then verify teams, members, owners, and password status. There is no database-reload command. Test an upgrade against a database copy before real use; `CREATE TABLE IF NOT EXISTS` does not migrate an existing table with different columns. Do not edit `teams` without preserving `team_members`/owner consistency. No export/import utility or cross-version compatibility guarantee was found.

## Access and passwords

Commands have no permission-node-based administrative access. Sensitive actions require ownership; all players can see team list/info. Teams without passwords are open to joining. Passwords are single command arguments and may be exposed through external command logging; do not reuse account passwords. Hashing is SHA-256 over UTF-8 without salt, not encryption or a slow password KDF. Join attempts have no rate limit. SQL values use PreparedStatement, but this is not a comprehensive security audit. Sources: [Team.hashPassword/checkPassword](../src/main/java/id/noffteam/team/Team.java), `TeamCommand`, `DatabaseManager`.

## Troubleshooting

| Condition/log | Cause identified in the implementation | What to check |
|---|---|---|
| `Failed to connect to database: ...` | Connection/schema SQLException; plugin disables | Runtime SQLite JDBC driver, folder permissions, disk space, actual exception |
| `Failed to load teams from database: ...` | Load SQLException; enable continues | An enabled log does not guarantee a complete cache; back up and investigate before further changes |
| `This command can only be used by players.` | Sender is not a Player | Use a player account; no console admin command exists |
| `You already have a team.` | UUID is already in the membership cache | Check `/team info`; leave first if intentionally switching teams |
| `Team name may only contain ...` | Name fails the regex | Use ASCII letters, digits, and underscores without spaces |
| `Incorrect password.` | Hash mismatch or missing password | Use the correct team password; the owner can set/clear it |
| `Only the team owner can do this.` | Sender UUID is not the owner | Check `/team info`; OP does not bypass this check |
| `Player not found or offline.` | Kick/transfer target not found online | Wait until the player is online and use the correct name |
| `Failed to ... database` log / command failure | SQL operation failed | Check permissions, locks, disk, and database; do not assume every memory change was rolled back |
| Teammates still take damage | Damage outside player/projectile branches, different cache state, or another event-modifying plugin | Test melee/arrows between two members on a separate server, then inspect other listeners |

Password/leave/delete failures can leave memory and disk inconsistent; see [code findings](VALIDATION.md). Do not repair by editing a live database. Stop the server and restore an inspected copy.
