package egss.chatapp.models;

import java.time.LocalDateTime;

public class Message {
    private Long id;
    private Long chatId;
    private Long senderId;
    private String message;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Message() {}

    public Message(Long id, Long chatId, Long senderId, String message, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.chatId = chatId;
        this.senderId = senderId;
        this.message = message;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getChatId() { return chatId; }
    public void setChatId(Long chatId) { this.chatId = chatId; }

    public Long getSenderId() { return senderId; }
    public void setSenderId(Long senderId) { this.senderId = senderId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public String toString() {
        return "Message{" + "id=" + id + ", chatId=" + chatId + ", senderId=" + senderId + ", message='" + message + ", createdAt=" + createdAt + ", updatedAt=" + updatedAt + '}';
    }
}
