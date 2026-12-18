package com.hospital.auth;

import com.hospital.exception.UnauthorizedActionException;

import java.util.Optional;

/**
 * Holds the authenticated user for the current application session.
 * Injected via constructor dependency injection (DIP) rather than a global Singleton.
 */
public class UserSession {
    private User currentUser;

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    public User requireCurrentUser() {
        if (currentUser == null) {
            throw new UnauthorizedActionException("No authenticated user in the current session.");
        }
        return currentUser;
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public void clear() {
        this.currentUser = null;
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }

    public String getCurrentActorName() {
        return currentUser != null ? currentUser.getFullName() + " (" + currentUser.getRole().getDisplayName() + ")" : "System";
    }
}
