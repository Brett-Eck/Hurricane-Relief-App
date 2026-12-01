package com.controllers;

import java.io.IOException;

import com.hurricane.App;
import com.model.UserSystem;
import com.model.Volunteer;

import javafx.fxml.FXML;
import javafx.scene.control.Button;

/** Shared page navigation for the dashboard and its destination screens. */
public class NavigationController {
    @FXML protected Button navVolunteerRequests;
    @FXML protected Button accountButton;

    @FXML
    protected void initialize() {
        boolean volunteer = UserSystem.getInstance().getCurrentUser() instanceof Volunteer;
        if (navVolunteerRequests != null) {
            navVolunteerRequests.setVisible(volunteer);
            navVolunteerRequests.setManaged(volunteer);
        }
        if (accountButton != null) {
            accountButton.setText(UserSystem.getInstance().getCurrentUser() == null ? "Log in" : "Log out");
        }
    }

    @FXML
    public void showLogin() throws IOException {
        App.setRoot("login");
    }

    @FXML
    public void showSignup() throws IOException {
        App.setRoot("signup");
    }

    @FXML
    public void showVolunteerRequests() throws IOException {
        App.setRoot("volunteer-requests");
    }

    @FXML
    public void accountAction() throws IOException {
        UserSystem.getInstance().logout();
        App.setRoot("login");
    }

    @FXML
    public void showOverview() throws IOException {
        App.setRoot("overview");
    }

    @FXML
    public void showReliefRequests() throws IOException {
        App.setRoot("relief-request");
    }

    @FXML
    public void showFindShelter() throws IOException {
        App.setRoot("find-shelter");
    }

    @FXML
    public void showStormUpdates() throws IOException {
        App.setRoot("storm-updates");
    }

    @FXML
    public void showCreateRequest() throws IOException {
        App.setRoot("create-request");
    }
}
