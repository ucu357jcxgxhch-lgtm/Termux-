#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

echo "[1/3] Required Android and web source files"
required=(
  "app/src/main/AndroidManifest.xml"
  "app/src/main/java/com/jarvis/app/MainActivity.kt"
  "app/src/main/java/com/jarvis/app/JarvisService.kt"
  "docs/index.html"
  "docs/app.js"
  "docs/agents.js"
  "docs/style.css"
  "app/src/main/assets/model_part_00"
  "app/src/main/assets/spk_part_00"
  "app/src/main/assets/facenet_part_00"
)
for file in "${required[@]}"; do
  test -s "$file" || { echo "ERROR: missing or empty: $file" >&2; exit 1; }
done

echo "[2/3] JavaScript syntax"
command -v node >/dev/null 2>&1 || { echo "ERROR: Node.js is required" >&2; exit 1; }
for file in docs/*.js; do node --check "$file"; done

echo "[3/3] Android model assets"
for prefix in model_part_ spk_part_ facenet_part_; do
  count="$(find app/src/main/assets -maxdepth 1 -type f -name "${prefix}*" | wc -l | tr -d ' ')"
  test "$count" -gt 0 || { echo "ERROR: no packaged assets for $prefix" >&2; exit 1; }
  echo "$prefix: $count part(s)"
done
echo "Static verification passed; Android compilation follows in CI."
