package egss.chatapp.services;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.models.Chat;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class ChatService {
    private final ChatDAO chatDAO = new ChatDAO();
    private final BooleanProperty loading = new SimpleBooleanProperty(false);

    public BooleanProperty loadingProperty() {
        return loading;
    }

    // Load all open chats asynchronously
    public void loadOpenChatsAsync(String order,
                                   Consumer<List<Chat>> onSuccess,
                                   Consumer<Exception> onError) {
        loading.set(true);

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return ChatDAO.getAllOpenChats(order);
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

    // Load all chats asynchronously
    public void loadAllChatsAsync(String order,
                                  Consumer<List<Chat>> onSuccess,
                                  Consumer<Exception> onError) {
        loading.set(true);

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return ChatDAO.findAll(order);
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

    // Find chat by ID asynchronously
    public void findChatByIdAsync(Long id,
                                  Consumer<Chat> onSuccess,
                                  Consumer<Exception> onError) {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return chatDAO.findById(id);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                },
                onSuccess,
                onError
        );
    }

    // Save chat asynchronously
    public void saveChatAsync(Chat chat,
                              Consumer<Chat> onSuccess,
                              Consumer<Exception> onError) {
        AsyncService.runDatabaseAsync(() -> {
            try {
                chatDAO.save(chat);
                return chat;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }).thenAccept(savedChat ->
                AsyncService.runOnFxThread(() -> onSuccess.accept(savedChat))
        ).exceptionally(throwable -> {
            AsyncService.runOnFxThread(() -> onError.accept((Exception) throwable.getCause()));
            return null;
        });
    }

    // Update chat asynchronously
    public void updateChatAsync(Chat chat,
                                Consumer<Chat> onSuccess,
                                Consumer<Exception> onError) {
        AsyncService.runDatabaseAsync(() -> {
            try {
                chatDAO.update(chat);
                return chat;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }).thenAccept(updatedChat ->
                AsyncService.runOnFxThread(() -> onSuccess.accept(updatedChat))
        ).exceptionally(throwable -> {
            AsyncService.runOnFxThread(() -> onError.accept((Exception) throwable.getCause()));
            return null;
        });
    }

    public void loadAllChatsViaParticipantAsync(Consumer<List<Chat>> onSuccess,
                                  Consumer<Exception> onError) {
        loading.set(true);

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        return ChatDAO.findAllViaParticipant();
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

    // CompletableFuture methods for direct async handling
    public CompletableFuture<List<Chat>> loadOpenChatsAsync(String order) {
        return AsyncService.runDatabaseAsync(() -> {
            try {
                return ChatDAO.getAllOpenChats(order);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Chat> saveChatAsync(Chat chat) {
        return AsyncService.runDatabaseAsync(() -> {
            try {
                chatDAO.save(chat);
                return chat;
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }
}