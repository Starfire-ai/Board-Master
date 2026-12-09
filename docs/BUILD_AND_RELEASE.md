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


## Direct APK in-app updates

The app checks the GitHub Releases API at startup and provides update controls in Settings. A release must contain an asset named exactly `BoardMaster.apk`. The app downloads that signed APK through Android Download Manager and opens Android's package installer. Android requires the user to approve installation; an ordinary app cannot silently replace its own APK.

When the four release-signing secrets are configured, every successful push to `main` runs the signed release build and publishes a versioned GitHub Release containing `BoardMaster.apk` and the AAB. Version names are `0.1.<GitHub Actions run number>`; version codes use the monotonically increasing workflow run number. The installed app compares the latest release version with its own version.

**Signing continuity is mandatory.** Keep the same application ID (`com.boardmaster.app`) and the same private keystore for every APK update. Back up that keystore securely. If it is lost or replaced, Android will reject updates signed with the new key.

The current debug APK was signed with GitHub Actions' temporary debug key. It cannot be updated in place by the first permanent release-signed APK. The first signed release therefore requires a one-time uninstall/reinstall migration; after that, subsequent releases signed with the permanent key can update the installed app in place. Never distribute CI debug APKs as the user's long-term installation.
