# Taxi Robot for Android

Android WebView wrapper for [Taxi Robot](https://taxi-robot.lovable.app/).

## Download

The latest installable APK is published in [GitHub Releases](https://github.com/Ippolit0/taxi-robot-android/releases).

## Build

Open the `android-app` directory in Android Studio or build with Gradle:

```bash
gradle assembleDebug
```

The app requires Android 6.0 (API 23) or newer and loads the Taxi Robot website over HTTPS.

## Notes

The initial APK is debug-signed for first installation and evaluation. Before distributing updates as a production app, configure a stable private release signing key and keep it secure.
