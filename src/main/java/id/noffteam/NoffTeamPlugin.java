package id.noffteam;

import id.noffteam.command.TeamCommand;
import id.noffteam.database.DatabaseManager;
import id.noffteam.listener.FriendlyFireListener;
import id.noffteam.team.TeamManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.SQLException;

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
        try {
            databaseManager.connect();
        } catch (SQLException e) {
            getLogger().severe("Failed to connect to database: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Initialize TeamManager with database
        teamManager = new TeamManager(databaseManager, getLogger());

        // Load all teams from database into memory cache
        teamManager.loadAllTeams();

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
        // Close database connection
        if (databaseManager != null) {
            databaseManager.disconnect();
        }

        getLogger().info("NoffTeam plugin disabled.");
    }
}
