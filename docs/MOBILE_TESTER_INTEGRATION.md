# Mobile Tester integration

This repository includes an opt-in installer for [Mobile Tester](https://github.com/ilivinskyi/mobile-tester), an external MIT-licensed Agent Skills + CLI project.

## Install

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

## Important platform note

The upstream project documents Android testing from Windows, macOS, or Linux with Android SDK Platform-Tools (ADB). It does **not** document running the tester directly on an Android phone inside Termux. For this phone-based workflow, use a computer/CI host with ADB access to the phone. Do not treat a successful install as proof that the app has passed tests.

## Safety and scope

- The tester is developer tooling; it is not bundled into the Android APK.
- It does not automatically change application source code or merge fixes.
- Review any proposed code changes before applying them.
- Device actions involving payments, outgoing messages, account changes, accepting terms, or system settings require user approval according to the upstream project's guardrails.
- Upstream skills and CLI are fetched from the original repository at install time; this repository does not vendor or silently modify upstream code.

Upstream project: https://github.com/ilivinskyi/mobile-tester
