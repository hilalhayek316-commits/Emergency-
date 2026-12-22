# Emergency Card

Shows your emergency details as a persistent lock screen notification. Data stays on the phone; the app has no internet permission.

## Build with GitHub (no Android Studio needed)
1. Create a new GitHub repository and upload everything in this folder (keep the `.github` folder).
2. Open the **Actions** tab. The "Build" workflow runs on every push.
3. When it finishes, open the run and download:
   - **test-apk**: install it on your phone to try it.
   - **play-store-bundle**: the .aab file for the Play Store (must be signed, see below).

## Sign the release (required for Play Store)
Run once on any computer with Java:

    keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
    base64 -w0 release.jks     (on Mac: base64 -i release.jks)

In the repo go to Settings > Secrets and variables > Actions and add:
KEYSTORE_B64 (the base64 text), KEYSTORE_PASSWORD, KEY_ALIAS (upload), KEY_PASSWORD.
Keep release.jks backed up and never commit it. Re-run the workflow to get a signed .aab.

## Before publishing
- Change `applicationId` in app/build.gradle.kts to your own unique id.
- Play requires a recent targetSdk; check the current requirement and raise `targetSdk`/`compileSdk` if needed.
- Add a privacy policy URL and complete Play's Data safety and health declarations.
