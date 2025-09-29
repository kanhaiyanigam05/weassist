package egss.chatapp.utils;

import egss.chatapp.config.AppConfig;
import egss.chatapp.dao.UserDAO;
import egss.chatapp.models.User;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.PusherConnection;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.Map;

public class Helpers {
    public static PusherConnection ensureUserPusherAndSubscribe(Long chatId) {
        // Only initialize for non-admin users or when no global connection exists
        PusherConnection pusher = SessionManager.getPusherConnection();
        if (pusher == null) {
            pusher = new PusherConnection();
            SessionManager.setPusherConnection(pusher);
        }
        return pusher;
    }

    public static String formatMessageTime(java.time.LocalDateTime ts) {
        if (ts == null) {
            return "";
        }

        if (ts.toLocalDate().isEqual(java.time.LocalDate.now())) {
            // Today → show time with AM/PM
            return ts.format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a"));
        } else {
            // Older → show date
            return ts.format(java.time.format.DateTimeFormatter.ofPattern("d/M/yy"));
        }
    }

    public static String getResourceTempPath(String resourcePath) throws Exception {
        InputStream in = Helpers.class.getResourceAsStream(resourcePath);
        if (in == null) {
            throw new IllegalArgumentException("Resource not found: " + resourcePath);
        }
        String suffix = resourcePath.contains(".") ? resourcePath.substring(resourcePath.lastIndexOf(".")) : null;
        Path tempFile = Files.createTempFile("chatapp-icon", suffix);
        Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
        tempFile.toFile().deleteOnExit();
        return tempFile.toAbsolutePath().toString();
    }



    public static Long extractLong(String json, String key) {
        if (json == null) return null;
        try {
            int i = json.indexOf(key);
            if (i < 0) return null;
            int colon = json.indexOf(':', i);
            int start = colon + 1;
            while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '"')) start++;
            int end = start;
            while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
            return Long.parseLong(json.substring(start, end));
        } catch (Exception e) {
            return null;
        }
    }

    public static String extractString(String json, String key) {
        if (json == null) return null;
        try {
            int i = json.indexOf(key);
            if (i < 0) return null;
            int firstQuote = json.indexOf('"', i + key.length());
            int secondQuote = json.indexOf('"', firstQuote + 1);
            return json.substring(firstQuote + 1, secondQuote);
        } catch (Exception e) {
            return null;
        }
    }
}
