package egss.chatapp.ui;

import egss.chatapp.controllers.AdminLivechatController;
import egss.chatapp.controllers.TicketsController;
import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.TicketDAO;
import egss.chatapp.layout.MasterController;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Ticket;
import egss.chatapp.services.AsyncService;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class TicketItemFactory {

    public static Node build(Ticket ticket) {
        // 🔹 Ticket ID
        Label idLabel = new Label("#" + ticket.getTicketNumber());
        idLabel.getStyleClass().add("title");
        if(ticket.getStatus()) {
            idLabel.getStyleClass().add("unread");
        } else {
            idLabel.getStyleClass().add("read");
        }

        // 🔹 Spacer
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // 🔹 Date
        String dateTime = ticket.getCreatedAt() != null ? ticket.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")) : "";
        Label dateLabel = new Label(dateTime);
        dateLabel.getStyleClass().add("date");

        // 🔹 Top row: [ID | Spacer | Date]
        HBox headerBox = new HBox(idLabel, spacer, dateLabel);
        headerBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        // 🔹 Subject
        Label subjectLabel = new Label(ticket.getSubject());
        subjectLabel.getStyleClass().add("subject");
        subjectLabel.setMaxWidth(Double.MAX_VALUE);

        // 🔹 Message
        Label messageLabel = new Label(ticket.getMessage());
        messageLabel.getStyleClass().add("message");
        messageLabel.setMaxWidth(Double.MAX_VALUE);
        messageLabel.setWrapText(true);

        // 🔹 Reply Button
        Button replyButton = new Button("Reply");
        replyButton.getStyleClass().add("reply");
        replyButton.setOnAction(e -> {
            AsyncService.runAsync(() -> {
                try {
                    ticket.setStatus(false);
                    new TicketDAO().update(ticket);
                } catch (SQLException ex) {
                    throw new RuntimeException(ex);
                }
            }).thenRun(() -> {
                AsyncService.runOnFxThread(() -> {
                    FXMLLoader loader = new FXMLLoader(TicketItemFactory.class.getResource("/egss/chatapp/admin-livechat-view.fxml"));
                    try {
                        MasterController.getInstance().setContent("/egss/chatapp/admin-livechat-view.fxml", "Livechat");
                        Parent root = loader.load();
                        AdminLivechatController adminLivechatController = loader.getController();
                        Chat chat = new ChatDAO().findLatestChatByUser(ticket.getUserId());
                        adminLivechatController.openChatAsync(chat);
                    } catch (SQLException | IOException ex) {
                        throw new RuntimeException(ex);
                    }
                });
            });
        });


        // 🔹 Reply HBox
        HBox replyContainer = new HBox(replyButton);
        replyContainer.setAlignment(Pos.CENTER_RIGHT);

        // 🔹 Ticket item box
        VBox ticketItemBox = new VBox(headerBox, subjectLabel, messageLabel, replyContainer);
        ticketItemBox.getStyleClass().add("ticket-item");
        ticketItemBox.setSpacing(4);

        return ticketItemBox;
    }
}
