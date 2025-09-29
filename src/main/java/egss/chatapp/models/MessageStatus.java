package egss.chatapp.models;

import java.time.LocalDateTime;

public class MessageStatus {
    private Long messageId;
    private Long userId;
    private Status status;
    private LocalDateTime updatedAt;

    public enum Status {
        SENT, DELIVERED, READ
    }

    public MessageStatus() {}

    public MessageStatus(Long messageId, Long userId, Status status, LocalDateTime updatedAt) {
        this.messageId = messageId;
        this.userId = userId;
        this.status = status;
        this.updatedAt = updatedAt;
    }

    // Getters and setters
    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    @Override
    public String toString() {
        return "MessageStatus{" + "messageId=" + messageId + ", userId=" + userId + ", status=" + status + '}';
    }
}
