# NoffTeam validation and findings

## 2.0.0, 2026-12-24

Clean build passed with Java 25, Gradle 9.2.1 and Paper API `26.4.build.60-alpha`. All 7 automated tests passed. Verified the JAR entry point, version and API level. No live Paper test. Recheck SQLite loading and friendly fire on Paper.

[Index](../README.md) · [Development](DEVELOPMENT.md) · [Operations](OPERATIONS.md)

## Release 1.0.1 on 24 December 2026

`gradlew.bat clean build --no-daemon` succeeded with JDK 21 and Gradle 8.5 against Paper API `1.21.1-R0.1-SNAPSHOT`. All seven automated tests passed. The build produced `build/libs/noffteam-1.0.1.jar` with `version: '1.0.1'` and `api-version: '1.21'` in its embedded metadata. Live Paper checks are pending.

## Regression checks on 1 December 2026

`gradlew.bat build --rerun-tasks --no-daemon` succeeded on Java 21. Seven tests passed. The SQLite tests exercise owner-departure rollback, cascading team deletion, atomic membership and password upgrade, compatibility with legacy storage keys, and rejection of malformed UUIDs. The password tests cover salted hashing and legacy verification.

A local simulation verified that failed writes preserve cached memberships and passwords, invalid ownership fails before teams enter the cache, and case-insensitive lookup works with the Turkish JVM locale. Simulated damage events verified teammate melee, projectiles, and attributed TNT cancellation. Other-team damage, self-damage, and unattributed TNT were left alone.

The checks below from **26 October 2026** describe the earlier version.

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
| Friendly fire | Teammate melee, player-fired projectiles, and player-attributed TNT are cancelled. Check damage from other teams and damage without player attribution separately |
| Restart | Teams, owners, members, and hashes remain consistent after disable/enable; SQL matches cache |
| Failure paths | On copies only: load/write/password/leave/delete failures; inspect cache/SQL differences and logs |

## Open checks

Verify Paper startup, library loading, command feedback, and event interaction on a running server. The plugin still receives passwords as command arguments. See the logging settings in [Operations](OPERATIONS.md). Startup and command SQL still run on the server thread, so a slow or locked database can affect ticks.
