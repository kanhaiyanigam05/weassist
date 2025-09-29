package egss.chatapp.dao;

import egss.chatapp.models.Chat;
import egss.chatapp.models.Message;
import egss.chatapp.models.Ticket;
import egss.chatapp.services.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TicketDAO {
    public void save(Ticket ticket) {
        String sql = "INSERT INTO tickets (ticket_number, subject, message, user_id, status, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, ticket.getTicketNumber());
            stmt.setString(2, ticket.getSubject());
            stmt.setString(3, ticket.getMessage());
            stmt.setLong(4, ticket.getUserId());
            stmt.setBoolean(5, ticket.getStatus());
            stmt.setTimestamp(6, java.sql.Timestamp.valueOf(LocalDateTime.now()));
            stmt.executeUpdate();

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                ticket.setId(rs.getLong(1));
            }
            // After insert, fetch created_at and updated_at populated by the DB defaults/triggers
            if (ticket.getId() != null) {
                String selectSql = "SELECT status, created_at FROM tickets WHERE id = ?";
                try (PreparedStatement sel = conn.prepareStatement(selectSql)) {
                    sel.setLong(1, ticket.getId());
                    try (ResultSet tsRs = sel.executeQuery()) {
                        if (tsRs.next()) {
                            ticket.setStatus(tsRs.getBoolean("status"));
                            Timestamp cAt = tsRs.getTimestamp("created_at");
                            ticket.setCreatedAt(cAt != null ? cAt.toLocalDateTime() : null);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // All tickets (default ASC)
    public List<Ticket> findAll() throws SQLException {
        return findTickets(null, "ASC");
    }

    // All tickets with custom order
    public List<Ticket> findAll(String order) throws SQLException {
        return findTickets(null, order);
    }

    // User tickets (default ASC)
    public List<Ticket> findByUserId(int userId) throws SQLException {
        return findTickets(userId, "ASC");
    }

    // User tickets with custom order
    public List<Ticket> findByUserId(int userId, String order) throws SQLException {
        return findTickets(userId, order);
    }

    public List<Ticket> findTickets(Integer userId, String order) throws SQLException {
        List<Ticket> tickets = new ArrayList<>();

        // Default sort order safeguard
        if (order == null || (!order.equalsIgnoreCase("ASC") && !order.equalsIgnoreCase("DESC"))) {
            order = "ASC";
        }

        StringBuilder sql = new StringBuilder("SELECT * FROM tickets");
        if (userId != null) {
            sql.append(" WHERE user_id = ?");
        }
        sql.append(" ORDER BY created_at ").append(order);

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            if (userId != null) {
                stmt.setInt(1, userId);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    tickets.add(mapRow(rs));
                }
            }
        }
        return tickets;
    }

    
    public Ticket findById(Long id) throws SQLException {
        String sql = "SELECT * FROM tickets WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, id);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }


    public Ticket findByTicketNumber(Long number) throws SQLException {
        String sql = "SELECT * FROM tickets WHERE ticket_number = ?";
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setLong(1, number);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public void update(Ticket ticket) throws SQLException {
        String sql = "UPDATE tickets SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            assert conn != null;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setBoolean(1, ticket.getStatus());
                stmt.setLong(2, ticket.getId());
                stmt.executeUpdate();
            }
        }
    }


    private Ticket mapRow(ResultSet rs) throws SQLException {
        Ticket tkt = new Ticket();
        tkt.setId(rs.getLong("id"));
        tkt.setTicketNumber(rs.getString("ticket_number"));
        tkt.setSubject(rs.getString("subject"));
        tkt.setMessage(rs.getString("message"));
        tkt.setUserId(rs.getLong("user_id"));
        tkt.setStatus(rs.getBoolean("status"));
        // Map timestamps if present
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) {
            tkt.setCreatedAt(created.toLocalDateTime());
        }
        return tkt;
    }
}
