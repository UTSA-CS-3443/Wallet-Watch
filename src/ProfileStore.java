import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Properties;

/** A single local profile for this course prototype; no online accounts or email service. */
public class ProfileStore {
    public record Profile(String name, String email) { }

    private static final int ITERATIONS = 180_000;
    private final Path file = Paths.get("data", "profile.properties");
    private final Properties values = new Properties();

    public ProfileStore() {
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                values.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Could not read profile data.", e);
            }
        }
    }

    public boolean hasAccount() {
        return values.containsKey("passwordHash") && values.containsKey("salt");
    }

    public Profile profile() {
        return new Profile(values.getProperty("name", ""), values.getProperty("email", ""));
    }

    public void createAccount(String name, String email, char[] password) {
        if (hasAccount()) {
            throw new IllegalArgumentException("A local account already exists. Please sign in.");
        }
        validateDetails(name, email);
        if (password.length < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] digest = derive(password, salt);
        values.setProperty("name", name.trim());
        values.setProperty("email", email.trim().toLowerCase());
        values.setProperty("salt", Base64.getEncoder().encodeToString(salt));
        values.setProperty("passwordHash", Base64.getEncoder().encodeToString(digest));
        persist();
    }

    public boolean authenticate(String email, char[] password) {
        if (!hasAccount() || email == null ||
                !values.getProperty("email", "").equalsIgnoreCase(email.trim())) {
            return false;
        }
        byte[] salt = Base64.getDecoder().decode(values.getProperty("salt"));
        byte[] expected = Base64.getDecoder().decode(values.getProperty("passwordHash"));
        byte[] actual = derive(password, salt);
        return MessageDigest.isEqual(expected, actual);
    }

    public void updateProfile(String name, String email) {
        if (!hasAccount()) {
            throw new IllegalArgumentException("Create a local account to save a profile.");
        }
        validateDetails(name, email);
        values.setProperty("name", name.trim());
        values.setProperty("email", email.trim().toLowerCase());
        persist();
    }

    private static void validateDetails(String name, String email) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter your name.");
        }
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
    }

    private static byte[] derive(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Password verification is unavailable.", e);
        } finally {
            spec.clearPassword();
        }
    }

    private void persist() {
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                values.store(out, "WalletWatch local profile");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not save profile data.", e);
        }
    }

    public void clearAccount() {
        try {
            Files.deleteIfExists(file);
            values.clear();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not reset the account.", e
            );
        }
    }

}
