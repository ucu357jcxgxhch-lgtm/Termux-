# OpenRing source integration

Upstream: https://github.com/SunZhi-Will/OpenRing
Revision: upstream `main` as inspected on 2026-12-30
License: MIT (see LICENSE)

The following upstream engine files are retained here as the source snapshot:
- `com/openring/core/ActionExecutor.kt`
- `com/openring/core/ViewTreeParser.kt`
- `com/openring/core/SensitiveFilter.kt`
- `com/openring/core/model/ViewNode.kt`
- `com/openring/core/model/ActionResult.kt`

The same engine source files are compiled from `app/src/main/java/com/openring/core/`.
Maya adapts them through `OpenRingMayaBridge` to the pre-existing `JarvisAccess`
service; no duplicate AccessibilityService is registered. `MayaJobExecutor`
provides a single active bounded job, step verification, at most two retries, and
a stop state. Existing app workflows remain in place and Instagram/YouTube search
paths use the job executor for completion checks.

This is a selective engine integration, not a copy of OpenRing's standalone UI,
database, cloud relay, local LLM runtime, or every feature in its 140-file app.
Those components have separate app architecture and dependencies and are not
silently imported into Maya.
