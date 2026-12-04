package com.example.eventmanager;

public class Event {
    private final int id;
    private final String name;
    private final String date;
    private final String location;
    private final String organiser;
    private final String type;
    private final String status;
    private String description;
    private String contactEmail;
    private String contactPhone;

    // Existing Exercise 2 constructor: preserve compatibility before SQLite is connected.
    public Event(String name, String date, String location, String organiser, String type) {
        this(0, name, date, location, organiser, type, "Upcoming");
    }

    public Event(String name, String date, String location, String organiser, String type,
                 String description, String contactEmail, String contactPhone) {
        this(0, name, date, location, organiser, type, "Upcoming",
                description, contactEmail, contactPhone);
    }

    public Event(int id, String name, String date, String location,
                 String organiser, String type, String status) {
        this(id, name, date, location, organiser, type, status, "", "", "");
    }

    public Event(int id, String name, String date, String location,
                 String organiser, String type, String status,
                 String description, String contactEmail, String contactPhone) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.location = location;
        this.organiser = organiser;
        this.type = type;
        this.status = status;
        this.description = description == null ? "" : description;
        this.contactEmail = contactEmail == null ? "" : contactEmail;
        this.contactPhone = contactPhone == null ? "" : contactPhone;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDate() {
        return date;
    }

    public String getLocation() {
        return location;
    }

    public String getOrganiser() {
        return organiser;
    }

    public String getType() {
        return type;
    }

    public String getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail == null ? "" : contactEmail;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone == null ? "" : contactPhone;
    }
}
