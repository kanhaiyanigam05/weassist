package egss.chatapp.notifications.impl;

import egss.chatapp.notifications.NotificationPayload;
import egss.chatapp.notifications.NotificationService;

import java.awt.*;
import java.awt.image.BufferedImage;

public final class SystemTrayNotificationServiceOld implements NotificationService {
    private final String appName;
    private TrayIcon trayIcon;

    public SystemTrayNotificationServiceOld(String appName) {
        this.appName = appName != null ? appName : "ChatApp";
        setupTrayIcon();
    }

    private void setupTrayIcon() {
        if (!SystemTray.isSupported()) return;
        try {
            SystemTray tray = SystemTray.getSystemTray();
            if (trayIcon == null) {
                Image image = createDefaultImage();
                trayIcon = new TrayIcon(image, appName);
                trayIcon.setImageAutoSize(true);
                tray.add(trayIcon);
            }
        } catch (Exception ignored) {
        }
    }

    private Image createDefaultImage() {
        int size = 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(0x2D7DFF));
        g2.fillOval(0, 0, size - 1, size - 1);
        g2.setColor(Color.WHITE);
        g2.drawString("C", 4, 12);
        g2.dispose();
        return img;
    }

    @Override
    public void send(NotificationPayload payload) {
        if (trayIcon == null) return;
        TrayIcon.MessageType type = TrayIcon.MessageType.NONE;
        trayIcon.displayMessage(payload.getTitle(), payload.getMessage(), type);
    }

    @Override
    public void close() {
        if (trayIcon != null) {
            SystemTray tray = SystemTray.getSystemTray();
            tray.remove(trayIcon);
            trayIcon = null;
        }
    }
}