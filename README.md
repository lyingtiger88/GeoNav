# GeoNav Android

Native Android implementation of the GeoNav mobile experience, based on the four Google Stitch screens.

## Current scope
- Persian-first RTL interface
- Main map dashboard with a stylized offline-safe map canvas and route overlay
- Live weather overview
- Travel planner form
- Interactive travel preparation checklist
- Local Material icon vectors bundled through the Android build
- GitHub Actions debug APK build

This is the first UI implementation milestone. Live GPS, real map tiles, routing, weather APIs, persistence, and iOS parity are separate integration milestones and are not represented as working services in this UI prototype.

## Build
Run gradle assembleDebug with JDK 17 and Android SDK 35, or use the Android Debug APK GitHub Actions workflow.

APK output: app/build/outputs/apk/debug/app-debug.apk.
