package com.hospital.auth;

/**
 * Persisted user account record stored in {@code users.json}.
 * Converted into a role-specific {@link User} subclass by {@link UserFactory} (Factory Method).
 */
public class UserAccount {
    private String id;
    private String username;
    private String passwordHash;
    private String fullName;
    private Role role;
    private String linkedDoctorId;
    private boolean active;

    public UserAccount() {
    }

    public UserAccount(String id, String username, String passwordHash, String fullName,
                       Role role, String linkedDoctorId, boolean active) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.linkedDoctorId = linkedDoctorId;
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getLinkedDoctorId() {
        return linkedDoctorId;
    }

    public void setLinkedDoctorId(String linkedDoctorId) {
        this.linkedDoctorId = linkedDoctorId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
