package egss.chatapp.notifications.impl;

import egss.chatapp.notifications.NotificationPayload;
import egss.chatapp.notifications.NotificationService;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

public final class InAppNotificationService implements NotificationService {
    private final Supplier<Window> windowSupplier;

    public InAppNotificationService(Supplier<Window> windowSupplier) {
        this.windowSupplier = Objects.requireNonNull(windowSupplier, "windowSupplier");
    }

    @Override
    public void send(NotificationPayload payload) {
        Platform.runLater(() -> showToast(payload));
    }

    private void showToast(NotificationPayload payload) {
        /*Window window = windowSupplier.get();
        if (window == null) return;

        Popup popup = new Popup();
        popup.setAutoFix(true);
        popup.setAutoHide(true);

        HBox root = new HBox(12);
        root.setAlignment(Pos.CENTER_LEFT);
        root.setPadding(new Insets(10, 14, 10, 14));
        root.setStyle("-fx-background-color: rgba(45, 125, 255, 0.95); -fx-background-radius: 8;");
        root.setEffect(new DropShadow(12, Color.color(0, 0, 0, 0.35)));

        Label title = new Label(payload.getTitle());
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: white; -fx-font-size: 13px;");
        Label msg = new Label(payload.getMessage());
        msg.setStyle("-fx-text-fill: white; -fx-font-size: 12px;");

        StackPane container = new StackPane(new VBox(title, msg));
        container.setPadding(new Insets(2, 4, 2, 0));

        root.getChildren().add(container);
        popup.getContent().add(root);

        double margin = 16;
        double width = 360;
        root.setMinWidth(width);
        root.setMaxWidth(width);

        popup.show(window);
        popup.setX(window.getX() + window.getWidth() - width - margin);
        popup.setY(window.getY() - margin - 80);

        AtomicBoolean closing = new AtomicBoolean(false);
        PauseTransition hold = new PauseTransition(Duration.seconds(3));
        hold.setOnFinished(e -> {
            if (closing.compareAndSet(false, true)) {
                FadeTransition fade = new FadeTransition(Duration.millis(220), root);
                fade.setFromValue(1.0);
                fade.setToValue(0.0);
                fade.setOnFinished(ev -> popup.hide());
                fade.play();
            }
        });

        root.setOnMouseClicked(e -> popup.hide());
        hold.play();*/
    }
}