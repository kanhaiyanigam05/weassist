package egss.chatapp.notifications.impl;

import egss.chatapp.notifications.NotificationPayload;
import egss.chatapp.notifications.NotificationService;

/**
 * Delegates system notifications to the unified NotificationService in services package.
 */
public final class SystemTrayNotificationService implements NotificationService {

    @Override
    public void send(NotificationPayload payload) {
        System.out.println("Sending notification: " + payload.getTitle() + " - " + payload.getMessage());
        egss.chatapp.services.NotificationService.showNotification(
                payload.getTitle(),
                payload.getMessage()
        );
    }

    @Override
    public void close() {
        // no-op: unified NotificationService handles lifecycle internally
    }
}
