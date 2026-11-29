#!/usr/bin/env bash
set -euo pipefail

# Build a debug APK for ChromaCube.
# Usage:
#   ./build_apk.sh            # builds debug APK
#   ./build_apk.sh release    # builds release APK (requires keystore env vars)

BUILD_TYPE="${1:-debug}"

if [[ -x "./gradlew" ]]; then
  GRADLE_CMD="./gradlew"
elif command -v gradle >/dev/null 2>&1; then
  GRADLE_CMD="gradle"
else
  echo "Error: Neither ./gradlew nor gradle was found in PATH." >&2
  exit 1
fi

if [[ "$BUILD_TYPE" == "release" ]]; then
  "$GRADLE_CMD" :app:assembleRelease
  echo "Release APK output: app/build/outputs/apk/release/app-release.apk"
else
  "$GRADLE_CMD" :app:assembleDebug
  echo "Debug APK output: app/build/outputs/apk/debug/app-debug.apk"
fi
