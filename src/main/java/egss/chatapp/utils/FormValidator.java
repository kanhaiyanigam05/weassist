package egss.chatapp.utils;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;

public class FormValidator {

    private final VBox formBox;

    public FormValidator(VBox formBox) {
        this.formBox = formBox;
    }

    /** Remove all error labels inside formBox */
    public void clearErrors() {
        for (Node node : formBox.getChildren()) {
            if (node instanceof VBox vbox && vbox.getStyleClass().contains("form-group")) {
                vbox.getChildren().removeIf(child ->
                        child instanceof Label lbl && lbl.getStyleClass().contains("invalid-message")
                );
            }
        }
    }

    /** Add error label below the given field */
    public void addError(TextField field, String message) {
        removeError(field); // ensure no duplicate error

        Label error = new Label(message);
        error.getStyleClass().add("invalid-message");

        for (Node node : formBox.getChildren()) {
            if (node instanceof VBox vbox
                    && vbox.getStyleClass().contains("form-group")
                    && vbox.getChildren().contains(field)) {
                vbox.getChildren().add(error);
                break;
            }
        }
    }

    /** Remove error label for a single field */
    public void removeError(TextField field) {
        for (Node node : formBox.getChildren()) {
            if (node instanceof VBox vbox
                    && vbox.getStyleClass().contains("form-group")
                    && vbox.getChildren().contains(field)) {
                vbox.getChildren().removeIf(child ->
                        child instanceof Label lbl && lbl.getStyleClass().contains("invalid-message")
                );
            }
        }
    }

    /** Attach live validation (error disappears when typing) */
    public void enableLiveValidation(List<TextField> fields) {
        for (TextField field : fields) {
            field.textProperty().addListener((obs, oldVal, newVal) -> removeError(field));
        }
    }
}
