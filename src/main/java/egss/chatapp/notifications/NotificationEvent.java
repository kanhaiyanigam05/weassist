package egss.chatapp.notifications;

import java.time.Instant;
import java.util.Objects;

public abstract class NotificationEvent {
    private final NotificationType type;
    private final Instant timestamp;

    protected NotificationEvent(NotificationType type) {
        this.type = Objects.requireNonNull(type, "type");
        this.timestamp = Instant.now();
    }

    public NotificationType getType() {
        return type;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}