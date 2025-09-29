package egss.chatapp.services;

import egss.chatapp.models.User;
import egss.chatapp.services.DBConnection;
import egss.chatapp.utils.PasswordHash;
import egss.chatapp.utils.SessionManager;

import java.sql.*;

public class AuthService {

    public static boolean register(String username, String email, String plainPassword) {
        String hashed = PasswordHash.hashPassword(plainPassword);

        try (Connection conn = DBConnection.getConnection()) {
            String sql = "INSERT INTO users(username, email, password) VALUES (?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, email);
            stmt.setString(3, hashed);

            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Register failed: " + e.getMessage());
            return false;
        }
    }

    public static boolean login(String email, String plainPassword) {
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT * FROM users WHERE email = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String storedHash = rs.getString("password");
                if (PasswordHash.checkPassword(plainPassword, storedHash)) {
                    // Save to session
                    SessionManager.login(new User(
                            (long) rs.getInt("id"),
                            rs.getString("username"),
                            rs.getString("email"),
                            rs.getBoolean("is_admin")
                    ));
                    return true;
                }
            }
        } catch (SQLException e) {
            System.out.println("Login failed: " + e.getMessage());
        }
        return false;
    }

    public static void logout() {
        SessionManager.logout();
    }
}
