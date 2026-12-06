package com.controllers;

import java.util.stream.Collectors;
import com.model.Location;
import com.model.ReliefRequest;
import com.model.Volunteer;
import com.model.VolunteerRequestService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.input.KeyCode;

/** Populates a reusable recommendation card while keeping layout in FXML. */
public class VolunteerRequestCardController {
    @FXML private Label rankLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label assistanceLabel;
    @FXML private Label locationLabel;
    @FXML private Label matchLabel;
    @FXML private Label detailsLabel;
    @FXML private Button acceptButton;
    @FXML private Button viewRouteButton;
    @FXML private VBox requestCard;

    public void show(ReliefRequest request, Volunteer volunteer, int rank, Runnable accept) {
        showDetails(request);
        rankLabel.setText("RECOMMENDED #" + rank + " · AWAITING ASSISTANCE");
        matchLabel.setText(VolunteerRequestService.proximityLabel(volunteer, request)
                + " · Your capabilities cover all requested assistance");
        acceptButton.setOnAction(event -> {
            acceptButton.setDisable(true);
            accept.run();
        });
    }

    public void showAccepted(ReliefRequest request, Runnable openRoute) {
        showDetails(request);
        String status = switch (request.getStatus()) {
            case IN_PROGRESS -> "In progress";
            case COMPLETED -> "Completed";
            case AWAITING_ASSISTANCE -> "Assigned";
        };
        rankLabel.setText("ACCEPTED BY YOU · " + status.toUpperCase(java.util.Locale.ROOT));
        matchLabel.setText("Assigned to you · " + status);
        acceptButton.setVisible(false);
        acceptButton.setManaged(false);
        acceptButton.setDisable(true);
        acceptButton.setOnAction(null);
        viewRouteButton.setVisible(true);
        viewRouteButton.setManaged(true);
        viewRouteButton.setOnAction(event -> openRoute.run());
        requestCard.getStyleClass().add("clickable-card");
        requestCard.setFocusTraversable(true);
        requestCard.setAccessibleText("Accepted request: " + request.getDescription() + ". Open map and route.");
        requestCard.setOnMouseClicked(event -> {
            if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                javafx.scene.Node target = event.getTarget() instanceof javafx.scene.Node node ? node : null;
                while (target != null && target != requestCard) {
                    if (target instanceof Button) return;
                    target = target.getParent();
                }
                openRoute.run();
                event.consume();
            }
        });
        requestCard.setOnKeyPressed(event -> {
            if (event.getTarget() == requestCard && (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE)) {
                openRoute.run();
                event.consume();
            }
        });
    }

    private void showDetails(ReliefRequest request) {
        descriptionLabel.setText(request.getDescription() == null || request.getDescription().isBlank()
                ? "Community assistance requested" : request.getDescription());
        assistanceLabel.setText(request.getAssistanceTypes().isEmpty() ? "General assistance"
                : request.getAssistanceTypes().stream().map(type -> switch (type) {
                    case MEDICAL -> "Medical";
                    case TRANSPORTAION -> "Transportation";
                    case DEBRIS_REMOVAL -> "Debris removal";
                    case VETERINARY -> "Veterinary";
                }).collect(Collectors.joining(" · ")));
        Location location = request.getLocation();
        locationLabel.setText(location == null ? "Location unavailable"
                : java.util.stream.Stream.of(location.getStreet(), location.getCity(), location.getState(),
                        location.getZipCode() > 0 ? String.format("%05d", location.getZipCode()) : null)
                        .filter(part -> part != null && !part.isBlank()).collect(Collectors.joining(", ")));
        detailsLabel.setText("Request " + request.getId() + "\nHazards: "
                + (request.getHazards().isEmpty() ? "None listed" : request.getHazards().toString())
                + " · Contact: " + (request.getPhoneNumber() == null ? "Not provided" : request.getPhoneNumber()));
    }
}
