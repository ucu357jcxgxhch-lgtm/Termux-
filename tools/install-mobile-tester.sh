#!/usr/bin/env bash
set -euo pipefail

# Install Mobile Tester as project-local agent skills and CLI tools.
# Run this on a Linux/macOS/WSL development host with access to the Android
# device over ADB. Running the tester directly on the Android phone/Termux
# is not an officially documented/supported setup.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="${ROOT}/.agents/skills"
UPSTREAM="${ROOT}/.tools/mobile-tester"

for cmd in git uv adb ffmpeg; do
  if ! command -v "$cmd" >/dev/null 2>&1; then
    echo "Missing required command: $cmd" >&2
    exit 1
  fi
done

if ! adb get-state >/dev/null 2>&1; then
  echo "No authorized Android device found. Connect the phone and approve USB debugging, then run: adb devices" >&2
  exit 1
fi

uv tool install --upgrade git+https://github.com/ilivinskyi/mobile-tester

if [ -d "$UPSTREAM/.git" ]; then
  git -C "$UPSTREAM" pull --ff-only
else
  mkdir -p "$(dirname "$UPSTREAM")"
  git clone --depth 1 https://github.com/ilivinskyi/mobile-tester.git "$UPSTREAM"
fi

mkdir -p "$DEST"
cp -R "$UPSTREAM/skills/." "$DEST/"

echo
echo "Mobile Tester CLI and project-local agent skills installed."
echo "Restart your coding agent, then verify with: adt doctor"
