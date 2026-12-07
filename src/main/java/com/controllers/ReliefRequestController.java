package com.controllers;

import java.io.IOException;
import java.util.List;
import com.model.*;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class ReliefRequestController extends NavigationController {
    @FXML private Label request1Title, request1Detail, request1Reference, request1Status;
    @FXML private Label request2Title, request2Detail, request2Reference, request2Status;
    @FXML private Label request3Title, request3Detail, request3Reference, request3Status;
    @FXML private Button tabAll, tabActive, tabCompleted;
    private List<ReliefRequest> requests = List.of();

    @Override @FXML protected void initialize() {
        super.initialize();
        try {
            requests = BackendDisplay.ownedRequests(UserSystem.getInstance().getCurrentUser(), new DataLoader().loadReliefRequests());
            display(requests);
        } catch (IOException e) {
            BackendDisplay.requestRows(List.of(), rows(), "Requests unavailable");
        }
        tabAll.setOnAction(event -> display(requests));
        tabActive.setOnAction(event -> display(requests.stream().filter(request -> request.getStatus() != Status.COMPLETED).toList()));
        tabCompleted.setOnAction(event -> display(requests.stream().filter(request -> request.getStatus() == Status.COMPLETED).toList()));
    }

    private void display(List<ReliefRequest> values) {
        BackendDisplay.requestRows(values, rows(), UserSystem.getInstance().getCurrentUser() == null
                ? "Log in to view your requests" : "No matching requests");
    }

    private Label[][] rows() {
        return new Label[][] {{request1Title, request1Detail, request1Reference, request1Status},
                {request2Title, request2Detail, request2Reference, request2Status},
                {request3Title, request3Detail, request3Reference, request3Status}};
    }
}
