package egss.chatapp.models;

import java.time.Instant;
import java.util.Objects;

public final class Notification {
    private Long id;
    private String type;       // e.g., NEW_CHAT, NEW_MESSAGE
    private String title;
    private String message;
    private Long chatId;
    private Long userId;
    private boolean read;
    private Instant createdAt;

    public Notification(Long id, String type, String title, String message, Long chatId, boolean read, Instant createdAt) {
        this.id = id;
        this.type = Objects.requireNonNull(type, "type");
        this.title = Objects.requireNonNull(title, "title");
        this.message = Objects.requireNonNull(message, "message");
        this.chatId = chatId;
        this.read = read;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    // NEW: full constructor with userId
    public Notification(Long id, String type, String title, String message, Long chatId, Long userId, boolean read, Instant createdAt) {
        this(id, type, title, message, chatId, read, createdAt);
        this.userId = Objects.requireNonNull(userId, "userId");
    }



    public static Notification unread(String type, String title, String message, Long chatId, Long userId) {
        return new Notification(null, type, title, message, chatId, Objects.requireNonNull(userId, "userId"), false, Instant.now());
    }

    public Long getId() { return id; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Long getChatId() { return chatId; }
    public Long getUserId() { return userId; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }

    public void setId(Long id) { this.id = id; }
    public void setRead(boolean read) { this.read = read; }
    public void setUserId(Long userId) { this.userId = userId; }
}