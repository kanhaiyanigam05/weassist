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

public class SignUpController {

    @FXML
    private VBox formBox;
    @FXML
    private TextField username, email;
    @FXML
    private PasswordField password, confirmPassword;

    @FXML
    private Button submitBtn;
    @FXML
    private Label signinLabel;

    public void onSigninClick() {
        NavigationUtil.switchScene(signinLabel, "signin-view.fxml");
    }

    private FormValidator validator;

    @FXML
    public void initialize() {
        validator = new FormValidator(formBox);
        validator.enableLiveValidation(List.of(username, email, password, confirmPassword));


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

        if (email.getText().trim().isEmpty()) {
            validator.addError(email, "Email is required!");
            hasError = true;
        } else if (!email.getText().matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            validator.addError(email, "Invalid email!");
            hasError = true;
        }

        if (password.getText().isEmpty()) {
            validator.addError(password, "Password is required!");
            hasError = true;
        }

        if (confirmPassword.getText().isEmpty()) {
            validator.addError(confirmPassword, "Confirm password is required!");
            hasError = true;
        } else if (!password.getText().equals(confirmPassword.getText())) {
            validator.addError(confirmPassword, "Passwords do not match!");
            hasError = true;
        }

        if (hasError) return;

        System.out.println("Authenticating " + username.getText());

        if (AuthService.register(username.getText().trim(),
                email.getText().trim(),
                password.getText().trim())) {
            System.out.println("User registered!");
            NavigationUtil.switchScene(submitBtn, "signin-view.fxml");
        } else {
            validator.addError(email, "Registration failed, email may already exist");
        }
    }


}
