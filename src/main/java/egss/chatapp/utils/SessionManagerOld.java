package egss.chatapp.utils;

import egss.chatapp.models.Chat;
import egss.chatapp.models.User;
import egss.chatapp.services.PusherConnection;

public class SessionManagerOld {

    // Stores the logged-in username in memory (can extend to token/session)
    private static User currentUser = null;
    private static PusherConnection pusherConnection;
    private static Chat currentChat;

    public static void login(User user) {
        currentUser = user;
    }

    public static void logout() {
        currentUser = null;
        if (pusherConnection != null) {
            pusherConnection.disconnect();
            pusherConnection = null;
        }
    }

    public static boolean isAuthenticated() {
        return currentUser != null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static PusherConnection getPusherConnection() {
        return pusherConnection;
    }

    public static void setPusherConnection(PusherConnection pusherConn) {
        pusherConnection = pusherConn;
    }

    public static Chat getChat() {
        return currentChat;
    }

    public static void setChat(Chat chat) {
        currentChat = chat;
    }
}
