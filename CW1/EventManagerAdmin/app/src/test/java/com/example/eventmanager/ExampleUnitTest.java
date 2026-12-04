package com.example.eventmanager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
public class ExampleUnitTest {
    @Test
    public void addition_isCorrect() {
        assertEquals(4, 2 + 2);
    }

    @Test
    public void existingConstructorDefaultsOptionalFieldsToEmptyStrings() {
        Event event = new Event("Conference", "15/12/2026",
                "City Hall", "IT Department", "Conference");

        assertEquals("", event.getDescription());
        assertEquals("", event.getContactEmail());
        assertEquals("", event.getContactPhone());
        assertEquals(0, event.getId());
        assertEquals("Upcoming", event.getStatus());
    }

    @Test
    public void optionalFieldsCanBeSetAndRead() {
        Event event = new Event(12, "Conference", "15/12/2026",
                "City Hall", "IT Department", "Conference", "Upcoming");

        event.setDescription("A technology conference.");
        event.setContactEmail("event@example.com");
        event.setContactPhone("0901234567");

        assertEquals("A technology conference.", event.getDescription());
        assertEquals("event@example.com", event.getContactEmail());
        assertEquals("0901234567", event.getContactPhone());
        assertEquals(12, event.getId());
    }

    @Test
    public void extendedConstructorStoresOptionalFields() {
        Event event = new Event("Conference", "15/12/2026",
                "City Hall", "IT Department", "Conference",
                "A technology conference.", "event@example.com", "0901234567");

        assertEquals("A technology conference.", event.getDescription());
        assertEquals("event@example.com", event.getContactEmail());
        assertEquals("0901234567", event.getContactPhone());
    }

    @Test
    public void acceptsValidEventDatesAndRejectsInvalidDates() {
        assertTrue(AddEventActivity.isValidDate("15/12/2026"));
        assertFalse(AddEventActivity.isValidDate("31/02/2026"));
        assertFalse(AddEventActivity.isValidDate("2026-12-15"));
    }

    @Test
    public void acceptsCommonPhoneFormatsAndRejectsInvalidNumbers() {
        assertTrue(AddEventActivity.isValidPhone("+1 (202) 555-0123"));
        assertTrue(AddEventActivity.isValidPhone("090 123 4567"));
        assertFalse(AddEventActivity.isValidPhone("123-456"));
        assertFalse(AddEventActivity.isValidPhone("090ABC4567"));
        assertFalse(AddEventActivity.isValidPhone("090+1234567"));
    }

    @Test
    public void sessionOptionalFieldsDefaultToEmptyStrings() {
        Session session = new Session(4, "Opening keynote", "09:00", "Keynote");

        assertEquals(0, session.getId());
        assertEquals(4, session.getEventId());
        assertEquals("", session.getSpeaker());
        assertEquals("", session.getRoom());
        assertEquals("", session.getDescription());
    }

    @Test
    public void sessionModelStoresAndUpdatesAllFields() {
        Session session = new Session(8, 4, "Opening keynote", "09:00",
                "Alex Smith", "Hall A", "Keynote", "Opening remarks");

        assertEquals(8, session.getId());
        assertEquals(4, session.getEventId());
        assertEquals("Opening keynote", session.getName());
        assertEquals("09:00", session.getTime());
        assertEquals("Alex Smith", session.getSpeaker());
        assertEquals("Hall A", session.getRoom());
        assertEquals("Keynote", session.getType());
        assertEquals("Opening remarks", session.getDescription());

        session.setSpeaker(null);
        session.setRoom(null);
        session.setDescription(null);
        assertEquals("", session.getSpeaker());
        assertEquals("", session.getRoom());
        assertEquals("", session.getDescription());
    }

    @Test
    public void acceptsValidSessionTimesAndRejectsInvalidTimes() {
        assertTrue(AddSessionActivity.isValidTime("09:00"));
        assertTrue(AddSessionActivity.isValidTime("23:59"));
        assertFalse(AddSessionActivity.isValidTime("24:00"));
        assertFalse(AddSessionActivity.isValidTime("9:00"));
        assertFalse(AddSessionActivity.isValidTime("12:60"));
    }

    @Test
    public void eventSearchMatchesPartialTextWithoutCaseSensitivityOrOuterSpaces() {
        ArrayList<Event> events = new ArrayList<>();
        events.add(new Event(1, "Technology Conference", "15/12/2026",
                "Main Hall", "IT Department", "Conference", "Upcoming"));
        events.add(new Event(2, "Community Workshop", "16/12/2026",
                "City Hall", "Community Team", "Workshop", "Completed"));

        ArrayList<Event> results = MainActivity.filterEvents(
                events, "  TECHNOLOGY  ", "All Types", "All Status");

        assertEquals(1, results.size());
        assertEquals(1, results.get(0).getId());
        assertEquals(2, events.size());
    }

    @Test
    public void eventSearchMatchesLocationAndOrganiser() {
        ArrayList<Event> events = new ArrayList<>();
        events.add(new Event(1, "Technology Conference", "15/12/2026",
                "Main Hall", "IT Department", "Conference", "Upcoming"));
        events.add(new Event(2, "Community Workshop", "16/12/2026",
                "City Hall", "Community Team", "Workshop", "Completed"));

        assertEquals(2, MainActivity.filterEvents(events, "city", "All Types",
                "All Status").get(0).getId());
        assertEquals(1, MainActivity.filterEvents(events, "department", "All Types",
                "All Status").get(0).getId());
    }

    @Test
    public void eventTypeStatusAndSearchFiltersWorkTogether() {
        ArrayList<Event> events = new ArrayList<>();
        events.add(new Event(1, "Technology Conference", "15/12/2026",
                "Main Hall", "IT Department", "Conference", "Upcoming"));
        events.add(new Event(2, "Technology Workshop", "16/12/2026",
                "City Hall", "Community Team", "Workshop", "Upcoming"));
        events.add(new Event(3, "Technology Workshop", "17/12/2026",
                "City Hall", "Community Team", "Workshop", "Completed"));

        ArrayList<Event> results = MainActivity.filterEvents(
                events, "technology", "Workshop", "Completed");

        assertEquals(1, results.size());
        assertEquals(3, results.get(0).getId());
    }

    @Test
    public void advancedEventDateAndOrganiserFiltersCanBeCombined() {
        ArrayList<Event> events = new ArrayList<>();
        events.add(new Event(1, "Technology Conference", "15/12/2026",
                "Main Hall", "IT Department", "Conference", "Upcoming",
                "A technology event", "", ""));
        events.add(new Event(2, "Community Workshop", "16/12/2026",
                "City Hall", "IT Department", "Workshop", "Upcoming"));
        events.add(new Event(3, "Local Seminar", "15/12/2026",
                "Library", "Community Team", "Seminar", "Upcoming"));

        ArrayList<Event> results = MainActivity.filterEvents(
                events, "technology event", "All Types", "All Status",
                "15/12", "it department");

        assertEquals(1, results.size());
        assertEquals(1, results.get(0).getId());
    }

    @Test
    public void sessionSearchMatchesNameAndDescription() {
        ArrayList<Session> sessions = new ArrayList<>();
        sessions.add(new Session(1, 10, "Opening keynote", "09:00",
                "", "", "Keynote", "Welcome remarks"));
        sessions.add(new Session(2, 10, "Panel discussion", "10:00",
                "", "", "Panel Discussion", "Future of technology"));

        ArrayList<Session> results = SessionListActivity.filterSessions(sessions, " FUTURE ");

        assertEquals(1, results.size());
        assertEquals(2, results.get(0).getId());
        assertEquals(2, sessions.size());
    }

    @Test
    public void allEventFilterChoicesReturnEveryEvent() {
        ArrayList<Event> events = new ArrayList<>();
        events.add(new Event(1, "Technology Conference", "15/12/2026",
                "Main Hall", "IT Department", "Conference", "Upcoming"));
        events.add(new Event(2, "Community Workshop", "16/12/2026",
                "City Hall", "Community Team", "Workshop", "Completed"));

        assertEquals(2, MainActivity.filterEvents(
                events, "", "All Types", "All Status").size());
        assertTrue(MainActivity.filterEvents(
                events, "no such event", "All Types", "All Status").isEmpty());
    }

    @Test
    public void firebaseEventMappingUsesSharedContractFieldsAndTypes() {
        Event event = new Event(12, "Technology Conference", "15/12/2026",
                "City Hall", "IT Department", "Conference", "Upcoming",
                "A technology conference.", "event@example.com", "0901234567");

        Map<String, Object> values = FirebaseUploadHelper.eventToMap(event);

        assertEquals(new HashSet<>(Arrays.asList(
                        "id", "name", "date", "location", "organiser", "type", "status",
                        "description", "contactEmail", "contactPhone")),
                values.keySet());
        assertEquals(Integer.valueOf(12), values.get("id"));
        assertEquals("15/12/2026", values.get("date"));
        assertEquals("event@example.com", values.get("contactEmail"));
    }

    @Test
    public void firebaseSessionMappingKeepsIdsRelationshipAndContractFields() {
        Session session = new Session(7, 12, "Opening keynote", "09:00",
                "Alex Smith", "Hall A", "Keynote", "Opening remarks");

        Map<String, Object> values = FirebaseUploadHelper.sessionToMap(session);

        assertEquals(new HashSet<>(Arrays.asList(
                        "id", "eventId", "name", "time", "speaker", "room", "type",
                        "description")),
                values.keySet());
        assertEquals(Integer.valueOf(7), values.get("id"));
        assertEquals(Integer.valueOf(12), values.get("eventId"));
        assertEquals("09:00", values.get("time"));
    }

    @Test
    public void firebaseSyncUsesStableIdsAndDeletesOnlyMissingRecords() {
        Event event = new Event(12, "Technology Conference", "15/12/2026",
                "City Hall", "IT Department", "Conference", "Upcoming");
        Session session = new Session(7, 12, "Opening keynote", "09:00",
                "", "", "Keynote", "");
        List<Event> events = Arrays.asList(event);
        List<Session> sessions = Arrays.asList(session);

        HashSet<String> cloudEventIds = new HashSet<>(Arrays.asList("12", "99"));
        HashSet<String> cloudSessionIds = new HashSet<>(Arrays.asList("7", "99"));
        FirebaseUploadHelper.SyncPlan firstPlan = FirebaseUploadHelper.buildSyncPlan(
                events, sessions, cloudEventIds, cloudSessionIds);
        FirebaseUploadHelper.SyncPlan repeatedPlan = FirebaseUploadHelper.buildSyncPlan(
                events, sessions, cloudEventIds, cloudSessionIds);

        assertEquals(new HashSet<>(Arrays.asList(
                        "events/12", "sessions/7", "events/99", "sessions/99")),
                firstPlan.updates.keySet());
        assertEquals(firstPlan.updates, repeatedPlan.updates);
        assertNull(firstPlan.updates.get("events/99"));
        assertNull(firstPlan.updates.get("sessions/99"));
        assertEquals(1, firstPlan.eventsToDelete);
        assertEquals(1, firstPlan.sessionsToDelete);
    }

    @Test
    public void emptyLocalSnapshotRemovesOnlyEventAndSessionChildren() {
        FirebaseUploadHelper.SyncPlan plan = FirebaseUploadHelper.buildSyncPlan(
                new ArrayList<>(), new ArrayList<>(),
                new HashSet<>(Arrays.asList("1")),
                new HashSet<>(Arrays.asList("2")));

        assertEquals(2, plan.updates.size());
        assertTrue(plan.updates.containsKey("events/1"));
        assertTrue(plan.updates.containsKey("sessions/2"));
        assertNull(plan.updates.get("events/1"));
        assertNull(plan.updates.get("sessions/2"));
        assertEquals(0, plan.eventCount);
        assertEquals(0, plan.sessionCount);
    }

    @Test(expected = IllegalStateException.class)
    public void firebaseSyncRejectsSessionWithoutLocalParentEvent() {
        Session session = new Session(7, 42, "Opening keynote", "09:00",
                "", "", "Keynote", "");
        FirebaseUploadHelper.buildSyncPlan(
                new ArrayList<>(), Arrays.asList(session),
                new HashSet<>(), new HashSet<>());
    }

    @Test
    public void csvExporterEscapesQuotesAndKeepsLineBreaksInsideQuotedField() {
        Event event = new Event(12, "Technology, \"Future\"", "15/12/2026",
                "City Hall", "IT Department", "Conference", "Upcoming");
        Session session = new Session(7, 12, "Opening\nkeynote", "09:00",
                "Alex \"A\" Smith", "Hall A", "Keynote", "");

        String csv = ScheduleCsv.build(event, Arrays.asList(session));

        assertTrue(csv.startsWith("\"Event ID\",\"Event Name\",\"Event Date\""));
        assertTrue(csv.contains("\"Technology, \"\"Future\"\"\""));
        assertTrue(csv.contains("\"Opening\nkeynote\""));
        assertTrue(csv.contains("\"Alex \"\"A\"\" Smith\""));
    }
}