# Mobile Tester and CI Android QA

This repository has two complementary testing paths.

## Automatic GitHub Actions QA

Every qualifying push to `main` and every manual `Build APK` run now follows this order:

1. Check required source files, bundled model assets, and JavaScript syntax.
2. Build and install the debug app plus Android instrumentation tests on an Android 14 emulator.
3. Launch Jarvis and verify that its launcher activity is present and launchable.
4. If the emulator has the official YouTube app installed, open a known YouTube video and check whether Android reports active music playback within 30 seconds.
5. Upload Android instrumentation test reports.
6. Only if the preceding checks pass, assemble and publish the APK.

A failed required test stops the workflow before APK publication. Open the failed GitHub Actions run to see the test name, assertion message, and stack trace. The report artifact is named `jarvis-android-qa-report`.

### YouTube test limitation

GitHub-hosted Android emulators do not reliably ship with the YouTube app, a signed-in Google account, or an audio output path. When YouTube is not installed, the YouTube playback test is marked **SKIPPED**, not passed. When it is installed, the test launches a public video and checks Android's system media-active state. A failure message points to likely causes such as network, sign-in/consent, video availability, volume, or playback controls.

This is an automated smoke test, not proof that every YouTube song, account, or device configuration works. For reliable end-to-end confirmation of actual sound on a specific phone, run the device test below with that phone connected over ADB.

## Physical-device testing with Mobile Tester

This repository also includes an opt-in installer for [Mobile Tester](https://github.com/ilivinskyi/mobile-tester), an external MIT-licensed Agent Skills + CLI project.

Run from the repository root on a Linux, macOS, or WSL development computer that can reach the Android phone over ADB:

```bash
bash tools/install-mobile-tester.sh
```

The installer:
- installs the upstream `adt` CLI with `uv`;
- clones/updates the upstream project under `.tools/mobile-tester/`;
- copies the upstream Agent Skills into this repository's `.agents/skills/` folder;
- checks for Git, uv, ADB, FFmpeg, and an authorized connected Android device.

Restart Codex/OpenCode after installation. Verify the setup with:

```bash
adt doctor
```

The upstream project documents Android testing from Windows, macOS, or Linux with Android SDK Platform-Tools (ADB). It does not document running the tester directly on an Android phone inside Termux. Do not treat installation alone as proof that the app passed tests.

## Safety and scope

- The tester is developer tooling; it is not bundled into the Android APK.
- Automated tests report failures; they do not silently modify application source or merge fixes.
- Review proposed code changes before applying them.
- Device actions involving payments, outgoing messages, account changes, accepting terms, or system settings require user approval according to the upstream project's guardrails.
- Upstream skills and CLI are fetched from the original repository at install time; this repository does not vendor or silently modify upstream code.

Upstream project: https://github.com/ilivinskyi/mobile-tester
