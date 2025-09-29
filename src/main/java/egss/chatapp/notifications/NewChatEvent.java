package egss.chatapp.notifications;

import java.util.Objects;

public final class NewChatEvent extends NotificationEvent {
    private final Long chatId;
    private final String fromUser;
    private final String preview;
    private final Long recipientUserId; // NEW

    public NewChatEvent(Long chatId, String fromUser, String preview) {
        super(NotificationType.NEW_CHAT);
        this.chatId = Objects.requireNonNull(chatId, "chatId");
        this.fromUser = Objects.requireNonNull(fromUser, "fromUser");
        this.preview = preview;
        this.recipientUserId = null; // backward compat
    }

    // NEW: preferred constructor with recipient
    public NewChatEvent(Long chatId, String fromUser, String preview, Long recipientUserId) {
        super(NotificationType.NEW_CHAT);
        this.chatId = Objects.requireNonNull(chatId, "chatId");
        this.fromUser = Objects.requireNonNull(fromUser, "fromUser");
        this.preview = preview;
        this.recipientUserId = Objects.requireNonNull(recipientUserId, "recipientUserId");
    }

    public Long getChatId() { return chatId; }
    public String getFromUser() { return fromUser; }
    public String getPreview() { return preview; }
    public Long getRecipientUserId() { return recipientUserId; } // NEW
}
