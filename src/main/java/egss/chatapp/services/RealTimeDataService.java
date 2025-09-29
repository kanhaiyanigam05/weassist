package egss.chatapp.services;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.MessageDAO;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import javafx.collections.ObservableList;

import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class RealTimeDataService {
    private static RealTimeDataService instance;
    private final ConcurrentHashMap<String, ScheduledFuture<?>> activePollingTasks = new ConcurrentHashMap<>();

    private RealTimeDataService() {}

    public static synchronized RealTimeDataService getInstance() {
        if (instance == null) {
            instance = new RealTimeDataService();
        }
        return instance;
    }

    /**
     * Start polling for new messages in a specific chat
     */
    public void startMessagePolling(long chatId, ObservableList<Message> messageList, Consumer<List<Message>> onNewMessages) {
        String taskKey = "messages_" + chatId;

        // Stop existing polling for this chat if any
        stopPolling(taskKey);

        ScheduledFuture<?> future = AsyncService.scheduleRepeating(() -> {
            AsyncService.fetchDataWithUIUpdate(
                    () -> {
                        try {
                            MessageDAO messageDAO = new MessageDAO();
                            // Get all messages and filter for new ones
                            List<Message> allMessages = messageDAO.findByChatId(chatId);

                            // Get messages newer than the latest in our current list
                            long lastMessageId = messageList.isEmpty() ? 0 :
                                    messageList.get(messageList.size() - 1).getId();

                            return allMessages.stream()
                                    .filter(msg -> msg.getId() > lastMessageId)
                                    .toList();
                        } catch (Exception e) {
                            System.err.println("Error fetching new messages: " + e.getMessage());
                            throw new RuntimeException("Failed to fetch new messages", e);
                        }
                    },
                    newMessages -> {
                        if (!newMessages.isEmpty()) {
                            messageList.addAll(newMessages);
                            if (onNewMessages != null) {
                                onNewMessages.accept(newMessages);
                            }
                        }
                    },
                    error -> System.err.println("Error in message polling: " + error.getMessage())
            );
        }, 0, 2, TimeUnit.SECONDS); // Poll every 2 seconds

        activePollingTasks.put(taskKey, future);
    }

    /**
     * Start polling for chat list updates
     */
    public void startChatListPolling(long userId, ObservableList<Chat> chatList, Consumer<List<Chat>> onChatsUpdated) {
        String taskKey = "chats_" + userId;

        stopPolling(taskKey);

        ScheduledFuture<?> future = AsyncService.scheduleRepeating(() -> {
            AsyncService.fetchDataWithUIUpdate(
                    () -> {
                        try {
                            return ChatDAO.getAllOpenChats("DESC");
                        } catch (Exception e) {
                            System.err.println("Error fetching chats: " + e.getMessage());
                            throw new RuntimeException("Failed to fetch chats", e);
                        }
                    },
                    updatedChats -> {
                        // Update the chat list if there are changes
                        if (!chatList.equals(updatedChats)) {
                            chatList.clear();
                            chatList.addAll(updatedChats);
                            if (onChatsUpdated != null) {
                                onChatsUpdated.accept(updatedChats);
                            }
                        }
                    },
                    error -> System.err.println("Error in chat list polling: " + error.getMessage())
            );
        }, 0, 5, TimeUnit.SECONDS); // Poll every 5 seconds

        activePollingTasks.put(taskKey, future);
    }

    /**
     * Send message asynchronously with UI feedback
     */
    public void sendMessageAsync(Message message, Runnable onStartSending, Consumer<Boolean> onComplete) {
        if (onStartSending != null) {
            AsyncService.runOnFxThread(onStartSending);
        }

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        MessageDAO messageDAO = new MessageDAO();
                        messageDAO.save(message);
                        return true;
                    } catch (Exception e) {
                        System.err.println("Error sending message: " + e.getMessage());
                        throw new RuntimeException("Failed to send message", e);
                    }
                },
                success -> {
                    if (onComplete != null) {
                        onComplete.accept(success);
                    }
                },
                error -> {
                    System.err.println("Error sending message: " + error.getMessage());
                    if (onComplete != null) {
                        onComplete.accept(false);
                    }
                }
        );
    }

    /**
     * Load chat history asynchronously
     */
    public void loadChatHistoryAsync(long chatId, int limit, int offset,
                                     Consumer<List<Message>> onSuccess,
                                     Consumer<Throwable> onError,
                                     Runnable onStartLoading,
                                     Runnable onFinishLoading) {

        if (onStartLoading != null) {
            AsyncService.runOnFxThread(onStartLoading);
        }

        AsyncService.runDatabaseAsync(() -> {
            try {
                MessageDAO messageDAO = new MessageDAO();
                return messageDAO.findByChatId(chatId, limit, offset);
            } catch (Exception e) {
                throw new RuntimeException("Failed to load chat history", e);
            }
        }).whenComplete((messages, throwable) -> {
            AsyncService.runOnFxThread(() -> {
                if (onFinishLoading != null) {
                    onFinishLoading.run();
                }

                if (throwable != null) {
                    if (onError != null) {
                        onError.accept(throwable);
                    }
                } else {
                    if (onSuccess != null) {
                        onSuccess.accept(messages);
                    }
                }
            });
        });
    }

    /**
     * Load chat by ID asynchronously
     */
    public void loadChatAsync(long chatId,
                              Consumer<Chat> onSuccess,
                              Consumer<Exception> onError) {

        // Check cache first
        Chat cachedChat = CacheService.getCachedChat(chatId);
        if (cachedChat != null) {
            AsyncService.runOnFxThread(() -> onSuccess.accept(cachedChat));
            return;
        }

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        ChatDAO chatDAO = new ChatDAO();
                        Chat chat = chatDAO.findById(chatId);
                        if (chat != null) {
                            // Cache the chat
                            CacheService.cacheChat(chatId, chat);
                        }
                        return chat;
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to load chat", e);
                    }
                },
                onSuccess,
                onError
        );
    }

    /**
     * Create new chat asynchronously
     */
    public void createChatAsync(Chat chat,
                                Consumer<Chat> onSuccess,
                                Consumer<Exception> onError) {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        ChatDAO chatDAO = new ChatDAO();
                        chatDAO.save(chat);
                        // Cache the new chat
                        CacheService.cacheChat(chat.getId(), chat);
                        return chat;
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to create chat", e);
                    }
                },
                onSuccess,
                onError
        );
    }

    /**
     * Update chat status asynchronously
     */
    public void updateChatStatusAsync(long chatId, boolean status, Consumer<Boolean> onComplete) {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        ChatDAO chatDAO = new ChatDAO();
                        Chat chat = chatDAO.findById(chatId);
                        if (chat != null) {
                            chat.setStatus(status);
                            chatDAO.update(chat);
                            // Update cache
                            CacheService.cacheChat(chatId, chat);
                            return true;
                        }
                        return false;
                    } catch (Exception e) {
                        System.err.println("Error updating chat status: " + e.getMessage());
                        throw new RuntimeException("Failed to update chat status", e);
                    }
                },
                success -> {
                    if (onComplete != null) {
                        onComplete.accept(success);
                    }
                },
                error -> {
                    System.err.println("Error updating chat status: " + error.getMessage());
                    if (onComplete != null) {
                        onComplete.accept(false);
                    }
                }
        );
    }

    /**
     * Get last message for a chat asynchronously
     */
    public void getLastMessageAsync(long chatId,
                                    Consumer<Message> onSuccess,
                                    Consumer<Exception> onError) {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        MessageDAO messageDAO = new MessageDAO();
                        return messageDAO.findByChatIdLastMessage(chatId);
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to get last message", e);
                    }
                },
                onSuccess,
                onError
        );
    }

    /**
     * Perform periodic cleanup tasks
     */
    public void startPeriodicCleanup() {
        AsyncService.scheduleRepeating(() -> {
            AsyncService.runDatabaseAsync(() -> {
                try {
                    // Cleanup old cache entries
                    CacheService.clearCache();
                    // Other cleanup tasks can be added here
                    System.out.println("Periodic cleanup completed");
                } catch (Exception e) {
                    System.err.println("Error during periodic cleanup: " + e.getMessage());
                }
            });
        }, 1, 30, TimeUnit.MINUTES); // Cleanup every 30 minutes
    }

    /**
     * Send network request asynchronously (e.g., for real-time notifications)
     */
    public void sendNetworkRequestAsync(Runnable networkOperation,
                                        Runnable onSuccess,
                                        Consumer<Exception> onError) {
        AsyncService.fetchNetworkDataWithUIUpdate(
                () -> {
                    networkOperation.run();
                    return true; // Success indicator
                },
                success -> {
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                },
                error -> {
                    if (onError != null) {
                        onError.accept(error);
                    }
                }
        );
    }

    /**
     * Schedule a one-time task
     */
    public ScheduledFuture<?> scheduleTask(Runnable task, long delay, TimeUnit unit) {
        return AsyncService.scheduleOnce(task, delay, unit);
    }

    /**
     * Stop specific polling task
     */
    public void stopPolling(String taskKey) {
        ScheduledFuture<?> future = activePollingTasks.remove(taskKey);
        if (future != null && !future.isCancelled()) {
            future.cancel(false);
        }
    }

    /**
     * Stop message polling for a specific chat
     */
    public void stopMessagePolling(long chatId) {
        stopPolling("messages_" + chatId);
    }

    /**
     * Stop chat list polling for a specific user
     */
    public void stopChatListPolling(long userId) {
        stopPolling("chats_" + userId);
    }

    /**
     * Stop all polling tasks
     */
    public void stopAllPolling() {
        activePollingTasks.values().forEach(future -> {
            if (!future.isCancelled()) {
                future.cancel(false);
            }
        });
        activePollingTasks.clear();
    }

    /**
     * Shutdown the service
     */
    public void shutdown() {
        stopAllPolling();
    }
}