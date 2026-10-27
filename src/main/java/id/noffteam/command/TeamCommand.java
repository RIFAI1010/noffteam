package id.noffteam.command;

import id.noffteam.team.Team;
import id.noffteam.team.TeamManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

    /**
     * Handler for /team command and all of its subcommands.
     */
public class TeamCommand implements CommandExecutor, TabCompleter {

    private final TeamManager teamManager;

    public TeamCommand(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "create" -> handleCreate(player, args);
            case "join" -> handleJoin(player, args);
            case "leave" -> handleLeave(player);
            case "disband" -> handleDisband(player);
            case "kick" -> handleKick(player, args);
            case "transfer" -> handleTransfer(player, args);
            case "password" -> handlePassword(player, args);
            case "info" -> handleInfo(player, args);
            case "list" -> handleList(player);
            default -> sendHelp(player);
        }

        return true;
    }

    // ======================== SUB-COMMANDS ========================

    private void handleCreate(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /team create <name> [password]");
            return;
        }

        String name = args[1];
        String password = (args.length >= 3) ? args[2] : null;

        String result = teamManager.createTeam(player.getUniqueId(), name, password);
        player.sendMessage(result);
    }

    private void handleJoin(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /team join <name> [password]");
            return;
        }

        String name = args[1];
        String password = (args.length >= 3) ? args[2] : null;

        String result = teamManager.joinTeam(player.getUniqueId(), name, password);
        player.sendMessage(result);
    }

    private void handleLeave(Player player) {
        String result = teamManager.leaveTeam(player.getUniqueId());
        player.sendMessage(result);
    }

    private void handleDisband(Player player) {
        String result = teamManager.disbandTeam(player.getUniqueId());
        player.sendMessage(result);
    }

    private void handleKick(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /team kick <player>");
            return;
        }

        String result = teamManager.kickPlayer(player.getUniqueId(), args[1]);
        player.sendMessage(result);
    }

    private void handleTransfer(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /team transfer <player>");
            return;
        }

        String result = teamManager.transferOwnership(player.getUniqueId(), args[1]);
        player.sendMessage(result);
    }

    private void handlePassword(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /team password <set|clear>");
            return;
        }

        String action = args[1].toLowerCase();

        switch (action) {
            case "set" -> {
                if (args.length < 3) {
                    player.sendMessage("§cUsage: /team password set <password>");
                    return;
                }
                String result = teamManager.setTeamPassword(player.getUniqueId(), args[2]);
                player.sendMessage(result);
            }
            case "clear" -> {
                String result = teamManager.clearTeamPassword(player.getUniqueId());
                player.sendMessage(result);
            }
            default -> player.sendMessage("§cUsage: /team password <set|clear>");
        }
    }

    private void handleInfo(Player player, String[] args) {
        Team team;

        if (args.length >= 2) {
            // Info of a specific team
            team = teamManager.getTeamByName(args[1]);
            if (team == null) {
                player.sendMessage("§cTeam not found.");
                return;
            }
        } else {
            // Info of player's own team
            team = teamManager.getTeamOfPlayer(player.getUniqueId());
            if (team == null) {
                player.sendMessage("§cYou are not in a team.");
                return;
            }
        }

        player.sendMessage("§6═══════ Team Info ═══════");
        player.sendMessage("§eTeam: §f" + team.getName());
        player.sendMessage("§eOwner: §f" + getPlayerName(team.getOwner()));
        player.sendMessage("§ePassword: §f" + (team.hasPassword() ? "Set" : "Not set"));

        StringBuilder memberList = new StringBuilder();
        for (UUID memberUuid : team.getMembers()) {
            if (memberList.length() > 0) {
                memberList.append("§7, ");
            }
            String name = getPlayerName(memberUuid);
            if (memberUuid.equals(team.getOwner())) {
                memberList.append("§a").append(name).append(" §7(Owner)");
            } else {
                memberList.append("§f").append(name);
            }
        }
        player.sendMessage("§eMembers §7(" + team.getMembers().size() + "): " + memberList);
        player.sendMessage("§6════════════════════");
    }

    private void handleList(Player player) {
        Collection<Team> teams = teamManager.getAllTeams();

        if (teams.isEmpty()) {
            player.sendMessage("§7There are no teams yet.");
            return;
        }

        player.sendMessage("§6═══════ Team List ═══════");
        for (Team team : teams) {
            String locked = team.hasPassword() ? " §c🔒" : " §a🔓";
            player.sendMessage("§e" + team.getName() + " §7- " + team.getMembers().size() + " members" + locked);
        }
        player.sendMessage("§6══════════════════════════");
    }

    // ======================== HELP ========================

    private void sendHelp(Player player) {
        player.sendMessage("§6═══════ NoffTeam Help ═══════");
        player.sendMessage("§e/team create <name> [password] §7- Create a new team");
        player.sendMessage("§e/team join <name> [password] §7- Join a team");
        player.sendMessage("§e/team leave §7- Leave your team");
        player.sendMessage("§e/team info [name] §7- Show team info");
        player.sendMessage("§e/team list §7- List all teams");
        player.sendMessage("§6--- Owner Only ---");
        player.sendMessage("§e/team disband §7- Disband your team");
        player.sendMessage("§e/team kick <player> §7- Kick a member");
        player.sendMessage("§e/team transfer <player> §7- Transfer ownership");
        player.sendMessage("§e/team password set <pw> §7- Set team password");
        player.sendMessage("§e/team password clear §7- Clear team password");
        player.sendMessage("§6══════════════════════════════");
    }

    // ======================== TAB COMPLETE ========================

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            List<String> subCommands = Arrays.asList(
                    "create", "join", "leave", "disband", "kick",
                    "transfer", "password", "info", "list"
            );
            return subCommands.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            switch (sub) {
                case "join", "info" -> {
                    // Saran nama tim
                    return teamManager.getAllTeams().stream()
                            .map(Team::getName)
                            .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                            .collect(Collectors.toList());
                }
                case "kick", "transfer" -> {
                    // Saran nama anggota tim (kecuali diri sendiri)
                    Team team = teamManager.getTeamOfPlayer(player.getUniqueId());
                    if (team == null) return Collections.emptyList();
                    return team.getMembers().stream()
                            .filter(uuid -> !uuid.equals(player.getUniqueId()))
                            .map(uuid -> {
                                Player p = Bukkit.getPlayer(uuid);
                                return (p != null) ? p.getName() : null;
                            })
                            .filter(Objects::nonNull)
                            .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                            .collect(Collectors.toList());
                }
                case "password" -> {
                    return Arrays.asList("set", "clear").stream()
                            .filter(s -> s.startsWith(args[1].toLowerCase()))
                            .collect(Collectors.toList());
                }
            }
        }

        return Collections.emptyList();
    }

    // ======================== HELPER ========================

    private String getPlayerName(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            return player.getName();
        }
        // Fallback: coba offline player
        return Bukkit.getOfflinePlayer(uuid).getName();
    }
}
