package com.example.eventmanager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class FirebaseUploadHelper {

    interface UploadCallback {
        void onSuccess();

        void onFailure(DatabaseError error);

        void onUnauthorized();
    }

    interface PrepareCallback {
        void onReady(SyncPlan plan);

        void onFailure(DatabaseError error);

        void onInvalidLocalData();

        void onUnauthorized();
    }

    static final class SyncPlan {
        final Map<String, Object> updates;
        final int eventCount;
        final int sessionCount;
        final int eventsToDelete;
        final int sessionsToDelete;

        SyncPlan(Map<String, Object> updates, int eventCount, int sessionCount,
                 int eventsToDelete, int sessionsToDelete) {
            this.updates = updates;
            this.eventCount = eventCount;
            this.sessionCount = sessionCount;
            this.eventsToDelete = eventsToDelete;
            this.sessionsToDelete = sessionsToDelete;
        }
    }

    private FirebaseUploadHelper() {
    }

    static void prepareSync(String databaseUrl, String authorizedUid, List<Event> events,
                            List<Session> sessions, PrepareCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !authorizedUid.equals(user.getUid())) {
            callback.onUnauthorized();
            return;
        }

        DatabaseReference rootReference = FirebaseDatabase.getInstance(databaseUrl).getReference();
        rootReference.child("events").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot eventSnapshot) {
                Set<String> cloudEventIds = readChildIds(eventSnapshot);
                rootReference.child("sessions").addListenerForSingleValueEvent(
                        new ValueEventListener() {
                            @Override
                            public void onDataChange(
                                    DataSnapshot sessionSnapshot) {
                                FirebaseUser currentUser = FirebaseAuth.getInstance()
                                        .getCurrentUser();
                                if (currentUser == null
                                        || !authorizedUid.equals(currentUser.getUid())) {
                                    callback.onUnauthorized();
                                    return;
                                }
                                try {
                                    callback.onReady(buildSyncPlan(events, sessions,
                                            cloudEventIds, readChildIds(sessionSnapshot)));
                                } catch (IllegalStateException exception) {
                                    callback.onInvalidLocalData();
                                }
                            }

                            @Override
                            public void onCancelled(DatabaseError error) {
                                callback.onFailure(error);
                            }
                        });
            }

            @Override
            public void onCancelled(DatabaseError error) {
                callback.onFailure(error);
            }
        });
    }

    static void upload(String databaseUrl, String authorizedUid, SyncPlan plan,
                       UploadCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || !authorizedUid.equals(user.getUid())) {
            callback.onUnauthorized();
            return;
        }

        if (plan.updates.isEmpty()) {
            callback.onSuccess();
            return;
        }

        FirebaseDatabase.getInstance(databaseUrl).getReference()
                .updateChildren(plan.updates, (error, reference) -> {
                    if (error == null) {
                        callback.onSuccess();
                    } else {
                        callback.onFailure(error);
                    }
                });
    }

    static SyncPlan buildSyncPlan(List<Event> events, List<Session> sessions,
                                  Set<String> cloudEventIds, Set<String> cloudSessionIds) {
        Map<String, Object> updates = new LinkedHashMap<>();
        Set<String> localEventIds = new HashSet<>();
        Set<String> localSessionIds = new HashSet<>();

        for (Event event : events) {
            String id = String.valueOf(event.getId());
            localEventIds.add(id);
            updates.put("events/" + id, eventToMap(event));
        }
        for (Session session : sessions) {
            String id = String.valueOf(session.getId());
            if (!localEventIds.contains(String.valueOf(session.getEventId()))) {
                throw new IllegalStateException("A session has no matching local event.");
            }
            localSessionIds.add(id);
            updates.put("sessions/" + id, sessionToMap(session));
        }

        int eventsToDelete = addCloudRemovals(updates, "events", cloudEventIds, localEventIds);
        int sessionsToDelete = addCloudRemovals(
                updates, "sessions", cloudSessionIds, localSessionIds);
        return new SyncPlan(updates, events.size(), sessions.size(),
                eventsToDelete, sessionsToDelete);
    }

    private static int addCloudRemovals(Map<String, Object> updates, String path,
                                        Set<String> cloudIds, Set<String> localIds) {
        int deleteCount = 0;
        for (String cloudId : cloudIds) {
            if (!localIds.contains(cloudId)) {
                updates.put(path + "/" + cloudId, null);
                deleteCount++;
            }
        }
        return deleteCount;
    }

    private static Set<String> readChildIds(DataSnapshot snapshot) {
        Set<String> ids = new HashSet<>();
        for (DataSnapshot child : snapshot.getChildren()) {
            if (child.getKey() != null) {
                ids.add(child.getKey());
            }
        }
        return ids;
    }

    static Map<String, Object> eventToMap(Event event) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("id", event.getId());
        values.put("name", event.getName());
        values.put("date", event.getDate());
        values.put("location", event.getLocation());
        values.put("organiser", event.getOrganiser());
        values.put("type", event.getType());
        values.put("status", event.getStatus());
        values.put("description", event.getDescription());
        values.put("contactEmail", event.getContactEmail());
        values.put("contactPhone", event.getContactPhone());
        return values;
    }

    static Map<String, Object> sessionToMap(Session session) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("id", session.getId());
        values.put("eventId", session.getEventId());
        values.put("name", session.getName());
        values.put("time", session.getTime());
        values.put("speaker", session.getSpeaker());
        values.put("room", session.getRoom());
        values.put("type", session.getType());
        values.put("description", session.getDescription());
        return values;
    }
}
