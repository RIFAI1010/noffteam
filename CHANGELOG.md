# Changelog

All notable changes to this project will be documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Latest published release: [2.0.0].

## [Unreleased]

## [2.0.0] - 2026-12-24

### Changed

- Requires Paper 26.4 and Java 25. Stop the server and back up the old JAR and plugin folder before upgrading. The SQLite schema is unchanged from 1.0.1. Restore the previous server environment and matching backup to roll back.

Clean build passed with Java 25, Gradle 9.2.1 and Paper API `26.4.build.60-alpha`. All 7 automated tests passed. Verified the JAR entry point, version and API level. No live Paper test.

## [1.0.1] - 2026-12-24

### Fixed

- Preserve team membership and ownership if saving a departure or disband fails.
- Keep the active team password consistent with SQLite when a password change fails.
- Stop plugin startup if team data cannot be loaded safely.
- Match team names and commands consistently across JVM locales.
- Block teammate-attributed damage from sources such as primed TNT when Paper can identify the player.

### Changed

- Declare SQLite JDBC as a Paper runtime library so Paper can resolve it on startup.

### Security

- Store new team passwords with salted PBKDF2-HMAC-SHA256. Upgrade existing hashes on successful password-protected join or password replacement.
- Limit password-protected join attempts to one per player every two seconds.

### Upgrade and Rollback

- Stop the server and back up the full NoffTeam data folder before replacing the 1.0.0 JAR. The existing SQLite schema is supported.
- For rollback, restore the 1.0.0 JAR with the matching pre-upgrade backup because 1.0.0 cannot read upgraded password hashes. Restoring the backup discards changes made after it.
- If startup reports inconsistent ownership from older data, inspect a stopped backup before repairing the affected records.
- Password commands still carry the password as an argument. Check command logging on the server and its integrations. [Operations guide](docs/OPERATIONS.md#access-and-passwords)

### Tested Compatibility

- Build and automated tests passed on JDK 21 and Gradle 8.5 against Paper API `1.21.1-R0.1-SNAPSHOT`.
- Server runtime has yet to be tested on a running Paper server.

## [1.0.0] - 2026-12-07

### Added

- Initial release with player-managed teams, optional passwords, SQLite persistence, and friendly-fire protection for direct attacks and player-fired projectiles.

[Unreleased]: https://github.com/RIFAI1010/noffteam/compare/v2.0.0...HEAD
[2.0.0]: https://github.com/RIFAI1010/noffteam/releases/tag/v2.0.0
[1.0.1]: https://github.com/RIFAI1010/noffteam/releases/tag/v1.0.1
[1.0.0]: https://github.com/RIFAI1010/noffteam/releases/tag/v1.0.0
