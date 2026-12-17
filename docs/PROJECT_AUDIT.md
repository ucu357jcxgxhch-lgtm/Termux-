# Jarvis Android — Project Audit

Audit date: 17 December 2026.

## Repository snapshot
- Android application ID / namespace: `com.jarvis.app`.
- Android Gradle Plugin 8.5.2, Kotlin 2.0.20, Java 17, compile/target SDK 34, minimum SDK 26.
- The inspected default-branch tree contained 92 tracked files, including model-part assets.
- The latest visible Build APK workflow run (16 December 2026) completed successfully and published `jarvis.apk` to the `latest` release.

## Confirmed project structure
- Active Android source directory: `app/src/main/java/`.
- Active Android manifest: `app/src/main/AndroidManifest.xml`.
- Active WebView interface: `docs/`.
- `SettingsActivity.kt`, `SettingsPage.kt`, and `UpdatesPage.kt` are placeholder Kotlin files; settings and updates UI are in the web frontend.
- Kotlin files directly under `app/` and the nested manifest/build file under `app/src/main/java/com/jarvis/app/` are legacy copies, not active Gradle inputs.
- The codebase contains voice-assistant service code, AI clients, five agent personas, memory/settings stores, camera/photo handling, Termux integration, accessibility service, media controls, site builder and GitHub-backed app builder.

## Packaging issue found
`ModelStore` loads FaceNet part files from packaged Android assets. The inspected tree had `facenet_part_00` under `app/src/main/assets/`, while `facenet_part_01` was at repository root. The latter is therefore not packaged as an Android asset, and FaceNet assembly may use an incomplete model. Move/copy the existing part into `app/src/main/assets/facenet_part_01`; keep the original until the new APK is verified.

## Validation still required
1. Test first-run permissions and microphone foreground service on Android 14–16.
2. Verify all model parts and inference using known sample voice/face inputs on-device.
3. Check Gemini/Groq model IDs, response formats, quotas and error handling against enabled provider APIs.
4. Test accessibility-driven actions against current third-party app UI versions; these can break when external apps change.
5. Review API-key and GitHub-token storage. Current settings use app-private SharedPreferences, not encrypted storage.
6. End-to-end test camera, Termux RUN_COMMAND permission, generated-app workflow, website generation and APK installation on a real device.

## Verification boundary
A successful CI build or static check does not prove every feature works on every phone. Install and exercise the APK on-device before calling all features complete. Current debug signing is for development/testing, not a production Play Store release.
