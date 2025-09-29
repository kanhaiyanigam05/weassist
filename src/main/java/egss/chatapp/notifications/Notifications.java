package egss.chatapp.notifications;

import egss.chatapp.config.AppConfig;
import egss.chatapp.dao.NotificationDAO;
import egss.chatapp.models.Notification;
import egss.chatapp.models.Ticket;
import egss.chatapp.notifications.impl.InAppNotificationService;
import egss.chatapp.notifications.impl.SystemTrayNotificationService;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.stage.Window;

import java.net.URL;
import java.sql.Connection;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class Notifications {
    private static EventBus BUS;
    private static NotificationManager MANAGER;

    private static NotificationDAO DAO;
    private static Supplier<Connection> CONNECTION_SUPPLIER;
    private static Supplier<Long> CURRENT_USER_ID; // NEW
    private static final ReadOnlyIntegerWrapper UNREAD_COUNT = new ReadOnlyIntegerWrapper(0);
    private static boolean PERSISTENCE_SUBSCRIBED = false;

    private Notifications() {}

    public static synchronized void init(Supplier<Window> windowSupplier, URL soundUrl, NotificationConfig config) {
        if (BUS != null) {
            attachPersistenceSubscribersIfReady();
            return;
        }

        BUS = new EventBus();
        MANAGER = new NotificationManager(BUS, config != null ? config : new NotificationConfig());

        if (config == null || config.isEnableSystemTray()) {
            MANAGER.withService(new SystemTrayNotificationService());
        }
        if (config == null || config.isEnableInAppToast()) {
            MANAGER.withService(new InAppNotificationService(windowSupplier));
        }
        if (soundUrl != null && (config == null || config.isEnableSound())) {
            MANAGER.withSound(new SoundPlayer(soundUrl));
        }
        MANAGER.start();

        attachPersistenceSubscribersIfReady();
        refreshUnreadCount(); // NEW: update count on init
    }

    // NEW signature: pass current user supplier too
    public static synchronized void initStorage(NotificationDAO dao,
                                                Supplier<Connection> connectionSupplier,
                                                Supplier<Long> currentUserIdSupplier) {
        Objects.requireNonNull(dao, "dao");
        Objects.requireNonNull(connectionSupplier, "connectionSupplier");
        Objects.requireNonNull(currentUserIdSupplier, "currentUserIdSupplier");
        DAO = dao;
        CONNECTION_SUPPLIER = connectionSupplier;
        CURRENT_USER_ID = currentUserIdSupplier;
        try (Connection c = CONNECTION_SUPPLIER.get()) {
            DAO.initSchema(c);
        } catch (Exception e) {
            // handle/log
        }
        attachPersistenceSubscribersIfReady();
        refreshUnreadCount(); // NEW
    }

    private static synchronized void attachPersistenceSubscribersIfReady() {
        if (PERSISTENCE_SUBSCRIBED) return;
        if (BUS == null || DAO == null || CONNECTION_SUPPLIER == null) return;

        // Use a Set to track processed notifications and prevent duplicates
        final java.util.Set<String> processedNotifications = java.util.concurrent.ConcurrentHashMap.newKeySet();

        BUS.subscribe(NewChatEvent.class, e -> {
            Long recipient = e.getRecipientUserId() != null ? e.getRecipientUserId() : getCurrentUserIdOrNull();
            if (recipient == null) return; // cannot persist without user scope

            // Create unique key to prevent duplicate processing
            String notificationKey = "NEW_CHAT_" + e.getChatId() + "_" + recipient + "_" + System.currentTimeMillis() / 1000; // round to seconds
            if (processedNotifications.contains(notificationKey)) {
                return; // Skip duplicate
            }
            processedNotifications.add(notificationKey);

            persistMapped("NEW_CHAT",
                    "New chat from " + e.getFromUser(),
                    e.getPreview() != null ? e.getPreview() : "Tap to open",
                    e.getChatId(),
                    recipient);
        });

        BUS.subscribe(NewMessageEvent.class, e -> {
            Long recipient = e.getRecipientUserId() != null ? e.getRecipientUserId() : getCurrentUserIdOrNull();
            if (recipient == null) return;

            // Create unique key to prevent duplicate processing
            String notificationKey = "NEW_MESSAGE_" + e.getChatId() + "_" + recipient + "_" + e.getMessage().hashCode() + "_" + System.currentTimeMillis() / 1000;
            if (processedNotifications.contains(notificationKey)) {
                return; // Skip duplicate
            }
            processedNotifications.add(notificationKey);

            persistMapped("NEW_MESSAGE",
                    e.getFromUser() + " sent a message",
                    e.getMessage(),
                    e.getChatId(),
                    recipient);
        });

        BUS.subscribe(NewTicketEvent.class, e -> {
            Long recipient = getCurrentUserIdOrNull();
            if (recipient == null) return; // scope storage by user if needed

            String notificationKey = "NEW_TICKET_" + e.getTicketId() + "_" + recipient + "_" + System.currentTimeMillis() / 1000;
            // You may re-use processedNotifications like other handlers if you want dedupe

            persistMapped(
                    "NEW_TICKET",
                    "New ticket submitted: " + e.getTicketNumber(),
                    e.getSubject() != null ? e.getSubject() : (e.getMessage() != null ? e.getMessage() : "Tap to open"),
                    /* chatId = */ null,
                    recipient
            );
        });

        PERSISTENCE_SUBSCRIBED = true;
    }

    private static Long getCurrentUserIdOrNull() {
        return CURRENT_USER_ID != null ? CURRENT_USER_ID.get() : null;
    }

    private static void persistMapped(String type, String title, String message, Long chatId, Long userId) {
        if (DAO == null || CONNECTION_SUPPLIER == null || userId == null) return;
        try (Connection c = CONNECTION_SUPPLIER.get()) {
            DAO.insert(c, Notification.unread(type, title, message, chatId, userId));
        } catch (Exception e) {
            // handle/log
        }
        // Only refresh count for current user
        refreshUnreadCount();
    }

    public static void refreshUnreadCount() {
        if (DAO == null || CONNECTION_SUPPLIER == null || CURRENT_USER_ID == null) return;
        Long uid = CURRENT_USER_ID.get();
        if (uid == null) return;
        try (Connection c = CONNECTION_SUPPLIER.get()) {
            UNREAD_COUNT.set(DAO.countUnread(c, uid));
        } catch (Exception e) {
            // handle/log
        }
    }

    public static EventBus bus() {
        return Objects.requireNonNull(BUS, "Notifications.init(...) must be called first");
    }

    // Backward compatible publish (uses current user if supplied)
    public static void publishNewChat(Long chatId, String fromUser, String preview) {
        bus().publish(new NewChatEvent(chatId, fromUser, preview));
    }

    // Preferred publish with recipient
    public static void publishNewChat(Long chatId, String fromUser, String preview, Long recipientUserId) {
        bus().publish(new NewChatEvent(chatId, fromUser, preview, recipientUserId));
    }

    public static void publishNewMessage(Long chatId, String fromUser, String message) {
        bus().publish(new NewMessageEvent(chatId, fromUser, message));
    }

    public static void publishNewMessage(Long chatId, String fromUser, String message, Long recipientUserId) {
        bus().publish(new NewMessageEvent(chatId, fromUser, message, recipientUserId));
    }

    public static void publishNewTicket(Ticket ticket) {
        bus().publish(new NewTicketEvent(ticket));
    }

    public static int getUnreadCount() {
        return UNREAD_COUNT.get();
    }

    public static ReadOnlyIntegerProperty unreadCountProperty() {
        return UNREAD_COUNT.getReadOnlyProperty();
    }

    public static List<egss.chatapp.models.Notification> getUnread() {
        if (DAO == null || CONNECTION_SUPPLIER == null || CURRENT_USER_ID == null) return List.of();
        Long uid = CURRENT_USER_ID.get();
        if (uid == null) return List.of();
        try (Connection c = CONNECTION_SUPPLIER.get()) {
            return DAO.findByRead(c, uid, false);
        } catch (Exception e) {
            return List.of();
        }
    }

    public static List<egss.chatapp.models.Notification> getRead() {
        if (DAO == null || CONNECTION_SUPPLIER == null || CURRENT_USER_ID == null) return List.of();
        Long uid = CURRENT_USER_ID.get();
        if (uid == null) return List.of();
        try (Connection c = CONNECTION_SUPPLIER.get()) {
            return DAO.findByRead(c, uid, true);
        } catch (Exception e) {
            return List.of();
        }
    }

    public static void markAsRead(long id) {
        if (DAO == null || CONNECTION_SUPPLIER == null || CURRENT_USER_ID == null) return;
        Long uid = CURRENT_USER_ID.get();
        if (uid == null) return;
        try (Connection c = CONNECTION_SUPPLIER.get()) {
            DAO.markAsRead(c, uid, id);
        } catch (Exception ignored) { }
        refreshUnreadCount();
    }

    public static void markAllAsRead() {
        if (DAO == null || CONNECTION_SUPPLIER == null || CURRENT_USER_ID == null) return;
        Long uid = CURRENT_USER_ID.get();
        if (uid == null) return;
        try (Connection c = CONNECTION_SUPPLIER.get()) {
            DAO.markAllAsRead(c, uid);
        } catch (Exception ignored) { }
        refreshUnreadCount();
    }
}
