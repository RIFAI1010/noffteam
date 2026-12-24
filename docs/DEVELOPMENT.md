# NoffTeam development

[Index](../README.md) · [AI guide](AI_GUIDE.md) · [Validation](VALIDATION.md)

## Local build

From the `noffteam` root, with JDK 21 and access to dependency repositories:

```powershell
rtk proxy .\gradlew.bat build --no-daemon
rtk proxy .\gradlew.bat test --no-daemon
```

The Gradle wrapper uses version 8.5 and builds against the Paper 1.21.1 API. JUnit runs the SQLite and password tests. Paper loads the SQLite JDBC runtime dependency declared in `plugin.yml`. The build produces `build/libs/noffteam-1.0.1.jar`. [Build configuration](../build.gradle.kts) · [Plugin metadata](../src/main/resources/plugin.yml)

## Code map and lifecycle

| Area | Main class/method | Responsibility |
|---|---|---|
| Entry point | [NoffTeamPlugin](../src/main/java/id/noffteam/NoffTeamPlugin.java) | Connect DB, load cache, register command/completer/listener, close connection |
| Command | [TeamCommand.onCommand/handle*/onTabComplete](../src/main/java/id/noffteam/command/TeamCommand.java) | Validate argument shape, player-only restriction, manager delegation, info/list presentation |
| Domain | [Team](../src/main/java/id/noffteam/team/Team.java) | Storage key, display name, owner, members, and password hash |
| Orchestration | [TeamManager](../src/main/java/id/noffteam/team/TeamManager.java) | State/owner validation, SQL, name/UUID caches, member broadcasts |
| Persistence | [DatabaseManager](../src/main/java/id/noffteam/database/DatabaseManager.java) | Single SQLite JDBC connection, schema, PreparedStatement SQL, domain loading |
| Event | [FriendlyFireListener](../src/main/java/id/noffteam/listener/FriendlyFireListener.java) | Resolve damage attributed to players and cancel teammate damage |

Enable opens the database and validates the stored teams before registering commands and the damage listener. Connection or load errors disable the plugin. Disable stops password work and closes the SQLite connection.

The manager validates membership, owner, and target before writes and updates its caches after SQL succeeds. Name lookup uses `Locale.ROOT`. Database writes use the original storage key, including keys created by an older version under a different locale.

## Persistence and threading

Creation, owner departure, and join with a legacy password upgrade each use one transaction. Team deletion uses SQLite's foreign-key cascade to delete membership in the same statement.

SQL and cache changes run on the server thread. A bounded worker computes and verifies password hashes. Results return to the server thread, where the manager rechecks the relevant state before writing. SQL itself can still pause the server thread if the database is slow or locked.

## API and change patterns

Team/TeamManager/DatabaseManager expose public methods, but `NoffTeamPlugin` has no manager getter, Bukkit service registration, API module, custom event, or stable contract for other plugins. No verified external integration example exists; do not suggest looking up an unregistered service.

For a new subcommand, inspect dispatch, handler, help, tab completion, metadata usage, and owner validation in the manager. Team operations must keep Team objects, both caches, and SQL consistent. Design schema migrations explicitly; `CREATE TABLE IF NOT EXISTS` is not migration. Damage changes must preserve victim/attacker/self checks, priority, and cancellation handling. Follow the VALIDATION manual plan and update the relevant pages.
