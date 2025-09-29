package egss.chatapp.services;

import com.pusher.client.Pusher;
import com.pusher.client.PusherOptions;
import com.pusher.client.channel.Channel;
import com.pusher.client.channel.SubscriptionEventListener;
import egss.chatapp.config.AppConfig;
import egss.chatapp.models.Ticket;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PusherConnection {
    // Client SDK for listening
    private Pusher clientPusher;
    private final Map<String, Channel> channels = new HashMap<>();

    // REST SDK for sending
    private final com.pusher.rest.Pusher serverPusher;

    public PusherConnection() {

        // 🔹 Setup server-side REST Pusher (for sending events)
        serverPusher = new com.pusher.rest.Pusher(AppConfig.PUSHER_APP_ID, AppConfig.PUSHER_KEY, AppConfig.PUSHER_SECRET);
        serverPusher.setCluster(AppConfig.PUSHER_CLUSTER);
        // Ensure HTTPS/TLS is used for REST calls
        try {
            serverPusher.setEncrypted(true);
        } catch (Throwable t) {
            // Older library versions may not support setEncrypted; continue without crashing
            System.err.println("Pusher REST TLS setup warning: " + t.getMessage());
        }

        // 🔹 Setup client-side Pusher (for listening events)
        PusherOptions options = new PusherOptions();
        options.setCluster(AppConfig.PUSHER_CLUSTER);
        clientPusher = new Pusher(AppConfig.PUSHER_KEY, options);
    }

    // 🔹 Ensure connected
    public void ensureConnected() {
        if (clientPusher == null) return;
        clientPusher.connect();
    }

    // 🔹 Subscribe to a channel and return it
    public Channel subscribe(String channelName) {
        ensureConnected();
        return channels.computeIfAbsent(channelName, name -> clientPusher.subscribe(name));
    }

    // 🔹 Bind a handler to a channel event
    public void bind(String channelName, String eventName, SubscriptionEventListener listener) {
        Channel ch = subscribe(channelName);
        ch.bind(eventName, listener);
    }

    // 🔹 Unsubscribe from a channel
    public void unsubscribe(String channelName) {
        Channel ch = channels.remove(channelName);
        if (ch != null && clientPusher != null) {
            clientPusher.unsubscribe(channelName);
        }
    }

    // 🔹 Send "new-chat" event
    public void sendNewChat(String chatId) {
        Map<String, String> data = new HashMap<>();
        data.put("chatId", chatId);
        String chatName = "";
        data.put("chatName", chatName);

        serverPusher.trigger("chats", "new-chat", data);
    }

    // 🔹 Send "message" event
    public void sendMessage(String chatId, String senderId, String message) {
        Map<String, String> data = new HashMap<>();
        data.put("chatId", chatId);
        data.put("senderId", senderId);
        data.put("message", message);

        serverPusher.trigger("chat-" + chatId, "message", data);
    }

    public void sendTicket(Ticket ticket) {
        Map<String, String> data = new HashMap<>();
        data.put("ticketId", ticket.getId().toString());
        data.put("ticketNumber", ticket.getTicketNumber());
        data.put("subject", ticket.getSubject());
        data.put("message", ticket.getMessage());
        data.put("userId", ticket.getUserId().toString());

        System.out.println("Sending ticket event: " + data);
        try {
            serverPusher.trigger("tickets", "ticket.created", data);
            System.out.println("[Pusher] Triggered tickets::ticket.created successfully");
        } catch (Exception ex) {
            System.err.println("[Pusher][ERROR] Failed to trigger tickets::ticket.created - " + ex.getMessage());
            ex.printStackTrace(System.err);
        }
    }

    /*public void sendUserActive(String chatId, String userId) {
        Map<String, String> data = new HashMap<>();
        data.put("chatId", chatId);
        data.put("userId", userId);

        serverPusher.trigger("chat-" + chatId, "user-active", data);
    }*/

    // 🔹 Send "participant-added" event to a chat channel
    public void sendParticipantAdded(String chatId, String userId, String joinedAtIso) {
        Map<String, String> data = new HashMap<>();
        data.put("chatId", chatId);
        data.put("userId", userId);
        data.put("joinedAt", joinedAtIso);
        serverPusher.trigger("user-" + userId, "participant-added", data);
    }

    // 🔹 Send "new-chat" event to specific users
    public void sendNewChatToParticipants(String chatId, List<Long> participantIds) {
        Map<String, Object> data = new HashMap<>();
        data.put("chatId", chatId);
        data.put("timestamp", System.currentTimeMillis());

        // Send to each participant's personal channel
        for (Long userId : participantIds) {
            String userChannel = "user-" + userId;
            serverPusher.trigger(userChannel, "new-chat", data);
        }
    }

    // 🔹 Send "chat-updated" event when chat list needs refresh
    public void sendChatListUpdate(List<Long> participantIds) {
        Map<String, Object> data = new HashMap<>();
        data.put("action", "refresh-chat-list");
        data.put("timestamp", System.currentTimeMillis());

        for (Long userId : participantIds) {
            String userChannel = "user-" + userId;
            serverPusher.trigger(userChannel, "chat-list-update", data);
        }
    }

    // 🔹 Disconnect client listener
    public void disconnect() {
        if (clientPusher != null) {
            try {
                // Unsubscribe all
                for (String chName : channels.keySet()) {
                    clientPusher.unsubscribe(chName);
                }
                channels.clear();
            } finally {
                clientPusher.disconnect();
            }
        }
    }
}