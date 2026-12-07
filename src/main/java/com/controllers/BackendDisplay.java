package com.controllers;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import com.model.*;
import javafx.scene.control.Label;

/** Read-only formatting for the labels already present in the FXML layouts. */
final class BackendDisplay {
    private BackendDisplay() {}

    static List<ReliefRequest> ownedRequests(User user, List<ReliefRequest> requests) {
        if (user == null) return List.of();
        return requests.stream().filter(request -> user.getUsername().equals(request.getUserName())).toList();
    }

    static String address(Location location) {
        if (location == null) return "Location unavailable";
        return Stream.of(location.getCity(), location.getState(), location.getZipCode() > 0
                ? String.format(Locale.ROOT, "%05d", location.getZipCode()) : null)
                .filter(value -> value != null && !value.isBlank()).collect(Collectors.joining(", "));
    }

    static void requestRows(List<ReliefRequest> requests, Label[][] rows, String emptyMessage) {
        for (int i = 0; i < rows.length; i++) {
            Label[] row = rows[i];
            for (Label label : row) label.setText("");
            if (i >= requests.size()) {
                if (i == 0) row[0].setText(emptyMessage);
                continue;
            }
            ReliefRequest request = requests.get(i);
            row[0].setText(request.getTitle());
            String types = request.getAssistanceTypes().stream().map(type -> type == AssistanceType.TRANSPORTAION
                    ? "Transportation" : type.name().replace('_', ' ').toLowerCase(Locale.ROOT))
                    .collect(Collectors.joining(", "));
            row[1].setText(types + (types.isBlank() ? "" : " · ") + address(request.getLocation()));
            // The backend does not expose a submission date; display its actual ID instead.
            row[2].setText(request.getId().toString());
            row[3].setText(switch (request.getStatus()) {
                case AWAITING_ASSISTANCE -> "Awaiting help";
                case IN_PROGRESS -> "In progress";
                case COMPLETED -> "Completed";
            });
        }
    }
}
