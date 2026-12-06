package com.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

/** Recommends suitable work and persists claims in the local application's request file. */
public class VolunteerRequestService {
    private static final Object CLAIM_LOCK = new Object();
    private final Path file;

    public VolunteerRequestService() {
        this(Path.of("json/reliefRequests.json"));
    }

    public VolunteerRequestService(Path file) {
        this.file = file.toAbsolutePath();
    }

    public List<ReliefRequest> recommend(User user) throws IOException {
        Volunteer volunteer = requireVolunteer(user);
        return new DataLoader().loadReliefRequests(file).stream()
                .filter(request -> canAccept(volunteer, request))
                .sorted(Comparator.comparingInt((ReliefRequest request) -> proximityRank(volunteer, request))
                        .thenComparing(Comparator.comparingInt(
                                (ReliefRequest request) -> capabilityScore(volunteer, request)).reversed())
                        .thenComparing(request -> request.getId().toString()))
                .limit(3)
                .toList();
    }

    /** Includes every saved assignment for this volunteer, independent of current capabilities. */
    public List<ReliefRequest> accepted(User user) throws IOException {
        Volunteer volunteer = requireVolunteer(user);
        return new DataLoader().loadReliefRequests(file).stream()
                .filter(request -> volunteer.getUsername().equals(request.getAssignedVolunteerUsername()))
                .sorted(Comparator.comparingInt((ReliefRequest request) ->
                        request.getStatus() == Status.IN_PROGRESS ? 0 : 1)
                        .thenComparing(request -> request.getId().toString()))
                .toList();
    }

    public VolunteerRequestRoute route(User user, UUID requestId) throws IOException {
        Volunteer volunteer = requireVolunteer(user);
        ReliefRequest request = accepted(user).stream()
                .filter(candidate -> candidate.getId().equals(requestId)).findFirst()
                .orElseThrow(() -> new SecurityException("You can only view routes for requests assigned to you."));
        return VolunteerRequestRoute.from(volunteer, request);
    }

    private static Volunteer requireVolunteer(User user) {
        if (!(user instanceof Volunteer volunteer)) {
            throw new SecurityException("Sign in with a volunteer account to view and accept requests.");
        }
        if (volunteer.getUsername() == null || volunteer.getUsername().isBlank()) {
            throw new SecurityException("A volunteer account must have a username to access assignments.");
        }
        return volunteer;
    }

    /** Every assistance type must be supported; closed, assigned, and own requests are excluded. */
    public static boolean canAccept(Volunteer volunteer, ReliefRequest request) {
        return volunteer != null && request != null
                && request.getStatus() == Status.AWAITING_ASSISTANCE
                && !request.isAccepted() && request.getAssignedVolunteerUsername() == null
                && !Objects.equals(volunteer.getUsername(), request.getUserName())
                && request.getAssistanceTypes() != null
                && request.getAssistanceTypes().stream().allMatch(type -> supports(volunteer, type));
    }

    private static boolean supports(Volunteer volunteer, AssistanceType type) {
        if (type == null) return false;
        return switch (type) {
            case MEDICAL -> volunteer.getCertifications().stream().anyMatch(
                    certification -> certification == Certification.CPR || certification == Certification.AED
                            || certification == Certification.NRP);
            case TRANSPORTAION -> !volunteer.getVehicles().isEmpty();
            case DEBRIS_REMOVAL -> volunteer.getTools().stream().anyMatch(
                    tool -> tool == Tools.CHAINSAW || tool == Tools.SAW || tool == Tools.AXE);
            case VETERINARY -> volunteer.getCertifications().contains(Certification.VETERINARY);
        };
    }

    /** Counts relevant supporting capabilities to break ties within the same proximity area. */
    private static int capabilityScore(Volunteer volunteer, ReliefRequest request) {
        int score = 0;
        for (AssistanceType type : request.getAssistanceTypes().stream().distinct().toList()) {
            score += switch (type) {
                case MEDICAL -> (int) volunteer.getCertifications().stream().distinct().filter(
                        certification -> certification == Certification.CPR || certification == Certification.AED
                                || certification == Certification.NRP).count();
                case TRANSPORTAION -> (int) volunteer.getVehicles().stream().distinct().count();
                case DEBRIS_REMOVAL -> (int) volunteer.getTools().stream().distinct().filter(
                        tool -> tool == Tools.CHAINSAW || tool == Tools.SAW || tool == Tools.AXE).count();
                case VETERINARY -> 1;
            };
        }
        return score;
    }

    private static boolean sameText(String left, String right) {
        return left != null && !left.isBlank() && right != null && left.trim().equalsIgnoreCase(right.trim());
    }

    private static int proximityRank(Volunteer volunteer, ReliefRequest request) {
        Location from = volunteer.getLocation();
        Location to = request.getLocation();
        if (from == null || to == null) return 4;
        if (from.getZipCode() > 0 && from.getZipCode() == to.getZipCode()) return 0;
        if (sameText(from.getState(), to.getState())) {
            return sameText(from.getCity(), to.getCity()) ? 1 : 2;
        }
        if (from.getZipCode() <= 0 || to.getZipCode() <= 0
                || from.getState() == null || from.getState().isBlank()
                || to.getState() == null || to.getState().isBlank()) return 4;
        return 3;
    }

    public static String proximityLabel(Volunteer volunteer, ReliefRequest request) {
        return switch (proximityRank(volunteer, request)) {
            case 0 -> "Same ZIP code";
            case 1 -> "Same city";
            case 2 -> "Same state";
            case 3 -> "Outside your state";
            default -> "Proximity unknown";
        };
    }

    /** Re-reads before claiming, preserves other JSON fields, and publishes the save atomically. */
    @SuppressWarnings("unchecked")
    public ReliefRequest accept(User user, UUID requestId) throws IOException {
        Volunteer volunteer = requireVolunteer(user);
        synchronized (CLAIM_LOCK) {
            ReliefRequest request = new DataLoader().loadReliefRequests(file).stream()
                    .filter(candidate -> candidate.getId().equals(requestId)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("This request is no longer available. Refresh the list."));
            if (!canAccept(volunteer, request)) {
                throw new IllegalStateException("This request is unavailable or does not match your capabilities. Refresh the list.");
            }
            JSONObject root;
            try (var reader = Files.newBufferedReader(file)) {
                root = (JSONObject) new JSONParser().parse(reader);
            } catch (ParseException | ClassCastException e) {
                throw new IOException("Could not read relief requests.", e);
            }
            JSONArray entries = (JSONArray) root.get("reliefRequests");
            for (Object value : entries) {
                JSONObject entry = (JSONObject) value;
                if (request.getId().toString().equals(entry.get("id"))) {
                    entry.put("status", Status.IN_PROGRESS.name());
                    entry.put("accepted", true);
                    entry.put("assignedVolunteerUsername", volunteer.getUsername());
                }
            }
            Path temporary = Files.createTempFile(file.getParent(), ".relief-claim-", ".json");
            try {
                Files.writeString(temporary, root.toJSONString(), StandardCharsets.UTF_8);
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
            request.setStatus(Status.IN_PROGRESS);
            request.setAccepted(true);
            request.setAssignedVolunteerUsername(volunteer.getUsername());
            return request;
        }
    }
}
