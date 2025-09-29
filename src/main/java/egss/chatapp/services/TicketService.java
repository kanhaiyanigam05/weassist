package egss.chatapp.services;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.TicketDAO;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Ticket;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class TicketService {
    private final TicketDAO ticketDAO = new TicketDAO();
    private final BooleanProperty loading = new SimpleBooleanProperty(false);

    public BooleanProperty loadingProperty() {
        return loading;
    }

    // Load all open tickets asynchronously
    public void loadOpenTicketsAsync(String order,
                                     Consumer<List<Ticket>> onSuccess,
                                     Consumer<Exception> onError) {
        loading.set(true);

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return ticketDAO.findAll(order);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                },
                tickets -> {
                    loading.set(false);
                    onSuccess.accept(tickets);
                },
                error -> {
                    loading.set(false);
                    onError.accept(error);
                }
        );
    }

    // Load all tickets asynchronously
    public void loadAllTicketsAsync(String order,
                                    Consumer<List<Ticket>> onSuccess,
                                    Consumer<Exception> onError) {
        loading.set(true);

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return ticketDAO.findAll(order);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                },
                chats -> {
                    loading.set(false);
                    onSuccess.accept(chats);
                },
                error -> {
                    loading.set(false);
                    onError.accept(error);
                }
        );
    }

    // Find ticket by ID asynchronously
    public void findTicketByIdAsync(Long id, Consumer<Ticket> onSuccess, Consumer<Exception> onError) {
        AsyncService.fetchDataWithUIUpdate(() -> {
            try {
                return ticketDAO.findById(id);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }, onSuccess, onError);
    }

    // Save ticket asynchronously
    public void saveTicketAsync(Ticket ticket,
                                Consumer<Ticket> onSuccess,
                                Consumer<Exception> onError) {
        AsyncService.runDatabaseAsync(() -> {
            ticketDAO.save(ticket);
            return ticket;
        }).thenAccept(savedTicket ->
                AsyncService.runOnFxThread(() -> onSuccess.accept(savedTicket))
        ).exceptionally(throwable -> {
            AsyncService.runOnFxThread(() -> onError.accept((Exception) throwable.getCause()));
            return null;
        });
    }

    // Update ticket asynchronously
    public void updateTicketAsync(Ticket ticket,
                                  Consumer<Ticket> onSuccess,
                                  Consumer<Exception> onError) {
        AsyncService.runDatabaseAsync(() -> {
            try {
                ticketDAO.update(ticket);
                return ticket;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }).thenAccept(updatedTicket ->
                AsyncService.runOnFxThread(() -> onSuccess.accept(updatedTicket))
        ).exceptionally(throwable -> {
            AsyncService.runOnFxThread(() -> onError.accept((Exception) throwable.getCause()));
            return null;
        });
    }

    // CompletableFuture methods for direct async handling
    public CompletableFuture<List<Ticket>> loadOpenTicketsAsync(String order) {
        return AsyncService.runDatabaseAsync(() -> {
            try {
                return ticketDAO.findAll(order);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Ticket> saveTicketAsync(Ticket ticket) {
        return AsyncService.runDatabaseAsync(() -> {
            ticketDAO.save(ticket);
            return ticket;
        });
    }
}