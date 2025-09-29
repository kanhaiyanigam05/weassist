package egss.chatapp.notifications;

import java.util.Objects;

public final class NotificationPayload {
    private final NotificationType type;
    private final String title;
    private final String message;
    private final Long chatId;

    private NotificationPayload(Builder builder) {
        this.type = Objects.requireNonNull(builder.type, "type");
        this.title = Objects.requireNonNull(builder.title, "title");
        this.message = Objects.requireNonNull(builder.message, "message");
        this.chatId = builder.chatId;
    }

    public NotificationType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public Long getChatId() {
        return chatId;
    }

    public static Builder builder(NotificationType type) {
        return new Builder(type);
    }

    public static final class Builder {
        private final NotificationType type;
        private String title;
        private String message;
        private Long chatId;

        private Builder(NotificationType type) {
            this.type = type;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder chatId(Long chatId) {
            this.chatId = chatId;
            return this;
        }

        public NotificationPayload build() {
            return new NotificationPayload(this);
        }
    }
}