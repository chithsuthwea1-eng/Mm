# Music Player

An AMOLED-dark Android music player starter built with Kotlin, Jetpack Compose and AndroidX Media3 (ExoPlayer).

## Features
- Scan and play audio files stored on the device.
- Play a direct HTTP(S) audio stream URL.
- AMOLED-dark interface with basic previous, play/pause and next controls.

## Build
1. Open this repository in Android Studio (JDK 17).
2. Install Android SDK Platform 35.
3. Sync Gradle and run the app, or use **Build → Build APK(s)**.
4. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Minimum Android version: Android 8.0 (API 26).

## Online audio
The URL input expects a direct audio file or stream endpoint, not a webpage or video page. Only stream content you own or have permission to use.

## Open-source reference
The implementation uses the Kotlin + Compose + Media3 approach. Reference: https://github.com/novik133/NovaPlayer
