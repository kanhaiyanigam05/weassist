package egss.chatapp.ui;

import egss.chatapp.dao.UserDAO;
import egss.chatapp.models.Message;
import egss.chatapp.models.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class MessageNodeFactory {

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm");

    public static Node buildMessageNode(Message message, Long currentUserId) {
        boolean isMyMessage = Objects.equals(message.getSenderId(), currentUserId);

        VBox messageContainer = new VBox(2);
        messageContainer.setPadding(new Insets(5, 10, 5, 10));

        // Message header (sender name and time)
        HBox header = createMessageHeader(message, isMyMessage);

        // Message content
        Label messageLabel = createMessageLabel(message.getMessage(), isMyMessage);

        messageContainer.getChildren().addAll(header, messageLabel);

        // Align based on sender
        if (isMyMessage) {
            messageContainer.setAlignment(Pos.CENTER_RIGHT);
            messageContainer.setStyle("-fx-background-color: #007bff; -fx-background-radius: 10px; -fx-max-width: 70%;");
        } else {
            messageContainer.setAlignment(Pos.CENTER_LEFT);
            messageContainer.setStyle("-fx-background-color: #f1f1f1; -fx-background-radius: 10px; -fx-max-width: 70%;");
        }

        // Outer container for proper alignment
        HBox outerContainer = new HBox();
        outerContainer.setPadding(new Insets(2, 0, 2, 0));

        if (isMyMessage) {
            outerContainer.setAlignment(Pos.CENTER_RIGHT);
        } else {
            outerContainer.setAlignment(Pos.CENTER_LEFT);
        }

        outerContainer.getChildren().add(messageContainer);

        return outerContainer;
    }

    private static HBox createMessageHeader(Message message, boolean isMyMessage) {
        HBox header = new HBox(5);

        // Sender name
        String senderName = getSenderName(message.getSenderId());
        Label senderLabel = new Label(senderName);
        senderLabel.setFont(Font.font("System", FontWeight.BOLD, 11));

        // Timestamp
        Label timeLabel = new Label(message.getCreatedAt().format(TIME_FORMATTER));
        timeLabel.setFont(Font.font("System", 10));
        timeLabel.setStyle("-fx-text-fill: #666666;");

        if (isMyMessage) {
            senderLabel.setStyle("-fx-text-fill: white;");
            timeLabel.setStyle("-fx-text-fill: #e0e0e0;");
            header.setAlignment(Pos.CENTER_RIGHT);
            header.getChildren().addAll(timeLabel, senderLabel);
        } else {
            senderLabel.setStyle("-fx-text-fill: #333333;");
            header.setAlignment(Pos.CENTER_LEFT);
            header.getChildren().addAll(senderLabel, timeLabel);
        }

        return header;
    }

    private static Label createMessageLabel(String messageText, boolean isMyMessage) {
        Label messageLabel = new Label(messageText);
        messageLabel.setWrapText(true);
        messageLabel.setFont(Font.font("System", 12));

        if (isMyMessage) {
            messageLabel.setStyle("-fx-text-fill: white;");
        } else {
            messageLabel.setStyle("-fx-text-fill: #333333;");
        }

        return messageLabel;
    }

    private static String getSenderName(Long senderId) {
        try {
            UserDAO userDAO = new UserDAO();
            User sender = userDAO.getUserById(senderId);
            return sender != null ? sender.getUsername() : "Unknown User";
        } catch (SQLException e) {
            System.err.println("Error fetching sender name: " + e.getMessage());
            return "Unknown User";
        }
    }
}