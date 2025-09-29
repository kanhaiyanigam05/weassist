package egss.chatapp.notifications;

import java.util.Objects;

public final class NewMessageEvent extends NotificationEvent {
    private final Long chatId;
    private final String fromUser;
    private final String message;
    private final Long recipientUserId; // NEW

    public NewMessageEvent(Long chatId, String fromUser, String message) {
        super(NotificationType.NEW_MESSAGE);
        this.chatId = Objects.requireNonNull(chatId, "chatId");
        this.fromUser = Objects.requireNonNull(fromUser, "fromUser");
        this.message = Objects.requireNonNull(message, "message");
        this.recipientUserId = null; // backward compat
    }

    // NEW: preferred constructor with recipient
    public NewMessageEvent(Long chatId, String fromUser, String message, Long recipientUserId) {
        super(NotificationType.NEW_MESSAGE);
        this.chatId = Objects.requireNonNull(chatId, "chatId");
        this.fromUser = Objects.requireNonNull(fromUser, "fromUser");
        this.message = Objects.requireNonNull(message, "message");
        this.recipientUserId = Objects.requireNonNull(recipientUserId, "recipientUserId");
    }

    public Long getChatId() { return chatId; }
    public String getFromUser() { return fromUser; }
    public String getMessage() { return message; }
    public Long getRecipientUserId() { return recipientUserId; } // NEW
}
