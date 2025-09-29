package egss.chatapp.state;

import egss.chatapp.models.Chat;
import egss.chatapp.models.User;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.util.concurrent.ScheduledFuture;

public class ChatStateManager {

    // State properties
    private final BooleanProperty loading = new SimpleBooleanProperty(false);
    private final BooleanProperty sendingMessage = new SimpleBooleanProperty(false);

    // Current state
    private Chat currentChat;
    private User currentUser;
    private ScheduledFuture<?> refreshTask;

    public ChatStateManager(User currentUser) {
        this.currentUser = currentUser;
    }

    // Loading state
    public BooleanProperty loadingProperty() {
        return loading;
    }

    public boolean isLoading() {
        return loading.get();
    }

    public void setLoading(boolean loading) {
        this.loading.set(loading);
    }

    // Sending message state
    public BooleanProperty sendingMessageProperty() {
        return sendingMessage;
    }

    public boolean isSendingMessage() {
        return sendingMessage.get();
    }

    public void setSendingMessage(boolean sendingMessage) {
        this.sendingMessage.set(sendingMessage);
    }

    // Current chat
    public Chat getCurrentChat() {
        return currentChat;
    }

    public void setCurrentChat(Chat currentChat) {
        this.currentChat = currentChat;
    }

    public boolean hasCurrentChat() {
        return currentChat != null;
    }

    // Current user
    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    // Refresh task management
    public void setRefreshTask(ScheduledFuture<?> task) {
        // Cancel existing task if any
        if (refreshTask != null && !refreshTask.isCancelled()) {
            refreshTask.cancel(false);
        }
        this.refreshTask = task;
    }

    public void cancelRefreshTask() {
        if (refreshTask != null && !refreshTask.isCancelled()) {
            refreshTask.cancel(false);
            refreshTask = null;
        }
    }

    // Cleanup
    public void cleanup() {
        cancelRefreshTask();
        currentChat = null;
        currentUser = null;
        loading.set(false);
        sendingMessage.set(false);
    }
}