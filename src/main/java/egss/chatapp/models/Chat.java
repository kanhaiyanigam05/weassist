package egss.chatapp.models;

import egss.chatapp.dao.MessageDAO;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public class Chat {
    private Long id;
    private String name;
    private Boolean status;
    private Boolean isPrivate;
    private String chatKey;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String lastMessage; // preview or latest message text

    public Chat() {}

    public Chat(Long id, String name, Boolean status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.isPrivate = false;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Optional convenience constructor if you fetch lastMessage together
    public Chat(Long id, String name, LocalDateTime createdAt, LocalDateTime updatedAt, String lastMessage) {
        this.id = id;
        this.name = name;
        this.status = true;
        this.isPrivate = false;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastMessage = lastMessage;
    }


    public Chat(Long id, String name, Boolean status, Boolean isPrivate, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.isPrivate = isPrivate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Optional convenience constructor if you fetch lastMessage together
    public Chat(Long id, String name, Boolean isPrivate, LocalDateTime createdAt, LocalDateTime updatedAt, String lastMessage) {
        this.id = id;
        this.name = name;
        this.status = true;
        this.isPrivate = isPrivate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.lastMessage = lastMessage;
    }
    public Chat(Long id, String name, Boolean status, Boolean isPrivate, String chatKey, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.isPrivate = isPrivate;
        this.chatKey = chatKey;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Boolean getStatus() { return status; }
    public void setStatus(Boolean status) { this.status = status; }

    public Boolean getIsPrivate() { return isPrivate; }
    public void setIsPrivate(Boolean isPrivate) { this.isPrivate = isPrivate; }

    public String getChatKey() { return chatKey; }
    public void setChatKey(String chatKey) { this.chatKey = chatKey; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // Last message preview accessors (used by the UI)
    public Message getLastMessage() {
        MessageDAO msgDao = new MessageDAO();
        Message msg = null;
        try {
            msg = msgDao.findByChatIdLastMessage(this.id);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return msg;
    }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    @Override
    public String toString() {
        return "Chat{" + "id=" + id + ", name='" + name + "', status='" + status + "', isPrivate='" + isPrivate + "', chatKey='" + chatKey + "'" + '}';
    }

}