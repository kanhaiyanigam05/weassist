package egss.chatapp.utils;

import egss.chatapp.models.Chat;
import egss.chatapp.models.User;
import egss.chatapp.services.PusherConnection;

import java.util.prefs.Preferences;

public class SessionManager {

    private static final Preferences prefs = Preferences.userNodeForPackage(SessionManager.class);

    private static User currentUser = null;
    private static PusherConnection pusherConnection;
    private static Chat currentChat;

    // 🔹 Save user session persistently
    public static void login(User user) {
        currentUser = user;
        if (user != null) {
            prefs.putLong("userId", user.getId());
            prefs.put("username", user.getUsername());
            prefs.put("email", user.getEmail() != null ? user.getEmail() : "");
            prefs.putBoolean("isAdmin", user.isAdmin());
        }
    }

    // 🔹 Logout and clear saved session
    public static void logout() {
        currentUser = null;
        currentChat = null;

        prefs.remove("userId");
        prefs.remove("username");
        prefs.remove("email");
        prefs.remove("chatId");
        prefs.remove("isAdmin");

        if (pusherConnection != null) {
            pusherConnection.disconnect();
            pusherConnection = null;
        }
    }

    // 🔹 Restore user from Preferences
    public static User getCurrentUser() {
        if (currentUser == null) {
            long id = prefs.getLong("userId", -1);
            String name = prefs.get("username", null);
            String email = prefs.get("email", null);
            boolean isAdmin = prefs.getBoolean("isAdmin", false);
            if (id != -1 && name != null) {
                currentUser = new User(id, name, email, isAdmin); // assuming your User has (id, name, email) constructor
            }
        }
        return currentUser;
    }

    public static boolean isAuthenticated() {
        return getCurrentUser() != null;
    }

    public static PusherConnection getPusherConnection() {
        return pusherConnection;
    }

    public static void setPusherConnection(PusherConnection pusherConn) {
        pusherConnection = pusherConn;
    }

    // 🔹 Store and restore last opened chat
    public static Chat getChat() {
        if (currentChat == null) {
            long chatId = prefs.getLong("chatId", -1);
            if (chatId != -1) {
                currentChat = new Chat();
                currentChat.setId(chatId);
                // You can lazy-load chat details from DB if needed
            }
        }
        return currentChat;
    }

    public static void setChat(Chat chat) {
        currentChat = chat;
        if (chat != null) {
            prefs.putLong("chatId", chat.getId());
        } else {
            prefs.remove("chatId");
        }
    }
}
