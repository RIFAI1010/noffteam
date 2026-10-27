# NoffTeam development

[Index](../README.md) · [AI guide](AI_GUIDE.md) · [Validation](VALIDATION.md)

## Local build

From the `noffteam` root, with JDK 21 and access to dependency repositories:

```powershell
rtk proxy .\gradlew.bat build --no-daemon
rtk proxy .\gradlew.bat test --no-daemon
```

Unix uses `rtk proxy ./gradlew build --no-daemon` and `rtk proxy ./gradlew test --no-daemon`. RTK follows the original workspace instructions; elsewhere use the wrapper directly. The project uses Gradle wrapper 8.5. [build.gradle.kts](../build.gradle.kts) applies only Java and compile-only Paper API `1.21.1-R0.1-SNAPSHOT`, using Maven Central/the Paper repository. The jar task sets basename `noffteam` and version `1.0.0`, producing `build/libs/noffteam-1.0.0.jar`. There is no shading or bundled SQLite driver dependency.

Versions in `plugin.yml` and Gradle/JAR are separate literals. No version resource expansion, CI, publishing, signing, test sources, or test framework was found. The Java plugin's test task may report `NO-SOURCE`; actual recorded results are in VALIDATION. Suggested manual release preparation: align all version values, build, verify database runtime and server behavior on data copies, then archive the JAR. This is not a discovered official release workflow.

## Code map and lifecycle

| Area | Main class/method | Responsibility |
|---|---|---|
| Entry point | [NoffTeamPlugin](../src/main/java/id/noffteam/NoffTeamPlugin.java) | Connect DB, load cache, register command/completer/listener, close connection |
| Command | [TeamCommand.onCommand/handle*/onTabComplete](../src/main/java/id/noffteam/command/TeamCommand.java) | Validate argument shape, player-only restriction, manager delegation, info/list presentation |
| Domain | [Team](../src/main/java/id/noffteam/team/Team.java) | Name, owner, HashSet members, SHA-256 passwords, unmodifiable member getter |
| Orchestration | [TeamManager](../src/main/java/id/noffteam/team/TeamManager.java) | State/owner validation, SQL, name/UUID caches, member broadcasts |
| Persistence | [DatabaseManager](../src/main/java/id/noffteam/database/DatabaseManager.java) | Single SQLite JDBC connection, schema, PreparedStatement SQL, domain loading |
| Event | [FriendlyFireListener](../src/main/java/id/noffteam/listener/FriendlyFireListener.java) | Identify player/projectile attackers and cancel teammate damage |

Enable creates/connects DatabaseManager; SQLException disables the plugin and stops setup. After connection, the manager loads teams. A loading SQLException is only logged and does not cancel enable. `/team` then receives its executor/completer, the damage listener is registered, and enabled is logged. Disable closes the connection if the database manager exists. There is no plugin scheduler/periodic task, configuration reload, custom event, migration, or separate disk cache.

Command flow: the handler rejects non-players, reads positional arguments, and calls the manager. The manager checks membership/owner/target, accesses SQL, and updates two caches: lowercase `teamByName` and UUID-keyed `playerToTeam`. The listener reads these caches rather than querying SQL for every attack. Many operations write SQL first, but password changes mutate cached objects before SQL; leave has several steps without a shared transaction. Read the [findings](VALIDATION.md) before changing this ordering.

## Persistence and threading

`DatabaseManager.createTeam` wraps team/owner-member inserts in a transaction, rolls back failures, and resets auto-commit. `deleteTeam` removes members then the team with two statements outside an explicit transaction, even though foreign-key cascading is enabled. Update/join/kick each use their own statements. On load, `Team(..., true)` accepts an existing hash; members, including the owner, are restored from the member table rather than automatically added by that constructor.

Commands/listeners use the ordinary synchronous server path. Command/load SQL is synchronous; the single connection, HashMap, and HashSet are not designed as concurrent structures. Do not move operations to workers or invoke the manager asynchronously without handling data ownership, connections, and Bukkit API dispatch. There is no `folia-supported` declaration, region/entity scheduler, or evidence of Folia compatibility. A successful build does not test thread behavior or runtime driver availability.

## API and change patterns

Team/TeamManager/DatabaseManager expose public methods, but `NoffTeamPlugin` has no manager getter, Bukkit service registration, API module, custom event, or stable contract for other plugins. No verified external integration example exists; do not suggest looking up an unregistered service.

For a new subcommand, inspect dispatch, handler, help, tab completion, metadata usage, and owner validation in the manager. Team operations must keep Team objects, both caches, and SQL consistent. Design schema migrations explicitly; `CREATE TABLE IF NOT EXISTS` is not migration. Damage changes must preserve victim/attacker/self checks, priority, and cancellation handling. Follow the VALIDATION manual plan and update the relevant pages.

Glossary: **owner** = UUID allowed to manage the team; **members** include the owner; **lookup name** = lowercase name used for uniqueness; **display_name** = stored display spelling; **friendly fire** here = damage mapped to a player or a projectile fired by a player.
