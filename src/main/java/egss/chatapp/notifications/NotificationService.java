package egss.chatapp.notifications;

public interface NotificationService {
    void send(NotificationPayload payload);
    default void close() {}
}