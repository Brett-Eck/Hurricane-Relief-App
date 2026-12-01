package com.controllers;

import java.io.IOException;

import com.hurricane.App;
import com.model.User;
import com.model.UserSystem;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML
    private TextField emailField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label loginMessage;

    @FXML
    private void login() throws IOException {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            showLoginMessage("Enter your email or username and password.");
            return;
        }

        UserSystem userSystem = UserSystem.getInstance();
        User user = email.contains("@")
                ? userSystem.loginWithEmail(email, password)
                : userSystem.login(email, password);
        if (user == null) {
            showLoginMessage("Email, username, or password is incorrect.");
            return;
        }

        App.setRoot("overview");
    }

    @FXML
    private void goHome() throws IOException {
        App.setRoot("overview");
    }

    @FXML
    private void goToSignup() throws IOException {
        App.setRoot("signup");
    }

    @FXML
    private void goToLogin() throws IOException {
        App.setRoot("login");
    }

    private void showLoginMessage(String message) {
        loginMessage.setText(message);
        loginMessage.setManaged(true);
        loginMessage.setVisible(true);
    }
}
