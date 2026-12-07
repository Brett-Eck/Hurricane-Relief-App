package com.model;

import static org.junit.Assert.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.json.simple.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class RequestSavingTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();
    private ReliefRequest request() {
        ReliefRequest request = new ReliefRequest("owner", new ArrayList<>(List.of(new Victim("Alex",VictimStatus.ALRIGHT,32))),
                new ArrayList<>(List.of(Hazard.DEBRIS)), null, new ArrayList<>(List.of(AssistanceType.DEBRIS_REMOVAL)),
                Status.AWAITING_ASSISTANCE,"Remove debris from access path.","8035550123",UUID.randomUUID(),new Location("10 Main St","Columbia","SC",29201));
        request.setTitle("Access blocked");request.setPeopleCount(2);request.setPetsCount(1);request.setSupportNeeds("Wheelchair access");
        return request;
    }
    @Test public void savedRequestReloadsAllEnteredFields() throws Exception {
        Path file=temporary.getRoot().toPath().resolve("requests.json");ReliefRequest original=request();
        new DataWriter().saveReliefRequests(file,List.of(original));
        ReliefRequest loaded=new DataLoader().loadReliefRequests(file).get(0);
        assertEquals(original.getId(),loaded.getId());assertEquals("owner",loaded.getUserName());
        assertEquals(original.getTitle(),loaded.getTitle());assertEquals(original.getDescription(),loaded.getDescription());
        assertEquals(original.getPhoneNumber(),loaded.getPhoneNumber());assertEquals("10 Main St",loaded.getLocation().getStreet());
        assertEquals(29201,loaded.getLocation().getZipCode());assertEquals(original.getHazards(),loaded.getHazards());
        assertEquals(original.getAssistanceTypes(),loaded.getAssistanceTypes());assertEquals(Status.AWAITING_ASSISTANCE,loaded.getStatus());
        assertEquals(2,loaded.getPeopleCount());assertEquals(1,loaded.getPetsCount());assertEquals("Wheelchair access",loaded.getSupportNeeds());
        assertEquals("Alex",loaded.getVictims().get(0).getFirstName());assertEquals(32,loaded.getVictims().get(0).getAge());
        assertFalse(loaded.isAccepted());assertNull(loaded.getAssignedVolunteerUsername());
    }
    @Test public void addingRequestPreservesExistingRecordsAndExtraFields() throws Exception {
        Path file=temporary.newFile("requests.json").toPath();
        String existing="{\"customRoot\":true,\"reliefRequests\":[{\"id\":\"saved-record\",\"description\":\"Keep this record\",\"custom\":123}]}";
        Files.writeString(file,existing);ReliefRequest added=request();new DataWriter().saveReliefRequests(file,List.of(added));
        JSONObject root=(JSONObject)new org.json.simple.parser.JSONParser().parse(Files.readString(file));
        JSONArray entries=(JSONArray)root.get("reliefRequests");assertEquals(2,entries.size());assertEquals(true,root.get("customRoot"));
        assertEquals(123L,((JSONObject)entries.get(0)).get("custom"));assertEquals("Keep this record",((JSONObject)entries.get(0)).get("description"));
    }
    @Test public void savingTheSameIdDoesNotDuplicateRequests() throws Exception {
        Path file=temporary.getRoot().toPath().resolve("requests.json");ReliefRequest original=request();DataWriter writer=new DataWriter();
        writer.saveReliefRequests(file,List.of(original));original.setDescription("Updated");writer.saveReliefRequests(file,List.of(original));
        var loaded=new DataLoader().loadReliefRequests(file);assertEquals(1,loaded.size());assertEquals("Updated",loaded.get(0).getDescription());
    }
    @Test public void invalidExistingFileIsNotReplaced() throws Exception {
        Path file=temporary.newFile("requests.json").toPath();
        for(String invalid:List.of("broken JSON","[]","{\"reliefRequests\":{}}")) {
            Files.writeString(file,invalid);assertThrows(IOException.class,()->new DataWriter().saveReliefRequests(file,List.of(request())));
            assertEquals(invalid,Files.readString(file));
        }
    }
    @Test public void oldRequestRecordsStillLoadWithoutNewOptionalFields() throws Exception {
        Path file=temporary.getRoot().toPath().resolve("requests.json");
        JSONObject value=DataWriter.getReliefRequestJSON(request());value.remove("title");value.remove("peopleCount");value.remove("petsCount");value.remove("supportNeeds");
        JSONObject root=new JSONObject();JSONArray entries=new JSONArray();entries.add(value);root.put("reliefRequests",entries);Files.writeString(file,root.toJSONString());
        ReliefRequest loaded=new DataLoader().loadReliefRequests(file).get(0);assertEquals(loaded.getDescription(),loaded.getTitle());assertEquals(1,loaded.getPeopleCount());assertEquals(0,loaded.getPetsCount());
    }
}
