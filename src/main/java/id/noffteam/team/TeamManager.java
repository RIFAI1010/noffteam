package id.noffteam.team;

import id.noffteam.database.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.*;
import java.util.logging.Logger;

/**
 * Mengelola semua tim: create, join, leave, disband, kick, transfer, password.
 * Data disimpan di SQLite database dan di-cache di memory untuk performa.
 */
public class TeamManager {

    private final DatabaseManager database;
    private final Logger logger;

    // Memory cache untuk performa query cepat
    private final Map<String, Team> teamByName = new HashMap<>();   // key = nama lowercase
    private final Map<UUID, Team> playerToTeam = new HashMap<>();   // key = UUID pemain

    public TeamManager(DatabaseManager database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    /**
     * Load all teams from database into the in-memory cache.
     * Called on plugin startup.
     */
    public void loadAllTeams() {
        try {
            List<Team> teams = database.getAllTeams();
            for (Team team : teams) {
                teamByName.put(team.getName().toLowerCase(), team);
                for (UUID memberUuid : team.getMembers()) {
                    playerToTeam.put(memberUuid, team);
                }
            }
            logger.info("Loaded " + teams.size() + " teams from database.");
        } catch (SQLException e) {
            logger.severe("Failed to load teams from database: " + e.getMessage());
        }
    }

    // ======================== QUERY ========================

    /**
     * Mendapatkan tim dari seorang pemain.
     */
    public Team getTeamOfPlayer(UUID playerUuid) {
        return playerToTeam.get(playerUuid);
    }

    /**
     * Mendapatkan tim berdasarkan nama (case-insensitive).
     */
    public Team getTeamByName(String name) {
        return teamByName.get(name.toLowerCase());
    }

    /**
     * Mendapatkan semua tim yang ada.
     */
    public Collection<Team> getAllTeams() {
        return Collections.unmodifiableCollection(teamByName.values());
    }

    // ======================== CREATE ========================

    /**
     * Membuat tim baru.
     *
     * @return pesan hasil (sukses atau error)
     */
    public String createTeam(UUID ownerUuid, String name, String password) {
        // Validation: player already in a team?
        if (playerToTeam.containsKey(ownerUuid)) {
            return "§cYou already have a team. Use /team leave first.";
        }

        // Validation: name may only contain letters, numbers, underscore
        if (!name.matches("^[a-zA-Z0-9_]+$")) {
            return "§cTeam name may only contain letters, numbers, and underscore.";
        }

        // Validation: name already taken?
        if (teamByName.containsKey(name.toLowerCase())) {
            return "§cA team with that name already exists.";
        }

        // Buat tim baru
        Team team = new Team(name, ownerUuid, password);

        // Simpan ke database
        try {
            database.createTeam(name, name, team.getPasswordHash(), ownerUuid);
        } catch (SQLException e) {
            logger.warning("Failed to save team to database: " + e.getMessage());
            return "§cFailed to create team. Please try again later.";
        }

        // Update cache
        teamByName.put(name.toLowerCase(), team);
        playerToTeam.put(ownerUuid, team);

        String msg = "§aTeam \"" + name + "\" has been created!";
        if (password != null && !password.isEmpty()) {
            msg += " (with password)";
        }
        return msg;
    }

    // ======================== JOIN ========================

    /**
     * Pemain bergabung ke tim.
     */
    public String joinTeam(UUID playerUuid, String teamName, String password) {
        if (playerToTeam.containsKey(playerUuid)) {
            return "§cYou already have a team. Use /team leave first.";
        }

        Team team = teamByName.get(teamName.toLowerCase());
        if (team == null) {
            return "§cTeam not found.";
        }

        if (team.hasPassword()) {
            if (password == null || !team.checkPassword(password)) {
                return "§cIncorrect password.";
            }
        }

        // Simpan ke database
        try {
            database.addMember(teamName, playerUuid);
        } catch (SQLException e) {
            logger.warning("Failed to add member to database: " + e.getMessage());
            return "§cFailed to join team. Please try again later.";
        }

        // Update cache
        team.addMember(playerUuid);
        playerToTeam.put(playerUuid, team);

        // Broadcast to all team members
        Player joiningPlayer = Bukkit.getPlayer(playerUuid);
        String joinName = (joiningPlayer != null) ? joiningPlayer.getName() : playerUuid.toString();
        broadcastToTeam(team, "§e" + joinName + " joined the team!", playerUuid);

        return "§aYou joined team \"" + team.getName() + "\"!";
    }

    // ======================== LEAVE ========================

    /**
     * Pemain keluar dari tim.
     */
    public String leaveTeam(UUID playerUuid) {
        Team team = playerToTeam.get(playerUuid);
        if (team == null) {
            return "§cYou are not in a team.";
        }

        String teamName = team.getName();

        // Remove from database
        try {
            database.removeMember(playerUuid);
        } catch (SQLException e) {
            logger.warning("Failed to remove member from database: " + e.getMessage());
            return "§cFailed to leave team. Please try again later.";
        }

        // Update cache
        team.removeMember(playerUuid);
        playerToTeam.remove(playerUuid);

        // If team is now empty, delete it
        if (team.isEmpty()) {
            try {
                database.deleteTeam(teamName);
            } catch (SQLException e) {
                logger.warning("Failed to delete team from database: " + e.getMessage());
            }
            teamByName.remove(teamName.toLowerCase());
            return "§aYou left team \"" + teamName + "\". The team was deleted because it has no members.";
        }

        // If the leaving player is the owner, transfer ownership
        if (team.getOwner().equals(playerUuid)) {
            UUID newOwner = team.getMembers().iterator().next();
            team.setOwner(newOwner);

            // Update owner in database
            try {
                database.updateOwner(teamName, newOwner);
            } catch (SQLException e) {
                logger.warning("Failed to update owner in database: " + e.getMessage());
            }

            Player newOwnerPlayer = Bukkit.getPlayer(newOwner);
            if (newOwnerPlayer != null && newOwnerPlayer.isOnline()) {
                newOwnerPlayer.sendMessage("§aYou are now the owner of team \"" + teamName + "\"!");
            }
            broadcastToTeam(team, "§eOwnership has been transferred to " + getPlayerName(newOwner) + ".", null);
        }

        broadcastToTeam(team, "§e" + getPlayerName(playerUuid) + " left the team.", null);
        return "§aYou left team \"" + teamName + "\".";
    }

    // ======================== DISBAND ========================

    /**
     * Owner membubarkan tim.
     */
    public String disbandTeam(UUID ownerUuid) {
        Team team = playerToTeam.get(ownerUuid);
        if (team == null) {
            return "§cYou are not in a team.";
        }

        if (!team.getOwner().equals(ownerUuid)) {
            return "§cOnly the team owner can do this.";
        }

        String teamName = team.getName();

        // Delete from database
        try {
            database.deleteTeam(teamName);
        } catch (SQLException e) {
            logger.warning("Failed to delete team from database: " + e.getMessage());
            return "§cFailed to disband team. Please try again later.";
        }

        // Broadcast to all members before deletion
        for (UUID memberUuid : team.getMembers()) {
            if (!memberUuid.equals(ownerUuid)) {
                Player member = Bukkit.getPlayer(memberUuid);
                if (member != null && member.isOnline()) {
                    member.sendMessage("§cTeam \"" + teamName + "\" has been disbanded!");
                }
            }
            playerToTeam.remove(memberUuid);
        }

        teamByName.remove(teamName.toLowerCase());
        return "§aTeam \"" + teamName + "\" has been disbanded.";
    }

    // ======================== KICK ========================

    /**
     * Owner mengeluarkan anggota dari tim.
     */
    public String kickPlayer(UUID ownerUuid, String targetName) {
        Team team = playerToTeam.get(ownerUuid);
        if (team == null) {
            return "§cYou are not in a team.";
        }

        if (!team.getOwner().equals(ownerUuid)) {
            return "§cOnly the team owner can do this.";
        }

        Player targetPlayer = Bukkit.getPlayerExact(targetName);
        if (targetPlayer == null) {
            return "§cPlayer not found or offline.";
        }

        UUID targetUuid = targetPlayer.getUniqueId();

        if (targetUuid.equals(ownerUuid)) {
            return "§cYou cannot kick yourself. Use /team leave instead.";
        }

        if (!team.isMember(targetUuid)) {
            return "§cThat player is not a member of your team.";
        }

        // Remove from database
        try {
            database.removeMember(targetUuid);
        } catch (SQLException e) {
            logger.warning("Failed to remove member from database: " + e.getMessage());
            return "§cFailed to kick player. Please try again later.";
        }

        // Update cache
        team.removeMember(targetUuid);
        playerToTeam.remove(targetUuid);

        targetPlayer.sendMessage("§cYou have been kicked from team \"" + team.getName() + "\".");
        broadcastToTeam(team, "§e" + targetName + " has been kicked from the team.", null);

        return "§a" + targetName + " has been kicked from the team.";
    }

    // ======================== TRANSFER ========================

    /**
     * Owner memindahkan kepemilikan tim ke anggota lain.
     */
    public String transferOwnership(UUID ownerUuid, String targetName) {
        Team team = playerToTeam.get(ownerUuid);
        if (team == null) {
            return "§cYou are not in a team.";
        }

        if (!team.getOwner().equals(ownerUuid)) {
            return "§cOnly the team owner can do this.";
        }

        Player targetPlayer = Bukkit.getPlayerExact(targetName);
        if (targetPlayer == null) {
            return "§cPlayer not found or offline.";
        }

        UUID targetUuid = targetPlayer.getUniqueId();

        if (targetUuid.equals(ownerUuid)) {
            return "§cYou are already the owner.";
        }

        if (!team.isMember(targetUuid)) {
            return "§cThat player is not a member of your team.";
        }

        // Update in database
        try {
            database.updateOwner(team.getName(), targetUuid);
        } catch (SQLException e) {
            logger.warning("Failed to update owner in database: " + e.getMessage());
            return "§cFailed to transfer ownership. Please try again later.";
        }

        // Update cache
        team.setOwner(targetUuid);

        targetPlayer.sendMessage("§aYou are now the owner of team \"" + team.getName() + "\"!");
        broadcastToTeam(team, "§eTeam ownership has been transferred to " + targetName + ".", null);

        return "§aOwnership of team \"" + team.getName() + "\" has been transferred to " + targetName + ".";
    }

    // ======================== PASSWORD ========================

    /**
     * Owner mengatur password tim.
     */
    public String setTeamPassword(UUID ownerUuid, String password) {
        Team team = playerToTeam.get(ownerUuid);
        if (team == null) {
            return "§cYou are not in a team.";
        }

        if (!team.getOwner().equals(ownerUuid)) {
            return "§cOnly the team owner can do this.";
        }

        // Update in cache first (to get hash)
        team.setPassword(password);

        // Update in database
        try {
            database.updatePassword(team.getName(), team.getPasswordHash());
        } catch (SQLException e) {
            logger.warning("Failed to update password in database: " + e.getMessage());
            return "§cFailed to change password. Please try again later.";
        }

        return "§aTeam password has been updated.";
    }

    /**
     * Owner menghapus password tim.
     */
    public String clearTeamPassword(UUID ownerUuid) {
        Team team = playerToTeam.get(ownerUuid);
        if (team == null) {
            return "§cYou are not in a team.";
        }

        if (!team.getOwner().equals(ownerUuid)) {
            return "§cOnly the team owner can do this.";
        }

        // Update cache
        team.clearPassword();

        // Update in database
        try {
            database.updatePassword(team.getName(), null);
        } catch (SQLException e) {
            logger.warning("Failed to clear password in database: " + e.getMessage());
            return "§cFailed to clear password. Please try again later.";
        }

        return "§aTeam password has been cleared. The team is now open for anyone to join.";
    }

    // ======================== HELPER ========================

    /**
     * Broadcast pesan ke semua anggota tim (kecuali excludeUuid).
     */
    private void broadcastToTeam(Team team, String message, UUID excludeUuid) {
        for (UUID memberUuid : team.getMembers()) {
            if (excludeUuid != null && memberUuid.equals(excludeUuid)) {
                continue;
            }
            Player player = Bukkit.getPlayer(memberUuid);
            if (player != null && player.isOnline()) {
                player.sendMessage(message);
            }
        }
    }

    /**
     * Mendapatkan nama pemain dari UUID.
     */
    private String getPlayerName(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            return player.getName();
        }
        return uuid.toString();
    }

    /**
     * Cek apakah dua pemain berada di tim yang sama.
     */
    public boolean areInSameTeam(UUID player1, UUID player2) {
        Team team1 = playerToTeam.get(player1);
        Team team2 = playerToTeam.get(player2);
        return team1 != null && team1.equals(team2);
    }
}
