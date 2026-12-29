# Taxi Robot — Android

Android WebView wrapper for https://taxi-robot.lovable.app/

## Requirements
- Android Studio (current stable)
- JDK 17
- Android SDK 35
- Gradle 8.11.1 (or use Android Studio's Gradle installation)

## Build
Open the `android-app` folder in Android Studio and sync Gradle.

Debug APK:
```bash
gradle assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

Release APK:
```bash
gradle assembleRelease
```
For a signed release, use **Build > Generate Signed Bundle / APK > APK** in Android Studio and create/select a keystore. Keep the keystore and passwords private and backed up. Never commit signing keys to GitHub.

## Notes
- JavaScript, DOM Storage and cookies are enabled.
- HTTPS-only content is allowed; cleartext HTTP and mixed content are disabled.
- The app requires internet and loads the hosted website; it does not bundle website source.
- File upload, camera, geolocation and push-notification bridges are not implemented. Add them only if the web app needs them and after reviewing permissions/privacy.

The APK is published automatically to GitHub Releases after a successful main-branch build.

Release workflow now attaches the generated APK to the release.
