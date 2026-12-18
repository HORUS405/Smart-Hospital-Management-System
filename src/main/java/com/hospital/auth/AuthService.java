package com.hospital.auth;

import com.hospital.exception.UnauthorizedActionException;
import com.hospital.exception.ValidationException;
import com.hospital.persistence.Repository;
import com.hospital.util.IdGenerator;
import com.hospital.util.ValidationUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Handles authentication, password hashing, user registration, and session management (SRP).
 */
public class AuthService {
    private static final String SALT = "SHMS_ALEX_2026_";
    private final Repository<UserAccount, String> userRepository;
    private final UserSession session;

    public AuthService(Repository<UserAccount, String> userRepository, UserSession session) {
        this.userRepository = userRepository;
        this.session = session;
    }

    public User login(String username, String password) {
        String cleanUsername = ValidationUtil.requireNonBlank(username, "Username");
        String cleanPassword = ValidationUtil.requireNonBlank(password, "Password");

        Optional<UserAccount> match = userRepository.findBy(
                u -> u.getUsername() != null && u.getUsername().equalsIgnoreCase(cleanUsername)
        ).stream().findFirst();

        if (match.isEmpty()) {
            throw new UnauthorizedActionException("Invalid username or password.");
        }
        UserAccount account = match.get();
        if (!account.isActive()) {
            throw new UnauthorizedActionException("This user account has been deactivated.");
        }
        String hashed = hashPassword(cleanPassword);
        if (!hashed.equals(account.getPasswordHash())) {
            throw new UnauthorizedActionException("Invalid username or password.");
        }
        User user = UserFactory.buildUser(account);
        session.setCurrentUser(user);
        return user;
    }

    public void logout() {
        session.clear();
    }

    public UserAccount createUserAccount(String username, String rawPassword, String fullName,
                                         Role role, String linkedDoctorId) {
        String cleanUser = ValidationUtil.requireNonBlank(username, "Username");
        String cleanPass = ValidationUtil.requireNonBlank(rawPassword, "Password");
        String cleanName = ValidationUtil.requireNonBlank(fullName, "Full name");
        ValidationUtil.requireNonNull(role, "Role");

        if (cleanPass.length() < 4) {
            throw new ValidationException("Password must be at least 4 characters.");
        }
        boolean exists = !userRepository.findBy(
                u -> u.getUsername() != null && u.getUsername().equalsIgnoreCase(cleanUser)
        ).isEmpty();
        if (exists) {
            throw new ValidationException("Username '" + cleanUser + "' is already taken.");
        }

        List<String> ids = userRepository.findAll().stream()
                .map(UserAccount::getId)
                .collect(Collectors.toList());
        String id = IdGenerator.nextId("USR", ids);
        UserAccount account = new UserAccount(id, cleanUser, hashPassword(cleanPass), cleanName,
                role, linkedDoctorId, true);
        return userRepository.save(account);
    }

    public List<UserAccount> getAllAccounts() {
        return userRepository.findAll();
    }

    public UserSession getSession() {
        return session;
    }

    public static String hashPassword(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((SALT + rawPassword).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
