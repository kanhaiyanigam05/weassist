package egss.chatapp.dao;

import egss.chatapp.models.Notification;

import java.sql.Connection;
import java.util.List;

public interface NotificationDAO {
    void initSchema(Connection c) throws Exception;

    long insert(Connection c, Notification notification) throws Exception;

    List<Notification> findAll(Connection c, long userId) throws Exception;

    List<Notification> findByRead(Connection c, long userId, boolean read) throws Exception;

    int countUnread(Connection c, long userId) throws Exception;

    void markAsRead(Connection c, long userId, long id) throws Exception;

    int markAllAsRead(Connection c, long userId) throws Exception;
}
