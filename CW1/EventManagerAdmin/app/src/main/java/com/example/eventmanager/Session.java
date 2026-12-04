package com.example.eventmanager;

public class Session {
    private int id;
    private int eventId;
    private String name;
    private String time;
    private String speaker;
    private String room;
    private String type;
    private String description;

    public Session(int eventId, String name, String time, String type) {
        this(0, eventId, name, time, "", "", type, "");
    }

    public Session(int eventId, String name, String time,
                   String speaker, String room, String type, String description) {
        this(0, eventId, name, time, speaker, room, type, description);
    }

    public Session(int id, int eventId, String name, String time,
                   String speaker, String room, String type, String description) {
        this.id = id;
        this.eventId = eventId;
        this.name = name;
        this.time = time;
        this.speaker = optionalText(speaker);
        this.room = optionalText(room);
        this.type = type;
        this.description = optionalText(description);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getSpeaker() {
        return speaker;
    }

    public void setSpeaker(String speaker) {
        this.speaker = optionalText(speaker);
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = optionalText(room);
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = optionalText(description);
    }

    private String optionalText(String value) {
        return value == null ? "" : value;
    }
}
