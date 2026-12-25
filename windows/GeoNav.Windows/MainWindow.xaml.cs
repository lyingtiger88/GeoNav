using System.IO;
using System.Text.Json;
using System.Windows;
using Microsoft.Web.WebView2.Core;
namespace GeoNav.Windows;
public partial class MainWindow : Window
{
    private readonly string _logDirectory = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "GeoNav", "logs");
    private readonly string _logFile;
    private readonly object _logLock = new();
    public MainWindow()
    {
        InitializeComponent();
        Directory.CreateDirectory(_logDirectory);
        _logFile = Path.Combine(_logDirectory, $"windows-diagnostics-{DateTime.Now:yyyyMMdd-HHmmss}.jsonl");
        Loaded += MainWindow_Loaded;
    }
    private async void MainWindow_Loaded(object sender, RoutedEventArgs e)
    {
        try
        {
            await MapBrowser.EnsureCoreWebView2Async();
            MapBrowser.CoreWebView2.Settings.AreDefaultContextMenusEnabled = true;
            MapBrowser.CoreWebView2.Settings.IsStatusBarEnabled = false;
            MapBrowser.CoreWebView2.Settings.AreDevToolsEnabled = true;
            MapBrowser.CoreWebView2.WebMessageReceived += CoreWebView2_WebMessageReceived;
            var webRoot = Path.Combine(AppContext.BaseDirectory, "wwwroot");
            if (!Directory.Exists(webRoot)) throw new DirectoryNotFoundException($"Web assets not found: {webRoot}");
            MapBrowser.CoreWebView2.SetVirtualHostNameToFolderMapping("appassets.geonav", webRoot, CoreWebView2HostResourceAccessKind.Allow);
            HeaderStatus.Text = "WebView2 آماده است";
            FooterStatus.Text = $"گزارش محلی: {_logFile}";
            MapBrowser.Source = new Uri("https://appassets.geonav/index.html");
        }
        catch (Exception ex)
        {
            HeaderStatus.Text = "خطا در راه‌اندازی";
            FooterStatus.Text = ex.Message;
            MessageBox.Show($"راه‌اندازی محیط نقشه ناموفق بود.\n\n{ex.Message}\n\nMicrosoft Edge WebView2 Runtime را بررسی کنید.", "GeoNav startup error", MessageBoxButton.OK, MessageBoxImage.Error);
        }
    }
    private void CoreWebView2_WebMessageReceived(object? sender, CoreWebView2WebMessageReceivedEventArgs e)
    {
        var raw = e.WebMessageAsJson;
        var message = raw;
        var level = "INFO";
        try { using var doc = JsonDocument.Parse(raw); var root = doc.RootElement; if (root.TryGetProperty("message", out var msg)) message = msg.GetString() ?? raw; if (root.TryGetProperty("level", out var lvl)) level = lvl.GetString() ?? "INFO"; } catch (JsonException) { }
        var record = JsonSerializer.Serialize(new { timestamp = DateTimeOffset.UtcNow, level, message });
        lock (_logLock) File.AppendAllText(_logFile, record + Environment.NewLine);
        Dispatcher.Invoke(() => { FooterStatus.Text = message.Length > 180 ? message[..180] : message; if (level.Equals("ERROR", StringComparison.OrdinalIgnoreCase)) HeaderStatus.Text = "خطا در یکی از سرویس‌ها"; else if (message.Contains("نقشه آماده", StringComparison.Ordinal)) HeaderStatus.Text = "نقشه بارگذاری شد"; });
    }
}