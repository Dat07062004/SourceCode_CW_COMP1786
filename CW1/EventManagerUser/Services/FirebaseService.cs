using System.Text.Json;
using EventManagerUser.Models;

namespace EventManagerUser.Services
{
    public class FirebaseService
    {
        private const string DatabaseUrl = "https://eventmanagercw1-58cc2-default-rtdb.asia-southeast1.firebasedatabase.app";
        private static readonly HttpClient httpClient = new HttpClient
        {
            Timeout = TimeSpan.FromSeconds(15)
        };

        public async Task<List<Event>> GetEventsAsync()
        {
            string json = await GetJsonAsync($"{DatabaseUrl}/events.json");
            return ParseEvents(json);
        }

        public async Task<List<Session>> GetSessionsAsync()
        {
            string json = await GetJsonAsync($"{DatabaseUrl}/sessions.json");
            return ParseSessions(json);
        }

        private async Task<string> GetJsonAsync(string endpoint)
        {
            using HttpResponseMessage response = await httpClient.GetAsync(endpoint);
            response.EnsureSuccessStatusCode();
            return await response.Content.ReadAsStringAsync();
        }

        private List<Event> ParseEvents(string json)
        {
            List<Event> events = new List<Event>();

            if (string.IsNullOrWhiteSpace(json))
            {
                return events;
            }

            using JsonDocument document = JsonDocument.Parse(json);
            JsonElement root = document.RootElement;

            if (root.ValueKind == JsonValueKind.Null)
            {
                return events;
            }

            if (root.ValueKind == JsonValueKind.Array)
            {
                foreach (JsonElement element in root.EnumerateArray())
                {
                    if (element.ValueKind == JsonValueKind.Null)
                    {
                        continue;
                    }

                    Event? eventItem = JsonSerializer.Deserialize<Event>(element.GetRawText());
                    if (eventItem == null || eventItem.Id <= 0)
                    {
                        throw new JsonException("An event record has no valid numeric ID.");
                    }

                    eventItem.Description ??= "";
                    eventItem.ContactEmail ??= "";
                    eventItem.ContactPhone ??= "";
                    events.Add(eventItem);
                }

                return events;
            }

            if (root.ValueKind == JsonValueKind.Object)
            {
                foreach (JsonProperty property in root.EnumerateObject())
                {
                    if (property.Value.ValueKind == JsonValueKind.Null)
                    {
                        continue;
                    }

                    if (!int.TryParse(property.Name, out int keyId))
                    {
                        throw new JsonException("An event database key is not a numeric ID.");
                    }

                    Event? eventItem = JsonSerializer.Deserialize<Event>(property.Value.GetRawText());
                    if (eventItem == null || eventItem.Id <= 0 || eventItem.Id != keyId)
                    {
                        throw new JsonException("An event ID does not match its database key.");
                    }

                    eventItem.Description ??= "";
                    eventItem.ContactEmail ??= "";
                    eventItem.ContactPhone ??= "";
                    events.Add(eventItem);
                }

                return events;
            }

            throw new JsonException("The events response must be a JSON object or array.");
        }

        private List<Session> ParseSessions(string json)
        {
            List<Session> sessions = new List<Session>();

            if (string.IsNullOrWhiteSpace(json))
            {
                return sessions;
            }

            using JsonDocument document = JsonDocument.Parse(json);
            JsonElement root = document.RootElement;

            if (root.ValueKind == JsonValueKind.Null)
            {
                return sessions;
            }

            if (root.ValueKind == JsonValueKind.Array)
            {
                foreach (JsonElement element in root.EnumerateArray())
                {
                    if (element.ValueKind == JsonValueKind.Null)
                    {
                        continue;
                    }

                    Session? sessionItem = JsonSerializer.Deserialize<Session>(element.GetRawText());
                    if (sessionItem == null || sessionItem.Id <= 0)
                    {
                        throw new JsonException("A session record has no valid numeric ID.");
                    }

                    sessionItem.Speaker ??= "";
                    sessionItem.Room ??= "";
                    sessionItem.Description ??= "";
                    sessions.Add(sessionItem);
                }

                return sessions;
            }

            if (root.ValueKind == JsonValueKind.Object)
            {
                foreach (JsonProperty property in root.EnumerateObject())
                {
                    if (property.Value.ValueKind == JsonValueKind.Null)
                    {
                        continue;
                    }

                    if (!int.TryParse(property.Name, out int keyId))
                    {
                        throw new JsonException("A session database key is not a numeric ID.");
                    }

                    Session? sessionItem = JsonSerializer.Deserialize<Session>(property.Value.GetRawText());
                    if (sessionItem == null || sessionItem.Id <= 0 || sessionItem.Id != keyId)
                    {
                        throw new JsonException("A session ID does not match its database key.");
                    }

                    sessionItem.Speaker ??= "";
                    sessionItem.Room ??= "";
                    sessionItem.Description ??= "";
                    sessions.Add(sessionItem);
                }

                return sessions;
            }

            throw new JsonException("The sessions response must be a JSON object or array.");
        }
    }
}
