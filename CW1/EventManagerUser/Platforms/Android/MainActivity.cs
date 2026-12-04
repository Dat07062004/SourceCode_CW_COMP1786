using Android.App;
using Android.Content.PM;
using Android.OS;

namespace EventManagerUser
{
    [Activity(Theme = "@style/Maui.SplashTheme", MainLauncher = true, LaunchMode = LaunchMode.SingleTop, ConfigurationChanges = ConfigChanges.ScreenSize | ConfigChanges.Orientation | ConfigChanges.UiMode | ConfigChanges.ScreenLayout | ConfigChanges.SmallestScreenSize | ConfigChanges.Density)]
    public class MainActivity : MauiAppCompatActivity
    {
        protected override void OnCreate(Bundle? savedInstanceState)
        {
            base.OnCreate(savedInstanceState);

            Android.Graphics.Color gothicBackground = Android.Graphics.Color.ParseColor("#0D0D0F");
            Window?.SetStatusBarColor(gothicBackground);
            Window?.SetNavigationBarColor(gothicBackground);
        }
    }
}
