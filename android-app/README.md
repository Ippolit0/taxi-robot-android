# Taxi Robot for Android

Android client for [Taxi Robot](https://taxi-robot.lovable.app/). The Android app is a secure WebView shell around the hosted web application; it does not contain the website backend or work offline.

## Download

Installable builds are published in [GitHub Releases](https://github.com/Ippolit0/taxi-robot-android/releases). CI debug APKs are available as workflow artifacts and are for testing only.

## Build locally

- Android Studio with Android SDK 35
- JDK 17
- Gradle 8.11.1

Open `android-app` in Android Studio or run from that directory:

```bash
gradle lintDebug testDebugUnitTest assembleDebug
```

Debug output: `app/build/outputs/apk/debug/app-debug.apk`.

## Production release signing

Do not publish a debug APK as a production update. Create a private Android upload/release keystore and back it up securely. Never commit it to Git.

Configure these GitHub Actions repository secrets:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded keystore file
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Then use Actions → Taxi Robot Android CI → Run workflow, provide a new release version and a strictly increasing versionCode. The workflow verifies lint and unit tests, builds the signed release APK, verifies its signature and attaches it to a GitHub Release.

**Important:** The signing key must remain the same for every future update. Losing or replacing it prevents Android from installing updates over the existing production app. Store a secure offline backup.

## Security and behavior

- WebView accepts app navigation only from `https://taxi-robot.lovable.app`.
- Other HTTPS links and `tel:` / `mailto:` links are handed to Android; unsupported schemes are blocked.
- JavaScript and DOM storage are enabled for the web app. Mixed content and cleartext HTTP are disabled.
- Third-party cookies are disabled by default.
- Android Safe Browsing is enabled where supported; TLS certificate errors are always cancelled.
- Local file access and Android backup are disabled.
- Web-app uploads use Android's document picker.
- JSON, CSV, XLSX and PDF exports are handed to Android's save-file picker; remote HTTPS downloads are opened externally.
- A retry screen is shown for main-frame loading errors.

## Known product boundaries

- An internet connection is required; the web application is hosted remotely.
- The app currently does not implement native location, camera capture, push notifications, background tracking, or native taxi dispatch.
- External identity-provider/OAuth flows must be tested on a device because they may open in the system browser.
- Backend authorization, database security, privacy policy and data retention belong to the hosted web service and are not audited by this Android wrapper review.
