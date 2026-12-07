package ru.course;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.swing.*;
import java.awt.GridLayout;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Base64;
import java.util.Properties;

final class Auth {
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final int ITERATIONS = 120_000;
    private static final Path LEGACY_FILE = Path.of("users.properties");
    private static final SecureRandom RANDOM = new SecureRandom();

    private record Credentials(byte[] salt, byte[] passwordHash) {
    }

    private static byte[] hash(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    static void createUsersIfNeeded(Connection db)
            throws SQLException, IOException, GeneralSecurityException {
        try (Statement st = db.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS app_users (
                        username TEXT PRIMARY KEY,
                        salt BYTEA NOT NULL CHECK (octet_length(salt) = 16),
                        password_hash BYTEA NOT NULL CHECK (octet_length(password_hash) = 32)
                    )
                    """);
        }

        Credentials admin = findUser(db, "admin");
        Credentials viewer = findUser(db, "viewer");
        if (admin != null && viewer != null)
            return;

        Properties previousUsers = readLegacyUsers();
        if (admin == null)
            admin = initialCredentials("admin", previousUsers);
        if (viewer == null)
            viewer = initialCredentials("viewer", previousUsers);

        try (PreparedStatement st = db.prepareStatement("""
                INSERT INTO app_users (username, salt, password_hash)
                VALUES (?, ?, ?), (?, ?, ?)
                ON CONFLICT (username) DO NOTHING
                """)) {
            st.setString(1, "admin");
            st.setBytes(2, admin.salt());
            st.setBytes(3, admin.passwordHash());
            st.setString(4, "viewer");
            st.setBytes(5, viewer.salt());
            st.setBytes(6, viewer.passwordHash());
            st.executeUpdate();
        }
    }

    private static Properties readLegacyUsers() throws IOException {
        Properties users = new Properties();
        if (Files.notExists(LEGACY_FILE))
            return users;
        try (InputStream in = Files.newInputStream(LEGACY_FILE)) {
            users.load(in);
        }
        return users;
    }

    private static Credentials initialCredentials(String name, Properties previousUsers)
            throws IOException, GeneralSecurityException {
        String saved = previousUsers.getProperty(name);
        if (saved == null)
            return askForPassword(name);

        String[] parts = saved.split(":", -1);
        if (parts.length == 2) {
            try {
                byte[] salt = Base64.getDecoder().decode(parts[0]);
                byte[] passwordHash = Base64.getDecoder().decode(parts[1]);
                if (salt.length == SALT_BYTES && passwordHash.length == HASH_BITS / Byte.SIZE) {
                    return new Credentials(salt, passwordHash);
                }
            } catch (IllegalArgumentException e) {
                throw new IOException("Повреждена учётная запись " + name + " в users.properties.", e);
            }
        }
        throw new IOException("Повреждена учётная запись " + name + " в users.properties.");
    }

    private static Credentials askForPassword(String name) throws IOException, GeneralSecurityException {
        while (true) {
            JPasswordField first = new JPasswordField(18);
            JPasswordField repeat = new JPasswordField(18);
            JPanel panel = new JPanel(new GridLayout(2, 2));
            panel.add(new JLabel("Пароль " + name + " (от 8 символов)"));
            panel.add(first);
            panel.add(new JLabel("Повторите"));
            panel.add(repeat);
            if (JOptionPane.showConfirmDialog(null, panel, "Создание пользователя",
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
                throw new IOException("Создание пользователей отменено");
            }

            char[] password = first.getPassword();
            char[] repeated = repeat.getPassword();
            try {
                if (password.length >= 8 && Arrays.equals(password, repeated)) {
                    byte[] salt = new byte[SALT_BYTES];
                    RANDOM.nextBytes(salt);
                    return new Credentials(salt, hash(password, salt));
                }
            } finally {
                Arrays.fill(password, '\0');
                Arrays.fill(repeated, '\0');
                first.setText("");
                repeat.setText("");
            }
            JOptionPane.showMessageDialog(null, "Пароли должны совпадать и содержать не менее 8 символов.");
        }
    }

    private static Credentials findUser(Connection db, String name) throws SQLException {
        try (PreparedStatement st = db.prepareStatement(
                "SELECT salt, password_hash FROM app_users WHERE username = ?")) {
            st.setString(1, name);
            try (ResultSet row = st.executeQuery()) {
                if (row.next()) {
                    return new Credentials(row.getBytes("salt"), row.getBytes("password_hash"));
                }
                return null;
            }
        }
    }

    static boolean verifyPassword(Connection db, String name, char[] password)
            throws SQLException, GeneralSecurityException {
        Credentials saved = findUser(db, name);
        return saved != null && MessageDigest.isEqual(saved.passwordHash(), hash(password, saved.salt()));
    }

    static String login(Connection db) throws SQLException, GeneralSecurityException {
        while (true) {
            JComboBox<String> names = new JComboBox<>(new String[] { "admin", "viewer" });
            JPasswordField password = new JPasswordField(18);
            JPanel panel = new JPanel(new GridLayout(2, 2));
            panel.add(new JLabel("Пользователь"));
            panel.add(names);
            panel.add(new JLabel("Пароль"));
            panel.add(password);
            if (JOptionPane.showConfirmDialog(null, panel, "Вход",
                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
                return null;
            String name = (String) names.getSelectedItem();
            char[] entered = password.getPassword();
            try {
                if (verifyPassword(db, name, entered))
                    return name;
            } finally {
                Arrays.fill(entered, '\0');
                password.setText("");
            }
            JOptionPane.showMessageDialog(null, "Неверный пароль.");
        }
    }
}
