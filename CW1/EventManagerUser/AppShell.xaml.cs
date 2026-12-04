using EventManagerUser.Pages;

namespace EventManagerUser
{
    public partial class AppShell : Shell
    {
        public AppShell()
        {
            InitializeComponent();
            Routing.RegisterRoute(nameof(EventDetailsPage), typeof(EventDetailsPage));
            Routing.RegisterRoute(nameof(SessionDetailsPage), typeof(SessionDetailsPage));
        }
    }
}
