package com.controllers;

import java.io.IOException;
import java.util.List;
import com.model.ReliefRequest;
import com.model.UserSystem;
import com.model.Volunteer;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Displays only suitable open requests for the currently signed-in volunteer. */
public class VolunteerRequestsController extends NavigationController {
    @FXML private VBox volunteerContent;
    @FXML private VBox requestCards;
    @FXML private Label feedback;
    @FXML private Label volunteerSummary;
    @FXML private Label recommendationCount;
    @FXML private VBox acceptedCards;
    @FXML private Label acceptedCount;

    @Override
    @FXML
    protected void initialize() {
        super.initialize();
        refreshRequests();
    }

    @FXML
    private void refreshRequests() {
        requestCards.getChildren().clear();
        acceptedCards.getChildren().clear();
        if (!(UserSystem.getInstance().getCurrentUser() instanceof Volunteer volunteer)) {
            volunteerContent.setVisible(false);
            volunteerContent.setManaged(false);
            showFeedback("Sign in with a volunteer account to view and accept requests.");
            return;
        }
        volunteerSummary.setText("Helping as " + volunteer.getFirstName()
                + " · Based on your location, tools, vehicles, and certifications");
        try {
            List<ReliefRequest> recommendations = UserSystem.getInstance().getVolunteerRecommendations();
            List<ReliefRequest> accepted = UserSystem.getInstance().getAcceptedVolunteerRequests();
            acceptedCount.setText(accepted.size() + " accepted request" + (accepted.size() == 1 ? "" : "s"));
            for (ReliefRequest request : accepted) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(
                        "/com/hurricane/FXMLFiles/volunteer-request-card.fxml"));
                VBox card = loader.load();
                VolunteerRequestCardController controller = loader.getController();
                controller.showAccepted(request, () -> openRoute(request));
                acceptedCards.getChildren().add(card);
            }
            if (accepted.isEmpty()) {
                Label empty = new Label("You haven’t accepted any requests yet. Choose a recommendation below to get started.");
                empty.setWrapText(true);
                empty.getStyleClass().add("muted");
                acceptedCards.getChildren().add(empty);
            }
            recommendationCount.setText(recommendations.size() + " recommended request"
                    + (recommendations.size() == 1 ? "" : "s"));
            int rank = 1;
            for (ReliefRequest request : recommendations) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource(
                        "/com/hurricane/FXMLFiles/volunteer-request-card.fxml"));
                VBox card = loader.load();
                VolunteerRequestCardController controller = loader.getController();
                controller.show(request, volunteer, rank++, () -> accept(request));
                requestCards.getChildren().add(card);
            }
            if (recommendations.isEmpty()) {
                Label empty = new Label("No matching requests right now. Check back as new requests arrive.");
                empty.setWrapText(true);
                empty.getStyleClass().add("heading");
                requestCards.getChildren().add(empty);
            }
        } catch (IOException e) {
            requestCards.getChildren().clear();
            acceptedCards.getChildren().clear();
            acceptedCount.setText("Accepted requests unavailable");
            recommendationCount.setText("Recommendations unavailable");
            showFeedback("Requests could not be loaded. Use Refresh to try again.");
        }
    }

    private void showFeedback(String message) {
        feedback.setText(message);
        feedback.setVisible(true);
        feedback.setManaged(true);
    }

    private void accept(ReliefRequest request) {
        try {
            UserSystem.getInstance().acceptVolunteerRequest(request.getId());
            showFeedback("Request accepted and assigned to you. Its status is now In progress.");
            refreshRequests();
        } catch (SecurityException | IllegalStateException e) {
            refreshRequests();
            showFeedback(e.getMessage());
        } catch (IOException e) {
            refreshRequests();
            showFeedback("Acceptance could not be saved. Refresh the list before trying again.");
        }
    }

    private void openRoute(ReliefRequest request) {
        try {
            com.hurricane.App.showAcceptedRequestMap(request.getId());
        } catch (IOException e) {
            showFeedback("The request map could not be opened. Refresh and try again.");
        } catch (SecurityException | IllegalStateException e) {
            showFeedback(e.getMessage());
        }
    }
}
