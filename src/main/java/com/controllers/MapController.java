package com.controllers;

import java.util.ArrayList;
import com.location.*;
import javafx.animation.PauseTransition;
import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import org.json.simple.JSONValue;

public class MapController {

    @FXML
    private WebView webView;
    @FXML
    private Label closestShelterLabel;
    @FXML private Label mapTitle;
    private MapLocation[] locationsToShow;
    private ArrayList<Coordinates> routePointsToShow;
    private String dataStatus = "Map ready";
    private Task<DrivingRoute> routeTask;
    private PauseTransition mapPause;
    private long routeGeneration;
    private boolean disposed;
    private Coordinates mapCenter;

    @FXML
    private void initialize() {
        webView.getEngine().getLoadWorker().stateProperty().addListener(
                (observable, oldState, newState) -> {
                    if (newState == Worker.State.SUCCEEDED) {
                        if (disposed) return;
                        if (mapPause != null) mapPause.stop();
                        PauseTransition pause =
                                new PauseTransition(Duration.millis(250));
                        mapPause = pause;

                        pause.setOnFinished(event -> {
                            if (disposed) return;
                            boolean available = Boolean.TRUE.equals(webView.getEngine().executeScript(
                                    "typeof createMap === 'function' && typeof L !== 'undefined'"));
                            if (!available) {
                                closestShelterLabel.setText("Map unavailable. Check your internet connection.");
                                return;
                            }
                            webView.getEngine().executeScript("createMap();");
                            if (mapCenter != null) {
                                webView.getEngine().executeScript("map.setView([" + mapCenter.getLatitude()
                                        + "," + mapCenter.getLongitude() + "], 10);");
                            }
                            showLocationsOnMap();
                            drawRouteOnMap();
                            closestShelterLabel.setText(dataStatus);
                        });

                        pause.play();
                    } else if (newState == Worker.State.FAILED) {
                        closestShelterLabel.setText("Map could not load. Check your internet connection.");
                    }
                }
        );
        loadMapPage();
    }

    /**
     * Shows a single address on the map
     * @param address The address to show
     */
    public void showAddressOnMap(Address address) {
        showAddressesOnMap(new Address[]{address});
    }

    /**
     * Shows an array of addresses on points on a map
     * @param addresses The array of addresses to show
     */
    public void showAddressesOnMap(Address[] addresses) {
        if (addresses == null || addresses.length == 0) {
            throw new IllegalArgumentException(
                    "You must provide at least one address."
            );
        }

        Task<MapLocation[]> task = new Task<>() {
            @Override
            protected MapLocation[] call() throws Exception {
                MapLocation[] locations = new MapLocation[addresses.length];

                for (int i = 0; i < addresses.length; i++) {
                    Coordinates coordinates = MapTools.getInstance()
                            .getCoordinates(addresses[i]);

                    locations[i] = new MapLocation(
                            addresses[i],
                            coordinates
                    );
                }

                return locations;
            }
        };

        task.setOnSucceeded(event -> {
            locationsToShow = task.getValue();
            routePointsToShow = null;
            loadMapPage();
        });

        task.setOnFailed(event -> {
            closestShelterLabel.setText("Address lookup failed. Check MAP_API_KEY, your connection, and the address.");
        });

        Thread backgroundThread = new Thread(task);
        backgroundThread.setDaemon(true);
        backgroundThread.start();
    }

    private void loadMapPage() {
        webView.getEngine().load(mapPageUrl());
    }

    protected String mapPageUrl() {
        return MapController.class
                .getResource("/com/hurricane/map.html")
                .toExternalForm();
    }

    public void setMapTitle(String title) {
        mapTitle.setText(title);
    }

    /** Displays pre-geocoded markers without making another set of API requests. */
    public void showMapLocations(MapLocation[] locations, Coordinates center, String status) {
        if (routeTask != null) routeTask.cancel();
        routeGeneration++;
        disposed = false;
        mapCenter = center;
        locationsToShow = locations;
        routePointsToShow = null;
        dataStatus = status;
        closestShelterLabel.setText(status);
        loadMapPage();
    }

    public void dispose() {
        disposed = true;
        routeGeneration++;
        if (routeTask != null) routeTask.cancel();
        if (mapPause != null) mapPause.stop();
        webView.getEngine().getLoadWorker().cancel();
        webView.getEngine().load(null);
    }

    private void showLocationsOnMap() {
        if (locationsToShow == null) {
            return;
        }

        StringBuilder javascript = new StringBuilder(
                "window.showLocations(["
        );

        for (int i = 0; i < locationsToShow.length; i++) {
            MapLocation location = locationsToShow[i];

            double latitude = location.getCoordinates().getLatitude();
            double longitude = location.getCoordinates().getLongitude();
            String address = location.getDisplayName();

            javascript.append("{")
                    .append("latitude: ")
                    .append(latitude)
                    .append(", longitude: ")
                    .append(longitude)
                    .append(", address: ")
                    .append(makeJavaScriptString(address))
                    .append("}");

            if (i < locationsToShow.length - 1) {
                javascript.append(",");
            }
        }

        javascript.append("]);");

        webView.getEngine().executeScript(javascript.toString());
    }

    private String makeJavaScriptString(String text) {
        return JSONValue.toJSONString(text);
    }

    /**
     * Shows a route line on map from one address to another
     * @param startingAddress The address the route starts from
     * @param endingAddress The address the route ends on
     */
    public void showRouteOnMap(Address startingAddress, Address endingAddress) {
        if (routeTask != null) routeTask.cancel();
        long generation = ++routeGeneration;
        disposed = false;
        mapCenter = null;
        locationsToShow = null;
        routePointsToShow = null;
        dataStatus = "Calculating driving route…";
        closestShelterLabel.setText(dataStatus);
        loadMapPage();
        Task<DrivingRoute> task = new Task<>() {
            @Override
            protected DrivingRoute call() throws Exception {
                DrivingRoute route = lookupRoute(startingAddress, endingAddress);
                if (route == null || route.getRoutePoints() == null || route.getRoutePoints().size() < 2) {
                    throw new java.io.IOException("No driving route was returned.");
                }
                return route;
            }
        };

        task.setOnSucceeded(event -> {
            if (disposed || generation != routeGeneration) return;
            DrivingRoute route = task.getValue();

            locationsToShow = new MapLocation[]{
                    route.getStartingLocation(),
                    route.getEndingLocation()
            };

            routePointsToShow = route.getRoutePoints();
            dataStatus = "Driving route ready · Start: your saved location · Destination: victim location";

            loadMapPage();
        });

        task.setOnFailed(event -> {
            if (disposed || generation != routeGeneration) return;
            dataStatus = task.getException() instanceof IllegalStateException
                    ? "Driving routes require MAP_API_KEY. Configure it and restart the app."
                    : "Route lookup failed. Check your connection and the saved addresses, then retry.";
            closestShelterLabel.setText(dataStatus);
        });

        routeTask = task;
        Thread backgroundThread = new Thread(task);
        backgroundThread.setDaemon(true);
        backgroundThread.start();
    }

    protected DrivingRoute lookupRoute(Address start, Address destination) throws Exception {
        return MapTools.getInstance().getDrivingRoute(start, destination);
    }

    private void drawRouteOnMap() {
        if (routePointsToShow == null) {
            return;
        }

        StringBuilder javascript = new StringBuilder(
                "window.showRoute(["
        );

        for (int i = 0; i < routePointsToShow.size(); i++) {
            Coordinates point = routePointsToShow.get(i);

            javascript.append("[")
                    .append(point.getLatitude())
                    .append(",")
                    .append(point.getLongitude())
                    .append("]");

            if (i < routePointsToShow.size() - 1) {
                javascript.append(",");
            }
        }

        javascript.append("]);");

        webView.getEngine().executeScript(javascript.toString());
    }
}
