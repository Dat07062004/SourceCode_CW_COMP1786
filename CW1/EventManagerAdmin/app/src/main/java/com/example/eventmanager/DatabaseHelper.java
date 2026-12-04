package com.example.eventmanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "events.db";
    public static final int DATABASE_VERSION = 3;
    public static final String TABLE_EVENTS = "events";
    public static final String TABLE_SESSIONS = "sessions";

    public static final String COLUMN_ID = "id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_DATE = "date";
    public static final String COLUMN_LOCATION = "location";
    public static final String COLUMN_ORGANISER = "organiser";
    public static final String COLUMN_TYPE = "type";
    public static final String COLUMN_STATUS = "status";
    public static final String COLUMN_DESCRIPTION = "description";
    public static final String COLUMN_CONTACT_EMAIL = "contact_email";
    public static final String COLUMN_CONTACT_PHONE = "contact_phone";
    public static final String COLUMN_EVENT_ID = "event_id";
    public static final String COLUMN_SESSION_NAME = "name";
    public static final String COLUMN_SESSION_TIME = "time";
    public static final String COLUMN_SESSION_SPEAKER = "speaker";
    public static final String COLUMN_SESSION_ROOM = "room";
    public static final String COLUMN_SESSION_TYPE = "type";
    public static final String COLUMN_SESSION_DESCRIPTION = "description";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_EVENTS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NAME + " TEXT NOT NULL, "
                + COLUMN_DATE + " TEXT NOT NULL, "
                + COLUMN_LOCATION + " TEXT NOT NULL, "
                + COLUMN_ORGANISER + " TEXT NOT NULL, "
                + COLUMN_TYPE + " TEXT NOT NULL, "
                + COLUMN_STATUS + " TEXT NOT NULL, "
                + COLUMN_DESCRIPTION + " TEXT DEFAULT '', "
                + COLUMN_CONTACT_EMAIL + " TEXT DEFAULT '', "
                + COLUMN_CONTACT_PHONE + " TEXT DEFAULT '')";
        db.execSQL(createTable);
        createSessionsTable(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2 && newVersion >= 2) {
            db.execSQL("ALTER TABLE " + TABLE_EVENTS + " ADD COLUMN "
                    + COLUMN_DESCRIPTION + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_EVENTS + " ADD COLUMN "
                    + COLUMN_CONTACT_EMAIL + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_EVENTS + " ADD COLUMN "
                    + COLUMN_CONTACT_PHONE + " TEXT DEFAULT ''");
        }
        if (oldVersion < 3 && newVersion >= 3) {
            createSessionsTable(db);
        }
    }

    public long insertEvent(Event event) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = eventValues(event);
        return db.insert(TABLE_EVENTS, null, values);
    }

    public ArrayList<Event> getAllEvents() {
        ArrayList<Event> events = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_EVENTS,
                null,
                null,
                null,
                null,
                null,
                COLUMN_ID + " ASC"
        );

        try {
            if (cursor.moveToFirst()) {
                do {
                    events.add(eventFromCursor(cursor));
                } while (cursor.moveToNext());
            }
        } finally {
            cursor.close();
        }
        return events;
    }

    public Event getEventById(int id) {
        SQLiteDatabase db = getReadableDatabase();
        String selection = COLUMN_ID + " = ?";
        String[] selectionArgs = new String[]{String.valueOf(id)};
        Cursor cursor = db.query(
                TABLE_EVENTS,
                null,
                selection,
                selectionArgs,
                null,
                null,
                null
        );

        try {
            if (cursor.moveToFirst()) {
                return eventFromCursor(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    public boolean eventExists(String name, String date, int excludedEventId) {
        SQLiteDatabase db = getReadableDatabase();
        String selection = "LOWER(TRIM(" + COLUMN_NAME + ")) = LOWER(?) AND "
                + COLUMN_DATE + " = ?";
        String[] selectionArgs;
        if (excludedEventId >= 0) {
            selection += " AND " + COLUMN_ID + " != ?";
            selectionArgs = new String[]{
                    name.trim(),
                    date.trim(),
                    String.valueOf(excludedEventId)
            };
        } else {
            selectionArgs = new String[]{name.trim(), date.trim()};
        }

        Cursor cursor = db.query(
                TABLE_EVENTS,
                new String[]{COLUMN_ID},
                selection,
                selectionArgs,
                null,
                null,
                null
        );
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    public int updateEvent(Event event) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = eventValues(event);
        String whereClause = COLUMN_ID + " = ?";
        String[] whereArgs = new String[]{String.valueOf(event.getId())};
        return db.update(TABLE_EVENTS, values, whereClause, whereArgs);
    }

    public int deleteEvent(int id) {
        SQLiteDatabase db = getWritableDatabase();
        String whereClause = COLUMN_ID + " = ?";
        String[] whereArgs = new String[]{String.valueOf(id)};
        return db.delete(TABLE_EVENTS, whereClause, whereArgs);
    }

    public long insertSession(Session session) {
        if (!eventExists(session.getEventId())) {
            return -1;
        }
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(TABLE_SESSIONS, null, sessionValues(session));
    }

    public ArrayList<Session> getSessionsForEvent(int eventId) {
        ArrayList<Session> sessions = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_SESSIONS,
                null,
                COLUMN_EVENT_ID + " = ?",
                new String[]{String.valueOf(eventId)},
                null,
                null,
                COLUMN_SESSION_TIME + " ASC, " + COLUMN_ID + " ASC"
        );

        try {
            if (cursor.moveToFirst()) {
                do {
                    sessions.add(sessionFromCursor(cursor));
                } while (cursor.moveToNext());
            }
        } finally {
            cursor.close();
        }
        return sessions;
    }

    public ArrayList<Session> getAllSessions() {
        ArrayList<Session> sessions = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_SESSIONS,
                null,
                null,
                null,
                null,
                null,
                COLUMN_EVENT_ID + " ASC, " + COLUMN_SESSION_TIME + " ASC, "
                        + COLUMN_ID + " ASC"
        );

        try {
            if (cursor.moveToFirst()) {
                do {
                    sessions.add(sessionFromCursor(cursor));
                } while (cursor.moveToNext());
            }
        } finally {
            cursor.close();
        }
        return sessions;
    }

    public int getSessionCountForEvent(int eventId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_SESSIONS + " WHERE "
                        + COLUMN_EVENT_ID + " = ?",
                new String[]{String.valueOf(eventId)}
        );
        try {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        } finally {
            cursor.close();
        }
        return 0;
    }

    public Session getSessionById(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_SESSIONS,
                null,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        );

        try {
            if (cursor.moveToFirst()) {
                return sessionFromCursor(cursor);
            }
        } finally {
            cursor.close();
        }
        return null;
    }

    public int updateSession(Session session) {
        SQLiteDatabase db = getWritableDatabase();
        return db.update(
                TABLE_SESSIONS,
                sessionValues(session),
                COLUMN_ID + " = ? AND " + COLUMN_EVENT_ID + " = ?",
                new String[]{
                        String.valueOf(session.getId()),
                        String.valueOf(session.getEventId())
                }
        );
    }

    public int deleteSession(int id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                TABLE_SESSIONS,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public boolean eventExists(int eventId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_EVENTS,
                new String[]{COLUMN_ID},
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(eventId)},
                null,
                null,
                null
        );
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    private void createSessionsTable(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_SESSIONS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_EVENT_ID + " INTEGER NOT NULL, "
                + COLUMN_SESSION_NAME + " TEXT NOT NULL, "
                + COLUMN_SESSION_TIME + " TEXT NOT NULL, "
                + COLUMN_SESSION_SPEAKER + " TEXT DEFAULT '', "
                + COLUMN_SESSION_ROOM + " TEXT DEFAULT '', "
                + COLUMN_SESSION_TYPE + " TEXT NOT NULL, "
                + COLUMN_SESSION_DESCRIPTION + " TEXT DEFAULT '', "
                + "FOREIGN KEY (" + COLUMN_EVENT_ID + ") REFERENCES "
                + TABLE_EVENTS + "(" + COLUMN_ID + ") ON DELETE CASCADE)";
        db.execSQL(createTable);
    }

    private ContentValues eventValues(Event event) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_NAME, event.getName());
        values.put(COLUMN_DATE, event.getDate());
        values.put(COLUMN_LOCATION, event.getLocation());
        values.put(COLUMN_ORGANISER, event.getOrganiser());
        values.put(COLUMN_TYPE, event.getType());
        values.put(COLUMN_STATUS, event.getStatus());
        values.put(COLUMN_DESCRIPTION, event.getDescription());
        values.put(COLUMN_CONTACT_EMAIL, event.getContactEmail());
        values.put(COLUMN_CONTACT_PHONE, event.getContactPhone());
        return values;
    }

    private ContentValues sessionValues(Session session) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_EVENT_ID, session.getEventId());
        values.put(COLUMN_SESSION_NAME, session.getName());
        values.put(COLUMN_SESSION_TIME, session.getTime());
        values.put(COLUMN_SESSION_SPEAKER, session.getSpeaker());
        values.put(COLUMN_SESSION_ROOM, session.getRoom());
        values.put(COLUMN_SESSION_TYPE, session.getType());
        values.put(COLUMN_SESSION_DESCRIPTION, session.getDescription());
        return values;
    }

    private Event eventFromCursor(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DATE));
        String location = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_LOCATION));
        String organiser = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ORGANISER));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TYPE));
        String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION));
        String contactEmail = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTACT_EMAIL));
        String contactPhone = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTACT_PHONE));

        return new Event(id, name, date, location, organiser, type, status,
                description, contactEmail, contactPhone);
    }

    private Session sessionFromCursor(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
        int eventId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_EVENT_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_NAME));
        String time = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_TIME));
        String speaker = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_SPEAKER));
        String room = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_ROOM));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_TYPE));
        String description = cursor.getString(
                cursor.getColumnIndexOrThrow(COLUMN_SESSION_DESCRIPTION));
        return new Session(id, eventId, name, time, speaker, room, type, description);
    }
}
