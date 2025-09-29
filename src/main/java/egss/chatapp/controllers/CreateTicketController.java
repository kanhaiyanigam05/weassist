package egss.chatapp.controllers;

import egss.chatapp.dao.MessageDAO;
import egss.chatapp.dao.TicketDAO;
import egss.chatapp.models.Ticket;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.utils.SessionManager;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class CreateTicketController {

    @FXML private TextField subjectField;
    @FXML private TextArea messageField;
    @FXML private Button submitBtn;
    @FXML private Label ticketStatusText;
    private boolean hasValidationErrors = false;


    protected final BooleanProperty loading = new SimpleBooleanProperty(false);
    protected final BooleanProperty sendingTicket = new SimpleBooleanProperty(false);
    public BooleanProperty loadingProperty() { return loading; }
    public BooleanProperty sendingTicketProperty() { return sendingTicket; }

    @FXML
    public void initialize() {
        submitBtn.setOnAction(event -> onSubmitClick());
    }

    @FXML
    public void onSubmitClick() {
        hasValidationErrors = false;

        if (subjectField.getText().trim().isEmpty()) {
            subjectField.setStyle("-fx-border-color: red;");
            hasValidationErrors = true;
        } else {
            subjectField.setStyle("");
        }

        if (messageField.getText().trim().isEmpty()) {
            messageField.setStyle("-fx-border-color: red;");
            hasValidationErrors = true;
        } else {
            messageField.setStyle("");
        }

        if (!hasValidationErrors) {
            Ticket ticket = new Ticket();
            ticket.setTicketNumber("TKT" + System.currentTimeMillis());
            ticket.setSubject(subjectField.getText().trim());
            ticket.setMessage(messageField.getText().trim());
            ticket.setUserId(SessionManager.getCurrentUser().getId());
            ticket.setStatus(true);
            ticket.setCreatedAt(LocalDateTime.now());

            submitBtn.setDisable(true);
            try {

                // Save to database in background
                AsyncService.runDatabaseAsync(() -> {
                    TicketDAO ticketDAO = new TicketDAO();
                    ticketDAO.save(ticket);
                    return ticket;
                }).thenCompose(savedTicket -> {
                    // Send via Pusher
                    return AsyncService.runNetworkAsync(() -> {
                        PusherConnection pc = SessionManager.getPusherConnection();
                        if (pc != null) {
                            pc.sendTicket(ticket);
                        }
                        return savedTicket;
                    });
                }).thenAccept(result -> {
                    AsyncService.runOnFxThread(() -> {
                        sendingTicket.set(false);
                        Notifications.publishNewTicket(ticket);
                        System.out.println("User message sent successfully: " + ticket.getMessage());
                    });
                }).exceptionally(throwable -> {
                    AsyncService.runOnFxThread(() -> {
                        sendingTicket.set(false);
//                sendBtn.setDisable(false);
                        System.err.println("Failed to send ticket");
                        // Restore the message text so user can try again
                        AsyncService.runOnFxThread(() -> {
                            if (subjectField.getText().trim().isEmpty()) {
                                subjectField.setText(ticket.getSubject());
                            }
                            if (messageField.getText().trim().isEmpty()) {
                                messageField.setText(ticket.getMessage());
                            }
                        });

                        ticketStatusText.setText("Failed to send message: " + throwable.getMessage());
                    });
                    System.err.println("Error sending message: " + throwable.getMessage());
                    throwable.printStackTrace();
                    return null;
                });

                clearForm();
            } catch (Exception e) {
                System.err.println("Failed to save ticket: " + e.getMessage());
            } finally {
                submitBtn.setDisable(false);
            }

            clearForm();
        }
    }

    private void clearForm() {
        subjectField.clear();
        messageField.clear();
        subjectField.setStyle("");
        messageField.setStyle("");
    }
    public void cleanup() {
        // Remove button handler to prevent leaks
        if (submitBtn != null) {
            submitBtn.setOnAction(null);
        }

        // Clear bindings on properties
        loading.unbind();
        sendingTicket.unbind();

        // Reset flags
        hasValidationErrors = false;
        loading.set(false);
        sendingTicket.set(false);

        // Clear UI fields and reset styles
        if (subjectField != null) {
            subjectField.clear();
            subjectField.setStyle("");
        }
        if (messageField != null) {
            messageField.clear();
            messageField.setStyle("");
        }
        if (ticketStatusText != null) {
            ticketStatusText.setText("");
        }

        // Nullify references for GC
        subjectField = null;
        messageField = null;
        submitBtn = null;
        ticketStatusText = null;

        System.out.println("CreateTicketController cleaned up.");
    }

}
