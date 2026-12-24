# NoffTeam installation and operations

[Index](../README.md) · [Usage](USAGE.md) · [Validation](VALIDATION.md)

## Administrators: installation

1. Use JDK 21 for the [build](DEVELOPMENT.md) and prepare a Paper test server targeting 1.21.1.
2. Stop the server and copy `noffteam-1.0.1.jar` to `plugins/`. Keep one NoffTeam JAR in that folder.
3. Start it and check `Connected to SQLite database: teams.db`, `Database tables are ready.`, `Loaded ... teams from database.`, and `NoffTeam plugin enabled!`, with no loading errors.
4. Try `/team create Penjelajah`, have a second player join, and run `/team info`.

Paper resolves SQLite JDBC through the `libraries` entry in `plugin.yml`. The server needs access to its configured library repository on first startup unless the dependency is already cached. NoffTeam registers commands and the damage listener after SQLite opens and the team data loads successfully. [NoffTeamPlugin](../src/main/java/id/noffteam/NoffTeamPlugin.java) · [Paper library loading](https://docs.papermc.io/paper/dev/plugin-yml/#libraries)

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

Before upgrading from 1.0.0, back up the entire NoffTeam data folder with the server stopped. Version 1.0.1 reads legacy password hashes and upgrades them after a successful password-protected join or when the owner sets a new password. If rolling back to 1.0.0, restore the matching pre-upgrade backup. Any team or password changes made after the backup will be lost on restore.

## Access and passwords

Sensitive actions require ownership. All players can view team information and join open teams. For password-protected teams, NoffTeam permits one join attempt per player every two seconds. New passwords use salted PBKDF2-HMAC-SHA256. A legacy SHA-256 hash is upgraded on the first successful password-protected join or when the owner sets a new password.

Server and third-party logs can record password arguments. Set `commands.log: false` in `spigot.yml` to stop the server's player-command log, and check any proxy or plugin that records commands separately. Use passwords dedicated to the team. [Paper Spigot configuration](https://docs.papermc.io/paper/reference/spigot-configuration/#commands_log)

## Troubleshooting

| Condition/log | Cause identified in the implementation | What to check |
|---|---|---|
| `Failed to initialize NoffTeam storage` | Connection, schema, or data validation failed. NoffTeam disables itself | Check the exception and library resolution. If data validation failed, inspect a stopped backup for missing owners, invalid UUIDs, or names that conflict after case normalization |
| `This command can only be used by players.` | Sender is not a Player | Use a player account; no console admin command exists |
| `You already have a team.` | UUID is already in the membership cache | Check `/team info`; leave first if intentionally switching teams |
| `Team name may only contain ...` | Name fails the regex | Use ASCII letters, digits, and underscores without spaces |
| `Incorrect password.` | Hash mismatch or missing password | Use the correct team password; the owner can set/clear it |
| `Only the team owner can do this.` | Sender UUID is not the owner | Check `/team info`; OP does not bypass this check |
| `Player not found or offline.` | Kick/transfer target not found online | Wait until the player is online and use the correct name |
| `Failed to ... database` log / command failure | SQL operation failed | Check permissions, locks, disk, and the database error |
| Teammates still take damage | NoffTeam disabled, damage without player attribution, or another event-modifying plugin | Check startup logs, membership, and the damage source on a separate server |

If an older version left a team without its owner, stop the server and inspect an offline copy before deciding which membership or team record to restore. The plugin reports invalid ownership during startup and leaves the stored records intact.
