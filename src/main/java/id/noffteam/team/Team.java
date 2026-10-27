package id.noffteam.team;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Model data untuk sebuah tim.
 */
public class Team {

    private final String name;
    private String passwordHash; // null = tanpa password
    private UUID owner;
    private final Set<UUID> members;

    /**
     * Membuat tim baru (untuk create command).
     *
     * @param name     Nama tim
     * @param owner    UUID pemain yang membuat tim (otomatis jadi member)
     * @param password Password plain text (null jika tanpa password)
     */
    public Team(String name, UUID owner, String password) {
        this.name = name;
        this.owner = owner;
        this.members = new HashSet<>();
        this.members.add(owner);

        if (password != null && !password.isEmpty()) {
            this.passwordHash = hashPassword(password);
        } else {
            this.passwordHash = null;
        }
    }

    /**
     * Membuat tim dari data database (untuk load saat startup).
     *
     * @param name         Nama tim
     * @param owner        UUID owner
     * @param passwordHash Password hash (sudah di-hash, atau null)
     * @param fromDatabase Flag untuk membedakan dengan constructor utama
     */
    public Team(String name, UUID owner, String passwordHash, boolean fromDatabase) {
        this.name = name;
        this.owner = owner;
        this.members = new HashSet<>();
        // Saat load dari DB, members akan di-add terpisah via addMember()
        // Owner juga akan di-add dari tabel team_members

        if (fromDatabase) {
            // Password sudah dalam bentuk hash
            this.passwordHash = passwordHash;
        } else {
            // Fallback: hash password
            if (passwordHash != null && !passwordHash.isEmpty()) {
                this.passwordHash = hashPassword(passwordHash);
            } else {
                this.passwordHash = null;
            }
        }
    }

    public String getName() {
        return name;
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public Set<UUID> getMembers() {
        return Collections.unmodifiableSet(members);
    }

    public void addMember(UUID uuid) {
        members.add(uuid);
    }

    public void removeMember(UUID uuid) {
        members.remove(uuid);
    }

    public boolean isMember(UUID uuid) {
        return members.contains(uuid);
    }

    public boolean isEmpty() {
        return members.isEmpty();
    }

    public boolean hasPassword() {
        return passwordHash != null;
    }

    /**
     * Mendapatkan password hash untuk disimpan ke database.
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * Mengecek apakah password input cocok dengan password tim.
     *
     * @param input Password yang dimasukkan pemain
     * @return true jika cocok, false jika tidak
     */
    public boolean checkPassword(String input) {
        if (passwordHash == null) {
            return true; // Tidak ada password = selalu cocok
        }
        return passwordHash.equals(hashPassword(input));
    }

    public void setPassword(String password) {
        if (password != null && !password.isEmpty()) {
            this.passwordHash = hashPassword(password);
        }
    }

    public void clearPassword() {
        this.passwordHash = null;
    }

    /**
     * Hash password menggunakan SHA-256.
     */
    private static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 tidak tersedia", e);
        }
    }
}
