package egss.chatapp.dao;

import egss.chatapp.services.DBConnection;
import egss.chatapp.models.Message;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageDAO {

    public void save(Message message) throws SQLException {
        String sql = "INSERT INTO messages (chat_id, sender_id, message) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setLong(1, message.getChatId());
            stmt.setLong(2, message.getSenderId());
            stmt.setString(3, message.getMessage());
            stmt.executeUpdate();

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                message.setId(rs.getLong(1));
            }
            // After insert, fetch created_at and updated_at populated by the DB defaults/triggers
            if (message.getId() != null) {
                String selectSql = "SELECT created_at, updated_at FROM messages WHERE id = ?";
                try (PreparedStatement sel = conn.prepareStatement(selectSql)) {
                    sel.setLong(1, message.getId());
                    try (ResultSet tsRs = sel.executeQuery()) {
                        if (tsRs.next()) {
                            Timestamp cAt = tsRs.getTimestamp("created_at");
                            Timestamp uAt = tsRs.getTimestamp("updated_at");
                            message.setCreatedAt(cAt != null ? cAt.toLocalDateTime() : null);
                            message.setUpdatedAt(uAt != null ? uAt.toLocalDateTime() : null);
                        }
                    }
                }
            }
        }
    }

    public List<Message> findByChatId(Long chatId, int limit, int offset) throws SQLException {
        List<Message> messages = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE chat_id = ? ORDER BY created_at ASC LIMIT ? OFFSET ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, chatId);
            stmt.setInt(2, limit);
            stmt.setInt(3, offset);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    messages.add(mapRow(rs));
                }
            }
        }
        return messages;
    }
    public List<Message> findByChatId(Long chatId) throws SQLException {
        return findByChatId(chatId, 1000, 0); // Default to first 1000 messages
    }



    // Replace the existing findByChatIdLastMessage method with this optimized version
    public Message findByChatIdLastMessage(Long chatId) throws SQLException {
        // Use INDEX hint and LIMIT for better performance
        String sql = "SELECT * FROM messages WHERE chat_id = ? ORDER BY id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, chatId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }


    private Message mapRow(ResultSet rs) throws SQLException {
        Message msg = new Message();
        msg.setId(rs.getLong("id"));
        msg.setChatId(rs.getLong("chat_id"));
        msg.setSenderId(rs.getLong("sender_id"));
        msg.setMessage(rs.getString("message"));
        // Map timestamps if present
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) {
            msg.setCreatedAt(created.toLocalDateTime());
        }
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) {
            msg.setUpdatedAt(updated.toLocalDateTime());
        }
        return msg;
    }
}