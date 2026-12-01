package com.controllers;

import java.io.IOException;
import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import com.hurricane.App;
import com.model.Location;
import com.model.User;
import com.model.UserSystem;

public class SignupController {
    @FXML
    private TextField fullNameField;

    @FXML
    private TextField usernameField;

    @FXML
    private TextField emailField;

    @FXML
    private DatePicker birthDatePicker;

    @FXML
    private TextField zipCodeField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label signupMessage;

    @FXML
    private void createAccount() throws IOException {
        String[] name = fullNameField.getText().trim().split("\\s+", 2);
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        LocalDate birthDate = birthDatePicker.getValue();
        String zipText = zipCodeField.getText().trim();

        if (name.length < 2 || name[0].isEmpty() || name[1].isEmpty()
                || username.isEmpty() || email.isEmpty() || password.isEmpty()
                || birthDate == null || zipText.isEmpty()) {
            showMessage("Complete all fields, including first and last name.");
            return;
        }
        if (birthDate.isAfter(LocalDate.now())) {
            showMessage("Birth date cannot be in the future.");
            return;
        }

        int zipCode;
        try {
            if (!zipText.matches("\\d{5}")) {
                showMessage("Enter a 5-digit ZIP code.");
                return;
            }
            zipCode = Integer.parseInt(zipText);
        } catch (NumberFormatException exception) {
            showMessage("Enter a valid ZIP code.");
            return;
        }

        UserSystem userSystem = UserSystem.getInstance();
        User user = userSystem.signup(
                name[0],
                name[1],
                birthDate,
                username,
                password,
                email,
                new Location("", "", "", zipCode));
        if (user == null) {
            showMessage("That username or email is already in use, or the account could not be saved.");
            return;
        }

        userSystem.loginWithEmail(email, password);
        App.setRoot("overview");
    }

    @FXML
    private void goHome() throws IOException {
        App.setRoot("overview");
    }

    @FXML
    private void goToLogin() throws IOException {
        App.setRoot("login");
    }

    private void showMessage(String message) {
        signupMessage.setText(message);
        signupMessage.setManaged(true);
        signupMessage.setVisible(true);
    }
}
