package id.noffteam;

import id.noffteam.command.TeamCommand;
import id.noffteam.database.DatabaseManager;
import id.noffteam.listener.FriendlyFireListener;
import id.noffteam.team.TeamManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;
import java.util.logging.Level;

/**
 * Main plugin class for NoffTeam.
 * Wires DatabaseManager, TeamManager, TeamCommand, and FriendlyFireListener together.
 */
public class NoffTeamPlugin extends JavaPlugin {

    private DatabaseManager databaseManager;
    private TeamManager teamManager;

    @Override
    public void onEnable() {
        // Initialize DatabaseManager and connect to SQLite
        databaseManager = new DatabaseManager(getDataFolder(), getLogger());
        teamManager = new TeamManager(databaseManager, this);
        try {
            databaseManager.connect();
            teamManager.loadAllTeams();
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Failed to initialize NoffTeam storage", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Register /team command
        TeamCommand teamCommand = new TeamCommand(teamManager);
        PluginCommand command = getCommand("team");
        if (command != null) {
            command.setExecutor(teamCommand);
            command.setTabCompleter(teamCommand);
        }

        // Register event listeners
        getServer().getPluginManager().registerEvents(
                new FriendlyFireListener(teamManager), this
        );

        getLogger().info("NoffTeam plugin enabled!");
    }

    @Override
    public void onDisable() {
        if (teamManager != null) {
            teamManager.shutdownPasswords();
        }
        // Close database connection
        if (databaseManager != null) {
            databaseManager.disconnect();
        }

        getLogger().info("NoffTeam plugin disabled.");
    }
}
