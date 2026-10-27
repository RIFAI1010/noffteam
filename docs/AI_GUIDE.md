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

From the root: `rtk proxy .\gradlew.bat build --no-daemon` and `rtk proxy .\gradlew.bat test --no-daemon`, using RTK where required by workspace instructions or the wrapper directly elsewhere. Recorded actual runs are in VALIDATION. Targets: Java 21, Gradle wrapper 8.5, compile-only Paper API 1.21.1. Check a freshly built JAR; NO-SOURCE is not a test case. A build does not establish SQLite driver availability at runtime.

Preserve one team per player, lowercase lookup names, owner membership, owner validation before sensitive actions, and consistency across SQL and both caches. The loading constructor accepts a hash, not plaintext. Password hashing is unsalted SHA-256; never print real passwords, hashes, or UUIDs in examples. There is no implicit OP bypass or permission wildcard.

All SQL, commands, and listeners are currently synchronous. A single connection and HashMap/HashSet are not safe for unrestricted concurrent access. No special scheduler or Folia support is declared; do not claim it without appropriate implementation and tests. Disable only closes SQL; it does not save the entire cache again.

Before finishing: build; check command metadata/help/tab completion; test players, owners, non-owners, and console; verify SQL after restart; test melee/projectiles and damage outside the protected scope. Test database failures only on isolated copies. Commands update USAGE; persistence/configuration/backups update OPERATIONS; lifecycle/build/API changes update DEVELOPMENT; results/findings update VALIDATION. Further review areas: runtime driver, password rollback, multi-step leave/delete, failed loads that still enable, malformed database UUIDs, and synchronous SQL blocking the server thread.
