#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# Ensure gradlew is executable and has Unix line endings
if grep -q $'\r' ./gradlew 2>/dev/null; then
  sed -i 's/\r$//' ./gradlew
fi
chmod +x ./gradlew

# Ensure debug.keystore exists for app/build.gradle signingConfigs.debugConfig
if [ ! -f "debug.keystore" ]; then
  if [ -f "debug.keystore.base64" ] && [ -s "debug.keystore.base64" ]; then
    echo "Decoding debug.keystore from debug.keystore.base64..."
    base64 -d debug.keystore.base64 > debug.keystore
  else
    echo "Generating debug.keystore with keytool..."
    keytool -genkeypair \
      -v \
      -keystore debug.keystore \
      -storepass android \
      -alias androiddebugkey \
      -keypass android \
      -keyalg RSA \
      -keysize 2048 \
      -validity 10000 \
      -dname "CN=Android Debug,O=Android,C=US"
  fi
fi

# Accept Android SDK licenses in CI environments if sdkmanager is available
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -n "$SDK_ROOT" ]; then
  for candidate in \
    "$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" \
    "$SDK_ROOT/cmdline-tools/bin/sdkmanager" \
    "$SDK_ROOT/tools/bin/sdkmanager"; do
    if [ -x "$candidate" ]; then
      yes | "$candidate" --licenses >/dev/null 2>&1 || true
      break
    fi
  done
fi

echo "Running unit tests..."
bash ./gradlew :app:testDebugUnitTest --no-daemon --stacktrace

echo "Building Debug APK..."
bash ./gradlew :app:assembleDebug --no-daemon --stacktrace

APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
if [ ! -s "$APK_PATH" ]; then
  echo "Error: Expected APK not found or empty at $APK_PATH" >&2
  exit 1
fi

echo "APK built successfully: $APK_PATH"
ls -lh "$APK_PATH"
if command -v sha256sum >/dev/null 2>&1; then
  sha256sum "$APK_PATH"
fi
