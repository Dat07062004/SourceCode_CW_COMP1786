using EventManagerUser.Models;

namespace EventManagerUser.Pages
{
    public partial class SessionDetailsPage : ContentPage, IQueryAttributable
    {
        public SessionDetailsPage()
        {
            InitializeComponent();
        }

        public void ApplyQueryAttributes(IDictionary<string, object> query)
        {
            Event? selectedEvent = null;
            Session? selectedSession = null;

            if (query.TryGetValue("SelectedEvent", out object? eventValue) && eventValue is Event eventData)
            {
                selectedEvent = eventData;
            }

            if (query.TryGetValue("SelectedSession", out object? sessionValue) && sessionValue is Session sessionData)
            {
                selectedSession = sessionData;
            }

            if (selectedEvent != null && selectedSession != null)
            {
                ParentEventNameLabel.Text = selectedEvent.Name;
                ParentEventDateLabel.Text = selectedEvent.Date;
                BindingContext = selectedSession;
                SessionLayout.IsVisible = true;
                MissingSessionLayout.IsVisible = false;
            }
            else
            {
                BindingContext = null;
                SessionLayout.IsVisible = false;
                MissingSessionLayout.IsVisible = true;
            }
        }

        private async void OnBackClicked(object? sender, EventArgs e)
        {
            await Shell.Current.GoToAsync("..");
        }
    }
}
