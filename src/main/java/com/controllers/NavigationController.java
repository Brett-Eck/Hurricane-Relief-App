package com.controllers;

import java.io.IOException;

import com.hurricane.App;

import javafx.fxml.FXML;

/** Shared page navigation for the dashboard and its destination screens. */
public class NavigationController {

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
