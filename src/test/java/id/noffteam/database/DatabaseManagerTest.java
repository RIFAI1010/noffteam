package id.noffteam.database;

import id.noffteam.team.Team;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.Assert.*;

public class DatabaseManagerTest {

    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private final UUID owner = UUID.randomUUID();
    private final UUID member = UUID.randomUUID();
    private DatabaseManager database;
    private String jdbcUrl;

    @Before
    public void connect() throws SQLException {
        File data = folder.getRoot();
        jdbcUrl = "jdbc:sqlite:" + new File(data, "teams.db").getAbsolutePath();
        database = new DatabaseManager(data, Logger.getLogger(getClass().getName()));
        database.connect();
        database.createTeam("Inca", "Inca", "previous", owner);
    }

    @After
    public void disconnect() {
        database.disconnect();
    }

    @Test
    public void ownerDepartureRollsBackIfOwnerCannotBeSaved() throws SQLException {
        database.addMember("INCA", member);
        execute("""
                CREATE TRIGGER reject_owner BEFORE UPDATE OF owner_uuid ON teams
                BEGIN SELECT RAISE(ABORT, 'test owner write failure'); END
                """);

        assertThrows(SQLException.class, () -> database.leaveAsOwner("inca", owner, member));
        Team unchanged = database.getAllTeams().getFirst();
        assertEquals(owner, unchanged.getOwner());
        assertEquals(Set.of(owner, member), unchanged.getMembers());

        execute("DROP TRIGGER reject_owner");
        database.leaveAsOwner("inca", owner, member);
        Team changed = database.getAllTeams().getFirst();
        assertEquals(member, changed.getOwner());
        assertEquals(Set.of(member), changed.getMembers());
    }

    @Test
    public void deletionPreservesMembershipOnFailureAndCascadesOnSuccess() throws SQLException {
        database.addMember("inca", member);
        execute("""
                CREATE TRIGGER reject_delete BEFORE DELETE ON teams
                BEGIN SELECT RAISE(ABORT, 'test delete failure'); END
                """);

        assertThrows(SQLException.class, () -> database.deleteTeam("inca"));
        assertEquals(Set.of(owner, member), database.getAllTeams().getFirst().getMembers());

        execute("DROP TRIGGER reject_delete");
        database.deleteTeam("inca");
        assertTrue(database.getAllTeams().isEmpty());
        assertFalse(database.playerHasTeam(owner));
        assertFalse(database.playerHasTeam(member));
    }

    @Test
    public void passwordUpgradeAndJoinCommitTogether() throws SQLException {
        execute("""
                CREATE TRIGGER reject_hash BEFORE UPDATE OF password_hash ON teams
                BEGIN SELECT RAISE(ABORT, 'test password write failure'); END
                """);

        assertThrows(SQLException.class, () -> database.joinAndUpgradePassword("inca", member, "new"));
        assertFalse(database.playerHasTeam(member));
        assertEquals("previous", database.getAllTeams().getFirst().getPasswordHash());

        execute("DROP TRIGGER reject_hash");
        database.joinAndUpgradePassword("inca", member, "new");
        assertTrue(database.playerHasTeam(member));
        assertEquals("new", database.getAllTeams().getFirst().getPasswordHash());
    }

    @Test
    public void readsLegacyTeamStorageKeyAndUsesItForWrites() throws SQLException {
        execute("INSERT INTO teams VALUES ('\u0131ndigo', 'Indigo', NULL, '" + member + "')");
        database.addMember("\u0131ndigo", member);
        Team legacy = database.getAllTeams().stream().filter(team -> team.getOwner().equals(member))
                .findFirst().orElseThrow();

        assertEquals("\u0131ndigo", legacy.getStorageKey());
        database.updatePassword(legacy.getStorageKey(), "new");
        database.deleteTeam(legacy.getStorageKey());
        assertFalse(database.playerHasTeam(member));
    }

    @Test
    public void malformedMembershipFailsLoad() throws SQLException {
        execute("INSERT INTO team_members VALUES ('invalid-uuid', 'inca')");
        assertThrows(SQLException.class, database::getAllTeams);
    }

    private void execute(String sql) throws SQLException {
        try (var connection = DriverManager.getConnection(jdbcUrl);
             var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
