package dao;

import db.DBConnection;
import model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;

/**
 * Data Access Object for User authentication operations.
 * Handles registration and login with SHA-256 password hashing.
 */
public class UserDAO {

    // -------------------------------------------------------
    // Register a new user
    // -------------------------------------------------------
    /**
     * Registers a new user.
     * 
     * @return the new user_id, or -1 if the email already exists
     */
    public int registerUser(String username, String email, String password) throws SQLException {
        String hash = sha256(password);
        String sql = "INSERT INTO users (username, email, password_hash) VALUES (?, ?, ?)";

        Connection conn = DBConnection.getConnection();
        try {
            PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            pstmt.setString(1, username);
            pstmt.setString(2, email);
            pstmt.setString(3, hash);
            pstmt.executeUpdate();

            ResultSet keys = pstmt.getGeneratedKeys();
            int userId = -1;
            if (keys.next())
                userId = keys.getInt(1);
            keys.close();
            pstmt.close();
            return userId;

        } catch (SQLIntegrityConstraintViolationException e) {
            // Duplicate email
            return -1;
        }
    }

    // -------------------------------------------------------
    // Login
    // -------------------------------------------------------
    /**
     * Validates credentials and returns the matching User, or null if invalid.
     */
    public User loginUser(String email, String password) throws SQLException {
        String hash = sha256(password);
        String sql = "SELECT * FROM users WHERE email = ? AND password_hash = ?";

        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, email);
        pstmt.setString(2, hash);
        ResultSet rs = pstmt.executeQuery();

        User user = null;
        if (rs.next()) {
            user = mapRow(rs);
        }
        rs.close();
        pstmt.close();
        return user;
    }

    // -------------------------------------------------------
    // Lookup user by ID (for session restore)
    // -------------------------------------------------------
    public User getUserById(int userId) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        Connection conn = DBConnection.getConnection();
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setInt(1, userId);
        ResultSet rs = pstmt.executeQuery();

        User user = null;
        if (rs.next())
            user = mapRow(rs);
        rs.close();
        pstmt.close();
        return user;
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------
    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("role"),
                rs.getTimestamp("created_at"));
    }

    /**
     * Computes a hex-encoded SHA-256 digest of the input string.
     */
    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes)
                sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
