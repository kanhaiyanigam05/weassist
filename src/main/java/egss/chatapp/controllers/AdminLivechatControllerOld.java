
package egss.chatapp.controllers;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.UserDAO;
import egss.chatapp.layout.LivechatBaseController;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import egss.chatapp.models.User;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.*;
import egss.chatapp.ui.ChatRowFactory;
import egss.chatapp.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ScheduledFuture;

public class AdminLivechatControllerOld extends LivechatBaseController {

    // Keep track of chats already loaded
    private final Map<Long, Chat> chatMap = new HashMap<>();
    // Keep track of chat row nodes for updating
    private final Map<Long, Node> chatRowMap = new HashMap<>();

    private final ChatService chatService = new ChatService();
    private final MessageService messageService = new MessageService();
    private ScheduledFuture<?> chatRefreshTask;

    @FXML private ComboBox<User> startChatPrivateChat;
    @FXML private Button startChat;


    @FXML
    public void initialize() {
        System.out.println("Admin controller init");

        // Bind loading indicators
        if (loadingIndicator != null) {
            loadingIndicator.visibleProperty().bind(loading);
        }

        // Initialize UI components
        sendBtn.setOnAction(e -> onSendMessageClick());
        message.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                onSendMessageClick();
                event.consume();
            }
        });

        // Bind send button to sending state
        sendBtn.disableProperty().bind(sendingMessage);

        // Load initial data asynchronously
        loadInitialChatsAsync();

        // Subscribe to new-chat events
        subscribeToNewChatEvents();

        // Start periodic refresh
//        startChatRefreshTask();

        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        UserDAO userMap = new UserDAO();
                        List<User> users = userMap.findAll();
                        Long currentUserId = SessionManager.getCurrentUser() != null ? SessionManager.getCurrentUser().getId() : null;
                        return users.stream().filter(user -> !user.getId().equals(currentUserId)).toList();
                    } catch (SQLException e) {
                        throw new RuntimeException("Failed to fetch new chat", e);
                    }
                },
                userMap -> {
                    AsyncService.runOnFxThread(() -> {
                        if (userMap != null) {
                            startChatPrivateChat.getItems().addAll(userMap);
                            startChatPrivateChat.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
                                @Override
                                protected void updateItem(User user, boolean empty) {
                                    super.updateItem(user, empty);
                                    setText(empty || user == null ? null : user.getUsername());
                                }
                            });

                            // Also show username in the selected item (button cell)
                            startChatPrivateChat.setButtonCell(new javafx.scene.control.ListCell<>() {
                                @Override
                                protected void updateItem(User user, boolean empty) {
                                    super.updateItem(user, empty);
                                    setText(empty || user == null ? null : user.getUsername());
                                }
                            });
                        }
                    });
                },
                error -> {
                    System.err.println("Error handling new chat: " + error.getMessage());
                }
        );

        startChat.setOnAction(e -> {
            User newChatUser = startChatPrivateChat.getValue();
            System.out.println(newChatUser);
            createChatAndSendMessage(newChatUser, "", true);
        });


    }

    private void loadInitialChatsAsync() {
        loading.set(true);

        // Show loading in chat list
        AsyncService.runOnFxThread(() -> {
            chatListContainer.getChildren().clear();
            Label loadingLabel = new Label("Loading chats...");
            loadingLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 14px; -fx-padding: 20px;");
            chatListContainer.getChildren().add(loadingLabel);
        });

//        chatService.loadAllChatsViaParticipantAsync(chats -> {
        chatService.loadAllChatsAsync("ASC", chats -> {
            loading.set(false);
            chatListContainer.getChildren().clear();

            if (chats.isEmpty()) {
                Label noChatsLabel = new Label("No active chats");
                noChatsLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 12px; -fx-padding: 20px;");
                chatListContainer.getChildren().add(noChatsLabel);
            } else {
                for (Chat chat : chats) {
                    addChatToUIAsync(chat);
                }
                System.out.println("Admin: Loaded " + chats.size() + " chats: " + chats.toString());
                // Open first chat
                openChatAsync(chats.getLast());
            }
        }, error -> {
            loading.set(false);
            chatListContainer.getChildren().clear();
            Label errorLabel = new Label("Error loading chats: " + error.getMessage());
            errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px; -fx-padding: 20px;");
            chatListContainer.getChildren().add(errorLabel);
            System.err.println("Error loading initial chats: " + error.getMessage());
        });
    }

    private void subscribeToNewChatEvents() {
        AsyncService.runNetworkAsync(() -> {
            PusherConnection pc = SessionManager.getPusherConnection();
            if (pc != null) {
                pc.bind("chats", "new-chat", event -> {
                    // Process new chat in background
                    AsyncService.runAsync(() -> {
                        try {
                            Long chatId = extractLong(event.getData(), "\"chatId\"");
                            return chatId;
                        } catch (Exception e) {
                            System.err.println("Error parsing new chat event: " + e.getMessage());
                            return null;
                        }
                    }).thenAccept(chatId -> {
                        if (chatId != null) {
                            AsyncService.runOnFxThread(() -> handleNewChatAsync(chatId));
                        }
                    });
                });
            }
            return null;
        });
    }

    /*private void startChatRefreshTask() {
        // Refresh chat list every 60 seconds
        chatRefreshTask = AsyncService.scheduleRepeating(this::refreshChatsInBackground, 60, 60, TimeUnit.SECONDS);
    }*/

    @Override
    protected void refreshChatsInBackground() {
        chatService.loadOpenChatsAsync("DESC")
                .thenAccept(updatedChats -> {
                    AsyncService.runOnFxThread(() -> {
                        // Check for new chats that aren't in our current list
                        for (Chat chat : updatedChats) {
                            if (!chatMap.containsKey(chat.getId())) {
                                addChatToUIAsync(chat);
                            }
                        }

                        // Remove chats that are no longer active
                        chatMap.entrySet().removeIf(entry -> {
                            Long chatId = entry.getKey();
                            boolean stillExists = updatedChats.stream()
                                    .anyMatch(chat -> Objects.equals(chat.getId(), chatId));

                            if (!stillExists) {
                                Node row = chatRowMap.remove(chatId);
                                if (row != null) {
                                    chatListContainer.getChildren().remove(row);
                                }
                                return true;
                            }
                            return false;
                        });
                    });
                })
                .exceptionally(throwable -> {
                    System.err.println("Error during background chat refresh: " + throwable.getMessage());
                    return null;
                });
    }

    private void handleNewChatAsync(Long chatId) {
        // Fetch chat details in background
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        ChatDAO chatDAO = new ChatDAO();
                        return chatDAO.findById(chatId);
                    } catch (SQLException e) {
                        throw new RuntimeException("Failed to fetch new chat", e);
                    }
                },
                newChat -> {
                    if (newChat != null && !chatMap.containsKey(newChat.getId())) {
                        addChatToUIAsync(newChat);
                        System.out.println("Admin: New chat added - " + newChat.getName());

                        // Only use one notification system - the new unified system
                        User currentUser = SessionManager.getCurrentUser();
                        if (currentUser != null) {
                            Notifications.publishNewChat(newChat.getId(), "User", "New chat received", currentUser.getId());
                        }

                        // Remove duplicate notification service call
                         NotificationService.showNotification("A new chat received", "You have received a chat from " + newChat.getName());

                        // Auto-open if this is the first chat
                        if (chatMap.size() == 1 && currentChat == null) {
                            openChatAsync(newChat);
                        }
                    }
                },
                error -> {
                    System.err.println("Error handling new chat: " + error.getMessage());
                }
        );
    }

    private void addChatToUIAsync(Chat chat) {
        chatMap.put(chat.getId(), chat);

        // Load last message asynchronously
        messageService.loadLastMessageAsync(chat.getId(),
                lastMessage -> {
                    String msgText = lastMessage != null ? lastMessage.getMessage() : "";
                    Node chatRow = createChatRow(chat, msgText);
                    chatRowMap.put(chat.getId(), chatRow);

                    // Insert at top for most recent activity
                    if (chatListContainer.getChildren().isEmpty() ||
                            !(chatListContainer.getChildren().get(0) instanceof Label)) {
                        chatListContainer.getChildren().add(0, chatRow);
                    } else {
                        // Remove "no chats" label if present
                        chatListContainer.getChildren().clear();
                        chatListContainer.getChildren().add(chatRow);
                    }

                    // Bind message listener for sidebar updates
                    bindSidebarMessageListener(chat.getId());
                },
                error -> {
                    System.err.println("Error loading last message for chat " + chat.getId() + ": " + error.getMessage());
                    // Still add the chat row without last message
                    Node chatRow = createChatRow(chat, "");
                    chatRowMap.put(chat.getId(), chatRow);
                    chatListContainer.getChildren().add(0, chatRow);
                    bindSidebarMessageListener(chat.getId());
                }
        );
    }

    private Node createChatRow(Chat chat, String lastMessageText) {
        Node chatRow = ChatRowFactory.build(chat, lastMessageText, false);

        // Add click handler to open the chat when clicked
        chatRow.setOnMouseClicked(event -> openChatAsync(chat));

        return chatRow;
    }

    public void openChatAsync(Chat chat) {
        this.currentChat = chat;
        setupChatSession(chat.getId(), true);
        renderChatMessagesAsync(chat.getId());
    }

    /**
     * Bind message listener specifically for updating sidebar when new messages arrive
     */
    private void bindSidebarMessageListener(Long chatId) {
        if (chatId == null || boundIncomingMsgListeners.contains(chatId)) return;

        PusherConnection pc = SessionManager.getPusherConnection();
        if (pc == null) return;

        String channel = "chat-" + chatId;
        pc.bind(channel, "message", event -> {
            // Process message update in background
            AsyncService.runAsync(() -> {
                try {
                    String data = event.getData();
                    Long evtChatId = extractLong(data, "\"chatId\"");
                    Long senderId = extractLong(data, "\"senderId\"");
                    String text = extractString(data, "\"message\"");

                    if (evtChatId == null) evtChatId = chatId;

                    // Update the chat in our map
                    Chat chat = chatMap.get(evtChatId);
                    if (chat != null) {
                        chat.setLastMessage(text);
                        chat.setUpdatedAt(LocalDateTime.now());
                        return new MessageUpdate(chat, evtChatId, senderId, text);
                    }
                    return null;
                } catch (Exception e) {
                    System.err.println("Error processing sidebar message update: " + e.getMessage());
                    return null;
                }
            }).thenAccept(update -> {
                if (update != null) {
                    AsyncService.runOnFxThread(() -> {
                        // Update the sidebar
                        updateChatInSidebar(update.chat);

                        // If this message is for the currently open chat, add it to the chat body
                        if (currentChat != null && Objects.equals(currentChat.getId(), update.chatId)) {
                            User me = SessionManager.getCurrentUser();
                            Long myId = me != null ? me.getId() : null;

                            // Don't add our own messages (they're already added when we send them)
                            if (myId == null || !Objects.equals(myId, update.senderId)) {
                                Message m = new Message();
                                m.setChatId(update.chatId);
                                m.setSenderId(update.senderId);
                                m.setMessage(update.text);
                                m.setCreatedAt(LocalDateTime.now());

                                try {
                                    Node messageNode = buildMessageNode(m, myId);
                                    chatBody.getChildren().add(messageNode);
                                    autoscrollChat();

                                    // Publish notification for admin when receiving new messages
                                    // Only if message is not from current admin user
                                    if (!Objects.equals(myId, update.senderId)) {
                                        try {
                                            User sender = new UserDAO().getUserById(update.senderId);
                                            Notifications.publishNewMessage(update.chatId, sender.getUsername(), update.text, myId);
                                        } catch (SQLException e) {
                                            System.err.println("Error getting sender info for notification: " + e.getMessage());
                                        }
                                    }
                                } catch (Exception e) {
                                    System.err.println("Error adding message to chat body: " + e.getMessage());
                                }
                            }
                        }
                    });
                }
            });
        });

        boundIncomingMsgListeners.add(chatId);
    }


    // Helper class for message updates
    private static class MessageUpdate {
        final Chat chat;
        final Long chatId;
        final Long senderId;
        final String text;

        MessageUpdate(Chat chat, Long chatId, Long senderId, String text) {
            this.chat = chat;
            this.chatId = chatId;
            this.senderId = senderId;
            this.text = text;
        }
    }

    /**
     * Update a specific chat row in the sidebar and reorder chats by timestamp
     */
    private void updateChatInSidebar(Chat updatedChat) {
        try {
            // Remove old chat row
            Node oldRow = chatRowMap.get(updatedChat.getId());
            if (oldRow != null) {
                chatListContainer.getChildren().remove(oldRow);
            }

            // Create new chat row with updated information
            Message lastMessage = updatedChat.getLastMessage();

            String lastMsg = lastMessage.getMessage();
            Node newRow = createChatRow(updatedChat, lastMsg);
            chatRowMap.put(updatedChat.getId(), newRow);

            // Add at the top (most recent message first)
            chatListContainer.getChildren().add(0, newRow);

        } catch (Exception e) {
            System.err.println("Error updating chat in sidebar: " + e.getMessage());
        }
    }

    @Override
    protected void onSendMessageClick() {
        String msgText = message.getText().trim();
        if (msgText.isEmpty()) return;

        if (currentChat == null) {
            System.err.println("No chat selected to send message to");
            return;
        }

        sendMessageAsync(msgText,
                () -> {
                    // Success callback
                    System.out.println("Admin message sent successfully: " + msgText);

                    // Update the current chat's last message and move it to top of sidebar
                    currentChat.setLastMessage(msgText);
                    currentChat.setUpdatedAt(LocalDateTime.now());
                    updateChatInSidebar(currentChat);
                },
                () -> {
                    // Error callback
                    System.err.println("Failed to send admin message");
                }
        );
    }

    @Override
    public void cleanup() {
        super.cleanup();

        // Cancel periodic refresh task
        if (chatRefreshTask != null) {
            chatRefreshTask.cancel(false);
            chatRefreshTask = null;
        }

        // Unbind loading indicator
        if (loadingIndicator != null) {
            loadingIndicator.visibleProperty().unbind();
        }

        // Remove event handlers from UI controls
        if (sendBtn != null) {
            sendBtn.setOnAction(null);
            sendBtn.disableProperty().unbind();
        }
        if (message != null) {
            message.setOnKeyPressed(null);
        }

        // Unsubscribe from all Pusher channels
        PusherConnection pc = SessionManager.getPusherConnection();
        if (pc != null) {
            // Unbind chat message listeners
            for (Long chatId : boundIncomingMsgListeners) {
                String channel = "chat-" + chatId;
                pc.unsubscribe(channel);
            }
            boundIncomingMsgListeners.clear();

            // Unbind new chat events
            pc.unsubscribe("chats");
        }

        // Clear UI maps
        chatMap.clear();
        chatRowMap.clear();

    }

}