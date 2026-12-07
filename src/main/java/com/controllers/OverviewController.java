package com.controllers;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import com.location.NearbyShelterService;
import com.model.*;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class OverviewController extends NavigationController {
    private final StringProperty userName = new SimpleStringProperty("");
    @FXML private Label welcomeEyebrow, statActiveRequests, statCompletedRequests, statNearbyShelters, requestTotal;
    @FXML private Label request1Title, request1Detail, request1Reference, request1Status;
    @FXML private Label request2Title, request2Detail, request2Reference, request2Status;
    @FXML private Label request3Title, request3Detail, request3Reference, request3Status;
    @FXML private Label shelter1Name, shelter1Status, shelter1Location, shelter1Spaces, shelter1Capacity, shelter1Features;
    @FXML private Label shelter2Name, shelter2Status, shelter2Location, shelter2Spaces, shelter2Capacity, shelter2Features;
    @FXML private Button filterAllRequests, filterActiveRequests, filterCompletedRequests;
    private List<ReliefRequest> requests = List.of();
    private Task<NearbyShelterService.Result> shelterLookup;
    private final NearbyShelterService shelters;

    public OverviewController() { this(new NearbyShelterService()); }
    public OverviewController(NearbyShelterService shelters) { this.shelters = shelters; }

    @Override @FXML protected void initialize() {
        super.initialize();
        User user = UserSystem.getInstance().getCurrentUser();
        userName.set(user != null && user.getFirstName() != null ? user.getFirstName().trim() : "");
        welcomeEyebrow.textProperty().bind(Bindings.when(userName.isEmpty()).then("Welcome")
                .otherwise(Bindings.concat("Welcome back, ", userName)));
        try {
            requests = BackendDisplay.ownedRequests(user, new DataLoader().loadReliefRequests());
            statActiveRequests.setText(Long.toString(requests.stream().filter(request -> request.getStatus() != Status.COMPLETED).count()));
            statCompletedRequests.setText(Long.toString(requests.stream().filter(request -> request.getStatus() == Status.COMPLETED).count()));
            requestTotal.setText(requests.size() + " total");
            display(requests);
        } catch (IOException e) {
            statActiveRequests.setText("—"); statCompletedRequests.setText("—"); requestTotal.setText("—");
            BackendDisplay.requestRows(List.of(), requestRows(), "Requests unavailable");
        }
        filterAllRequests.setOnAction(event -> display(requests));
        filterActiveRequests.setOnAction(event -> display(requests.stream().filter(request -> request.getStatus() != Status.COMPLETED).toList()));
        filterCompletedRequests.setOnAction(event -> display(requests.stream().filter(request -> request.getStatus() == Status.COMPLETED).toList()));
        loadShelters(user);
        welcomeEyebrow.sceneProperty().addListener((observable, before, after) -> {
            if (before != null && after == null && shelterLookup != null) shelterLookup.cancel();
        });
    }

    private void display(List<ReliefRequest> values) {
        BackendDisplay.requestRows(values, requestRows(), UserSystem.getInstance().getCurrentUser() == null
                ? "Log in to view your requests" : "No matching requests");
    }

    private Label[][] requestRows() {
        return new Label[][] {{request1Title, request1Detail, request1Reference, request1Status},
                {request2Title, request2Detail, request2Reference, request2Status},
                {request3Title, request3Detail, request3Reference, request3Status}};
    }

    private Label[][] shelterRows() {
        return new Label[][] {{shelter1Name, shelter1Status, shelter1Location, shelter1Spaces, shelter1Capacity, shelter1Features},
                {shelter2Name, shelter2Status, shelter2Location, shelter2Spaces, shelter2Capacity, shelter2Features}};
    }

    private void clearShelters(String message) {
        for (Label[] row : shelterRows()) for (Label label : row) label.setText("");
        statNearbyShelters.setText("—"); shelter1Name.setText(message);
    }

    private void loadShelters(User user) {
        clearShelters("Loading nearby shelters…");
        Location location = user == null ? null : user.getLocation();
        if (location == null || location.getZipCode() <= 0) { clearShelters("Location unavailable"); return; }
        var saved = List.copyOf(UserSystem.getInstance().getShelters());
        if (saved.isEmpty()) { clearShelters("No saved shelters"); statNearbyShelters.setText("0"); return; }
        String zip = String.format(Locale.ROOT, "%05d", location.getZipCode());
        shelterLookup = new Task<>() {
            @Override protected NearbyShelterService.Result call() throws Exception { return shelters.find(zip, 50, saved); }
        };
        shelterLookup.setOnSucceeded(event -> {
            var result = shelterLookup.getValue();
            clearShelters(result.matches().isEmpty() ? "No nearby shelters" : "");
            statNearbyShelters.setText(result.unavailableLocations() == 0 ? Integer.toString(result.matches().size()) : "—");
            Label[][] rows = shelterRows();
            for (int i = 0; i < Math.min(rows.length, result.matches().size()); i++) {
                var match = result.matches().get(i); Shelter shelter = match.shelter(); Label[] row = rows[i];
                row[0].setText(shelter.getShelterName());
                row[2].setText(BackendDisplay.address(shelter.getLocation()) + String.format(Locale.ROOT, " · ~%.1f mi", match.miles()));
                // Availability is not populated by the current backend loader; never invent occupancy.
                boolean known = shelter.getAvailability() != null;
                row[1].setText(known ? shelter.getAvailability() == Availability.FULL ? "Full" : "Open" : "—");
                row[3].setText(known ? Math.max(0, shelter.getCapacity() - shelter.getOccupancy()) + " spaces available" : "Availability unavailable");
                row[4].setText((known ? Integer.toString(shelter.getOccupancy()) : "—") + " / " + shelter.getCapacity());
                row[5].setText(shelter.getFilters().stream().map(filter -> filter.name().toLowerCase(Locale.ROOT).replace('_', ' '))
                        .collect(java.util.stream.Collectors.joining(" · ")));
            }
        });
        shelterLookup.setOnFailed(event -> clearShelters("Nearby shelters unavailable"));
        Thread thread = new Thread(shelterLookup, "overview-shelters"); thread.setDaemon(true); thread.start();
    }

    public StringProperty userNameProperty() { return userName; }
    public String getUserName() { return userName.get(); }
}
