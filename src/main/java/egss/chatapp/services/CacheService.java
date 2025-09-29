package egss.chatapp.services;

import egss.chatapp.models.Chat;
import egss.chatapp.models.User;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class CacheService {
    private static final ConcurrentMap<String, User> userCache = new ConcurrentHashMap<>();
    private static final ConcurrentMap<Long, Chat> chatCache = new ConcurrentHashMap<>();

    // Cache expiry time (5 minutes)
    private static final long CACHE_EXPIRE_TIME = 5 * 60 * 1000;
    private static final ConcurrentMap<String, Long> cacheTimestamps = new ConcurrentHashMap<>();

    public static void cacheUser(String username, User user) {
        userCache.put(username, user);
        cacheTimestamps.put("user_" + username, System.currentTimeMillis());
    }

    public static User getCachedUser(String username) {
        String key = "user_" + username;
        Long timestamp = cacheTimestamps.get(key);
        if (timestamp != null && (System.currentTimeMillis() - timestamp) < CACHE_EXPIRE_TIME) {
            return userCache.get(username);
        } else {
            // Clean expired cache
            userCache.remove(username);
            cacheTimestamps.remove(key);
            return null;
        }
    }

    public static void cacheChat(Long chatId, Chat chat) {
        chatCache.put(chatId, chat);
        cacheTimestamps.put("chat_" + chatId, System.currentTimeMillis());
    }

    public static Chat getCachedChat(Long chatId) {
        String key = "chat_" + chatId;
        Long timestamp = cacheTimestamps.get(key);
        if (timestamp != null && (System.currentTimeMillis() - timestamp) < CACHE_EXPIRE_TIME) {
            return chatCache.get(chatId);
        } else {
            // Clean expired cache
            chatCache.remove(chatId);
            cacheTimestamps.remove(key);
            return null;
        }
    }

    public static void clearCache() {
        userCache.clear();
        chatCache.clear();
        cacheTimestamps.clear();
    }
}