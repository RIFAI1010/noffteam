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
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException failure) {
            throw new SQLException("SQLite JDBC driver unavailable", failure);
        }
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
            try (ResultSet setting = stmt.executeQuery("PRAGMA foreign_keys")) {
                if (!setting.next() || setting.getInt(1) != 1) {
                    throw new SQLException("SQLite foreign keys could not be enabled");
                }
            }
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

        inTransaction(() -> {
            // Insert tim
            try (PreparedStatement ps = connection.prepareStatement(insertTeam)) {
                ps.setString(1, name.toLowerCase(Locale.ROOT));
                ps.setString(2, displayName);
                ps.setString(3, passwordHash);
                ps.setString(4, ownerUuid.toString());
                ps.executeUpdate();
            }

            // Insert owner sebagai member
            try (PreparedStatement ps = connection.prepareStatement(insertMember)) {
                ps.setString(1, ownerUuid.toString());
                ps.setString(2, name.toLowerCase(Locale.ROOT));
                ps.executeUpdate();
            }

        });
    }

    /**
     * Menghapus tim dari database (cascade delete members).
     */
    public void deleteTeam(String teamName) throws SQLException {
        String deleteTeam = "DELETE FROM teams WHERE name = ?";
        try (PreparedStatement ps = connection.prepareStatement(deleteTeam)) {
            ps.setString(1, teamName.toLowerCase(Locale.ROOT));
            requireOneRow(ps);
        }
    }

    public void leaveAsOwner(String teamKey, UUID departingOwner, UUID newOwner) throws SQLException {
        inTransaction(() -> {
            removeMember(departingOwner);
            updateOwner(teamKey, newOwner);
        });
    }

    public void joinAndUpgradePassword(String teamKey, UUID playerUuid, String passwordHash) throws SQLException {
        inTransaction(() -> {
            addMember(teamKey, playerUuid);
            updatePassword(teamKey, passwordHash);
        });
    }

    private void inTransaction(SqlOperation operation) throws SQLException {
        try (Statement transaction = connection.createStatement()) {
            transaction.execute("BEGIN IMMEDIATE");
            try {
                operation.run();
                transaction.execute("COMMIT");
            } catch (SQLException | RuntimeException failure) {
                try {
                    transaction.execute("ROLLBACK");
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                    disconnect();
                }
                throw failure;
            }
        }
    }

    @FunctionalInterface
    private interface SqlOperation {
        void run() throws SQLException;
    }

    private static void requireOneRow(PreparedStatement statement) throws SQLException {
        if (statement.executeUpdate() != 1) {
            throw new SQLException("Expected exactly one database row to change");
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
            ps.setString(2, teamName.toLowerCase(Locale.ROOT));
            requireOneRow(ps);
        }
    }

    /**
     * Menghapus anggota dari tim.
     */
    public void removeMember(UUID playerUuid) throws SQLException {
        String sql = "DELETE FROM team_members WHERE player_uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            requireOneRow(ps);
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
            ps.setString(2, teamName.toLowerCase(Locale.ROOT));
            requireOneRow(ps);
        }
    }

    /**
     * Mengubah password tim.
     */
    public void updatePassword(String teamName, String passwordHash) throws SQLException {
        String sql = "UPDATE teams SET password_hash = ? WHERE name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, teamName.toLowerCase(Locale.ROOT));
            requireOneRow(ps);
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
                UUID ownerUuid = readUuid(rs, "owner_uuid");

                Team team = new Team(name, displayName, ownerUuid, passwordHash);
                teams.put(name, team);
            }
        }

        // Load semua members
        String selectMembers = "SELECT player_uuid, team_name FROM team_members";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(selectMembers)) {
            while (rs.next()) {
                UUID playerUuid = readUuid(rs, "player_uuid");
                String teamName = rs.getString("team_name");

                Team team = teams.get(teamName);
                if (team == null) {
                    throw new SQLException("Membership references missing team: " + teamName);
                }
                team.addMember(playerUuid);
            }
        }

        return new ArrayList<>(teams.values());
    }

    private static UUID readUuid(ResultSet row, String column) throws SQLException {
        String value = row.getString(column);
        try {
            UUID uuid = UUID.fromString(value);
            if (!uuid.toString().equals(value)) {
                throw new IllegalArgumentException("Expected canonical UUID");
            }
            return uuid;
        } catch (IllegalArgumentException | NullPointerException failure) {
            throw new SQLException("Invalid UUID in " + column, failure);
        }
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
            ps.setString(1, teamName.toLowerCase(Locale.ROOT));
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
            ps.setString(1, teamName.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }
}
