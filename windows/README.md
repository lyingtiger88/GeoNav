# GeoNav Windows Map Diagnostics

A Windows desktop diagnostic client for validating GeoNav map and weather endpoints before continuing Android integration.

## Stack
- .NET 10 WPF host
- Microsoft Edge WebView2
- MapLibre GL JS 5.6.2
- OpenFreeMap Liberty style
- Open-Meteo current weather API

## Tests
- Style JSON HTTP response and parsing
- One real vector tile URL discovered from the returned style
- Sprite metadata and image
- Glyph/PBF font resource
- Open-Meteo weather for the selected coordinate
- MapLibre load, source, idle and error events
- Windows geolocation through WebView2 Geolocation API

Direct HTTP tests report status, response size and elapsed time. The WPF host writes JSON Lines logs to:

%LOCALAPPDATA%\GeoNav\logs\windows-diagnostics-*.jsonl

## Build
Requirements to build: Windows 10/11 and .NET 10 SDK. To run the published x64 artifact, Microsoft Edge WebView2 Runtime is required; the .NET runtime is bundled.

From repository root:

    dotnet restore windows/GeoNav.Windows/GeoNav.Windows.csproj
    dotnet build windows/GeoNav.Windows/GeoNav.Windows.csproj -c Release
    dotnet run --project windows/GeoNav.Windows/GeoNav.Windows.csproj

## Diagnostic distinction
A successful Style request does not prove that vector tiles, sprites, glyphs or weather are reachable. Each is reported independently. MapLibre also reports its own load and error events.

This is a diagnostic client, not yet the production Windows GeoNav application. Routing, offline map packs, persistent places and trip planning are not implemented.

## Network
Outbound HTTPS is required to tiles.openfreemap.org, api.open-meteo.com and unpkg.com. No API key is required for these public endpoints.