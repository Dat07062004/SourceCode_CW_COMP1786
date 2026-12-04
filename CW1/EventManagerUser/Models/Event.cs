using System.Text.Json.Serialization;

namespace EventManagerUser.Models
{
    public class Event
    {
        [JsonPropertyName("id")]
        public int Id { get; set; }

        [JsonPropertyName("name")]
        public string Name { get; set; } = "";

        [JsonPropertyName("date")]
        public string Date { get; set; } = "";

        [JsonPropertyName("location")]
        public string Location { get; set; } = "";

        [JsonPropertyName("organiser")]
        public string Organiser { get; set; } = "";

        [JsonPropertyName("type")]
        public string Type { get; set; } = "";

        [JsonPropertyName("status")]
        public string Status { get; set; } = "";

        [JsonPropertyName("description")]
        public string Description { get; set; } = "";

        [JsonPropertyName("contactEmail")]
        public string ContactEmail { get; set; } = "";

        [JsonPropertyName("contactPhone")]
        public string ContactPhone { get; set; } = "";
    }
}
