
package egss.chatapp.layout;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.ChatParticipantDAO;
import egss.chatapp.dao.MessageDAO;
import egss.chatapp.dao.UserDAO;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import egss.chatapp.models.User;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.ChatRealtimeService;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.ui.MessageNodeFactory;
import egss.chatapp.utils.Helpers;
import egss.chatapp.utils.NavigationUtil;
import egss.chatapp.utils.SessionManager;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.json.JSONObject;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ScheduledFuture;

public abstract class LivechatBaseController {

    protected Chat currentChat;
    protected final BooleanProperty loading = new SimpleBooleanProperty(false);
    protected final BooleanProperty sendingMessage = new SimpleBooleanProperty(false);

    @FXML
    protected TextField message;
    @FXML
    protected Button sendBtn;
    @FXML
    protected VBox chatListContainer;
    @FXML
    protected VBox chatBody;
    @FXML
    protected ScrollPane chatScroll;
    @FXML
    protected ProgressIndicator loadingIndicator;

    protected final Set<Long> boundIncomingMsgListeners = new HashSet<>();
    // Ensure notification listener is bound only once per chat to avoid duplicate notifications
    protected final Set<Long> boundNotificationListeners = new HashSet<>();
    protected final ChatParticipantDAO participantDAO = new ChatParticipantDAO();
    protected ScheduledFuture<?> activeStatusTask;


    protected final Set<Long> boundNewChatListeners = new HashSet<>();
    protected final Set<Long> boundChatListUpdateListeners = new HashSet<>();

    // Property getters
    public BooleanProperty loadingProperty() { return loading; }
    public BooleanProperty sendingMessageProperty() { return sendingMessage; }

    // ---------------------------
    // Abstract methods
    // ---------------------------
    protected abstract void onSendMessageClick();

    // ---------------------------
    // Common setup
    // ---------------------------
    protected void setupChatSession(Long chatId, boolean isAdmin) {
        if (chatId == null) return;

        AsyncService.runAsync(() -> {
            PusherConnection pusher = Helpers.ensureUserPusherAndSubscribe(chatId);

            String channel = "chat-" + chatId;
            // Bind notification listener once per chat to prevent duplicate notifications
            // Only bind for non-admin users to avoid duplicate notifications when admin receives messages
            if (!boundNotificationListeners.contains(chatId) && !isAdmin) {
                pusher.bind(channel, "message", event -> {
                    System.out.println("Received chat message on " + channel + ": " + event.getData() + ", from:" + SessionManager.getCurrentUser());
                    String rawJson = event.getData();
                    JSONObject json = new JSONObject(rawJson);

                    Long userId = Long.valueOf(json.getString("senderId"));
                    User sender;
                    try {
                        sender = new UserDAO().getUserById(userId);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }

                    // Only show notification if message is not from current user
                    if(!Objects.equals(sender.getId(), SessionManager.getCurrentUser().getId())) {
                        String message = json.getString("message");
                        Long recipientUserId = SessionManager.getCurrentUser().getId();

                        AsyncService.runOnFxThread(() -> {
                            // Only publish notification once per message
                            Notifications.publishNewMessage(chatId, sender.getUsername(), message, recipientUserId);
                        });
                    }
                });
                boundNotificationListeners.add(chatId);
            }
            return null;
        }).thenRun(() -> {
            AsyncService.runOnFxThread(() -> {
//                bindActiveListener(chatId);

                if (!isAdmin) {
                    bindIncomingMessageListener(chatId);
                }

                ensureParticipantRegistrationAsync(chatId);
                bindParticipantAddedListener(chatId);
//                startActiveStatusUpdates(chatId);

                bindNewChatListener();
                bindChatListUpdateListener();
            });
        });
    }



    /*protected void startActiveStatusUpdates(Long chatId) {
        if (activeStatusTask != null) {
            activeStatusTask.cancel(false);
        }

        // Send active status every 30 seconds
        activeStatusTask = AsyncService.scheduleRepeating(() -> {
            AsyncService.runNetworkAsync(() -> {
                PusherConnection pc = SessionManager.getPusherConnection();
                if (pc != null) {
                    User user = SessionManager.getCurrentUser();
                    if (user != null) {
                        pc.sendUserActive(chatId.toString(), user.getId().toString());
                    }
                }
                return null;
            });
        }, 0, 30, TimeUnit.SECONDS);
    }*/

    protected void autoscrollChat() {
        Platform.runLater(() -> {
            if (chatScroll != null) {
                chatScroll.setVvalue(1.0);
            }
        });
    }

    protected void renderChatMessagesAsync(Long chatId) {
        if (chatId == null) return;

        loading.set(true);

        // Clear existing messages and show loading
        AsyncService.runOnFxThread(() -> {
            chatBody.getChildren().clear();
            Label loadingLabel = new Label("Loading messages...");
            loadingLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 14px;");
            chatBody.getChildren().add(loadingLabel);
        });

        // Fetch messages in background
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        MessageDAO messageDAO = new MessageDAO();
                        return messageDAO.findByChatId(chatId);
                    } catch (SQLException e) {
                        throw new RuntimeException("Failed to load messages", e);
                    }
                },
                messages -> {
                    loading.set(false);
                    chatBody.getChildren().clear();

                    try {
                        User me = SessionManager.getCurrentUser();
                        Long myId = me != null ? me.getId() : null;

                        for (Message m : messages) {
                            Node messageNode = buildMessageNode(m, myId);
                            chatBody.getChildren().add(messageNode);
                        }
                        autoscrollChat();
                    } catch (Exception e) {
                        showErrorInChat("Error displaying messages: " + e.getMessage());
                    }
                },
                error -> {
                    loading.set(false);
                    showErrorInChat("Failed to load messages: " + error.getMessage());
                    System.err.println("Error loading messages: " + error.getMessage());
                    error.printStackTrace();
                }
        );
    }

    protected void showErrorInChat(String errorMessage) {
        AsyncService.runOnFxThread(() -> {
            chatBody.getChildren().clear();
            Label errorLabel = new Label(errorMessage);
            errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px;");
            chatBody.getChildren().add(errorLabel);
        });
    }


    private Chat createNewChat(User user, Boolean isPrivate) {
        try {
            ChatRealtimeService chatService = new ChatRealtimeService();

            // Create chat object
            Chat newChat = new Chat();
            newChat.setName(user.getUsername());
            newChat.setStatus(true);
            if (isPrivate) {
                newChat.setIsPrivate(true);
                // Build chatKey = CONCAT(LEAST(user1_id, user2_id), ':', GREATEST(user1_id, user2_id))
                Long user1 = SessionManager.getCurrentUser() != null ? SessionManager.getCurrentUser().getId() : null;
                Long user2 = user != null ? user.getId() : null;
                if (user1 != null && user2 != null) {
                    long least = Math.min(user1, user2);
                    long greatest = Math.max(user1, user2);
                    newChat.setChatKey(least + ":" + greatest);
                }
            }


            ChatDAO chatDAO = new ChatDAO();
            Chat existingChat = chatDAO.findByChatKey(newChat.getChatKey());
            List<Long> participantIds = null;
            if (Objects.isNull(existingChat)) {
                chatDAO.save(newChat);

                // Define participants (current user + target user)
                participantIds = Arrays.asList(
                        SessionManager.getCurrentUser().getId(),
                        user.getId()  // ID of user you want to chat with
                );
            } else {
                newChat = existingChat;
            }

            // Create chat with real-time notifications
            Chat createdChat = chatService.createChatWithParticipants(newChat, participantIds);

            System.out.println("Chat created with real-time notifications: " + createdChat.getId());

            return createdChat;
        } catch (SQLException e) {
            e.printStackTrace();
            // Handle error
        }
        return null;
    }

    protected void createChatAndSendMessage(User user, String messageText, boolean isPrivate) {
        sendingMessage.set(true);
        AsyncService.runOnFxThread(() -> {
//            sendBtn.setDisable(true);
            message.clear();
        });

        // Create chat in background
        AsyncService.runDatabaseAsync(() -> {
            return createNewChat(user, isPrivate);
        }).thenAccept(newChat -> {
            AsyncService.runOnFxThread(() -> {
                this.currentChat = newChat;
                setupChatSession(newChat.getId(), false);

                // Clear welcome message
                chatBody.getChildren().clear();

                renderChatMessagesAsync(newChat.getId());

                // Now send the message
                sendMessageAsync(messageText,
                        () -> {
                            System.out.println("Chat created and first message sent: " + messageText);

                            // Notify admin about new chat via Pusher
                            AsyncService.runNetworkAsync(() -> {
                                PusherConnection pc = SessionManager.getPusherConnection();
                                if (pc != null) {
                                    pc.sendNewChat(newChat.getId().toString());
                                }
                                sendingMessage.set(false);
                                return null;
                            });
                        },
                        () -> {
                            System.err.println("Failed to send message after creating chat");
                            AsyncService.runOnFxThread(() -> {
                                if (message.getText().trim().isEmpty()) {
                                    message.setText(messageText);
                                }
                            });
                        }
                );
                sendingMessage.set(false);
            });
        }).exceptionally(throwable -> {
            AsyncService.runOnFxThread(() -> {
                sendingMessage.set(false);
//                sendBtn.setDisable(false);

                // Restore message text
                message.setText(messageText);

                // Show error
                showErrorInChat("Failed to create chat: " + throwable.getMessage());
            });

            System.err.println("Error creating chat: " + throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }

    protected void bindIncomingMessageListener(Long chatId) {
        if (chatId == null || boundIncomingMsgListeners.contains(chatId)) return;

        PusherConnection pc = SessionManager.getPusherConnection();
        if (pc == null) return;

        String channel = "chat-" + chatId;
        pc.bind(channel, "message", event -> {
            // Process message in background thread
            AsyncService.runAsync(() -> {
                try {
                    String data = event.getData();
                    Long evtChatId = extractLong(data, "\"chatId\"");
                    Long senderId = extractLong(data, "\"senderId\"");
                    String text = extractString(data, "\"message\"");
                    LocalDateTime createdAt = LocalDateTime.now();

                    if (evtChatId == null) evtChatId = chatId;

                    if (currentChat == null || !Objects.equals(currentChat.getId(), evtChatId)) {
                        return null;
                    }

                    User me = SessionManager.getCurrentUser();
                    Long myId = me != null ? me.getId() : null;

                    if (myId != null && Objects.equals(myId, senderId)) {
                        return null; // Skip own messages
                    }

                    Message m = new Message();
                    m.setChatId(evtChatId);
                    m.setSenderId(senderId);
                    m.setMessage(text != null ? text : data);
                    m.setCreatedAt(createdAt);

                    return m;
                } catch (Exception e) {
                    System.err.println("Error processing incoming message: " + e.getMessage());
                    return null;
                }
            }).thenAccept(message -> {
                if (message != null) {
                    AsyncService.runOnFxThread(() -> {
                        try {
                            User me = SessionManager.getCurrentUser();
                            Long myId = me != null ? me.getId() : null;
                            Node messageNode = buildMessageNode(message, myId);
                            chatBody.getChildren().add(messageNode);
                            autoscrollChat();
                            onMessageReceived(message);
                        } catch (Exception e) {
                            System.err.println("Error adding message to UI: " + e.getMessage());
                        }
                    });
                }
            });
        });

        boundIncomingMsgListeners.add(chatId);
    }

    protected void onMessageReceived(Message message) {
        // Override in subclasses for custom handling
    }

    protected void ensureParticipantRegistrationAsync(Long chatId) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        AsyncService.runDatabaseAsync(() -> {
            try {
                participantDAO.addParticipant(chatId, user.getId());
                return true;
            } catch (SQLException e) {
                System.err.println("Error adding participant: " + e.getMessage());
                return false;
            }
        });
    }

    protected void bindParticipantAddedListener(Long chatId) {
        Long userId = SessionManager.getCurrentUser() != null ? SessionManager.getCurrentUser().getId() : null;
        if (userId == null) return;

        AsyncService.runAsync(() -> {
            participantDAO.listenParticipantAdded(userId, cp -> {
                AsyncService.runOnFxThread(() -> {
                    onParticipantAdded(cp.getUserId());
                });
            });
            return null;
        });
    }

    protected void onParticipantAdded(Long userId) {
        System.out.println("Participant added: " + userId);

    }

    // ---------------------------
    // Message sending with threading
    // ---------------------------
    protected void sendMessageAsync(String messageText, Runnable onSuccess, Runnable onError) {
        if (messageText == null || messageText.trim().isEmpty()) return;
        if (sendingMessage.get()) return; // Prevent double-sending

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            AsyncService.runOnFxThread(() -> {
                NavigationUtil.switchScene(sendBtn, "signin-view.fxml");
            });
            return;
        }

        sendingMessage.set(true);
        AsyncService.runOnFxThread(() -> {
            // sendBtn.setDisable(true);
            message.clear();
        });

        // Create message object
        Message messageObj = new Message();
        messageObj.setChatId(currentChat.getId());
        messageObj.setSenderId(currentUser.getId());
        messageObj.setMessage(messageText.trim());
        messageObj.setCreatedAt(LocalDateTime.now());

        // Add message to UI optimistically
        AsyncService.runOnFxThread(() -> {
            try {
                Node messageNode = buildMessageNode(messageObj, currentUser.getId());
                chatBody.getChildren().add(messageNode);
                autoscrollChat();
            } catch (Exception e) {
                System.err.println("Error adding message to UI: " + e.getMessage());
            }
        });

        // Save to database in background
        AsyncService.runDatabaseAsync(() -> {
            try {
                MessageDAO messageDAO = new MessageDAO();
                messageDAO.save(messageObj);
                return messageObj;
            } catch (SQLException e) {
                throw new RuntimeException("Failed to save message", e);
            }
        }).thenCompose(savedMessage -> {
            // Send via Pusher
            return AsyncService.runNetworkAsync(() -> {
                PusherConnection pc = SessionManager.getPusherConnection();
                if (pc != null) {
                    pc.sendMessage(
                            String.valueOf(currentChat.getId()),
                            String.valueOf(currentUser.getId()),
                            messageText.trim()
                    );
                }
                return savedMessage;
            });
        }).thenAccept(result -> {
            AsyncService.runOnFxThread(() -> {
                sendingMessage.set(false);
//                sendBtn.setDisable(false);
                if (onSuccess != null) onSuccess.run();
            });
        }).exceptionally(throwable -> {
            AsyncService.runOnFxThread(() -> {
                sendingMessage.set(false);
//                sendBtn.setDisable(false);
                if (onError != null) onError.run();

                // Remove the optimistic message since sending failed
                if (!chatBody.getChildren().isEmpty()) {
                    chatBody.getChildren().remove(chatBody.getChildren().size() - 1);
                }

                showErrorInChat("Failed to send message: " + throwable.getMessage());
            });
            System.err.println("Error sending message: " + throwable.getMessage());
            throwable.printStackTrace();
            return null;
        });
    }

    /**
     * Listen for new chats where current user is a participant
     */
    protected void bindNewChatListener() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) return;

        Long userId = currentUser.getId();
        if (boundNewChatListeners.contains(userId)) return;

        PusherConnection pusher = SessionManager.getPusherConnection();
        String userChannel = "user-" + userId;

        pusher.bind(userChannel, "new-chat", event -> {
            Platform.runLater(() -> {
                try {
                    String data = event.getData();
                    Long chatId = extractLong(data, "chatId");

                    if (chatId != null) {
                        // Refresh chat list to show new chat
                        refreshChatsInBackground();

                        // Optionally auto-select the new chat
                        // setupChatSession(chatId, SessionManager.getCurrentUser().getRole().equals("admin"));
                    }
                } catch (Exception e) {
                    System.err.println("Error handling new chat event: " + e.getMessage());
                }
            });
        });

        boundNewChatListeners.add(userId);
    }

    /**
     * Listen for chat list updates
     */
    protected void bindChatListUpdateListener() {
        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) return;

        Long userId = currentUser.getId();
        if (boundChatListUpdateListeners.contains(userId)) return;

        PusherConnection pusher = SessionManager.getPusherConnection();
        String userChannel = "user-" + userId;

        pusher.bind(userChannel, "chat-list-update", event -> {
            Platform.runLater(() -> {
                try {
                    // Refresh the chat list UI
                    refreshChatsInBackground();
                } catch (Exception e) {
                    System.err.println("Error handling chat list update: " + e.getMessage());
                }
            });
        });

        boundChatListUpdateListeners.add(userId);
    }

    /**
     * Refresh the chat list UI - implement based on your UI structure
     */
    protected abstract void refreshChatsInBackground();


    // ---------------------------
    // Shared UI helpers
    // ---------------------------
    protected Node buildMessageNode(Message m, Long myId) {
        return MessageNodeFactory.buildMessageNode(m, myId);
    }

    protected Long extractLong(String json, String key) {
        if (json == null) return null;
        try {
            int i = json.indexOf(key);
            if (i < 0) return null;
            int colon = json.indexOf(':', i);
            int start = colon + 1;
            while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '"')) start++;
            int end = start;
            while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
            return Long.parseLong(json.substring(start, end));
        } catch (Exception e) {
            return null;
        }
    }

    protected String extractString(String json, String key) {
        if (json == null) return null;
        try {
            int i = json.indexOf(key);
            if (i < 0) return null;
            int firstQuote = json.indexOf('"', i + key.length());
            int secondQuote = json.indexOf('"', firstQuote + 1);
            return json.substring(firstQuote + 1, secondQuote);
        } catch (Exception e) {
            return null;
        }
    }

    // Cleanup method
    public void cleanup() {
        if (activeStatusTask != null) {
            activeStatusTask.cancel(false);
        }
        boundIncomingMsgListeners.clear();
        boundNotificationListeners.clear();

        boundNewChatListeners.clear();
        boundChatListUpdateListeners.clear();
    }
}