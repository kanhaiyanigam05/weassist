package egss.chatapp.notifications;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class NotificationManagerOdl implements AutoCloseable {
    private final EventBus bus;
    private final NotificationConfig config;
    private final List<NotificationService> services = new ArrayList<>();
    private final List<AutoCloseable> subscriptions = new ArrayList<>();
    private SoundPlayer soundPlayer;

    public NotificationManagerOdl(EventBus bus, NotificationConfig config) {
        this.bus = Objects.requireNonNull(bus, "bus");
        this.config = Objects.requireNonNull(config, "config");
    }

    public NotificationManagerOdl withService(NotificationService svc) {
        services.add(Objects.requireNonNull(svc));
        return this;
    }

    public NotificationManagerOdl withSound(SoundPlayer player) {
        this.soundPlayer = player;
        return this;
    }

    public void start() {
        subscriptions.add(bus.subscribe(NewChatEvent.class, this::onNewChat));
        subscriptions.add(bus.subscribe(NewMessageEvent.class, this::onNewMessage));
        subscriptions.add(bus.subscribe(NewTicketEvent.class, this::onNewTicket));
    }

    private void onNewChat(NewChatEvent e) {
        var payload = NotificationPayload.builder(NotificationType.NEW_CHAT)
                .title("New chat from " + e.getFromUser())
                .message(e.getPreview() != null ? e.getPreview() : "Tap to open")
                .chatId(e.getChatId())
                .build();
        dispatch(payload);
    }

    private void onNewMessage(NewMessageEvent e) {
        var payload = NotificationPayload.builder(NotificationType.NEW_MESSAGE)
                .title(e.getFromUser() + " sent a message")
                .message(e.getMessage())
                .chatId(e.getChatId())
                .build();
        dispatch(payload);
    }

    private void onNewTicket(NewTicketEvent e) {
        var payload = NotificationPayload.builder(NotificationType.NEW_TICKET)
                .title("New ticket: #" + e.getTicketNumber())
                .message(e.getSubject() + "\n" + e.getMessage())
                // If you later extend NotificationPayload with ticketId, set it here.
                .build();
        dispatch(payload);
    }

    private void dispatch(NotificationPayload payload) {
        for (var svc : services) {
            try {
                svc.send(payload);
            } catch (Exception ex) {
                // Log or handle if you have a logger
            }
        }
        if (config.isEnableSound() && soundPlayer != null) {
            soundPlayer.play();
        }
    }

    @Override
    public void close() {
        for (var c : subscriptions) {
            try { c.close(); } catch (Exception ignored) {}
        }
        for (var s : services) {
            try { s.close(); } catch (Exception ignored) {}
        }
        subscriptions.clear();
        services.clear();
    }
}