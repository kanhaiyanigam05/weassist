package egss.chatapp.notifications;

public final class NotificationConfig {
    private boolean enableSystemTray = true;
    private boolean enableInAppToast = true;
    private boolean enableSound = true;

    public boolean isEnableSystemTray() {
        return enableSystemTray;
    }

    public NotificationConfig setEnableSystemTray(boolean enableSystemTray) {
        this.enableSystemTray = enableSystemTray;
        return this;
    }

    public boolean isEnableInAppToast() {
        return enableInAppToast;
    }

    public NotificationConfig setEnableInAppToast(boolean enableInAppToast) {
        this.enableInAppToast = enableInAppToast;
        return this;
    }

    public boolean isEnableSound() {
        return enableSound;
    }

    public NotificationConfig setEnableSound(boolean enableSound) {
        this.enableSound = enableSound;
        return this;
    }
}