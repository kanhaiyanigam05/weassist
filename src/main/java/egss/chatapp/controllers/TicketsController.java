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
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TicketsController {

    @FXML private TabPane ticketTabPane;

    @FXML private Tab allTab;
    @FXML private Tab unreadTab;
    @FXML private Tab readTab;

    @FXML private VBox allTicketsWrapper;
    @FXML private VBox unreadTicketsWrapper;
    @FXML private VBox readTicketsWrapper;

    private final TicketService ticketService = new TicketService();
    private final BooleanProperty loading = new SimpleBooleanProperty(false);

    private final Map<Long, Ticket> ticketMap = new HashMap<>();

    @FXML
    public void initialize() {
        loadInitialTicketsAsync();
        subscribeToNewTicketEvents();

        // Refresh tab when switched
        ticketTabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            refreshTabContent(newTab);
        });
    }

    /** Load tickets initially */
    private void loadInitialTicketsAsync() {
        loading.set(true);

        // Show loading message
        AsyncService.runOnFxThread(() -> {
            clearAllWrappers();
            Label loadingLabel = new Label("Loading active tickets...");
            loadingLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 14px; -fx-padding: 20px;");
            allTicketsWrapper.getChildren().add(loadingLabel);
        });

        ticketService.loadOpenTicketsAsync("ASC", tickets -> {
            loading.set(false);
            ticketMap.clear();
            clearAllWrappers();

            if (tickets.isEmpty()) {
                Label noTicketsLabel = new Label("No active tickets");
                noTicketsLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 12px; -fx-padding: 20px;");
                allTicketsWrapper.getChildren().add(noTicketsLabel);
            } else {
                for (Ticket ticket : tickets) {
                    addTicketToUIAsync(ticket);
                }
                System.out.println("Loaded " + tickets.size() + " tickets.");
            }
        }, error -> {
            loading.set(false);
            clearAllWrappers();
            Label errorLabel = new Label("Error loading tickets: " + error.getMessage());
            errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px; -fx-padding: 20px;");
            allTicketsWrapper.getChildren().add(errorLabel);
            System.err.println("Error loading tickets: " + error.getMessage());
        });
    }

    /** Creates a UI node for a ticket */
    private Node createTicketRow(Ticket ticket) {
        return TicketItemFactory.build(ticket);
    }

    /** Adds ticket to correct UI sections */
    private void addTicketToUIAsync(Ticket ticket) {
        ticketMap.put(ticket.getId(), ticket);

        AsyncService.runOnFxThread(() -> {
            Node ticketRow = createTicketRow(ticket);
            allTicketsWrapper.getChildren().addFirst(ticketRow);

            if (!ticket.getStatus()) {
                readTicketsWrapper.getChildren().addFirst(createTicketRow(ticket));
            } else {
                unreadTicketsWrapper.getChildren().addFirst(createTicketRow(ticket));
            }
        });
    }

    /** Subscribe to new ticket events */
    private void subscribeToNewTicketEvents() {
        AsyncService.runNetworkAsync(() -> {
            PusherConnection pc = SessionManager.getPusherConnection();
            if (pc != null) {
                pc.bind("tickets", "ticket.created", event -> {
                    AsyncService.runAsync(() -> {
                        try {
                            return Helpers.extractLong(event.getData(), "\"ticketId\"");
                        } catch (Exception e) {
                            System.err.println("Error parsing new ticket event: " + e.getMessage());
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

    /** Handle a new ticket from server */
    public void handleNewTicketAsync(Long ticketId) {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        TicketDAO ticketDAO = new TicketDAO();
                        return ticketDAO.findById(ticketId);
                    } catch (SQLException e) {
                        throw new RuntimeException("Failed to fetch new ticket", e);
                    }
                },
                newTicket -> {
                    if (newTicket != null && !ticketMap.containsKey(newTicket.getId())) {
                        addTicketToUIAsync(newTicket);
                        System.out.println("New ticket added - " + newTicket.getTicketNumber());

                        try {
                            User user = new UserDAO().getUserById(newTicket.getUserId());
                            if (user != null) {
                                Notifications.publishNewTicket(newTicket);
                            }
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    }
                },
                error -> System.err.println("Error handling new ticket: " + error.getMessage())
        );
    }

    /** Refresh only selected tab */
    private void refreshTabContent(Tab selectedTab) {
        if (selectedTab == allTab) {
            reloadTicketsByFilter(null);
        } else if (selectedTab == unreadTab) {
            reloadTicketsByFilter(false);
        } else if (selectedTab == readTab) {
            reloadTicketsByFilter(true);
        }
    }

    /** Reload tickets based on read/unread filter */
    private void reloadTicketsByFilter(Boolean readStatus) {
        clearAllWrappers();

        List<Ticket> tickets = ticketMap.values().stream().toList();
        for (Ticket ticket : tickets) {
            if (readStatus == null) {
                allTicketsWrapper.getChildren().add(createTicketRow(ticket));
            } else if (ticket.getStatus() != readStatus) {
                if (readStatus) {
                    readTicketsWrapper.getChildren().add(createTicketRow(ticket));
                } else {
                    unreadTicketsWrapper.getChildren().add(createTicketRow(ticket));
                }
            }
        }
    }

    private void clearAllWrappers() {
        allTicketsWrapper.getChildren().clear();
        unreadTicketsWrapper.getChildren().clear();
        readTicketsWrapper.getChildren().clear();
    }

    /** Cleanup subscriptions and resources */
    public void cleanup() {
        loading.unbind();
        clearAllWrappers();
        ticketMap.clear();

        PusherConnection pc = SessionManager.getPusherConnection();
        if (pc != null) {
            pc.unsubscribe("tickets");
        }

        System.out.println("TicketsController cleaned up");
    }
}
