
package egss.chatapp.controllers;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.layout.LivechatBaseController;
import egss.chatapp.layout.MasterController;
import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import egss.chatapp.models.User;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.ChatService;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.utils.NavigationUtil;
import egss.chatapp.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.input.KeyCode;

import java.sql.SQLException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class UserLivechatController extends LivechatBaseController {

    private final ChatService chatService = new ChatService();
    private ScheduledFuture<?> connectionCheckTask;

    @FXML
    public void initialize() {
        System.out.println("User controller init");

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

        // Initialize user session asynchronously
        initializeUserSessionAsync();

        // Start connection monitoring
//        startConnectionMonitoring();
    }

    private void initializeUserSessionAsync() {
        AsyncService.runAsync(() -> {
            User current = SessionManager.getCurrentUser();
            Chat existingChat = SessionManager.getChat();
            if(existingChat == null) {
                try {
                    existingChat = new ChatDAO().findLatestChatByUser(current.getId());
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }

            return new SessionData(current, existingChat);
        }).thenAccept(sessionData -> {
            AsyncService.runOnFxThread(() -> {
                if (sessionData.user == null) {
                    NavigationUtil.switchScene(sendBtn, "signin-view.fxml");
                    return;
                }

                if (sessionData.chat != null) {
                    openChatAsync(sessionData.chat);
                } else {
                    // No existing chat, will be created when user sends first message
                    showWelcomeMessage();
                }
            });
        }).exceptionally(throwable -> {
            System.err.println("Error initializing user session: " + throwable.getMessage());
            AsyncService.runOnFxThread(() -> {
                NavigationUtil.switchScene(sendBtn, "signin-view.fxml");
            });
            return null;
        });
    }

    // Helper class for session data
    private static class SessionData {
        final User user;
        final Chat chat;

        SessionData(User user, Chat chat) {
            this.user = user;
            this.chat = chat;
        }
    }

    private void showWelcomeMessage() {
        AsyncService.runOnFxThread(() -> {
            chatBody.getChildren().clear();
            javafx.scene.control.Label welcomeLabel = new javafx.scene.control.Label(
                    "Welcome! Send a message to start chatting with support."
            );
            welcomeLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 14px; -fx-padding: 20px;");
            welcomeLabel.setWrapText(true);
            chatBody.getChildren().add(welcomeLabel);
            MasterController.getInstance().setContent("/egss/chatapp/new-chat.fxml", "New Chat");
        });
    }

    /*private void startConnectionMonitoring() {
        // Check connection status every 30 seconds
        connectionCheckTask = AsyncService.scheduleRepeating(() -> {
            AsyncService.runNetworkAsync(() -> {
                PusherConnection pc = SessionManager.getPusherConnection();
                if (pc != null && currentChat != null) {
                    User user = SessionManager.getCurrentUser();
                    if (user != null) {
                        // Send keepalive to maintain connection
                        pc.sendUserActive(currentChat.getId().toString(), user.getId().toString());
                    }
                }
                return null;
            }).exceptionally(throwable -> {
                System.err.println("Connection check failed: " + throwable.getMessage());
                return null;
            });
        }, 30, 30, TimeUnit.SECONDS);
    }*/

    private void openChatAsync(Chat chat) {
        this.currentChat = chat;
        setupChatSession(chat.getId(), false);
        renderChatMessagesAsync(chat.getId());
    }

    @Override
    protected void onSendMessageClick() {
        String msgText = message.getText().trim();
        if (msgText.isEmpty()) return;

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            AsyncService.runOnFxThread(() -> {
                NavigationUtil.switchScene(sendBtn, "signin-view.fxml");
            });
            return;
        }

        // If no chat exists, create one first
        if (currentChat == null) {
            createChatAndSendMessage(currentUser, msgText, false);
        } else {
            sendMessageAsync(msgText,
                    () -> {
                        System.out.println("User message sent successfully: " + msgText);
                    },
                    () -> {
                        System.err.println("Failed to send user message");
                        // Restore the message text so user can try again
                        AsyncService.runOnFxThread(() -> {
                            if (message.getText().trim().isEmpty()) {
                                message.setText(msgText);
                            }
                        });
                    }
            );
        }
    }


    @Override
    protected void onMessageReceived(Message message) {
        super.onMessageReceived(message);

        // Show notification or update UI state when receiving messages
        // This could trigger desktop notifications, sound alerts, etc.
        AsyncService.runAsync(() -> {
            // Could implement notification logic here
            System.out.println("User received message: " + message.getMessage());
            return null;
        });
    }

    @Override
    protected void refreshChatsInBackground() {

    }

    @Override
    public void cleanup() {
        super.cleanup();

        // Cancel connection check task
        if (connectionCheckTask != null) {
            connectionCheckTask.cancel(false);
            connectionCheckTask = null;
        }

        // Unbind loading indicator
        if (loadingIndicator != null) {
            loadingIndicator.visibleProperty().unbind();
        }

        // Remove event handlers and bindings
        if (sendBtn != null) {
            sendBtn.setOnAction(null);
            sendBtn.disableProperty().unbind();
        }
        if (message != null) {
            message.setOnKeyPressed(null);
        }

        // Unsubscribe from Pusher events
        PusherConnection pc = SessionManager.getPusherConnection();
        if (pc != null && currentChat != null) {
            String channel = "chat-" + currentChat.getId();
            pc.unsubscribe(channel);
            pc.unsubscribe(channel);
            pc.unsubscribe(channel);
        }

        // Clear current chat
        currentChat = null;

        System.out.println("UserLivechatController cleaned up");
    }

}