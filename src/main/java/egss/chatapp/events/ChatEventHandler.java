
package egss.chatapp.events;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.UserDAO;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import egss.chatapp.models.User;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.utils.SessionManager;
import javafx.application.Platform;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Consumer;

public class ChatEventHandler {

    private final PusherConnection pusherConnection;

    public ChatEventHandler() {
        this.pusherConnection = SessionManager.getPusherConnection();
    }

    public ChatEventHandler(PusherConnection pusherConnection) {
        this.pusherConnection = pusherConnection;
    }

    public void subscribeToNewChatEvents(Consumer<Long> onNewChat) {
        AsyncService.runNetworkAsync(() -> {
            if (pusherConnection != null) {
                pusherConnection.bind("chats", "new-chat", event -> {
                    AsyncService.runAsync(() -> {
                        try {
                            Long chatId = extractLong(event.getData(), "\"chatId\"");
                            return chatId;
                        } catch (Exception e) {
                            System.err.println("Error parsing new chat event: " + e.getMessage());
                            return null;
                        }
                    }).thenAccept(chatId -> {
                        if (chatId != null) {
                            AsyncService.runOnFxThread(() -> onNewChat.accept(chatId));
                        }
                    });
                });
            }
            return null;
        });
    }

    public void bindMessageListener(Long chatId, MessageEventCallback callback) {
        if (chatId == null || pusherConnection == null) return;

        String channel = "chat-" + chatId;
        pusherConnection.bind(channel, "message", event -> {
            AsyncService.runAsync(() -> {
                try {
                    String data = event.getData();
                    Long evtChatId = extractLong(data, "\"chatId\"");
                    Long senderId = extractLong(data, "\"senderId\"");
                    String text = extractString(data, "\"message\"");

                    if (evtChatId == null) evtChatId = chatId;

                    return new MessageEvent(evtChatId, senderId, text);
                } catch (Exception e) {
                    System.err.println("Error processing message event: " + e.getMessage());
                    return null;
                }
            }).thenAccept(messageEvent -> {
                if (messageEvent != null) {
                    AsyncService.runOnFxThread(() -> callback.onMessage(messageEvent));
                }
            });
        });
    }

    public void unsubscribe(String channel) {
        if (pusherConnection != null) {
            pusherConnection.unsubscribe(channel);
        }
    }

    public void unsubscribeFromChat(Long chatId) {
        if (chatId != null) {
            unsubscribe("chat-" + chatId);
        }
    }

    // Helper methods for data extraction
    private Long extractLong(String data, String key) {
        // Implementation for extracting Long from JSON-like string
        // This is a simplified version - you may need a proper JSON parser
        int keyIndex = data.indexOf(key);
        if (keyIndex == -1) return null;

        int colonIndex = data.indexOf(":", keyIndex);
        if (colonIndex == -1) return null;

        int endIndex = data.indexOf(",", colonIndex);
        if (endIndex == -1) endIndex = data.indexOf("}", colonIndex);
        if (endIndex == -1) return null;

        String value = data.substring(colonIndex + 1, endIndex).trim().replaceAll("[\"']", "");
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String extractString(String data, String key) {
        int keyIndex = data.indexOf(key);
        if (keyIndex == -1) return null;

        int colonIndex = data.indexOf(":", keyIndex);
        if (colonIndex == -1) return null;

        int startQuote = data.indexOf("\"", colonIndex);
        if (startQuote == -1) return null;

        int endQuote = data.indexOf("\"", startQuote + 1);
        if (endQuote == -1) return null;

        return data.substring(startQuote + 1, endQuote);
    }

    // Inner classes for event data
    public static class MessageEvent {
        private final Long chatId;
        private final Long senderId;
        private final String message;
        private final LocalDateTime timestamp;

        public MessageEvent(Long chatId, Long senderId, String message) {
            this.chatId = chatId;
            this.senderId = senderId;
            this.message = message;
            this.timestamp = LocalDateTime.now();
        }

        // Getters
        public Long getChatId() { return chatId; }
        public Long getSenderId() { return senderId; }
        public String getMessage() { return message; }
        public LocalDateTime getTimestamp() { return timestamp; }
    }

    @FunctionalInterface
    public interface MessageEventCallback {
        void onMessage(MessageEvent event);
    }
}