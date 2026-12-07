package com.model;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.json.simple.parser.ParseException;
import java.util.ArrayList;
import java.util.UUID;
import java.time.LocalDate;
import java.net.URI;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

/**
 * Loads users, shelters, relief requests, and hurricanes
 * from the application's JSON files.
 */
public class DataLoader extends DataConstants{

/**
 * Finds a JSON file in the project directory.
 *
 * @param fileName the name of the JSON file
 * @return the file location
 */
private static File getJsonFile(String fileName) {
    return DataConstants.resolveJsonFile(fileName);
}    
     
/**
 * Loads user accounts from the users JSON file.
 * Creates regular users or volunteers based on their type.
 *
 * @return the list of loaded users
 */
public ArrayList<User> getUsers() {
    ArrayList<User> users = new ArrayList<>();

    File file = getJsonFile("users.json");

    try (FileReader reader = new FileReader(file)) {
        JSONArray peopleJSON = (JSONArray) new JSONParser().parse(reader);

        for (Object entry : peopleJSON) {
            JSONObject personJSON = (JSONObject) entry;

            String type = (String) personJSON.get("type");
            String firstName = (String) personJSON.get("firstName");
            String lastName = (String) personJSON.get("lastName");
            String email = (String) personJSON.get("email");
            String password = (String) personJSON.get("password");
            String userName = (String) personJSON.get("userName");
            LocalDate birthDate = LocalDate.parse((String) personJSON.get("birthDate"));

            JSONObject locationJSON = (JSONObject) personJSON.get("location");
            Location location;

            if (locationJSON != null) {
                String street = (String) locationJSON.get("street");
                String city = (String) locationJSON.get("city");
                String state = (String) locationJSON.get("state");
                int zipCode = ((Number) locationJSON.get("zipCode")).intValue();

                location = new Location(street, city, state, zipCode);
            } else {
                int zipCode = ((Number) personJSON.get("zipCode")).intValue();
                location = new Location("", "", "", zipCode);
            }

            if ("Volunteer".equals(type)) {
                Volunteer volunteer = new Volunteer(firstName, lastName, birthDate,
                        email, password, userName, location);

                JSONArray toolsJSON = (JSONArray) personJSON.get("tools");
                if (toolsJSON != null) {
                    for (Object tool : toolsJSON) volunteer.addTool(Tools.valueOf((String) tool));
                }
                JSONArray certificationsJSON = (JSONArray) personJSON.get("certifications");
                if (certificationsJSON != null) {
                    for (Object certification : certificationsJSON) {
                        volunteer.addCertification(Certification.valueOf((String) certification));
                    }
                }

                JSONArray vehiclesJSON = (JSONArray) personJSON.get("vehicles");

                if (vehiclesJSON != null) {
                    for (Object vehicle : vehiclesJSON) {
                        volunteer.addVehicle(Vehicle.valueOf((String) vehicle));
                    }
                }

                users.add(volunteer);
            } else {
                users.add(new User(firstName, lastName, birthDate,
                        email, password, userName, location));
            }
        }

    } catch (Exception e) {
        e.printStackTrace();
    }

    return users;
}


    /**
     * Loads shelter information from the shelters JSON file.
     *
     * @return the list of loaded shelters
     */
    public ArrayList<Shelter> getShelters() {
        ArrayList<Shelter> shelters = new ArrayList<>();
        
        try {
            FileReader reader = new FileReader(getJsonFile("shelters.json"));
           JSONObject root = (JSONObject) new JSONParser().parse(reader);
            JSONArray sheltersJSON = (JSONArray) root.get("shelters");  

            for(int i = 0; i < sheltersJSON.size(); ++i) {
                JSONObject shelterJSON = (JSONObject)sheltersJSON.get(i);
                UUID id = UUID.fromString((String)shelterJSON.get("id"));
                String name = (String)shelterJSON.get("shelterName");
                JSONObject locationJSON = (JSONObject)shelterJSON.get("location");
                String street = (String)locationJSON.getOrDefault("street", "");
                String city = (String)locationJSON.getOrDefault("city", "");
                String state = (String)locationJSON.getOrDefault("state", "");      
                int zipCode = ((Long)locationJSON.get("zipCode")).intValue();
                int capacity = ((Long)shelterJSON.get("currentCapacity")).intValue();
                shelters.add(new Shelter(name, capacity, new Location(street, city, state, zipCode)));
            }
 
        } catch (Exception e) {
            e.printStackTrace();
        }
        return shelters;
    }

    /**
     * Loads relief requests from the relief requests JSON file.
     * Includes request details such as hazards and assistance types.
     *
     * @return the list of loaded relief requests
     */
    public ArrayList<ReliefRequest> getReliefRequests() {
        try {
            return loadReliefRequests();
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /** Reads the runtime request file, reporting failures instead of returning a partial list. */
    public ArrayList<ReliefRequest> loadReliefRequests() throws IOException {
        return loadReliefRequests(getJsonFile("reliefRequests.json").toPath());
    }

    /** Reads a request file without changing it. Useful for alternate data sources and tests. */
    public ArrayList<ReliefRequest> loadReliefRequests(Path file) throws IOException {
        ArrayList<ReliefRequest> reliefRequests = new ArrayList<>();
        
        try (var reader = Files.newBufferedReader(file)) {
            JSONObject root = (JSONObject) new JSONParser().parse(reader);
            JSONArray requestsJSON = (JSONArray) root.get("reliefRequests");
            if (requestsJSON == null) throw new IOException("Missing reliefRequests array");

            for(int i = 0; i < requestsJSON.size(); ++i) {
                JSONObject requestJSON = (JSONObject)requestsJSON.get(i);
                UUID id = UUID.fromString((String)requestJSON.get("id"));
                String username = (String)requestJSON.get("userName");
                ArrayList<Victim> victims = new ArrayList<>();
                JSONArray victimsJSON = (JSONArray) requestJSON.get("victims");
                if (victimsJSON != null) {
                    for (Object value : victimsJSON) {
                        JSONObject person = (JSONObject) value;
                        Number age = (Number) person.getOrDefault("age", 0L);
                        victims.add(new Victim((String) person.get("firstName"),
                                VictimStatus.valueOf((String) person.getOrDefault("victimStatus", "ALRIGHT")), age.intValue()));
                    }
                }
                ArrayList<Hazard> hazards = new ArrayList<>();
                JSONArray hazardsJSON = (JSONArray) requestJSON.get("hazards");

                if (hazardsJSON != null) {
                    for (Object value : hazardsJSON) {
                        hazards.add(Hazard.valueOf((String) value));
                    }
                }
                String photo = (String)requestJSON.get("photo") != null ? (String)requestJSON.get("photo") : null;
                
                ArrayList<AssistanceType> assistanceTypes = new ArrayList<>();
                JSONArray typesJSON = (JSONArray) requestJSON.get("assistanceTypeNeeded");

                if (typesJSON != null) {
                    for (Object value : typesJSON) {
                        String type = (String) value;

                        if (type.equals("TRANSPORTATION")) {
                            type = "TRANSPORTAION";
                        }

                        assistanceTypes.add(AssistanceType.valueOf(type));
                    }
                }

                Status status = Status.valueOf((String)requestJSON.get("status"));
                String description = (String)requestJSON.get("description");
                String phoneNumber = (String)requestJSON.get("phoneNumber");
                JSONObject locationJSON = (JSONObject)requestJSON.get("location");
                Location location = null;
                if (locationJSON != null) {
                    String street = (String) locationJSON.getOrDefault("street", "");
                    String city = (String) locationJSON.getOrDefault("city", "");
                    String state = (String) locationJSON.getOrDefault("state", "");
                    Number zip = (Number) locationJSON.get("zipCode");
                    location = new Location(street, city, state, zip == null ? 0 : zip.intValue());
                }
                

                ReliefRequest request = new ReliefRequest(username, victims, hazards, photo, assistanceTypes,
                        status, description, phoneNumber, id, location);
                request.setTitle((String) requestJSON.get("title"));
                request.setPeopleCount(((Number) requestJSON.getOrDefault("peopleCount", 1L)).intValue());
                request.setPetsCount(((Number) requestJSON.getOrDefault("petsCount", 0L)).intValue());
                request.setSupportNeeds((String) requestJSON.getOrDefault("supportNeeds", ""));
                request.setAccepted(Boolean.TRUE.equals(requestJSON.get("accepted")));
                request.setAssignedVolunteerUsername((String) requestJSON.get("assignedVolunteerUsername"));
                reliefRequests.add(request);
            }
 
        } catch (ParseException | RuntimeException e) {
            throw new IOException("Invalid relief request data in " + file, e);
        }
        return reliefRequests;
    }

    private static String getFileWritingPath(String PATH_NAME, String JUNIT_PATH_NAME) {
        try {
            if(isJUnitTest()) {
                URI url = DataWriter.class.getResource(JUNIT_PATH_NAME).toURI();
                return url.getPath();
            } else {
                return PATH_NAME;
            }
        } catch(Exception e){
            System.out.println("Difficulty getting resource path");
            return "";
        }
    }

    private static BufferedReader getReaderFromFile(String fileName, String jsonFileName) {
        try {
            if(isJUnitTest()) {
                InputStream inputStream = DataLoader.class.getResourceAsStream(jsonFileName);
                InputStreamReader inputStreamReader = new InputStreamReader(inputStream);
                return new BufferedReader(inputStreamReader);
            } else {
                FileReader reader = new FileReader(fileName);
                return new BufferedReader(reader);
            }
        } catch(Exception e){
            System.out.println("Difficulty reading");
            return null; //FIX THIS WHEN YOU CAN
        }
    }

    /**
     * Loads hurricane information from the hurricanes JSON file.
     *
     * @return the list of loaded hurricanes
     */
    public ArrayList<Hurricane> getHurricanes() {
    ArrayList<Hurricane> hurricanes = new ArrayList<>();

    try {
        FileReader reader = new FileReader(getJsonFile("hurricanes.json"));
        JSONObject root = (JSONObject)(new JSONParser()).parse(reader);
        JSONArray hurricanesJSON = (JSONArray)root.get("hurricanes");

        for(int i = 0; i < hurricanesJSON.size(); ++i) {
            JSONObject hurricaneJSON = (JSONObject)hurricanesJSON.get(i);
            String hurricaneName = (String)hurricaneJSON.get("hurricaneName");
            JSONObject locationJSON = (JSONObject)hurricaneJSON.get("location");
            String street = (String)locationJSON.get("street");
            String city = (String)locationJSON.get("city");
            String state = (String)locationJSON.get("state");
            int zipCode = ((Long)locationJSON.get("zipCode")).intValue();
            Location location = new Location(street, city, state, zipCode);
            int category = ((Long)hurricaneJSON.get("category")).intValue();
            double windSpeed = ((Number)hurricaneJSON.get("windSpeed")).doubleValue();
            double diameter = ((Number)hurricaneJSON.get("diameter")).doubleValue();
            UUID id = UUID.fromString((String)hurricaneJSON.get("id"));

            hurricanes.add(new Hurricane(hurricaneName, location, category, windSpeed, diameter));
        }

    } catch (Exception e) {
        e.printStackTrace();
    }

    return hurricanes;
}
    
}

