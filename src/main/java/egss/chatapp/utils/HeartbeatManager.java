package egss.chatapp.utils;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Utility class to manage user heartbeat (online status).
 * Client sends periodic pings to the server so that the server
 * knows if the user is online or offline.
 */
public class HeartbeatManager {

    private static final int HEARTBEAT_INTERVAL = 5;   // seconds
    private static final int TIMEOUT = 3000;           // ms

    private final String serverUrl;
    private final String userId;
    private final ScheduledExecutorService scheduler;

    private volatile boolean online = false;

    public HeartbeatManager(String serverUrl, String userId) {
        this.serverUrl = serverUrl;
        this.userId = userId;
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    /**
     * Starts the heartbeat scheduler.
     */
    public void start() {
        scheduler.scheduleAtFixedRate(this::sendHeartbeat,
                0, HEARTBEAT_INTERVAL, TimeUnit.SECONDS);
    }

    /**
     * Stops the heartbeat scheduler.
     */
    public void stop() {
        scheduler.shutdownNow();
    }

    /**
     * Send heartbeat to the server.
     */
    private void sendHeartbeat() {
        try {
            URL url = new URL(serverUrl + "/heartbeat?user=" + userId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(TIMEOUT);
            conn.setReadTimeout(TIMEOUT);
            conn.setRequestMethod("GET");

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                online = true;
                System.out.println("✅ Heartbeat OK - user online");
            } else {
                online = false;
                System.out.println("⚠️ Heartbeat failed - server returned " + responseCode);
            }
        } catch (Exception e) {
            online = false;
            System.out.println("❌ Heartbeat error: " + e.getMessage());
        }
    }

    /**
     * Returns the last known online state of the user.
     */
    public boolean isOnline() {
        return online;
    }
}
