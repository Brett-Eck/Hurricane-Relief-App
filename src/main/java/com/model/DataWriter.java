package com.model;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;


/**
 * Handles saving users, shelters, relief requests, and hurricanes
 * to the application's JSON files.
 */
public class DataWriter {
    /**
     * Runs the methods to save the application's data.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        DataWriter dataWriter = new DataWriter();
        dataWriter.saveUsers();
        dataWriter.saveShelters(ShelterList.getInstance().getShelters());
        dataWriter.saveReliefRequests(ReliefRequestList.getInstance().getReliefRequests());
        dataWriter.saveHurricanes(HurricaneList.getInstance().getHurricanes());
    }

    /**
     * Saves the current users to the users JSON file.
     *
     * @return true if saved successfully, false otherwise
     */
    public boolean saveUsers() {
        try {
            var path = Paths.get("json/users.json");
            JSONArray jsonUsers = new JSONArray();

            if (Files.exists(path) && Files.size(path) > 0) {
                jsonUsers = (JSONArray) new JSONParser().parse(Files.readString(path));
            }

            for (User user : UserList.getInstance().getUsers()) {
                jsonUsers.add(getUserJSON(user));
            }

            try (FileWriter file = new FileWriter(path.toFile())) {
                file.write(jsonUsers.toJSONString());
            }
            return true;
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean saveUser(User user) {
        var path = DataConstants.resolveJsonFile("users.json").toPath();
        try {
            Files.createDirectories(path.getParent());
            JSONArray jsonUsers = new JSONArray();
            if (Files.exists(path) && Files.size(path) > 0) {
                jsonUsers = (JSONArray) new JSONParser().parse(Files.readString(path));
            }
            jsonUsers.add(getUserJSON(user));
            try (FileWriter file = new FileWriter(path.toFile())) {
                file.write(jsonUsers.toJSONString());
            }
            return true;
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Saves shelter information to the shelters JSON file.
     *
     * @param shelters the shelters to save
     * @return true if saved successfully, false otherwise
     */
    public boolean saveShelters(ArrayList<Shelter> shelters) {
        try {
            var path = Paths.get("json/shelters.json");
            JSONArray jsonShelters = new JSONArray();

            if (Files.exists(path) && Files.size(path) > 0) {
                jsonShelters = (JSONArray) new JSONParser().parse(Files.readString(path));
            }

            for (Shelter shelter : shelters) {
                jsonShelters.add(getShelterJSON(shelter));
            }

            try (FileWriter file = new FileWriter(path.toFile())) {
                file.write(jsonShelters.toJSONString());
            }
            return true;
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Saves relief requests to the relief requests JSON file.
     *
     * @param reliefRequests the relief requests to save
     * @return true if saved successfully, false otherwise
     */
    public boolean saveReliefRequests(ArrayList<ReliefRequest> reliefRequests) {
        try {
            saveReliefRequests(DataConstants.resolveJsonFile("reliefRequests.json").toPath(), reliefRequests);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Saves by request ID, preserving other records and replacing the file atomically. */
    @SuppressWarnings("unchecked")
    public void saveReliefRequests(java.nio.file.Path file, java.util.List<ReliefRequest> requests) throws IOException {
        synchronized (DataWriter.class) {
            JSONObject root = new JSONObject();
            JSONArray entries = new JSONArray();
            if (Files.exists(file)) {
                try {
                    Object parsed = new JSONParser().parse(Files.readString(file));
                    if (!(parsed instanceof JSONObject object) || !(object.get("reliefRequests") instanceof JSONArray array)) {
                        throw new IOException("Invalid relief request file structure.");
                    }
                    root = object;
                    entries = array;
                    for (Object entry : entries) if (!(entry instanceof JSONObject)) throw new IOException("Invalid request record.");
                } catch (ParseException e) {
                    throw new IOException("Relief requests could not be read; the file was left unchanged.", e);
                }
            }
            for (ReliefRequest request : requests) {
                JSONObject saved = getReliefRequestJSON(request);
                JSONObject existing = null;
                for (Object entry : entries) {
                    JSONObject candidate = (JSONObject) entry;
                    if (request.getId().toString().equals(candidate.get("id"))) { existing = candidate; break; }
                }
                if (existing == null) entries.add(saved);
                else existing.putAll(saved);
            }
            root.put("reliefRequests", entries);
            java.nio.file.Path target = file.toAbsolutePath();
            Files.createDirectories(target.getParent());
            java.nio.file.Path temporary = Files.createTempFile(target.getParent(), ".relief-save-", ".json");
            try {
                Files.writeString(temporary, root.toJSONString());
                Files.move(temporary, target, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }
    /**
     * Saves hurricane information to the hurricanes JSON file.
     *
     * @param hurricanes the hurricanes to save
     * @return true if saved successfully, false otherwise
     */
    public boolean saveHurricanes(ArrayList<Hurricane> hurricanes) {
        try {
            var path = Paths.get("json/hurricanes.json");
            JSONArray jsonHurricanes = new JSONArray();

            if (Files.exists(path) && Files.size(path) > 0) {
                jsonHurricanes = (JSONArray) new JSONParser().parse(Files.readString(path));
            }

            for (Hurricane hurricane : hurricanes) {
                jsonHurricanes.add(getHurricaneJSON(hurricane));
            }

            try (FileWriter file = new FileWriter(path.toFile())) {
                file.write(jsonHurricanes.toJSONString());
            }
            return true;
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Converts shelter information into a JSON object.
     *
     * @param shelter the shelter to convert
     * @return the shelter as a JSON object
     */
    public static JSONObject getShelterJSON(Shelter shelter) {
        JSONObject jsonShelter = new JSONObject();
        jsonShelter.put("id", shelter.getId().toString());
        jsonShelter.put("name", shelter.getShelterName());
        jsonShelter.put("zipCode", shelter.getLocation().getZipCode());
        jsonShelter.put("capacity", shelter.getCapacity());
        return jsonShelter;
    }

    /**
     * Converts relief request information into a JSON object.
     *
     * @param reliefRequest the relief request to convert
     * @return the relief request as a JSON object
     */
    @SuppressWarnings("unchecked")
    public static JSONObject getReliefRequestJSON(ReliefRequest request) {
        JSONObject value = new JSONObject();
        value.put("id", request.getId().toString());
        value.put("userName", request.getUserName());
        value.put("title", request.getTitle());
        value.put("description", request.getDescription());
        value.put("phoneNumber", request.getPhoneNumber());
        value.put("status", request.getStatus().name());
        value.put("accepted", request.isAccepted());
        value.put("assignedVolunteerUsername", request.getAssignedVolunteerUsername());
        value.put("photo", request.getPhoto());
        value.put("peopleCount", request.getPeopleCount());
        value.put("petsCount", request.getPetsCount());
        value.put("supportNeeds", request.getSupportNeeds());
        Location location = request.getLocation();
        JSONObject place = null;
        if (location != null) {
            place = new JSONObject();
            place.put("street", location.getStreet()); place.put("city", location.getCity());
            place.put("state", location.getState()); place.put("zipCode", location.getZipCode());
        }
        value.put("location", place);
        JSONArray hazards = new JSONArray(), assistance = new JSONArray(), victims = new JSONArray();
        for (Hazard hazard : request.getHazards()) hazards.add(hazard.name());
        for (AssistanceType type : request.getAssistanceTypes()) assistance.add(type.name());
        for (Victim victim : request.getVictims()) {
            JSONObject person = new JSONObject();
            person.put("firstName", victim.getFirstName()); person.put("age", victim.getAge());
            person.put("victimStatus", victim.getVictimStatus().name());
            victims.add(person);
        }
        value.put("hazards", hazards); value.put("assistanceTypeNeeded", assistance); value.put("victims", victims);
        return value;
    }

    /**
     * Converts hurricane information into a JSON object.
     *
     * @param hurricane the hurricane to convert
     * @return the hurricane as a JSON object
     */
    public static JSONObject getHurricaneJSON(Hurricane hurricane) {
        JSONObject jsonHurricane = new JSONObject();
        jsonHurricane.put("id", hurricane.getId().toString());
        jsonHurricane.put("name", hurricane.getName());
        jsonHurricane.put("category", hurricane.getCategory());
        jsonHurricane.put("location", hurricane.getLocation().toString());
        return jsonHurricane;
    }

    /**
     * Converts user information into a JSON object.
     *
     * @param user the user to convert
     * @return the user as a JSON object
     */
    public static JSONObject getUserJSON(User user) {
        JSONObject jsonUser = new JSONObject();
        jsonUser.put("type", user instanceof Volunteer ? "Volunteer" : "User");
        jsonUser.put("id", user.getId().toString());
        jsonUser.put("firstName", user.getFirstName());
        jsonUser.put("lastName", user.getLastName());
        jsonUser.put("birthDate", user.getBirthDate().toString());
        jsonUser.put("email", user.getEmail());
        jsonUser.put("password", user.getPassword());
        jsonUser.put("userName", user.getUsername());
        Location location = user.getLocation();
        if (location != null) {
            JSONObject jsonLocation = new JSONObject();
            jsonLocation.put("street", location.getStreet());
            jsonLocation.put("city", location.getCity());
            jsonLocation.put("state", location.getState());
            jsonLocation.put("zipCode", location.getZipCode());
            jsonUser.put("location", jsonLocation);
        } else {
            jsonUser.put("zipCode", 0);
        }
        if (user instanceof Volunteer volunteer) {
            JSONArray vehicles = new JSONArray();
            for (Vehicle vehicle : volunteer.getVehicles()) {
                vehicles.add(vehicle.name());
            }
            jsonUser.put("vehicles", vehicles);
        }
        return jsonUser;
    }
}
