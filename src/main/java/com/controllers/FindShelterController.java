package com.controllers;

import java.util.ArrayList;
import com.location.MapLocation;
import com.location.NearbyShelterService;
import com.model.Location;
import com.model.ShelterList;
import com.model.User;
import com.model.UserSystem;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class FindShelterController extends NavigationController {
    @FXML private TextField shelterZip;
    @FXML private ComboBox<String> shelterRadius;
    @FXML private Label shelterSummary;
    @FXML private MapController shelterMapController;
    private final NearbyShelterService shelters;
    private Task<NearbyShelterService.Result> lookupTask;
    private long generation;

    public FindShelterController() {
        this(new NearbyShelterService());
    }

    public FindShelterController(NearbyShelterService shelters) {
        this.shelters = shelters;
    }

    @Override
    @FXML
    protected void initialize() {
        super.initialize();
        shelterMapController.setMapTitle("Nearby shelter locations");
        shelterRadius.getItems().setAll("25 miles", "50 miles", "100 miles");
        shelterRadius.setValue("50 miles");
        User user = UserSystem.getInstance().getCurrentUser();
        Location location = user == null ? null : user.getLocation();
        if (location != null && location.getZipCode() > 0 && location.getZipCode() <= 99999) {
            shelterZip.setText(String.format(java.util.Locale.ROOT, "%05d", location.getZipCode()));
            refreshShelters();
        } else {
            shelterSummary.setText("Enter a ZIP code to show all shelters nearby.");
        }
    }

    @FXML
    private void refreshShelters() {
        long version = ++generation;
        if (lookupTask != null) lookupTask.cancel();
        shelterMapController.dispose();
        String zip = shelterZip.getText().trim();
        if (!zip.matches("[0-9]{5}") || zip.equals("00000")) {
            shelterSummary.setText("Enter a valid 5-digit ZIP code.");
            return;
        }
        int radius = Integer.parseInt(shelterRadius.getValue().split(" ")[0]);
        var savedShelters = new ArrayList<>(ShelterList.getInstance().getShelters());
        shelterSummary.setText("Finding shelters within " + radius + " miles of ZIP " + zip + "…");
        lookupTask = new Task<>() {
            @Override protected NearbyShelterService.Result call() throws Exception {
                return shelters.find(zip, radius, savedShelters);
            }
        };
        lookupTask.setOnSucceeded(event -> {
            if (version != generation) return;
            var result = lookupTask.getValue();
            String summary = result.matches().size() + " shelter(s) within " + radius + " miles of ZIP " + zip
                    + ". Approximate straight-line distances from the ZIP-code area.";
            if (result.unavailableLocations() > 0) summary += " " + result.unavailableLocations() + " location(s) unavailable.";
            shelterSummary.setText(summary);
            shelterMapController.showMapLocations(result.matches().stream().map(NearbyShelterService.Match::pin)
                    .toArray(MapLocation[]::new), result.center(), result.matches().isEmpty()
                            ? "No shelters found in this radius. Try a larger radius or another ZIP code."
                            : "Select a marker for the shelter’s name and address.");
        });
        lookupTask.setOnFailed(event -> {
            if (version != generation) return;
            shelterSummary.setText(lookupTask.getException() instanceof IllegalStateException
                    ? "Shelter maps require MAP_API_KEY. Configure it and restart the app."
                    : "Shelter locations could not be loaded. Check your connection and ZIP code, then try again.");
        });
        Thread thread = new Thread(lookupTask, "nearby-shelters");
        thread.setDaemon(true);
        thread.start();
    }

    public void dispose() {
        generation++;
        if (lookupTask != null) lookupTask.cancel();
        shelterMapController.dispose();
    }
}
