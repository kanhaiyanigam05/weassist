package egss.chatapp.ui;

import egss.chatapp.models.Chat;
import egss.chatapp.utils.SessionManager;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class ChatRowFactory {

    public static Node build(Chat chat, String lastMessage, boolean hasUnread) {
        Label nameLabel = new Label(chat.getName());
        nameLabel.getStyleClass().add("chat-title");

        Label lastMsgLabel = new Label(lastMessage != null ? lastMessage : "");
        lastMsgLabel.getStyleClass().add("chat-subtitle");

        VBox infoBox = new VBox(nameLabel, lastMsgLabel);
        infoBox.setSpacing(2);

        Label timeLabel = new Label(
                chat.getUpdatedAt() != null
                        ? chat.getUpdatedAt().format(DateTimeFormatter.ofPattern("HH:mm"))
                        : ""
        );
        timeLabel.getStyleClass().add("chat-time");

        Label badge = new Label(hasUnread ? "●" : "");
        badge.getStyleClass().add("chat-unread");

        VBox rightBox = new VBox(timeLabel, badge);
        rightBox.setSpacing(4);

        HBox row = new HBox(infoBox, rightBox);
        row.setSpacing(10);
        row.setPadding(new Insets(8));
        HBox.setHgrow(infoBox, Priority.ALWAYS);
        row.getStyleClass().add("chat-row");

        if (SessionManager.getChat() != null && Objects.equals(SessionManager.getChat().getId(), chat.getId())) {
            row.getStyleClass().add("chat-row-active");
        }
        return row;
    }
}
