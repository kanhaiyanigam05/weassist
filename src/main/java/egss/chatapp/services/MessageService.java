package egss.chatapp.services;

import egss.chatapp.dao.MessageDAO;
import egss.chatapp.models.Message;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class MessageService {
    private final MessageDAO messageDAO = new MessageDAO();
    private final BooleanProperty loading = new SimpleBooleanProperty(false);

    public BooleanProperty loadingProperty() {
        return loading;
    }

    // Asynchronous message loading with pagination
    public void loadMessagesAsync(Long chatId, int limit, int offset,
                                  Consumer<List<Message>> onSuccess,
                                  Consumer<Exception> onError) {
        loading.set(true);

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return messageDAO.findByChatId(chatId, limit, offset);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                },
                messages -> {
                    loading.set(false);
                    onSuccess.accept(messages);
                },
                error -> {
                    loading.set(false);
                    onError.accept(error);
                }
        );
    }

    // Load all messages for a chat
    public void loadAllMessagesAsync(Long chatId,
                                     Consumer<List<Message>> onSuccess,
                                     Consumer<Exception> onError) {
        loadMessagesAsync(chatId, 1000, 0, onSuccess, onError);
    }

    // Load last message asynchronously
    public void loadLastMessageAsync(Long chatId,
                                     Consumer<Message> onSuccess,
                                     Consumer<Exception> onError) {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return messageDAO.findByChatIdLastMessage(chatId);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                },
                onSuccess,
                onError
        );
    }

    // Save message asynchronously
    public void saveMessageAsync(Message message,
                                 Consumer<Message> onSuccess,
                                 Consumer<Exception> onError) {
        AsyncService.runDatabaseAsync(() -> {
            try {
                messageDAO.save(message);
                return message;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }).thenAccept(savedMessage ->
                AsyncService.runOnFxThread(() -> onSuccess.accept(savedMessage))
        ).exceptionally(throwable -> {
            AsyncService.runOnFxThread(() -> onError.accept((Exception) throwable.getCause()));
            return null;
        });
    }

    // Synchronous methods for backward compatibility
    public CompletableFuture<List<Message>> loadMessagesAsync(Long chatId) {
        return AsyncService.runDatabaseAsync(() -> {
            try {
                return messageDAO.findByChatId(chatId);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Message> saveMessageAsync(Message message) {
        return AsyncService.runDatabaseAsync(() -> {
            try {
                messageDAO.save(message);
                return message;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }
}