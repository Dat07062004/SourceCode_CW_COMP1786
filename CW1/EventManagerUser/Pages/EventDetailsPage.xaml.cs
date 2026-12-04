using EventManagerUser.Models;

namespace EventManagerUser.Pages
{
    public partial class EventDetailsPage : ContentPage, IQueryAttributable
    {
        private Event? selectedEvent;
        private List<Session> downloadedSessions = new List<Session>();

        public EventDetailsPage()
        {
            InitializeComponent();
        }

        public void ApplyQueryAttributes(IDictionary<string, object> query)
        {
            if (query.TryGetValue("SelectedEvent", out object? value) && value is Event eventData)
            {
                selectedEvent = eventData;
                downloadedSessions = query.TryGetValue("SelectedSessions", out object? sessionsValue)
                    && sessionsValue is List<Session> sessionList
                    ? sessionList
                    : new List<Session>();
                BindingContext = selectedEvent;
                DetailsLayout.IsVisible = true;
                MissingEventLayout.IsVisible = false;
                LoadSessions(selectedEvent.Id);
            }
            else
            {
                selectedEvent = null;
                BindingContext = null;
                DetailsLayout.IsVisible = false;
                MissingEventLayout.IsVisible = true;
                SessionItemsLayout.Children.Clear();
                SessionCountLabel.Text = "0 Sessions";
                EmptySessionsLabel.IsVisible = false;
            }
        }

        private void LoadSessions(int eventId)
        {
            List<Session> eventSessions = new List<Session>();
            foreach (Session sessionItem in downloadedSessions)
            {
                if (sessionItem.EventId == eventId)
                {
                    eventSessions.Add(sessionItem);
                }
            }

            eventSessions.Sort((firstSession, secondSession) =>
                string.Compare(firstSession.Time, secondSession.Time, StringComparison.Ordinal));

            SessionCountLabel.Text = eventSessions.Count == 1
                ? $"{eventSessions.Count} Session"
                : $"{eventSessions.Count} Sessions";
            EmptySessionsLabel.IsVisible = eventSessions.Count == 0;
            BindableLayout.SetItemsSource(SessionItemsLayout, eventSessions);
        }

        private async void OnViewSessionClicked(object? sender, EventArgs e)
        {
            if (selectedEvent == null)
            {
                await DisplayAlertAsync("Session Details", "Event information is unavailable.", "Close");
                return;
            }

            if (sender is Button button && button.CommandParameter is Session selectedSession)
            {
                await Shell.Current.GoToAsync(nameof(SessionDetailsPage), new Dictionary<string, object>
                {
                    ["SelectedEvent"] = selectedEvent,
                    ["SelectedSession"] = selectedSession
                });
            }
            else
            {
                await DisplayAlertAsync("Session Details", "Session information is unavailable.", "Close");
            }
        }

        private async void OnBackClicked(object? sender, EventArgs e)
        {
            await Shell.Current.GoToAsync("..");
        }
    }
}
