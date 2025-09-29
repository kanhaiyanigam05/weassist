package egss.chatapp.services;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.dao.ChatParticipantDAO;
import egss.chatapp.models.Chat;

import java.sql.SQLException;
import java.util.List;

public class ChatRealtimeService {

    private final ChatDAO chatDAO;
    private final ChatParticipantDAO participantDAO;
    private final PusherConnection pusher;

    public ChatRealtimeService() {
        this.pusher = new PusherConnection();
        this.chatDAO = new ChatDAO(pusher);
        this.participantDAO = new ChatParticipantDAO(pusher);
    }

    /**
     * Create a new chat and notify all participants in real-time
     */
    public Chat createChatWithParticipants(Chat chat, List<Long> participantIds) throws SQLException {
        // 1. Save the chat
        chatDAO.save(chat);

        // 2. Add all participants
        for (Long userId : participantIds) {
            participantDAO.addParticipant(chat.getId(), userId);
        }

        // 3. Send real-time notifications to all participants
        pusher.sendNewChatToParticipants(String.valueOf(chat.getId()), participantIds);
        pusher.sendChatListUpdate(participantIds);

        return chat;
    }

    /**
     * Add a participant to existing chat and notify in real-time
     */
    public void addParticipantToChat(Long chatId, Long userId) throws SQLException {
        // Add participant (this already triggers participant-added event)
        participantDAO.addParticipant(chatId, userId);

        // Get all participants to notify them of chat list update
        List<Long> allParticipants = participantDAO.findUserIdsByChatId(chatId);
        pusher.sendChatListUpdate(allParticipants);

        // Send new-chat event to the newly added user
        pusher.sendNewChatToParticipants(String.valueOf(chatId), List.of(userId));
    }
}