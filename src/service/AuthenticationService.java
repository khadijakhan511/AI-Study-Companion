package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import exception.StudentNotFoundException;
import storage.PipeFormat;
import util.LoggerUtil;

/** Local account store: salted SHA-256 password hashes in data/users.txt. */
public class AuthenticationService {

    /** One stored account. */
    public static final class Account {
        public final String id, name, email, salt, hash;

        Account(String id, String name, String email, String salt, String hash) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.salt = salt;
            this.hash = hash;
        }
    }

    private final Path file;
    private final Map<String, Account> accounts = new LinkedHashMap<>();

    public AuthenticationService(Path dataDirectory) throws IOException {
        Files.createDirectories(dataDirectory);
        this.file = dataDirectory.resolve("users.txt");
        load();
    }

    public boolean hasAccounts() { return !accounts.isEmpty(); }

    public boolean exists(String id) { return accounts.containsKey(key(id)); }

    public Account register(String id, String name, String email, String password) throws IOException {
        id = id == null ? "" : id.trim();
        if (id.length() < 3 || !id.matches("[A-Za-z0-9_.-]+")) {
            throw new IllegalArgumentException("Student ID must be at least 3 characters (letters, digits, - _ .).");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (email != null && !email.trim().isEmpty() && !email.contains("@")) {
            throw new IllegalArgumentException("Email must contain '@'.");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        if (exists(id)) {
            throw new IllegalArgumentException("This Student ID is already registered.");
        }
        byte[] saltBytes = new byte[12];
        new SecureRandom().nextBytes(saltBytes);
        String salt = java.util.Base64.getEncoder().encodeToString(saltBytes);
        Account a = new Account(id, name.trim(), email == null ? "" : email.trim(), salt, hash(salt, password));
        accounts.put(key(id), a);
        save();
        LoggerUtil.logInfo("New student registered: " + id);
        return a;
    }

    /** Returns the account on success; throws if the id is unknown; returns null for a wrong password. */
    public Account login(String id, String password) {
        Account a = accounts.get(key(id));
        if (a == null) {
            LoggerUtil.logError("Login failed: unknown id " + id);
            throw new StudentNotFoundException("No account found for ID: " + id);
        }
        if (!a.hash.equals(hash(a.salt, password == null ? "" : password))) {
            LoggerUtil.logError("Login failed: wrong password for " + id);
            return null;
        }
        LoggerUtil.logInfo("Student logged in: " + id);
        return a;
    }

    private String key(String id) { return id == null ? "" : id.trim().toLowerCase(); }

    private static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((salt + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private void save() throws IOException {
        List<String> lines = new ArrayList<>();
        for (Account a : accounts.values()) lines.add(PipeFormat.join(a.id, a.name, a.email, a.salt, a.hash));
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    private void load() throws IOException {
        accounts.clear();
        if (!Files.exists(file)) return;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.trim().isEmpty()) continue;
            String[] f = PipeFormat.split(line);
            if (f.length >= 5) accounts.put(key(f[0]), new Account(f[0], f[1], f[2], f[3], f[4]));
        }
    }
}
