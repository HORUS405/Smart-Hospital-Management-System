package com.hospital.auth;

import com.hospital.exception.UnauthorizedActionException;

/**
 * Helper used by RBAC Protection Proxies to enforce role-based permissions cleanly.
 */
public final class PermissionChecker {
    private PermissionChecker() {
    }

    public static void requirePermission(UserSession session, Permission permission, String actionDescription) {
        User user = session.requireCurrentUser();
        if (!user.hasPermission(permission)) {
            throw new UnauthorizedActionException(
                    "Access denied: Role '" + user.getRole().getDisplayName()
                            + "' is not permitted to " + actionDescription + ".");
        }
    }
}
