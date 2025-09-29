package egss.chatapp;

import egss.chatapp.notifications.NotificationConfig;
import egss.chatapp.notifications.Notifications;
import egss.chatapp.services.DBConnection;
import egss.chatapp.services.PusherConnection;
import egss.chatapp.utils.NavigationUtil;
import egss.chatapp.utils.SessionManager;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;

public class ChatApplication extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;

        // Show splash screen immediately
        showSplashScreen(stage);

        // Initialize application asynchronously
        initializeApplicationAsync(stage);
    }

    private void showSplashScreen(Stage stage) {
        try {
            // Create simple splash screen
            VBox splashLayout = new VBox(20);
            splashLayout.setStyle("-fx-alignment: center; -fx-padding: 50; -fx-background-color: #f8f9fa;");

            // App logo
            try {
                Image logo = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/icon.png")), 80, 80, true, true);
                javafx.scene.image.ImageView logoView = new javafx.scene.image.ImageView(logo);
                splashLayout.getChildren().add(logoView);
            } catch (Exception e) {
                // Fallback if logo fails to load
                Label logoLabel = new Label("We Assist");
                logoLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
                splashLayout.getChildren().add(logoLabel);
            }

            Label loadingLabel = new Label("Starting application...");
            loadingLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #666;");

            ProgressIndicator progress = new ProgressIndicator();
            progress.setPrefSize(30, 30);

            splashLayout.getChildren().addAll(loadingLabel, progress);

            Scene splashScene = new Scene(splashLayout, 300, 200);

            // Set window properties
            stage.setScene(splashScene);
            stage.setTitle("We Assist - Loading...");
            stage.setResizable(false);
            stage.setMinWidth(820);
            stage.setMinHeight(500);
            stage.centerOnScreen();

            // Set icon
            try {
                Image icon = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/icon.png")));
                stage.getIcons().add(icon);
            } catch (Exception e) {
                System.err.println("Could not load application icon");
            }

            stage.show();

        } catch (Exception e) {
            // If splash screen fails, continue with normal initialization
            System.err.println("Could not create splash screen: " + e.getMessage());
            initializeApplicationAsync(stage);
        }
    }

    private void initializeApplicationAsync(Stage stage) {
        // Create background task for initialization
        Task<Void> initTask = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                updateMessage("Initializing database connection...");

                // Initialize database connection pool (this will happen in background)
                try {
                    // Trigger static initialization of DBConnection
                    DBConnection.getConnection().close();
                } catch (SQLException e) {
                    System.err.println("Database connection failed: " + e.getMessage());
                    // Continue without database for now - handle gracefully in app
                }

                updateMessage("Setting up notifications...");

                // Initialize notification system
                Platform.runLater(() -> {
                    try {
                        var config = new NotificationConfig()
                                .setEnableSystemTray(true)
                                .setEnableInAppToast(true)
                                .setEnableSound(true);
                        java.net.URL ping = getClass().getResource("/images/notify.mp3");
                        Notifications.init(() -> primaryStage, ping, config);

                        // Initialize notification storage
                        Notifications.initStorage(
                                new egss.chatapp.dao.NotificationJdbcDAO(),
                                () -> {
                                    try {
                                        return DBConnection.getConnection();
                                    } catch (SQLException e) {
                                        throw new RuntimeException(e);
                                    }
                                },
                                () -> {
                                    var user = SessionManager.getCurrentUser();
                                    return user != null ? user.getId() : null;
                                }
                        );
                    } catch (Exception e) {
                        System.err.println("Notification setup failed: " + e.getMessage());
                    }
                });

                updateMessage("Loading application...");

                return null;
            }
        };

        initTask.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                loadMainApplication(stage);
            });
        });

        initTask.setOnFailed(e -> {
            Platform.runLater(() -> {
                System.err.println("Application initialization failed: " + initTask.getException().getMessage());
                // Still try to load the main application
                loadMainApplication(stage);
            });
        });

        // Show progress updates
        if (stage.getScene() != null && stage.getScene().getRoot() instanceof VBox) {
            VBox splashLayout = (VBox) stage.getScene().getRoot();
            if (splashLayout.getChildren().size() > 1) {
                Label loadingLabel = (Label) splashLayout.getChildren().get(1);
                initTask.messageProperty().addListener((obs, oldMsg, newMsg) -> {
                    Platform.runLater(() -> loadingLabel.setText(newMsg));
                });
            }
        }

        // Run initialization task in background thread
        Thread initThread = new Thread(initTask);
        initThread.setDaemon(true);
        initThread.start();
    }

    private void loadMainApplication(Stage stage) {
        try {
            String view = SessionManager.isAuthenticated() ? "layout/master-view.fxml" : "signin-view.fxml";
            NavigationUtil.switchScene(stage, view);

            // Set final window properties
            stage.setTitle("We Assist");
            stage.setMinWidth(820);
            stage.setMinHeight(500);
            /*stage.setFullScreen(false);
            stage.setFullScreenExitHint("");
            stage.setResizable(false);*/
            stage.centerOnScreen();

        } catch (Exception e) {
            System.err.println("Failed to load main application: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void stageSetup() {
        ChatApplication.stageSetup(false);
    }
    public static void stageSetup(boolean fullscreen) {
        primaryStage.setFullScreen(fullscreen);
        primaryStage.setResizable(fullscreen);
        primaryStage.centerOnScreen();
    }
}