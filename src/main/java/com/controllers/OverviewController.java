package com.controllers;

import com.model.User;
import com.model.UserSystem;

import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class OverviewController extends NavigationController {

    private final StringProperty userName = new SimpleStringProperty("");
    @FXML private Label welcomeEyebrow;

    @Override
    @FXML
    protected void initialize() {
        super.initialize();
        User user = UserSystem.getInstance().getCurrentUser();
        userName.set(user != null && user.getFirstName() != null ? user.getFirstName().trim() : "");
        welcomeEyebrow.textProperty().bind(Bindings.concat("Welcome back, ", getUserName()));
    }

    public StringProperty userNameProperty() {
        return userName;
    }

    public String getUserName() {
        return userName.get();
    }
}
