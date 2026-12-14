#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# Ensure debug.keystore exists for app/build.gradle signingConfigs.debugConfig
if [ ! -f "debug.keystore" ]; then
  if [ -f "debug.keystore.base64" ]; then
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

chmod +x ./gradlew

echo "Running unit tests..."
bash ./gradlew :app:testDebugUnitTest --stacktrace

echo "Building Debug APK..."
bash ./gradlew :app:assembleDebug --stacktrace

APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
if [ ! -f "$APK_PATH" ]; then
  echo "Error: Expected APK not found at $APK_PATH" >&2
  exit 1
fi

echo "APK built successfully: $APK_PATH"
ls -lh "$APK_PATH"
