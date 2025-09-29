package egss.chatapp.models;

import java.time.LocalDateTime;

public class Ticket {
    private Long id;
    private String ticketNumber;
    private String subject;
    private String message;
    private Long userId;
    private Boolean status;
    private LocalDateTime createdAt;

    public Ticket() {}

    public Ticket(Long id, String ticketNumber, String subject, String message, Long userId, Boolean status) {
        this.id = id;
        this.ticketNumber = ticketNumber;
        this.subject = subject;
        this.message = message;
        this.userId = userId;
        this.status = status;
    }

    public Ticket(Long id, String ticketNumber, String subject, String message, Long userId, Boolean status, LocalDateTime createdAt) {
        this.id = id;
        this.ticketNumber = ticketNumber;
        this.subject = subject;
        this.message = message;
        this.userId = userId;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTicketNumber() { return ticketNumber; }
    public void setTicketNumber(String ticketNumber) { this.ticketNumber = ticketNumber; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Boolean getStatus() { return status; }
    public void setStatus(Boolean status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "Ticket{" + "id=" + id + ", ticketNumber='" + ticketNumber + '\'' + ", subject='" + subject + '\'' + ", message='" + message + '\'' + ", userId=" + userId + ", status=" + status + ", createdAt=" + createdAt + '}';
    }
}
