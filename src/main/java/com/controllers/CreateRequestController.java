package com.controllers;

import com.model.*;
import com.hurricane.App;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

/** Loads profile values and saves submissions from the existing request form. */
public class CreateRequestController extends NavigationController {
    @FXML private TextField requestTitleField, peopleCountField, petsCountField;
    @FXML private TextArea situationTextArea, accessibilityTextArea;
    @FXML private Button submitRequestButton;
    @FXML private Label submissionMessage;
    private boolean submitted;
    @FXML private ComboBox<Hazard> hazardComboBox;
    @FXML private ComboBox<AssistanceType> assistanceComboBox;
    @FXML private ComboBox<String> stateComboBox;
    @FXML private TextField streetAddressField, cityField, zipCodeField, phoneNumberField;

    @Override @FXML protected void initialize() {
        super.initialize();
        submissionMessage.setText("Your request will be saved.");
        stateComboBox.getItems().setAll(List.of(("AL AK AZ AR CA CO CT DE DC FL GA HI ID IL IN IA KS KY LA ME MD MA MI MN MS MO MT NE NV NH NJ NM NY NC ND OH OK OR PA RI SC SD TN TX UT VT VA WA WV WI WY PR VI GU AS MP").split(" ")));
        hazardComboBox.getItems().setAll(Hazard.values());
        assistanceComboBox.getItems().setAll(AssistanceType.values());
        streetAddressField.clear(); cityField.clear(); zipCodeField.clear(); phoneNumberField.clear();
        User user = UserSystem.getInstance().getCurrentUser();
        Location location = user == null ? null : user.getLocation();
        if (location == null) return;
        streetAddressField.setText(location.getStreet()); cityField.setText(location.getCity());
        if (location.getState() != null && !location.getState().isBlank()) {
            if (!stateComboBox.getItems().contains(location.getState())) stateComboBox.getItems().add(location.getState());
            stateComboBox.setValue(location.getState());
        }
        if (location.getZipCode() > 0) zipCodeField.setText(String.format(java.util.Locale.ROOT, "%05d", location.getZipCode()));
    }

    @FXML
    private void submitRequest() {
        if (submitted) return;
        UserSystem backend = UserSystem.getInstance();
        User user = backend.getCurrentUser();
        if (user == null) { submissionMessage.setText("Log in before submitting."); return; }
        String title = requestTitleField.getText().trim();
        String description = situationTextArea.getText().trim();
        String street = streetAddressField.getText().trim(), city = cityField.getText().trim();
        String state = stateComboBox.getValue(), zip = zipCodeField.getText().trim();
        String phone = phoneNumberField.getText().trim();
        if (title.isEmpty()) { submissionMessage.setText("Enter a request title."); return; }
        if (description.isEmpty()) { submissionMessage.setText("Describe the help needed."); return; }
        if (hazardComboBox.getValue() == null || assistanceComboBox.getValue() == null) {
            submissionMessage.setText("Select hazard and assistance."); return;
        }
        if (street.isEmpty()) {
            submissionMessage.setText("Enter a street address."); streetAddressField.requestFocus(); return;
        }
        if (city.isEmpty()) {
            submissionMessage.setText("Enter a city."); cityField.requestFocus(); return;
        }
        if (state == null || state.isBlank()) {
            submissionMessage.setText("Select a state from the list."); stateComboBox.requestFocus(); return;
        }
        if (!zip.matches("[0-9]{5}") || zip.equals("00000")) {
            submissionMessage.setText("Enter a valid 5-digit ZIP code."); return;
        }
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() < 7 || digits.length() > 15) {
            submissionMessage.setText("Enter a valid phone number."); return;
        }
        int people, pets;
        try {
            people = Integer.parseInt(peopleCountField.getText().trim());
            pets = Integer.parseInt(petsCountField.getText().trim());
            if (people < 1 || pets < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            submissionMessage.setText("Check the people/pet counts."); return;
        }
        ReliefRequest request = backend.createReliefRequest(user.getUsername(), new ArrayList<>(),
                new ArrayList<>(List.of(hazardComboBox.getValue())), null,
                new ArrayList<>(List.of(assistanceComboBox.getValue())), Status.AWAITING_ASSISTANCE,
                description, phone, UUID.randomUUID(), new Location(street, city, state, Integer.parseInt(zip)));
        request.setTitle(title); request.setPeopleCount(people); request.setPetsCount(pets);
        request.setSupportNeeds(accessibilityTextArea.getText().trim());
        submitRequestButton.setDisable(true);
        try {
            backend.submitReliefRequest(request);
            submitted = true;
            submissionMessage.setText("Request saved.");
            App.setRoot("relief-request");
        } catch (UncheckedIOException e) {
            submissionMessage.setText("Could not save. Try again.");
        } catch (IOException e) {
            submissionMessage.setText("Saved. Reopen Relief Requests.");
        } finally {
            submitRequestButton.setDisable(submitted);
        }
    }

}
