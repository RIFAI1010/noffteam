package id.noffteam.team;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Team {

    private final String storageKey;
    private final String name;
    private String passwordHash;
    private UUID owner;
    private final Set<UUID> members = new HashSet<>();

    public Team(String storageKey, String name, UUID owner, String passwordHash) {
        this.storageKey = storageKey;
        this.name = name;
        this.owner = owner;
        this.passwordHash = passwordHash;
    }

    public String getStorageKey() {
        return storageKey;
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

    public boolean hasPassword() {
        return passwordHash != null;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
