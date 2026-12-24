# AI coding agent guide: NoffTeam

[Index](../README.md) · [Development](DEVELOPMENT.md) · [Validation](VALIDATION.md)

NoffTeam manages SQLite/cached teams and cancels teammate damage. Always inspect current code and workspace agent instructions; this documentation is only a working map. There is no runtime configuration or permission node in the documented implementation.

| Change | Sources to inspect |
|---|---|
| Commands/access | `command/TeamCommand`, `team/TeamManager`, resource `plugin.yml` |
| Domain/passwords | `team/Team`, `TeamManager`, loading constructor in `database/DatabaseManager` |
| Cache/SQL/schema | Both `TeamManager` maps and all error paths; `DatabaseManager` transactions/foreign keys |
| Damage | `listener/FriendlyFireListener`, `TeamManager.areInSameTeam` |
| Startup/cleanup | `NoffTeamPlugin.onEnable/onDisable` |
| Artifact/version/driver | `build.gradle.kts`, `settings.gradle.kts`, metadata, runtime environment |

Run `rtk proxy .\gradlew.bat build --no-daemon` from the repository root to compile against Paper 1.21.1 and run the SQLite and password tests with Java 21.

Preserve one team per player, owner membership, case-insensitive lookup, and SQL-before-cache ordering. Keep stored team keys separate from display-name lookup. Password hashes are computed off the server thread. Recheck team state before applying an asynchronous result on the server thread.

Use the manual Paper checks in [Validation](VALIDATION.md) when verifying command, restart, or damage behavior on a server.
