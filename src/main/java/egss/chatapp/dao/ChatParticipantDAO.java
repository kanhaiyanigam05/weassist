package egss.chatapp.dao;

import egss.chatapp.models.ChatParticipant;
import egss.chatapp.services.DBConnection;
import egss.chatapp.services.PusherConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ChatParticipantDAO {

    private final PusherConnection pusher;

    public ChatParticipantDAO() {
        this(new PusherConnection());
    }

    public ChatParticipantDAO(PusherConnection pusher) {
        this.pusher = pusher;
    }

    public void addParticipant(Long chatId, Long userId) throws SQLException {
        if (chatId == null || userId == null) return;
        if (isParticipant(chatId, userId)) return;

        String sql = "INSERT INTO chat_participants (chat_id, user_id, joined_at) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            ps.setLong(2, userId);
            Timestamp nowTs = Timestamp.valueOf(LocalDateTime.now());
            ps.setTimestamp(3, nowTs);
            ps.executeUpdate();

            // 🔹 Trigger Pusher event for all connected users in the chat
            pusher.sendParticipantAdded(String.valueOf(chatId), String.valueOf(userId), nowTs.toLocalDateTime().toString());
        }
    }

    public boolean isParticipant(Long chatId, Long userId) throws SQLException {
        String sql = "SELECT 1 FROM chat_participants WHERE chat_id = ? AND user_id = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Long> findUserIdsByChatId(Long chatId) throws SQLException {
        String sql = "SELECT user_id FROM chat_participants WHERE chat_id = ?";
        List<Long> userIds = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    userIds.add(rs.getLong("user_id"));
                }
            }
        }
        return userIds;
    }

    public List<ChatParticipant> findByChatId(Long chatId) throws SQLException {
        String sql = "SELECT chat_id, user_id, joined_at FROM chat_participants WHERE chat_id = ?";
        List<ChatParticipant> res = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, chatId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChatParticipant cp = new ChatParticipant();
                    cp.setChatId(rs.getLong("chat_id"));
                    cp.setUserId(rs.getLong("user_id"));
                    Timestamp ts = rs.getTimestamp("joined_at");
                    cp.setJoinedAt(ts != null ? ts.toLocalDateTime() : null);
                    res.add(cp);
                }
            }
        }
        return res;
    }

    // 🔹 Listen for "participant-added" events for a chat and emit ChatParticipant to callback
    public void listenParticipantAdded(Long userId, java.util.function.Consumer<ChatParticipant> onAdded) {
        if (userId == null || onAdded == null) return;
        String channel = "user-" + userId;
        pusher.bind(channel, "participant-added", event -> {
            // Data arrives as JSON string like: {"chatId":"...","userId":"...","joinedAt":"..."}
            String data = event.getData();
            ChatParticipant cp = new ChatParticipant();
            Long parsedChatId = null;
            try {
                parsedChatId = tryParseLong(extractJsonString(data, "chatId"));
                Long parsedUserId = tryParseLong(extractJsonString(data, "userId"));
                String joinedAtIso = extractJsonString(data, "joinedAt");

                cp.setChatId(parsedChatId);
                if (parsedUserId != null) cp.setUserId(parsedUserId);
                if (joinedAtIso != null && !joinedAtIso.isEmpty()) {
                    try {
                        cp.setJoinedAt(LocalDateTime.parse(joinedAtIso));
                    } catch (Exception ignore) {
                        // leave null if parse fails
                    }
                }
            } catch (Exception ignore) {
                // Fallback: only set chat id
                cp.setChatId(parsedChatId);
            }
            onAdded.accept(cp);
        });
    }


    private static Long tryParseLong(String s) {
        try { return s == null ? null : Long.parseLong(s); } catch (Exception e) { return null; }
    }

    // Tiny JSON extractor to avoid extra deps. Assumes flat string fields.
    private static String extractJsonString(String json, String key) {
        if (json == null || key == null) return null;
        String needle = "\"" + key + "\"";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        int colon = json.indexOf(':', i + needle.length());
        if (colon < 0) return null;
        int firstQuote = json.indexOf('"', colon + 1);
        if (firstQuote < 0) return null;
        int secondQuote = json.indexOf('"', firstQuote + 1);
        if (secondQuote < 0) return null;
        return json.substring(firstQuote + 1, secondQuote);
    }
}