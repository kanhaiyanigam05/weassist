package egss.chatapp.dao;

import egss.chatapp.models.Notification;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class NotificationJdbcDAO implements NotificationDAO {
    @Override
    public void initSchema(Connection c) throws Exception {
        try (Statement st = c.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS notifications (
                    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                    type VARCHAR(64) NOT NULL,
                    title VARCHAR(255) NOT NULL,
                    message VARCHAR(2000) NOT NULL,
                    chat_id BIGINT,
                    user_id BIGINT NOT NULL,
                    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
                    created_at TIMESTAMP NOT NULL
            )     
            """);
        }
        // Basic index for read/unread filters
        try (Statement st = c.createStatement()) {
            st.execute("CREATE INDEX IF NOT EXISTS idx_notifications_read ON notifications(read_flag)");
        }
        try (Statement st = c.createStatement()) {
            st.execute("CREATE INDEX IF NOT EXISTS idx_notifications_created ON notifications(created_at)");
        }
    }

    @Override
    public long insert(Connection c, Notification n) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("""
                INSERT INTO notifications(type, title, message, chat_id, user_id, read_flag, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, n.getType());
            ps.setString(2, n.getTitle());
            ps.setString(3, n.getMessage());
            if (n.getChatId() == null) ps.setNull(4, Types.BIGINT); else ps.setLong(4, n.getChatId());
            ps.setLong(5, n.getUserId());
            ps.setBoolean(6, n.isRead());
            ps.setTimestamp(7, Timestamp.from(n.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    n.setId(id);
                    return id;
                }
            }
        }
        return -1L;
    }

    @Override
    public List<Notification> findAll(Connection c, long userId) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT id, type, title, message, chat_id, user_id, read_flag, created_at
                FROM notifications
                WHERE user_id = ?
                ORDER BY read_flag ASC, created_at DESC
            """)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapList(rs);
            }
        }
    }

    @Override
    public List<Notification> findByRead(Connection c, long userId, boolean read) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("""
                SELECT id, type, title, message, chat_id, user_id, read_flag, created_at
                FROM notifications
                WHERE user_id = ? AND read_flag = ?
                ORDER BY created_at DESC
            """)) {
            ps.setLong(1, userId);
            ps.setBoolean(2, read);
            try (ResultSet rs = ps.executeQuery()) {
                return mapList(rs);
            }
        }
    }

    @Override
    public int countUnread(Connection c, long userId) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND read_flag = FALSE")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public void markAsRead(Connection c, long userId, long id) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("UPDATE notifications SET read_flag = TRUE WHERE id = ? AND user_id = ?")) {
            ps.setLong(1, id);
            ps.setLong(2, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public int markAllAsRead(Connection c, long userId) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("UPDATE notifications SET read_flag = TRUE WHERE user_id = ? AND read_flag = FALSE")) {
            ps.setLong(1, userId);
            return ps.executeUpdate();
        }
    }

    private static List<Notification> mapList(ResultSet rs) throws Exception {
        List<Notification> list = new ArrayList<>();
        while (rs.next()) {
            Long chatId = rs.getObject("chat_id") == null ? null : rs.getLong("chat_id");
            list.add(new Notification(
                    rs.getLong("id"),
                    rs.getString("type"),
                    rs.getString("title"),
                    rs.getString("message"),
                    chatId,
                    rs.getLong("user_id"),
                    rs.getBoolean("read_flag"),
                    rs.getTimestamp("created_at").toInstant()
            ));
        }
        return list;
    }

}