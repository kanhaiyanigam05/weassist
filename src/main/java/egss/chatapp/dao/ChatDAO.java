package egss.chatapp.dao;

import egss.chatapp.services.DBConnection;
import egss.chatapp.models.Chat;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.utils.SessionManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ChatDAO {

    private static final String INSERT_SQL = "INSERT INTO chats (name, status, is_private, chat_key) VALUES (?, ?, ?, ?)";

    private final PusherConnection pusher;

    // Add constructor with Pusher dependency
    public ChatDAO() {
        this(new PusherConnection());
    }

    public ChatDAO(PusherConnection pusher) {
        this.pusher = pusher;
    }


    public void save(Chat chat) throws SQLException {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            conn = DBConnection.getConnection();
            ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS);

            ps.setString(1, chat.getName());
            ps.setBoolean(2, chat.getStatus());
            ps.setBoolean(3, chat.getIsPrivate());
            ps.setString(4, chat.getChatKey());

            int rowsAffected = ps.executeUpdate();

            if (rowsAffected > 0) {
                rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    Long chatId = rs.getLong(1);
                    chat.setId(chatId);

                    // 🔹 Trigger real-time event for new chat creation
                    pusher.sendNewChat(String.valueOf(chatId));
                }
            }
        } finally {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (conn != null) conn.close();
        }
    }


    public void update(Chat chat) throws SQLException {
        String sql = "UPDATE chats SET name = ?, status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, chat.getName());
                stmt.setBoolean(2, chat.getStatus());
                stmt.setLong(3, chat.getId());
                stmt.executeUpdate();
            }
        }
    }

    public Chat findById(Long id) throws SQLException {
        String sql = "SELECT * FROM chats WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, id);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public Chat findByChatKey(String chatKey) throws SQLException {
        String sql = "SELECT * FROM chats WHERE chat_key = ?";
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, chatKey);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public static List<Chat> findAll() throws SQLException {
        return findAll("ASC"); // default
    }

    public static List<Chat> findAll(String order) throws SQLException {
        List<Chat> chats = new ArrayList<>();
        String sql = "SELECT * FROM chats ORDER BY created_at " + order;
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {

                while (rs.next()) {
                    chats.add(mapRow(rs));
                }
            }
        }
        return chats;
    }

    public static List<Chat> findAllViaParticipant() throws SQLException {
        Long currentUserId = SessionManager.getCurrentUser().getId();
        List<Chat> chats = new ArrayList<>();
        String sql = "SELECT c.* FROM chats c JOIN chat_participants cp ON cp.chat_id = c.id WHERE c.status = 1 AND cp.user_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, currentUserId);
                ResultSet rs = stmt.executeQuery();

                while (rs.next()) {
                    chats.add(mapRow(rs));
                }
            }
        }
        return chats;
    }

    public static List<Chat> getAllOpenChats() throws SQLException {
        return getAllOpenChats("ASC");
    }
    public static List<Chat> getAllOpenChats(String order) throws SQLException {
        List<Chat> chats = new ArrayList<>();
        String safeOrder = "DESC".equalsIgnoreCase(order) ? "DESC" : "ASC";

        // Optimized query with subquery for last message
        String sql = """
            SELECT c.id, c.name, c.status, c.created_at, c.updated_at,
                   m.message as last_message, m.created_at as last_message_time
            FROM chats c 
            LEFT JOIN messages m ON c.id = m.chat_id AND m.id = (
                SELECT MAX(id) FROM messages WHERE chat_id = c.id
            )
            WHERE c.status = 1 
            ORDER BY COALESCE(m.created_at, c.created_at) """ + safeOrder;

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Chat chat = mapRow(rs);
                // Set last message if available
                String lastMsg = rs.getString("last_message");
                if (lastMsg != null) {
                    chat.setLastMessage(lastMsg);
                }
                chats.add(chat);
            }
        }
        return chats;
    }

    /*public static List<Chat> getAllOpenChats(String order) throws SQLException {
        List<Chat> chats = new ArrayList<>();

        // Ensure order is safe ("ASC" or "DESC")
        String safeOrder = "DESC".equalsIgnoreCase(order) ? "DESC" : "ASC";

        String sql = """
    SELECT c.id, c.name, c.status, c.created_at, c.updated_at,
           m.id AS last_msg_id, m.message AS last_msg_text,
           m.sender_id AS last_msg_sender, m.created_at AS last_msg_created
    FROM chats c
    JOIN messages m ON m.chat_id = c.id
    WHERE EXISTS (SELECT 1 FROM messages mm WHERE mm.chat_id = c.id)
    ORDER BY m.created_at""" + ' ' + safeOrder;


        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Chat chat = mapRow(rs);

                // Map last message if available
                Message lastMessage = new Message();
                lastMessage.setId(rs.getLong("last_msg_id"));
                lastMessage.setChatId(chat.getId());
                lastMessage.setSenderId(rs.getLong("last_msg_sender"));
                lastMessage.setMessage(rs.getString("last_msg_text"));
                lastMessage.setCreatedAt(rs.getTimestamp("last_msg_created").toLocalDateTime());

                chat.setLastMessage(String.valueOf(lastMessage));

                chats.add(chat);
            }
        }
        return chats;
    }*/


    private static Chat mapRow(ResultSet rs) throws SQLException {
        Chat chat = new Chat();
        chat.setId(rs.getLong("id"));
        chat.setName(rs.getString("name"));
        chat.setStatus(rs.getBoolean("status"));
        return chat;
    }

    // Find the latest active chat for a given user (based on chat participation)
    public Chat findLatestChatByUser(Long userId) throws SQLException {
        String sql = """
            SELECT c.id, c.name, c.status, c.created_at, c.updated_at
            FROM chats c
            JOIN chat_participants cp ON cp.chat_id = c.id
            WHERE cp.user_id = ? AND c.status = 1
            ORDER BY COALESCE(c.updated_at, c.created_at) DESC
            LIMIT 1
            """;
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
            }
        }
        return null;
    }

}
