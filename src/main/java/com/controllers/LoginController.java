package com.controllers;

import java.io.IOException;
import com.hurricane.App;
import com.model.UserSystem;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Establishes the session used by volunteer navigation and request acceptance. */
public class LoginController extends NavigationController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label loginError;

    @FXML
    private void login() throws IOException {
        if (UserSystem.getInstance().login(emailField.getText().trim(), passwordField.getText()) != null) {
            App.setRoot("overview");
        } else {
            loginError.setText("Email, username, or password is incorrect.");
            loginError.setVisible(true);
            loginError.setManaged(true);
        }
    }
}
