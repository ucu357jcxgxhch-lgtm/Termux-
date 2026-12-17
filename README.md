# Jarvis Android

Jarvis is an Android voice-assistant project built with Kotlin and a WebView-based interface.

## Project layout

- `app/src/main/java/` — active Kotlin/Android source.
- `app/src/main/AndroidManifest.xml` — active Android manifest.
- `app/src/main/assets/` — bundled model parts and web assets.
- `docs/` — HTML, CSS and JavaScript interface.
- `.github/workflows/` — APK build workflows.

Some Kotlin files directly under `app/` and the nested manifest/build file under `app/src/main/java/com/jarvis/app/` are legacy copies and are not active Gradle inputs. Make Android changes in `app/src/main/java/` and use the root `app/src/main/AndroidManifest.xml`.

## Features present in source

- Hindi voice-assistant service and speech output.
- Five named agent personas and conversation memory.
- Gemini-powered chat and media-related AI client code; optional Groq integration.
- Animated orb interface, chat/history/settings and overlay code.
- Camera/photo handling and face/voice matching code.
- App launching and selected accessibility-assisted actions.
- Termux command bridge, notes, timers, media controls and screenshot action.
- AI-assisted website/app generation and GitHub Actions APK build workflows.

Feature code does not guarantee every integration works on every device. Availability depends on permissions, installed companion apps, network access, provider model availability and quotas. Accessibility-driven actions can break when third-party apps change their UI.

## Build

The project uses Android Gradle Plugin 8.5.2, Kotlin 2.0.20, Java 17 and compile/target SDK 34 (minimum SDK 26).

With Android SDK 34 and Gradle installed:

```bash
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

You can also run **Actions → Build APK → Run workflow**. A successful workflow publishes the latest debug APK to the `latest` release.

## Security and testing

- Never commit Gemini/Groq API keys, GitHub tokens, passwords or personal data.
- Grant microphone, camera, overlay, notification and accessibility permissions only when needed and understood.
- Test microphone foreground-service behavior, camera/model inference, Termux integration, AI provider calls and accessibility actions on the target Android device.
- The current app settings use app-private SharedPreferences; do not assume API keys are encrypted at rest.
- Debug APK signing is for development/testing, not a production Play Store release.

See [the project audit](docs/PROJECT_AUDIT.md) for known structural issues and the on-device verification checklist.
