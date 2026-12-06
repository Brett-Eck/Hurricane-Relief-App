package com.model;

import static org.junit.Assert.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class VolunteerRequestServiceTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();
    private Path file;
    private VolunteerRequestService service;
    private Volunteer volunteer;
    private JSONArray entries;

    @Before
    public void setUp() throws Exception {
        file = temporary.newFile("requests.json").toPath();
        service = new VolunteerRequestService(file);
        volunteer = new Volunteer("Test", "Volunteer", LocalDate.of(1990, 1, 1),
                "volunteer@example.com", "password", "volunteer", new Location("A St", "Columbia", "SC", 29210));
        volunteer.addVehicle(Vehicle.TRUCK);
        volunteer.addTool(Tools.CHAINSAW);
        volunteer.addCertification(Certification.CPR);
        entries = new JSONArray();
    }

    @SuppressWarnings("unchecked")
    private UUID add(int number, int zip, String city, String state, String status, String... types) {
        UUID id = new UUID(0, number);
        JSONObject entry = new JSONObject();
        entry.put("id", id.toString());
        entry.put("userName", "requester");
        entry.put("description", "Request " + number);
        entry.put("status", status);
        entry.put("phoneNumber", "5550100");
        JSONArray assistance = new JSONArray();
        assistance.addAll(List.of(types));
        entry.put("assistanceTypeNeeded", assistance);
        JSONObject location = new JSONObject();
        location.put("street", "B St");
        location.put("city", city);
        location.put("state", state);
        location.put("zipCode", zip);
        entry.put("location", location);
        entry.put("victims", new JSONArray());
        entries.add(entry);
        return id;
    }

    @SuppressWarnings("unchecked")
    private void save() throws Exception {
        JSONObject root = new JSONObject();
        root.put("reliefRequests", entries);
        root.put("otherData", "preserve me");
        Files.writeString(file, root.toJSONString());
    }

    @Test
    public void deniesAnonymousAndRegularUsersBeforeReadingFile() throws Exception {
        User regular = new User("Regular", "User", LocalDate.of(1990, 1, 1), "regular@example.com",
                "password", "regular", null);
        Files.delete(file);
        for (User user : new User[] {null, regular}) {
            assertThrows(SecurityException.class, () -> service.recommend(user));
            assertThrows(SecurityException.class, () -> service.accepted(user));
            assertThrows(SecurityException.class, () -> service.route(user, UUID.randomUUID()));
            assertThrows(SecurityException.class, () -> service.accept(user, UUID.randomUUID()));
        }
    }

    @Test
    public void limitsToThreeAndOrdersByRealAddressAreasRatherThanNumericZipDifference() throws Exception {
        add(5, 90210, "Los Angeles", "CA", "AWAITING_ASSISTANCE", "TRANSPORTATION");
        add(4, 29401, "Charleston", "SC", "AWAITING_ASSISTANCE", "TRANSPORTATION");
        add(3, 29201, "Columbia", "SC", "AWAITING_ASSISTANCE", "TRANSPORTATION");
        add(2, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "TRANSPORTATION");
        add(1, 0, "", "", "AWAITING_ASSISTANCE", "TRANSPORTATION");
        save();
        assertEquals(List.of(new UUID(0, 2), new UUID(0, 3), new UUID(0, 4)),
                service.recommend(volunteer).stream().map(ReliefRequest::getId).toList());
    }

    @Test
    public void usesRelevantCapabilitiesToBreakProximityTies() throws Exception {
        add(1, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "TRANSPORTATION");
        add(2, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL", "TRANSPORTATION");
        save();
        assertEquals(new UUID(0, 2), service.recommend(volunteer).get(0).getId());
    }

    @SuppressWarnings("unchecked")
    @Test
    public void excludesClosedAssignedOwnAndUnsupportedRequests() throws Exception {
        add(1, 29210, "Columbia", "SC", "IN_PROGRESS", "MEDICAL");
        add(2, 29210, "Columbia", "SC", "COMPLETED", "MEDICAL");
        add(3, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "VETERINARY");
        add(4, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL");
        ((JSONObject) entries.get(3)).put("accepted", true);
        add(5, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL");
        ((JSONObject) entries.get(4)).put("userName", "volunteer");
        add(6, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL");
        ((JSONObject) entries.get(5)).put("assignedVolunteerUsername", "someone_else");
        save();
        assertTrue(service.recommend(volunteer).isEmpty());
        assertThrows(IllegalStateException.class, () -> service.accept(volunteer, new UUID(0, 3)));
        assertThrows(IllegalStateException.class, () -> service.accept(volunteer, new UUID(0, 99)));
    }

    @Test
    public void requiresEveryAssistanceTypeAndMatchesToolsVehiclesAndCertifications() throws Exception {
        add(1, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL", "TRANSPORTATION", "DEBRIS_REMOVAL");
        save();
        assertEquals(1, service.recommend(volunteer).size());
        volunteer.getTools().clear();
        assertTrue(service.recommend(volunteer).isEmpty());
        volunteer.addTool(Tools.SAW);
        volunteer.getVehicles().clear();
        assertTrue(service.recommend(volunteer).isEmpty());
        volunteer.addVehicle(Vehicle.CAR);
        volunteer.getCertifications().clear();
        assertTrue(service.recommend(volunteer).isEmpty());
    }

    @SuppressWarnings("unchecked")
    @Test
    public void acceptanceSurvivesReloadPreservesDetailsAndRejectsASecondClaim() throws Exception {
        UUID id = add(1, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL");
        ((JSONObject) entries.get(0)).put("customField", "retained");
        JSONArray victims = new JSONArray();
        JSONObject victim = new JSONObject();
        victim.put("firstName", "Original victim");
        victims.add(victim);
        ((JSONObject) entries.get(0)).put("victims", victims);
        save();
        ReliefRequest accepted = service.accept(volunteer, id);
        assertTrue(accepted.isAccepted());
        assertEquals(Status.IN_PROGRESS, accepted.getStatus());
        ReliefRequest reloaded = new DataLoader().loadReliefRequests(file).get(0);
        assertTrue(reloaded.isAccepted());
        assertEquals("volunteer", reloaded.getAssignedVolunteerUsername());
        assertEquals(Status.IN_PROGRESS, reloaded.getStatus());
        assertEquals("Request 1", reloaded.getDescription());
        assertEquals(List.of(AssistanceType.MEDICAL), reloaded.getAssistanceTypes());
        JSONObject root = (JSONObject) new JSONParser().parse(Files.readString(file));
        JSONObject stored = (JSONObject) ((JSONArray) root.get("reliefRequests")).get(0);
        assertEquals("retained", stored.get("customField"));
        assertEquals(victims, stored.get("victims"));
        assertEquals("preserve me", root.get("otherData"));
        assertTrue(new VolunteerRequestService(file).recommend(volunteer).isEmpty());
        assertEquals(List.of(id), new VolunteerRequestService(file).accepted(volunteer).stream()
                .map(ReliefRequest::getId).toList());
        assertThrows(IllegalStateException.class, () -> service.accept(volunteer, id));
    }

    @SuppressWarnings("unchecked")
    @Test
    public void acceptedListIncludesAllOwnAssignmentsAndNeverAnotherVolunteersRequests() throws Exception {
        for (int number = 1; number <= 5; number++) {
            add(number, 29210, "Columbia", "SC", number == 1 ? "COMPLETED" : "IN_PROGRESS", "MEDICAL");
            ((JSONObject) entries.get(number - 1)).put("accepted", true);
            ((JSONObject) entries.get(number - 1)).put("assignedVolunteerUsername", "volunteer");
        }
        add(6, 29210, "Columbia", "SC", "IN_PROGRESS", "MEDICAL");
        ((JSONObject) entries.get(5)).put("assignedVolunteerUsername", "someone_else");
        add(7, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL");
        save();
        volunteer.getCertifications().clear();
        List<ReliefRequest> assigned = service.accepted(volunteer);
        assertEquals(5, assigned.size());
        assertEquals(Status.IN_PROGRESS, assigned.get(0).getStatus());
        assertEquals(Status.COMPLETED, assigned.get(4).getStatus());
        assertTrue(assigned.stream().allMatch(request -> "volunteer".equals(request.getAssignedVolunteerUsername())));
    }

    @Test
    public void volunteersWithoutAnAccountUsernameCannotReadUnassignedRequestsAsTheirOwn() {
        Volunteer unnamed = new Volunteer("No", "Username", LocalDate.of(1990, 1, 1),
                "missing@example.com", "password", null, null);
        assertThrows(SecurityException.class, () -> service.accepted(unnamed));
        assertThrows(SecurityException.class, () -> service.recommend(unnamed));
    }

    @SuppressWarnings("unchecked")
    @Test
    public void routeUsesCurrentVolunteerAsOriginAndSavedAssignedRequestAsDestination() throws Exception {
        UUID id = add(1, 29201, "Columbia", "SC", "IN_PROGRESS", "MEDICAL");
        ((JSONObject) entries.get(0)).put("assignedVolunteerUsername", "volunteer");
        save();
        VolunteerRequestRoute route = service.route(volunteer, id);
        assertEquals("A St", route.startingAddress().getStreet());
        assertEquals("29210", route.startingAddress().getZip());
        assertEquals("B St", route.destinationAddress().getStreet());
        assertEquals("29201", route.destinationAddress().getZip());
        assertEquals(id, route.request().getId());
        assertFalse(route.approximate());
        assertThrows(SecurityException.class, () -> service.route(volunteer, UUID.randomUUID()));
        ((JSONObject) entries.get(0)).put("assignedVolunteerUsername", "another-volunteer");
        save();
        assertThrows(SecurityException.class, () -> service.route(volunteer, id));
    }

    @SuppressWarnings("unchecked")
    @Test
    public void routeLabelsZipOnlyDataAsApproximateAndRejectsMissingLocations() throws Exception {
        UUID id = add(1, 2901, "", "", "IN_PROGRESS", "MEDICAL");
        JSONObject entry = (JSONObject) entries.get(0);
        entry.put("assignedVolunteerUsername", "volunteer");
        ((JSONObject) entry.get("location")).put("street", "");
        save();
        VolunteerRequestRoute route = service.route(volunteer, id);
        assertTrue(route.approximate());
        assertEquals("02901", route.destinationAddress().toString());
        entry.put("location", null);
        save();
        assertThrows(IllegalStateException.class, () -> service.route(volunteer, id));
        entry.put("location", new JSONObject());
        save();
        assertThrows(IllegalStateException.class, () -> service.route(volunteer, id));
    }

    @SuppressWarnings("unchecked")
    @Test
    public void rechecksAvailabilityAfterRecommendationsAreDisplayed() throws Exception {
        UUID id = add(1, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL");
        save();
        assertEquals(1, service.recommend(volunteer).size());
        ((JSONObject) entries.get(0)).put("status", "COMPLETED");
        save();
        assertThrows(IllegalStateException.class, () -> service.accept(volunteer, id));
        assertEquals(Status.COMPLETED, new DataLoader().loadReliefRequests(file).get(0).getStatus());
    }

    @Test
    public void reportsCorruptDataWithoutOverwritingIt() throws Exception {
        Files.writeString(file, "not json");
        assertThrows(java.io.IOException.class, () -> service.recommend(volunteer));
        assertThrows(java.io.IOException.class, () -> service.accept(volunteer, UUID.randomUUID()));
        assertEquals("not json", Files.readString(file));
    }

    @Test
    public void missingLocationIsHonestAndDoesNotCrashRecommendations() throws Exception {
        add(1, 29210, "Columbia", "SC", "AWAITING_ASSISTANCE", "MEDICAL");
        save();
        Volunteer noLocation = new Volunteer("Test", "Volunteer", LocalDate.of(1990, 1, 1),
                "other@example.com", "password", "other", null);
        noLocation.addCertification(Certification.CPR);
        ReliefRequest request = service.recommend(noLocation).get(0);
        assertEquals("Proximity unknown", VolunteerRequestService.proximityLabel(noLocation, request));
    }

    @Test
    public void sessionPersistsAcrossLookupsAndLogoutRevokesAccess() throws Exception {
        UserSystem system = UserSystem.getInstance();
        UserList users = UserList.getInstance();
        users.addVolunteer(volunteer);
        try {
            assertSame(system, UserSystem.getInstance());
            assertSame(volunteer, system.login("volunteer@example.com", "password"));
            assertSame(volunteer, UserSystem.getInstance().getCurrentUser());
            system.logout();
            assertNull(system.getCurrentUser());
            assertThrows(SecurityException.class, system::getVolunteerRecommendations);
            assertThrows(SecurityException.class, system::getAcceptedVolunteerRequests);
            assertThrows(SecurityException.class, () -> system.acceptVolunteerRequest(UUID.randomUUID()));
            assertSame(volunteer, system.login("volunteer", "password"));
            assertNull(system.login("volunteer", "wrong"));
            assertNull(system.getCurrentUser());
        } finally {
            users.getUsers().remove(volunteer);
            system.logout();
        }
    }

    @Test
    public void loadsVolunteerCapabilitiesFromSavedProfiles() {
        Volunteer saved = (Volunteer) new DataLoader().getUsers().stream()
                .filter(user -> "mlopez94".equals(user.getUsername())).findFirst().orElseThrow();
        assertTrue(saved.getTools().contains(Tools.CHAINSAW));
        assertTrue(saved.getVehicles().contains(Vehicle.TRUCK));
        assertTrue(saved.getCertifications().contains(Certification.CPR));
    }
}
