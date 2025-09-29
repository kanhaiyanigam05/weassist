package egss.chatapp.config;

public final class AppConfig {

    // Prevent instantiation
    private AppConfig() {}

    // ================================ localhost config =========================
    /*
    public static final String DB_URL = "jdbc:mysql://localhost:3306/chatapp";
    public static final String DB_USER = "root";
    public static final String DB_PASSWORD = "";
     */

    // Database
    public static final String DB_URL = "jdbc:mysql://45.33.16.65/seonlineopi_weassist" +
            "?useSSL=false" +
            "&allowPublicKeyRetrieval=true" +
            "&cachePrepStmts=true" +
            "&prepStmtCacheSize=250" +
            "&prepStmtCacheSqlLimit=2048" +
            "&useServerPrepStmts=true" +
            "&rewriteBatchedStatements=true";

    public static final String DB_USER = "seonlineopi_weassist";
    public static final String DB_PASSWORD = "seonlineopi_weassist";

    // Pusher
    /*public static final String PUSHER_APP_ID = "2049240";
    public static final String PUSHER_KEY = "679c0c63fb315be77435";
    public static final String PUSHER_SECRET = "5e2acf18bb410dee7889";
    public static final String PUSHER_CLUSTER = "ap2";*/
    public static final String PUSHER_APP_ID = "2052531";
    public static final String PUSHER_KEY = "0cc230488d4314f69b0f";
    public static final String PUSHER_SECRET = "7b2fe30951f7cfd63d50";
    public static final String PUSHER_CLUSTER = "mt1";

    // Other global settings
    public static final String APP_NAME = "We Assist";
    public static final String APP_LOGO_PATH = "/images/icon.png";
}
