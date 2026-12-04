package com.example.eventmanager;

import java.util.List;

final class ScheduleCsv {

    private ScheduleCsv() {
    }

    static String build(Event event, List<Session> sessions) {
        StringBuilder csv = new StringBuilder();
        appendRow(csv, "Event ID", "Event Name", "Event Date", "Session ID",
                "Session Name", "Time", "Speaker", "Room", "Type", "Description");

        for (Session session : sessions) {
            appendRow(csv,
                    String.valueOf(event.getId()),
                    event.getName(),
                    event.getDate(),
                    String.valueOf(session.getId()),
                    session.getName(),
                    session.getTime(),
                    session.getSpeaker(),
                    session.getRoom(),
                    session.getType(),
                    session.getDescription());
        }
        return csv.toString();
    }

    private static void appendRow(StringBuilder csv, String... values) {
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                csv.append(',');
            }
            csv.append('"');
            csv.append(escape(values[index]));
            csv.append('"');
        }
        csv.append("\r\n");
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\"", "\"\"");
    }
}
