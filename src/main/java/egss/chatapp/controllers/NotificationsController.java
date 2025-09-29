package egss.chatapp.controllers;

import egss.chatapp.models.Notification;
import egss.chatapp.notifications.Notifications;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;

import java.time.format.DateTimeFormatter;

public class NotificationsController {
    @FXML private TabPane tabs;
    @FXML private ListView<Notification> unreadList;
    @FXML private ListView<Notification> readList;
    @FXML private Button markAllReadBtn;

    private final ObservableList<Notification> unreadItems = FXCollections.observableArrayList();
    private final ObservableList<Notification> readItems = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        unreadList.setItems(unreadItems);
        readList.setItems(readItems);

        unreadList.setCellFactory(v -> cell(true));
        readList.setCellFactory(v -> cell(false));

        // Load data
        reload();

        markAllReadBtn.setOnAction(e -> {
            Notifications.markAllAsRead();
            reload();
        });
    }

    private void reload() {
        Platform.runLater(() -> {
            unreadItems.setAll(Notifications.getUnread());
            readItems.setAll(Notifications.getRead());
        });
    }

    private ListCell<Notification> cell(boolean unread) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Notification item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                var title = item.getTitle();
                var message = item.getMessage();
                var time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(item.getCreatedAt().atZone(java.time.ZoneId.systemDefault()));

                var titleLbl = new Label(title);
                titleLbl.getStyleClass().add("notif-title");
                var msgLbl = new Label(message);
                msgLbl.getStyleClass().add("notif-message");
                var timeLbl = new Label(time);
                timeLbl.getStyleClass().add("notif-time");

                var box = new HBox(12, titleLbl, new Label("-"), msgLbl);
                box.setStyle("-fx-text-fill: #000;");
                var container = new HBox(12, box, new HBox(), timeLbl);
                container.setFillHeight(true);
                container.setSpacing(12);
                container.setStyle("-fx-alignment: CENTER_LEFT; -fx-padding: 8 12;");

                if (unread) {
                    container.getStyleClass().add("notif-unread");
                } else {
                    container.getStyleClass().add("notif-read");
                }

                setGraphic(container);

                setOnMouseClicked(evt -> {
                    if (evt.getButton() == MouseButton.PRIMARY && evt.getClickCount() == 2 && unread) {
                        Notifications.markAsRead(item.getId());
                        reload();
                    }
                });
                setContextMenu(makeContextMenu(item, unread));
            }
        };
    }

    private ContextMenu makeContextMenu(Notification n, boolean unread) {
        var menu = new ContextMenu();
        if (unread) {
            var markRead = new MenuItem("Mark as read");
            markRead.setOnAction(e -> {
                Notifications.markAsRead(n.getId());
                reload();
            });
            menu.getItems().add(markRead);
        }
        return menu;
    }
}