# OpenRing → Maya Android Automation Integration Task

Target repository: `ucu357jcxgxhch-lgtm/Termux-`
Target branch: `feature/maya-voice-performance` (update this branch in place; do not create or switch to another branch).

Upstream reference: https://github.com/SunZhi-Will/OpenRing
Upstream license: MIT. Preserve its LICENSE and attribution notices for any code ported.

## Objective

Port the useful OpenRing phone-first automation architecture into the existing Maya/Jarvis app so a spoken job is executed as one bounded task, verified on-device, and then stopped. This is an integration into the existing app, not a second app and not a wholesale replacement of the current project.

## Existing code to reuse first

- Active Android manifest: `app/src/main/AndroidManifest.xml`
- Existing AccessibilityService: `app/src/main/java/com/jarvis/app/JarvisAccess.kt`
- Existing app launching and front-app verification: `MediaControl.kt`
- Existing app workflows: `AppActions.kt`
- Existing voice command routing: `Router.kt` and `JarvisService.kt`
- Existing AI/persona client: `AgentBrain.kt`

Read these files and the current Gradle configuration before editing. Do not edit legacy duplicate files under inactive paths.

## Required implementation

1. **Accessibility automation core**
   - Extend/reuse `JarvisAccess` to expose a safe semantic screen snapshot: package name, visible text/content descriptions, clickable/editable/scrollable flags, and bounds.
   - Add safe click-by-text/content-description, input, scroll, Back and Home operations.
   - Bound tree traversal and release copied AccessibilityNodeInfo objects.
   - Mask password and sensitive fields; never read OTPs, passwords, payment data, or API keys.

2. **Maya Job Executor**
   - Add a single-job state machine: `QUEUED → PLANNING → RUNNING → VERIFYING → COMPLETED | NEEDS_USER | FAILED | CANCELLED`.
   - Convert one spoken request into a finite ordered action plan. Use existing AI configuration only; do not add a paid API, paid server, or mandatory new API key.
   - Execute one action at a time, observe the screen after each action, and feed the observed result into the next decision.
   - Verify success from observable UI state (for example, expected package is foreground, target screen/text is visible, or the requested state changed); an attempted tap is not proof of success.
   - Retry transient failures a small bounded number of times (maximum 2 retries per step). If the target cannot be found, permission is missing, UI is ambiguous, or a login/CAPTCHA/security challenge appears, pause and ask the user.
   - Add a visible/voice progress status and an always-available Stop/Cancel control. Cancellation must halt pending callbacks and queued steps.
   - Persist only minimal task status/history; do not store screen contents or sensitive values by default.

3. **Voice and task routing**
   - Route Maya commands such as “Instagram खोलो”, “YouTube खोलकर ___ खोजो”, and other supported app workflows into the same job executor.
   - Keep simple existing commands working.
   - Never report a job complete merely because an app launch Intent or accessibility action was sent.

4. **Safety and consent**
   - Opening apps, searching, scrolling and navigation may run after the spoken request.
   - Require explicit confirmation immediately before sending messages, publishing/posting, deleting content, placing orders, making payments, or changing account/security settings.
   - Do not bypass app login, CAPTCHA, biometric prompts, Android permission dialogs, or platform safeguards. Hand control back to the user for these.
   - Do not perform actions outside the single requested job.

5. **Permissions and Android compatibility**
   - Reuse the existing AccessibilityService declaration/configuration; do not register a duplicate service.
   - Guide the user to enable Android Accessibility settings; never silently enable it.
   - Keep minimum SDK 26 and current project SDK/build versions unless a concrete compatibility issue requires a documented change.
   - Do not require Root, ADB, a PC, a local server, or a paid cloud service.

## Acceptance checks

- “माया, Instagram खोलो” opens Instagram and reports success only after foreground verification.
- “माया, YouTube खोलकर [query] खोजो” opens YouTube, performs the supported search, and verifies the results screen; if UI labels differ, it asks the user rather than claiming success.
- A multi-step job runs in order and does not start a second job.
- A failed step retries at most twice, then pauses with a clear reason.
- Stop/Cancel halts the job immediately.
- Sensitive or irreversible actions ask for confirmation before execution.
- Existing voice listening, TTS, chat, settings, app launch, WhatsApp compose, media and Termux features remain intact.
- Run unit tests where practical and `gradle assembleDebug`; inspect the produced APK and report the actual build result. Do not claim runtime validation without testing on a device.

## Completion rule

Finish this one integration task on `feature/maya-voice-performance`, commit directly to that existing branch, run the available build/checks, report changed files and exact test/build status, then STOP. Do not create a new branch, PR, follow-on task, or unrelated feature.
