package egss.chatapp.notifications;

import egss.chatapp.models.Ticket;

import java.util.Objects;

public final class NewTicketEvent extends NotificationEvent {
    private final Long ticketId;
    private final String ticketNumber;
    private final String subject;
    private final String message;
    private final Long userId; // author/creator of the ticket

    public NewTicketEvent(Ticket ticket) {
        super(NotificationType.NEW_TICKET);
        this.ticketId = Objects.requireNonNull(ticket.getId(), "ticketId");
        this.ticketNumber = Objects.requireNonNull(ticket.getTicketNumber(), "ticketNumber");
        this.subject = ticket.getSubject();
        this.message = ticket.getMessage();
        this.userId = ticket.getUserId();
    }


    public Long getTicketId() { return ticketId; }
    public String getTicketNumber() { return ticketNumber; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public Long getUserId() { return userId; }
}