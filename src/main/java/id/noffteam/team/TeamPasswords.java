package id.noffteam.team;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;

final class TeamPasswords {

    private static final String PREFIX = "pbkdf2-sha256-600000$";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private TeamPasswords() {}

    static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return PREFIX + HEX.formatHex(salt) + "$" + HEX.formatHex(derive(password, salt));
    }

    static boolean isLegacy(String storedHash) {
        return storedHash.matches("[0-9a-f]{64}");
    }

    static boolean matches(String password, String storedHash) {
        try {
            if (isLegacy(storedHash)) {
                byte[] digest = MessageDigest.getInstance("SHA-256")
                        .digest(password.getBytes(StandardCharsets.UTF_8));
                return MessageDigest.isEqual(HEX.parseHex(storedHash), digest);
            }
            String[] parts = storedHash.split("\\$", -1);
            if (!storedHash.startsWith(PREFIX) || parts.length != 3
                    || parts[1].length() != SALT_BYTES * 2 || parts[2].length() != HASH_BYTES * 2) {
                return false;
            }
            byte[] salt = HEX.parseHex(parts[1]);
            byte[] expected = HEX.parseHex(parts[2]);
            return MessageDigest.isEqual(expected, derive(password, salt));
        } catch (IllegalArgumentException invalidHash) {
            return false;
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Password verification algorithm unavailable", failure);
        }
    }

    private static byte[] derive(String password, byte[] salt) {
        char[] characters = password.toCharArray();
        PBEKeySpec spec = new PBEKeySpec(characters, salt, ITERATIONS, HASH_BYTES * Byte.SIZE);
        Arrays.fill(characters, '\0');
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Password hashing algorithm unavailable", failure);
        } finally {
            spec.clearPassword();
        }
    }
}
