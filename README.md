# GeoNav

GeoNav is a GPS, mapping and geospatial navigation project. Unreal Engine plugin development has been moved to the separate GeoWorldBuilder repository; this repository is reserved for GPS and map-related applications.

## Active development branches

- feature/android-live-map-weather: Android application using Kotlin, Jetpack Compose and MapLibre Native.
- feature/windows-map-diagnostics: Windows desktop diagnostic client using WPF, .NET 10, WebView2 and MapLibre GL JS.

## Windows map diagnostics

The Windows client is intended to validate map connectivity before further Android map work. It independently tests the OpenFreeMap style, a real vector tile URL discovered from the style document, sprite resources, glyph/PBF resources and Open-Meteo weather. It reports HTTP status, response size, duration and MapLibre events.

See windows/README.md for setup and build instructions.

## Android

The Android app is maintained independently from the Windows diagnostic host. Its implementation and build instructions are documented in the Android source and workflow. The Windows diagnostic application does not replace or modify the Android runtime.

## Separation

- GeoNav: GPS, maps, geospatial data and navigation applications.
- GeoWorldBuilder: Unreal Engine plugin and editor tooling.