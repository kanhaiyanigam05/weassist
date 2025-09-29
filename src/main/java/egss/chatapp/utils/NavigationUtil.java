package egss.chatapp.utils;

import egss.chatapp.ChatApplication;
import egss.chatapp.controllers.CreateTicketController;
import egss.chatapp.controllers.TicketsController;
import egss.chatapp.layout.LivechatBaseController;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Control;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

public class NavigationUtil {

    /** Switch full scene (used for auth pages, master layout, etc.) */
    public static void switchScene(Stage stage, String fxmlPath) {

        try {
            FXMLLoader loader = new FXMLLoader(ChatApplication.class.getResource(fxmlPath));
            Scene scene = new Scene(loader.load(), 820, 500);

            // Call cleanup on old controller if it has one
            Object oldController = stage.getScene().getRoot().getUserData();
            if (oldController instanceof LivechatBaseController baseController) {
                baseController.cleanup();
            }
            if (oldController instanceof TicketsController baseController) {
                baseController.cleanup();
            }
            if (oldController instanceof CreateTicketController baseController) {
                baseController.cleanup();
            }

            // Attach global stylesheet
            scene.getStylesheets().add(Objects.requireNonNull(
                    ChatApplication.class.getResource("dashboard.css")
            ).toExternalForm());

            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Overload: get stage from any control (button, label, etc.) */
    public static void switchScene(Control control, String fxmlPath) {
        Stage stage = (Stage) control.getScene().getWindow();
        switchScene(stage, fxmlPath);
    }

    /** Load a partial view (for MasterController.setContent) */
    public static Parent loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(ChatApplication.class.getResource(fxmlPath));
            return loader.load();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    public static void setCenterContent(BorderPane rootPane, String fxmlFile) {
        try {
            Parent view = FXMLLoader.load(NavigationUtil.class.getResource(fxmlFile));
            rootPane.setCenter(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}
