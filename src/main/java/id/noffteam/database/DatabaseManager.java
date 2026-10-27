package id.noffteam.database;

import id.noffteam.team.Team;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.logging.Logger;

/**
 * Manages SQLite database connection and operations for team storage.
 */
public class DatabaseManager {

    private final Logger logger;
    private Connection connection;
    private final File databaseFile;

    public DatabaseManager(File dataFolder, Logger logger) {
        this.logger = logger;
        this.databaseFile = new File(dataFolder, "teams.db");

        // Ensure plugin folder exists
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    /**
     * Opens a connection to the database and creates tables if they don't exist.
     */
    public void connect() throws SQLException {
        String url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
        connection = DriverManager.getConnection(url);
        logger.info("Connected to SQLite database: " + databaseFile.getName());

        createTables();
    }

    /**
     * Closes the database connection.
     */
    public void disconnect() {
        if (connection != null) {
            try {
                connection.close();
                logger.info("Database connection closed.");
            } catch (SQLException e) {
                logger.warning("Failed to close database connection: " + e.getMessage());
            }
        }
    }

    /**
     * Creates teams and team_members tables if they don't exist.
     */
    private void createTables() throws SQLException {
        String createTeamsTable = """
            CREATE TABLE IF NOT EXISTS teams (
                name TEXT PRIMARY KEY,
                display_name TEXT NOT NULL,
                password_hash TEXT,
                owner_uuid TEXT NOT NULL
            )
            """;

        String createMembersTable = """
            CREATE TABLE IF NOT EXISTS team_members (
                player_uuid TEXT PRIMARY KEY,
                team_name TEXT NOT NULL,
                FOREIGN KEY (team_name) REFERENCES teams(name) ON DELETE CASCADE
            )
            """;

        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute(createTeamsTable);
            stmt.execute(createMembersTable);
        }

        logger.info("Database tables are ready.");
    }

    // ======================== CREATE ========================

    /**
     * Menyimpan tim baru ke database.
     */
    public void createTeam(String name, String displayName, String passwordHash, UUID ownerUuid) throws SQLException {
        String insertTeam = "INSERT INTO teams (name, display_name, password_hash, owner_uuid) VALUES (?, ?, ?, ?)";
        String insertMember = "INSERT INTO team_members (player_uuid, team_name) VALUES (?, ?)";

        connection.setAutoCommit(false);
        try {
            // Insert tim
            try (PreparedStatement ps = connection.prepareStatement(insertTeam)) {
                ps.setString(1, name.toLowerCase());
                ps.setString(2, displayName);
                ps.setString(3, passwordHash);
                ps.setString(4, ownerUuid.toString());
                ps.executeUpdate();
            }

            // Insert owner sebagai member
            try (PreparedStatement ps = connection.prepareStatement(insertMember)) {
                ps.setString(1, ownerUuid.toString());
                ps.setString(2, name.toLowerCase());
                ps.executeUpdate();
            }

            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    /**
     * Menghapus tim dari database (cascade delete members).
     */
    public void deleteTeam(String teamName) throws SQLException {
        // Hapus members dulu (untuk database yang tidak support CASCADE)
        String deleteMembers = "DELETE FROM team_members WHERE team_name = ?";
        try (PreparedStatement ps = connection.prepareStatement(deleteMembers)) {
            ps.setString(1, teamName.toLowerCase());
            ps.executeUpdate();
        }

        // Hapus tim
        String deleteTeam = "DELETE FROM teams WHERE name = ?";
        try (PreparedStatement ps = connection.prepareStatement(deleteTeam)) {
            ps.setString(1, teamName.toLowerCase());
            ps.executeUpdate();
        }
    }

    // ======================== MEMBER OPERATIONS ========================

    /**
     * Menambahkan anggota ke tim.
     */
    public void addMember(String teamName, UUID playerUuid) throws SQLException {
        String sql = "INSERT INTO team_members (player_uuid, team_name) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, teamName.toLowerCase());
            ps.executeUpdate();
        }
    }

    /**
     * Menghapus anggota dari tim.
     */
    public void removeMember(UUID playerUuid) throws SQLException {
        String sql = "DELETE FROM team_members WHERE player_uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            ps.executeUpdate();
        }
    }

    // ======================== UPDATE OPERATIONS ========================

    /**
     * Mengubah owner tim.
     */
    public void updateOwner(String teamName, UUID newOwnerUuid) throws SQLException {
        String sql = "UPDATE teams SET owner_uuid = ? WHERE name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, newOwnerUuid.toString());
            ps.setString(2, teamName.toLowerCase());
            ps.executeUpdate();
        }
    }

    /**
     * Mengubah password tim.
     */
    public void updatePassword(String teamName, String passwordHash) throws SQLException {
        String sql = "UPDATE teams SET password_hash = ? WHERE name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, teamName.toLowerCase());
            ps.executeUpdate();
        }
    }

    // ======================== QUERY OPERATIONS ========================

    /**
     * Mengambil semua tim dari database.
     */
    public List<Team> getAllTeams() throws SQLException {
        Map<String, Team> teams = new HashMap<>();

        // Load semua tim
        String selectTeams = "SELECT name, display_name, password_hash, owner_uuid FROM teams";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(selectTeams)) {
            while (rs.next()) {
                String name = rs.getString("name");
                String displayName = rs.getString("display_name");
                String passwordHash = rs.getString("password_hash");
                UUID ownerUuid = UUID.fromString(rs.getString("owner_uuid"));

                Team team = new Team(displayName, ownerUuid, passwordHash, true);
                teams.put(name, team);
            }
        }

        // Load semua members
        String selectMembers = "SELECT player_uuid, team_name FROM team_members";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(selectMembers)) {
            while (rs.next()) {
                UUID playerUuid = UUID.fromString(rs.getString("player_uuid"));
                String teamName = rs.getString("team_name");

                Team team = teams.get(teamName);
                if (team != null) {
                    team.addMember(playerUuid);
                }
            }
        }

        return new ArrayList<>(teams.values());
    }

    /**
     * Mendapatkan nama tim dari pemain (untuk lookup cepat).
     */
    public String getTeamNameOfPlayer(UUID playerUuid) throws SQLException {
        String sql = "SELECT team_name FROM team_members WHERE player_uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("team_name");
                }
            }
        }
        return null;
    }

    /**
     * Mengecek apakah tim dengan nama tertentu ada.
     */
    public boolean teamExists(String teamName) throws SQLException {
        String sql = "SELECT 1 FROM teams WHERE name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, teamName.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Mengecek apakah pemain sudah ada di tim.
     */
    public boolean playerHasTeam(UUID playerUuid) throws SQLException {
        String sql = "SELECT 1 FROM team_members WHERE player_uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Menghitung jumlah anggota tim.
     */
    public int getMemberCount(String teamName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM team_members WHERE team_name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, teamName.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }
}
