# Shared Event and Session Data Contract

This contract is shared by EventManagerAdmin (native Android, Java) and EventManagerUser (.NET MAUI, C#). Property names are case-sensitive. The Admin application writes the authoritative cloud data; the User application reads event and session data only.

## Exact JSON Structure

```json
{
  "events": {
    "1": {
      "id": 1,
      "name": "Technology Conference",
      "date": "15/12/2026",
      "location": "Ho Chi Minh City",
      "organiser": "IT Department",
      "type": "Conference",
      "status": "Upcoming",
      "description": "A technology conference.",
      "contactEmail": "event@example.com",
      "contactPhone": "0901234567"
    }
  },
  "sessions": {
    "1": {
      "id": 1,
      "eventId": 1,
      "name": "Introduction to Technology",
      "time": "09:00",
      "speaker": "John Smith",
      "room": "Room A",
      "type": "Presentation",
      "description": "Opening session."
    }
  }
}
```

The example values illustrate the data shape. The strings shown are not fixed values.

## Firebase Paths and Record Keys

- Event records are stored under `/events`.
- Session records are stored under `/sessions`.
- Each Firebase record key is the string representation of its SQLite integer ID.
- Do not use Firebase push IDs.
- `id` and `eventId` are JSON integers, not strings.
- The database is based on one authoritative Admin database; this ID strategy is not intended for multiple independent Admin databases generating colliding IDs.

## Event Record Fields

| JSON property | Type | Required/optional | Rules |
|---|---|---|---|
| `id` | integer | Required | SQLite event ID; also represented as the Firebase key string. |
| `name` | string | Required | Event name. |
| `date` | string | Required | Format `dd/MM/yyyy`. |
| `location` | string | Required | Event location. |
| `organiser` | string | Required | Event organiser. |
| `type` | string | Required | One of the allowed event types below. |
| `status` | string | Required | One of the allowed event statuses below. |
| `description` | string | Optional content | Include the property; use an empty string when no value is provided. |
| `contactEmail` | string | Optional content | Include the property; use an empty string when no value is provided. |
| `contactPhone` | string | Optional content | Include the property; use an empty string when no value is provided. |

Allowed event types, with exact spelling and case:

- `Conference`
- `Workshop`
- `Seminar`
- `Social`
- `Other`

Allowed event statuses, with exact spelling and case:

- `Upcoming`
- `Completed`
- `Cancelled`

## Session Record Fields

| JSON property | Type | Required/optional | Rules |
|---|---|---|---|
| `id` | integer | Required | SQLite session ID; also represented as the Firebase key string. |
| `eventId` | integer | Required | ID of the associated event. |
| `name` | string | Required | Session name. |
| `time` | string | Required | 24-hour format `HH:mm`. |
| `speaker` | string | Optional content | Include the property; use an empty string when no value is provided. |
| `room` | string | Optional content | Include the property; use an empty string when no value is provided. |
| `type` | string | Required | One of the allowed session types below. |
| `description` | string | Optional content | Include the property; use an empty string when no value is provided. |

Allowed session types, with exact spelling and case:

- `Workshop`
- `Presentation`
- `Panel Discussion`
- `Networking`
- `Keynote`
- `Others`

No separate session date, start-time, or end-time fields are part of this contract.

## Type and Formatting Rules

- JSON property names must match the contract exactly, including camelCase and capitalization.
- `id` and `eventId` are integers in JSON.
- All non-ID values are strings.
- Optional text fields remain present in the JSON record and use `""` when no value is provided.
- Event dates use `dd/MM/yyyy`.
- Session times use `HH:mm` in 24-hour time.
- Do not add fields that are not listed in this contract.
- Do not rename, change the type of, or change the allowed values of a shared field without an agreed contract update.

## Synchronization and Access Rules

- SQLite is the primary local database in EventManagerAdmin.
- Firebase Realtime Database paths are `/events` and `/sessions`.
- EventManagerAdmin uses Firebase Authentication with a dedicated authorised admin account for writes.
- Do not hardcode passwords or service-account credentials.
- Firebase write access must be limited to the authorised Admin; never use unrestricted public write rules.
- EventManagerUser has read-only access to cloud events and sessions.
- User favourites are stored locally in EventManagerUser and are not uploaded.
- EventManagerAdmin checks internet connectivity before synchronization and keeps local data available offline.
- Synchronization replaces the complete authoritative events and sessions data sets together in one atomic operation. Use SQLite IDs as string Firebase keys, so retrying the same snapshot does not create duplicates.
- Scope the atomic operation to the `/events` and `/sessions` nodes only. Do not overwrite the Firebase root or unrelated nodes.
- Keep failed changes pending for retry and report synchronization success or failure to the admin.
- Firebase configuration is not part of this planning phase and must wait until it is provided for implementation.

## SQLite Mapping Notes

The SQLite database is `events.db`, currently version 3, with `events` and `sessions` tables. Version 2 adds event `description`, `contact_email`, and `contact_phone`; the migration from version 1 uses `ALTER TABLE` and preserves existing records. Version 3 adds `sessions` with `event_id` referencing `events(id)` using `ON DELETE CASCADE`. The migration applies version 2 and then version 3 when upgrading directly from version 1. SQLite foreign-key enforcement is enabled. SQLite may use snake_case column names, but mapping to Firebase must use the exact camelCase properties in this document. Optional text fields default to empty strings.
