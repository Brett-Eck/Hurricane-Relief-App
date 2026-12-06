package com.controllers;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.model.Location;
import com.model.User;
import com.model.UserSystem;
import com.model.Volunteer;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;

/** One navigation bar and header, retained while the page content changes. */
public class AppShellController extends NavigationController {
    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active");
    @FXML private Button navOverview;
    @FXML private Button navReliefRequests;
    @FXML private Button navFindShelter;
    @FXML private Button navStormUpdates;
    @FXML private Label headerTitle;
    @FXML private Label headerLocation;
    @FXML private Label headerIdentity;
    @FXML private ScrollPane pageViewport;

    public ScrollPane getPageViewport() {
        return pageViewport;
    }

    public void updatePage(String page) {
        super.initialize();
        headerTitle.setText(switch (page) {
            case "overview" -> "Overview";
            case "relief-request" -> "Relief Requests";
            case "create-request" -> "Create request";
            case "find-shelter" -> "Find Shelter";
            case "map_view" -> "Shelter map";
            case "storm-updates" -> "Storm Updates";
            case "volunteer-requests" -> "Volunteer requests";
            case "accepted-request-map" -> "Request route";
            case "login" -> "Log in";
            case "signup" -> "Create account";
            default -> "Harbor Relief";
        });
        String selectedPage = switch (page) {
            case "create-request" -> "relief-request";
            case "map_view" -> "find-shelter";
            case "accepted-request-map" -> "volunteer-requests";
            default -> page;
        };
        Map<Button, String> routes = Map.of(navOverview, "overview", navReliefRequests, "relief-request",
                navFindShelter, "find-shelter", navStormUpdates, "storm-updates",
                navVolunteerRequests, "volunteer-requests");
        routes.forEach((button, route) -> {
            boolean selected = route.equals(selectedPage);
            button.pseudoClassStateChanged(ACTIVE, selected);
            button.setAccessibleText(button.getText() + (selected ? ", current page" : ""));
        });
        User user = UserSystem.getInstance().getCurrentUser();
        headerIdentity.setText(user == null ? "Guest" : user.getFirstName()
                + (user instanceof Volunteer ? " · Volunteer" : ""));
        Location location = user == null ? null : user.getLocation();
        String area = location == null ? "" : Stream.of(location.getCity(), location.getState())
                .filter(part -> part != null && !part.isBlank()).collect(Collectors.joining(", "));
        headerLocation.setText(!area.isEmpty() ? area : location != null && location.getZipCode() > 0
                ? String.format("ZIP %05d", location.getZipCode()) : "Community support");
    }
}
