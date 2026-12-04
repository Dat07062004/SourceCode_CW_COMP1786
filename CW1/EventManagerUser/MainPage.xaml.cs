using System.Text.Json;
using EventManagerUser.Models;
using EventManagerUser.Pages;
using EventManagerUser.Services;

namespace EventManagerUser
{
    public partial class MainPage : ContentPage
    {
        private const string FavouritePreferenceKey = "FavouriteEventIds";
        private readonly List<Event> events = new List<Event>();
        private readonly List<Session> sessions = new List<Session>();
        private readonly HashSet<int> favouriteEventIds;
        private readonly FirebaseService firebaseService = new FirebaseService();
        private bool showingFavourites;
        private bool advancedFiltersVisible;
        private bool dataLoaded;
        private bool isLoading;

        public MainPage()
        {
            InitializeComponent();
            favouriteEventIds = LoadFavouriteEventIds();

            EventTypePicker.SelectedIndex = 0;
            EventStatusPicker.SelectedIndex = 0;
            SetViewButtonStyles();
        }

        protected override async void OnAppearing()
        {
            base.OnAppearing();

            if (!dataLoaded)
            {
                await LoadFirebaseDataAsync();
            }
        }

        private async Task LoadFirebaseDataAsync()
        {
            if (isLoading)
            {
                return;
            }

            isLoading = true;
            bool isInitialLoad = !dataLoaded;
            ErrorLayout.IsVisible = false;

            if (isInitialLoad)
            {
                ContentLayout.IsVisible = false;
                LoadingLayout.IsVisible = true;
                LoadingIndicator.IsRunning = true;
            }
            else
            {
                RefreshButton.IsEnabled = false;
                RefreshActivityIndicator.IsVisible = true;
                RefreshActivityIndicator.IsRunning = true;
                RefreshStatusLabel.Text = "Refreshing...";
                RefreshStatusLabel.TextColor = (Color)Application.Current!.Resources["SecondaryText"];
                RefreshStatusLabel.IsVisible = true;
            }

            try
            {
                List<Event> downloadedEvents = await firebaseService.GetEventsAsync();
                List<Session> downloadedSessions = await firebaseService.GetSessionsAsync();
                List<Event> uniqueEvents = RemoveDuplicateEvents(downloadedEvents);
                List<Session> uniqueSessions = RemoveDuplicateSessions(downloadedSessions);

                events.Clear();
                events.AddRange(uniqueEvents);
                sessions.Clear();
                sessions.AddRange(uniqueSessions);

                RemoveMissingFavouriteIds();
                dataLoaded = true;
                ApplyFilters();
                ContentLayout.IsVisible = true;
                ErrorLayout.IsVisible = false;

                if (!isInitialLoad)
                {
                    RefreshStatusLabel.Text = "Events updated.";
                    RefreshStatusLabel.TextColor = (Color)Application.Current!.Resources["Completed"];
                    RefreshStatusLabel.IsVisible = true;
                }
            }
            catch (HttpRequestException)
            {
                ShowLoadError(isInitialLoad
                    ? "Unable to load events. Please check your internet connection."
                    : "Unable to refresh events. Please check your internet connection.");
            }
            catch (TaskCanceledException)
            {
                ShowLoadError(isInitialLoad
                    ? "Loading events took too long. Please try again."
                    : "Refreshing events took too long. Please try again.");
            }
            catch (JsonException)
            {
                ShowLoadError("Firebase returned event or session data that could not be read. Please try again.");
            }
            catch (IOException)
            {
                ShowLoadError("Unable to read Firebase data. Please try again.");
            }
            finally
            {
                LoadingIndicator.IsRunning = false;
                LoadingLayout.IsVisible = false;
                RefreshActivityIndicator.IsRunning = false;
                RefreshActivityIndicator.IsVisible = false;
                RefreshButton.IsEnabled = true;
                isLoading = false;
            }
        }

        private List<Event> RemoveDuplicateEvents(List<Event> downloadedEvents)
        {
            List<Event> uniqueEvents = new List<Event>();
            HashSet<int> eventIds = new HashSet<int>();

            foreach (Event eventItem in downloadedEvents)
            {
                if (eventIds.Add(eventItem.Id))
                {
                    uniqueEvents.Add(eventItem);
                }
            }

            return uniqueEvents;
        }

        private List<Session> RemoveDuplicateSessions(List<Session> downloadedSessions)
        {
            List<Session> uniqueSessions = new List<Session>();
            HashSet<int> sessionIds = new HashSet<int>();

            foreach (Session sessionItem in downloadedSessions)
            {
                if (sessionIds.Add(sessionItem.Id))
                {
                    uniqueSessions.Add(sessionItem);
                }
            }

            return uniqueSessions;
        }

        private void ShowLoadError(string message)
        {
            if (dataLoaded)
            {
                ContentLayout.IsVisible = true;
                RefreshStatusLabel.Text = message;
                RefreshStatusLabel.TextColor = (Color)Application.Current!.Resources["Error"];
                RefreshStatusLabel.IsVisible = true;
            }
            else
            {
                LoadErrorLabel.Text = message;
                ErrorLayout.IsVisible = true;
            }
        }

        private async void OnRefreshClicked(object? sender, EventArgs e)
        {
            await LoadFirebaseDataAsync();
        }

        private void RemoveMissingFavouriteIds()
        {
            HashSet<int> downloadedEventIds = new HashSet<int>();
            foreach (Event eventItem in events)
            {
                downloadedEventIds.Add(eventItem.Id);
            }

            List<int> missingFavouriteIds = new List<int>();
            foreach (int favouriteId in favouriteEventIds)
            {
                if (!downloadedEventIds.Contains(favouriteId))
                {
                    missingFavouriteIds.Add(favouriteId);
                }
            }

            foreach (int missingId in missingFavouriteIds)
            {
                favouriteEventIds.Remove(missingId);
            }

            if (missingFavouriteIds.Count > 0)
            {
                SaveFavouriteEventIds();
            }
        }

        private async void OnRetryClicked(object? sender, EventArgs e)
        {
            await LoadFirebaseDataAsync();
        }

        private HashSet<int> LoadFavouriteEventIds()
        {
            string savedIds = Preferences.Get(FavouritePreferenceKey, "");
            HashSet<int> ids = new HashSet<int>();

            foreach (string value in savedIds.Split(',', StringSplitOptions.RemoveEmptyEntries))
            {
                if (int.TryParse(value, out int eventId))
                {
                    ids.Add(eventId);
                }
            }

            return ids;
        }

        private void SaveFavouriteEventIds()
        {
            List<int> sortedIds = favouriteEventIds.ToList();
            sortedIds.Sort();
            Preferences.Set(FavouritePreferenceKey, string.Join(",", sortedIds));
        }

        private void ApplyFilters()
        {
            string searchText = EventSearchBar.Text?.Trim() ?? "";
            string searchDate = EventDateSearchEntry.Text?.Trim() ?? "";
            string selectedType = EventTypePicker.SelectedItem?.ToString() ?? "All Types";
            string selectedStatus = EventStatusPicker.SelectedItem?.ToString() ?? "All Status";
            List<EventListItem> matchingItems = new List<EventListItem>();

            foreach (Event eventItem in events)
            {
                if (showingFavourites && !favouriteEventIds.Contains(eventItem.Id))
                {
                    continue;
                }

                bool matchesSearch = searchText.Length == 0
                    || eventItem.Name.Contains(searchText, StringComparison.OrdinalIgnoreCase)
                    || eventItem.Location.Contains(searchText, StringComparison.OrdinalIgnoreCase)
                    || eventItem.Organiser.Contains(searchText, StringComparison.OrdinalIgnoreCase);

                bool matchesDate = searchDate.Length == 0 || eventItem.Date == searchDate;
                bool matchesType = selectedType == "All Types" || eventItem.Type == selectedType;
                bool matchesStatus = selectedStatus == "All Status" || eventItem.Status == selectedStatus;

                if (matchesSearch && matchesDate && matchesType && matchesStatus)
                {
                    matchingItems.Add(new EventListItem(eventItem, favouriteEventIds.Contains(eventItem.Id)));
                }
            }

            EventCollectionView.ItemsSource = matchingItems;
            EventCountLabel.Text = matchingItems.Count == 1
                ? "1 Event"
                : $"{matchingItems.Count} Events";

            int availableFavouriteCount = 0;
            foreach (Event eventItem in events)
            {
                if (favouriteEventIds.Contains(eventItem.Id))
                {
                    availableFavouriteCount++;
                }
            }

            if (events.Count == 0)
            {
                EmptyStateLabel.Text = "No events available.";
            }
            else if (showingFavourites && availableFavouriteCount == 0)
            {
                EmptyStateLabel.Text = "You have no favourite events yet.";
            }
            else
            {
                EmptyStateLabel.Text = "No matching events found.";
            }
        }

        private void SetViewButtonStyles()
        {
            Color selectedColor = (Color)Application.Current!.Resources["Gold"];
            Color unselectedColor = (Color)Application.Current.Resources["Primary"];
            Color selectedTextColor = (Color)Application.Current.Resources["Background"];
            Color unselectedTextColor = (Color)Application.Current.Resources["PrimaryText"];

            AllEventsButton.BackgroundColor = showingFavourites ? unselectedColor : selectedColor;
            AllEventsButton.TextColor = showingFavourites ? unselectedTextColor : selectedTextColor;
            FavouritesButton.BackgroundColor = showingFavourites ? selectedColor : unselectedColor;
            FavouritesButton.TextColor = showingFavourites ? selectedTextColor : unselectedTextColor;
        }

        private void OnToggleFiltersClicked(object? sender, EventArgs e)
        {
            advancedFiltersVisible = !advancedFiltersVisible;
            AdvancedFiltersLayout.IsVisible = advancedFiltersVisible;
            FiltersButton.Text = advancedFiltersVisible ? "FILTERS -" : "FILTERS +";
        }

        private void OnSearchTextChanged(object? sender, TextChangedEventArgs e)
        {
            ApplyFilters();
        }

        private void OnFilterChanged(object? sender, EventArgs e)
        {
            ApplyFilters();
        }

        private void OnResetFiltersClicked(object? sender, EventArgs e)
        {
            EventSearchBar.Text = "";
            EventDateSearchEntry.Text = "";
            EventTypePicker.SelectedIndex = 0;
            EventStatusPicker.SelectedIndex = 0;
            ApplyFilters();
        }

        private void OnAllEventsClicked(object? sender, EventArgs e)
        {
            showingFavourites = false;
            SetViewButtonStyles();
            ApplyFilters();
        }

        private void OnFavouritesClicked(object? sender, EventArgs e)
        {
            showingFavourites = true;
            SetViewButtonStyles();
            ApplyFilters();
        }

        private void OnToggleFavouriteClicked(object? sender, EventArgs e)
        {
            if (sender is Button button && button.CommandParameter is int eventId)
            {
                if (favouriteEventIds.Contains(eventId))
                {
                    favouriteEventIds.Remove(eventId);
                }
                else
                {
                    favouriteEventIds.Add(eventId);
                }

                SaveFavouriteEventIds();
                ApplyFilters();
            }
        }

        private async void OnViewDetailsClicked(object? sender, EventArgs e)
        {
            if (sender is Button button && button.CommandParameter is Event selectedEvent)
            {
                await Shell.Current.GoToAsync(nameof(EventDetailsPage), new Dictionary<string, object>
                {
                    ["SelectedEvent"] = selectedEvent,
                    ["SelectedSessions"] = sessions
                });
            }
            else
            {
                await DisplayAlertAsync("Event Details", "Event information is unavailable.", "Close");
            }
        }
    }

    public class EventListItem
    {
        public Event Event { get; }
        public string FavouriteButtonText { get; }

        public EventListItem(Event eventItem, bool isFavourite)
        {
            Event = eventItem;
            FavouriteButtonText = isFavourite ? "REMOVE FAVOURITE" : "ADD TO FAVOURITES";
        }
    }
}
