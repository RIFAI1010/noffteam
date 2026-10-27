# Using NoffTeam

[Index](../README.md) · [Operations and data](OPERATIONS.md) · [Validation](VALIDATION.md)

## Players: creating and using teams

The first player runs `/team create Penjelajah`, another runs `/team join Penjelajah`, and both can use `/team info`. Each player can belong to only one team. Team names accept ASCII letters, digits, and underscores (`^[a-zA-Z0-9_]+$`). Lookup/uniqueness is case-insensitive, with display spelling stored separately. No additional name-length or member-count limit was found in the existing review.

Anyone without a team can join a team without a password. For a protected team, the creator uses `/team create Penjelajah <your-chosen-password>` and members use `/team join Penjelajah <same-password>`. Replace those example placeholders; do not reuse personal account passwords. A password is one argument without spaces, and commands may be logged by the server or other plugins. Keep actual passwords out of documentation, tickets, and shared logs.

Owners can kick members, transfer ownership, change passwords, and disband teams. If an owner leaves while members remain, the next owner comes from `HashSet` iteration, so selection order is not guaranteed. When the last member leaves, the team is deleted. Sources: [TeamManager.createTeam/joinTeam/leaveTeam](../src/main/java/id/noffteam/team/TeamManager.java), [Team](../src/main/java/id/noffteam/team/Team.java).

## Command reference

All commands are player-only. Console is rejected before dispatch, including help/list. Root alias `/noffteam` applies to every subcommand. `<...>` is required; `[...]` is optional. There is no reload/reset/admin command or second confirmation for deletion actions.

| Syntax | Aliases | Sender and permission | Behavior and example |
|---|---|---|---|
| `/team` | `/noffteam` | All players; no node | Help; unknown subcommands also show help |
| `/team create <name> [password]` | Same root alias | Player without a team | Create a team and become owner; `/team create Penjelajah` |
| `/team join <name> [password]` | Same root alias | Player without a team; correct password if protected | Join; `/team join Penjelajah` |
| `/team leave` | Same root alias | Member | Leave; owner transfers automatically, empty team is deleted |
| `/team disband` | Same root alias | Team owner | Delete team and all memberships; `/team disband` |
| `/team kick <player>` | Same root alias | Owner; target is another online member | Kick; `/team kick Budi` |
| `/team transfer <player>` | Same root alias | Owner; target is another online member | Transfer ownership; `/team transfer Budi` |
| `/team password set <password>` | Same root alias | Owner | Change the single-argument password; `/team password set <your-chosen-password>` |
| `/team password clear` | Same root alias | Owner | Remove the password, opening the team for anyone to join |
| `/team info [name]` | Same root alias | All players | No name: own team; name supplied: any team; `/team info Penjelajah` |
| `/team list` | Same root alias | All players | List all teams, member counts, and password status |

`info` displays name, owner, password status (not the password/hash), and members. Offline names fall back to `Bukkit.getOfflinePlayer(uuid).getName()` and may be unavailable. `kick`/`transfer` use `getPlayerExact` and do not support offline targets. Subcommands/password actions are lowercased; extra arguments are not rejected, and only required positions are used. The manager provides no operator bypass for owner checks. Sources: [TeamCommand.onCommand and handle*](../src/main/java/id/noffteam/command/TeamCommand.java), [TeamManager](../src/main/java/id/noffteam/team/TeamManager.java), [metadata](../src/main/resources/plugin.yml).

Tab completion offers subcommands, team names for join/info, online teammates other than self for kick/transfer, and set/clear for password. Suggestions do not check ownership, so a suggestion is not permission to complete the action.

## Permissions

`plugin.yml` declares no permission nodes, and handlers/managers do not call `hasPermission`. All players can access help/list/info/create/join subject to state checks. Owner actions are restricted by owner UUID, not a permission node or OP status. No permission defaults, parents/children, wildcards, or friendly-fire bypass permission are implemented.

## Friendly fire

When the victim is a player and the attacker is a different player on the same team, `EntityDamageByEntityEvent` is cancelled at HIGH priority with `ignoreCancelled=true`. The attacker receives action bar text `You cannot attack your teammate!`. The attacker is recognized when the damager is a `Player`, or a `Projectile` whose shooter is a `Player`. Self-damage is skipped. There is no configuration toggle or command for this feature.

Do not assume all damage is covered: TNT, fire, environmental damage, mobs, and other mechanics not mapped through these two attacker paths are not handled specifically. Already-cancelled events are skipped, and later changes by other plugins can affect the result. No GUI, vanilla scoreboard teams, team chat, items, invitations, or placeholder integration was found. Source: [FriendlyFireListener.onEntityDamageByEntity/getAttackerPlayer](../src/main/java/id/noffteam/listener/FriendlyFireListener.java).
