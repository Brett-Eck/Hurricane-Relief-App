package com.controllers;

import com.model.*;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Loads saved storm information into the existing banner labels. */
public class StormUpdates extends NavigationController {
    @FXML private Label stormHeroHeading, stormDataSummary, stormDataLocation;

    @Override @FXML protected void initialize() {
        super.initialize();
        var storms = HurricaneList.getInstance().getHurricanes();
        if (storms.isEmpty()) {
            stormHeroHeading.setText("No saved storm updates"); stormDataSummary.setText(""); stormDataLocation.setText(""); return;
        }
        User user = UserSystem.getInstance().getCurrentUser();
        Location location = user == null ? null : user.getLocation();
        Hurricane storm = storms.stream().filter(value -> location != null && value.getLocation() != null
                && value.getLocation().getZipCode() == location.getZipCode()).findFirst().orElse(storms.get(0));
        stormHeroHeading.setText(storm.getName());
        stormDataSummary.setText("Category " + storm.getCategory() + " · Recorded wind speed: " + storm.getWindSpeed());
        stormDataLocation.setText(BackendDisplay.address(storm.getLocation()));
    }
}
