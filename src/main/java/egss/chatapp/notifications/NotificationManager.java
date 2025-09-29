package egss.chatapp.notifications;

import egss.chatapp.dao.UserDAO;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Ticket;
import egss.chatapp.models.User;
import egss.chatapp.services.NotificationService;
import egss.chatapp.utils.SessionManager;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NotificationManager {

    private final User currentUser;
    private final EventBus eventBus;
    private final NotificationConfig config;
    private final List<egss.chatapp.notifications.NotificationService> services = new ArrayList<>();
    private SoundPlayer soundPlayer;

    // Constructor for simple usage with current user only
    public NotificationManager(User currentUser) {
        this.currentUser = currentUser;
        this.eventBus = null;
        this.config = null;
    }

    // Constructor for advanced usage with event bus and configuration
    public NotificationManager(EventBus eventBus, NotificationConfig config) {
        this.currentUser = SessionManager.getCurrentUser();
        this.eventBus = Objects.requireNonNull(eventBus, "EventBus cannot be null");
        this.config = Objects.requireNonNull(config, "NotificationConfig cannot be null");
    }

    // Constructor for advanced usage with user, event bus and configuration
    public NotificationManager(User currentUser, EventBus eventBus, NotificationConfig config) {
        this.currentUser = currentUser;
        this.eventBus = Objects.requireNonNull(eventBus, "EventBus cannot be null");
        this.config = Objects.requireNonNull(config, "NotificationConfig cannot be null");
    }

    public NotificationManager withService(egss.chatapp.notifications.NotificationService svc) {
        services.add(Objects.requireNonNull(svc, "NotificationService cannot be null"));
        return this;
    }

    public NotificationManager withSound(SoundPlayer player) {
        this.soundPlayer = Objects.requireNonNull(player, "SoundPlayer cannot be null");
        return this;
    }

    public void start() {
        if (eventBus != null) {
            // Subscribe to events if eventBus is available
            // This would typically be handled by the event bus itself
        }
    }

    public void notifyNewChat(Chat newChat) {
        if (currentUser == null || newChat == null) return;

        try {
            // Publish to notification system
            Notifications.publishNewChat(
                    newChat.getId(),
                    "User",
                    "New chat received",
                    currentUser.getId()
            );

            // Show system notification
            NotificationService.showNotification(
                    "A new chat received",
                    "You have received a chat from " + newChat.getName()
            );

            // If using event bus, publish event
            if (eventBus != null) {
                NewChatEvent event = new NewChatEvent(
                        newChat.getId(),
                        newChat.getName(),
                        "New chat started",
                        currentUser.getId()
                );
                eventBus.publish(event);
            }

            // Notify via registered services
            notifyViaServices("NEW_CHAT", "A new chat received", "You have received a chat from " + newChat.getName());

        } catch (Exception e) {
            System.err.println("Error sending new chat notification: " + e.getMessage());
        }
    }

    public void notifyNewMessage(Long chatId, Long senderId, String messageText) {
        if (currentUser == null || Objects.equals(currentUser.getId(), senderId)) {
            return; // Don't notify about our own messages
        }

        try {
            UserDAO userDAO = new UserDAO();
            User sender = userDAO.getUserById(senderId);

            if (sender == null) {
                System.err.println("Sender not found for notification: " + senderId);
                return;
            }

            // Publish to notification system
            Notifications.publishNewMessage(
                    chatId,
                    sender.getUsername(),
                    messageText,
                    currentUser.getId()
            );

            // Show system notification
            NotificationService.showNotification(
                    "New message from " + sender.getUsername(),
                    truncateMessage(messageText)
            );

            // If using event bus, publish event
            if (eventBus != null) {
                NewMessageEvent event = new NewMessageEvent(
                        chatId,
                        sender.getUsername(),
                        messageText,
                        currentUser.getId()
                );
                eventBus.publish(event);
            }

            // Notify via registered services
            notifyViaServices("NEW_MESSAGE", "New message from " + sender.getUsername(), truncateMessage(messageText));

        } catch (SQLException e) {
            System.err.println("Error getting sender info for notification: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Error sending new message notification: " + e.getMessage());
        }
    }

    public void notifyNewTicket(Ticket ticket) {
        if (currentUser == null || ticket == null) return;

        try {
            String title = "New ticket: #" + ticket.getTicketNumber();
            String message = ticket.getSubject() + "\n" + truncateMessage(ticket.getMessage());

            // Show system notification
            NotificationService.showNotification(title, message);

            // If using event bus, publish event
            if (eventBus != null) {
                NewTicketEvent event = new NewTicketEvent(ticket);
                eventBus.publish(event);
            }

            // Notify via registered services
            notifyViaServices("NEW_TICKET", title, message);

        } catch (Exception e) {
            System.err.println("Error sending new ticket notification: " + e.getMessage());
        }
    }

    public void notifyError(String title, String message) {
        try {
            NotificationService.showNotification(title, message);
            notifyViaServices("ERROR", title, message);
        } catch (Exception e) {
            System.err.println("Error sending error notification: " + e.getMessage());
        }
    }

    public void notifySuccess(String title, String message) {
        try {
            NotificationService.showNotification(title, message);
            notifyViaServices("SUCCESS", title, message);
        } catch (Exception e) {
            System.err.println("Error sending success notification: " + e.getMessage());
        }
    }

    public void notifyWarning(String title, String message) {
        try {
            NotificationService.showNotification(title, message);
            notifyViaServices("WARNING", title, message);
        } catch (Exception e) {
            System.err.println("Error sending warning notification: " + e.getMessage());
        }
    }

    public void notifyInfo(String title, String message) {
        try {
            NotificationService.showNotification(title, message);
            notifyViaServices("INFO", title, message);
        } catch (Exception e) {
            System.err.println("Error sending info notification: " + e.getMessage());
        }
    }

    // Private helper method to notify via registered services
    private void notifyViaServices(String type, String title, String message) {
        if (services.isEmpty()) return;

        try {
            NotificationPayload payload = NotificationPayload.builder(NotificationType.valueOf(type))
                    .title(title)
                    .message(message)
                    .build();

            for (egss.chatapp.notifications.NotificationService service : services) {
                try {
                    service.send(payload);
                } catch (Exception e) {
                    System.err.println("Error sending notification via service: " + e.getMessage());
                }
            }

            // Play sound if configured and sound player is available
            if (shouldPlaySound()) {
                soundPlayer.play();
            }

        } catch (Exception e) {
            System.err.println("Error creating notification payload: " + e.getMessage());
        }
    }

    // Helper method to check if sound should be played
    private boolean shouldPlaySound() {
        return soundPlayer != null &&
                config != null &&
                config.isEnableSound();
    }

    // Helper method to truncate long messages for notifications
    private String truncateMessage(String message) {
        if (message == null) return "";

        final int maxLength = 100; // Maximum length for notification message
        if (message.length() <= maxLength) {
            return message;
        }

        return message.substring(0, maxLength - 3) + "...";
    }

    // Getters for accessing internal state
    public User getCurrentUser() {
        return currentUser;
    }

    public boolean hasEventBus() {
        return eventBus != null;
    }

    public boolean hasConfig() {
        return config != null;
    }

    public boolean hasSoundPlayer() {
        return soundPlayer != null;
    }

    public int getServiceCount() {
        return services.size();
    }

    // Check if notifications are enabled (if config is available)
    public boolean areNotificationsEnabled() {
        return true;
    }

    // Check if sound is enabled (if config is available)
    public boolean isSoundEnabled() {
        return config != null && config.isEnableSound();
    }

    // Cleanup method
    public void close() {
        // Close all services
        for (egss.chatapp.notifications.NotificationService service : services) {
            try {
                if (service instanceof AutoCloseable) {
                    ((AutoCloseable) service).close();
                }
            } catch (Exception e) {
                System.err.println("Error closing notification service: " + e.getMessage());
            }
        }
        services.clear();

    }
}