# Production release signing

The APK currently published as v1.0.0 is a debug build for evaluation. The production package ID is `com.taxirobot.app`; debug builds use `com.taxirobot.app.debug`.

## 1. Create your permanent signing key

Run this on your own computer with JDK 17 or newer. Choose a strong keystore password and key password and keep them in a password manager.

```bash
keytool -genkeypair -v \
  -keystore taxi-robot-release.jks \
  -alias taxi-robot \
  -keyalg RSA -keysize 4096 -validity 10000
```

Keep `taxi-robot-release.jks` in at least two secure offline backups. Never commit it to GitHub or send it in chat. If this key is lost or replaced, Android will not accept future updates as updates to the installed app.

## 2. Add GitHub Actions secrets

In the public repository, open **Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 of the complete JKS file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | `taxi-robot` (or the alias you chose) |
| `ANDROID_KEY_PASSWORD` | Key password |

Generate the base64 value locally:

- Linux: `base64 -w 0 taxi-robot-release.jks`
- macOS: `base64 < taxi-robot-release.jks | tr -d '\\n'`
- PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("taxi-robot-release.jks"))`

Copy the output directly into the secret field. Do not commit the base64 output file.

## 3. Publish a signed release

Open **Actions → Taxi Robot Android CI → Run workflow**.

For the first production release use:
- release_version: `1.0.1`
- version_code: `2`

For every later release, increase both the version and versionCode. Keep the same signing key. The workflow runs lint and tests, builds the signed release APK, verifies its signature and publishes it as a GitHub Release asset.

## 4. Verify

After the workflow completes, open the GitHub Release and check that the APK asset is present. The Actions job also runs `apksigner verify` before publishing.
