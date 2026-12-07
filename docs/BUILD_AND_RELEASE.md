# Android build and release

## Outputs
- Debug APK: installable for device testing; not for Play distribution.
- Release APK: signed installable release.
- Release AAB: signed bundle for Google Play.

## CI requirements
The Android workflow must:
1. Set up the pinned JDK and Android SDK.
2. Run unit tests and lint.
3. Assemble debug APK.
4. If release signing secrets are present, decode the keystore securely and assemble a signed release APK and AAB.
5. Upload artifacts and preserve build logs.
6. Never print or upload signing secrets.

## Required GitHub Actions secrets
- ANDROID_KEYSTORE_BASE64
- ANDROID_KEYSTORE_PASSWORD
- ANDROID_KEY_ALIAS
- ANDROID_KEY_PASSWORD

The owner must generate and back up the keystore. AAB signing must use the same persistent upload key for future Play updates unless Play App Signing is configured with an upload key.

## Owner tasks
- Resolve Supabase project quota and create BoardMaster backend.
- Generate and back up release keystore.
- Add the four secrets above in GitHub repository Settings → Secrets and variables → Actions.
- Create/verify Play Console account and complete listing and policy declarations.
