package egss.chatapp.controllers;

import egss.chatapp.ChatApplication;
import egss.chatapp.services.AuthService;
import egss.chatapp.utils.FormValidator;
import egss.chatapp.utils.NavigationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;

public class SignInController {

    private FormValidator validator;

    @FXML
    private VBox formBox;
    @FXML
    private TextField username;
    @FXML
    private PasswordField password;

    @FXML
    private Button submitBtn;
    @FXML
    private Label signupLabel;

    public void onSignupClick() {
        NavigationUtil.switchScene(signupLabel, "signup-view.fxml");
    }


    @FXML
    public void initialize() {
        validator = new FormValidator(formBox);
        validator.enableLiveValidation(List.of(username, password));

        ChatApplication.stageSetup(false);
    }

    @FXML
    public void onSubmitClick() {
        validator.clearErrors(); // reset old errors
        boolean hasError = false;

        if (username.getText().trim().isEmpty()) {
            validator.addError(username, "Username is required!");
            hasError = true;
        }

        if (password.getText().isEmpty()) {
            validator.addError(password, "Password is required!");
            hasError = true;
        }

        if (hasError) return;

        System.out.println("Authenticating " + username.getText());
        if (AuthService.login(username.getText().trim(), password.getText().trim())) {
            NavigationUtil.switchScene(submitBtn, "layout/master-view.fxml");
        } else {
            validator.addError(username, "Invalid credentials");
        }
    }

}
