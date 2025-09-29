package egss.chatapp.ui;

import egss.chatapp.dao.UserDAO;
import egss.chatapp.events.ChatEventHandler;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import egss.chatapp.models.User;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.MessageService;
import egss.chatapp.utils.SessionManager;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.function.Consumer;

public class ChatUIManager {

    private final VBox chatListContainer;
    private final VBox chatBody;
    private final MessageService messageService;
    private final ChatEventHandler eventHandler;

    // Keep track of chats and their UI elements
    private final Map<Long, Chat> chatMap = new HashMap<>();
    private final Map<Long, Node> chatRowMap = new HashMap<>();
    private final Set<Long> boundMessageListeners = new HashSet<>();

    // Callbacks
    private Consumer<Chat> onChatClick;
    private Consumer<ChatEventHandler.MessageEvent> onMessageReceived;

    public ChatUIManager(VBox chatListContainer, VBox chatBody) {
        this.chatListContainer = chatListContainer;
        this.chatBody = chatBody;
        this.messageService = new MessageService();
        this.eventHandler = new ChatEventHandler();
    }

    public void setOnChatClickCallback(Consumer<Chat> callback) {
        this.onChatClick = callback;
    }

    public void setOnMessageReceivedCallback(Consumer<ChatEventHandler.MessageEvent> callback) {
        this.onMessageReceived = callback;
    }

    public void displayChats(List<Chat> chats) {
        chatListContainer.getChildren().clear();
        chatMap.clear();
        chatRowMap.clear();

        if (chats.isEmpty()) {
            showNoChatsMessage();
        } else {
            for (Chat chat : chats) {
                addChatToUI(chat);
            }
        }
    }

    public void addChatToUI(Chat chat) {
        chatMap.put(chat.getId(), chat);

        // Load last message asynchronously
        messageService.loadLastMessageAsync(chat.getId(),
                lastMessage -> {
                    String msgText = lastMessage != null ? lastMessage.getMessage() : "";
                    Node chatRow = createChatRow(chat, msgText);
                    chatRowMap.put(chat.getId(), chatRow);

                    // Insert at top for most recent activity
                    if (chatListContainer.getChildren().isEmpty() || isNoChatsLabel()) {
                        chatListContainer.getChildren().clear();
                        chatListContainer.getChildren().add(chatRow);
                    } else {
                        chatListContainer.getChildren().add(0, chatRow);
                    }

                    // Bind message listener for updates
                    bindMessageListener(chat.getId());
                },
                error -> {
                    System.err.println("Error loading last message for chat " + chat.getId() + ": " + error.getMessage());
                    Node chatRow = createChatRow(chat, "");
                    chatRowMap.put(chat.getId(), chatRow);
                    chatListContainer.getChildren().add(0, chatRow);
                    bindMessageListener(chat.getId());
                }
        );
    }

    public void updateChatInSidebar(Chat updatedChat) {
        try {
            // Remove old chat row
            Node oldRow = chatRowMap.get(updatedChat.getId());
            if (oldRow != null) {
                chatListContainer.getChildren().remove(oldRow);
            }

            // Create new chat row with updated information
            Message lastMsg = updatedChat.getLastMessage() != null ?
                    updatedChat.getLastMessage() : null;
            String lastMsgText = lastMsg != null ? lastMsg.getMessage() : "";
            Node newRow = createChatRow(updatedChat, lastMsgText);
            chatRowMap.put(updatedChat.getId(), newRow);

            // Add at the top (most recent message first)
            chatListContainer.getChildren().add(0, newRow);

        } catch (Exception e) {
            System.err.println("Error updating chat in sidebar: " + e.getMessage());
        }
    }

    public void addMessageToChat(Message message, Long currentUserId) {
        try {
            Node messageNode = MessageNodeFactory.buildMessageNode(message, currentUserId);
            chatBody.getChildren().add(messageNode);
            autoscrollChat();
        } catch (Exception e) {
            System.err.println("Error adding message to chat: " + e.getMessage());
        }
    }

    public void showLoadingState() {
        chatListContainer.getChildren().clear();
        Label loadingLabel = new Label("Loading chats...");
        loadingLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 14px; -fx-padding: 20px;");
        chatListContainer.getChildren().add(loadingLabel);
    }

    public void showErrorState(String errorMessage) {
        chatListContainer.getChildren().clear();
        Label errorLabel = new Label("Error loading chats: " + errorMessage);
        errorLabel.setStyle("-fx-text-fill: red; -fx-font-size: 12px; -fx-padding: 20px;");
        chatListContainer.getChildren().add(errorLabel);
    }

    private void showNoChatsMessage() {
        Label noChatsLabel = new Label("No active chats");
        noChatsLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 12px; -fx-padding: 20px;");
        chatListContainer.getChildren().add(noChatsLabel);
    }

    private boolean isNoChatsLabel() {
        return !chatListContainer.getChildren().isEmpty() &&
                chatListContainer.getChildren().get(0) instanceof Label;
    }

    private Node createChatRow(Chat chat, String lastMessageText) {
        Node chatRow = ChatRowFactory.build(chat, lastMessageText, false);

        // Add click handler
        chatRow.setOnMouseClicked(event -> {
            if (onChatClick != null) {
                onChatClick.accept(chat);
            }
        });

        return chatRow;
    }

    private void bindMessageListener(Long chatId) {
        if (chatId == null || boundMessageListeners.contains(chatId)) return;

        eventHandler.bindMessageListener(chatId, messageEvent -> {
            // Update chat in map
            Chat chat = chatMap.get(messageEvent.getChatId());
            if (chat != null) {
                chat.setLastMessage(messageEvent.getMessage());
                chat.setUpdatedAt(messageEvent.getTimestamp());
                updateChatInSidebar(chat);
            }

            // Notify parent component
            if (onMessageReceived != null) {
                onMessageReceived.accept(messageEvent);
            }
        });

        boundMessageListeners.add(chatId);
    }

    private void autoscrollChat() {
        // Auto-scroll to bottom of chat
        AsyncService.runOnFxThread(() -> {
            if (chatBody.getParent() instanceof javafx.scene.control.ScrollPane) {
                javafx.scene.control.ScrollPane scrollPane =
                        (javafx.scene.control.ScrollPane) chatBody.getParent();
                scrollPane.setVvalue(1.0);
            }
        });
    }

    public void cleanup() {
        // Unbind all message listeners
        for (Long chatId : boundMessageListeners) {
            eventHandler.unsubscribeFromChat(chatId);
        }
        boundMessageListeners.clear();

        // Clear maps
        chatMap.clear();
        chatRowMap.clear();
    }

    // Getters for accessing internal state
    public Chat getChat(Long chatId) {
        return chatMap.get(chatId);
    }

    public boolean hasChat(Long chatId) {
        return chatMap.containsKey(chatId);
    }
}