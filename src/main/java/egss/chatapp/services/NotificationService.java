package egss.chatapp.services;

import egss.chatapp.config.AppConfig;

import java.awt.*;
import java.awt.TrayIcon.MessageType;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public class NotificationService {

    private static TrayIcon trayIcon;
    private static boolean initialized = false;

    // Remove static initializer block - initialize lazily
    private static void initializeTrayIcon() {
        if (initialized) return;

        synchronized (NotificationService.class) {
            if (initialized) return;

            if (SystemTray.isSupported()) {
                try {
                    SystemTray tray = SystemTray.getSystemTray();
                    // Extract icon from resources to temp file
                    String iconPath = extractIconTemp("/images/icon.png");
                    Image image = Toolkit.getDefaultToolkit().createImage(iconPath);

                    trayIcon = new TrayIcon(image, AppConfig.APP_NAME + " Notifications");
                    trayIcon.setImageAutoSize(true);
                    tray.add(trayIcon);

                } catch (Exception e) {
                    System.err.println("Failed to initialize system tray: " + e.getMessage());
                    trayIcon = null;
                }
            }
            initialized = true;
        }
    }

    public static void showNotification(String title, String message) {
        AsyncService.runAsync(() -> {
            try {
                String os = System.getProperty("os.name").toLowerCase(Locale.ENGLISH);
                String iconPath = extractIconTemp(AppConfig.APP_LOGO_PATH); // relative path in resources

                if (os.contains("win")) {
                    String psCommand = String.format(
                            "powershell -command \"[Windows.UI.Notifications.ToastNotificationManager, Windows.UI.Notifications, ContentType = WindowsRuntime] > $null;" +
                                    "$notifier = [Windows.UI.Notifications.ToastNotificationManager]::CreateToastNotifier('%s');" +
                                    "$notifier.History.Clear();" + // Clear notification history
                                    "$template = [Windows.UI.Notifications.ToastTemplateType]::ToastImageAndText02;" +
                                    "$xml = [Windows.UI.Notifications.ToastNotificationManager]::GetTemplateContent($template);" +
                                    "$xml.GetElementsByTagName('image')[0].SetAttribute('src', '%s');" +
                                    "$textElements = $xml.GetElementsByTagName('text');" +
                                    "$textElements[0].AppendChild($xml.CreateTextNode('%s')) | Out-Null;" +
                                    "$textElements[1].AppendChild($xml.CreateTextNode('%s')) | Out-Null;" +
                                    "$toast = [Windows.UI.Notifications.ToastNotification]::new($xml);" +
                                    "$notifier.Show($toast);\"",
                            AppConfig.APP_NAME, iconPath, title.replace("\"","'"), message.replace("\"","'")
                    );
                    Runtime.getRuntime().exec(psCommand);

                } else if (os.contains("mac")) {
                    // macOS osascript notification
                    String script = String.format(
                            "display notification \"%s\" with title \"%s\"",
                            escapeForAppleScript(message),
                            escapeForAppleScript(AppConfig.APP_NAME)
                    );
                    new ProcessBuilder("osascript", "-e", script).start();

                } else if (os.contains("nux") || os.contains("nix")) {
                    // Linux notify-send notification
                    new ProcessBuilder("notify-send", AppConfig.APP_NAME, message, "-i", iconPath).start();

                } else {
                    // Fallback: SystemTray (initialize lazily)
                    initializeTrayIcon();
                    showSystemTray(title, message, MessageType.INFO);
                }

            } catch (Exception e) {
                e.printStackTrace();
                initializeTrayIcon();
                showSystemTray(title, message, MessageType.INFO);
            }
        });
    }

    private static void showSystemTray(String title, String message, MessageType type) {
        if (trayIcon != null) {
            trayIcon.displayMessage(title, message, type);
        } else {
            System.out.println("Notification: " + title + " - " + message);
        }
    }

    private static String extractIconTemp(String resourcePath) throws Exception {
        InputStream in = NotificationService.class.getResourceAsStream(resourcePath);
        if (in == null) throw new IllegalArgumentException("Resource not found: " + resourcePath);

        String suffix = resourcePath.contains(".") ? resourcePath.substring(resourcePath.lastIndexOf(".")) : ".png";
        Path tempFile = Files.createTempFile("chatapp-icon", suffix);
        Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
        tempFile.toFile().deleteOnExit();
        return tempFile.toAbsolutePath().toString();
    }

    private static String escapeForAppleScript(String text) {
        return text.replace("\"", "\\\"");
    }
}