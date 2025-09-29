package egss.chatapp.controllers;

import egss.chatapp.dao.TicketDAO;
import egss.chatapp.dao.UserDAO;
import egss.chatapp.models.Ticket;
import egss.chatapp.models.User;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.services.TicketService;
import egss.chatapp.ui.TicketItemFactory;
import egss.chatapp.utils.Helpers;
import egss.chatapp.utils.SessionManager;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class TicketsControllerOld {

    @FXML protected VBox ticketWrapper;

    private final TicketService ticketService = new TicketService();

    protected final BooleanProperty loading = new SimpleBooleanProperty(false);


    Map<Long, Ticket> ticketMap = new HashMap<>();

    @FXML
    public void initialize() {
        //

        loadInitialTicketsAsync();

        // Subscribe to new-ticket events
        subscribeToNewTicketEvents();
    }


    private void loadInitialTicketsAsync() {
        loading.set(true);

        // Show loading in chat list
        AsyncService.runOnFxThread(() -> {
            ticketWrapper.getChildren().clear();
            Label loadingLabel = new Label("Loading active tickets...");
            loadingLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 14px; -fx-padding: 20px;");
            ticketWrapper.getChildren().add(loadingLabel);
        });

        ticketService.loadOpenTicketsAsync("ASC", tickets -> {
            loading.set(false);
            ticketWrapper.getChildren().clear();

            if (tickets.isEmpty()) {
                Label noTicketsLabel = new Label("No active tickets");
                noTicketsLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 12px; -fx-padding: 20px;");
                ticketWrapper.getChildren().add(noTicketsLabel);
            } else {
                for (Ticket ticket : tickets) {
                    addTicketToUIAsync(ticket);
                }
                System.out.println("Admin: Loaded " + tickets.size() + " tickets: " + tickets.toString());
            }
        }, error -> {
            loading.set(false);
            ticketWrapper.getChildren().clear();
            Label errorLabel = new Label("Error loading chats: " + error.getMessage());
            errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px; -fx-padding: 20px;");
            ticketWrapper.getChildren().add(errorLabel);
            System.err.println("Error loading initial chats: " + error.getMessage());
        });
    }


    private Node createTicketRow(Ticket ticket) {
        return TicketItemFactory.build(ticket);
    }

    private void addTicketToUIAsync(Ticket ticket) {
        ticketMap.put(ticket.getId(), ticket);

        AsyncService.runOnFxThread(() -> {
            ticketWrapper.getChildren().addFirst(createTicketRow(ticket));
        });
    }


    private void subscribeToNewTicketEvents() {
        AsyncService.runNetworkAsync(() -> {
            PusherConnection pc = SessionManager.getPusherConnection();
            if (pc != null) {
                pc.bind("tickets", "ticket.created", event -> {
                    // Process new chat in the background
                    AsyncService.runAsync(() -> {
                        try {
                            System.out.println("New ticket received: " + event.getData());
                            return Helpers.extractLong(event.getData(), "\"ticketId\"");
                        } catch (Exception e) {
                            System.err.println("Error parsing new chat event: " + e.getMessage());
                            return null;
                        }
                    }).thenAccept(ticketId -> {
                        if (ticketId != null) {
                            AsyncService.runOnFxThread(() -> handleNewTicketAsync(ticketId));
                        }
                    });
                });
            }
            return null;
        });
    }


    public void handleNewTicketAsync(Long ticketId) {
        // Fetch chat details in background
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        TicketDAO ticketDAO = new TicketDAO();
                        return ticketDAO.findById(ticketId);
                    } catch (SQLException e) {
                        throw new RuntimeException("Failed to fetch new chat", e);
                    }
                },
                newTicket -> {
                    if (newTicket != null && !ticketMap.containsKey(newTicket.getId())) {
                        addTicketToUIAsync(newTicket);
                        System.out.println("Admin: New chat added - " + newTicket.getTicketNumber());

                        // Only use one notification system - the new unified system
                        User user;
                        try {
                            user = new UserDAO().getUserById(newTicket.getUserId());
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                        if (user != null) {
                            Notifications.publishNewTicket(newTicket);
                        }

                        // Remove duplicate notification service call
                        // NotificationService.showNotification("A new chat received", "You have received a chat from " + newTicket.getName());
                    }
                },
                error -> {
                    System.err.println("Error handling new chat: " + error.getMessage());
                }
        );
    }

    public void cleanup() {
        // Unbind UI properties
        loading.unbind();

        // Clear UI children
        if (ticketWrapper != null) {
            ticketWrapper.getChildren().clear();
        }

        // Cancel event subscriptions
        PusherConnection pc = SessionManager.getPusherConnection();
        if (pc != null) {
            pc.unsubscribe("tickets");
        }

        // Clear cached tickets
        ticketMap.clear();

        System.out.println("TicketsController cleaned up");
    }


}
