package egss.chatapp.controllers;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.UserDAO;
import egss.chatapp.events.ChatEventHandler;
import egss.chatapp.layout.LivechatBaseController;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import egss.chatapp.models.User;
import egss.chatapp.notifications.NotificationManager;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.ChatService;
import egss.chatapp.services.MessageService;
import egss.chatapp.state.ChatStateManager;
import egss.chatapp.ui.ChatUIManager;
import egss.chatapp.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.input.KeyCode;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class AdminLivechatController extends LivechatBaseController {

    // Services and managers
    private final ChatService chatService = new ChatService();
    private final MessageService messageService = new MessageService();
    private ChatUIManager uiManager;
    private ChatStateManager stateManager;
    private NotificationManager notificationManager;
    private ChatEventHandler eventHandler;

    @FXML private ComboBox<User> startChatPrivateChat;
    @FXML private Button startChat;

    @FXML
    public void initialize() {
        System.out.println("Admin controller init");

        // Initialize managers
        User currentUser = SessionManager.getCurrentUser();
        stateManager = new ChatStateManager(currentUser);
        uiManager = new ChatUIManager(chatListContainer, chatBody);
        notificationManager = new NotificationManager(currentUser);
        eventHandler = new ChatEventHandler();

        // Setup UI bindings
        setupUIBindings();

        // Setup event handlers
        setupEventHandlers();

        // Load initial data
        loadInitialData();

        // Subscribe to events
        subscribeToEvents();
    }

    private void setupUIBindings() {
        // Bind loading indicators
        if (loadingIndicator != null) {
            loadingIndicator.visibleProperty().bind(stateManager.loadingProperty());
        }

        // Bind send button to sending state
        sendBtn.disableProperty().bind(stateManager.sendingMessageProperty());
    }

    private void setupEventHandlers() {
        // Send button handler
        sendBtn.setOnAction(e -> onSendMessageClick());

        // Enter key handler for message input
        message.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                onSendMessageClick();
                event.consume();
            }
        });

        // Start chat button
        startChat.setOnAction(e -> {
            User newChatUser = startChatPrivateChat.getValue();
            if (newChatUser != null) {
                createChatAndSendMessage(newChatUser, "", true);
            }
        });

        // UI Manager callbacks
        uiManager.setOnChatClickCallback(this::openChatAsync);
        uiManager.setOnMessageReceivedCallback(this::handleIncomingMessage);
    }

    private void loadInitialData() {
        loadInitialChatsAsync();
        loadUsersForPrivateChat();
    }

    private void subscribeToEvents() {
        eventHandler.subscribeToNewChatEvents(this::handleNewChat);
    }

    private void loadInitialChatsAsync() {
        stateManager.setLoading(true);
        uiManager.showLoadingState();

        chatService.loadAllChatsAsync("ASC", chats -> {
            stateManager.setLoading(false);

            if (chats.isEmpty()) {
                uiManager.displayChats(chats); // Will show "No chats" message
            } else {
                uiManager.displayChats(chats);
                System.out.println("Admin: Loaded " + chats.size() + " chats");

                // Open first chat
                if (!chats.isEmpty()) {
                    openChatAsync(chats.getLast());
                }
            }
        }, error -> {
            stateManager.setLoading(false);
            uiManager.showErrorState(error.getMessage());
            System.err.println("Error loading initial chats: " + error.getMessage());
        });
    }

    private void loadUsersForPrivateChat() {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        UserDAO userDAO = new UserDAO();
                        List<User> users = userDAO.findAll();
                        User currentUser = stateManager.getCurrentUser();
                        Long currentUserId = currentUser != null ? currentUser.getId() : null;
                        return users.stream()
                                .filter(user -> !user.getId().equals(currentUserId))
                                .toList();
                    } catch (SQLException e) {
                        throw new RuntimeException("Failed to fetch users", e);
                    }
                },
                users -> {
                    if (users != null) {
                        setupUserComboBox(users);
                    }
                },
                error -> {
                    System.err.println("Error loading users: " + error.getMessage());
                }
        );
    }

    private void setupUserComboBox(List<User> users) {
        startChatPrivateChat.getItems().addAll(users);

        // Cell factory for dropdown items
        startChatPrivateChat.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                setText(empty || user == null ? null : user.getUsername());
            }
        });

        // Button cell for selected item display
        startChatPrivateChat.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(User user, boolean empty) {
                super.updateItem(user, empty);
                setText(empty || user == null ? null : user.getUsername());
            }
        });
    }

    private void handleNewChat(Long chatId) {
        AsyncService.fetchDataWithUIUpdate(
                () -> {
                    try {
                        ChatDAO chatDAO = new ChatDAO();
                        return chatDAO.findById(chatId);
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to fetch new chat", e);
                    }
                },
                newChat -> {
                    if (newChat != null && !uiManager.hasChat(newChat.getId())) {
                        uiManager.addChatToUI(newChat);
                        notificationManager.notifyNewChat(newChat);
                        System.out.println("Admin: New chat added - " + newChat.getName());

                        // Auto-open if this is the first chat
                        if (!stateManager.hasCurrentChat()) {
                            openChatAsync(newChat);
                        }
                    }
                },
                error -> {
                    System.err.println("Error handling new chat: " + error.getMessage());
                }
        );
    }

    private void handleIncomingMessage(ChatEventHandler.MessageEvent messageEvent) {
        // Update chat in UI
        Chat chat = uiManager.getChat(messageEvent.getChatId());
        if (chat != null) {
            chat.setLastMessage(messageEvent.getMessage());
            chat.setUpdatedAt(messageEvent.getTimestamp());
        }

        // If message is for current chat, add to chat body
        if (stateManager.hasCurrentChat() &&
                Objects.equals(stateManager.getCurrentChat().getId(), messageEvent.getChatId())) {

            User currentUser = stateManager.getCurrentUser();
            Long myId = currentUser != null ? currentUser.getId() : null;

            // Don't add our own messages (they're already added when we send them)
            if (myId == null || !Objects.equals(myId, messageEvent.getSenderId())) {
                Message message = createMessageFromEvent(messageEvent);
                uiManager.addMessageToChat(message, myId);

                // Send notification
                notificationManager.notifyNewMessage(
                        messageEvent.getChatId(),
                        messageEvent.getSenderId(),
                        messageEvent.getMessage()
                );
            }
        }
    }

    private Message createMessageFromEvent(ChatEventHandler.MessageEvent event) {
        Message message = new Message();
        message.setChatId(event.getChatId());
        message.setSenderId(event.getSenderId());
        message.setMessage(event.getMessage());
        message.setCreatedAt(event.getTimestamp());
        return message;
    }

    public void openChatAsync(Chat chat) {
        stateManager.setCurrentChat(chat);
        setupChatSession(chat.getId(), true);
        renderChatMessagesAsync(chat.getId());
    }

    @Override
    protected void onSendMessageClick() {
        String msgText = message.getText().trim();
        if (msgText.isEmpty()) return;

        if (!stateManager.hasCurrentChat()) {
            System.err.println("No chat selected to send message to");
            return;
        }

        sendMessageAsync(msgText,
                () -> {
                    System.out.println("Admin message sent successfully: " + msgText);

                    // Update chat in sidebar
                    Chat currentChat = stateManager.getCurrentChat();
                    currentChat.setLastMessage(msgText);
                    currentChat.setUpdatedAt(LocalDateTime.now());
                    uiManager.updateChatInSidebar(currentChat);
                },
                () -> {
                    System.err.println("Failed to send admin message");
                    notificationManager.notifyError("Send Error", "Failed to send message");
                }
        );
    }

    @Override
    protected void refreshChatsInBackground() {
        chatService.loadOpenChatsAsync("DESC")
                .thenAccept(updatedChats -> {
                    AsyncService.runOnFxThread(() -> {
                        // Add new chats
                        for (Chat chat : updatedChats) {
                            if (!uiManager.hasChat(chat.getId())) {
                                uiManager.addChatToUI(chat);
                            }
                        }
                    });
                })
                .exceptionally(throwable -> {
                    System.err.println("Error during background chat refresh: " + throwable.getMessage());
                    return null;
                });
    }

    @Override
    public void cleanup() {
        super.cleanup();

        // Cleanup managers
        if (stateManager != null) {
            stateManager.cleanup();
        }

        if (uiManager != null) {
            uiManager.cleanup();
        }

        // Unbind UI properties
        if (loadingIndicator != null) {
            loadingIndicator.visibleProperty().unbind();
        }

        if (sendBtn != null) {
            sendBtn.setOnAction(null);
            sendBtn.disableProperty().unbind();
        }

        if (message != null) {
            message.setOnKeyPressed(null);
        }

        if (startChat != null) {
            startChat.setOnAction(null);
        }

        // Unsubscribe from events
        if (eventHandler != null) {
            eventHandler.unsubscribe("chats");
        }
    }
}