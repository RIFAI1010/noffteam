package id.noffteam.team;

import id.noffteam.database.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.Plugin;

import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TeamManager {

    private static final long JOIN_COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(2);
    private static final String ALREADY_IN_TEAM = "§cYou already have a team. Use /team leave first.";
    private static final String NOT_IN_TEAM = "§cYou are not in a team.";
    private static final String OWNER_ONLY = "§cOnly the team owner can do this.";
    private static final String WAIT_FOR_PASSWORD = "§cWait for your previous password operation to finish.";

    private final DatabaseManager database;
    private final Plugin plugin;
    private final Logger logger;
    private final Map<String, Team> teamByName = new HashMap<>();
    private final Map<UUID, Team> playerToTeam = new HashMap<>();

    private final ThreadPoolExecutor passwordWorker = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(16));
    private final Set<UUID> pendingPasswordWork = new HashSet<>();
    private final Map<UUID, Long> protectedJoinAttempts = new LinkedHashMap<>();

    public TeamManager(DatabaseManager database, Plugin plugin) {
        this.database = database;
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    public void loadAllTeams() throws SQLException {
        Map<String, Team> loadedTeams = new HashMap<>();
        Map<UUID, Team> loadedMemberships = new HashMap<>();
        for (Team team : database.getAllTeams()) {
            if (!team.isMember(team.getOwner())) {
                throw new SQLException("Team has no owner in its membership: " + team.getName());
            }
            if (loadedTeams.putIfAbsent(team.getName().toLowerCase(Locale.ROOT), team) != null) {
                throw new SQLException("Conflicting team name: " + team.getName());
            }
            for (UUID memberUuid : team.getMembers()) {
                loadedMemberships.put(memberUuid, team);
            }
        }
        teamByName.clear();
        teamByName.putAll(loadedTeams);
        playerToTeam.clear();
        playerToTeam.putAll(loadedMemberships);
        logger.info("Loaded " + loadedTeams.size() + " teams from database.");
    }

    public void shutdownPasswords() {
        passwordWorker.shutdownNow();
        pendingPasswordWork.clear();
        protectedJoinAttempts.clear();
    }

    public Team getTeamOfPlayer(UUID playerUuid) {
        return playerToTeam.get(playerUuid);
    }

    public Team getTeamByName(String name) {
        return teamByName.get(name.toLowerCase(Locale.ROOT));
    }

    public Collection<Team> getAllTeams() {
        return Collections.unmodifiableCollection(teamByName.values());
    }

    public void createTeam(UUID owner, String name, String password, Consumer<String> reply) {
        if (pendingPasswordWork.contains(owner)) {
            reply.accept(WAIT_FOR_PASSWORD);
            return;
        }
        String error = validateCreate(owner, name);
        if (error != null) {
            reply.accept(error);
            return;
        }
        if (password == null || password.isEmpty()) {
            reply.accept(saveNewTeam(owner, name, null));
            return;
        }
        withPasswordWork(owner, () -> TeamPasswords.hash(password),
                hash -> reply.accept(saveNewTeam(owner, name, hash)), reply);
    }

    private String validateCreate(UUID owner, String name) {
        if (playerToTeam.containsKey(owner)) {
            return ALREADY_IN_TEAM;
        }
        if (!name.matches("^[a-zA-Z0-9_]+$")) {
            return "§cTeam name may only contain letters, numbers, and underscore.";
        }
        if (getTeamByName(name) != null) {
            return "§cA team with that name already exists.";
        }
        return null;
    }

    private String saveNewTeam(UUID owner, String name, String hash) {
        String error = validateCreate(owner, name);
        if (error != null) {
            return error;
        }
        String storageKey = name.toLowerCase(Locale.ROOT);
        try {
            database.createTeam(storageKey, name, hash, owner);
        } catch (SQLException failure) {
            logger.warning("Failed to save team to database: " + failure.getMessage());
            return "§cFailed to create team. Please try again later.";
        }

        Team team = new Team(storageKey, name, owner, hash);
        team.addMember(owner);
        teamByName.put(storageKey, team);
        playerToTeam.put(owner, team);
        String message = "§aTeam \"" + name + "\" has been created!";
        return hash == null ? message : message + " (with password)";
    }

    public void joinTeam(UUID player, String name, String password, Consumer<String> reply) {
        if (pendingPasswordWork.contains(player)) {
            reply.accept(WAIT_FOR_PASSWORD);
            return;
        }
        if (playerToTeam.containsKey(player)) {
            reply.accept(ALREADY_IN_TEAM);
            return;
        }
        Team team = getTeamByName(name);
        if (team == null) {
            reply.accept("§cTeam not found.");
            return;
        }

        String checkedHash = team.getPasswordHash();
        if (checkedHash == null) {
            reply.accept(saveMembership(player, team, null));
            return;
        }
        if (!allowProtectedJoin(player)) {
            reply.accept("§cWait two seconds between password attempts.");
            return;
        }
        if (password == null) {
            reply.accept("§cIncorrect password.");
            return;
        }

        withPasswordWork(player, () -> {
            if (!TeamPasswords.matches(password, checkedHash)) {
                return null;
            }
            return TeamPasswords.isLegacy(checkedHash) ? TeamPasswords.hash(password) : checkedHash;
        }, verifiedHash -> {
            if (verifiedHash == null) {
                reply.accept("§cIncorrect password.");
            } else if (getTeamByName(name) != team || !Objects.equals(checkedHash, team.getPasswordHash())) {
                reply.accept("§cThe team changed. Try joining again.");
            } else {
                String upgradedHash = verifiedHash.equals(checkedHash) ? null : verifiedHash;
                reply.accept(saveMembership(player, team, upgradedHash));
            }
        }, reply);
    }

    private String saveMembership(UUID player, Team team, String upgradedHash) {
        if (playerToTeam.containsKey(player)) {
            return ALREADY_IN_TEAM;
        }
        try {
            if (upgradedHash == null) {
                database.addMember(team.getStorageKey(), player);
            } else {
                database.joinAndUpgradePassword(team.getStorageKey(), player, upgradedHash);
                team.setPasswordHash(upgradedHash);
            }
        } catch (SQLException failure) {
            logger.warning("Failed to add member to database: " + failure.getMessage());
            return "§cFailed to join team. Please try again later.";
        }

        team.addMember(player);
        playerToTeam.put(player, team);
        broadcastToTeam(team, "§e" + getPlayerName(player) + " joined the team!", player);
        return "§aYou joined team \"" + team.getName() + "\"!";
    }

    public String leaveTeam(UUID player) {
        Team team = playerToTeam.get(player);
        if (team == null) {
            return NOT_IN_TEAM;
        }

        boolean lastMember = team.getMembers().size() == 1;
        UUID newOwner = null;
        if (!lastMember && team.getOwner().equals(player)) {
            newOwner = team.getMembers().stream().filter(member -> !member.equals(player)).findFirst().orElseThrow();
        }
        try {
            if (lastMember) {
                database.deleteTeam(team.getStorageKey());
            } else if (newOwner != null) {
                database.leaveAsOwner(team.getStorageKey(), player, newOwner);
            } else {
                database.removeMember(player);
            }
        } catch (SQLException failure) {
            logger.warning("Failed to leave team in database: " + failure.getMessage());
            return "§cFailed to leave team. Please try again later.";
        }

        team.removeMember(player);
        playerToTeam.remove(player);
        String name = team.getName();
        if (lastMember) {
            teamByName.remove(name.toLowerCase(Locale.ROOT));
            return "§aYou left team \"" + name + "\". The team was deleted because it has no members.";
        }
        if (newOwner != null) {
            team.setOwner(newOwner);
            notifyOwner(team, newOwner, "§eOwnership has been transferred to " + getPlayerName(newOwner) + ".");
        }
        broadcastToTeam(team, "§e" + getPlayerName(player) + " left the team.", null);
        return "§aYou left team \"" + name + "\".";
    }

    public String disbandTeam(UUID owner) {
        Team team = playerToTeam.get(owner);
        if (team == null) {
            return NOT_IN_TEAM;
        }
        if (!team.getOwner().equals(owner)) {
            return OWNER_ONLY;
        }
        try {
            database.deleteTeam(team.getStorageKey());
        } catch (SQLException failure) {
            logger.warning("Failed to delete team from database: " + failure.getMessage());
            return "§cFailed to disband team. Please try again later.";
        }

        String name = team.getName();
        teamByName.remove(name.toLowerCase(Locale.ROOT));
        team.getMembers().forEach(playerToTeam::remove);
        broadcastToTeam(team, "§cTeam \"" + name + "\" has been disbanded!", owner);
        return "§aTeam \"" + name + "\" has been disbanded.";
    }

    public String kickPlayer(UUID owner, String targetName) {
        Team team = playerToTeam.get(owner);
        if (team == null) {
            return NOT_IN_TEAM;
        }
        if (!team.getOwner().equals(owner)) {
            return OWNER_ONLY;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            return "§cPlayer not found or offline.";
        }
        UUID targetUuid = target.getUniqueId();
        if (targetUuid.equals(owner)) {
            return "§cYou cannot kick yourself. Use /team leave instead.";
        }
        if (!team.isMember(targetUuid)) {
            return "§cThat player is not a member of your team.";
        }
        try {
            database.removeMember(targetUuid);
        } catch (SQLException failure) {
            logger.warning("Failed to remove member from database: " + failure.getMessage());
            return "§cFailed to kick player. Please try again later.";
        }

        team.removeMember(targetUuid);
        playerToTeam.remove(targetUuid);
        target.sendMessage("§cYou have been kicked from team \"" + team.getName() + "\".");
        broadcastToTeam(team, "§e" + targetName + " has been kicked from the team.", null);
        return "§a" + targetName + " has been kicked from the team.";
    }

    public String transferOwnership(UUID owner, String targetName) {
        Team team = playerToTeam.get(owner);
        if (team == null) {
            return NOT_IN_TEAM;
        }
        if (!team.getOwner().equals(owner)) {
            return OWNER_ONLY;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            return "§cPlayer not found or offline.";
        }
        UUID targetUuid = target.getUniqueId();
        if (targetUuid.equals(owner)) {
            return "§cYou are already the owner.";
        }
        if (!team.isMember(targetUuid)) {
            return "§cThat player is not a member of your team.";
        }
        try {
            database.updateOwner(team.getStorageKey(), targetUuid);
        } catch (SQLException failure) {
            logger.warning("Failed to update owner in database: " + failure.getMessage());
            return "§cFailed to transfer ownership. Please try again later.";
        }

        team.setOwner(targetUuid);
        notifyOwner(team, targetUuid, "§eTeam ownership has been transferred to " + targetName + ".");
        return "§aOwnership of team \"" + team.getName() + "\" has been transferred to " + targetName + ".";
    }

    public void setTeamPassword(UUID owner, String password, Consumer<String> reply) {
        Team team = playerToTeam.get(owner);
        String error = checkOwner(team, owner);
        if (error != null) {
            reply.accept(error);
            return;
        }
        if (password.isEmpty()) {
            reply.accept("§cPassword must not be empty.");
            return;
        }

        String previousHash = team.getPasswordHash();
        withPasswordWork(owner, () -> TeamPasswords.hash(password), hash -> {
            if (playerToTeam.get(owner) != team || !team.getOwner().equals(owner)
                    || !Objects.equals(previousHash, team.getPasswordHash())) {
                reply.accept("§cThe team changed. Try setting the password again.");
            } else {
                reply.accept(savePassword(team, hash));
            }
        }, reply);
    }

    public String clearTeamPassword(UUID owner) {
        Team team = playerToTeam.get(owner);
        String error = checkOwner(team, owner);
        if (error != null) {
            return error;
        }
        if (pendingPasswordWork.contains(owner)) {
            return WAIT_FOR_PASSWORD;
        }
        return savePassword(team, null);
    }

    private String savePassword(Team team, String hash) {
        try {
            database.updatePassword(team.getStorageKey(), hash);
        } catch (SQLException failure) {
            logger.warning("Failed to update password in database: " + failure.getMessage());
            return "§cFailed to update password. Please try again later.";
        }
        team.setPasswordHash(hash);
        if (hash == null) {
            return "§aTeam password has been cleared. The team is now open for anyone to join.";
        }
        return "§aTeam password has been updated.";
    }

    private String checkOwner(Team team, UUID player) {
        if (team == null) {
            return NOT_IN_TEAM;
        }
        return team.getOwner().equals(player) ? null : OWNER_ONLY;
    }

    private boolean allowProtectedJoin(UUID player) {
        long now = System.nanoTime();
        Iterator<Long> attempts = protectedJoinAttempts.values().iterator();
        while (attempts.hasNext() && now - attempts.next() >= JOIN_COOLDOWN_NANOS) {
            attempts.remove();
        }
        return protectedJoinAttempts.putIfAbsent(player, now) == null;
    }

    private <T> void withPasswordWork(UUID player, Supplier<T> work, Consumer<T> success, Consumer<String> reply) {
        if (!pendingPasswordWork.add(player)) {
            reply.accept(WAIT_FOR_PASSWORD);
            return;
        }
        try {
            passwordWorker.execute(() -> {
                T result;
                try {
                    result = work.get();
                } catch (RuntimeException failure) {
                    logger.log(Level.SEVERE, "Team password computation failed", failure);
                    completePasswordWork(player, () -> reply.accept("§cPassword operation failed. Try again later."));
                    return;
                }
                completePasswordWork(player, () -> success.accept(result));
            });
        } catch (RejectedExecutionException busy) {
            pendingPasswordWork.remove(player);
            reply.accept("§cPassword operations are busy. Try again shortly.");
        }
    }

    private void completePasswordWork(UUID player, Runnable completion) {
        if (passwordWorker.isShutdown()) {
            return;
        }
        try {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (pendingPasswordWork.remove(player)) {
                    completion.run();
                }
            });
        } catch (IllegalPluginAccessException disabled) {
            if (plugin.isEnabled()) {
                throw disabled;
            }
        }
    }

    private void notifyOwner(Team team, UUID newOwner, String announcement) {
        Player player = Bukkit.getPlayer(newOwner);
        if (player != null && player.isOnline()) {
            player.sendMessage("§aYou are now the owner of team \"" + team.getName() + "\"!");
        }
        broadcastToTeam(team, announcement, null);
    }

    private void broadcastToTeam(Team team, String message, UUID excluded) {
        for (UUID uuid : team.getMembers()) {
            if (uuid.equals(excluded)) {
                continue;
            }
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                player.sendMessage(message);
            }
        }
    }

    private String getPlayerName(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        return player == null ? uuid.toString() : player.getName();
    }

    public boolean areInSameTeam(UUID first, UUID second) {
        Team team = playerToTeam.get(first);
        return team != null && team == playerToTeam.get(second);
    }
}
