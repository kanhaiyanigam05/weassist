package egss.chatapp.controllers;

import egss.chatapp.dao.ChatDAO;
import egss.chatapp.layout.MasterController;
import egss.chatapp.models.Chat;
import egss.chatapp.models.User;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.utils.Helpers;
import egss.chatapp.utils.NavigationUtil;
import egss.chatapp.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;

import java.sql.SQLException;

public class NewChatController {

    @FXML
    Button startNewChatBtn;

    @FXML
    public void initialize() {
        startNewChatBtn.setOnAction(event -> {
            User user = SessionManager.getCurrentUser();
            try {
                Chat existingChat = SessionManager.getChat();

                ChatDAO chatDAO = new ChatDAO();

                Chat currentChat = new Chat();
                currentChat.setName(user.getUsername()); // or any naming logic
                currentChat.setStatus(true);
                chatDAO.save(currentChat);
                SessionManager.setChat(currentChat);
                // subscribe now that we have a chat id
                PusherConnection pc = Helpers.ensureUserPusherAndSubscribe(currentChat.getId());
                // notify admins new chat started
//                PusherConnection pc = SessionManager.getPusherConnection();
                pc.sendNewChat(String.valueOf(currentChat.getId()));
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            if(user.isAdmin()) {
                MasterController.getInstance().setContent("/egss/chatapp/admin-livechat-view.fxml",  "Live Chat");
            } else {
                MasterController.getInstance().setContent("/egss/chatapp/user-livechat-view.fxml", "Live Chat");
            }
        });
    }

}
