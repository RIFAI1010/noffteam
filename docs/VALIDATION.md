# NoffTeam validation and findings

[Index](../README.md) · [Development](DEVELOPMENT.md) · [Operations](OPERATIONS.md)

These results are translated from the existing documentation and record work on **26 October 2026**. They are not new tests run during translation.

## Recorded checks

| Type | Result and evidence limits |
|---|---|
| Static review | Six Java files, metadata, build/settings/wrapper reviewed. All subcommands/arguments, owner/player restrictions, and absence of permission nodes/runtime configuration were cross-checked. Old documentation and its copies were not used in that review |
| Initial build | `rtk proxy .\gradlew.bat build --no-daemon` succeeded after an initially blocked download; compilation was UP-TO-DATE |
| Forced rebuild | `rtk proxy .\gradlew.bat build --rerun-tasks --no-daemon` succeeded in 28 seconds; compileJava, processResources, and jar ran |
| Automated tests | The build's test task reported `NO-SOURCE`; no test cases were found. No separate test run was performed |
| Artifact | `build/libs/noffteam-1.0.0.jar` found after building |
| Minecraft/SQLite runtime | No server started; SQLite driver connection, runtime SQL, and damage behavior not directly tested |
| Documentation | Local links and formatting consistency checked only for newly written files |

## Manual test plan, not executed

Use a separate Paper server, Java 21, three test players, and a database backup. Do not corrupt production databases to simulate failures.

| Scenario | What to verify |
|---|---|
| Clean startup | SQLite driver available, folder/teams.db/tables created, enabled without errors |
| Open team | Create/join, one team per player, case-insensitive names and name regex |
| Passwords | Protected creation; missing/incorrect/correct join password; owner set/clear; do not share logs containing input |
| Commands | Every subcommand and `/noffteam` alias, missing/extra arguments, unknown subcommand, console rejection |
| Ownership | Non-owner rejected for disband/kick/transfer/password; OP gives no special bypass |
| Kick/transfer | Online member succeeds; offline/nonmember/self targets rejected |
| Leave/disband | Leaving owner transfers to a remaining member; last departure deletes team; disband removes all memberships |
| Info/list | Own/other/no team, offline owners/members, password status without exposing hashes |
| Friendly fire | Teammate melee/player-fired projectiles cancelled; other teams follow server rules; self/environment outside handled branches |
| Restart | Teams, owners, members, and hashes remain consistent after disable/enable; SQL matches cache |
| Failure paths | On copies only: load/write/password/leave/delete failures; inspect cache/SQL differences and logs |

## Separate code findings, not fixed

1. [TeamManager.setTeamPassword/clearTeamPassword](../src/main/java/id/noffteam/team/TeamManager.java) changes the cached hash before SQL update. On SQL failure, it returns failure without restoring the old in-memory hash; joins before/after restart may behave differently.
2. `leaveTeam` removes membership first, then attempts empty-team deletion or ownership transfer. If a later step fails, cache changes remain and the method can return success. [DatabaseManager.deleteTeam](../src/main/java/id/noffteam/database/DatabaseManager.java) also removes members/team in two statements without an explicit transaction. Partial failures need handling before relying on consistency.
3. `TeamManager.loadAllTeams` catches/logs SQLException, but the entry point still registers commands/listeners and logs enabled. The cache may be empty despite existing teams in SQL. Malformed UUIDs trigger `UUID.fromString` exceptions outside that SQLException catch; startup behavior needs testing.
4. The build does not declare a SQLite driver. Compilation succeeds against JDK JDBC APIs but does not prove runtime connectivity. Inspect actual server exceptions before concluding that the driver is absent.
5. [Team.hashPassword](../src/main/java/id/noffteam/team/Team.java) uses SHA-256 without salt. Passwords arrive as command arguments and join attempts are not rate-limited. These are implementation limits, not a strong-password-protection claim.
6. Startup/command SQL is synchronous; a slow/locked database can block the server thread. HashMap/HashSet and the single connection provide no thread-safety guarantee for external asynchronous callers.

Other runtime server versions, Folia, SQLite drivers in particular distributions, operating capacity, and project licensing remain unconfirmed. No code, dependency, or runtime configuration changes were made to fix these findings in the documentation task.
