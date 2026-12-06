package com.controllers;

import java.io.IOException;
import java.util.UUID;
import com.model.UserSystem;
import com.model.VolunteerRequestRoute;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;

/** Displays routes only for a request assigned to the current volunteer. */
public class AcceptedRequestMapController extends NavigationController {
    @FXML private Label requestDescription;
    @FXML private Label originLabel;
    @FXML private Label destinationLabel;
    @FXML private Label routeNote;
    @FXML private Button refreshRouteButton;
    @FXML private BorderPane routeContent;
    @FXML private MapController routeMapController;
    private UUID requestId;

    public void showRoute(VolunteerRequestRoute route) {
        requestId = route.request().getId();
        requestDescription.setText(route.request().getDescription());
        originLabel.setText("From your saved location: " + route.startingAddress());
        destinationLabel.setText("Victim location: " + route.destinationAddress());
        routeNote.setText(route.approximate()
                ? "Approximate route: street addresses are missing, so routing uses the saved location areas."
                : "Driving route from your saved location to the victim’s address.");
        routeContent.setVisible(true);
        routeContent.setManaged(true);
        refreshRouteButton.setDisable(false);
        routeMapController.setMapTitle("Request map");
        routeMapController.showRouteOnMap(route.startingAddress(), route.destinationAddress());
    }

    @FXML
    private void refreshRoute() {
        if (requestId == null) return;
        try {
            showRoute(UserSystem.getInstance().getAcceptedVolunteerRoute(requestId));
        } catch (IOException | SecurityException | IllegalStateException e) {
            routeMapController.dispose();
            routeContent.setVisible(false);
            routeContent.setManaged(false);
            requestDescription.setText("Request route unavailable");
            originLabel.setText("");
            destinationLabel.setText("");
            routeNote.setText(e instanceof IOException ? "Request details could not be loaded. Try again." : e.getMessage());
        }
    }

    public void dispose() {
        routeMapController.dispose();
    }
}
