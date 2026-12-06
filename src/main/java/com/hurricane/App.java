package com.hurricane;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import com.controllers.AppShellController;
import com.controllers.AcceptedRequestMapController;
import com.controllers.FindShelterController;
import com.model.UserSystem;
import com.model.VolunteerRequestRoute;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * JavaFX App
 */
public class App extends Application {

    private static Scene scene;
    private static ScrollPane viewport;
    private static Parent shell;
    private static AppShellController shellController;
    private static AcceptedRequestMapController activeRequestMap;
    private static FindShelterController activeShelterPage;

    /**
     * Starts the application with a view sized to the available screen space.
     *
     * @param stage the main application window
     * @throws IOException if the FXML file cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        setRoot("overview");

        Rectangle2D available = Screen.getPrimary().getVisualBounds();
        double width = Math.min(shell.prefWidth(-1), available.getWidth());
        double height = Math.min(shell.prefHeight(width), available.getHeight());
        scene = new Scene(shell, width, height);
        scene.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
        stage.setTitle("Hurricane Relief");
        stage.setMinWidth(Math.min(960, width));
        stage.setMinHeight(Math.min(640, height));
        stage.setScene(scene);
        stage.show();
        // Stage dimensions include the title bar; Scene dimensions do not.
        stage.setWidth(Math.min(stage.getWidth(), available.getWidth()));
        stage.setHeight(Math.min(stage.getHeight(), available.getHeight()));
        stage.centerOnScreen();
    }

    /**
     * Changes the current screen using an FXML file.
     *
     * @param fxml the name of the FXML file
     * @throws IOException if the file cannot be loaded
     */
    public static void setRoot(String fxml) throws IOException {
        if (("volunteer-requests".equals(fxml) || "accepted-request-map".equals(fxml))
                && !(com.model.UserSystem.getInstance().getCurrentUser() instanceof com.model.Volunteer)) {
            fxml = com.model.UserSystem.getInstance().getCurrentUser() == null ? "login" : "overview";
        }
        FXMLLoader loader = createLoader(fxml);
        Parent view = loader.load();
        displayPage(view, fxml);
        if (loader.getController() instanceof FindShelterController shelters) activeShelterPage = shelters;
    }

    public static void showAcceptedRequestMap(java.util.UUID requestId) throws IOException {
        VolunteerRequestRoute route = UserSystem.getInstance().getAcceptedVolunteerRoute(requestId);
        FXMLLoader loader = createLoader("accepted-request-map");
        Parent view = loader.load();
        AcceptedRequestMapController controller = loader.getController();
        displayPage(view, "accepted-request-map");
        activeRequestMap = controller;
        controller.showRoute(route);
    }

    private static void displayPage(Parent view, String fxml) throws IOException {
        if (activeShelterPage != null) {
            activeShelterPage.dispose();
            activeShelterPage = null;
        }
        if (activeRequestMap != null) {
            activeRequestMap.dispose();
            activeRequestMap = null;
        }
        if (shell == null) {
            FXMLLoader loader = createLoader("app-shell");
            shell = loader.load();
            shellController = loader.getController();
            viewport = shellController.getPageViewport();
        }
        installView(view);
        shellController.updatePage(fxml);
        viewport.setVvalue(0);
    }

    private static void installView(Parent view) {
        if (view instanceof AnchorPane) {
            viewport.setFitToHeight(false);
            viewport.setContent(new ScaledView(view));
        } else {
            if (view instanceof Region region) region.setMinWidth(0);
            viewport.setFitToHeight(view instanceof BorderPane);
            viewport.setContent(view);
        }
    }

    /**
     * Loads an FXML file for the application.
     *
     * @param fxml the name of the FXML file
     * @return the loaded screen
     * @throws IOException if the file cannot be loaded
     */
    private static Parent loadFXML(String fxml) throws IOException {
        return createLoader(fxml).load();
    }

    private static FXMLLoader createLoader(String fxml) throws IOException {
        URL resource = App.class.getResource("/com/hurricane/FXMLFiles/" + fxml + ".fxml");
        if (resource == null) {
            throw new IOException("FXML resource not found: " + fxml + ".fxml");
        }
        return new FXMLLoader(resource);
    }

    /**
     * Launches the JavaFX application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        launch(args);
    }

}
