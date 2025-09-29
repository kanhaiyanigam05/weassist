package egss.chatapp.models;

import java.time.LocalDateTime;

public class ChatParticipant {
    private Long chatId;
    private Long userId;
    private LocalDateTime joinedAt;

    public ChatParticipant() {}

    public ChatParticipant(Long chatId, Long userId, LocalDateTime joinedAt) {
        this.chatId = chatId;
        this.userId = userId;
        this.joinedAt = joinedAt;
    }

    // Getters and setters
    public Long getChatId() { return chatId; }
    public void setChatId(Long chatId) { this.chatId = chatId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public LocalDateTime getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }

    @Override
    public String toString() {
        return "ChatParticipant{" + "chatId=" + chatId + ", userId=" + userId + ", joinedAt=" + joinedAt + '}';
    }
}
