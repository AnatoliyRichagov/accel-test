#!/bin/bash

# Build the app
echo "Building the app..."
./gradlew assembleDebug

# Check if build was successful
if [ $? -ne 0 ]; then
    echo "❌ Build failed!"
    exit 1
fi

# Locate the APK file
APK_PATH="$(cd "$(dirname "$0")" && pwd)/app/build/outputs/apk/debug/app-debug.apk"

if [ ! -f "$APK_PATH" ]; then
    echo "❌ APK not found at $APK_PATH"
    echo "Ensure the build completed successfully first."
    exit 1
fi

# Install on device
echo "Installing app on connected device..."
adb install -r "$APK_PATH"

if [ $? -eq 0 ]; then
    echo "✅ App installed successfully!"
    echo "You can now launch the app on your device."
else
    echo "❌ Installation failed. Check device connection and permissions."
    exit 1
fi