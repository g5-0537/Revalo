package revalo.dao;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import revalo.Database;
import revalo.model.User;

/** Creates accounts and verifies logins using salted PBKDF2 password hashes. */
public class UserDao {
    private static final int ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    public void create(String companyName, String username, String email, String contactNumber,
                       String location, char[] password, String role)
            throws SQLException {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltText = Base64.getEncoder().encodeToString(salt);
        String hashText = hash(password, salt);
        String sql = "INSERT INTO users(company_name,username,email,contact_number,location,password_hash,password_salt,role) VALUES(?,?,?,?,?,?,?,?)";
        try (Connection c = Database.connect(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, companyName);
            p.setString(2, username);
            p.setString(3, email);
            p.setString(4, contactNumber);
            p.setString(5, location);
            p.setString(6, hashText);
            p.setString(7, saltText);
            p.setString(8, role);
            p.executeUpdate();
        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }

    public User authenticate(String username, char[] password) throws SQLException {
        String sql = "SELECT user_id,company_name,username,email,contact_number,location,password_hash,password_salt,role FROM users WHERE username=?";
        try (Connection c = Database.connect(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                String saltText = r.getString("password_salt");
                String expected = r.getString("password_hash");
                String actual = hash(password, Base64.getDecoder().decode(saltText));
                if (!MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        actual.getBytes(java.nio.charset.StandardCharsets.UTF_8))) return null;
                return new User(r.getLong("user_id"), r.getString("company_name"),
                        r.getString("username"), r.getString("email"), r.getString("contact_number"),
                        r.getString("location"), expected, saltText, r.getString("role"));
            }
        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }

    private static String hash(char[] password, byte[] salt) throws SQLException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
        try {
            byte[] encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(encoded);
        } catch (Exception e) {
            throw new SQLException("Could not securely process password.", e);
        } finally {
            spec.clearPassword();
        }
    }
}
