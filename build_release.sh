#!/bin/bash

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo "🧹 Cleaning project..."
./gradlew clean

echo "📦 Building signed release APK..."
./gradlew assembleRelease

APK_PATH="app/build/outputs/apk/release/app-release.apk"

if [ ! -f "$APK_PATH" ]; then
    echo "❌ Release APK not found at $APK_PATH"
    exit 1
fi

echo ""
echo "✅ Signed release build complete!"
echo "   APK: $APK_PATH"
echo ""
echo "   The APK is signed with the release keystore:"
echo "   keystore: acceltest-release.keystore"
echo "   alias: acceltest"
