using EventManagerUser.Models;

namespace EventManagerUser.Services
{
    public class SampleData
    {
        public List<Event> GetEvents()
        {
            return new List<Event>
            {
                new Event
                {
                    Id = 1,
                    Name = "Technology Conference",
                    Date = "15/12/2026",
                    Location = "Ho Chi Minh City",
                    Organiser = "IT Department",
                    Type = "Conference",
                    Status = "Upcoming",
                    Description = "A technology conference for students and professionals.",
                    ContactEmail = "technology@example.com",
                    ContactPhone = "0901234567"
                },
                new Event
                {
                    Id = 2,
                    Name = "Software Workshop",
                    Date = "20/11/2026",
                    Location = "University Technology Lab",
                    Organiser = "Computer Science Faculty",
                    Type = "Workshop",
                    Status = "Completed",
                    Description = "A practical workshop for software development students.",
                    ContactEmail = "workshop@example.com",
                    ContactPhone = "0912345678"
                },
                new Event
                {
                    Id = 3,
                    Name = "University Networking Event",
                    Date = "10/01/2027",
                    Location = "University Main Hall",
                    Organiser = "Student Support Office",
                    Type = "Social",
                    Status = "Cancelled",
                    Description = "A university event for students to meet local employers.",
                    ContactEmail = "networking@example.com",
                    ContactPhone = "0923456789"
                }
            };
        }

        public List<Session> GetSessions()
        {
            return new List<Session>
            {
                new Session
                {
                    Id = 1,
                    EventId = 1,
                    Name = "Opening Presentation",
                    Time = "09:00",
                    Speaker = "John Smith",
                    Room = "Room A",
                    Type = "Presentation",
                    Description = "Welcome to the conference."
                },
                new Session
                {
                    Id = 2,
                    EventId = 1,
                    Name = "AI Workshop",
                    Time = "10:30",
                    Speaker = "David Lee",
                    Room = "Room B",
                    Type = "Workshop",
                    Description = "Introduction to artificial intelligence."
                },
                new Session
                {
                    Id = 3,
                    EventId = 1,
                    Name = "Panel Discussion",
                    Time = "14:00",
                    Speaker = "Sarah Brown",
                    Room = "Main Hall",
                    Type = "Panel Discussion",
                    Description = "Discussion about technology."
                },
                new Session
                {
                    Id = 4,
                    EventId = 2,
                    Name = "Software Design Workshop",
                    Time = "10:00",
                    Speaker = "David Nguyen",
                    Room = "Lab 2",
                    Type = "Workshop",
                    Description = "Practice with simple software design activities."
                },
                new Session
                {
                    Id = 5,
                    EventId = 2,
                    Name = "Project Feedback Panel",
                    Time = "13:30",
                    Speaker = "Lisa Tran",
                    Room = "Room B",
                    Type = "Panel Discussion",
                    Description = "Student teams receive practical project feedback."
                }
            };
        }

        public List<Session> GetSessionsForEvent(int eventId)
        {
            List<Session> eventSessions = new List<Session>();
            List<Session> allSessions = GetSessions();

            foreach (Session session in allSessions)
            {
                if (session.EventId == eventId)
                {
                    eventSessions.Add(session);
                }
            }

            eventSessions.Sort((first, second) =>
                string.Compare(first.Time, second.Time, StringComparison.Ordinal));

            return eventSessions;
        }
    }
}
