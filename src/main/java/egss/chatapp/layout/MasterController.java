package egss.chatapp.layout;

import egss.chatapp.ChatApplication;
import egss.chatapp.controllers.CreateTicketController;
import egss.chatapp.controllers.TicketsController;
import egss.chatapp.dao.ChatDAO;
import egss.chatapp.models.Chat;
import egss.chatapp.models.User;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.AsyncService;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.utils.Helpers;
import egss.chatapp.utils.NavigationUtil;
import egss.chatapp.utils.SessionManager;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;

public class MasterController {
    private static MasterController instance; // 🔹 Singleton reference

    @FXML Label pageTitle, notificationCount;

    @FXML
    private StackPane contentWrapper;
    @FXML private VBox sidebar;

    @FXML private Button btnDashboard, btnLiveChat, btnTickets, btnCreateTicket, logoutBtn;
    @FXML private Label mainTitle, userName, userEmail;

    private boolean chatSessionInitialized = false;
    // Minimal runner to access setupChatSession without UI; no UI changes will be attempted when currentChat is null
    private final LivechatBaseController chatSessionRunner = new LivechatBaseController() {
        @Override
        protected void onSendMessageClick() {
            // no-op
        }

        @Override
        protected void refreshChatsInBackground() {

        }
    };

    public MasterController() {
        // 🔹 Save instance when controller is created by FXMLLoader
        instance = this;
    }

    public static MasterController getInstance() {
        return instance;
    }
    @FXML
    public void initialize() throws IOException {
        // Load dashboard content by default
//        setContent("/egss/chatapp/dashboard-view.fxml", "Dashboard");

        // Bind unread notifications count into "Live Chat" button text as a badge
        notificationCount.textProperty().bind(Bindings.createStringBinding(() -> {
            int c = Notifications.getUnreadCount();
            return c > 0 ? String.valueOf(c) : "";
            }, Notifications.unreadCountProperty()
        ));
        // Show/hide badge based on count and don't reserve layout space when hidden
        notificationCount.visibleProperty().bind(Notifications.unreadCountProperty().greaterThan(0));
        notificationCount.managedProperty().bind(notificationCount.visibleProperty());

        User current = SessionManager.getCurrentUser();
        btnDashboard.setVisible(false);
        btnDashboard.setManaged(false);
        if (current != null) {
            if (current.isAdmin()) {
                setupAdmin();
                subscribeToNewTicketEvents();

                btnTickets.setVisible(true);
                btnTickets.setManaged(true);

                btnCreateTicket.setVisible(false);
                btnCreateTicket.setManaged(false);

                setContent("/egss/chatapp/admin-livechat-view.fxml", "Livechat");
            } else {
                setupUser();

                btnTickets.setVisible(false);
                btnTickets.setManaged(false);

                btnCreateTicket.setVisible(true);
                btnCreateTicket.setManaged(true);

                setContent("/egss/chatapp/user-livechat-view.fxml", "Livechat");
            }
        } else {
            NavigationUtil.switchScene(btnDashboard, "/egss/chatapp/signin-view.fxml");
        }

        ensurePusherConnectionStablished();
        ensureChatSessionStarted();


        ChatApplication.stageSetup(true);
    }

    private void ensurePusherConnectionStablished() {
        PusherConnection pusher = Helpers.ensureUserPusherAndSubscribe(0L);
    }

    // Ensure chat session is started so background message events/notifications arrive when not on Dashboard
    private void ensureChatSessionStarted() {
        if (chatSessionInitialized) return;
        User user = SessionManager.getCurrentUser();
        if (user == null || user.isAdmin()) return;

        Chat existingChat = SessionManager.getChat();
        if (existingChat != null && existingChat.getId() != null) {
            // Only setup session once per chat to prevent duplicate listeners
            chatSessionRunner.setupChatSession(existingChat.getId(), false);
            chatSessionInitialized = true;
        }
    }


    private void setupAdmin() {
        // Pusher only for admins
        if (SessionManager.getPusherConnection() == null) {
            PusherConnection pusherConn = new PusherConnection();
            pusherConn.bind("chats", "new-chat", event ->
                    System.out.println("Admin received new-chat: " + event.getData())
            );
            SessionManager.setPusherConnection(pusherConn);
        }

        applyAdminSidebar();
    }

    private void setupUser() {
        applyUserSidebar();
    }

    private void applyAdminSidebar() {
        sidebar.setPrefWidth(60);
        mainTitle.setText("WA");

        btnDashboard.setText("");
        btnLiveChat.setText("");
        btnTickets.setText("");
        btnCreateTicket.setText("");
        logoutBtn.setText("");

        userName.setVisible(false);
        userEmail.setVisible(false);
    }

    private void applyUserSidebar() {
        sidebar.setPrefWidth(200); // fixed for user
        mainTitle.setText("We Assist");

        btnDashboard.setText("Dashboard");
        btnLiveChat.setText("Live Chat");
        btnTickets.setText("My Tickets");
        btnCreateTicket.setText("Create Ticket");
        logoutBtn.setText("Logout");

        User user = SessionManager.getCurrentUser();
        if (user != null) {
            userName.setVisible(true);
            userEmail.setVisible(true);
            userName.setText(user.getUsername());
            userEmail.setText(user.getEmail());
        }
    }


    // Dynamically load a view into the contentWrapper
    public void setContent(String fxmlFile, String title) {
        // Check current view + controller
        Node oldView = contentWrapper.getChildren().isEmpty() ? null : contentWrapper.getChildren().getFirst();
        Object oldController = oldView != null ? oldView.getUserData() : null;

        // If same FXML is being reloaded -> cleanup first
        boolean sameViewReload = false;
        if (oldView != null && oldView.getUserData() != null) {
            Parent testView;
            try {
                testView = FXMLLoader.load(ChatApplication.class.getResource(fxmlFile));
                String oldFxmlId = oldView.getId();
                String newFxmlId = testView.getId();
                sameViewReload = oldFxmlId != null && oldFxmlId.equals(newFxmlId);
            } catch (IOException ignore) {
                // fallback: compare controller class
                sameViewReload = oldController != null &&
                        oldController.getClass().getName().contains(fxmlFile.substring(fxmlFile.lastIndexOf("/") + 1).replace("-view.fxml", ""));
            }
        }

        if (sameViewReload) {
            if (oldController instanceof LivechatBaseController baseController) {
                baseController.cleanup();
            }
            if (oldController instanceof TicketsController baseController) {
                baseController.cleanup();
            }
            if (oldController instanceof CreateTicketController baseController) {
                baseController.cleanup();
            }
        }

        // Load new view
        FXMLLoader loader = new FXMLLoader(ChatApplication.class.getResource(fxmlFile));
        Parent view;
        try {
            view = loader.load();
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        AsyncService.runOnFxThread(() -> {
            // Store controller reference in the view itself
            view.setUserData(loader.getController());

            // Replace content
            contentWrapper.getChildren().setAll(view);
            pageTitle.setText(title);

            Notifications.refreshUnreadCount();
        });
    }

    @FXML private void openDashboard() {
        setContent("/egss/chatapp/dashboard-view.fxml", "Dashboard");
    }

    @FXML private void openLiveChat() {
        User user = SessionManager.getCurrentUser();
        Chat existingChat = SessionManager.getChat();
        if(user == null) {
            System.out.println("User not authenticated!");
            NavigationUtil.switchScene(btnLiveChat, "signin-view.fxml");
            return;
        }
        if (user.isAdmin()) {
            setContent("/egss/chatapp/admin-livechat-view.fxml", "Live Chat");
        } else {
            if (existingChat != null) {
                try {
                    ChatDAO chatDAO = new ChatDAO();
                    Chat dbChat = chatDAO.findById(existingChat.getId());
                    if (dbChat != null && Boolean.TRUE.equals(dbChat.getStatus())) {
                        SessionManager.setChat(dbChat); // refresh cached chat with status
                        setContent("/egss/chatapp/user-livechat-view.fxml", "Live Chat");
                    } else {
                        // No active cached chat -> try to find a previous one for this user
                        Chat found = new ChatDAO().findLatestChatByUser(user.getId());
                        if (found != null) {
                            SessionManager.setChat(found);
                            setContent("/egss/chatapp/user-livechat-view.fxml", "Live Chat");
                        } else {
                            SessionManager.setChat(null);
                            setContent("/egss/chatapp/new-chat.fxml", "New Chat");
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Failed to resolve chat: " + e.getMessage());
                    SessionManager.setChat(null);
                    setContent("/egss/chatapp/new-chat.fxml", "New Chat");
                }
            } else {
                // No chat in session -> search DB for latest active chat created/participated by this user
                try {
                    Chat found = new ChatDAO().findLatestChatByUser(user.getId());
                    if (found != null) {
                        SessionManager.setChat(found);
                        setContent("/egss/chatapp/user-livechat-view.fxml", "Live Chat");
                    } else {
                        setContent("/egss/chatapp/new-chat.fxml", "New Chat");
                    }
                } catch (Exception e) {
                    System.err.println("Failed to load previous chat: " + e.getMessage());
                    setContent("/egss/chatapp/new-chat.fxml", "New Chat");
                }
            }
        }
    }

    @FXML private void openTickets() {
        setContent("/egss/chatapp/tickets-view.fxml", "My Tickets");
    }

    @FXML private void openCreateTicket() {
        setContent("/egss/chatapp/create-ticket.fxml", "Create Ticket");
    }

    @FXML private void logoutAction() {
        // Clear session and disconnect Pusher
        SessionManager.logout();

        // Switch back to log in screen
        NavigationUtil.switchScene(btnLiveChat, "signin-view.fxml");
    }

    @FXML private void openNotifications() {
        setContent("/egss/chatapp/notifications-view.fxml", "Notifications");
    }




    private void subscribeToNewTicketEvents() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/egss/chatapp/tickets-view.fxml"));
        Parent ticketsRoot = loader.load();
        TicketsController ticketsController = loader.getController();
        AsyncService.runNetworkAsync(() -> {
            PusherConnection pc = SessionManager.getPusherConnection();
            if (pc != null) {
                pc.bind("tickets", "ticket.created", event -> {
                    // Process new chat in the background
                    AsyncService.runAsync(() -> {
                        try {
                            System.out.println("New ticket received: " + event.getData());
                            return Helpers.extractLong(event.getData(), "\"ticketId\"");
                        } catch (Exception e) {
                            System.err.println("Error parsing new chat event: " + e.getMessage());
                            return null;
                        }
                    }).thenAccept(ticketId -> {
                        if (ticketId != null) {
                            AsyncService.runOnFxThread(() -> ticketsController.handleNewTicketAsync(ticketId));
                        }
                    });
                });
            }
            return null;
        });
    }
}
