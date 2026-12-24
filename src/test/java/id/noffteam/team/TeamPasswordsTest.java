package id.noffteam.team;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import static org.junit.Assert.*;

public class TeamPasswordsTest {

    @Test
    public void samePasswordGetsDifferentSaltsAndStillVerifies() {
        String password = "example-team-password";
        String first = TeamPasswords.hash(password);
        String second = TeamPasswords.hash(password);

        assertNotEquals(first, second);
        assertFalse(TeamPasswords.isLegacy(first));
        assertTrue(TeamPasswords.matches(password, first));
        assertTrue(TeamPasswords.matches(password, second));
        assertFalse(TeamPasswords.matches("incorrect", first));
    }

    @Test
    public void acceptsLegacySha256AndRejectsMalformedHash() throws NoSuchAlgorithmException {
        String password = "legacy-team-password";
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
        String legacy = HexFormat.of().formatHex(digest);

        assertTrue(TeamPasswords.isLegacy(legacy));
        assertTrue(TeamPasswords.matches(password, legacy));
        assertFalse(TeamPasswords.matches("incorrect", legacy));
        assertFalse(TeamPasswords.matches(password, "pbkdf2-sha256-600000$0000$invalid"));
    }
}
