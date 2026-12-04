# Shared Firebase Data Contract

## 1. Purpose

This document defines the exact Firebase Realtime Database structure shared by EventManagerAdmin and EventManagerUser.

The Admin application is the authoritative writer. The User application has read-only access. The SQLite integer IDs are retained in Firebase so that Admin and User applications refer to the same event and session records.

## 2. Database paths

Only these top-level nodes are used:

- `/events`
- `/sessions`

User application requests:

```text
GET {DatabaseUrl}/events.json
GET {DatabaseUrl}/sessions.json
```

The database URL is not configured in the planning stage.

## 3. Complete Firebase structure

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

## 4. Event fields

### Events object key

- Firebase key: string representation of the SQLite integer event ID.
- Example: event ID `1` has key `"1"`.
- Do not use a Firebase push key.

### Event object fields

| Firebase property | JSON type | C# property convention | Required | Format or allowed values |
|---|---|---|---|---|
| `id` | Integer | `Id` | Yes | SQLite event integer ID |
| `name` | String | `Name` | Yes | Non-empty event name |
| `date` | String | `Date` | Yes | `dd/MM/yyyy` |
| `location` | String | `Location` | Yes | Non-empty location |
| `organiser` | String | `Organiser` | Yes | Non-empty organiser |
| `type` | String | `Type` | Yes | `Conference`, `Workshop`, `Seminar`, `Social`, `Other` |
| `status` | String | `Status` | Yes | `Upcoming`, `Completed`, `Cancelled` |
| `description` | String | `Description` | Optional | Empty string when not provided |
| `contactEmail` | String | `ContactEmail` | Optional | Empty string when not provided; valid email if supplied |
| `contactPhone` | String | `ContactPhone` | Optional | Empty string when not provided; valid phone if supplied |

### Event type values

Only these values are allowed:

- `Conference`
- `Workshop`
- `Seminar`
- `Social`
- `Other`

### Event status values

Only these values are allowed:

- `Upcoming`
- `Completed`
- `Cancelled`

### Event date format

Every event date is stored as a string using:

```text
dd/MM/yyyy
```

Example:

```text
15/12/2026
```

Search and display logic must not silently change this contract format.

## 5. Session fields

### Sessions object key

- Firebase key: string representation of the SQLite integer session ID.
- Example: session ID `1` has key `"1"`.
- Do not use a Firebase push key.

### Session object fields

| Firebase property | JSON type | C# property convention | Required | Format or allowed values |
|---|---|---|---|---|
| `id` | Integer | `Id` | Yes | SQLite session integer ID |
| `eventId` | Integer | `EventId` | Yes | ID of the parent event |
| `name` | String | `Name` | Yes | Non-empty session name |
| `time` | String | `Time` | Yes | `HH:mm` |
| `speaker` | String | `Speaker` | Optional | Empty string when not provided |
| `room` | String | `Room` | Optional | Empty string when not provided |
| `type` | String | `Type` | Yes | See allowed session types below |
| `description` | String | `Description` | Optional | Empty string when not provided |

### Session type values

Only these values are allowed:

- `Workshop`
- `Presentation`
- `Panel Discussion`
- `Networking`
- `Keynote`
- `Others`

### Session time format

Every session time is stored as a string using:

```text
HH:mm
```

Example:

```text
09:00
```

## 6. Relationship rules

- A session belongs to one event through `eventId`.
- The session `eventId` value must match an event `id` value.
- User application session matching is done by comparing integer values, for example:
  `session.EventId == event.Id`.
- A session with an unknown `eventId` must not be displayed under an event.
- Deleting an event in the Admin SQLite database must also delete its associated sessions.
- Complete cloud synchronization must remove stale event/session nodes in the authoritative `/events` and `/sessions` nodes according to the Admin synchronization rules.

## 7. JSON property rules

- Firebase property names are case-sensitive.
- Property names must use camelCase exactly as specified:
  - `contactEmail`
  - `contactPhone`
  - `eventId`
- Do not rename fields to PascalCase or snake_case in Firebase JSON.
- Integers must be JSON numbers, not strings.
- The `id` and `eventId` values must be JSON integers.
- All properties other than `id` and `eventId` are JSON strings.
- Empty optional strings must be `""`, not `null`.
- Do not add unapproved fields.
- Do not add nested data structures that are not shown in this contract.

## 8. Firebase key and ID rules

- `/events` keys are string representations of integer event IDs.
- `/sessions` keys are string representations of integer session IDs.
- `/events/1` and `/sessions/1` therefore mean that key `1` is used for the record whose JSON `id` is `1`.
- Firebase push IDs are prohibited.
- A session key is independent of its event key, but `eventId` links it to the parent event.
- The Admin database is the authority for assigning and preserving integer IDs.
- The User application must not upload or assign IDs.

## 9. C# deserialization rules

Use `Dictionary<string, Event>` and `Dictionary<string, Session>` for Firebase object responses, then convert dictionary values into lists.

For C# property mapping, use `System.Text.Json.Serialization.JsonPropertyName` attributes when needed:

```csharp
[JsonPropertyName("contactEmail")]
public string ContactEmail { get; set; } = "";

[JsonPropertyName("eventId")]
public int EventId { get; set; }
```

The User application should:

- Use HttpClient for GET requests.
- Use System.Text.Json for deserialization.
- Request `/events.json` and `/sessions.json` separately or in a predictable sequence.
- Handle a `null` or empty JSON response as no records.
- Handle missing optional fields safely by assigning empty strings.
- Handle invalid JSON, HTTP failures and network failures.
- Not rely on the Firebase dictionary key for the record ID; use the contract `id` field.

## 10. Admin synchronization rules

The Admin application must:

- Use SQLite as the primary local database.
- Upload events and associated sessions to Firebase.
- Preserve Firebase integer IDs represented as string keys.
- Use complete, atomic updates of the `/events` and `/sessions` nodes during synchronization.
- Prevent duplicate cloud event or session records.
- Sync additions, updates and deletions.
- Keep failed changes pending for later retry.
- Check internet connectivity before uploading.
- Keep local SQLite data available offline.
- Display synchronization success or failure.
- Do not overwrite unrelated Firebase nodes.
- Restrict writes to the authorised Admin account or dedicated admin access.
- Never permit unrestricted public write access.

This contract assumes one authoritative Admin database.

## 11. User application rules

The User application:

- Has read-only access to `/events` and `/sessions`.
- Must not create, edit or delete cloud events.
- Must not create, edit or delete cloud sessions.
- Must not upload favourites.
- Stores favourite event IDs locally using MAUI Preferences.
- Prevents duplicate favourite IDs locally.
- Removes or hides favourites whose event records no longer exist in the current cloud event list.
- Does not require a user account for local favourites.
- Must not display sample data silently after a real Firebase request failure.

## 12. Optional text values

Optional event fields:

- `description`
- `contactEmail`
- `contactPhone`

Optional session fields:

- `speaker`
- `room`
- `description`

When no value is provided, these fields must be empty strings:

```json
"description": "",
"contactEmail": "",
"contactPhone": ""
```

Applications must not infer that optional fields are absent; an empty string is the shared contract representation.

## 13. Search and display format

- Event name search may use partial and case-insensitive matching.
- Event date search uses exact `dd/MM/yyyy` matching.
- Session search within an event uses the session `name` and `description` fields.
- Event status is displayed using the exact allowed status values.
- Event type and session type are displayed using the exact allowed type values.
- Invalid dates or times must not be treated as valid contract data.

## 14. Security and credentials

- Firebase configuration and database URL are supplied later.
- Do not hardcode private credentials or admin passwords in source code.
- Do not configure Firebase in the planning stage.
- Firebase write access must be restricted to the authorised Admin account.
- Public write access must not be used.
- Firebase rules and authentication configuration are separate implementation tasks.

## 15. Fictional sample data

Before Firebase integration, the User application may use fictional events and sessions in a separate sample-data class.

Sample data must:

- Follow this exact JSON field structure.
- Use string keys and integer `id`/`eventId` values when represented in C# or JSON.
- Use valid event date and session time formats.
- Use only allowed event statuses and types.
- Use only allowed session types.
- Use empty strings for optional fields that have no value.
- Use no push IDs or unapproved fields.

Sample data must be removed from the normal application flow after real Firebase integration and must not be displayed silently after a network failure.
